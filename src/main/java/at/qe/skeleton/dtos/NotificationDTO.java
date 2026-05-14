package at.qe.skeleton.dtos;

import java.time.LocalDateTime;

/**
 * Data transfer object used by the webapp to notify a raspberry about configuration updates.
 *
 * @param raspberryDeviceId device identifier of the raspberry to notify.
 * @param updatedAt timestamp when the configuration update was triggered.
 * @param message optional human readable note about the update.
 */
public record NotificationDTO(
    String raspberryDeviceId,
    LocalDateTime updatedAt,
    String message
) {
}

