package at.qe.skeleton.repositories;

import at.qe.skeleton.model.SensorStation;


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
}
