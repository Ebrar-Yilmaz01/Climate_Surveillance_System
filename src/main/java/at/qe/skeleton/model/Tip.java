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
 * Entity representing contextual recommendations for a specific climate condition.
 */
@Entity
public class Tip implements Persistable<Long>, Serializable {

    @Serial
    private static final long serialVersionUID = 1L;

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @Column(nullable = false)
    private String measurementType;

    @Column(name = "condition_text", nullable = false)
    private String condition;

    @Column(nullable = false, length = 2000)
    private String message;

    /**
     * Creates an empty tip instance.
     */
    public Tip() {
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
     * Returns the metric type this tip belongs to.
     *
     * @return metric type
     */
    public String getMeasurementType() {
        return measurementType;
    }

    /**
     * Sets the metric type this tip belongs to.
     *
     * @param measurementType metric type
     */
    public void setMeasurementType(String measurementType) {
        this.measurementType = measurementType;
    }

    /**
     * Returns the condition descriptor for which this tip applies.
     *
     * @return condition descriptor
     */
    public String getCondition() {
        return condition;
    }

    /**
     * Sets the condition descriptor for which this tip applies.
     *
     * @param condition condition descriptor
     */
    public void setCondition(String condition) {
        this.condition = condition;
    }

    /**
     * Returns the recommendation message.
     *
     * @return recommendation message
     */
    public String getMessage() {
        return message;
    }

    /**
     * Sets the recommendation message.
     *
     * @param message recommendation message
     */
    public void setMessage(String message) {
        this.message = message;
    }

    @Override
    public boolean isNew() {
        return id == null;
    }

    @Override
    public boolean equals(Object o) {
        if (!(o instanceof Tip tip)) {
            return false;
        }
        return Objects.equals(id, tip.id);
    }

    @Override
    public int hashCode() {
        return Objects.hashCode(id);
    }
}


