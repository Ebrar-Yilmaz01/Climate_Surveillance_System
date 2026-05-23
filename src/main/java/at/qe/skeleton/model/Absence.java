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
 * Entity representing an absence period for a specific user.
 */
@Entity
public class Absence implements Persistable<Long>, Serializable {

    @Serial
    private static final long serialVersionUID = 1L;

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @Column(nullable = false)
    private Long userId;

    @Column(nullable = false)
    private LocalDateTime startDate;

    @Column(nullable = false)
    private LocalDateTime endDate;

    @Enumerated(EnumType.STRING)
    @Column(nullable = false)
    private AbsenceType type;

    /**
     * Creates an empty absence instance.
     */
    public Absence() {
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
     * Returns the identifier of the absent user.
     *
     * @return user identifier
     */
    public Long getUserId() {
        return userId;
    }

    /**
     * Sets the identifier of the absent user.
     *
     * @param userId user identifier
     */
    public void setUserId(Long userId) {
        this.userId = userId;
    }

    /**
     * Returns the absence start timestamp.
     *
     * @return start timestamp
     */
    public LocalDateTime getStartDate() {
        return startDate;
    }

    /**
     * Sets the absence start timestamp.
     *
     * @param startDate start timestamp
     */
    public void setStartDate(LocalDateTime startDate) {
        this.startDate = startDate;
    }

    /**
     * Returns the absence end timestamp.
     *
     * @return end timestamp
     */
    public LocalDateTime getEndDate() {
        return endDate;
    }

    /**
     * Sets the absence end timestamp.
     *
     * @param endDate end timestamp
     */
    public void setEndDate(LocalDateTime endDate) {
        this.endDate = endDate;
    }

    /**
     * Returns the category of this absence.
     *
     * @return absence type
     */
    public AbsenceType getType() {
        return type;
    }

    /**
     * Sets the category of this absence.
     *
     * @param type absence type
     */
    public void setType(AbsenceType type) {
        this.type = type;
    }

    @Override
    public boolean isNew() {
        return id == null;
    }

    @Override
    public boolean equals(Object o) {
        if (!(o instanceof Absence absence)) {
            return false;
        }
        return Objects.equals(this.getId(), absence.getId());
    }

    @Override
    public int hashCode() {
        return Objects.hashCode(this.getId());
    }
}
