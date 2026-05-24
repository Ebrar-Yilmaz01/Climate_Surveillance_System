package at.qe.skeleton.repositories;

import at.qe.skeleton.model.Building;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

import java.util.List;
import java.util.Optional;

/**
 * Repository for managing {@link Building} entities.
 */
public interface BuildingRepository extends AbstractRepository<Building, Long> {

    /**
     * Returns all active buildings.
     *
     * @return enabled buildings
     */
    @Query("SELECT b FROM Building b WHERE b.enabled = true")
    List<Building> findAll();

    /**
     * Retrieves an active building by its id.
     *
     * @param id building identifier
     * @return enabled building or empty result
     */
    @Query("SELECT b FROM Building b WHERE b.id = :id AND b.enabled = true")
    Optional<Building> findById(@Param("id") Long id);
}
