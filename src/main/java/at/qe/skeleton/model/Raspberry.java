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
import java.time.LocalDateTime;
import java.util.Objects;

/**
 * Entity representing a Raspberry Pi device that is assigned to a room.
 */
@Entity
public class Raspberry implements Persistable<Long>, Serializable {

    @Serial
    private static final long serialVersionUID = 1L;

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @Column(unique = true, nullable = false)
    private String deviceId;

    private String name;

    private Long roomId;

    private String notifyBaseUrl;

    @Enumerated(EnumType.STRING)
    private DeviceStatus status;

    private LocalDateTime lastHeartbeat;
    private LocalDateTime lastConfigUpdate;

    /**
     * Creates an empty raspberry device instance.
     */
    public Raspberry() {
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
     * Returns the identifier of the room this raspberry belongs to.
     *
     * @return room identifier
     */
    public Long getRoomId() {
        return roomId;
    }

    /**
     * Sets the identifier of the room this raspberry belongs to.
     *
     * @param roomId room identifier
     */
    public void setRoomId(Long roomId) {
        this.roomId = roomId;
    }

    /**
     * Returns the base URL for raspberry notify callbacks.
     *
     * @return notify base URL
     */
    public String getNotifyBaseUrl() {
        return notifyBaseUrl;
    }

    /**
     * Sets the base URL for raspberry notify callbacks.
     *
     * @param notifyBaseUrl notify base URL
     */
    public void setNotifyBaseUrl(String notifyBaseUrl) {
        this.notifyBaseUrl = notifyBaseUrl;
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

    /**
     * Returns the timestamp of the most recent heartbeat signal.
     *
     * @return last heartbeat timestamp
     */
    public LocalDateTime getLastHeartbeat() {
        return lastHeartbeat;
    }

    /**
     * Sets the timestamp of the most recent heartbeat signal.
     *
     * @param lastHeartbeat last heartbeat timestamp
     */
    public void setLastHeartbeat(LocalDateTime lastHeartbeat) {
        this.lastHeartbeat = lastHeartbeat;
    }

    /**
     * Returns the timestamp of the most recent configuration update notification.
     *
     * @return last configuration update timestamp
     */
    public LocalDateTime getLastConfigUpdate() {
        return lastConfigUpdate;
    }

    /**
     * Sets the timestamp of the most recent configuration update notification.
     *
     * @param lastConfigUpdate last configuration update timestamp
     */
    public void setLastConfigUpdate(LocalDateTime lastConfigUpdate) {
        this.lastConfigUpdate = lastConfigUpdate;
    }

    @Override
    public boolean isNew() {
        return id == null;
    }

    @Override
    public boolean equals(Object o) {
        if (!(o instanceof Raspberry raspberry)) {
            return false;
        }
        return Objects.equals(id, raspberry.id);
    }

    @Override
    public int hashCode() {
        return Objects.hashCode(id);
    }
}
