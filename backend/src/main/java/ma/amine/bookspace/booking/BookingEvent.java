package ma.amine.bookspace.booking;

import java.time.LocalDateTime;

/** Snapshot of a booking, safe to use after the transaction and in another thread. */
public record BookingEvent(Type type, Long bookingId, Long roomId, String email, String userName, String roomName, String title,
                           LocalDateTime start, LocalDateTime end, int participants) {

    public enum Type {
        CREATED, CANCELLED
    }

    static BookingEvent of(Type type, Booking b) {
        return new BookingEvent(type, b.getId(), b.getRoom().getId(), b.getUser().getEmail(), b.getUser().getName(), b.getRoom().getName(),
                b.getTitle(), b.getStart(), b.getEnd(), b.getParticipants());
    }
}
