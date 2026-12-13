package ma.amine.bookspace.room;

import java.util.List;
import java.util.Set;
import lombok.RequiredArgsConstructor;
import ma.amine.bookspace.web.NotFoundException;
import org.springframework.data.domain.Sort;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

@Service
@RequiredArgsConstructor
@Transactional
public class RoomService {

    private final RoomRepository rooms;

    @Transactional(readOnly = true)
    public List<RoomResponse> search(Integer minCapacity, Set<Equipment> equipment, boolean includeInactive) {
        return rooms.findAll(Sort.by("name")).stream()
                .filter(r -> includeInactive || r.isActive())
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
