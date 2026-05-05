package at.qe.skeleton.dtos;

import at.qe.skeleton.model.DeviceStatus;
import jakarta.validation.constraints.NotBlank;

import java.time.LocalDateTime;

/**
 * Data transfer object used to update a Raspberry device.
 *
 * @param name updated human-readable device name.
 * @param status optional updated device status.
 * @param lastHeartbeat optional updated heartbeat timestamp.
 */
public record RaspberryUpdateDTO(
    @NotBlank
    String name,
    DeviceStatus status,
    LocalDateTime lastHeartbeat
) {
}

