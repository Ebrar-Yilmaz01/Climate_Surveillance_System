package at.qe.skeleton.repositories;

import at.qe.skeleton.model.SensorStation;

import java.util.List;
import java.util.Optional;

/**
 * Repository for managing {@link SensorStation} entities.
 */
public interface SensorStationRepository extends AbstractRepository<SensorStation, Long> {

    /**
     * Finds a sensor station by its public device identifier.
     *
     * @param deviceId generated device identifier.
     * @return optional sensor station matching the given device id.
     */
    Optional<SensorStation> findByDeviceId(String deviceId);

    /**
     * Finds all sensor stations assigned to the given raspberry.
     *
     * @param raspberryId raspberry identifier
     * @return list of matching sensor stations
     */
    List<SensorStation> findByRaspberryId(Long raspberryId);
}
