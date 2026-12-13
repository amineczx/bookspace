package ma.amine.bookspace.stats;

import java.time.Clock;
import java.time.Duration;
import java.time.LocalDate;
import java.time.LocalDateTime;
import java.time.LocalTime;
import java.util.Comparator;
import java.util.List;
import java.util.Map;
import java.util.stream.Collectors;
import lombok.RequiredArgsConstructor;
import ma.amine.bookspace.booking.Booking;
import ma.amine.bookspace.booking.BookingRepository;
import ma.amine.bookspace.booking.BookingStatus;
import ma.amine.bookspace.room.Room;
import ma.amine.bookspace.room.RoomRepository;
import org.springframework.data.domain.Sort;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

/** The last 7 days, today included. */
@Service
@RequiredArgsConstructor
@Transactional(readOnly = true)
public class StatsService {

    static final int DAYS = 7;
    private static final LocalTime OPENING = LocalTime.of(8, 0);
    private static final LocalTime CLOSING = LocalTime.of(20, 0);

    private final RoomRepository rooms;
    private final BookingRepository bookings;
    private final Clock clock;

    public StatsResponse lastWeek() {
        LocalDate to = LocalDate.now(clock);
        LocalDate from = to.minusDays(DAYS - 1);
        List<Booking> all = bookings.findInPeriod(from.atStartOfDay(), to.plusDays(1).atStartOfDay());
        List<Booking> active = all.stream().filter(b -> b.getStatus() != BookingStatus.CANCELLED).toList();
        Map<Long, List<Booking>> byRoom = active.stream().collect(Collectors.groupingBy(b -> b.getRoom().getId()));
        List<Room> shown = rooms.findAll(Sort.by("name")).stream()
                .filter(r -> r.isActive() || byRoom.containsKey(r.getId()))
                .toList();

        double openMinutes = DAYS * Duration.between(OPENING, CLOSING).toMinutes();
        List<StatsResponse.RoomOccupancy> occupancy = shown.stream()
                .map(r -> {
                    long minutes = byRoom.getOrDefault(r.getId(), List.of()).stream()
                            .mapToLong(b -> openMinutes(b, from, to)).sum();
                    return new StatsResponse.RoomOccupancy(r.getId(), r.getName(),
                            Math.round(1000 * minutes / openMinutes) / 10.0);
                })
                .toList();

        List<StatsResponse.DayCount> perDay = from.datesUntil(to.plusDays(1))
                .map(day -> new StatsResponse.DayCount(day,
                        active.stream().filter(b -> b.getStart().toLocalDate().equals(day)).count()))
                .toList();

        List<StatsResponse.RoomCount> top = shown.stream()
                .filter(r -> byRoom.containsKey(r.getId()))
                .map(r -> new StatsResponse.RoomCount(r.getId(), r.getName(), byRoom.get(r.getId()).size()))
                // The sort is stable: rooms with the same count stay in name order.
                .sorted(Comparator.comparingLong(StatsResponse.RoomCount::count).reversed())
                .limit(5)
                .toList();

        return new StatsResponse(from, to, occupancy, perDay, top, all.size() - active.size());
    }

    /** Minutes of the booking that fall inside the opening hours of the period. */
    private long openMinutes(Booking booking, LocalDate from, LocalDate to) {
        return from.datesUntil(to.plusDays(1)).mapToLong(day -> {
            LocalDateTime start = latest(booking.getStart(), day.atTime(OPENING));
            LocalDateTime end = earliest(booking.getEnd(), day.atTime(CLOSING));
            return end.isAfter(start) ? Duration.between(start, end).toMinutes() : 0;
        }).sum();
    }

    private static LocalDateTime latest(LocalDateTime a, LocalDateTime b) {
        return a.isAfter(b) ? a : b;
    }

    private static LocalDateTime earliest(LocalDateTime a, LocalDateTime b) {
        return a.isBefore(b) ? a : b;
    }
}
