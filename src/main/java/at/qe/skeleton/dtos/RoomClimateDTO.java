package at.qe.skeleton.dtos;

import at.qe.skeleton.model.RoomType;

import java.time.LocalDateTime;

/**
 * Data transfer object representing a room with its latest climate readings for building admins.
 *
 * @param roomId room identifier
 * @param roomName display name of the room
 * @param roomType type of room (OFFICE or COMMON)
 * @param departmentId identifier of the department the room belongs to
 * @param floor floor level of the room
 * @param timestamp timestamp of the latest available measurement, may be {@code null}
 * @param temperature latest measured temperature, may be {@code null}
 * @param humidity latest measured humidity, may be {@code null}
 * @param airQuality latest measured air-quality value, may be {@code null}
 * @param privacyModeActive current privacy-mode status for the room
 */
public record RoomClimateDTO(
    Long roomId,
    String roomName,
    RoomType roomType,
    Long departmentId,
    int floor,
    LocalDateTime timestamp,
    Double temperature,
    Double humidity,
    Integer airQuality,
    boolean privacyModeActive
) {
}

