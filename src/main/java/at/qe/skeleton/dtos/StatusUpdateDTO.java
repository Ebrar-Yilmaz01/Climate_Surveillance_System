package at.qe.skeleton.dtos;

import at.qe.skeleton.model.DeviceStatus;
import jakarta.validation.constraints.NotNull;

import java.time.LocalDateTime;

/**
 * Data transfer object representing a status update from a raspberry.
 *
 * @param raspberryId database identifier of the raspberry device
 * @param status device status reported by the raspberry
 * @param timestamp timestamp when the status change occurred
 * @param details optional status details or diagnostic message
 */
public record StatusUpdateDTO(
    @NotNull
    Long raspberryId,
    @NotNull
    DeviceStatus status,
    @NotNull
    LocalDateTime timestamp,
    String details
) {
}

