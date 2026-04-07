package at.qe.skeleton.repositories;

import at.qe.skeleton.model.Absence;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

import java.time.LocalDateTime;

/**
 * Repository for managing {@link Absence} entities.
 */
public interface AbsenceRepository extends AbstractRepository<Absence, Long> {

    /**
     * Counts distinct users assigned to a room that are absent at a given timestamp.
     *
     * @param roomId room identifier
     * @param timestamp timestamp to evaluate
     * @return number of absent users for the room at the given timestamp
     */
    @Query("""
            SELECT COUNT(DISTINCT a.userId)
            FROM Absence a, Userx u
            WHERE u.id = a.userId
              AND u.roomId = :roomId
              AND a.startDate <= :timestamp
              AND a.endDate >= :timestamp
            """)
    long countDistinctAbsentUsersInRoomAt(@Param("roomId") Long roomId, @Param("timestamp") LocalDateTime timestamp);
}
