package at.qe.skeleton.controllers;

import at.qe.skeleton.dtos.ThresholdConfigDTO;
import at.qe.skeleton.dtos.TipCreateDTO;
import at.qe.skeleton.dtos.TipDTO;
import at.qe.skeleton.dtos.TipUpdateDTO;
import at.qe.skeleton.services.ClimateConfigService;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.responses.ApiResponse;
import io.swagger.v3.oas.annotations.tags.Tag;
import jakarta.validation.Valid;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.web.bind.annotation.DeleteMapping;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.PutMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

import java.util.List;

/**
 * REST controller for building-admin threshold and recommendation-tip management.
 */
@Tag(name = "Climate Config Controller")
@RestController
@RequestMapping("/api/building")
@PreAuthorize("hasAuthority('BUILDING_ADMIN')")
public class ClimateConfigController {

    private final ClimateConfigService climateConfigService;

    /**
     * Creates a new climate config controller.
     *
     * @param climateConfigService service implementing threshold and tip operations
     */
    public ClimateConfigController(ClimateConfigService climateConfigService) {
        this.climateConfigService = climateConfigService;
    }

    /**
     * Returns the threshold configuration for one room.
     *
     * @param id room identifier
     * @return threshold configuration DTO
     */
    @Operation(summary = "Get threshold configuration for one room")
    @ApiResponse(responseCode = "200", description = "Threshold configuration returned.")
    @ApiResponse(responseCode = "404", description = "Room or threshold configuration not found.")
    @GetMapping("/rooms/{id}/thresholds")
    public ResponseEntity<ThresholdConfigDTO> getThresholds(@PathVariable Long id) {
        return ResponseEntity.ok(climateConfigService.getThresholds(id));
    }

    /**
     * Creates or updates the threshold configuration for one room.
     *
     * @param id room identifier
     * @param thresholdConfigDTO threshold payload
     * @return persisted threshold configuration DTO
     */
    @Operation(summary = "Set threshold configuration for one room")
    @ApiResponse(responseCode = "200", description = "Threshold configuration persisted.")
    @ApiResponse(responseCode = "404", description = "Room not found.")
    @PutMapping("/rooms/{id}/thresholds")
    public ResponseEntity<ThresholdConfigDTO> setThresholds(@PathVariable Long id,
                                                            @Valid @RequestBody ThresholdConfigDTO thresholdConfigDTO) {
        return ResponseEntity.ok(climateConfigService.upsertThresholds(id, thresholdConfigDTO));
    }

    /**
     * Returns all configured recommendation tips.
     *
     * @return list of tip DTOs
     */
    @Operation(summary = "Get all recommendation tips")
    @ApiResponse(responseCode = "200", description = "Tips returned.")
    @GetMapping("/tips")
    public ResponseEntity<List<TipDTO>> getTips() {
        return ResponseEntity.ok(climateConfigService.getTips());
    }

    /**
     * Creates a new recommendation tip.
     *
     * @param tipCreateDTO tip payload
     * @return created tip DTO
     */
    @Operation(summary = "Create recommendation tip")
    @ApiResponse(responseCode = "201", description = "Tip created.")
    @PostMapping("/tips")
    public ResponseEntity<TipDTO> createTip(@Valid @RequestBody TipCreateDTO tipCreateDTO) {
        return ResponseEntity.status(HttpStatus.CREATED).body(climateConfigService.createTip(tipCreateDTO));
    }

    /**
     * Updates one recommendation tip.
     *
     * @param id tip identifier
     * @param tipUpdateDTO updated tip payload
     * @return updated tip DTO
     */
    @Operation(summary = "Update recommendation tip")
    @ApiResponse(responseCode = "200", description = "Tip updated.")
    @ApiResponse(responseCode = "404", description = "Tip not found.")
    @PutMapping("/tips/{id}")
    public ResponseEntity<TipDTO> updateTip(@PathVariable Long id, @Valid @RequestBody TipUpdateDTO tipUpdateDTO) {
        return ResponseEntity.ok(climateConfigService.updateTip(id, tipUpdateDTO));
    }

    /**
     * Deletes one recommendation tip.
     *
     * @param id tip identifier
     * @return empty response with status {@code 204}
     */
    @Operation(summary = "Delete recommendation tip")
    @ApiResponse(responseCode = "204", description = "Tip deleted.")
    @ApiResponse(responseCode = "404", description = "Tip not found.")
    @DeleteMapping("/tips/{id}")
    public ResponseEntity<Void> deleteTip(@PathVariable Long id) {
        climateConfigService.deleteTip(id);
        return ResponseEntity.noContent().build();
    }
}

