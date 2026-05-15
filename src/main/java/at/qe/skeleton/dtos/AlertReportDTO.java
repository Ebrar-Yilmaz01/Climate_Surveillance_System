package at.qe.skeleton.dtos;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;

import java.time.LocalDateTime;

/**
 * Data transfer object representing a threshold alert reported by a raspberry.
 *
 * @param roomId room identifier the alert belongs to
 * @param message optional descriptive message from the raspberry
 * @param measurementType measurement type that violated a threshold
 * @param threshold violated threshold value
 * @param actualValue measured value that triggered the alert
 * @param severity severity label reported by the raspberry
 * @param startTime timestamp when the alert started
 * @param endTime timestamp when the alert ended, or {@code null} if active
 * @param tipId optional tip identifier suggested by the raspberry
 * @param tipText optional tip text suggested by the raspberry
 */
public record AlertReportDTO(
    @NotNull
    Long roomId,
    String message,
    @NotBlank
    String measurementType,
    @NotNull
    Double threshold,
    @NotNull
    Double actualValue,
    String severity,
    @NotNull
    LocalDateTime startTime,
    LocalDateTime endTime,
    Long tipId,
    String tipText
) {
}

