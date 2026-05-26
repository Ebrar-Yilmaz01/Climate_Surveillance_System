package at.qe.skeleton.services;

import at.qe.skeleton.dtos.AbsenceCreateDTO;
import at.qe.skeleton.dtos.AbsenceDTO;
import at.qe.skeleton.dtos.AbsenceUpdateDTO;
import at.qe.skeleton.model.Absence;
import at.qe.skeleton.model.Userx;
import at.qe.skeleton.repositories.AbsenceRepository;
import at.qe.skeleton.repositories.UserxRepository;
import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Service;
import org.springframework.web.server.ResponseStatusException;

import java.time.LocalDateTime;
import java.util.List;

import lombok.extern.slf4j.Slf4j;

/**
 * Service implementing employee-scoped absence management.
 */
@Service
@Slf4j
public class AbsenceService {

    private final AbsenceRepository absenceRepository;
    private final UserxRepository userxRepository;
    private final OccupancyService occupancyService;
    private final RaspberryChangeNotifyService raspberryChangeNotifyService;

    /**
     * Creates a new absence service.
     *
     * @param absenceRepository repository for absence persistence
     * @param userxRepository repository for user lookups
     * @param occupancyService service used to trigger occupancy recalculation hooks
     */
    public AbsenceService(AbsenceRepository absenceRepository,
                          UserxRepository userxRepository,
                          OccupancyService occupancyService,
                          RaspberryChangeNotifyService raspberryChangeNotifyService) {
        this.absenceRepository = absenceRepository;
        this.userxRepository = userxRepository;
        this.occupancyService = occupancyService;
        this.raspberryChangeNotifyService = raspberryChangeNotifyService;
    }

    /**
     * Returns all absences of one user ordered by start timestamp descending.
     *
     * @param userId authenticated user id
     * @return user-scoped absence DTOs
     */
    public List<AbsenceDTO> getAbsencesForUser(Long userId) {
        return absenceRepository.findByUserIdOrderByStartDateDesc(userId).stream()
            .map(this::mapAbsence)
            .toList();
    }

    /**
     * Creates a new absence for one user.
     *
     * @param userId authenticated user id
     * @param absenceCreateDTO creation payload
     * @return created absence DTO
     */
    public AbsenceDTO createAbsence(Long userId, AbsenceCreateDTO absenceCreateDTO) {
        validateDateRange(absenceCreateDTO.startDate(), absenceCreateDTO.endDate());

        Absence absence = new Absence();
        absence.setUserId(userId);
        absence.setStartDate(absenceCreateDTO.startDate());
        absence.setEndDate(absenceCreateDTO.endDate());
        absence.setType(absenceCreateDTO.type());

        Absence savedAbsence = absenceRepository.save(absence);
        triggerOccupancyRecalculationForUserRoom(userId);
        return mapAbsence(savedAbsence);
    }

    /**
     * Updates an existing absence of one user.
     *
     * @param userId authenticated user id
     * @param absenceId absence id
     * @param absenceUpdateDTO update payload
     * @return updated absence DTO
     */
    public AbsenceDTO updateAbsence(Long userId, Long absenceId, AbsenceUpdateDTO absenceUpdateDTO) {
        validateDateRange(absenceUpdateDTO.startDate(), absenceUpdateDTO.endDate());

        Absence existingAbsence = loadOwnAbsenceOrThrow(userId, absenceId);
        existingAbsence.setStartDate(absenceUpdateDTO.startDate());
        existingAbsence.setEndDate(absenceUpdateDTO.endDate());
        existingAbsence.setType(absenceUpdateDTO.type());

        return mapAbsence(absenceRepository.save(existingAbsence));
    }

    /**
     * Deletes an existing absence of one user.
     *
     * @param userId authenticated user id
     * @param absenceId absence id
     */
    public void deleteAbsence(Long userId, Long absenceId) {
        Absence existingAbsence = loadOwnAbsenceOrThrow(userId, absenceId);
        absenceRepository.delete(existingAbsence);
        triggerOccupancyRecalculationForUserRoom(userId);
    }

    /**
     * Loads an absence and enforces that it belongs to the authenticated user.
     *
     * @param userId authenticated user id
     * @param absenceId absence id
     * @return owned absence entity
     */
    private Absence loadOwnAbsenceOrThrow(Long userId, Long absenceId) {
        return absenceRepository.findByIdAndUserId(absenceId, userId)
            .orElseThrow(() -> new ResponseStatusException(HttpStatus.NOT_FOUND, "Absence not found"));
    }

    /**
     * Validates that the start timestamp does not come after the end timestamp.
     *
     * @param startDate start timestamp
     * @param endDate end timestamp
     */
    private void validateDateRange(LocalDateTime startDate, LocalDateTime endDate) {
        if (startDate.isAfter(endDate)) {
            throw new ResponseStatusException(HttpStatus.BAD_REQUEST, "startDate must be before or equal to endDate");
        }
    }

    /**
     * Triggers occupancy recomputation for the user's assigned room if available.
     *
     * @param userId authenticated user id
     */
    private void triggerOccupancyRecalculationForUserRoom(Long userId) {
        userxRepository.findById(userId)
            .map(Userx::getRoomId)
            .ifPresent(roomId -> {
                occupancyService.calculateCurrentOccupancy(roomId);
                try {
                    raspberryChangeNotifyService.notifyOccupancyForRoom(roomId);
                } catch (Exception ex) {
                    log.warn("Raspberry notify failed for room {}", roomId, ex);
                }
            });
    }

    /**
     * Maps an absence entity to its DTO representation.
     *
     * @param absence absence entity
     * @return mapped DTO
     */
    private AbsenceDTO mapAbsence(Absence absence) {
        return new AbsenceDTO(absence.getId(), absence.getStartDate(), absence.getEndDate(), absence.getType());
    }
}
