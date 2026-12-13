package ma.amine.bookspace.booking;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

import java.time.Clock;
import java.time.Instant;
import java.time.LocalDateTime;
import java.time.ZoneOffset;
import java.util.Optional;
import java.util.Set;
import ma.amine.bookspace.room.Room;
import ma.amine.bookspace.room.RoomRepository;
import ma.amine.bookspace.user.Role;
import ma.amine.bookspace.user.User;
import ma.amine.bookspace.user.UserRepository;
import ma.amine.bookspace.web.BusinessRuleException;
import ma.amine.bookspace.web.ConflictException;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.CsvSource;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.context.ApplicationEventPublisher;
import org.springframework.security.access.AccessDeniedException;

@ExtendWith(MockitoExtension.class)
class BookingServiceTest {

    private static final LocalDateTime NOW = LocalDateTime.of(2030, 1, 15, 9, 0);
    private static final String OWNER = "owner@bookspace.local";

    @Mock
    private BookingRepository bookings;
    @Mock
    private RoomRepository rooms;
    @Mock
    private UserRepository users;
    @Mock
    private ApplicationEventPublisher events;

    private BookingService service;
    private final Room room = new Room("Atlas", null, 10, 0, Set.of());
    private final User owner = new User("Owner", OWNER, "hash", Role.USER);

    @BeforeEach
    void setUp() {
        Clock clock = Clock.fixed(Instant.parse("2030-01-15T09:00:00Z"), ZoneOffset.UTC);
        service = new BookingService(bookings, rooms, users, events, clock);
    }

    private static BookingRequest request(LocalDateTime start, long minutes, int participants) {
        return new BookingRequest(1L, "Meeting", start, start.plusMinutes(minutes), participants);
    }

    private Booking bookingStartingAt(LocalDateTime start) {
        Booking booking = new Booking(room, owner, "Meeting", start, start.plusHours(1), 2);
        when(bookings.findByIdForUpdate(1L)).thenReturn(Optional.of(booking));
        return booking;
    }

    @Test
    void createsAValidBooking() {
        when(rooms.findByIdForUpdate(1L)).thenReturn(Optional.of(room));
        when(users.findByEmail(OWNER)).thenReturn(Optional.of(owner));
        when(bookings.save(any())).thenAnswer(i -> i.getArgument(0));

        BookingResponse response = service.create(request(NOW.plusDays(1), 60, 10), OWNER);

        assertThat(response.status()).isEqualTo(BookingStatus.CONFIRMED);
        verify(events).publishEvent(any(BookingEvent.class));
    }

    @Test
    void refusesAnOverlap() {
        when(rooms.findByIdForUpdate(1L)).thenReturn(Optional.of(room));
        when(bookings.existsOverlap(any(), any(), any())).thenReturn(true);

        assertThatThrownBy(() -> service.create(request(NOW.plusDays(1), 60, 2), OWNER))
                .isInstanceOf(ConflictException.class);
        verify(bookings, never()).save(any());
    }

    @ParameterizedTest(name = "{0} minutes")
    @CsvSource({"-30", "0", "29", "241"})
    void refusesAWrongDuration(long minutes) {
        assertThatThrownBy(() -> service.create(request(NOW.plusDays(1), minutes, 2), OWNER))
                .isInstanceOf(BusinessRuleException.class);
    }

    @Test
    void refusesAStartInThePast() {
        assertThatThrownBy(() -> service.create(request(NOW.minusMinutes(1), 60, 2), OWNER))
                .isInstanceOf(BusinessRuleException.class)
                .hasMessageContaining("past");
    }

    @Test
    void refusesMoreParticipantsThanTheCapacity() {
        when(rooms.findByIdForUpdate(1L)).thenReturn(Optional.of(room));

        assertThatThrownBy(() -> service.create(request(NOW.plusDays(1), 60, 11), OWNER))
                .isInstanceOf(BusinessRuleException.class)
                .hasMessageContaining("10");
    }

    @Test
    void refusesAnInactiveRoom() {
        room.setActive(false);
        when(rooms.findByIdForUpdate(1L)).thenReturn(Optional.of(room));

        assertThatThrownBy(() -> service.create(request(NOW.plusDays(1), 60, 2), OWNER))
                .isInstanceOf(BusinessRuleException.class);
    }

    @Test
    void ownerCancelsUpToOneHourBefore() {
        Booking booking = bookingStartingAt(NOW.plusHours(1));

        service.cancel(1L, OWNER, false);

        assertThat(booking.getStatus()).isEqualTo(BookingStatus.CANCELLED);
    }

    @Test
    void ownerCannotCancelLessThanOneHourBefore() {
        bookingStartingAt(NOW.plusMinutes(59));

        assertThatThrownBy(() -> service.cancel(1L, OWNER, false)).isInstanceOf(BusinessRuleException.class);
    }

    @Test
    void userCannotCancelSomeoneElsesBooking() {
        bookingStartingAt(NOW.plusDays(1));

        assertThatThrownBy(() -> service.cancel(1L, "other@bookspace.local", false))
                .isInstanceOf(AccessDeniedException.class);
    }

    @Test
    void staffCancelsAnyBookingEvenLate() {
        Booking booking = bookingStartingAt(NOW.minusHours(1));

        service.cancel(1L, "manager@bookspace.local", true);

        assertThat(booking.getStatus()).isEqualTo(BookingStatus.CANCELLED);
    }

    @Test
    void refusesToCancelTwice() {
        bookingStartingAt(NOW.plusDays(1)).cancel();

        assertThatThrownBy(() -> service.cancel(1L, OWNER, false)).isInstanceOf(ConflictException.class);
    }
}
