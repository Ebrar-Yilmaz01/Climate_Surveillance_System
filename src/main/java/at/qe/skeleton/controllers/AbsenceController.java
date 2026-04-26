package at.qe.skeleton.controllers;

import at.qe.skeleton.dtos.AbsenceCreateDTO;
import at.qe.skeleton.dtos.AbsenceDTO;
import at.qe.skeleton.dtos.AbsenceUpdateDTO;
import at.qe.skeleton.model.Userx;
import at.qe.skeleton.services.AbsenceService;
import at.qe.skeleton.services.AuthenticatedUserService;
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
import org.springframework.web.server.ResponseStatusException;

import java.util.List;

/**
 * REST controller exposing employee-facing endpoints for absence management.
 */
@Tag(name = "Absence Controller")
@RestController
@RequestMapping("/api/user/absences")
@PreAuthorize("hasAnyAuthority('EMPLOYEE','DEPARTMENT_HEAD','MANAGEMENT','BUILDING_ADMIN','SYSTEM_ADMIN')")
public class AbsenceController {

    private final AbsenceService absenceService;
    private final AuthenticatedUserService authenticatedUserService;

    /**
     * Creates a new absence controller.
     *
     * @param absenceService service implementing absence operations
     * @param authenticatedUserService service providing the authenticated user
     */
    public AbsenceController(AbsenceService absenceService,
                             AuthenticatedUserService authenticatedUserService) {
        this.absenceService = absenceService;
        this.authenticatedUserService = authenticatedUserService;
    }

    /**
     * Returns all absences of the authenticated employee.
     *
     * @return user-scoped absence list
     */
    @Operation(summary = "Get own absences")
    @ApiResponse(responseCode = "200", description = "Own absences returned.")
    @GetMapping
    public ResponseEntity<List<AbsenceDTO>> getOwnAbsences() {
        Userx user = loadAuthenticatedUserOrThrow();
        return ResponseEntity.ok(absenceService.getAbsencesForUser(user.getId()));
    }

    /**
     * Creates one absence for the authenticated employee.
     *
     * @param absenceCreateDTO creation payload
     * @return created absence DTO
     */
    @Operation(summary = "Create own absence")
    @ApiResponse(responseCode = "201", description = "Absence created.")
    @ApiResponse(responseCode = "400", description = "Invalid absence date range.")
    @PostMapping
    public ResponseEntity<AbsenceDTO> createOwnAbsence(@Valid @RequestBody AbsenceCreateDTO absenceCreateDTO) {
        Userx user = loadAuthenticatedUserOrThrow();
        return ResponseEntity.status(HttpStatus.CREATED).body(absenceService.createAbsence(user.getId(), absenceCreateDTO));
    }

    /**
     * Updates one absence belonging to the authenticated employee.
     *
     * @param id absence id
     * @param absenceUpdateDTO update payload
     * @return updated absence DTO
     */
    @Operation(summary = "Update own absence")
    @ApiResponse(responseCode = "200", description = "Absence updated.")
    @ApiResponse(responseCode = "404", description = "Absence not found.")
    @PutMapping("/{id}")
    public ResponseEntity<AbsenceDTO> updateOwnAbsence(@PathVariable Long id,
                                                       @Valid @RequestBody AbsenceUpdateDTO absenceUpdateDTO) {
        Userx user = loadAuthenticatedUserOrThrow();
        return ResponseEntity.ok(absenceService.updateAbsence(user.getId(), id, absenceUpdateDTO));
    }

    /**
     * Deletes one absence belonging to the authenticated employee.
     *
     * @param id absence id
     * @return empty response with status {@code 204}
     */
    @Operation(summary = "Delete own absence")
    @ApiResponse(responseCode = "204", description = "Absence deleted.")
    @ApiResponse(responseCode = "404", description = "Absence not found.")
    @DeleteMapping("/{id}")
    public ResponseEntity<Void> deleteOwnAbsence(@PathVariable Long id) {
        Userx user = loadAuthenticatedUserOrThrow();
        absenceService.deleteAbsence(user.getId(), id);
        return ResponseEntity.noContent().build();
    }

    /**
     * Loads the currently authenticated user or throws a {@code 401} response.
     *
     * @return authenticated user entity
     */
    private Userx loadAuthenticatedUserOrThrow() {
        Userx user = authenticatedUserService.getAuthenticatedUser();
        if (user == null) {
            throw new ResponseStatusException(HttpStatus.UNAUTHORIZED, "User not authenticated");
        }
        return user;
    }
}

