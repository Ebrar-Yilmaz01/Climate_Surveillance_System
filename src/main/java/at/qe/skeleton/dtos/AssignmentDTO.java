package at.qe.skeleton.dtos;

/**
 * Data transfer object for device assignment operations.
 *
 * @param roomId identifier of a room to assign, or {@code null} to clear the room assignment.
 * @param raspberryId identifier of a raspberry to assign, or {@code null} to clear the raspberry assignment.
 */
public record AssignmentDTO(
    Long roomId,
    Long raspberryId
) {
}

