package ma.amine.bookspace.room;

import java.util.Set;
import java.util.TreeSet;

public record RoomResponse(Long id, String name, String description, int capacity, int floor,
                           Set<Equipment> equipment, boolean active) {

    public static RoomResponse from(Room room) {
        return new RoomResponse(room.getId(), room.getName(), room.getDescription(), room.getCapacity(),
                room.getFloor(), new TreeSet<>(room.getEquipment()), room.isActive());
    }
}
