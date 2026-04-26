package at.qe.skeleton.dtos;

import jakarta.validation.constraints.NotNull;

/**
 * Data transfer object representing room-specific climate thresholds.
 *
 * @param roomId configured room identifier.
 * @param temperatureMax maximum temperature threshold.
 * @param temperatureMin minimum temperature threshold.
 * @param humidityMax maximum humidity threshold.
 * @param humidityMin minimum humidity threshold.
 * @param airQualityMax maximum air-quality threshold.
 * @param airQualityMin minimum air-quality threshold.
 */
public record ThresholdConfigDTO(
    Long roomId,
    @NotNull
    Double temperatureMax,
    Double temperatureMin,
    @NotNull
    Double humidityMax,
    Double humidityMin,
    @NotNull
    Integer airQualityMax,
    Integer airQualityMin
) {
}

