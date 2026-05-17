package at.qe.skeleton.dtos;

import at.qe.skeleton.model.DeviceStatus;

import java.time.LocalDateTime;

/**
 * Data transfer object sent by a raspberry when configuration has been applied.
 *
 * @param raspberryDeviceId device identifier of the raspberry.
 * @param applied whether the configuration was applied successfully.
 * @param message optional status message.
 * @param appliedAt timestamp when the configuration was applied.
 * @param status optional device status to persist.
 */
public record ConfigStatusDTO(
    String raspberryDeviceId,
    boolean applied,
    String message,
    LocalDateTime appliedAt,
    DeviceStatus status
) {
}

