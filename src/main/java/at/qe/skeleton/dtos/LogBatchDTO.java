package at.qe.skeleton.dtos;

import jakarta.validation.constraints.NotNull;

import java.time.LocalDateTime;
import java.util.List;

/**
 * Data transfer object representing a batch of log lines reported by a raspberry.
 *
 * @param raspberryId database identifier of the raspberry device
 * @param timestamp timestamp when the log batch was created
 * @param entries log entries included in this batch
 */
public record LogBatchDTO(
    @NotNull
    Long raspberryId,
    @NotNull
    LocalDateTime timestamp,
    @NotNull
    List<String> entries
) {
}

