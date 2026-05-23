package at.qe.skeleton.dtos;

import at.qe.skeleton.model.DeviceStatus;

import java.time.LocalDateTime;

/**
 * Data transfer object representing a Raspberry device.
 *
 * @param id database identifier.
 * @param deviceId generated public device identifier.
 * @param name human-readable device name.
 * @param roomId identifier of the assigned room.
 * @param status current operational status.
 * @param lastHeartbeat timestamp of the latest heartbeat event.
 * @param notifyBaseUrl base URL used to push notifications to the Raspberry.
 */
public record RaspberryDTO(
    Long id,
    String deviceId,
    String name,
    Long roomId,
    DeviceStatus status,
    LocalDateTime lastHeartbeat,
    String notifyBaseUrl
) {
}

