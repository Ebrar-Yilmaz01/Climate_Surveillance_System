package at.qe.skeleton.dtos;

/**
 * Data transfer object representing aggregated climate metrics for a department.
 *
 * @param departmentId identifier of the department
 * @param departmentName display name of the department
 * @param averageTemperature department-wide average temperature
 * @param averageHumidity department-wide average humidity
 * @param averageAirQuality department-wide average air-quality value
 */
public record DepartmentMetricDTO(
    Long departmentId,
    String departmentName,
    double averageTemperature,
    double averageHumidity,
    int averageAirQuality
) {
}

