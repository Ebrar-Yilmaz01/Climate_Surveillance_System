package at.qe.skeleton.dtos;

/**
 * Data transfer object summarizing one department with alert statistics.
 *
 * @param departmentId identifier of the department
 * @param totalRooms number of rooms in the department
 * @param officeRooms number of office rooms in the department
 * @param commonRooms number of common-area rooms in the department
 * @param totalAlerts total number of alerts in department rooms
 * @param activeAlerts number of currently active alerts in department rooms
 */
public record DepartmentOverviewDTO(
    Long departmentId,
    long totalRooms,
    long officeRooms,
    long commonRooms,
    long totalAlerts,
    long activeAlerts
) {
}

