package at.qe.skeleton.repositories;

import at.qe.skeleton.model.ThresholdConfig;

import java.util.Optional;

/**
 * Repository for managing {@link ThresholdConfig} entities.
 */
public interface ThresholdConfigRepository extends AbstractRepository<ThresholdConfig, Long> {

    /**
     * Finds the threshold configuration of one room.
     *
     * @param roomId room identifier
     * @return matching threshold configuration if present
     */
    Optional<ThresholdConfig> findByRoomId(Long roomId);
}
