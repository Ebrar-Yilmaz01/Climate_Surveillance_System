package at.qe.skeleton.repositories;

import at.qe.skeleton.model.Tip;

import java.util.Optional;

/**
 * Repository for managing {@link Tip} entities.
 */
public interface TipRepository extends AbstractRepository<Tip, Long> {
    /**
     * Returns the first matching tip for a measurement type and condition.
     *
     * @param measurementType metric type identifier
     * @param condition condition identifier
     * @return matching tip if available
     */
    Optional<Tip> findTopByMeasurementTypeAndConditionIgnoreCase(String measurementType, String condition);
}
