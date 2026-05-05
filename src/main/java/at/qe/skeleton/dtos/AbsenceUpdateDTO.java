package at.qe.skeleton.dtos;

import at.qe.skeleton.model.AbsenceType;
import jakarta.validation.constraints.NotNull;

import java.time.LocalDateTime;

/**
 * Data transfer object used to update an absence entry of the authenticated employee.
 *
 * @param startDate start timestamp of the absence interval
 * @param endDate end timestamp of the absence interval
 * @param type absence category
 */
public record AbsenceUpdateDTO(
    @NotNull
    LocalDateTime startDate,
    @NotNull
    LocalDateTime endDate,
    @NotNull
    AbsenceType type
) {
}

