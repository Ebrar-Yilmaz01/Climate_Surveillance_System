package at.qe.skeleton.model;

import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.EnumType;
import jakarta.persistence.Enumerated;
import jakarta.persistence.GeneratedValue;
import jakarta.persistence.GenerationType;
import jakarta.persistence.Id;
import org.springframework.data.domain.Persistable;

import java.io.Serial;
import java.io.Serializable;
import java.util.Objects;

/**
 * Entity representing a sensor station assigned to one room and one raspberry.
 */
@Entity
public class SensorStation implements Persistable<Long>, Serializable {

    @Serial
    private static final long serialVersionUID = 1L;

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @Column(unique = true, nullable = false)
    private String deviceId;

    private String name;

    private Long roomId;

    private Long raspberryId;

    @Enumerated(EnumType.STRING)
    private DeviceStatus status;

    /**
     * Creates an empty sensor station instance.
     */
    public SensorStation() {
        // Required by JPA.
    }

    @Override
    public Long getId() {
        return id;
    }

    /**
     * Sets the primary key.
     *
     * @param id database identifier
     */
    public void setId(Long id) {
        this.id = id;
    }

    /**
     * Returns the unique hardware or registration identifier.
     *
     * @return device identifier
     */
    public String getDeviceId() {
        return deviceId;
    }

    /**
     * Sets the unique hardware or registration identifier.
     *
     * @param deviceId device identifier
     */
    public void setDeviceId(String deviceId) {
        this.deviceId = deviceId;
    }

    /**
     * Returns the human-readable device name.
     *
     * @return device name
     */
    public String getName() {
        return name;
    }

    /**
     * Sets the human-readable device name.
     *
     * @param name device name
     */
    public void setName(String name) {
        this.name = name;
    }

    /**
     * Returns the room identifier this station belongs to.
     *
     * @return room identifier
     */
    public Long getRoomId() {
        return roomId;
    }

    /**
     * Sets the room identifier this station belongs to.
     *
     * @param roomId room identifier
     */
    public void setRoomId(Long roomId) {
        this.roomId = roomId;
    }

    /**
     * Returns the raspberry identifier this station is connected to.
     *
     * @return raspberry identifier
     */
    public Long getRaspberryId() {
        return raspberryId;
    }

    /**
     * Sets the raspberry identifier this station is connected to.
     *
     * @param raspberryId raspberry identifier
     */
    public void setRaspberryId(Long raspberryId) {
        this.raspberryId = raspberryId;
    }

    /**
     * Returns the current operational state.
     *
     * @return current status
     */
    public DeviceStatus getStatus() {
        return status;
    }

    /**
     * Sets the current operational state.
     *
     * @param status current status
     */
    public void setStatus(DeviceStatus status) {
        this.status = status;
    }

    @Override
    public boolean isNew() {
        return id == null;
    }

    @Override
    public boolean equals(Object o) {
        if (!(o instanceof SensorStation that)) {
            return false;
        }
        return Objects.equals(id, that.id);
    }

    @Override
    public int hashCode() {
        return Objects.hashCode(id);
    }
}

