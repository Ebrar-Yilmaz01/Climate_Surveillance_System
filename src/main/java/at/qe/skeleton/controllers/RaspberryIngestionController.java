package at.qe.skeleton.controllers;

import at.qe.skeleton.dtos.AlertDTO;
import at.qe.skeleton.dtos.AlertReportDTO;
import at.qe.skeleton.dtos.HeartbeatDTO;
import at.qe.skeleton.dtos.LogBatchDTO;
import at.qe.skeleton.dtos.RaspberryConfigDTO;
import at.qe.skeleton.dtos.RaspberryRegistrationDTO;
import at.qe.skeleton.dtos.RaspberryRegistrationResponseDTO;
import at.qe.skeleton.dtos.SensorDataBatchDTO;
import at.qe.skeleton.dtos.SensorDataUploadResponseDTO;
import at.qe.skeleton.dtos.SensorMeasurementDTO;
import at.qe.skeleton.dtos.StatusUpdateDTO;
import at.qe.skeleton.exceptions.EntityNotFoundException;
import at.qe.skeleton.model.Alert;
import at.qe.skeleton.model.ClimateDataPoint;
import at.qe.skeleton.model.MeasurementType;
import at.qe.skeleton.model.Raspberry;
import at.qe.skeleton.model.Tip;
import at.qe.skeleton.model.TipCondition;
import at.qe.skeleton.repositories.AlertRepository;
import at.qe.skeleton.repositories.RaspberryRepository;
import at.qe.skeleton.repositories.TipRepository;
import at.qe.skeleton.services.AlertService;
import at.qe.skeleton.services.ClimateDataPointService;
import at.qe.skeleton.services.OccupancyService;
import at.qe.skeleton.services.RaspberryConfigService;
import at.qe.skeleton.services.ThresholdService;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.responses.ApiResponse;
import io.swagger.v3.oas.annotations.tags.Tag;
import jakarta.validation.Valid;
import lombok.extern.slf4j.Slf4j;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;
import org.springframework.web.server.ResponseStatusException;

import java.time.LocalDateTime;
import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;

/**
 * REST controller accepting ingestion data from raspberry devices.
 *
 * Logs key ingestion events for monitoring.
 */
@Tag(name = "Raspberry Data Controller")
@RestController
@RequestMapping("/api/raspberry")
@Slf4j
public class RaspberryIngestionController {

    private static final String RASPBERRY_NOT_FOUND = "Raspberry not found";

    private final RaspberryRepository raspberryRepository;
    private final ClimateDataPointService climateDataPointService;
    private final ThresholdService thresholdService;
    private final OccupancyService occupancyService;
    private final AlertRepository alertRepository;
    private final AlertService alertService;
    private final TipRepository tipRepository;
    private final RaspberryConfigService raspberryConfigService;

    /**
     * Creates a new raspberry ingestion controller instance.
     *
     * @param repositories repository for raspberry devices
     * @param climateDataPointService service used to persist climate data points
     * @param thresholdService service used for alert evaluation
     * @param occupancyService service used to evaluate privacy mode status
     * @param alertService service used to map and resolve alert tips
     * @param raspberryConfigService service used to build config responses
     */
    public RaspberryIngestionController(RaspberryIngestionRepositories repositories,
                                        ClimateDataPointService climateDataPointService,
                                        ThresholdService thresholdService,
                                        OccupancyService occupancyService,
                                        AlertService alertService,
                                        RaspberryConfigService raspberryConfigService) {
        this.raspberryRepository = repositories.getRaspberryRepository();
        this.climateDataPointService = climateDataPointService;
        this.thresholdService = thresholdService;
        this.occupancyService = occupancyService;
        this.alertRepository = repositories.getAlertRepository();
        this.alertService = alertService;
        this.tipRepository = repositories.getTipRepository();
        this.raspberryConfigService = raspberryConfigService;
    }

    /**
     * Registers a raspberry device and returns an initial configuration snapshot.
     *
     * @param registrationDTO registration payload
     * @return registration response with assigned id and configuration
     */
    @Operation(summary = "Register a raspberry device")
    @ApiResponse(responseCode = "200", description = "Registration completed.")
    @PostMapping("/register")
    public ResponseEntity<RaspberryRegistrationResponseDTO> register(@Valid @RequestBody RaspberryRegistrationDTO registrationDTO) {
        Raspberry raspberry = raspberryRepository.findByDeviceId(registrationDTO.deviceId()).orElseGet(Raspberry::new);
        boolean isNew = raspberry.getId() == null;
        raspberry.setDeviceId(registrationDTO.deviceId());
        if (registrationDTO.roomId() != null) {
            raspberry.setRoomId(registrationDTO.roomId());
        }
        raspberry.setLastHeartbeat(LocalDateTime.now());
        if (raspberry.getStatus() == null) {
            raspberry.setStatus(at.qe.skeleton.model.DeviceStatus.ONLINE);
        }
        Raspberry saved = raspberryRepository.save(raspberry);
        if (isNew) {
            log.info("Raspberry registered via ingestion: id={} deviceId={}", saved.getId(), saved.getDeviceId());
        }
        RaspberryConfigDTO config = raspberryConfigService.buildConfig(saved);
        return ResponseEntity.ok(new RaspberryRegistrationResponseDTO(saved.getId(), config));
    }

    /**
     * Updates the heartbeat timestamp for a raspberry device.
     *
     * On the first heartbeat, a configuration snapshot is returned so the
     * device can apply thresholds and occupancy/privacy settings immediately.
     *
     * @param heartbeatDTO heartbeat payload
     * @return config snapshot on first heartbeat; otherwise an empty response with status {@code 200}
     */
    @Operation(summary = "Submit a raspberry heartbeat")
    @ApiResponse(responseCode = "200", description = "Heartbeat stored, first heartbeat may include config snapshot.")
    @ApiResponse(responseCode = "404", description = "Raspberry device not found.")
    @PostMapping("/heartbeat")
    public ResponseEntity<RaspberryConfigDTO> submitHeartbeat(@Valid @RequestBody HeartbeatDTO heartbeatDTO) {
        Raspberry raspberry = raspberryRepository.findById(heartbeatDTO.raspberryId())
            .orElseThrow(() -> new EntityNotFoundException(RASPBERRY_NOT_FOUND));
        boolean firstHeartbeat = raspberry.getLastHeartbeat() == null;
        raspberry.setLastHeartbeat(heartbeatDTO.timestamp());
        if (heartbeatDTO.status() != null) {
            raspberry.setStatus(heartbeatDTO.status());
        }
        raspberryRepository.save(raspberry);

        if (firstHeartbeat) {
            RaspberryConfigDTO config = raspberryConfigService.buildConfig(raspberry);
            return ResponseEntity.ok(config);
        }

        return ResponseEntity.ok().build();
    }

    /**
     * Accepts a batch of sensor measurements and evaluates thresholds per measurement.
     *
     * @param batch sensor data batch payload
     * @return uploaded ids and active alerts after processing the batch
     */
    @Operation(summary = "Submit sensor data batch")
    @ApiResponse(responseCode = "200", description = "Batch processed and alerts evaluated.")
    @ApiResponse(responseCode = "404", description = "Raspberry device not found.")
    @PostMapping("/sensordata")
    public ResponseEntity<SensorDataUploadResponseDTO> submitSensorData(@Valid @RequestBody SensorDataBatchDTO batch) {
        Raspberry raspberry = raspberryRepository.findById(batch.raspberryId())
            .orElseThrow(() -> new EntityNotFoundException(RASPBERRY_NOT_FOUND));

        List<Long> uploadedIds = new ArrayList<>();
        Map<Long, AlertDTO> activeAlerts = new LinkedHashMap<>();
        for (SensorMeasurementDTO measurement : batch.measurements()) {
            Long roomId = measurement.roomId() != null ? measurement.roomId() : raspberry.getRoomId();
            if (roomId == null) {
                continue;
            }

            boolean privacyActive = occupancyService.isPrivacyActive(roomId);
            if (!privacyActive) {
                ClimateDataPoint dataPoint = new ClimateDataPoint();
                dataPoint.setRoomId(roomId);
                dataPoint.setTimestamp(measurement.timestamp() != null ? measurement.timestamp() : LocalDateTime.now());
                dataPoint.setTemperature(measurement.temperature());
                dataPoint.setHumidity(measurement.humidity());
                dataPoint.setAirQuality(measurement.airQuality());

                climateDataPointService.storeClimateDataPoint(dataPoint)
                    .ifPresent(saved -> uploadedIds.add(saved.getId()));
            }

            List<AlertDTO> alerts = thresholdService.checkThresholds(
                roomId,
                measurement.temperature(),
                measurement.humidity(),
                measurement.airQuality()
            );
            for (AlertDTO alert : alerts) {
                if (alert.id() != null) {
                    activeAlerts.put(alert.id(), alert);
                }
            }
        }

        return ResponseEntity.ok(new SensorDataUploadResponseDTO(uploadedIds, new ArrayList<>(activeAlerts.values())));
    }

    /**
     * Persists a threshold violation alert reported by the raspberry.
     *
     * @param alertReportDTO reported alert payload
     * @return stored alert representation
     */
    @Operation(summary = "Submit a threshold alert")
    @ApiResponse(responseCode = "201", description = "Alert stored.")
    @ApiResponse(responseCode = "400", description = "Invalid alert payload.")
    @PostMapping("/alerts")
    public ResponseEntity<AlertDTO> submitAlert(@Valid @RequestBody AlertReportDTO alertReportDTO) {
        MeasurementType measurementType = resolveMeasurementType(alertReportDTO.measurementType());
        Long tipId = resolveTipId(alertReportDTO, measurementType);

        Alert alert = new Alert();
        alert.setRoomId(alertReportDTO.roomId());
        alert.setMeasurementType(measurementType.name());
        alert.setThreshold(alertReportDTO.threshold());
        alert.setActualValue(alertReportDTO.actualValue());
        alert.setSeverity(alertReportDTO.severity() != null ? alertReportDTO.severity() : "low");
        alert.setStartTime(alertReportDTO.startTime());
        alert.setEndTime(alertReportDTO.endTime());
        alert.setTipId(tipId);

        Alert saved = alertRepository.save(alert);
        log.info("Threshold violation reported: roomId={} measurementType={} actualValue={} threshold={}",
            saved.getRoomId(),
            saved.getMeasurementType(),
            saved.getActualValue(),
            saved.getThreshold());
        return ResponseEntity.status(HttpStatus.CREATED).body(alertService.toDto(saved));
    }

    /**
     * Updates the raspberry status based on the reported state change.
     *
     * @param statusUpdateDTO status update payload
     * @return empty response with status {@code 200}
     */
    @Operation(summary = "Submit a raspberry status update")
    @ApiResponse(responseCode = "200", description = "Status stored.")
    @ApiResponse(responseCode = "404", description = "Raspberry device not found.")
    @PostMapping("/status")
    public ResponseEntity<Void> submitStatus(@Valid @RequestBody StatusUpdateDTO statusUpdateDTO) {
        Raspberry raspberry = raspberryRepository.findById(statusUpdateDTO.raspberryId())
            .orElseThrow(() -> new EntityNotFoundException(RASPBERRY_NOT_FOUND));
        raspberry.setStatus(statusUpdateDTO.status());
        raspberry.setLastHeartbeat(statusUpdateDTO.timestamp());
        raspberryRepository.save(raspberry);
        return ResponseEntity.ok().build();
    }

    /**
     * Accepts a batch of log entries reported by the raspberry.
     *
     * @param logBatchDTO log batch payload
     * @return empty response with status {@code 202}
     */
    @Operation(summary = "Submit raspberry logs")
    @ApiResponse(responseCode = "202", description = "Logs accepted.")
    @PostMapping("/logs")
    public ResponseEntity<Void> submitLogs(@Valid @RequestBody LogBatchDTO logBatchDTO) {
        Raspberry raspberry = raspberryRepository.findById(logBatchDTO.raspberryId())
            .orElseThrow(() -> new EntityNotFoundException(RASPBERRY_NOT_FOUND));
        raspberry.setLastHeartbeat(logBatchDTO.timestamp());
        raspberryRepository.save(raspberry);
        return ResponseEntity.accepted().build();
    }

    private MeasurementType resolveMeasurementType(String measurementType) {
        if (measurementType == null || measurementType.isBlank()) {
            throw new ResponseStatusException(HttpStatus.BAD_REQUEST, "measurementType is required");
        }
        try {
            return MeasurementType.valueOf(measurementType.trim().toUpperCase());
        } catch (IllegalArgumentException ex) {
            throw new ResponseStatusException(HttpStatus.BAD_REQUEST, "measurementType is invalid", ex);
        }
    }

    private Long resolveTipId(AlertReportDTO alertReportDTO, MeasurementType measurementType) {
        if (alertReportDTO.tipId() != null) {
            return alertReportDTO.tipId();
        }

        TipCondition condition = alertReportDTO.actualValue() >= alertReportDTO.threshold()
            ? TipCondition.TOO_HIGH
            : TipCondition.TOO_LOW;

        if (alertReportDTO.tipText() != null && !alertReportDTO.tipText().isBlank()) {
            Tip tip = new Tip();
            tip.setMeasurementType(measurementType.name());
            tip.setCondition(condition.name());
            tip.setMessage(alertReportDTO.tipText());
            return tipRepository.save(tip).getId();
        }

        return alertService.getTipForAlert(measurementType, condition).getId();
    }
}

