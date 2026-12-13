package ma.amine.bookspace.stats;

import static org.assertj.core.api.Assertions.assertThat;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.when;

import java.time.Clock;
import java.time.LocalDate;
import java.time.LocalDateTime;
import java.time.ZoneOffset;
import java.util.List;
import java.util.Set;
import ma.amine.bookspace.booking.Booking;
import ma.amine.bookspace.booking.BookingRepository;
import ma.amine.bookspace.room.Room;
import ma.amine.bookspace.room.RoomRepository;
import ma.amine.bookspace.user.Role;
import ma.amine.bookspace.user.User;
import org.junit.jupiter.api.Test;
import org.springframework.data.domain.Sort;
import org.springframework.test.util.ReflectionTestUtils;

class StatsServiceTest {

    private final RoomRepository rooms = mock(RoomRepository.class);
    private final BookingRepository bookings = mock(BookingRepository.class);
    private final Clock clock = Clock.fixed(
            LocalDateTime.of(2027, 1, 10, 12, 0).toInstant(ZoneOffset.UTC), ZoneOffset.UTC);
    private final User user = new User("User", "user@bookspace.local", "hash", Role.USER);

    @Test
    void occupancyCountsPerDayTopRoomsAndCancellations() {
        Room atlas = room(1L, "Atlas");
        Room rif = room(2L, "Rif");
        Booking cancelled = booking(rif, 9, 10, 11);
        cancelled.cancel();
        when(rooms.findAll(any(Sort.class))).thenReturn(List.of(atlas, rif));
        when(bookings.findInPeriod(any(), any())).thenReturn(List.of(
                booking(atlas, 4, 8, 20), booking(atlas, 10, 8, 14), booking(rif, 10, 9, 11), cancelled));

        StatsResponse stats = new StatsService(rooms, bookings, clock).lastWeek();

        assertThat(stats.from()).isEqualTo(LocalDate.of(2027, 1, 4));
        // 18 booked hours out of 7 days of 12 hours.
        assertThat(stats.occupancy()).extracting(StatsResponse.RoomOccupancy::rate).containsExactly(21.4, 2.4);
        assertThat(stats.bookingsPerDay()).extracting(StatsResponse.DayCount::count)
                .containsExactly(1L, 0L, 0L, 0L, 0L, 0L, 2L);
        assertThat(stats.topRooms()).extracting(StatsResponse.RoomCount::roomName).containsExactly("Atlas", "Rif");
        assertThat(stats.cancellations()).isEqualTo(1);
    }

    private Room room(long id, String name) {
        Room room = new Room(name, null, 10, 0, Set.of());
        ReflectionTestUtils.setField(room, "id", id);
        return room;
    }

    private Booking booking(Room room, int day, int from, int to) {
        return new Booking(room, user, "t", LocalDateTime.of(2027, 1, day, from, 0),
                LocalDateTime.of(2027, 1, day, to, 0), 1);
    }
}
