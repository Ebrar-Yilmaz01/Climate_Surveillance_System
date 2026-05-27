package at.qe.skeleton.services;

import at.qe.skeleton.dtos.AlertDTO;
import at.qe.skeleton.model.Alert;
import at.qe.skeleton.model.MeasurementType;
import at.qe.skeleton.model.Tip;
import at.qe.skeleton.model.TipCondition;
import at.qe.skeleton.repositories.AlertRepository;
import at.qe.skeleton.repositories.TipRepository;
import org.springframework.stereotype.Service;

import java.time.LocalDateTime;
import java.util.List;
import java.util.Optional;

/**
 * Service for creating, updating, and resolving room alert records.
 */
@Service
public class AlertService {

    private static final double MINOR_DEVIATION_FLOOR = 1.0;
    private static final double MAJOR_DEVIATION_FLOOR = 2.0;

    private final AlertRepository alertRepository;
    private final TipRepository tipRepository;

    /**
     * Creates a new alert service instance.
     *
     * @param alertRepository repository for alert persistence
     * @param tipRepository repository for alert tips
     */
    public AlertService(AlertRepository alertRepository, TipRepository tipRepository) {
        this.alertRepository = alertRepository;
        this.tipRepository = tipRepository;
    }

    /**
     * Creates a new alert or updates the existing active alert for the given room and metric.
     *
     * @param roomId room identifier
     * @param measurementType measurement type that violated a threshold
     * @param value measured value that violated the threshold
     * @param threshold threshold that was exceeded
     * @return persisted alert entity
     */
    public Alert createOrUpdateAlert(Long roomId, MeasurementType measurementType, double value, double threshold) {
        Alert alert = alertRepository
            .findByRoomIdAndMeasurementTypeAndEndTimeIsNull(roomId, measurementType.name())
            .orElseGet(Alert::new);

        TipCondition condition = value > threshold ? TipCondition.TOO_HIGH : TipCondition.TOO_LOW;
        Tip tip = getTipForAlert(measurementType, condition);

        if (alert.getId() == null) {
            alert.setRoomId(roomId);
            alert.setMeasurementType(measurementType.name());
            alert.setStartTime(LocalDateTime.now());
        }

        alert.setThreshold(threshold);
        alert.setActualValue(value);
        alert.setSeverity(buildSeverity(value, threshold));
        alert.setTipId(tip.getId());
        alert.setEndTime(null);

        try {
            return alertRepository.save(alert);
        } catch (org.springframework.dao.DataIntegrityViolationException ex) {

            // Another request created the alert concurrently.
            // Return the existing active alert instead.

            return alertRepository
                    .findByRoomIdAndMeasurementTypeAndEndTimeIsNull(
                            roomId,
                            measurementType.name()
                    )
                    .orElseThrow(() -> ex);
        }
    }

    /**
     * Resolves an alert by setting its end time.
     *
     * @param alertId alert identifier
     * @return updated alert entity
     */
    public Alert resolveAlert(Long alertId) {
        Alert alert = alertRepository.findById(alertId).orElseThrow();
        alert.setEndTime(LocalDateTime.now());
        return alertRepository.save(alert);
    }

    /**
     * Resolves the active alert for a room and metric, if present.
     *
     * @param roomId room identifier
     * @param measurementType measurement type to resolve
     * @return resolved alert if one was active
     */
    public Optional<Alert> resolveActiveAlert(Long roomId, MeasurementType measurementType) {
        Optional<Alert> activeAlert = alertRepository
            .findByRoomIdAndMeasurementTypeAndEndTimeIsNull(roomId, measurementType.name());
        activeAlert.ifPresent(alert -> {
            alert.setEndTime(LocalDateTime.now());
            alertRepository.save(alert);
        });
        return activeAlert;
    }

    /**
     * Returns all active alerts for the provided room.
     *
     * @param roomId room identifier
     * @return list of active alerts
     */
    public List<Alert> getActiveAlerts(Long roomId) {
        return alertRepository.findByRoomIdAndEndTimeIsNull(roomId);
    }

    /**
     * Fetches the tip that matches a metric type and violation direction.
     *
     * @param measurementType metric type
     * @param condition violation condition (too high or too low)
     * @return matching tip entity
     */
    public Tip getTipForAlert(MeasurementType measurementType, TipCondition condition) {
        return tipRepository
            .findTopByMeasurementTypeAndConditionIgnoreCase(measurementType.name(), condition.name())
            .orElseGet(() -> createFallbackTip(measurementType, condition));
    }

    /**
     * Maps an alert entity into its DTO representation.
     *
     * @param alert alert entity to map
     * @return mapped alert DTO
     */
    public AlertDTO toDto(Alert alert) {
        String tipText = tipRepository.findById(alert.getTipId()).map(Tip::getMessage).orElse(null);
        return new AlertDTO(
            alert.getId(),
            alert.getRoomId(),
            alert.getMeasurementType(),
            alert.getThreshold(),
            alert.getActualValue(),
            alert.getSeverity(),
            alert.getStartTime(),
            alert.getEndTime(),
            alert.getTipId(),
            tipText
        );
    }

    private Tip createFallbackTip(MeasurementType measurementType, TipCondition condition) {
        Tip tip = new Tip();
        tip.setMeasurementType(measurementType.name());
        tip.setCondition(condition.name());
        tip.setMessage(buildFallbackTipText(measurementType, condition));
        return tipRepository.save(tip);
    }

    private String buildFallbackTipText(MeasurementType measurementType, TipCondition condition) {
        if (measurementType == MeasurementType.TEMPERATURE) {
            return condition == TipCondition.TOO_HIGH
                ? "Consider ventilation or lowering heating/cooling output."
                : "Consider raising heating output or checking insulation.";
        }
        if (measurementType == MeasurementType.HUMIDITY) {
            return condition == TipCondition.TOO_HIGH
                ? "Consider ventilation or dehumidification to reduce humidity."
                : "Consider humidification to increase moisture levels.";
        }
        if (measurementType == MeasurementType.AIR_QUALITY) {
            return "Consider ventilation to improve air quality.";
        }
        return "Check room conditions and adjust as needed.";
    }

    private String buildSeverity(double value, double threshold) {
        double deviation = Math.abs(value - threshold);
        double minorDeviation = Math.max(Math.abs(threshold) * 0.05, MINOR_DEVIATION_FLOOR);
        double majorDeviation = Math.max(Math.abs(threshold) * 0.10, MAJOR_DEVIATION_FLOOR);

        if (deviation >= majorDeviation) {
            return "high";
        }
        if (deviation >= minorDeviation) {
            return "medium";
        }
        return "low";
    }
}

