package at.qe.skeleton.repositories;

import at.qe.skeleton.model.Department;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

import java.util.List;
import java.util.Optional;

/**
 * Repository for managing {@link Department} entities.
 */
public interface DepartmentRepository extends AbstractRepository<Department, Long> {

    /**
     * Returns all active departments.
     *
     * @return enabled departments
     */
    @Query("SELECT d FROM Department d WHERE d.enabled = true")
    List<Department> findAll();

    /**
     * Retrieves an active department by its id.
     *
     * @param id department identifier
     * @return enabled department or empty result
     */
    @Query("SELECT d FROM Department d WHERE d.id = :id AND d.enabled = true")
    Optional<Department> findById(@Param("id") Long id);
}
