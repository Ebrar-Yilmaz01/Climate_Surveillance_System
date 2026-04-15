package at.qe.skeleton.dtos;

import at.qe.skeleton.model.RoomType;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.PositiveOrZero;

/**
 * Data transfer object used to update a room.
 *
 * @param name display name of the room.
 * @param roomType type of room, restricted to domain enum values.
 * @param departmentId identifier of the department this room belongs to.
 * @param floor floor number where the room is located.
 * @param minOccupancy minimum occupancy threshold configured for the room.
 */
public record RoomUpdateDTO(
    @NotBlank
    String name,
    @NotNull
    RoomType roomType,
    @NotNull
    Long departmentId,
    int floor,
    @PositiveOrZero
    int minOccupancy
) {
}

