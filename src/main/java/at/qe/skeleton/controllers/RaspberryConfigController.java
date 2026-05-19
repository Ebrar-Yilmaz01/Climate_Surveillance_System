package at.qe.skeleton.controllers;

import at.qe.skeleton.dtos.ConfigStatusDTO;
import at.qe.skeleton.dtos.NotificationDTO;
import at.qe.skeleton.dtos.RaspberryConfigDTO;
import at.qe.skeleton.dtos.RoomOccupancyDTO;
import at.qe.skeleton.dtos.SensorStationAssignmentDTO;
import at.qe.skeleton.dtos.ThresholdConfigDTO;
import at.qe.skeleton.model.Raspberry;
import at.qe.skeleton.model.Room;
import at.qe.skeleton.model.SensorStation;
import at.qe.skeleton.model.ThresholdConfig;
import at.qe.skeleton.repositories.RaspberryRepository;
import at.qe.skeleton.repositories.RoomRepository;
import at.qe.skeleton.repositories.SensorStationRepository;
import at.qe.skeleton.repositories.ThresholdConfigRepository;
import at.qe.skeleton.services.OccupancyService;
import at.qe.skeleton.services.RaspberryConfigService;
import at.qe.skeleton.services.RaspberryUpdateService;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.responses.ApiResponse;
import io.swagger.v3.oas.annotations.tags.Tag;
import jakarta.validation.Valid;
import lombok.extern.slf4j.Slf4j;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;
import org.springframework.web.server.ResponseStatusException;

import java.time.LocalDateTime;
import java.util.List;

/**
 * REST controller exposing configuration endpoints for Raspberry Pi clients.
 *
 * Logs configuration update notifications for monitoring.
 */
@Tag(name = "Raspberry Config Controller")
@RestController
@RequestMapping("/raspberry/api")
@Slf4j
public class RaspberryConfigController {

    private final RaspberryRepository raspberryRepository;
    private final SensorStationRepository sensorStationRepository;
    private final ThresholdConfigRepository thresholdConfigRepository;
    private final RoomRepository roomRepository;
    private final OccupancyService occupancyService;
    private final RaspberryConfigService raspberryConfigService;
    private final RaspberryUpdateService raspberryUpdateService;

    /**
     * Creates a new raspberry configuration controller.
     *
     * @param raspberryRepository repository used to resolve raspberries
     * @param sensorStationRepository repository used to load sensor stations
     * @param thresholdConfigRepository repository used to load threshold configurations
     * @param roomRepository repository used to load room metadata
     * @param occupancyService service used to compute room occupancy and privacy status
     * @param raspberryConfigService service used to assemble configuration bundles
     * @param raspberryUpdateService service used to record raspberry update notifications
     */
    public RaspberryConfigController(RaspberryRepository raspberryRepository,
                                     SensorStationRepository sensorStationRepository,
                                     ThresholdConfigRepository thresholdConfigRepository,
                                     RoomRepository roomRepository,
                                     OccupancyService occupancyService,
                                     RaspberryConfigService raspberryConfigService,
                                     RaspberryUpdateService raspberryUpdateService) {
        this.raspberryRepository = raspberryRepository;
        this.sensorStationRepository = sensorStationRepository;
        this.thresholdConfigRepository = thresholdConfigRepository;
        this.roomRepository = roomRepository;
        this.occupancyService = occupancyService;
        this.raspberryConfigService = raspberryConfigService;
        this.raspberryUpdateService = raspberryUpdateService;
    }

    /**
     * Notifies a raspberry that configuration was updated.
     *
     * @param notificationDTO payload containing the target raspberry device id
     * @return empty response with status {@code 202}
     */
    @Operation(summary = "Notify raspberry about configuration update")
    @ApiResponse(responseCode = "202", description = "Notification accepted.")
    @ApiResponse(responseCode = "404", description = "Raspberry not found.")
    @PostMapping("/notify/update")
    public ResponseEntity<Void> notifyUpdate(@Valid @RequestBody NotificationDTO notificationDTO) {
        Raspberry raspberry = loadRaspberryOrThrow(notificationDTO.raspberryDeviceId(), null);
        raspberryUpdateService.recordUpdate(raspberry, notificationDTO.updatedAt());
        log.info("Config update sent to raspberry: id={} deviceId={} updatedAt={}",
            raspberry.getId(),
            raspberry.getDeviceId(),
            notificationDTO.updatedAt());
        return ResponseEntity.accepted().build();
    }

    /**
     * Returns the current threshold configuration for the raspberry room.
     *
     * @param deviceId raspberry device identifier
     * @param raspberryId raspberry database identifier
     * @return list with the configured threshold DTO
     */
    @Operation(summary = "Get thresholds for raspberry rooms")
    @ApiResponse(responseCode = "200", description = "Thresholds returned.")
    @ApiResponse(responseCode = "404", description = "Raspberry or threshold configuration not found.")
    @GetMapping("/thresholds")
    public ResponseEntity<List<ThresholdConfigDTO>> getThresholds(@RequestParam(required = false) String deviceId,
                                                                  @RequestParam(required = false) Long raspberryId) {
        Raspberry raspberry = loadRaspberryOrThrow(deviceId, raspberryId);
        Long roomId = requireRoomId(raspberry);
        ThresholdConfig thresholdConfig = thresholdConfigRepository.findByRoomId(roomId)
            .orElseThrow(() -> new ResponseStatusException(HttpStatus.NOT_FOUND, "Threshold configuration not found"));
        return ResponseEntity.ok(List.of(mapThreshold(thresholdConfig)));
    }

    /**
     * Returns the sensor stations assigned to the raspberry.
     *
     * @param deviceId raspberry device identifier
     * @param raspberryId raspberry database identifier
     * @return list of sensor station assignments
     */
    @Operation(summary = "Get sensor stations assigned to a raspberry")
    @ApiResponse(responseCode = "200", description = "Sensor stations returned.")
    @ApiResponse(responseCode = "404", description = "Raspberry not found.")
    @GetMapping({"/sensorstations", "/sensor-stations"})
    public ResponseEntity<List<SensorStationAssignmentDTO>> getSensorStations(@RequestParam(required = false) String deviceId,
                                                                              @RequestParam(required = false) Long raspberryId) {
        Raspberry raspberry = loadRaspberryOrThrow(deviceId, raspberryId);
        List<SensorStationAssignmentDTO> assignments = sensorStationRepository.findByRaspberryId(raspberry.getId()).stream()
            .map(this::mapSensorStation)
            .toList();
        return ResponseEntity.ok(assignments);
    }

    /**
     * Returns the current room occupancy for the raspberry room.
     *
     * @param deviceId raspberry device identifier
     * @param raspberryId raspberry database identifier
     * @return occupancy DTO list for the assigned room
     */
    @Operation(summary = "Get current room occupancy for raspberry")
    @ApiResponse(responseCode = "200", description = "Occupancy returned.")
    @ApiResponse(responseCode = "404", description = "Raspberry not found.")
    @GetMapping("/occupancy")
    public ResponseEntity<List<RoomOccupancyDTO>> getOccupancy(@RequestParam(required = false) String deviceId,
                                                               @RequestParam(required = false) Long raspberryId) {
        Raspberry raspberry = loadRaspberryOrThrow(deviceId, raspberryId);
        Long roomId = requireRoomId(raspberry);
        int occupancy = occupancyService.calculateCurrentOccupancy(roomId);
        boolean privacyModeActive = occupancyService.isPrivacyActive(roomId);
        Integer minOccupancy = roomRepository.findById(roomId).map(Room::getMinOccupancy).orElse(null);
        return ResponseEntity.ok(List.of(new RoomOccupancyDTO(roomId, minOccupancy, occupancy, privacyModeActive)));
    }

    /**
     * Returns the full configuration bundle for a raspberry.
     *
     * @param deviceId raspberry device identifier
     * @param raspberryId raspberry database identifier
     * @return bundled configuration DTO
     */
    @Operation(summary = "Get full configuration for raspberry")
    @ApiResponse(responseCode = "200", description = "Configuration returned.")
    @ApiResponse(responseCode = "404", description = "Raspberry not found.")
    @GetMapping("/config")
    public ResponseEntity<RaspberryConfigDTO> getConfig(@RequestParam(required = false) String deviceId,
                                                        @RequestParam(required = false) Long raspberryId) {
        Raspberry raspberry = loadRaspberryOrThrow(deviceId, raspberryId);
        requireRoomId(raspberry);
        RaspberryConfigDTO response = raspberryConfigService.buildConfig(raspberry);
        return ResponseEntity.ok(response);
    }

    /**
     * Confirms that the configuration has been applied on the raspberry.
     *
     * @param configStatusDTO status payload from the raspberry
     * @return empty response with status {@code 200}
     */
    @Operation(summary = "Confirm config applied on raspberry")
    @ApiResponse(responseCode = "200", description = "Status accepted.")
    @ApiResponse(responseCode = "404", description = "Raspberry not found.")
    @PostMapping("/config/status")
    public ResponseEntity<Void> confirmConfigStatus(@Valid @RequestBody ConfigStatusDTO configStatusDTO) {
        Raspberry raspberry = loadRaspberryOrThrow(configStatusDTO.raspberryDeviceId(), null);
        raspberry.setLastHeartbeat(configStatusDTO.appliedAt() != null ? configStatusDTO.appliedAt() : LocalDateTime.now());
        if (configStatusDTO.status() != null) {
            raspberry.setStatus(configStatusDTO.status());
        }
        raspberryRepository.save(raspberry);
        return ResponseEntity.ok().build();
    }

    /**
     * Resolves a raspberry by device identifier or database identifier.
     *
     * @param deviceId device identifier
     * @param raspberryId database identifier
     * @return existing raspberry
     */
    private Raspberry loadRaspberryOrThrow(String deviceId, Long raspberryId) {
        if (raspberryId != null) {
            return raspberryRepository.findById(raspberryId)
                .orElseThrow(() -> new ResponseStatusException(HttpStatus.NOT_FOUND, "Raspberry not found"));
        }
        if (deviceId == null || deviceId.isBlank()) {
            throw new ResponseStatusException(HttpStatus.BAD_REQUEST, "deviceId or raspberryId is required");
        }
        return raspberryRepository.findByDeviceId(deviceId)
            .orElseThrow(() -> new ResponseStatusException(HttpStatus.NOT_FOUND, "Raspberry not found"));
    }

    /**
     * Resolves the assigned room id or fails if none is set.
     *
     * @param raspberry raspberry entity
     * @return room identifier
     */
    private Long requireRoomId(Raspberry raspberry) {
        if (raspberry.getRoomId() == null) {
            throw new ResponseStatusException(HttpStatus.NOT_FOUND, "Raspberry is not assigned to a room");
        }
        return raspberry.getRoomId();
    }

    /**
     * Maps a threshold configuration to its DTO representation.
     *
     * @param thresholdConfig threshold entity
     * @return mapped threshold DTO
     */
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

    /**
     * Maps a sensor station to its assignment DTO representation.
     *
     * @param sensorStation sensor station entity
     * @return mapped assignment DTO
     */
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
