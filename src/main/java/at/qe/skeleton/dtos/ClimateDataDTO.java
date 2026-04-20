package at.qe.skeleton.dtos;

import java.time.LocalDateTime;

/**
 * Data transfer object representing the latest climate state for one room.
 *
 * @param roomId room identifier the measurement belongs to.
 * @param roomName display name of the room.
 * @param timestamp timestamp of the returned measurement.
 * @param temperature measured room temperature.
 * @param humidity measured room humidity.
 * @param airQuality measured room air-quality value.
 * @param privacyMode indicates whether privacy mode was active for the measurement.
 */
public record ClimateDataDTO(
    Long roomId,
    String roomName,
    LocalDateTime timestamp,
    Double temperature,
    Double humidity,
    Integer airQuality,
    boolean privacyMode
) {
}

