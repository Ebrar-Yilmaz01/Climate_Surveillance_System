package at.qe.skeleton.dtos;

import jakarta.validation.constraints.NotNull;

import java.time.LocalDateTime;

/**
 * Data transfer object representing one sensor station measurement.
 *
 * @param localId raspberry-local measurement identifier
 * @param sensorStationId sensor station device identifier
 * @param roomId room identifier where the measurement was taken
 * @param temperature measured temperature value
 * @param humidity measured humidity value
 * @param airQuality measured air-quality value
 * @param timestamp timestamp when the measurement was recorded
 */
public record SensorMeasurementDTO(
    @NotNull
    Integer localId,
    @NotNull
    String sensorStationId,
    @NotNull
    Long roomId,
    @NotNull
    Double temperature,
    @NotNull
    Double humidity,
    @NotNull
    Integer airQuality,
    @NotNull
    LocalDateTime timestamp
) {
}

