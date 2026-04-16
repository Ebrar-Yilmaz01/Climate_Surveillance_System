package at.qe.skeleton.dtos;

import at.qe.skeleton.model.MeasurementType;
import at.qe.skeleton.model.TipCondition;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;

/**
 * Data transfer object used to create a recommendation tip.
 *
 * @param measurementType metric type the tip applies to.
 * @param condition violation direction the tip applies to.
 * @param message recommendation text.
 */
public record TipCreateDTO(
    @NotNull
    MeasurementType measurementType,
    @NotNull
    TipCondition condition,
    @NotBlank
    String message
) {
}

