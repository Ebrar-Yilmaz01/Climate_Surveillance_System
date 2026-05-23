package at.qe.skeleton.controllers;

import at.qe.skeleton.dtos.DepartmentMetricDTO;
import at.qe.skeleton.dtos.DepartmentViolationDTO;
import at.qe.skeleton.dtos.ManagementDashboardDTO;
import at.qe.skeleton.dtos.TrendDTO;
import at.qe.skeleton.model.ClimateDataPoint;
import at.qe.skeleton.model.Department;
import at.qe.skeleton.model.Room;
import at.qe.skeleton.repositories.AlertRepository;
import at.qe.skeleton.repositories.ClimateDataPointRepository;
import at.qe.skeleton.repositories.DepartmentRepository;
import at.qe.skeleton.repositories.RoomRepository;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.responses.ApiResponse;
import io.swagger.v3.oas.annotations.tags.Tag;
import org.springframework.format.annotation.DateTimeFormat;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;
import org.springframework.web.server.ResponseStatusException;

import java.time.DayOfWeek;
import java.time.LocalDateTime;
import java.time.LocalTime;
import java.time.temporal.TemporalAdjusters;
import java.util.ArrayList;
import java.util.Comparator;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.Optional;

/**
 * REST controller exposing aggregated management dashboards and trend endpoints.
 */
@Tag(name = "Management Controller")
@RestController
@RequestMapping("/api/management")
@PreAuthorize("hasAuthority('MANAGEMENT')")
public class ManagementController {

    private static final String GRANULARITY_WEEKLY = "WEEKLY";
    private static final String GRANULARITY_MONTHLY = "MONTHLY";

    private final RoomRepository roomRepository;
    private final DepartmentRepository departmentRepository;
    private final AlertRepository alertRepository;
    private final ClimateDataPointRepository climateDataPointRepository;

    /**
     * Creates a new management controller.
     *
     * @param roomRepository repository for room data
     * @param departmentRepository repository for department data
     * @param alertRepository repository for alerts
     * @param climateDataPointRepository repository for climate data points
     */
    public ManagementController(RoomRepository roomRepository,
                                DepartmentRepository departmentRepository,
                                AlertRepository alertRepository,
                                ClimateDataPointRepository climateDataPointRepository) {
        this.roomRepository = roomRepository;
        this.departmentRepository = departmentRepository;
        this.alertRepository = alertRepository;
        this.climateDataPointRepository = climateDataPointRepository;
    }

    /**
     * Returns company-wide climate averages and total active alerts.
     *
     * @return aggregated management dashboard metrics
     */
    @Operation(summary = "Get management dashboard overview")
    @ApiResponse(responseCode = "200", description = "Management dashboard data returned.")
    @GetMapping("/dashboard")
    public ResponseEntity<ManagementDashboardDTO> getDashboard() {
        List<Room> rooms = roomRepository.findAll();
        List<ClimateDataPoint> latestPoints = new ArrayList<>();
        Map<Long, List<ClimateDataPoint>> departmentPoints = new LinkedHashMap<>();

        for (Room room : rooms) {
            Optional<ClimateDataPoint> latest = climateDataPointRepository.findTopByRoomIdOrderByTimestampDesc(room.getId());
            latest.ifPresent(point -> {
                latestPoints.add(point);
                if (room.getDepartmentId() != null) {
                    departmentPoints.computeIfAbsent(room.getDepartmentId(), ignored -> new ArrayList<>()).add(point);
                }
            });
        }

        Averages companyAverages = calculateAverages(latestPoints);
        long totalActiveAlerts = alertRepository.countByEndTimeIsNull();

        Map<Long, String> departmentNames = departmentRepository.findAll().stream()
            .filter(department -> department.getId() != null)
            .collect(LinkedHashMap::new,
                (map, department) -> map.put(department.getId(), department.getName()),
                Map::putAll);

        List<DepartmentMetricDTO> metrics = departmentPoints.entrySet().stream()
            .map(entry -> mapDepartmentMetric(entry.getKey(), departmentNames.get(entry.getKey()), entry.getValue()))
            .sorted(Comparator.comparing(metric -> Optional.ofNullable(metric.departmentName()).orElse("")))
            .toList();

        ManagementDashboardDTO response = new ManagementDashboardDTO(
            companyAverages.averageTemperature(),
            companyAverages.averageHumidity(),
            companyAverages.averageAirQuality(),
            totalActiveAlerts,
            metrics
        );

        return ResponseEntity.ok(response);
    }

    /**
     * Returns alert counts per department in the given time range.
     *
     * @param from inclusive lower timestamp bound
     * @param to inclusive upper timestamp bound
     * @return department-level violation counts
     */
    @Operation(summary = "Get alert counts per department")
    @ApiResponse(responseCode = "200", description = "Department violation counts returned.")
    @ApiResponse(responseCode = "400", description = "Invalid request parameters.")
    @GetMapping("/violations/departments")
    public ResponseEntity<List<DepartmentViolationDTO>> getDepartmentViolations(
        @RequestParam @DateTimeFormat(iso = DateTimeFormat.ISO.DATE_TIME) LocalDateTime from,
        @RequestParam @DateTimeFormat(iso = DateTimeFormat.ISO.DATE_TIME) LocalDateTime to
    ) {
        if (from.isAfter(to)) {
            throw new ResponseStatusException(HttpStatus.BAD_REQUEST, "Parameter 'from' must be before or equal to 'to'");
        }

        List<Room> rooms = roomRepository.findAll();
        Map<Long, List<Long>> roomIdsByDepartment = new LinkedHashMap<>();
        for (Room room : rooms) {
            if (room.getDepartmentId() == null || room.getId() == null) {
                continue;
            }
            roomIdsByDepartment.computeIfAbsent(room.getDepartmentId(), ignored -> new ArrayList<>()).add(room.getId());
        }

        List<DepartmentViolationDTO> response = departmentRepository.findAll().stream()
            .filter(department -> department.getId() != null)
            .sorted(Comparator.comparing(Department::getName, Comparator.nullsLast(String::compareToIgnoreCase)))
            .map(department -> {
                List<Long> roomIds = roomIdsByDepartment.getOrDefault(department.getId(), List.of());
                long count = roomIds.isEmpty()
                    ? 0L
                    : alertRepository.countByRoomIdInAndStartTimeBetween(roomIds, from, to);
                return new DepartmentViolationDTO(department.getId(), department.getName(), count);
            })
            .toList();

        return ResponseEntity.ok(response);
    }

    /**
     * Returns company-wide climate trends aggregated by week or month.
     *
     * @param granularity requested trend granularity (weekly or monthly)
     * @param from optional lower timestamp bound, defaults to last 12 periods
     * @param to optional upper timestamp bound, defaults to now
     * @return aggregated trend values per period
     */
    @Operation(summary = "Get climate trends over time")
    @ApiResponse(responseCode = "200", description = "Climate trends returned.")
    @ApiResponse(responseCode = "400", description = "Invalid request parameters.")
    @GetMapping("/trends")
    public ResponseEntity<List<TrendDTO>> getTrends(
        @RequestParam(defaultValue = "weekly") String granularity,
        @RequestParam(required = false) @DateTimeFormat(iso = DateTimeFormat.ISO.DATE_TIME) LocalDateTime from,
        @RequestParam(required = false) @DateTimeFormat(iso = DateTimeFormat.ISO.DATE_TIME) LocalDateTime to
    ) {
        String normalizedGranularity = normalizeTrendGranularity(granularity);
        LocalDateTime resolvedTo = to != null ? to : LocalDateTime.now();
        LocalDateTime resolvedFrom = from != null
            ? from
            : defaultFromForGranularity(normalizedGranularity, resolvedTo);

        if (resolvedFrom.isAfter(resolvedTo)) {
            throw new ResponseStatusException(HttpStatus.BAD_REQUEST, "Parameter 'from' must be before or equal to 'to'");
        }

        List<ClimateDataPoint> points = climateDataPointRepository.findByTimestampBetweenOrderByTimestampAsc(
            resolvedFrom,
            resolvedTo
        );

        Map<LocalDateTime, List<ClimateDataPoint>> grouped = new LinkedHashMap<>();
        for (ClimateDataPoint point : points) {
            LocalDateTime bucket = toTrendBucket(point.getTimestamp(), normalizedGranularity);
            grouped.computeIfAbsent(bucket, ignored -> new ArrayList<>()).add(point);
        }

        List<TrendDTO> response = grouped.entrySet().stream()
            .map(entry -> mapTrend(entry.getKey(), normalizedGranularity, entry.getValue()))
            .toList();

        return ResponseEntity.ok(response);
    }

    private Averages calculateAverages(List<ClimateDataPoint> points) {
        if (points == null || points.isEmpty()) {
            return new Averages(0.0, 0.0, 0);
        }
        double avgTemperature = points.stream().mapToDouble(ClimateDataPoint::getTemperature).average().orElse(0.0);
        double avgHumidity = points.stream().mapToDouble(ClimateDataPoint::getHumidity).average().orElse(0.0);
        int avgAirQuality = (int) Math.round(points.stream().mapToInt(ClimateDataPoint::getAirQuality).average().orElse(0.0));
        return new Averages(avgTemperature, avgHumidity, avgAirQuality);
    }

    private DepartmentMetricDTO mapDepartmentMetric(Long departmentId, String departmentName, List<ClimateDataPoint> points) {
        Averages averages = calculateAverages(points);
        return new DepartmentMetricDTO(
            departmentId,
            departmentName,
            averages.averageTemperature(),
            averages.averageHumidity(),
            averages.averageAirQuality()
        );
    }

    private TrendDTO mapTrend(LocalDateTime bucketStart, String granularity, List<ClimateDataPoint> points) {
        Averages averages = calculateAverages(points);
        LocalDateTime bucketEnd = GRANULARITY_WEEKLY.equals(granularity)
            ? bucketStart.toLocalDate().plusDays(6).atTime(LocalTime.MAX)
            : bucketStart.toLocalDate().plusMonths(1).minusDays(1).atTime(LocalTime.MAX);

        return new TrendDTO(
            bucketStart,
            bucketEnd,
            averages.averageTemperature(),
            averages.averageHumidity(),
            averages.averageAirQuality()
        );
    }

    private LocalDateTime toTrendBucket(LocalDateTime timestamp, String granularity) {
        if (GRANULARITY_MONTHLY.equals(granularity)) {
            return timestamp.withDayOfMonth(1).toLocalDate().atStartOfDay();
        }
        return timestamp.toLocalDate()
            .with(TemporalAdjusters.previousOrSame(DayOfWeek.MONDAY))
            .atStartOfDay();
    }

    private LocalDateTime defaultFromForGranularity(String granularity, LocalDateTime resolvedTo) {
        return GRANULARITY_MONTHLY.equals(granularity) ? resolvedTo.minusMonths(12) : resolvedTo.minusWeeks(12);
    }

    private String normalizeTrendGranularity(String granularity) {
        String normalized = granularity == null ? GRANULARITY_WEEKLY : granularity.trim().toUpperCase(Locale.ROOT);
        if (!GRANULARITY_WEEKLY.equals(normalized) && !GRANULARITY_MONTHLY.equals(normalized)) {
            throw new ResponseStatusException(HttpStatus.BAD_REQUEST, "Invalid granularity. Allowed values: weekly, monthly");
        }
        return normalized;
    }

    private record Averages(double averageTemperature, double averageHumidity, int averageAirQuality) {
    }
}
