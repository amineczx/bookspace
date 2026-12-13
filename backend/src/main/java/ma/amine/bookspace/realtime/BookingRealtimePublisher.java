package ma.amine.bookspace.realtime;

import java.time.LocalDateTime;
import java.time.format.DateTimeFormatter;
import lombok.RequiredArgsConstructor;
import ma.amine.bookspace.booking.BookingEvent;
import org.springframework.messaging.simp.SimpMessagingTemplate;
import org.springframework.stereotype.Component;
import org.springframework.transaction.event.TransactionalEventListener;

/** Pushes booking changes once they are committed, so that clients reading again see them. */
@Component
@RequiredArgsConstructor
public class BookingRealtimePublisher {

    private static final DateTimeFormatter WHEN = DateTimeFormatter.ofPattern("dd/MM 'à' HH:mm");

    private final SimpMessagingTemplate messaging;

    /** Broadcast to every user: nothing about who booked or why. */
    public record RoomEvent(BookingEvent.Type type, Long bookingId, Long roomId,
                            LocalDateTime start, LocalDateTime end) {
    }

    public record Notification(BookingEvent.Type type, Long bookingId, String message) {
    }

    @TransactionalEventListener
    public void on(BookingEvent event) {
        RoomEvent change = new RoomEvent(event.type(), event.bookingId(), event.roomId(),
                event.start(), event.end());
        messaging.convertAndSend("/topic/rooms/" + event.roomId(), change);
        messaging.convertAndSend("/topic/bookings", change);

        String verb = event.type() == BookingEvent.Type.CREATED ? "confirmée" : "annulée";
        messaging.convertAndSendToUser(event.email(), "/queue/notifications", new Notification(
                event.type(), event.bookingId(), "Réservation %s : %s, %s le %s".formatted(
                        verb, event.title(), event.roomName(), WHEN.format(event.start()))));
    }
}
