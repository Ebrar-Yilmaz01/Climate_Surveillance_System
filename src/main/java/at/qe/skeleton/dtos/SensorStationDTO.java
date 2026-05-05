package at.qe.skeleton.dtos;

import at.qe.skeleton.model.DeviceStatus;

/**
 * Data transfer object representing a sensor station device.
 *
 * @param id database identifier.
 * @param deviceId generated public device identifier.
 * @param name human-readable device name.
 * @param roomId identifier of the assigned room.
 * @param raspberryId identifier of the assigned raspberry device.
 * @param status current operational status.
 */
public record SensorStationDTO(
    Long id,
    String deviceId,
    String name,
    Long roomId,
    Long raspberryId,
    DeviceStatus status
) {
}

