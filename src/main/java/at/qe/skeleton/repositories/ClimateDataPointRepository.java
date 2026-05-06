package at.qe.skeleton.repositories;

import at.qe.skeleton.model.ClimateDataPoint;

import java.time.LocalDateTime;
import java.util.List;
import java.util.Optional;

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

    /**
     * Returns the latest climate data point for one room.
     *
     * @param roomId room identifier
     * @return the latest measurement, if it is available
     */
    Optional<ClimateDataPoint> findTopByRoomIdOrderByTimestampDesc(Long roomId);

    /**
     * Returns all climate data points for a room inside an inclusive time interval.
     *
     * @param roomId room identifier
     * @param from lower timestamp bound
     * @param to upper timestamp bound
     * @return ordered list of matching climate data points
     */
    List<ClimateDataPoint> findByRoomIdAndTimestampBetweenOrderByTimestampAsc(Long roomId, LocalDateTime from, LocalDateTime to);

    /**
     * Returns all climate data points inside a time interval.
     *
     * @param from lower timestamp bound
     * @param to upper timestamp bound
     * @return ordered list of climate data points
     */
    List<ClimateDataPoint> findByTimestampBetweenOrderByTimestampAsc(LocalDateTime from, LocalDateTime to);
}
