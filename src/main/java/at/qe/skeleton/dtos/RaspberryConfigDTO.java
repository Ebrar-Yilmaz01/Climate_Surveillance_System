package at.qe.skeleton.dtos;

import java.time.LocalDateTime;
import java.util.List;

/**
 * Data transfer object bundling raspberry configuration data for pull requests.
 *
 * @param raspberryDeviceId device identifier of the raspberry.
 * @param roomId room identifier assigned to the raspberry.
 * @param thresholds list of threshold configurations for the assigned room.
 * @param sensorStations list of sensor stations assigned to the raspberry.
 * @param occupancy current occupancy and privacy status for the room.
 * @param generatedAt timestamp when this configuration snapshot was generated.
 */
public record RaspberryConfigDTO(
    String raspberryDeviceId,
    Long roomId,
    List<ThresholdConfigDTO> thresholds,
    List<SensorStationAssignmentDTO> sensorStations,
    RoomOccupancyDTO occupancy,
    LocalDateTime generatedAt
) {
}

