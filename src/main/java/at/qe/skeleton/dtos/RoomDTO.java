package at.qe.skeleton.dtos;

import at.qe.skeleton.model.RoomType;

/**
 * Data transfer object representing a room in admin responses.
 *
 * @param id unique identifier of the room.
 * @param name display name of the room.
 * @param roomType type of room, e.g. OFFICE or COMMON.
 * @param departmentId identifier of the department this room belongs to.
 * @param floor floor number where the room is located.
 * @param minOccupancy minimum occupancy threshold configured for the room.
 * @param enabled whether the room is active.
 */
public record RoomDTO(
    Long id,
    String name,
    RoomType roomType,
    Long departmentId,
    int floor,
    int minOccupancy,
    boolean enabled
) {
}
