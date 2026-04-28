package at.qe.skeleton.repositories;

import at.qe.skeleton.model.Alert;

import java.util.List;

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
}
