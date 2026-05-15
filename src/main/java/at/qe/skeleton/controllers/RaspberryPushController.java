package at.qe.skeleton.controllers;

import at.qe.skeleton.dtos.RaspberryHintPushDTO;
import at.qe.skeleton.dtos.RaspberryNotifyRequestDTO;
import at.qe.skeleton.services.RaspberryNotifyService;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.responses.ApiResponse;
import io.swagger.v3.oas.annotations.tags.Tag;
import jakarta.validation.Valid;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

/**
 * REST controller for pushing configuration change notifications to Raspberry devices.
 */
@Tag(name = "Raspberry Push Controller")
@RestController
@RequestMapping("/api/raspberry/notify")
public class RaspberryPushController {

    private final RaspberryNotifyService raspberryNotifyService;

    /**
     * Creates a new raspberry push controller instance.
     *
     * @param raspberryNotifyService service responsible for notifying raspberry devices
     */
    public RaspberryPushController(RaspberryNotifyService raspberryNotifyService) {
        this.raspberryNotifyService = raspberryNotifyService;
    }

    /**
     * Requests the Raspberry to sync thresholds.
     *
     * @param request notify target payload
     * @return empty response with status {@code 202}
     */
    @Operation(summary = "Notify raspberry to sync thresholds")
    @ApiResponse(responseCode = "202", description = "Notification accepted.")
    @PostMapping("/thresholds")
    public ResponseEntity<Void> notifyThresholds(@Valid @RequestBody RaspberryNotifyRequestDTO request) {
        raspberryNotifyService.notifyThresholds(request.baseUrl());
        return ResponseEntity.accepted().build();
    }

    /**
     * Requests the Raspberry to sync occupancy.
     *
     * @param request notify target payload
     * @return empty response with status {@code 202}
     */
    @Operation(summary = "Notify raspberry to sync occupancy")
    @ApiResponse(responseCode = "202", description = "Notification accepted.")
    @PostMapping("/occupancy")
    public ResponseEntity<Void> notifyOccupancy(@Valid @RequestBody RaspberryNotifyRequestDTO request) {
        raspberryNotifyService.notifyOccupancy(request.baseUrl());
        return ResponseEntity.accepted().build();
    }

    /**
     * Requests the Raspberry to sync sensor station assignments.
     *
     * @param request notify target payload
     * @return empty response with status {@code 202}
     */
    @Operation(summary = "Notify raspberry to sync sensor stations")
    @ApiResponse(responseCode = "202", description = "Notification accepted.")
    @PostMapping("/sensor-stations")
    public ResponseEntity<Void> notifySensorStations(@Valid @RequestBody RaspberryNotifyRequestDTO request) {
        raspberryNotifyService.notifySensorStations(request.baseUrl());
        return ResponseEntity.accepted().build();
    }

    /**
     * Requests the Raspberry to sync its configuration.
     *
     * @param request notify target payload
     * @return empty response with status {@code 202}
     */
    @Operation(summary = "Notify raspberry to sync configuration")
    @ApiResponse(responseCode = "202", description = "Notification accepted.")
    @PostMapping("/config")
    public ResponseEntity<Void> notifyConfig(@Valid @RequestBody RaspberryNotifyRequestDTO request) {
        raspberryNotifyService.notifyConfig(request.baseUrl());
        return ResponseEntity.accepted().build();
    }

    /**
     * Requests the Raspberry to run a full synchronization.
     *
     * @param request notify target payload
     * @return empty response with status {@code 202}
     */
    @Operation(summary = "Notify raspberry to run a full sync")
    @ApiResponse(responseCode = "202", description = "Notification accepted.")
    @PostMapping("/full")
    public ResponseEntity<Void> notifyFull(@Valid @RequestBody RaspberryNotifyRequestDTO request) {
        raspberryNotifyService.notifyFull(request.baseUrl());
        return ResponseEntity.accepted().build();
    }

    /**
     * Pushes a hint message to the Raspberry.
     *
     * @param request hint push payload
     * @return empty response with status {@code 202}
     */
    @Operation(summary = "Notify raspberry with a hint message")
    @ApiResponse(responseCode = "202", description = "Notification accepted.")
    @PostMapping("/hint")
    public ResponseEntity<Void> notifyHint(@Valid @RequestBody RaspberryHintPushDTO request) {
        raspberryNotifyService.notifyHint(request.baseUrl(), request.hint());
        return ResponseEntity.accepted().build();
    }
}
