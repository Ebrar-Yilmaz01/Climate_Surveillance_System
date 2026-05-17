package at.qe.skeleton.dtos;

import jakarta.validation.constraints.NotNull;

import java.util.List;

/**
 * Data transfer object representing a batch of sensor measurements sent by a raspberry.
 *
 * @param raspberryId raspberry identifier submitting the batch
 * @param measurements list of measurements included in the batch
 */
public record SensorDataBatchDTO(
    @NotNull
    Long raspberryId,
    @NotNull
    List<SensorMeasurementDTO> measurements
) {
}

