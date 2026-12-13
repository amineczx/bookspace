package ma.amine.bookspace.room;

import java.time.LocalDateTime;
import java.util.List;
import java.util.Set;
import lombok.RequiredArgsConstructor;
import ma.amine.bookspace.booking.BookingRepository;
import ma.amine.bookspace.web.BusinessRuleException;
import ma.amine.bookspace.web.NotFoundException;
import org.springframework.data.domain.Sort;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

@Service
@RequiredArgsConstructor
@Transactional
public class RoomService {

    private final RoomRepository rooms;

    private final BookingRepository bookings;

    /** With {@code from} and {@code to}, only active rooms free on the whole period are kept. */
    @Transactional(readOnly = true)
    public List<RoomResponse> search(Integer minCapacity, Set<Equipment> equipment, LocalDateTime from,
                                     LocalDateTime to, boolean includeInactive) {
        boolean byPeriod = from != null || to != null;
        if (byPeriod && (from == null || to == null || !to.isAfter(from))) {
            throw new BusinessRuleException("'from' and 'to' go together, with 'to' after 'from'");
        }
        Set<Long> busy = byPeriod ? Set.copyOf(bookings.findBusyRoomIds(from, to)) : Set.of();
        return rooms.findAll(Sort.by("name")).stream()
                .filter(r -> includeInactive || r.isActive())
                .filter(r -> !byPeriod || r.isActive() && !busy.contains(r.getId()))
                .filter(r -> minCapacity == null || r.getCapacity() >= minCapacity)
                .filter(r -> equipment == null || r.getEquipment().containsAll(equipment))
                .map(RoomResponse::from)
                .toList();
    }

    @Transactional(readOnly = true)
    public RoomResponse get(Long id) {
        return RoomResponse.from(find(id));
    }

    public RoomResponse create(RoomRequest request) {
        Room room = new Room(request.name(), request.description(), request.capacity(), request.floor(),
                request.equipment());
        room.setActive(!Boolean.FALSE.equals(request.active()));
        return RoomResponse.from(rooms.save(room));
    }

    public RoomResponse update(Long id, RoomRequest request) {
        Room room = find(id);
        room.update(request.name(), request.description(), request.capacity(), request.floor(), request.equipment());
        if (request.active() != null) {
            room.setActive(request.active());
        }
        return RoomResponse.from(room);
    }

    public void deactivate(Long id) {
        find(id).setActive(false);
    }

    private Room find(Long id) {
        return rooms.findById(id).orElseThrow(() -> new NotFoundException("Room not found"));
    }
}
