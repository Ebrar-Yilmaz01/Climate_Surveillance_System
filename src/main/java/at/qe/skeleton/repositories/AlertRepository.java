package at.qe.skeleton.repositories;

import at.qe.skeleton.model.Alert;

import java.time.LocalDateTime;
import java.util.List;
import java.util.Optional;

/**
 * Repository for managing {@link Alert} entities.
 */
public interface AlertRepository extends AbstractRepository<Alert, Long> {

    /**
     * Returns active alerts for one room.
     *
     * @param roomId room identifier
     * @return active alerts where no end timestamp is set
     */
    List<Alert> findByRoomIdAndEndTimeIsNull(Long roomId);

    /**
     * Returns all alerts for a list of rooms ordered by start time descending.
     *
     * @param roomIds room identifiers
     * @return department-scoped alerts
     */
    List<Alert> findByRoomIdInOrderByStartTimeDesc(List<Long> roomIds);

    /**
     * Counts all active alerts across rooms.
     *
     * @return number of alerts without an end timestamp
     */
    long countByEndTimeIsNull();

    /**
     * Counts alerts for the given rooms within a time window.
     *
     * @param roomIds room identifiers
     * @param from inclusive lower timestamp bound
     * @param to inclusive upper timestamp bound
     * @return number of matching alerts
     */
    long countByRoomIdInAndStartTimeBetween(List<Long> roomIds, LocalDateTime from, LocalDateTime to);

    /**
     * Returns the active alert for a room and measurement type.
     *
     * @param roomId room identifier
     * @param measurementType measurement type identifier
     * @return active alert for the room and measurement type, if present
     */
    Optional<Alert> findByRoomIdAndMeasurementTypeAndEndTimeIsNull(Long roomId, String measurementType);
}
