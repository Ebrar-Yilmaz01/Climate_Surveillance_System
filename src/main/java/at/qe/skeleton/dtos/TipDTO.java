package at.qe.skeleton.dtos;

import at.qe.skeleton.model.MeasurementType;
import at.qe.skeleton.model.TipCondition;

/**
 * Data transfer object representing a recommendation tip.
 *
 * @param id unique tip identifier.
 * @param measurementType metric type the tip applies to.
 * @param condition violation direction the tip applies to.
 * @param message recommendation text.
 */
public record TipDTO(
    Long id,
    MeasurementType measurementType,
    TipCondition condition,
    String message
) {
}

