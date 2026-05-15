package at.qe.skeleton.dtos;

import jakarta.validation.constraints.NotBlank;

/**
 * Data transfer object describing a hint message sent to the Raspberry.
 *
 * @param sensorId optional sensor identifier the hint relates to
 * @param roomId optional room identifier the hint relates to
 * @param code machine-readable hint code
 * @param text human-readable hint message
 * @param severity optional severity label
 * @param expiresAt optional expiration timestamp as ISO-8601 string
 */
public record RaspberryHintDTO(
    String sensorId,
    String roomId,
    @NotBlank
    String code,
    @NotBlank
    String text,
    String severity,
    String expiresAt
) {
}

