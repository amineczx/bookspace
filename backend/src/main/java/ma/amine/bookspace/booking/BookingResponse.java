package ma.amine.bookspace.booking;

import java.time.Instant;
import java.time.LocalDateTime;

public record BookingResponse(Long id, Long roomId, String roomName, Long userId, String userName, String title,
                              LocalDateTime start, LocalDateTime end, int participants, BookingStatus status,
                              Instant createdAt) {

    public static BookingResponse from(Booking b) {
        return new BookingResponse(b.getId(), b.getRoom().getId(), b.getRoom().getName(), b.getUser().getId(),
                b.getUser().getName(), b.getTitle(), b.getStart(), b.getEnd(), b.getParticipants(), b.getStatus(),
                b.getCreatedAt());
    }
}
