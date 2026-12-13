package ma.amine.bookspace.booking;

import java.time.LocalDate;
import java.time.LocalTime;
import java.util.List;

public record AvailabilityResponse(Long roomId, LocalDate date, List<Slot> slots) {

    public record Slot(LocalTime start, LocalTime end, boolean available) {
    }
}
