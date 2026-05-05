package at.qe.skeleton.dtos;

import java.time.LocalDateTime;

/**
 * Data transfer object representing aggregated climate trend values for one period.
 *
 * @param periodStart start timestamp of the trend bucket
 * @param periodEnd end timestamp of the trend bucket
 * @param averageTemperature average temperature in the bucket
 * @param averageHumidity average humidity in the bucket
 * @param averageAirQuality average air-quality value in the bucket
 */
public record TrendDTO(
    LocalDateTime periodStart,
    LocalDateTime periodEnd,
    double averageTemperature,
    double averageHumidity,
    int averageAirQuality
) {
}

