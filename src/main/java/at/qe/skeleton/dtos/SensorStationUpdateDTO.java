package at.qe.skeleton.dtos;

import at.qe.skeleton.model.DeviceStatus;
import jakarta.validation.constraints.NotBlank;

/**
 * Data transfer object used to update a sensor station.
 *
 * @param name updated human-readable device name.
 * @param status optional updated device status.
 */
public record SensorStationUpdateDTO(
    @NotBlank
    String name,
    DeviceStatus status
) {
}

