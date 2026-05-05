package at.qe.skeleton.controllers;

import at.qe.skeleton.dtos.ClimateDataDTO;
import at.qe.skeleton.dtos.ClimateDataPointDTO;
import at.qe.skeleton.dtos.ClimateHistoryDTO;
import at.qe.skeleton.model.Alert;
import at.qe.skeleton.model.ClimateDataPoint;
import at.qe.skeleton.model.Room;
import at.qe.skeleton.model.RoomType;
import at.qe.skeleton.model.Userx;
import at.qe.skeleton.repositories.AlertRepository;
import at.qe.skeleton.repositories.ClimateDataPointRepository;
import at.qe.skeleton.repositories.RoomRepository;
import at.qe.skeleton.services.AuthenticatedUserService;
import at.qe.skeleton.services.OccupancyService;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.responses.ApiResponse;
import io.swagger.v3.oas.annotations.tags.Tag;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.format.annotation.DateTimeFormat;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;
import org.springframework.web.server.ResponseStatusException;

import java.time.LocalDateTime;
import java.time.temporal.ChronoUnit;
import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Locale;
import java.util.Map;

/**
 * REST controller exposing employee-facing climate and alert endpoints.
 */
@Tag(name = "Employee Controller")
@RestController
@RequestMapping("/api/user")
@PreAuthorize("hasAnyAuthority('EMPLOYEE','DEPARTMENT_HEAD','MANAGEMENT','BUILDING_ADMIN','SYSTEM_ADMIN')")
public class EmployeeController {

    private final AuthenticatedUserService authenticatedUserService;
    private final OccupancyService occupancyService;
    private final RoomRepository roomRepository;
    private final ClimateDataPointRepository climateDataPointRepository;
    private final AlertRepository alertRepository;

    /**
     * Creates a new employee controller.
     *
     * @param authenticatedUserService service providing the authenticated user
     * @param occupancyService service evaluating room privacy mode
     * @param roomRepository repository for room access
     * @param climateDataPointRepository repository for climate measurements
     * @param alertRepository repository for alert data
     */
    public EmployeeController(AuthenticatedUserService authenticatedUserService,
                              OccupancyService occupancyService,
                              RoomRepository roomRepository,
                              ClimateDataPointRepository climateDataPointRepository,
                              AlertRepository alertRepository) {
        this.authenticatedUserService = authenticatedUserService;
        this.occupancyService = occupancyService;
        this.roomRepository = roomRepository;
        this.climateDataPointRepository = climateDataPointRepository;
        this.alertRepository = alertRepository;
    }

    /**
     * Returns the latest climate data in the authenticated employee's own office.
     *
     * If privacy mode is active for the office, the endpoint returns {@code 422}.
     *
     * @return latest office climate data
     */
    @Operation(summary = "Get current climate in own office")
    @ApiResponse(responseCode = "200", description = "Current climate returned.")
    @ApiResponse(responseCode = "422", description = "Privacy mode is active for this office.")
    @GetMapping("/office/climate")
    public ResponseEntity<ClimateDataDTO> getOwnOfficeClimate() {
        Userx user = loadAuthenticatedUserOrThrow();
        Room office = loadOwnOfficeOrThrow(user);

        if (occupancyService.isPrivacyActive(office.getId())) {
            throw new ResponseStatusException(HttpStatus.UNPROCESSABLE_ENTITY, "Privacy mode active for this office");
        }

        ClimateDataPoint latest = climateDataPointRepository.findTopByRoomIdOrderByTimestampDesc(office.getId())
            .orElseThrow(() -> new ResponseStatusException(HttpStatus.NOT_FOUND, "No climate data found for office"));

        return ResponseEntity.ok(mapClimateData(office, latest));
    }

    /**
     * Returns climate history for the authenticated employee's own office.
     *
     * If privacy mode is currently active for the office, the endpoint returns {@code 422}.
     *
     * @param from inclusive lower timestamp bound
     * @param to inclusive upper timestamp bound
     * @param granularity aggregation granularity: {@code raw}, {@code hourly}, or {@code daily}
     * @return office climate history payload
     */
    @Operation(summary = "Get climate history in own office")
    @ApiResponse(responseCode = "200", description = "History returned.")
    @ApiResponse(responseCode = "422", description = "Privacy mode is active for this office.")
    @GetMapping("/office/history")
    public ResponseEntity<ClimateHistoryDTO> getOwnOfficeHistory(
        @RequestParam @DateTimeFormat(iso = DateTimeFormat.ISO.DATE_TIME) LocalDateTime from,
        @RequestParam @DateTimeFormat(iso = DateTimeFormat.ISO.DATE_TIME) LocalDateTime to,
        @RequestParam(defaultValue = "raw") String granularity
    ) {
        if (from.isAfter(to)) {
            throw new ResponseStatusException(HttpStatus.BAD_REQUEST, "Parameter 'from' must be before or equal to 'to'");
        }

        Userx user = loadAuthenticatedUserOrThrow();
        Room office = loadOwnOfficeOrThrow(user);

        if (occupancyService.isPrivacyActive(office.getId())) {
            throw new ResponseStatusException(HttpStatus.UNPROCESSABLE_ENTITY, "Privacy mode active for this office");
        }

        List<ClimateDataPoint> points = climateDataPointRepository.findByRoomIdAndTimestampBetweenOrderByTimestampAsc(
            office.getId(),
            from,
            to
        );
        List<ClimateDataPointDTO> mappedPoints = aggregate(points, granularity);

        ClimateHistoryDTO response = new ClimateHistoryDTO(
            office.getId(),
            from,
            to,
            normalizeGranularity(granularity),
            mappedPoints
        );

        return ResponseEntity.ok(response);
    }

    /**
     * Returns latest climate data for all common areas in the authenticated employee's department.
     *
     * @return latest climate per common-area room in the same department
     */
    @Operation(summary = "Get climate for common areas in own department")
    @ApiResponse(responseCode = "200", description = "Common-area climate returned.")
    @GetMapping("/common-areas")
    public ResponseEntity<List<ClimateDataDTO>> getDepartmentCommonAreasClimate() {
        Userx user = loadAuthenticatedUserOrThrow();
        Long departmentId = user.getDepartmentId();
        if (departmentId == null) {
            throw new ResponseStatusException(HttpStatus.NOT_FOUND, "User has no department assigned");
        }

        List<ClimateDataDTO> response = roomRepository.findByDepartmentIdAndRoomType(departmentId, RoomType.COMMON).stream()
            .map(room -> climateDataPointRepository.findTopByRoomIdOrderByTimestampDesc(room.getId())
                .map(point -> mapClimateData(room, point))
                .orElse(null))
            .filter(dto -> dto != null)
            .toList();

        return ResponseEntity.ok(response);
    }

    /**
     * Returns active alerts in the authenticated employee's own office.
     *
     * @return active alerts for the employee office
     */
    @Operation(summary = "Get active alerts in own office")
    @ApiResponse(responseCode = "200", description = "Active alerts returned.")
    @GetMapping("/alerts/active")
    public ResponseEntity<List<Alert>> getOwnOfficeActiveAlerts() {
        Userx user = loadAuthenticatedUserOrThrow();
        Room office = loadOwnOfficeOrThrow(user);
        return ResponseEntity.ok(alertRepository.findByRoomIdAndEndTimeIsNull(office.getId()));
    }

    /**
     * Loads the authenticated user or raises a {@code 401} error.
     *
     * @return authenticated user
     */
    private Userx loadAuthenticatedUserOrThrow() {
        Userx user = authenticatedUserService.getAuthenticatedUser();
        if (user == null) {
            throw new ResponseStatusException(HttpStatus.UNAUTHORIZED, "User not authenticated");
        }
        return user;
    }

    /**
     * Loads the authenticated user's own office room and validates the room type.
     *
     * @param user authenticated user
     * @return assigned office room
     */
    private Room loadOwnOfficeOrThrow(Userx user) {
        Long roomId = user.getRoomId();
        if (roomId == null) {
            throw new ResponseStatusException(HttpStatus.NOT_FOUND, "User has no office assigned");
        }

        Room room = roomRepository.findById(roomId)
            .orElseThrow(() -> new ResponseStatusException(HttpStatus.NOT_FOUND, "Assigned room not found"));

        if (room.getRoomType() != RoomType.OFFICE) {
            throw new ResponseStatusException(HttpStatus.NOT_FOUND, "Assigned room is not an office");
        }

        return room;
    }

    /**
     * Maps one entity measurement to the employee-facing climate DTO.
     *
     * @param room room the measurement belongs to
     * @param point measurement entity
     * @return mapped climate DTO
     */
    private ClimateDataDTO mapClimateData(Room room, ClimateDataPoint point) {
        return new ClimateDataDTO(
            room.getId(),
            room.getName(),
            point.getTimestamp(),
            point.getTemperature(),
            point.getHumidity(),
            point.getAirQuality(),
            point.isPrivacyMode()
        );
    }

    /**
     * Aggregates raw points to the requested granularity.
     *
     * @param points ordered source measurements
     * @param granularity requested granularity
     * @return mapped and optionally aggregated points
     */
    private List<ClimateDataPointDTO> aggregate(List<ClimateDataPoint> points, String granularity) {
        String normalized = normalizeGranularity(granularity);
        if ("RAW".equals(normalized)) {
            return points.stream()
                .map(point -> new ClimateDataPointDTO(point.getTimestamp(), point.getTemperature(), point.getHumidity(), point.getAirQuality()))
                .toList();
        }

        Map<LocalDateTime, List<ClimateDataPoint>> grouped = new LinkedHashMap<>();
        for (ClimateDataPoint point : points) {
            LocalDateTime bucket = "HOURLY".equals(normalized)
                ? point.getTimestamp().truncatedTo(ChronoUnit.HOURS)
                : point.getTimestamp().toLocalDate().atStartOfDay();
            grouped.computeIfAbsent(bucket, ignored -> new ArrayList<>()).add(point);
        }

        return grouped.entrySet().stream()
            .map(entry -> {
                List<ClimateDataPoint> values = entry.getValue();
                double avgTemperature = values.stream().mapToDouble(ClimateDataPoint::getTemperature).average().orElse(0.0);
                double avgHumidity = values.stream().mapToDouble(ClimateDataPoint::getHumidity).average().orElse(0.0);
                int avgAirQuality = (int) Math.round(values.stream().mapToInt(ClimateDataPoint::getAirQuality).average().orElse(0.0));
                return new ClimateDataPointDTO(entry.getKey(), avgTemperature, avgHumidity, avgAirQuality);
            })
            .toList();
    }

    /**
     * Normalizes and validates the granularity query parameter.
     *
     * @param granularity raw request value
     * @return upper-case granularity value
     */
    private String normalizeGranularity(String granularity) {
        String normalized = granularity == null ? "RAW" : granularity.trim().toUpperCase(Locale.ROOT);
        if (!"RAW".equals(normalized) && !"HOURLY".equals(normalized) && !"DAILY".equals(normalized)) {
            throw new ResponseStatusException(HttpStatus.BAD_REQUEST, "Invalid granularity. Allowed values: raw, hourly, daily");
        }
        return normalized;
    }
}

