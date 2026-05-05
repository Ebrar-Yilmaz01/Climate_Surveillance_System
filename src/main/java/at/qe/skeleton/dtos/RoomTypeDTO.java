package at.qe.skeleton.dtos;

import at.qe.skeleton.model.RoomType;
import jakarta.validation.constraints.NotNull;

/**
 * Data transfer object used to update a room type.
 *
 * @param roomType target room type for the room.
 */
public record RoomTypeDTO(
    @NotNull
    RoomType roomType
) {
}

