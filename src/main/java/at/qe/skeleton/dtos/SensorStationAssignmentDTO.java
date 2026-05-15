package at.qe.skeleton.dtos;

import at.qe.skeleton.model.DeviceStatus;

/**
 * Data transfer object describing a sensor station assignment to a raspberry.
 *
 * @param sensorStationId public sensor station device identifier.
 * @param roomId room identifier assigned to the sensor station.
 * @param raspberryId raspberry identifier linked to the sensor station.
 * @param name display name of the sensor station.
 * @param status current operational status of the sensor station.
 */
public record SensorStationAssignmentDTO(
    String sensorStationId,
    Long roomId,
    Long raspberryId,
    String name,
    DeviceStatus status
) {
}

