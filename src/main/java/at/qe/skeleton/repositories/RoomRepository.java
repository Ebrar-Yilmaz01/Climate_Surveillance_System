package at.qe.skeleton.repositories;

import at.qe.skeleton.model.Room;
import at.qe.skeleton.model.RoomType;

import java.util.List;

/**
 * Repository for managing {@link Room} entities.
 */
public interface RoomRepository extends AbstractRepository<Room, Long> {

    /**
     * Returns all rooms assigned to one department.
     *
     * @param departmentId department identifier
     * @return matching rooms
     */
    List<Room> findByDepartmentId(Long departmentId);

    /**
     * Returns all rooms of a given type in one department.
     *
     * @param departmentId department identifier
     * @param roomType room type filter
     * @return matching rooms
     */
    List<Room> findByDepartmentIdAndRoomType(Long departmentId, RoomType roomType);
}
