package at.qe.skeleton.dtos;

import at.qe.skeleton.model.DeviceStatus;

/**
 * Data transfer object describing a sensor station assignment to a raspberry.
 *
 * @param id internal identifier of the sensor station.
 * @param deviceId public device identifier.
 * @param name display name of the sensor station.
 * @param roomId room identifier assigned to the sensor station.
 * @param raspberryId raspberry identifier linked to the sensor station.
 * @param status current operational status of the sensor station.
 */
public record SensorStationAssignmentDTO(
    Long id,
    String deviceId,
    String name,
    Long roomId,
    Long raspberryId,
    DeviceStatus status
) {
}

