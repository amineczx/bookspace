package ma.amine.bookspace.booking;

import java.time.LocalDate;
import java.time.LocalDateTime;
import java.time.LocalTime;
import java.util.ArrayList;
import java.util.List;
import lombok.RequiredArgsConstructor;
import ma.amine.bookspace.room.Room;
import ma.amine.bookspace.room.RoomRepository;
import ma.amine.bookspace.web.NotFoundException;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

/** Slots are not stored: they are derived from the bookings of the day. */
@Service
@RequiredArgsConstructor
@Transactional(readOnly = true)
public class AvailabilityService {

    private static final LocalTime OPENING = LocalTime.of(8, 0);
    private static final LocalTime CLOSING = LocalTime.of(20, 0);
    private static final int SLOT_MINUTES = 30;

    private final RoomRepository rooms;
    private final BookingRepository bookings;

    public AvailabilityResponse day(Long roomId, LocalDate date) {
        Room room = rooms.findById(roomId).orElseThrow(() -> new NotFoundException("Room not found"));
        List<Booking> booked = bookings.findActiveInRoom(roomId, date.atTime(OPENING), date.atTime(CLOSING));
        List<AvailabilityResponse.Slot> slots = new ArrayList<>();
        for (LocalTime time = OPENING; time.isBefore(CLOSING); time = time.plusMinutes(SLOT_MINUTES)) {
            LocalDateTime start = date.atTime(time);
            LocalDateTime end = start.plusMinutes(SLOT_MINUTES);
            boolean free = room.isActive()
                    && booked.stream().noneMatch(b -> b.getStart().isBefore(end) && b.getEnd().isAfter(start));
            slots.add(new AvailabilityResponse.Slot(time, end.toLocalTime(), free));
        }
        return new AvailabilityResponse(roomId, date, slots);
    }
}
