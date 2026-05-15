package at.qe.skeleton.controllers;

import at.qe.skeleton.dtos.AlertDTO;
import at.qe.skeleton.dtos.SensorDataBatchDTO;
import at.qe.skeleton.dtos.SensorMeasurementDTO;
import at.qe.skeleton.model.ClimateDataPoint;
import at.qe.skeleton.model.Raspberry;
import at.qe.skeleton.repositories.RaspberryRepository;
import at.qe.skeleton.services.ClimateDataPointService;
import at.qe.skeleton.services.ThresholdService;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.responses.ApiResponse;
import io.swagger.v3.oas.annotations.tags.Tag;
import jakarta.validation.Valid;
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
 * REST controller accepting sensor data batches from raspberry devices.
 */
@Tag(name = "Raspberry Data Controller")
@RestController
@RequestMapping("/api/raspberry")
public class RaspberryDataController {

    private final RaspberryRepository raspberryRepository;
    private final ClimateDataPointService climateDataPointService;
    private final ThresholdService thresholdService;

    /**
     * Creates a new raspberry data controller instance.
     *
     * @param raspberryRepository repository for raspberry devices
     * @param climateDataPointService service used to persist climate data points
     * @param thresholdService service used for alert evaluation
     */
    public RaspberryDataController(RaspberryRepository raspberryRepository,
                                   ClimateDataPointService climateDataPointService,
                                   ThresholdService thresholdService) {
        this.raspberryRepository = raspberryRepository;
        this.climateDataPointService = climateDataPointService;
        this.thresholdService = thresholdService;
    }

    /**
     * Accepts a batch of sensor measurements and evaluates thresholds per measurement.
     *
     * @param batch sensor data batch payload
     * @return active alerts after processing the batch
     */
    @Operation(summary = "Submit sensor data batch")
    @ApiResponse(responseCode = "200", description = "Batch processed and alerts evaluated.")
    @ApiResponse(responseCode = "404", description = "Raspberry device not found.")
    @PostMapping("/sensordata")
    public ResponseEntity<List<AlertDTO>> submitSensorData(@Valid @RequestBody SensorDataBatchDTO batch) {
        Raspberry raspberry = raspberryRepository.findById(batch.raspberryId())
            .orElseThrow(() -> new ResponseStatusException(HttpStatus.NOT_FOUND, "Raspberry not found"));

        Map<Long, AlertDTO> activeAlerts = new LinkedHashMap<>();
        for (SensorMeasurementDTO measurement : batch.measurements()) {
            Long roomId = measurement.roomId() != null ? measurement.roomId() : raspberry.getRoomId();
            if (roomId == null) {
                continue;
            }

            ClimateDataPoint dataPoint = new ClimateDataPoint();
            dataPoint.setRoomId(roomId);
            dataPoint.setTimestamp(measurement.timestamp() != null ? measurement.timestamp() : LocalDateTime.now());
            dataPoint.setTemperature(measurement.temperature());
            dataPoint.setHumidity(measurement.humidity());
            dataPoint.setAirQuality(measurement.airQuality());

            climateDataPointService.storeClimateDataPoint(dataPoint);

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

        return ResponseEntity.ok(new ArrayList<>(activeAlerts.values()));
    }
}

