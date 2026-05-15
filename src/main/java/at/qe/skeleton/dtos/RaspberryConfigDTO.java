package at.qe.skeleton.dtos;

import java.util.List;

/**
 * Data transfer object bundling raspberry configuration data for pull requests.
 *
 * @param roomId room identifier assigned to the raspberry.
 * @param thresholds threshold configuration for the assigned room.
 * @param sensorStations list of sensor stations assigned to the raspberry.
 * @param occupancy current occupancy and privacy status for the room.
 * @param measurementInterval optional measurement interval in seconds.
 * @param uploadInterval optional upload interval in seconds.
 * @param privacyMode current privacy mode state for the room.
 */
public record RaspberryConfigDTO(
    Long roomId,
    ThresholdConfigDTO thresholds,
    List<SensorStationAssignmentDTO> sensorStations,
    RoomOccupancyDTO occupancy,
    Integer measurementInterval,
    Integer uploadInterval,
    Boolean privacyMode
) {
}

