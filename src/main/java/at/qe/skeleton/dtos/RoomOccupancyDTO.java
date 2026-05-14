package at.qe.skeleton.dtos;

/**
 * Data transfer object with occupancy and privacy information for a room.
 *
 * @param roomId room identifier.
 * @param occupancy current occupancy count.
 * @param privacyModeActive whether privacy mode is active for the room.
 */
public record RoomOccupancyDTO(
    Long roomId,
    int occupancy,
    boolean privacyModeActive
) {
}

