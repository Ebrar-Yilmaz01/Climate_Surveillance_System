package at.qe.skeleton.dtos;

import java.time.LocalDateTime;

/**
 * Data transfer object representing a single climate measurement sample.
 *
 * @param timestamp timestamp of the measurement.
 * @param temperature measured room temperature.
 * @param humidity measured room humidity.
 * @param airQuality measured room air-quality value.
 */
public record ClimateDataPointDTO(
    LocalDateTime timestamp,
    Double temperature,
    Double humidity,
    Integer airQuality
) {
}

