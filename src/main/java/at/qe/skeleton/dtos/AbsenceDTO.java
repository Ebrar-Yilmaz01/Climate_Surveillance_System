package at.qe.skeleton.dtos;

import at.qe.skeleton.model.AbsenceType;

import java.time.LocalDateTime;

/**
 * Data transfer object representing one absence entry of the authenticated employee.
 *
 * @param id identifier of the absence entry
 * @param startDate start timestamp of the absence interval
 * @param endDate end timestamp of the absence interval
 * @param type absence category
 */
public record AbsenceDTO(
    Long id,
    LocalDateTime startDate,
    LocalDateTime endDate,
    AbsenceType type
) {
}

