package at.qe.skeleton.model;

import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.GeneratedValue;
import jakarta.persistence.GenerationType;
import jakarta.persistence.Id;
import org.springframework.data.domain.Persistable;

import java.io.Serial;
import java.io.Serializable;
import java.time.LocalDateTime;
import java.util.Objects;

/**
 * Entity representing a threshold violation alert for one room and one metric.
 */
@Entity
public class Alert implements Persistable<Long>, Serializable {

    @Serial
    private static final long serialVersionUID = 1L;

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @Column(nullable = false)
    private Long roomId;

    @Column(nullable = false)
    private String measurementType;

    @Column(nullable = false)
    private Double threshold;

    @Column(nullable = false)
    private Double actualValue;

    @Column(nullable = false)
    private String severity;

    @Column(nullable = false)
    private LocalDateTime startTime;

    @Column
    private LocalDateTime endTime;

    @Column(nullable = false)
    private Long tipId;

    /**
     * Creates an empty alert instance.
     */
    public Alert() {
        // Required by JPA; fields are populated via setters or reflection.
    }

    @Override
    public Long getId() {
        return id;
    }

    /**
     * Sets the persistent identifier.
     *
     * @param id database identifier
     */
    public void setId(Long id) {
        this.id = id;
    }

    /**
     * Returns the room identifier this alert belongs to.
     *
     * @return room identifier
     */
    public Long getRoomId() {
        return roomId;
    }

    /**
     * Sets the room identifier this alert belongs to.
     *
     * @param roomId room identifier
     */
    public void setRoomId(Long roomId) {
        this.roomId = roomId;
    }

    /**
     * Returns the measured metric type, for example temperature or humidity.
     *
     * @return metric type
     */
    public String getMeasurementType() {
        return measurementType;
    }

    /**
     * Sets the measured metric type, for example temperature or humidity.
     *
     * @param measurementType metric type
     */
    public void setMeasurementType(String measurementType) {
        this.measurementType = measurementType;
    }

    /**
     * Returns the threshold value that was violated.
     *
     * @return violated threshold value
     */
    public Double getThreshold() {
        return threshold;
    }

    /**
     * Sets the threshold value that was violated.
     *
     * @param threshold violated threshold value
     */
    public void setThreshold(Double threshold) {
        this.threshold = threshold;
    }

    /**
     * Returns the observed metric value.
     *
     * @return observed value
     */
    public Double getActualValue() {
        return actualValue;
    }

    /**
     * Sets the observed metric value.
     *
     * @param actualValue observed value
     */
    public void setActualValue(Double actualValue) {
        this.actualValue = actualValue;
    }

    /**
     * Returns the alert severity label.
     *
     * @return severity label
     */
    public String getSeverity() {
        return severity;
    }

    /**
     * Sets the alert severity label.
     *
     * @param severity severity label
     */
    public void setSeverity(String severity) {
        this.severity = severity;
    }

    /**
     * Returns when the alert became active.
     *
     * @return start timestamp
     */
    public LocalDateTime getStartTime() {
        return startTime;
    }

    /**
     * Sets when the alert became active.
     *
     * @param startTime start timestamp
     */
    public void setStartTime(LocalDateTime startTime) {
        this.startTime = startTime;
    }

    /**
     * Returns when the alert ended.
     *
     * @return end timestamp or {@code null} if still active
     */
    public LocalDateTime getEndTime() {
        return endTime;
    }

    /**
     * Sets when the alert ended.
     *
     * @param endTime end timestamp or {@code null} if still active
     */
    public void setEndTime(LocalDateTime endTime) {
        this.endTime = endTime;
    }

    /**
     * Returns the linked recommendation tip identifier.
     *
     * @return tip identifier
     */
    public Long getTipId() {
        return tipId;
    }

    /**
     * Sets the linked recommendation tip identifier.
     *
     * @param tipId tip identifier
     */
    public void setTipId(Long tipId) {
        this.tipId = tipId;
    }

    @Override
    public boolean isNew() {
        return id == null;
    }

    @Override
    public boolean equals(Object o) {
        if (!(o instanceof Alert alert)) {
            return false;
        }
        return Objects.equals(id, alert.id);
    }

    @Override
    public int hashCode() {
        return Objects.hashCode(id);
    }
}

