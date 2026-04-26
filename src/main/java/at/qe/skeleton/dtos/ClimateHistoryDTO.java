package at.qe.skeleton.dtos;

import java.time.LocalDateTime;
import java.util.List;

/**
 * Data transfer object representing a climate history query result for one room.
 *
 * @param roomId room identifier the history belongs to.
 * @param from inclusive lower timestamp bound.
 * @param to inclusive upper timestamp bound.
 * @param granularity aggregation granularity applied to the data points.
 * @param points ordered climate samples matching the query window.
 */
public record ClimateHistoryDTO(
    Long roomId,
    LocalDateTime from,
    LocalDateTime to,
    String granularity,
    List<ClimateDataPointDTO> points
) {
}

