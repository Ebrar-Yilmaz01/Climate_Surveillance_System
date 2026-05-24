package at.qe.skeleton.model;

import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.GeneratedValue;
import jakarta.persistence.GenerationType;
import jakarta.persistence.Id;
import org.springframework.data.domain.Persistable;

import java.io.Serial;
import java.io.Serializable;
import java.util.Objects;

/**
 * Entity containing configurable threshold values for climate metrics per room.
 */
@Entity
public class ThresholdConfig implements Persistable<Long>, Serializable {

    @Serial
    private static final long serialVersionUID = 1L;

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @Column(nullable = false)
    private Long roomId;

    @Column(nullable = false)
    private Double temperatureMax;

    @Column
    private Double temperatureMin;

    @Column(nullable = false)
    private Double humidityMax;

    @Column
    private Double humidityMin;

    @Column(nullable = false)
    private Integer airQualityMax;

    @Column
    private Integer airQualityMin;

    /**
     * Creates an empty threshold configuration instance.
     */
    public ThresholdConfig() {
        // Required by JPA.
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
     * Returns the maximum accepted temperature.
     *
     * @return upper temperature threshold
     */
    public Double getTemperatureMax() {
        return temperatureMax;
    }

    /**
     * Sets the maximum accepted temperature.
     *
     * @param temperatureMax upper temperature threshold
     */
    public void setTemperatureMax(Double temperatureMax) {
        this.temperatureMax = temperatureMax;
    }

    /**
     * Returns the minimum accepted temperature.
     *
     * @return lower temperature threshold or {@code null}
     */
    public Double getTemperatureMin() {
        return temperatureMin;
    }

    /**
     * Sets the minimum accepted temperature.
     *
     * @param temperatureMin lower temperature threshold or {@code null}
     */
    public void setTemperatureMin(Double temperatureMin) {
        this.temperatureMin = temperatureMin;
    }

    /**
     * Returns the maximum accepted humidity.
     *
     * @return upper humidity threshold
     */
    public Double getHumidityMax() {
        return humidityMax;
    }

    /**
     * Sets the maximum accepted humidity.
     *
     * @param humidityMax upper humidity threshold
     */
    public void setHumidityMax(Double humidityMax) {
        this.humidityMax = humidityMax;
    }

    /**
     * Returns the minimum accepted humidity.
     *
     * @return lower humidity threshold or {@code null}
     */
    public Double getHumidityMin() {
        return humidityMin;
    }

    /**
     * Sets the minimum accepted humidity.
     *
     * @param humidityMin lower humidity threshold or {@code null}
     */
    public void setHumidityMin(Double humidityMin) {
        this.humidityMin = humidityMin;
    }

    /**
     * Returns the maximum accepted air-quality value.
     *
     * @return upper air-quality threshold
     */
    public Integer getAirQualityMax() {
        return airQualityMax;
    }

    /**
     * Sets the maximum accepted air-quality value.
     *
     * @param airQualityMax upper air-quality threshold
     */
    public void setAirQualityMax(Integer airQualityMax) {
        this.airQualityMax = airQualityMax;
    }

    /**
     * Returns the minimum accepted air-quality value.
     *
     * @return lower air-quality threshold or {@code null}
     */
    public Integer getAirQualityMin() {
        return airQualityMin;
    }

    /**
     * Sets the minimum accepted air-quality value.
     *
     * @param airQualityMin lower air-quality threshold or {@code null}
     */
    public void setAirQualityMin(Integer airQualityMin) {
        this.airQualityMin = airQualityMin;
    }

    @Override
    public boolean isNew() {
        return id == null;
    }

    @Override
    public boolean equals(Object o) {
        if (!(o instanceof ThresholdConfig that)) {
            return false;
        }
        return Objects.equals(id, that.id);
    }

    @Override
    public int hashCode() {
        return Objects.hashCode(id);
    }
}


