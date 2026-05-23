package at.qe.skeleton.controllers;

import at.qe.skeleton.dtos.ClimateDataPointDTO;
import at.qe.skeleton.dtos.ClimateHistoryDTO;
import at.qe.skeleton.dtos.RoomClimateDTO;
import at.qe.skeleton.model.Alert;
import at.qe.skeleton.model.ClimateDataPoint;
import at.qe.skeleton.model.Room;
import at.qe.skeleton.model.RoomType;
import at.qe.skeleton.repositories.AlertRepository;
import at.qe.skeleton.repositories.ClimateDataPointRepository;
import at.qe.skeleton.repositories.RoomRepository;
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
import java.util.Comparator;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Locale;
import java.util.Map;

/**
 * REST controller exposing building-wide room climate and alert endpoints for building admins.
 */
@Tag(name = "Building Data Controller")
@RestController
@RequestMapping("/api/building")
@PreAuthorize("hasAuthority('BUILDING_ADMIN')")
public class BuildingDataController {

    private static final String GRANULARITY_HOURLY = "HOURLY";

    private final RoomRepository roomRepository;
    private final ClimateDataPointRepository climateDataPointRepository;
    private final AlertRepository alertRepository;
    private final OccupancyService occupancyService;

    /**
     * Creates a new building data controller.
     *
     * @param roomRepository repository for room access
     * @param climateDataPointRepository repository for climate measurements
     * @param alertRepository repository for alerts
     * @param occupancyService service providing privacy-mode checks
     */
    public BuildingDataController(RoomRepository roomRepository,
                                  ClimateDataPointRepository climateDataPointRepository,
                                  AlertRepository alertRepository,
                                  OccupancyService occupancyService) {
        this.roomRepository = roomRepository;
        this.climateDataPointRepository = climateDataPointRepository;
        this.alertRepository = alertRepository;
        this.occupancyService = occupancyService;
    }

    /**
     * Returns all rooms with their latest climate data.
     *
     * @return list of room climate DTOs
     */
    @Operation(summary = "Get all rooms with current climate values")
    @ApiResponse(responseCode = "200", description = "Room climate data returned.")
    @GetMapping("/rooms")
    public ResponseEntity<List<RoomClimateDTO>> getRoomsWithClimateData() {
        List<RoomClimateDTO> response = roomRepository.findAll().stream()
            .map(this::mapRoomClimate)
            .toList();

        return ResponseEntity.ok(response);
    }

    /**
     * Returns climate history for one room.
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
    @Operation(summary = "Get climate history for one room")
    @ApiResponse(responseCode = "200", description = "Room history returned.")
    @ApiResponse(responseCode = "400", description = "Invalid request parameters.")
    @ApiResponse(responseCode = "404", description = "Room not found.")
    @GetMapping("/rooms/{id}/data")
    public ResponseEntity<ClimateHistoryDTO> getRoomHistory(
        @PathVariable Long id,
        @RequestParam @DateTimeFormat(iso = DateTimeFormat.ISO.DATE_TIME) LocalDateTime from,
        @RequestParam @DateTimeFormat(iso = DateTimeFormat.ISO.DATE_TIME) LocalDateTime to,
        @RequestParam(defaultValue = "raw") String granularity
    ) {
        if (from.isAfter(to)) {
            throw new ResponseStatusException(HttpStatus.BAD_REQUEST, "Parameter 'from' must be before or equal to 'to'");
        }

        Room room = roomRepository.findById(id)
            .orElseThrow(() -> new ResponseStatusException(HttpStatus.NOT_FOUND, "Room not found"));

        String normalizedGranularity = normalizeGranularity(granularity);
        if (room.getRoomType() == RoomType.OFFICE
            && ("RAW".equals(normalizedGranularity) || GRANULARITY_HOURLY.equals(normalizedGranularity))) {
            throw new ResponseStatusException(
                HttpStatus.BAD_REQUEST,
                "OFFICE rooms only support aggregated history. Allowed values: daily, monthly"
            );
        }

        List<ClimateDataPoint> points = climateDataPointRepository
            .findByRoomIdAndTimestampBetweenOrderByTimestampAsc(id, from, to);
        List<ClimateDataPointDTO> mappedPoints = aggregate(points, normalizedGranularity);

        ClimateHistoryDTO response = new ClimateHistoryDTO(id, from, to, normalizedGranularity, mappedPoints);
        return ResponseEntity.ok(response);
    }

    /**
     * Returns all active and historical alerts.
     *
     * @return list of alerts ordered by start time descending
     */
    @Operation(summary = "Get all alerts")
    @ApiResponse(responseCode = "200", description = "Alerts returned.")
    @GetMapping("/alerts")
    public ResponseEntity<List<Alert>> getAlerts() {
        List<Alert> alerts = alertRepository.findAll().stream()
            .sorted(Comparator.comparing(Alert::getStartTime).reversed())
            .toList();

        return ResponseEntity.ok(alerts);
    }

    /**
     * Maps one room to the building-admin room climate response.
     *
     * @param room room entity
     * @return mapped room climate DTO
     */
    private RoomClimateDTO mapRoomClimate(Room room) {
        ClimateDataPoint latest = climateDataPointRepository
            .findTopByRoomIdOrderByTimestampDesc(room.getId())
            .orElse(null);

        return new RoomClimateDTO(
            room.getId(),
            room.getName(),
            room.getRoomType(),
            room.getDepartmentId(),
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

