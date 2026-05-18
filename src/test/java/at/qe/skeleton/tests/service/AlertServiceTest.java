package at.qe.skeleton.tests.service;

import at.qe.skeleton.dtos.AlertDTO;
import at.qe.skeleton.model.Alert;
import at.qe.skeleton.model.MeasurementType;
import at.qe.skeleton.model.Tip;
import at.qe.skeleton.model.TipCondition;
import at.qe.skeleton.repositories.AlertRepository;
import at.qe.skeleton.repositories.TipRepository;
import at.qe.skeleton.services.AlertService;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.ArgumentCaptor;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

import java.time.LocalDateTime;
import java.util.List;
import java.util.Optional;

import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.*;

@ExtendWith(MockitoExtension.class)
class AlertServiceTest {

    @Mock
    private AlertRepository alertRepository;

    @Mock
    private TipRepository tipRepository;

    @InjectMocks
    private AlertService alertService;

    @Test
    void createOrUpdateAlert_shouldCreateNewAlert_whenNoActiveAlertExists() {
        Long roomId = 1L;
        double value = 28.0;
        double threshold = 24.0;

        Tip tip = new Tip();
        tip.setId(11L);

        when(alertRepository.findByRoomIdAndMeasurementTypeAndEndTimeIsNull(roomId, MeasurementType.TEMPERATURE.name()))
                .thenReturn(Optional.empty());
        when(tipRepository.findTopByMeasurementTypeAndConditionIgnoreCase(
                MeasurementType.TEMPERATURE.name(), TipCondition.TOO_HIGH.name()))
                .thenReturn(Optional.of(tip));
        when(alertRepository.save(any(Alert.class))).thenAnswer(invocation -> invocation.getArgument(0));

        Alert result = alertService.createOrUpdateAlert(roomId, MeasurementType.TEMPERATURE, value, threshold);

        assertNotNull(result);
        assertEquals(roomId, result.getRoomId());
        assertEquals(MeasurementType.TEMPERATURE.name(), result.getMeasurementType());
        assertEquals(threshold, result.getThreshold());
        assertEquals(value, result.getActualValue());
        assertEquals("high", result.getSeverity());
        assertEquals(11L, result.getTipId());
        assertNotNull(result.getStartTime());
        assertNull(result.getEndTime());

        verify(alertRepository).save(any(Alert.class));
    }

    @Test
    void createOrUpdateAlert_shouldUpdateExistingAlert_whenActiveAlertExists() {
        Long roomId = 2L;

        Alert existing = new Alert();
        existing.setId(99L);
        existing.setRoomId(roomId);
        existing.setMeasurementType(MeasurementType.HUMIDITY.name());
        existing.setStartTime(LocalDateTime.now().minusHours(1));

        Tip tip = new Tip();
        tip.setId(7L);

        when(alertRepository.findByRoomIdAndMeasurementTypeAndEndTimeIsNull(roomId, MeasurementType.HUMIDITY.name()))
                .thenReturn(Optional.of(existing));
        when(tipRepository.findTopByMeasurementTypeAndConditionIgnoreCase(
                MeasurementType.HUMIDITY.name(), TipCondition.TOO_LOW.name()))
                .thenReturn(Optional.of(tip));
        when(alertRepository.save(any(Alert.class))).thenAnswer(invocation -> invocation.getArgument(0));

        Alert result = alertService.createOrUpdateAlert(roomId, MeasurementType.HUMIDITY, 35.0, 40.0);

        assertEquals(99L, result.getId());
        assertEquals(roomId, result.getRoomId());
        assertEquals(MeasurementType.HUMIDITY.name(), result.getMeasurementType());
        assertNotNull(result.getStartTime());
        assertNull(result.getEndTime());
        assertEquals(7L, result.getTipId());
    }

    @Test
    void createOrUpdateAlert_shouldCreateFallbackTip_whenNoTipExists() {
        when(alertRepository.findByRoomIdAndMeasurementTypeAndEndTimeIsNull(1L, MeasurementType.AIR_QUALITY.name()))
                .thenReturn(Optional.empty());
        when(tipRepository.findTopByMeasurementTypeAndConditionIgnoreCase(
                MeasurementType.AIR_QUALITY.name(), TipCondition.TOO_HIGH.name()))
                .thenReturn(Optional.empty());

        Tip savedTip = new Tip();
        savedTip.setId(55L);
        savedTip.setMeasurementType(MeasurementType.AIR_QUALITY.name());
        savedTip.setCondition(TipCondition.TOO_HIGH.name());
        savedTip.setMessage("Consider ventilation to improve air quality.");

        when(tipRepository.save(any(Tip.class))).thenReturn(savedTip);
        when(alertRepository.save(any(Alert.class))).thenAnswer(invocation -> invocation.getArgument(0));

        Alert result = alertService.createOrUpdateAlert(1L, MeasurementType.AIR_QUALITY, 900.0, 700.0);

        assertEquals(55L, result.getTipId());

        ArgumentCaptor<Tip> captor = ArgumentCaptor.forClass(Tip.class);
        verify(tipRepository).save(captor.capture());
        assertEquals("Consider ventilation to improve air quality.", captor.getValue().getMessage());
    }

    @Test
    void createOrUpdateAlert_shouldSetSeverityLow() {
        Tip tip = new Tip();
        tip.setId(1L);

        when(alertRepository.findByRoomIdAndMeasurementTypeAndEndTimeIsNull(anyLong(), anyString()))
                .thenReturn(Optional.empty());
        when(tipRepository.findTopByMeasurementTypeAndConditionIgnoreCase(anyString(), anyString()))
                .thenReturn(Optional.of(tip));
        when(alertRepository.save(any(Alert.class))).thenAnswer(invocation -> invocation.getArgument(0));

        Alert result = alertService.createOrUpdateAlert(1L, MeasurementType.TEMPERATURE, 24.4, 24.0);

        assertEquals("low", result.getSeverity());
    }

    @Test
    void createOrUpdateAlert_shouldSetSeverityMedium() {
        Tip tip = new Tip();
        tip.setId(1L);

        when(alertRepository.findByRoomIdAndMeasurementTypeAndEndTimeIsNull(anyLong(), anyString()))
                .thenReturn(Optional.empty());
        when(tipRepository.findTopByMeasurementTypeAndConditionIgnoreCase(anyString(), anyString()))
                .thenReturn(Optional.of(tip));
        when(alertRepository.save(any(Alert.class))).thenAnswer(invocation -> invocation.getArgument(0));

        Alert result = alertService.createOrUpdateAlert(1L, MeasurementType.TEMPERATURE, 25.3, 24.0);

        assertEquals("medium", result.getSeverity());
    }

    @Test
    void createOrUpdateAlert_shouldSetSeverityHigh() {
        Tip tip = new Tip();
        tip.setId(1L);

        when(alertRepository.findByRoomIdAndMeasurementTypeAndEndTimeIsNull(anyLong(), anyString()))
                .thenReturn(Optional.empty());
        when(tipRepository.findTopByMeasurementTypeAndConditionIgnoreCase(anyString(), anyString()))
                .thenReturn(Optional.of(tip));
        when(alertRepository.save(any(Alert.class))).thenAnswer(invocation -> invocation.getArgument(0));

        Alert result = alertService.createOrUpdateAlert(1L, MeasurementType.TEMPERATURE, 27.0, 24.0);

        assertEquals("high", result.getSeverity());
    }

    @Test
    void resolveAlert_shouldSetEndTimeAndSave() {
        Alert alert = new Alert();
        alert.setId(3L);

        when(alertRepository.findById(3L)).thenReturn(Optional.of(alert));
        when(alertRepository.save(any(Alert.class))).thenAnswer(invocation -> invocation.getArgument(0));

        Alert result = alertService.resolveAlert(3L);

        assertNotNull(result.getEndTime());
        verify(alertRepository).save(alert);
    }

    @Test
    void resolveActiveAlert_shouldResolveAndSave_whenAlertExists() {
        Alert alert = new Alert();
        alert.setId(4L);

        when(alertRepository.findByRoomIdAndMeasurementTypeAndEndTimeIsNull(1L, MeasurementType.HUMIDITY.name()))
                .thenReturn(Optional.of(alert));
        when(alertRepository.save(any(Alert.class))).thenAnswer(invocation -> invocation.getArgument(0));

        Optional<Alert> result = alertService.resolveActiveAlert(1L, MeasurementType.HUMIDITY);

        assertTrue(result.isPresent());
        assertNotNull(result.get().getEndTime());
        verify(alertRepository).save(alert);
    }

    @Test
    void resolveActiveAlert_shouldNotSave_whenNoAlertExists() {
        when(alertRepository.findByRoomIdAndMeasurementTypeAndEndTimeIsNull(1L, MeasurementType.HUMIDITY.name()))
                .thenReturn(Optional.empty());

        Optional<Alert> result = alertService.resolveActiveAlert(1L, MeasurementType.HUMIDITY);

        assertTrue(result.isEmpty());
        verify(alertRepository, never()).save(any(Alert.class));
    }

    @Test
    void getActiveAlerts_shouldReturnRepositoryResult() {
        Alert alert = new Alert();
        alert.setId(1L);

        when(alertRepository.findByRoomIdAndEndTimeIsNull(9L)).thenReturn(List.of(alert));

        List<Alert> result = alertService.getActiveAlerts(9L);

        assertEquals(1, result.size());
        assertEquals(1L, result.getFirst().getId());
    }

    @Test
    void toDto_shouldMapTipText_whenTipExists() {
        Alert alert = new Alert();
        alert.setId(1L);
        alert.setRoomId(2L);
        alert.setMeasurementType(MeasurementType.TEMPERATURE.name());
        alert.setThreshold(24.0);
        alert.setActualValue(27.5);
        alert.setSeverity("high");
        alert.setStartTime(LocalDateTime.now());
        alert.setTipId(77L);

        Tip tip = new Tip();
        tip.setId(77L);
        tip.setMessage("Open the window.");

        when(tipRepository.findById(77L)).thenReturn(Optional.of(tip));

        AlertDTO dto = alertService.toDto(alert);

        assertEquals(1L, dto.id());
        assertEquals(2L, dto.roomId());
        assertEquals("Open the window.", dto.tipText());
    }

    @Test
    void toDto_shouldMapNullTipText_whenTipDoesNotExist() {
        Alert alert = new Alert();
        alert.setId(1L);
        alert.setRoomId(2L);
        alert.setMeasurementType(MeasurementType.TEMPERATURE.name());
        alert.setThreshold(24.0);
        alert.setActualValue(27.5);
        alert.setSeverity("high");
        alert.setStartTime(LocalDateTime.now());
        alert.setTipId(77L);

        when(tipRepository.findById(77L)).thenReturn(Optional.empty());

        AlertDTO dto = alertService.toDto(alert);

        assertNull(dto.tipText());
    }
}