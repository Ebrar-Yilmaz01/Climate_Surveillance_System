package at.qe.skeleton.dtos;

import at.qe.skeleton.model.RoomType;

import java.time.LocalDateTime;

/**
 * Data transfer object representing a room with its latest climate values.
 *
 * @param roomId room identifier
 * @param roomName display name of the room
 * @param roomType type of room (OFFICE or COMMON)
 * @param floor floor level of the room
 * @param timestamp timestamp of the latest returned measurement, may be {@code null}
 * @param temperature the latest measured temperature, may be {@code null}
 * @param humidity the latest measured humidity, may be {@code null}
 * @param airQuality the latest measured air-quality value, may be {@code null}
 * @param privacyModeActive current privacy-mode status for the room
 */
public record RoomSummaryDTO(
    Long roomId,
    String roomName,
    RoomType roomType,
    int floor,
    LocalDateTime timestamp,
    Double temperature,
    Double humidity,
    Integer airQuality,
    boolean privacyModeActive
) {
}

