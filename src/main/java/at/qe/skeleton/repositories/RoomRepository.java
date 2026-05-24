package at.qe.skeleton.repositories;

import at.qe.skeleton.model.Room;
import at.qe.skeleton.model.RoomType;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

import java.util.List;
import java.util.Optional;

/**
 * Repository for managing {@link Room} entities.
 */
public interface RoomRepository extends AbstractRepository<Room, Long> {

    /**
     * Returns all active rooms.
     *
     * @return enabled rooms
     */
    @Query("SELECT r FROM Room r WHERE r.enabled = true")
    List<Room> findAll();

    /**
     * Retrieves an active room by its id.
     *
     * @param id room identifier
     * @return enabled room or empty result
     */
    @Query("SELECT r FROM Room r WHERE r.id = :id AND r.enabled = true")
    Optional<Room> findById(@Param("id") Long id);

    /**
     * Returns all rooms assigned to one department.
     *
     * @param departmentId department identifier
     * @return matching rooms
     */
    @Query("SELECT r FROM Room r WHERE r.departmentId = :departmentId AND r.enabled = true")
    List<Room> findByDepartmentId(@Param("departmentId") Long departmentId);

    /**
     * Returns all rooms of a given type in one department.
     *
     * @param departmentId department identifier
     * @param roomType room type filter
     * @return matching rooms
     */
    @Query("SELECT r FROM Room r WHERE r.departmentId = :departmentId AND r.roomType = :roomType AND r.enabled = true")
    List<Room> findByDepartmentIdAndRoomType(@Param("departmentId") Long departmentId,
                                             @Param("roomType") RoomType roomType);
}
