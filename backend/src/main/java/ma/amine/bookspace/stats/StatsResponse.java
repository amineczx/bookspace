package ma.amine.bookspace.stats;

import java.time.LocalDate;
import java.util.List;

/** Figures over the days {@code from} to {@code to}. Cancelled bookings only count in {@code cancellations}. */
public record StatsResponse(LocalDate from, LocalDate to, List<RoomOccupancy> occupancy,
                            List<DayCount> bookingsPerDay, List<RoomCount> topRooms, long cancellations) {

    /** {@code rate} is the booked share of the opening hours, from 0 to 100. */
    public record RoomOccupancy(Long roomId, String roomName, double rate) {
    }

    public record DayCount(LocalDate date, long count) {
    }

    public record RoomCount(Long roomId, String roomName, long count) {
    }
}
