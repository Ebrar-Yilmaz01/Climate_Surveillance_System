package at.qe.skeleton.dtos;

import java.time.LocalDateTime;

/**
 * Data transfer object representing a threshold alert and its recommendation tip.
 *
 * @param id alert identifier
 * @param roomId room identifier the alert belongs to
 * @param measurementType affected measurement type
 * @param threshold violated threshold value
 * @param actualValue measured value that triggered the alert
 * @param severity severity label (low, medium, high)
 * @param startTime timestamp when the alert became active
 * @param endTime timestamp when the alert ended, or {@code null} if active
 * @param tipId identifier of the linked recommendation tip
 * @param tipText tip message text, if available
 */
public record AlertDTO(
    Long id,
    Long roomId,
    String measurementType,
    Double threshold,
    Double actualValue,
    String severity,
    LocalDateTime startTime,
    LocalDateTime endTime,
    Long tipId,
    String tipText
) {
}

