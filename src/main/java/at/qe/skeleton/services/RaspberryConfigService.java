package at.qe.skeleton.services;

import at.qe.skeleton.dtos.RaspberryConfigDTO;
import at.qe.skeleton.dtos.RoomOccupancyDTO;
import at.qe.skeleton.dtos.SensorStationAssignmentDTO;
import at.qe.skeleton.dtos.ThresholdConfigDTO;
import at.qe.skeleton.model.Raspberry;
import at.qe.skeleton.model.Room;
import at.qe.skeleton.model.SensorStation;
import at.qe.skeleton.model.ThresholdConfig;
import at.qe.skeleton.repositories.RoomRepository;
import at.qe.skeleton.repositories.SensorStationRepository;
import at.qe.skeleton.repositories.ThresholdConfigRepository;
import org.springframework.stereotype.Service;

import java.util.List;

/**
 * Service responsible for assembling configuration snapshots for raspberry devices.
 */
@Service
public class RaspberryConfigService {

    private final ThresholdConfigRepository thresholdConfigRepository;
    private final SensorStationRepository sensorStationRepository;
    private final RoomRepository roomRepository;
    private final OccupancyService occupancyService;

    /**
     * Creates a new configuration service instance.
     *
     * @param thresholdConfigRepository repository for threshold configurations
     * @param sensorStationRepository repository for sensor station assignments
     * @param roomRepository repository for room metadata
     * @param occupancyService service used to compute occupancy and privacy state
     */
    public RaspberryConfigService(ThresholdConfigRepository thresholdConfigRepository,
                                  SensorStationRepository sensorStationRepository,
                                  RoomRepository roomRepository,
                                  OccupancyService occupancyService) {
        this.thresholdConfigRepository = thresholdConfigRepository;
        this.sensorStationRepository = sensorStationRepository;
        this.roomRepository = roomRepository;
        this.occupancyService = occupancyService;
    }

    /**
     * Builds a configuration snapshot for the provided raspberry.
     *
     * @param raspberry raspberry device
     * @return configuration snapshot, or {@code null} when the raspberry has no room
     */
    public RaspberryConfigDTO buildConfig(Raspberry raspberry) {
        if (raspberry == null || raspberry.getRoomId() == null) {
            return null;
        }

        Long roomId = raspberry.getRoomId();
        ThresholdConfigDTO thresholds = thresholdConfigRepository.findByRoomId(roomId)
            .map(this::mapThreshold)
            .orElse(null);

        List<SensorStationAssignmentDTO> sensorStations = sensorStationRepository.findByRaspberryId(raspberry.getId()).stream()
            .map(this::mapSensorStation)
            .toList();

        RoomOccupancyDTO occupancy = buildOccupancy(roomId);

        return new RaspberryConfigDTO(
            roomId,
            thresholds,
            sensorStations,
            occupancy,
            null,
            null,
            occupancy.privacyActive()
        );
    }

    private RoomOccupancyDTO buildOccupancy(Long roomId) {
        Room room = roomRepository.findById(roomId).orElse(null);
        Integer minOccupancy = room != null ? room.getMinOccupancy() : null;
        int currentOccupancy = occupancyService.calculateCurrentOccupancy(roomId);
        boolean privacyActive = occupancyService.isPrivacyActive(roomId);
        return new RoomOccupancyDTO(roomId, minOccupancy, currentOccupancy, privacyActive);
    }

    private ThresholdConfigDTO mapThreshold(ThresholdConfig thresholdConfig) {
        return new ThresholdConfigDTO(
            thresholdConfig.getRoomId(),
            thresholdConfig.getTemperatureMax(),
            thresholdConfig.getTemperatureMin(),
            thresholdConfig.getHumidityMax(),
            thresholdConfig.getHumidityMin(),
            thresholdConfig.getAirQualityMax(),
            thresholdConfig.getAirQualityMin()
        );
    }

    private SensorStationAssignmentDTO mapSensorStation(SensorStation sensorStation) {
        return new SensorStationAssignmentDTO(
            sensorStation.getDeviceId(),
            sensorStation.getRoomId(),
            sensorStation.getRaspberryId(),
            sensorStation.getName(),
            sensorStation.getStatus()
        );
    }
}


