package ma.amine.bookspace.realtime;

import static org.assertj.core.api.Assertions.assertThat;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.verify;

import java.time.LocalDateTime;
import ma.amine.bookspace.booking.BookingEvent;
import org.junit.jupiter.api.Test;
import org.mockito.ArgumentCaptor;
import org.springframework.messaging.simp.SimpMessagingTemplate;

class BookingRealtimePublisherTest {

    private final SimpMessagingTemplate messaging = mock(SimpMessagingTemplate.class);

    @Test
    void publishesToTheRoomTheGlobalTopicAndTheOwner() {
        LocalDateTime start = LocalDateTime.of(2027, 1, 4, 10, 0);
        BookingEvent event = new BookingEvent(BookingEvent.Type.CREATED, 7L, 3L, "user@bookspace.local",
                "User Demo", "Atlas", "Demo", start, start.plusHours(1), 4);

        new BookingRealtimePublisher(messaging).on(event);

        var change = new BookingRealtimePublisher.RoomEvent(BookingEvent.Type.CREATED, 7L, 3L,
                start, start.plusHours(1));
        verify(messaging).convertAndSend("/topic/rooms/3", change);
        verify(messaging).convertAndSend("/topic/bookings", change);
        var note = ArgumentCaptor.forClass(Object.class);
        verify(messaging).convertAndSendToUser(eq("user@bookspace.local"), eq("/queue/notifications"),
                note.capture());
        assertThat(((BookingRealtimePublisher.Notification) note.getValue()).message())
                .isEqualTo("Réservation confirmée : Demo, Atlas le 04/01 à 10:00");
    }
}
