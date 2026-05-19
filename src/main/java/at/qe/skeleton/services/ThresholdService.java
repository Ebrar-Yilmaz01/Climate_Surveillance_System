package at.qe.skeleton.services;

import at.qe.skeleton.dtos.AlertDTO;
import at.qe.skeleton.model.MeasurementType;
import at.qe.skeleton.model.ThresholdConfig;
import at.qe.skeleton.repositories.ThresholdConfigRepository;
import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Service;

import java.util.List;
import java.util.Map;
import java.util.Objects;
import java.util.concurrent.ConcurrentHashMap;

/**
 * Service for evaluating thresholds and maintaining alert state based on consecutive measurements.
 *
 * Logs threshold violations once an alert is raised.
 */
@Service
@Slf4j
public class ThresholdService {

    private static final int REQUIRED_CONSECUTIVE = 3;

    private final ThresholdConfigRepository thresholdConfigRepository;
    private final AlertService alertService;
    private final Map<ThresholdKey, StreakState> streakStates = new ConcurrentHashMap<>();

    /**
     * Creates a new threshold service instance.
     *
     * @param thresholdConfigRepository repository for threshold configurations
     * @param alertService service for alert lifecycle handling
     */
    public ThresholdService(ThresholdConfigRepository thresholdConfigRepository, AlertService alertService) {
        this.thresholdConfigRepository = thresholdConfigRepository;
        this.alertService = alertService;
    }

    /**
     * Evaluates measurement values against configured thresholds and updates alert status.
     *
     * @param roomId room identifier
     * @param temperature measured temperature
     * @param humidity measured humidity
     * @param airQuality measured air quality
     * @return list of currently active alerts for the room
     */
    public List<AlertDTO> checkThresholds(Long roomId, Double temperature, Double humidity, Integer airQuality) {
        if (roomId == null) {
            return List.of();
        }

        ThresholdConfig config = thresholdConfigRepository.findByRoomId(roomId).orElse(null);
        if (config == null) {
            return List.of();
        }

        evaluateMeasurement(roomId, MeasurementType.TEMPERATURE, temperature, config.getTemperatureMin(), config.getTemperatureMax());
        evaluateMeasurement(roomId, MeasurementType.HUMIDITY, humidity, config.getHumidityMin(), config.getHumidityMax());
        evaluateMeasurement(
            roomId,
            MeasurementType.AIR_QUALITY,
            airQuality != null ? airQuality.doubleValue() : null,
            config.getAirQualityMin() != null ? config.getAirQualityMin().doubleValue() : null,
            config.getAirQualityMax() != null ? config.getAirQualityMax().doubleValue() : null
        );

        return alertService.getActiveAlerts(roomId).stream().map(alertService::toDto).toList();
    }

    private void evaluateMeasurement(Long roomId,
                                     MeasurementType measurementType,
                                     Double value,
                                     Double minThreshold,
                                     Double maxThreshold) {
        if (value == null) {
            return;
        }

        ThresholdEvaluation evaluation = evaluateThreshold(value, minThreshold, maxThreshold);
        ThresholdKey key = new ThresholdKey(roomId, measurementType);
        StreakState state = streakStates.computeIfAbsent(key, ignored -> new StreakState());

        if (evaluation != null) {
            state.registerViolation();
            if (state.getViolationCount() >= REQUIRED_CONSECUTIVE) {
                alertService.createOrUpdateAlert(roomId, measurementType, value, evaluation.threshold());
                log.info("Threshold violation detected: roomId={} measurementType={} value={} threshold={}",
                    roomId,
                    measurementType,
                    value,
                    evaluation.threshold());
            }
            return;
        }

        state.registerNormal();
        if (state.getNormalCount() >= REQUIRED_CONSECUTIVE) {
            alertService.resolveActiveAlert(roomId, measurementType);
            state.reset();
        }
    }

    private ThresholdEvaluation evaluateThreshold(double value, Double minThreshold, Double maxThreshold) {
        if (maxThreshold != null && value > maxThreshold) {
            return new ThresholdEvaluation(maxThreshold);
        }
        if (minThreshold != null && value < minThreshold) {
            return new ThresholdEvaluation(minThreshold);
        }
        return null;
    }

    private record ThresholdKey(Long roomId, MeasurementType measurementType) {
        private ThresholdKey {
            Objects.requireNonNull(roomId, "roomId must not be null");
            Objects.requireNonNull(measurementType, "measurementType must not be null");
        }
    }

    private static final class StreakState {
        private int consecutiveViolations;
        private int consecutiveNormal;

        private synchronized void registerViolation() {
            consecutiveViolations++;
            consecutiveNormal = 0;
        }

        private synchronized void registerNormal() {
            consecutiveNormal++;
            consecutiveViolations = 0;
        }

        private synchronized int getViolationCount() {
            return consecutiveViolations;
        }

        private synchronized int getNormalCount() {
            return consecutiveNormal;
        }

        private synchronized void reset() {
            consecutiveViolations = 0;
            consecutiveNormal = 0;
        }
    }

    private record ThresholdEvaluation(double threshold) {
    }
}
