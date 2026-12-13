package ma.amine.bookspace.booking;

import java.time.Clock;
import java.time.Duration;
import java.time.LocalDate;
import java.time.LocalDateTime;
import java.util.List;
import lombok.RequiredArgsConstructor;
import ma.amine.bookspace.room.Room;
import ma.amine.bookspace.room.RoomRepository;
import ma.amine.bookspace.user.User;
import ma.amine.bookspace.user.UserRepository;
import ma.amine.bookspace.web.BusinessRuleException;
import ma.amine.bookspace.web.ConflictException;
import ma.amine.bookspace.web.NotFoundException;
import org.springframework.context.ApplicationEventPublisher;
import org.springframework.data.domain.Sort;
import org.springframework.data.jpa.domain.Specification;
import org.springframework.security.access.AccessDeniedException;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

@Service
@RequiredArgsConstructor
@Transactional
public class BookingService {

    static final Duration MIN_DURATION = Duration.ofMinutes(30);
    static final Duration MAX_DURATION = Duration.ofHours(4);
    static final Duration CANCEL_NOTICE = Duration.ofHours(1);

    private final BookingRepository bookings;
    private final RoomRepository rooms;
    private final UserRepository users;
    private final ApplicationEventPublisher events;
    private final Clock clock;

    public BookingResponse create(BookingRequest request, String email) {
        checkPeriod(request.start(), request.end());
        // Lock first, then look for an overlap: a concurrent request for this room waits here.
        Room room = rooms.findByIdForUpdate(request.roomId())
                .orElseThrow(() -> new NotFoundException("Room not found"));
        if (!room.isActive()) {
            throw new BusinessRuleException("This room is not active");
        }
        if (request.participants() > room.getCapacity()) {
            throw new BusinessRuleException("Too many participants: the room holds " + room.getCapacity());
        }
        if (bookings.existsOverlap(room.getId(), request.start(), request.end())) {
            throw new ConflictException("The room is already booked on this period");
        }
        User user = users.findByEmail(email).orElseThrow(() -> new NotFoundException("User not found"));
        Booking booking = bookings.save(new Booking(room, user, request.title().strip(), request.start(),
                request.end(), request.participants()));
        events.publishEvent(BookingEvent.of(BookingEvent.Type.CREATED, booking));
        return BookingResponse.from(booking);
    }

    /** Staff cancels any booking; a user only their own, at least one hour before it starts. */
    public BookingResponse cancel(Long id, String email, boolean staff) {
        Booking booking = bookings.findByIdForUpdate(id)
                .orElseThrow(() -> new NotFoundException("Booking not found"));
        if (!staff) {
            if (!booking.getUser().getEmail().equals(email)) {
                throw new AccessDeniedException("Not the owner of the booking");
            }
            if (LocalDateTime.now(clock).isAfter(booking.getStart().minus(CANCEL_NOTICE))) {
                throw new BusinessRuleException("A booking can only be cancelled up to 1 hour before it starts");
            }
        }
        if (booking.getStatus() == BookingStatus.CANCELLED) {
            throw new ConflictException("Booking already cancelled");
        }
        booking.cancel();
        events.publishEvent(BookingEvent.of(BookingEvent.Type.CANCELLED, booking));
        return BookingResponse.from(booking);
    }

    @Transactional(readOnly = true)
    public List<BookingResponse> mine(String email) {
        return list((root, query, cb) -> cb.equal(root.get("user").get("email"), email));
    }

    /** Active bookings of the days {@code from} to {@code to}, readable by everyone: details are masked. */
    @Transactional(readOnly = true)
    public List<CalendarEntry> calendar(LocalDate from, LocalDate to, String email, boolean staff) {
        if (to.isBefore(from) || from.plusDays(31).isBefore(to)) {
            throw new BusinessRuleException("The calendar covers 1 to 31 days");
        }
        return bookings.findInPeriod(from.atStartOfDay(), to.plusDays(1).atStartOfDay()).stream()
                .filter(b -> b.getStatus() != BookingStatus.CANCELLED)
                .map(b -> CalendarEntry.from(b, email, staff))
                .toList();
    }

    /** All bookings; every filter is optional. {@code date} keeps the bookings that touch that day. */
    @Transactional(readOnly = true)
    public List<BookingResponse> search(Long roomId, LocalDate date, BookingStatus status) {
        Specification<Booking> filter = (root, query, cb) -> cb.conjunction();
        if (roomId != null) {
            filter = filter.and((root, query, cb) -> cb.equal(root.get("room").get("id"), roomId));
        }
        if (date != null) {
            filter = filter.and((root, query, cb) -> cb.and(
                    cb.lessThan(root.get("start"), date.plusDays(1).atStartOfDay()),
                    cb.greaterThan(root.get("end"), date.atStartOfDay())));
        }
        if (status != null) {
            filter = filter.and((root, query, cb) -> cb.equal(root.get("status"), status));
        }
        return list(filter);
    }

    private List<BookingResponse> list(Specification<Booking> filter) {
        return bookings.findAll(filter, Sort.by("start", "id")).stream().map(BookingResponse::from).toList();
    }

    private void checkPeriod(LocalDateTime start, LocalDateTime end) {
        if (!end.isAfter(start)) {
            throw new BusinessRuleException("The end must be after the start");
        }
        Duration duration = Duration.between(start, end);
        if (duration.compareTo(MIN_DURATION) < 0 || duration.compareTo(MAX_DURATION) > 0) {
            throw new BusinessRuleException("A booking lasts between 30 minutes and 4 hours");
        }
        if (start.isBefore(LocalDateTime.now(clock))) {
            throw new BusinessRuleException("A booking cannot start in the past");
        }
    }
}
