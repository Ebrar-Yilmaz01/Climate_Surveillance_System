package at.qe.skeleton.dtos;

import at.qe.skeleton.model.DeviceStatus;
import jakarta.validation.constraints.NotBlank;

/**
 * Data transfer object used to create a Raspberry device.
 *
 * @param name human-readable device name.
 * @param status optional initial device status, default is {@code OFFLINE} when omitted.
 * @param notifyBaseUrl optional base URL used to push notifications to the Raspberry.
 */
public record RaspberryCreateDTO(
    @NotBlank
    String name,
    DeviceStatus status,
    String notifyBaseUrl
) {
}

