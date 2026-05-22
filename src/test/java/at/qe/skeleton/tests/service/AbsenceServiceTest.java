package at.qe.skeleton.tests.service;

import at.qe.skeleton.dtos.AbsenceCreateDTO;
import at.qe.skeleton.dtos.AbsenceDTO;
import at.qe.skeleton.dtos.AbsenceUpdateDTO;
import at.qe.skeleton.model.Absence;
import at.qe.skeleton.model.AbsenceType;
import at.qe.skeleton.model.Userx;
import at.qe.skeleton.repositories.AbsenceRepository;
import at.qe.skeleton.repositories.UserxRepository;
import at.qe.skeleton.services.AbsenceService;
import at.qe.skeleton.services.OccupancyService;
import at.qe.skeleton.services.RaspberryChangeNotifyService;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.ArgumentCaptor;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.web.server.ResponseStatusException;

import java.time.LocalDateTime;
import java.util.List;
import java.util.Optional;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

@ExtendWith(MockitoExtension.class)
class AbsenceServiceTest {

    @Mock
    private AbsenceRepository absenceRepository;

    @Mock
    private UserxRepository userxRepository;

    @Mock
    private OccupancyService occupancyService;

    @Mock
    private RaspberryChangeNotifyService raspberryChangeNotifyService;

    @InjectMocks
    private AbsenceService absenceService;

    @Test
    void getAbsencesForUser_shouldReturnMappedDtos() {
        Long userId = 1L;
        LocalDateTime start1 = LocalDateTime.of(2026, 5, 20, 9, 0);
        LocalDateTime end1 = LocalDateTime.of(2026, 5, 21, 18, 0);
        LocalDateTime start2 = LocalDateTime.of(2026, 4, 10, 8, 0);
        LocalDateTime end2 = LocalDateTime.of(2026, 4, 10, 17, 0);

        Absence absence1 = new Absence();
        absence1.setId(11L);
        absence1.setUserId(userId);
        absence1.setStartDate(start1);
        absence1.setEndDate(end1);
        absence1.setType(AbsenceType.VACATION);

        Absence absence2 = new Absence();
        absence2.setId(12L);
        absence2.setUserId(userId);
        absence2.setStartDate(start2);
        absence2.setEndDate(end2);
        absence2.setType(AbsenceType.SICK_LEAVE);

        when(absenceRepository.findByUserIdOrderByStartDateDesc(userId)).thenReturn(List.of(absence1, absence2));

        List<AbsenceDTO> result = absenceService.getAbsencesForUser(userId);

        assertEquals(2, result.size());
        assertEquals(11L, result.get(0).id());
        assertEquals(start1, result.get(0).startDate());
        assertEquals(end1, result.get(0).endDate());
        assertEquals(AbsenceType.VACATION, result.get(0).type());

        assertEquals(12L, result.get(1).id());
        assertEquals(start2, result.get(1).startDate());
        assertEquals(end2, result.get(1).endDate());
        assertEquals(AbsenceType.SICK_LEAVE, result.get(1).type());

        verify(absenceRepository).findByUserIdOrderByStartDateDesc(userId);
    }

    @Test
    void createAbsence_shouldSaveAndReturnDto_andTriggerOccupancyRecalculation_whenUserHasRoom() {
        Long userId = 5L;
        Long roomId = 99L;
        LocalDateTime start = LocalDateTime.of(2026, 6, 1, 9, 0);
        LocalDateTime end = LocalDateTime.of(2026, 6, 3, 18, 0);

        AbsenceCreateDTO dto = new AbsenceCreateDTO(start, end, AbsenceType.VACATION);

        Userx user = new Userx();
        user.setId(userId);
        user.setRoomId(roomId);

        Absence saved = new Absence();
        saved.setId(100L);
        saved.setUserId(userId);
        saved.setStartDate(start);
        saved.setEndDate(end);
        saved.setType(AbsenceType.VACATION);

        when(absenceRepository.save(any(Absence.class))).thenReturn(saved);
        when(userxRepository.findById(userId)).thenReturn(Optional.of(user));

        AbsenceDTO result = absenceService.createAbsence(userId, dto);

        assertNotNull(result);
        assertEquals(100L, result.id());
        assertEquals(start, result.startDate());
        assertEquals(end, result.endDate());
        assertEquals(AbsenceType.VACATION, result.type());

        ArgumentCaptor<Absence> captor = ArgumentCaptor.forClass(Absence.class);
        verify(absenceRepository).save(captor.capture());
        Absence captured = captor.getValue();
        assertEquals(userId, captured.getUserId());
        assertEquals(start, captured.getStartDate());
        assertEquals(end, captured.getEndDate());
        assertEquals(AbsenceType.VACATION, captured.getType());

        verify(userxRepository).findById(userId);
        verify(occupancyService).calculateCurrentOccupancy(roomId);
    }

    @Test
    void createAbsence_shouldSaveAndReturnDto_andNotTriggerOccupancyRecalculation_whenUserHasNoRoom() {
        Long userId = 5L;
        LocalDateTime start = LocalDateTime.of(2026, 6, 1, 9, 0);
        LocalDateTime end = LocalDateTime.of(2026, 6, 3, 18, 0);

        AbsenceCreateDTO dto = new AbsenceCreateDTO(start, end, AbsenceType.OTHER);

        Userx user = new Userx();
        user.setId(userId);
        user.setRoomId(null);

        Absence saved = new Absence();
        saved.setId(101L);
        saved.setUserId(userId);
        saved.setStartDate(start);
        saved.setEndDate(end);
        saved.setType(AbsenceType.OTHER);

        when(absenceRepository.save(any(Absence.class))).thenReturn(saved);
        when(userxRepository.findById(userId)).thenReturn(Optional.of(user));

        AbsenceDTO result = absenceService.createAbsence(userId, dto);

        assertEquals(101L, result.id());
        assertEquals(AbsenceType.OTHER, result.type());

        verify(absenceRepository).save(any(Absence.class));
        verify(userxRepository).findById(userId);
        verify(occupancyService, never()).calculateCurrentOccupancy(any());
    }

    @Test
    void createAbsence_shouldSaveAndReturnDto_andNotTriggerOccupancyRecalculation_whenUserDoesNotExist() {
        Long userId = 5L;
        LocalDateTime start = LocalDateTime.of(2026, 6, 1, 9, 0);
        LocalDateTime end = LocalDateTime.of(2026, 6, 3, 18, 0);

        AbsenceCreateDTO dto = new AbsenceCreateDTO(start, end, AbsenceType.SICK_LEAVE);

        Absence saved = new Absence();
        saved.setId(102L);
        saved.setUserId(userId);
        saved.setStartDate(start);
        saved.setEndDate(end);
        saved.setType(AbsenceType.SICK_LEAVE);

        when(absenceRepository.save(any(Absence.class))).thenReturn(saved);
        when(userxRepository.findById(userId)).thenReturn(Optional.empty());

        AbsenceDTO result = absenceService.createAbsence(userId, dto);

        assertEquals(102L, result.id());
        assertEquals(AbsenceType.SICK_LEAVE, result.type());

        verify(absenceRepository).save(any(Absence.class));
        verify(userxRepository).findById(userId);
        verify(occupancyService, never()).calculateCurrentOccupancy(any());
    }

    @Test
    void createAbsence_shouldThrowBadRequest_whenStartDateIsAfterEndDate() {
        Long userId = 5L;
        AbsenceCreateDTO dto = new AbsenceCreateDTO(
                LocalDateTime.of(2026, 6, 4, 10, 0),
                LocalDateTime.of(2026, 6, 3, 10, 0),
                AbsenceType.VACATION
        );

        ResponseStatusException exception = assertThrows(
                ResponseStatusException.class,
                () -> absenceService.createAbsence(userId, dto)
        );

        assertEquals(400, exception.getStatusCode().value());
        assertEquals("startDate must be before or equal to endDate", exception.getReason());

        verify(absenceRepository, never()).save(any());
        verify(userxRepository, never()).findById(any());
        verify(occupancyService, never()).calculateCurrentOccupancy(any());
    }

    @Test
    void updateAbsence_shouldUpdateOwnedAbsence_andReturnDto() {
        Long userId = 7L;
        Long absenceId = 55L;
        LocalDateTime newStart = LocalDateTime.of(2026, 7, 1, 8, 0);
        LocalDateTime newEnd = LocalDateTime.of(2026, 7, 2, 17, 0);

        AbsenceUpdateDTO dto = new AbsenceUpdateDTO(newStart, newEnd, AbsenceType.PARENTAL_LEAVE);

        Absence existing = new Absence();
        existing.setId(absenceId);
        existing.setUserId(userId);
        existing.setStartDate(LocalDateTime.of(2026, 6, 1, 8, 0));
        existing.setEndDate(LocalDateTime.of(2026, 6, 2, 17, 0));
        existing.setType(AbsenceType.VACATION);

        Absence saved = new Absence();
        saved.setId(absenceId);
        saved.setUserId(userId);
        saved.setStartDate(newStart);
        saved.setEndDate(newEnd);
        saved.setType(AbsenceType.PARENTAL_LEAVE);

        when(absenceRepository.findByIdAndUserId(absenceId, userId)).thenReturn(Optional.of(existing));
        when(absenceRepository.save(existing)).thenReturn(saved);

        AbsenceDTO result = absenceService.updateAbsence(userId, absenceId, dto);

        assertEquals(absenceId, result.id());
        assertEquals(newStart, result.startDate());
        assertEquals(newEnd, result.endDate());
        assertEquals(AbsenceType.PARENTAL_LEAVE, result.type());

        assertEquals(newStart, existing.getStartDate());
        assertEquals(newEnd, existing.getEndDate());
        assertEquals(AbsenceType.PARENTAL_LEAVE, existing.getType());

        verify(absenceRepository).findByIdAndUserId(absenceId, userId);
        verify(absenceRepository).save(existing);
        verify(occupancyService, never()).calculateCurrentOccupancy(any());
    }

    @Test
    void updateAbsence_shouldThrowBadRequest_whenStartDateIsAfterEndDate() {
        Long userId = 7L;
        Long absenceId = 55L;

        AbsenceUpdateDTO dto = new AbsenceUpdateDTO(
                LocalDateTime.of(2026, 8, 10, 10, 0),
                LocalDateTime.of(2026, 8, 9, 10, 0),
                AbsenceType.OTHER
        );

        ResponseStatusException exception = assertThrows(
                ResponseStatusException.class,
                () -> absenceService.updateAbsence(userId, absenceId, dto)
        );

        assertEquals(400, exception.getStatusCode().value());
        assertEquals("startDate must be before or equal to endDate", exception.getReason());

        verify(absenceRepository, never()).findByIdAndUserId(any(), any());
        verify(absenceRepository, never()).save(any());
    }

    @Test
    void updateAbsence_shouldThrowNotFound_whenAbsenceDoesNotExistOrDoesNotBelongToUser() {
        Long userId = 7L;
        Long absenceId = 55L;

        AbsenceUpdateDTO dto = new AbsenceUpdateDTO(
                LocalDateTime.of(2026, 8, 1, 10, 0),
                LocalDateTime.of(2026, 8, 2, 10, 0),
                AbsenceType.OTHER
        );

        when(absenceRepository.findByIdAndUserId(absenceId, userId)).thenReturn(Optional.empty());

        ResponseStatusException exception = assertThrows(
                ResponseStatusException.class,
                () -> absenceService.updateAbsence(userId, absenceId, dto)
        );

        assertEquals(404, exception.getStatusCode().value());
        assertEquals("Absence not found", exception.getReason());

        verify(absenceRepository).findByIdAndUserId(absenceId, userId);
        verify(absenceRepository, never()).save(any());
    }

    @Test
    void deleteAbsence_shouldDeleteOwnedAbsence_andTriggerOccupancyRecalculation_whenUserHasRoom() {
        Long userId = 9L;
        Long absenceId = 88L;
        Long roomId = 33L;

        Absence existing = new Absence();
        existing.setId(absenceId);
        existing.setUserId(userId);
        existing.setStartDate(LocalDateTime.of(2026, 9, 1, 8, 0));
        existing.setEndDate(LocalDateTime.of(2026, 9, 1, 17, 0));
        existing.setType(AbsenceType.OTHER);

        Userx user = new Userx();
        user.setId(userId);
        user.setRoomId(roomId);

        when(absenceRepository.findByIdAndUserId(absenceId, userId)).thenReturn(Optional.of(existing));
        when(userxRepository.findById(userId)).thenReturn(Optional.of(user));

        absenceService.deleteAbsence(userId, absenceId);

        verify(absenceRepository).findByIdAndUserId(absenceId, userId);
        verify(absenceRepository).delete(existing);
        verify(userxRepository).findById(userId);
        verify(occupancyService).calculateCurrentOccupancy(roomId);
    }

    @Test
    void deleteAbsence_shouldDeleteOwnedAbsence_andNotTriggerOccupancyRecalculation_whenUserHasNoRoom() {
        Long userId = 9L;
        Long absenceId = 88L;

        Absence existing = new Absence();
        existing.setId(absenceId);
        existing.setUserId(userId);
        existing.setStartDate(LocalDateTime.of(2026, 9, 1, 8, 0));
        existing.setEndDate(LocalDateTime.of(2026, 9, 1, 17, 0));
        existing.setType(AbsenceType.OTHER);

        Userx user = new Userx();
        user.setId(userId);
        user.setRoomId(null);

        when(absenceRepository.findByIdAndUserId(absenceId, userId)).thenReturn(Optional.of(existing));
        when(userxRepository.findById(userId)).thenReturn(Optional.of(user));

        absenceService.deleteAbsence(userId, absenceId);

        verify(absenceRepository).findByIdAndUserId(absenceId, userId);
        verify(absenceRepository).delete(existing);
        verify(userxRepository).findById(userId);
        verify(occupancyService, never()).calculateCurrentOccupancy(any());
    }

    @Test
    void deleteAbsence_shouldThrowNotFound_whenAbsenceDoesNotExistOrDoesNotBelongToUser() {
        Long userId = 9L;
        Long absenceId = 88L;

        when(absenceRepository.findByIdAndUserId(absenceId, userId)).thenReturn(Optional.empty());

        ResponseStatusException exception = assertThrows(
                ResponseStatusException.class,
                () -> absenceService.deleteAbsence(userId, absenceId)
        );

        assertEquals(404, exception.getStatusCode().value());
        assertEquals("Absence not found", exception.getReason());

        verify(absenceRepository).findByIdAndUserId(absenceId, userId);
        verify(absenceRepository, never()).delete(any());
        verify(userxRepository, never()).findById(any());
        verify(occupancyService, never()).calculateCurrentOccupancy(any());
    }
}