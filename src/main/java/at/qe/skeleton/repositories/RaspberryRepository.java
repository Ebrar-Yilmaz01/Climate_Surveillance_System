package at.qe.skeleton.repositories;

import at.qe.skeleton.model.Raspberry;

import java.util.List;
import java.util.Optional;

/**
 * Repository for managing {@link Raspberry} entities.
 */
public interface RaspberryRepository extends AbstractRepository<Raspberry, Long> {

    /**
     * Finds a raspberry by its public device identifier.
     *
     * @param deviceId generated device identifier.
     * @return optional raspberry matching the given device id.
     */
    Optional<Raspberry> findByDeviceId(String deviceId);

    /**
     * Returns all raspberries assigned to the given room.
     *
     * @param roomId room identifier
     * @return matching raspberry devices
     */
    List<Raspberry> findByRoomId(Long roomId);
}
