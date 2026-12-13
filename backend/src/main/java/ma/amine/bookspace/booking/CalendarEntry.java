package ma.amine.bookspace.booking;

import java.time.LocalDateTime;

/** {@code title} and {@code userName} are null when the reader is neither staff nor the owner. */
public record CalendarEntry(Long id, Long roomId, String roomName, LocalDateTime start, LocalDateTime end,
                            String title, String userName, boolean mine) {

    static CalendarEntry from(Booking b, String email, boolean staff) {
        boolean mine = b.getUser().getEmail().equals(email);
        boolean details = mine || staff;
        return new CalendarEntry(b.getId(), b.getRoom().getId(), b.getRoom().getName(), b.getStart(), b.getEnd(),
                details ? b.getTitle() : null, details ? b.getUser().getName() : null, mine);
    }
}
