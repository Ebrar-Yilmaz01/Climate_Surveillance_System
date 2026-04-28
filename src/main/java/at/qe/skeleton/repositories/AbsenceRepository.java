package at.qe.skeleton.repositories;

import at.qe.skeleton.model.Absence;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

import java.time.LocalDateTime;
import java.util.List;
import java.util.Optional;

/**
 * Repository for managing {@link Absence} entities.
 */
public interface AbsenceRepository extends AbstractRepository<Absence, Long> {

    /**
     * Returns all absences of one user ordered by start timestamp descending.
     *
     * @param userId user identifier
     * @return user absences
     */
    List<Absence> findByUserIdOrderByStartDateDesc(Long userId);

    /**
     * Returns one absence by id if it belongs to the provided user.
     *
     * @param id absence identifier
     * @param userId owner identifier
     * @return owned absence or empty if not found
     */
    Optional<Absence> findByIdAndUserId(Long id, Long userId);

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

    /**
     * Returns all absences of users belonging to one department.
     *
     * @param departmentId department identifier
     * @return department-scoped absences ordered by start timestamp descending
     */
    @Query("""
            SELECT a
            FROM Absence a, Userx u
            WHERE u.id = a.userId
              AND u.departmentId = :departmentId
            ORDER BY a.startDate DESC
            """)
    List<Absence> findByDepartmentIdOrderByStartDateDesc(@Param("departmentId") Long departmentId);
}
