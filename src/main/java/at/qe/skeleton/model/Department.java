package at.qe.skeleton.model;

import jakarta.persistence.Entity;
import jakarta.persistence.GeneratedValue;
import jakarta.persistence.GenerationType;
import jakarta.persistence.Id;
import jakarta.persistence.Column;
import org.springframework.data.domain.Persistable;

import java.io.Serial;
import java.io.Serializable;
import java.util.Objects;

/**
 * Entity representing a department within a building.
 */
@Entity
public class Department implements Persistable<Long>, Serializable {

    @Serial
    private static final long serialVersionUID = 1L;

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    private String name;
    private Long buildingId;

    /**
     * Flag indicating whether the department is active and visible in queries.
     */
    @Column(nullable = false, columnDefinition = "boolean default true")
    private boolean enabled = true;

    /**
     * Creates an empty department instance.
     */
    public Department() {
        // Required by JPA.
    }

    @Override
    public Long getId() {
        return id;
    }

    public void setId(Long id) {
        this.id = id;
    }

    public String getName() {
        return name;
    }

    public void setName(String name) {
        this.name = name;
    }

    public Long getBuildingId() {
        return buildingId;
    }

    public void setBuildingId(Long buildingId) {
        this.buildingId = buildingId;
    }

    /**
     * Returns whether the department is active.
     *
     * @return {@code true} if the department is enabled.
     */
    public boolean isEnabled() {
        return enabled;
    }

    /**
     * Sets whether the department is active.
     *
     * @param enabled {@code true} to keep the department active.
     */
    public void setEnabled(boolean enabled) {
        this.enabled = enabled;
    }

    @Override
    public boolean isNew() {
        return id == null;
    }

    @Override
    public boolean equals(Object o) {
        if (!(o instanceof Department that)) {
            return false;
        }
        return Objects.equals(id, that.id);
    }

    @Override
    public int hashCode() {
        return Objects.hashCode(id);
    }
}
