package at.qe.skeleton.dtos;

/**
 * Data transfer object representing a department in admin responses.
 *
 * @param id unique identifier of the department.
 * @param name display name of the department.
 * @param buildingId identifier of the building this department belongs to.
 * @param enabled whether the department is active.
 */
public record DepartmentDTO(
    Long id,
    String name,
    Long buildingId,
    boolean enabled
) {
}
