package at.qe.skeleton.controllers;

import at.qe.skeleton.dtos.ClimateDataPointDTO;
import at.qe.skeleton.dtos.ClimateHistoryDTO;
import at.qe.skeleton.dtos.DepartmentOverviewDTO;
import at.qe.skeleton.dtos.RoomSummaryDTO;
import at.qe.skeleton.model.Absence;
import at.qe.skeleton.model.Alert;
import at.qe.skeleton.model.ClimateDataPoint;
import at.qe.skeleton.model.Room;
import at.qe.skeleton.model.RoomType;
import at.qe.skeleton.model.Userx;
import at.qe.skeleton.repositories.AbsenceRepository;
import at.qe.skeleton.repositories.AlertRepository;
import at.qe.skeleton.repositories.ClimateDataPointRepository;
import at.qe.skeleton.repositories.RoomRepository;
import at.qe.skeleton.services.AuthenticatedUserService;
import at.qe.skeleton.services.OccupancyService;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.responses.ApiResponse;
import io.swagger.v3.oas.annotations.tags.Tag;
import org.springframework.format.annotation.DateTimeFormat;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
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
import java.util.Objects;

/**
 * REST controller exposing department-scoped climate, alert, and absence endpoints.
 */
@Tag(name = "Department Controller")
@RestController
@RequestMapping("/api/department")
@PreAuthorize("hasAnyAuthority('DEPARTMENT_HEAD','MANAGEMENT','BUILDING_ADMIN')")
public class DepartmentController {

    private static final String GRANULARITY_HOURLY = "HOURLY";

    private final AuthenticatedUserService authenticatedUserService;
    private final OccupancyService occupancyService;
    private final RoomRepository roomRepository;
    private final ClimateDataPointRepository climateDataPointRepository;
    private final AlertRepository alertRepository;
    private final AbsenceRepository absenceRepository;

    /**
     * Creates a new department controller.
     *
     * @param authenticatedUserService service providing the authenticated user
     * @param occupancyService service for occupancy and privacy checks
     * @param roomRepository repository for room access
     * @param climateDataPointRepository repository for climate measurements
     * @param alertRepository repository for alerts
     * @param absenceRepository repository for absences
     */
    public DepartmentController(AuthenticatedUserService authenticatedUserService,
                                OccupancyService occupancyService,
                                RoomRepository roomRepository,
                                ClimateDataPointRepository climateDataPointRepository,
                                AlertRepository alertRepository,
                                AbsenceRepository absenceRepository) {
        this.authenticatedUserService = authenticatedUserService;
        this.occupancyService = occupancyService;
        this.roomRepository = roomRepository;
        this.climateDataPointRepository = climateDataPointRepository;
        this.alertRepository = alertRepository;
        this.absenceRepository = absenceRepository;
    }

    /**
     * Returns an overview of the authenticated department including alert statistics.
     *
     * @return department overview DTO
     */
    @Operation(summary = "Get department overview with alert statistics")
    @ApiResponse(responseCode = "200", description = "Department overview returned.")
    @GetMapping("/overview")
    public ResponseEntity<DepartmentOverviewDTO> getOverview() {
        Long departmentId = loadAuthenticatedDepartmentIdOrThrow();
        List<Room> rooms = roomRepository.findByDepartmentId(departmentId);
        List<Long> roomIds = rooms.stream().map(Room::getId).filter(Objects::nonNull).toList();
        List<Alert> alerts = roomIds.isEmpty() ? List.of() : alertRepository.findByRoomIdInOrderByStartTimeDesc(roomIds);

        long officeRooms = rooms.stream().filter(room -> room.getRoomType() == RoomType.OFFICE).count();
        long commonRooms = rooms.stream().filter(room -> room.getRoomType() == RoomType.COMMON).count();
        long activeAlerts = alerts.stream().filter(alert -> alert.getEndTime() == null).count();

        DepartmentOverviewDTO response = new DepartmentOverviewDTO(
            departmentId,
            rooms.size(),
            officeRooms,
            commonRooms,
            alerts.size(),
            activeAlerts
        );

        return ResponseEntity.ok(response);
    }

    /**
     * Returns all rooms of the authenticated department with their latest climate values.
     *
     * @return room summaries with the latest values
     */
    @Operation(summary = "Get all rooms in own department with current values")
    @ApiResponse(responseCode = "200", description = "Room summaries returned.")
    @GetMapping("/rooms")
    public ResponseEntity<List<RoomSummaryDTO>> getDepartmentRooms() {
        Long departmentId = loadAuthenticatedDepartmentIdOrThrow();

        List<RoomSummaryDTO> response = roomRepository.findByDepartmentId(departmentId).stream()
            .map(this::mapRoomSummary)
            .toList();

        return ResponseEntity.ok(response);
    }

    /**
     * Returns climate history for one room in the authenticated user's department.
     *
     * For OFFICE rooms only aggregated data is allowed ({@code daily} or {@code monthly}).
     * COMMON rooms support full granularity including raw values.
     *
     * @param id room identifier
     * @param from inclusive lower timestamp bound
     * @param to inclusive upper timestamp bound
     * @param granularity requested granularity
     * @return history payload for the selected room
     */
    @Operation(summary = "Get climate history for one department room")
    @ApiResponse(responseCode = "200", description = "Room history returned.")
    @ApiResponse(responseCode = "400", description = "Invalid request parameters.")
    @ApiResponse(responseCode = "404", description = "Room not found in department.")
    @GetMapping("/rooms/{id}/history")
    public ResponseEntity<ClimateHistoryDTO> getRoomHistory(
        @PathVariable Long id,
        @RequestParam @DateTimeFormat(iso = DateTimeFormat.ISO.DATE_TIME) LocalDateTime from,
        @RequestParam @DateTimeFormat(iso = DateTimeFormat.ISO.DATE_TIME) LocalDateTime to,
        @RequestParam(defaultValue = "raw") String granularity
    ) {
        if (from.isAfter(to)) {
            throw new ResponseStatusException(HttpStatus.BAD_REQUEST, "Parameter 'from' must be before or equal to 'to'");
        }

        Long departmentId = loadAuthenticatedDepartmentIdOrThrow();
        Room room = loadDepartmentRoomOrThrow(id, departmentId);

        String normalizedGranularity = normalizeGranularity(granularity);
        if (room.getRoomType() == RoomType.OFFICE
            && ("RAW".equals(normalizedGranularity) || GRANULARITY_HOURLY.equals(normalizedGranularity))) {
            throw new ResponseStatusException(
                HttpStatus.BAD_REQUEST,
                "OFFICE rooms only support aggregated history. Allowed values: daily, monthly"
            );
        }

        List<ClimateDataPoint> points = climateDataPointRepository.findByRoomIdAndTimestampBetweenOrderByTimestampAsc(id, from, to);
        List<ClimateDataPointDTO> mappedPoints = aggregate(points, normalizedGranularity);

        ClimateHistoryDTO response = new ClimateHistoryDTO(id, from, to, normalizedGranularity, mappedPoints);
        return ResponseEntity.ok(response);
    }

    /**
     * Returns all alerts of the authenticated user's department.
     *
     * @return department-scoped alerts
     */
    @Operation(summary = "Get all alerts in own department")
    @ApiResponse(responseCode = "200", description = "Department alerts returned.")
    @GetMapping("/alerts")
    public ResponseEntity<List<Alert>> getDepartmentAlerts() {
        Long departmentId = loadAuthenticatedDepartmentIdOrThrow();
        List<Long> roomIds = roomRepository.findByDepartmentId(departmentId).stream()
            .map(Room::getId)
            .filter(Objects::nonNull)
            .toList();

        if (roomIds.isEmpty()) {
            return ResponseEntity.ok(List.of());
        }

        return ResponseEntity.ok(alertRepository.findByRoomIdInOrderByStartTimeDesc(roomIds));
    }

    /**
     * Returns all absences of users assigned to the authenticated user's department.
     *
     * @return department-scoped absences
     */
    @Operation(summary = "Get all absences in own department")
    @ApiResponse(responseCode = "200", description = "Department absences returned.")
    @GetMapping("/absences")
    public ResponseEntity<List<Absence>> getDepartmentAbsences() {
        Long departmentId = loadAuthenticatedDepartmentIdOrThrow();
        return ResponseEntity.ok(absenceRepository.findByDepartmentIdOrderByStartDateDesc(departmentId));
    }

    /**
     * Loads the authenticated user and returns its assigned department identifier.
     *
     * @return authenticated department identifier
     */
    private Long loadAuthenticatedDepartmentIdOrThrow() {
        Userx user = authenticatedUserService.getAuthenticatedUser();
        if (user == null) {
            throw new ResponseStatusException(HttpStatus.UNAUTHORIZED, "User not authenticated");
        }
        if (user.getDepartmentId() == null) {
            throw new ResponseStatusException(HttpStatus.NOT_FOUND, "User has no department assigned");
        }
        return user.getDepartmentId();
    }

    /**
     * Loads one room and enforces department scoping.
     *
     * @param roomId room identifier
     * @param departmentId department identifier
     * @return room entity scoped to the department
     */
    private Room loadDepartmentRoomOrThrow(Long roomId, Long departmentId) {
        Room room = roomRepository.findById(roomId)
            .orElseThrow(() -> new ResponseStatusException(HttpStatus.NOT_FOUND, "Room not found"));

        if (!departmentId.equals(room.getDepartmentId())) {
            throw new ResponseStatusException(HttpStatus.NOT_FOUND, "Room not found in authenticated department");
        }

        return room;
    }

    /**
     * Maps one room to the department room-summary response.
     *
     * @param room room entity
     * @return mapped room summary
     */
    private RoomSummaryDTO mapRoomSummary(Room room) {
        ClimateDataPoint latest = climateDataPointRepository.findTopByRoomIdOrderByTimestampDesc(room.getId()).orElse(null);

        return new RoomSummaryDTO(
            room.getId(),
            room.getName(),
            room.getRoomType(),
            room.getFloor(),
            latest != null ? latest.getTimestamp() : null,
            latest != null ? latest.getTemperature() : null,
            latest != null ? latest.getHumidity() : null,
            latest != null ? latest.getAirQuality() : null,
            occupancyService.isPrivacyActive(room.getId())
        );
    }

    /**
     * Aggregates climate points to the requested granularity.
     *
     * @param points source measurements in chronological order
     * @param granularity normalized granularity value
     * @return raw or aggregated climate points
     */
    private List<ClimateDataPointDTO> aggregate(List<ClimateDataPoint> points, String granularity) {
        if ("RAW".equals(granularity)) {
            return points.stream()
                .map(point -> new ClimateDataPointDTO(point.getTimestamp(), point.getTemperature(), point.getHumidity(), point.getAirQuality()))
                .toList();
        }

        Map<LocalDateTime, List<ClimateDataPoint>> grouped = new LinkedHashMap<>();
        for (ClimateDataPoint point : points) {
            LocalDateTime bucket;
            if (GRANULARITY_HOURLY.equals(granularity)) {
                bucket = point.getTimestamp().truncatedTo(ChronoUnit.HOURS);
            } else if ("DAILY".equals(granularity)) {
                bucket = point.getTimestamp().toLocalDate().atStartOfDay();
            } else {
                bucket = point.getTimestamp().withDayOfMonth(1).toLocalDate().atStartOfDay();
            }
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
     * Normalizes and validates the requested history granularity.
     *
     * @param granularity raw query parameter
     * @return normalized upper-case granularity
     */
    private String normalizeGranularity(String granularity) {
        String normalized = granularity == null ? "RAW" : granularity.trim().toUpperCase(Locale.ROOT);
        if (!"RAW".equals(normalized)
            && !GRANULARITY_HOURLY.equals(normalized)
            && !"DAILY".equals(normalized)
            && !"MONTHLY".equals(normalized)) {
            throw new ResponseStatusException(
                HttpStatus.BAD_REQUEST,
                "Invalid granularity. Allowed values: raw, hourly, daily, monthly"
            );
        }
        return normalized;
    }
}

