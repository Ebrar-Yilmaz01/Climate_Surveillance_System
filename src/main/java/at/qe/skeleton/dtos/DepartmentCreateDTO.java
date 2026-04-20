package at.qe.skeleton.dtos;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;

/**
 * Data transfer object used to create a department.
 *
 * @param name display name of the department.
 * @param buildingId identifier of the building this department belongs to.
 */
public record DepartmentCreateDTO(
    @NotBlank
    String name,
    @NotNull
    Long buildingId
) {
}

