package ma.amine.bookspace.booking;

import java.time.LocalDateTime;

/** Snapshot of a booking, safe to use after the transaction and in another thread. */
public record BookingEvent(Type type, String email, String userName, String roomName, String title,
                           LocalDateTime start, LocalDateTime end, int participants) {

    public enum Type {
        CREATED, CANCELLED
    }

    static BookingEvent of(Type type, Booking b) {
        return new BookingEvent(type, b.getUser().getEmail(), b.getUser().getName(), b.getRoom().getName(),
                b.getTitle(), b.getStart(), b.getEnd(), b.getParticipants());
    }
}
