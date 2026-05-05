package at.qe.skeleton.dtos;

import at.qe.skeleton.model.DeviceStatus;
import jakarta.validation.constraints.NotBlank;

/**
 * Data transfer object used to create a sensor station.
 *
 * @param name human-readable device name.
 * @param status optional initial device status default is {@code OFFLINE} when omitted.
 */
public record SensorStationCreateDTO(
    @NotBlank
    String name,
    DeviceStatus status
) {
}

