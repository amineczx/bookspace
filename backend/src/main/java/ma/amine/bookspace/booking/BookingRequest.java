package ma.amine.bookspace.booking;

import jakarta.validation.constraints.Min;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Size;
import java.time.LocalDateTime;

public record BookingRequest(
        @NotNull Long roomId,
        @NotBlank @Size(max = 150) String title,
        @NotNull LocalDateTime start,
        @NotNull LocalDateTime end,
        @NotNull @Min(1) Integer participants) {
}
