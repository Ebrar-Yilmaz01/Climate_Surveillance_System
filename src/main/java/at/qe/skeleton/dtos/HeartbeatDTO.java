package at.qe.skeleton.dtos;

import at.qe.skeleton.model.DeviceStatus;
import jakarta.validation.constraints.NotNull;

import java.time.LocalDateTime;

/**
 * Data transfer object representing a heartbeat signal from a Raspberry Pi device.
 *
 * @param raspberryId database identifier of the raspberry device
 * @param timestamp timestamp of the heartbeat event
 * @param status optional device status reported by the raspberry
 * @param connectedSensors optional number of currently connected sensors
 */
public record HeartbeatDTO(
    @NotNull
    Long raspberryId,
    @NotNull
    LocalDateTime timestamp,
    DeviceStatus status,
    Integer connectedSensors
) {
}

