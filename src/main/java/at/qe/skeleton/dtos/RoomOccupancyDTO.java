package at.qe.skeleton.dtos;

/**
 * Data transfer object with occupancy and privacy information for a room.
 *
 * @param roomId room identifier.
 * @param minOccupancyRequired minimum occupancy required to disable privacy mode.
 * @param currentOccupancy current occupancy count.
 * @param privacyActive whether privacy mode is active for the room.
 */
public record RoomOccupancyDTO(
    Long roomId,
    Integer minOccupancyRequired,
    Integer currentOccupancy,
    boolean privacyActive
) {
}

