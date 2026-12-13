package ma.amine.bookspace.booking;

import jakarta.persistence.LockModeType;
import java.time.LocalDateTime;
import java.util.List;
import java.util.Optional;
import org.springframework.data.domain.Sort;
import org.springframework.data.jpa.domain.Specification;
import org.springframework.data.jpa.repository.EntityGraph;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.JpaSpecificationExecutor;
import org.springframework.data.jpa.repository.Lock;
import org.springframework.data.jpa.repository.Query;

public interface BookingRepository extends JpaRepository<Booking, Long>, JpaSpecificationExecutor<Booking> {

    /** Two periods overlap when each one starts before the other ends; touching periods do not. */
    @Query("""
            select count(b) > 0 from Booking b
            where b.room.id = :roomId and b.status <> ma.amine.bookspace.booking.BookingStatus.CANCELLED
              and b.start < :end and b.end > :start""")
    boolean existsOverlap(Long roomId, LocalDateTime start, LocalDateTime end);

    @Query("""
            select b from Booking b
            where b.room.id = :roomId and b.status <> ma.amine.bookspace.booking.BookingStatus.CANCELLED
              and b.start < :end and b.end > :start""")
    List<Booking> findActiveInRoom(Long roomId, LocalDateTime start, LocalDateTime end);

    @Query("""
            select distinct b.room.id from Booking b
            where b.status <> ma.amine.bookspace.booking.BookingStatus.CANCELLED
              and b.start < :end and b.end > :start""")
    List<Long> findBusyRoomIds(LocalDateTime start, LocalDateTime end);

    /** Every booking touching the period, cancelled ones included. */
    @Query("""
            select b from Booking b join fetch b.room join fetch b.user
            where b.start < :end and b.end > :start
            order by b.start, b.id""")
    List<Booking> findInPeriod(LocalDateTime start, LocalDateTime end);

    @Lock(LockModeType.PESSIMISTIC_WRITE)
    @Query("select b from Booking b where b.id = :id")
    Optional<Booking> findByIdForUpdate(Long id);

    @Override
    @EntityGraph(attributePaths = {"room", "user"})
    List<Booking> findAll(Specification<Booking> specification, Sort sort);
}
