package at.qe.skeleton.controllers;

import at.qe.skeleton.dtos.AssignmentDTO;
import at.qe.skeleton.dtos.RaspberryCreateDTO;
import at.qe.skeleton.dtos.RaspberryDTO;
import at.qe.skeleton.dtos.RaspberryUpdateDTO;
import at.qe.skeleton.dtos.SensorStationCreateDTO;
import at.qe.skeleton.dtos.SensorStationDTO;
import at.qe.skeleton.dtos.SensorStationUpdateDTO;
import at.qe.skeleton.model.DeviceStatus;
import at.qe.skeleton.model.Raspberry;
import at.qe.skeleton.model.SensorStation;
import at.qe.skeleton.repositories.RaspberryRepository;
import at.qe.skeleton.repositories.RoomRepository;
import at.qe.skeleton.repositories.SensorStationRepository;
import at.qe.skeleton.services.RaspberryChangeNotifyService;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.responses.ApiResponse;
import io.swagger.v3.oas.annotations.tags.Tag;
import jakarta.validation.Valid;
import lombok.extern.slf4j.Slf4j;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.web.bind.annotation.DeleteMapping;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.PutMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;
import org.springframework.web.server.ResponseStatusException;

import java.util.List;
import java.util.UUID;

/**
 * REST controller for system-admin device management operations.
 *
 * It provides CRUD endpoints for Raspberry and Sensor Station entities and
 * dedicated endpoints to assign devices to rooms and raspberries.
 *
 * Logging is included for registration and status changes.
 */
@Tag(name = "Device Admin Controller")
@RestController
@RequestMapping("/api/admin")
@PreAuthorize("hasAuthority('SYSTEM_ADMIN')")
@Slf4j
public class DeviceAdminController {

    private final RaspberryRepository raspberryRepository;
    private final SensorStationRepository sensorStationRepository;
    private final RoomRepository roomRepository;
    private final RaspberryChangeNotifyService raspberryChangeNotifyService;

    /**
     * Creates a new device admin controller.
     *
     * @param raspberryRepository repository used to persist and query raspberries.
     * @param sensorStationRepository repository used to persist and query sensor stations.
     * @param roomRepository repository used to validate room references.
     */
    public DeviceAdminController(RaspberryRepository raspberryRepository,
                                 SensorStationRepository sensorStationRepository,
                                 RoomRepository roomRepository,
                                 RaspberryChangeNotifyService raspberryChangeNotifyService) {
        this.raspberryRepository = raspberryRepository;
        this.sensorStationRepository = sensorStationRepository;
        this.roomRepository = roomRepository;
        this.raspberryChangeNotifyService = raspberryChangeNotifyService;
    }

    /**
     * Returns all raspberries.
     *
     * @return list of raspberry DTOs.
     */
    @Operation(summary = "Get all raspberries")
    @ApiResponse(responseCode = "200", description = "Raspberries returned.")
    @GetMapping("/raspberries")
    public ResponseEntity<List<RaspberryDTO>> getAllRaspberries() {
        List<RaspberryDTO> raspberries = raspberryRepository.findAll().stream()
            .map(this::mapRaspberry)
            .toList();
        return ResponseEntity.ok(raspberries);
    }

    /**
     * Creates a new raspberry with an auto-generated device identifier.
     *
     * @param raspberryCreateDTO payload used to create the raspberry.
     * @return created raspberry DTO.
     */
    @Operation(summary = "Create raspberry")
    @ApiResponse(responseCode = "201", description = "Raspberry created.")
    @PostMapping("/raspberries")
    public ResponseEntity<RaspberryDTO> createRaspberry(@Valid @RequestBody RaspberryCreateDTO raspberryCreateDTO) {
        Raspberry raspberry = new Raspberry();
        raspberry.setDeviceId(generateUniqueRaspberryDeviceId());
        raspberry.setName(raspberryCreateDTO.name());
        raspberry.setStatus(raspberryCreateDTO.status() == null ? DeviceStatus.OFFLINE : raspberryCreateDTO.status());
        raspberry.setNotifyBaseUrl(raspberryCreateDTO.notifyBaseUrl());

        Raspberry savedRaspberry = raspberryRepository.save(raspberry);
        log.info("Raspberry registered: id={} deviceId={} name={}", savedRaspberry.getId(), savedRaspberry.getDeviceId(), savedRaspberry.getName());
        return ResponseEntity.status(HttpStatus.CREATED).body(mapRaspberry(savedRaspberry));
    }

    /**
     * Updates an existing raspberry.
     *
     * @param id id of the raspberry to update.
     * @param raspberryUpdateDTO payload containing updated values.
     * @return updated raspberry DTO.
     */
    @Operation(summary = "Update raspberry")
    @ApiResponse(responseCode = "200", description = "Raspberry updated.")
    @ApiResponse(responseCode = "404", description = "Raspberry not found.")
    @PutMapping("/raspberries/{id}")
    public ResponseEntity<RaspberryDTO> updateRaspberry(@PathVariable Long id,
                                                        @Valid @RequestBody RaspberryUpdateDTO raspberryUpdateDTO) {
        Raspberry existingRaspberry = loadExistingRaspberryOrThrow(id);
        existingRaspberry.setName(raspberryUpdateDTO.name());
        if (raspberryUpdateDTO.status() != null) {
            existingRaspberry.setStatus(raspberryUpdateDTO.status());
        }
        existingRaspberry.setLastHeartbeat(raspberryUpdateDTO.lastHeartbeat());
        existingRaspberry.setNotifyBaseUrl(raspberryUpdateDTO.notifyBaseUrl());

        Raspberry savedRaspberry = raspberryRepository.save(existingRaspberry);
        if (savedRaspberry.getRoomId() != null) {
            raspberryChangeNotifyService.notifyConfigForRoom(savedRaspberry.getRoomId());
        }
        return ResponseEntity.ok(mapRaspberry(savedRaspberry));
    }

    /**
     * Deletes an existing raspberry.
     *
     * @param id id of the raspberry to delete.
     * @return empty response with status {@code 204}.
     */
    @Operation(summary = "Delete raspberry")
    @ApiResponse(responseCode = "204", description = "Raspberry deleted.")
    @ApiResponse(responseCode = "404", description = "Raspberry not found.")
    @DeleteMapping("/raspberries/{id}")
    public ResponseEntity<Void> deleteRaspberry(@PathVariable Long id) {
        Raspberry existingRaspberry = loadExistingRaspberryOrThrow(id);
        raspberryRepository.delete(existingRaspberry);
        return ResponseEntity.noContent().build();
    }

    /**
     * Assigns or clears the room of an existing raspberry.
     *
     * @param id id of the raspberry to assign.
     * @param assignmentDTO payload containing the target room id.
     * @return updated raspberry DTO.
     */
    @Operation(summary = "Assign room to raspberry")
    @ApiResponse(responseCode = "200", description = "Room assignment updated.")
    @ApiResponse(responseCode = "404", description = "Raspberry or room not found.")
    @PutMapping("/raspberries/{id}/room")
    public ResponseEntity<RaspberryDTO> assignRaspberryRoom(@PathVariable Long id,
                                                            @Valid @RequestBody AssignmentDTO assignmentDTO) {
        Raspberry existingRaspberry = loadExistingRaspberryOrThrow(id);

        if (assignmentDTO.roomId() != null && roomRepository.findById(assignmentDTO.roomId()).isEmpty()) {
            throw new ResponseStatusException(HttpStatus.NOT_FOUND, "Room not found");
        }

        existingRaspberry.setRoomId(assignmentDTO.roomId());
        Raspberry savedRaspberry = raspberryRepository.save(existingRaspberry);
        raspberryChangeNotifyService.notifyConfigForRaspberry(savedRaspberry.getId());
        return ResponseEntity.ok(mapRaspberry(savedRaspberry));
    }

    /**
     * Returns all sensor stations.
     *
     * @return list of sensor station DTOs.
     */
    @Operation(summary = "Get all sensor stations")
    @ApiResponse(responseCode = "200", description = "Sensor stations returned.")
    @GetMapping("/sensorstations")
    public ResponseEntity<List<SensorStationDTO>> getAllSensorStations() {
        List<SensorStationDTO> sensorStations = sensorStationRepository.findAll().stream()
            .map(this::mapSensorStation)
            .toList();
        return ResponseEntity.ok(sensorStations);
    }

    /**
     * Creates a new sensor station with an auto-generated device identifier.
     *
     * @param sensorStationCreateDTO payload used to create the sensor station.
     * @return created sensor station DTO.
     */
    @Operation(summary = "Create sensor station")
    @ApiResponse(responseCode = "201", description = "Sensor station created.")
    @PostMapping("/sensorstations")
    public ResponseEntity<SensorStationDTO> createSensorStation(
        @Valid @RequestBody SensorStationCreateDTO sensorStationCreateDTO) {
        SensorStation sensorStation = new SensorStation();
        sensorStation.setDeviceId(generateUniqueSensorStationDeviceId());
        sensorStation.setName(sensorStationCreateDTO.name());
        sensorStation.setStatus(sensorStationCreateDTO.status() == null ? DeviceStatus.OFFLINE : sensorStationCreateDTO.status());

        SensorStation savedSensorStation = sensorStationRepository.save(sensorStation);
        log.info("Sensor station registered: id={} deviceId={} name={}", savedSensorStation.getId(), savedSensorStation.getDeviceId(), savedSensorStation.getName());
        return ResponseEntity.status(HttpStatus.CREATED).body(mapSensorStation(savedSensorStation));
    }

    /**
     * Updates an existing sensor station.
     *
     * @param id id of the sensor station to update.
     * @param sensorStationUpdateDTO payload containing updated values.
     * @return updated sensor station DTO.
     */
    @Operation(summary = "Update sensor station")
    @ApiResponse(responseCode = "200", description = "Sensor station updated.")
    @ApiResponse(responseCode = "404", description = "Sensor station not found.")
    @PutMapping("/sensorstations/{id}")
    public ResponseEntity<SensorStationDTO> updateSensorStation(@PathVariable Long id,
                                                                @Valid @RequestBody SensorStationUpdateDTO sensorStationUpdateDTO) {
        SensorStation existingSensorStation = loadExistingSensorStationOrThrow(id);
        DeviceStatus previousStatus = existingSensorStation.getStatus();
        existingSensorStation.setName(sensorStationUpdateDTO.name());
        if (sensorStationUpdateDTO.status() != null) {
            existingSensorStation.setStatus(sensorStationUpdateDTO.status());
        }

        SensorStation savedSensorStation = sensorStationRepository.save(existingSensorStation);
        logSensorStationStatusChange(savedSensorStation, previousStatus);
        return ResponseEntity.ok(mapSensorStation(savedSensorStation));
    }

    /**
     * Deletes an existing sensor station.
     *
     * @param id id of the sensor station to delete.
     * @return empty response with status {@code 204}.
     */
    @Operation(summary = "Delete sensor station")
    @ApiResponse(responseCode = "204", description = "Sensor station deleted.")
    @ApiResponse(responseCode = "404", description = "Sensor station not found.")
    @DeleteMapping("/sensorstations/{id}")
    public ResponseEntity<Void> deleteSensorStation(@PathVariable Long id) {
        SensorStation existingSensorStation = loadExistingSensorStationOrThrow(id);
        sensorStationRepository.delete(existingSensorStation);
        return ResponseEntity.noContent().build();
    }

    /**
     * Assigns or clears the raspberry relation for an existing sensor station.
     *
     * @param id id of the sensor station to assign.
     * @param assignmentDTO payload containing the target raspberry id.
     * @return updated sensor station DTO.
     */
    @Operation(summary = "Assign raspberry to sensor station")
    @ApiResponse(responseCode = "200", description = "Raspberry assignment updated.")
    @ApiResponse(responseCode = "404", description = "Sensor station or raspberry not found.")
    @PostMapping("/sensorstations/{id}/assign")
    public ResponseEntity<SensorStationDTO> assignSensorStationToRaspberry(@PathVariable Long id,
                                                                            @Valid @RequestBody AssignmentDTO assignmentDTO) {
        SensorStation existingSensorStation = loadExistingSensorStationOrThrow(id);

        if (assignmentDTO.raspberryId() != null && raspberryRepository.findById(assignmentDTO.raspberryId()).isEmpty()) {
            throw new ResponseStatusException(HttpStatus.NOT_FOUND, "Raspberry not found");
        }

        existingSensorStation.setRaspberryId(assignmentDTO.raspberryId());
        SensorStation savedSensorStation = sensorStationRepository.save(existingSensorStation);
        if (savedSensorStation.getRaspberryId() != null) {
            raspberryChangeNotifyService.notifyConfigForRaspberry(savedSensorStation.getRaspberryId());
        }
        return ResponseEntity.ok(mapSensorStation(savedSensorStation));
    }

    /**
     * Assigns or clears the room relation for an existing sensor station.
     *
     * @param id id of the sensor station to assign.
     * @param assignmentDTO payload containing the target room id.
     * @return updated sensor station DTO.
     */
    @Operation(summary = "Assign room to sensor station")
    @ApiResponse(responseCode = "200", description = "Room assignment updated.")
    @ApiResponse(responseCode = "404", description = "Sensor station or room not found.")
    @PutMapping("/sensorstations/{id}/room")
    public ResponseEntity<SensorStationDTO> assignSensorStationRoom(@PathVariable Long id,
                                                                     @Valid @RequestBody AssignmentDTO assignmentDTO) {
        SensorStation existingSensorStation = loadExistingSensorStationOrThrow(id);

        if (assignmentDTO.roomId() != null && roomRepository.findById(assignmentDTO.roomId()).isEmpty()) {
            throw new ResponseStatusException(HttpStatus.NOT_FOUND, "Room not found");
        }

        existingSensorStation.setRoomId(assignmentDTO.roomId());
        SensorStation savedSensorStation = sensorStationRepository.save(existingSensorStation);
        if (savedSensorStation.getRaspberryId() != null) {
            raspberryChangeNotifyService.notifyConfigForRaspberry(savedSensorStation.getRaspberryId());
        }
        return ResponseEntity.ok(mapSensorStation(savedSensorStation));
    }

    /**
     * Maps a raspberry entity to a raspberry DTO.
     *
     * @param raspberry entity to map.
     * @return mapped raspberry DTO.
     */
    private RaspberryDTO mapRaspberry(Raspberry raspberry) {
        return new RaspberryDTO(
            raspberry.getId(),
            raspberry.getDeviceId(),
            raspberry.getName(),
            raspberry.getRoomId(),
            raspberry.getStatus(),
            raspberry.getLastHeartbeat(),
            raspberry.getNotifyBaseUrl()
        );
    }

    /**
     * Maps a sensor station entity to a sensor station DTO.
     *
     * @param sensorStation entity to map.
     * @return mapped sensor station DTO.
     */
    private SensorStationDTO mapSensorStation(SensorStation sensorStation) {
        return new SensorStationDTO(
            sensorStation.getId(),
            sensorStation.getDeviceId(),
            sensorStation.getName(),
            sensorStation.getRoomId(),
            sensorStation.getRaspberryId(),
            sensorStation.getStatus()
        );
    }

    /**
     * Loads a raspberry or throws a 404 error.
     *
     * @param id id of the requested raspberry.
     * @return existing raspberry.
     */
    private Raspberry loadExistingRaspberryOrThrow(Long id) {
        return raspberryRepository.findById(id)
            .orElseThrow(() -> new ResponseStatusException(HttpStatus.NOT_FOUND, "Raspberry not found"));
    }

    /**
     * Loads a sensor station or throws a 404 error.
     *
     * @param id id of the requested sensor station.
     * @return existing sensor station.
     */
    private SensorStation loadExistingSensorStationOrThrow(Long id) {
        return sensorStationRepository.findById(id)
            .orElseThrow(() -> new ResponseStatusException(HttpStatus.NOT_FOUND, "Sensor station not found"));
    }

    /**
     * Generates a unique raspberry device identifier with prefix {@code RPI-}.
     *
     * @return unique raspberry device id.
     */
    private String generateUniqueRaspberryDeviceId() {
        String candidate;
        do {
            candidate = "RPI-" + UUID.randomUUID().toString().toUpperCase();
        } while (raspberryRepository.findByDeviceId(candidate).isPresent());
        return candidate;
    }

    /**
     * Generates a unique sensor station device identifier with prefix {@code SS-}.
     *
     * @return unique sensor station device id.
     */
    private String generateUniqueSensorStationDeviceId() {
        String candidate;
        do {
            candidate = "SS-" + UUID.randomUUID().toString().substring(0, 8).toUpperCase();
        } while (sensorStationRepository.findByDeviceId(candidate).isPresent());
        return candidate;
    }

    /**
     * Logs sensor station online or offline transitions at warning level.
     *
     * @param sensorStation saved sensor station
     * @param previousStatus status before the update
     */
    private void logSensorStationStatusChange(SensorStation sensorStation, DeviceStatus previousStatus) {
        DeviceStatus currentStatus = sensorStation.getStatus();
        if (currentStatus == null || currentStatus == previousStatus) {
            return;
        }
        if (currentStatus == DeviceStatus.OFFLINE || currentStatus == DeviceStatus.ONLINE) {
            log.warn("Sensor station status changed: id={} deviceId={} status={}", sensorStation.getId(), sensorStation.getDeviceId(), currentStatus);
        }
    }
}
