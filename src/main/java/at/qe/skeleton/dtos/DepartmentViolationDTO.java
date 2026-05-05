package at.qe.skeleton.dtos;

/**
 * Data transfer object representing alert violation counts for a department.
 *
 * @param departmentId identifier of the department
 * @param departmentName display name of the department
 * @param violationCount number of alerts in the requested time window
 */
public record DepartmentViolationDTO(
    Long departmentId,
    String departmentName,
    long violationCount
) {
}

