package at.qe.skeleton.dtos;

import java.util.List;

/**
 * Data transfer object summarizing aggregated management dashboard data.
 *
 * @param averageTemperature company-wide average temperature
 * @param averageHumidity company-wide average humidity
 * @param averageAirQuality company-wide average air-quality value
 * @param totalActiveAlerts number of active alerts across all rooms
 * @param departmentMetrics aggregated climate metrics per department
 */
public record ManagementDashboardDTO(
    double averageTemperature,
    double averageHumidity,
    int averageAirQuality,
    long totalActiveAlerts,
    List<DepartmentMetricDTO> departmentMetrics
) {
}

