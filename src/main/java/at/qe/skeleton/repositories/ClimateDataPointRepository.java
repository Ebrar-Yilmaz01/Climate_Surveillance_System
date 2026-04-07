package at.qe.skeleton.repositories;

import at.qe.skeleton.model.ClimateDataPoint;

/**
 * Repository for managing {@link ClimateDataPoint} entities.
 */
public interface ClimateDataPointRepository extends AbstractRepository<ClimateDataPoint, Long> {
    /**
     * Counts persisted climate measurements for a room.
     *
     * @param roomId room identifier
     * @return number of stored measurements for the room
     */
    long countByRoomId(Long roomId);
}
