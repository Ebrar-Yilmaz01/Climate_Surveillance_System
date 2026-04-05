package at.qe.skeleton.model;

import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.GeneratedValue;
import jakarta.persistence.GenerationType;
import jakarta.persistence.Id;
import jakarta.persistence.PrePersist;
import jakarta.persistence.PreUpdate;
import org.springframework.data.domain.Persistable;

import java.io.Serial;
import java.io.Serializable;
import java.time.LocalDateTime;
import java.util.Objects;

/**
 * Entity representing one recorded climate measurement for a room.
 *
 * Persistence is blocked whenever {@code privacyMode} is enabled.
 */
@Entity
public class ClimateDataPoint implements Persistable<Long>, Serializable {

    @Serial
    private static final long serialVersionUID = 1L;

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @Column(nullable = false)
    private Long roomId;

    @Column(name = "measured_at", nullable = false)
    private LocalDateTime timestamp;

    @Column(nullable = false)
    private Double temperature;

    @Column(nullable = false)
    private Double humidity;

    @Column(nullable = false)
    private Integer airQuality;

    @Column(nullable = false)
    private boolean privacyMode;

    /**
     * Creates an empty climate data point instance.
     */
    public ClimateDataPoint() {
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
     * Returns the associated room identifier.
     *
     * @return room identifier
     */
    public Long getRoomId() {
        return roomId;
    }

    /**
     * Sets the associated room identifier.
     *
     * @param roomId room identifier
     */
    public void setRoomId(Long roomId) {
        this.roomId = roomId;
    }

    /**
     * Returns the measurement timestamp.
     *
     * @return measurement timestamp
     */
    public LocalDateTime getTimestamp() {
        return timestamp;
    }

    /**
     * Sets the measurement timestamp.
     *
     * @param timestamp measurement timestamp
     */
    public void setTimestamp(LocalDateTime timestamp) {
        this.timestamp = timestamp;
    }

    /**
     * Returns the measured temperature.
     *
     * @return measured temperature
     */
    public Double getTemperature() {
        return temperature;
    }

    /**
     * Sets the measured temperature.
     *
     * @param temperature measured temperature
     */
    public void setTemperature(Double temperature) {
        this.temperature = temperature;
    }

    /**
     * Returns the measured humidity.
     *
     * @return measured humidity
     */
    public Double getHumidity() {
        return humidity;
    }

    /**
     * Sets the measured humidity.
     *
     * @param humidity measured humidity
     */
    public void setHumidity(Double humidity) {
        this.humidity = humidity;
    }

    /**
     * Returns the measured air-quality value.
     *
     * @return measured air-quality value
     */
    public Integer getAirQuality() {
        return airQuality;
    }

    /**
     * Sets the measured air-quality value.
     *
     * @param airQuality measured air-quality value
     */
    public void setAirQuality(Integer airQuality) {
        this.airQuality = airQuality;
    }

    /**
     * Returns whether privacy mode was enabled during measurement.
     *
     * @return {@code true} if privacy mode was enabled
     */
    public boolean isPrivacyMode() {
        return privacyMode;
    }

    /**
     * Sets whether privacy mode was enabled during measurement.
     *
     * @param privacyMode privacy mode state
     */
    public void setPrivacyMode(boolean privacyMode) {
        this.privacyMode = privacyMode;
    }

    /**
     * Ensures data points are only persisted when privacy mode is disabled.
     */
    @PrePersist
    @PreUpdate
    protected void validatePrivacyModeBeforeStore() {
        if (privacyMode) {
            throw new IllegalStateException("ClimateDataPoint cannot be persisted while privacyMode is enabled.");
        }
    }

    @Override
    public boolean isNew() {
        return id == null;
    }

    @Override
    public boolean equals(Object o) {
        if (!(o instanceof ClimateDataPoint that)) {
            return false;
        }
        return Objects.equals(id, that.id);
    }

    @Override
    public int hashCode() {
        return Objects.hashCode(id);
    }
}


