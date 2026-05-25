package at.qe.skeleton.tests.service;
import at.qe.skeleton.dtos.AlertDTO;
import at.qe.skeleton.model.Alert;
import at.qe.skeleton.model.MeasurementType;
import at.qe.skeleton.model.ThresholdConfig;
import at.qe.skeleton.repositories.ThresholdConfigRepository;
import at.qe.skeleton.services.AlertService;
import at.qe.skeleton.services.ThresholdService;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

import java.util.Collections;
import java.util.List;
import java.util.Optional;

import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.ArgumentMatchers.*;
import static org.mockito.Mockito.*;

@ExtendWith(MockitoExtension.class)
class ThresholdServiceTest {

    @Mock
    private ThresholdConfigRepository thresholdConfigRepository;

    @Mock
    private AlertService alertService;

    @InjectMocks
    private ThresholdService thresholdService;

    private ThresholdConfig thresholdConfig;

    @BeforeEach
    void setUp() {
        thresholdConfig = new ThresholdConfig();
        thresholdConfig.setId(1L);
        thresholdConfig.setRoomId(1L);
        thresholdConfig.setTemperatureMin(18.0);
        thresholdConfig.setTemperatureMax(26.0);
        thresholdConfig.setHumidityMin(30.0);
        thresholdConfig.setHumidityMax(70.0);
        thresholdConfig.setAirQualityMin(0);
        thresholdConfig.setAirQualityMax(100);
    }

    @Test
    void checkThresholds_shouldReturnEmptyList_whenRoomIdIsNull() {
        List<AlertDTO> result = thresholdService.checkThresholds(null, 22.0, 50.0, 50);

        assertTrue(result.isEmpty());
        verify(thresholdConfigRepository, never()).findByRoomId(anyLong());
    }

    @Test
    void checkThresholds_shouldReturnEmptyList_whenConfigNotFound() {
        Long roomId = 999L;
        when(thresholdConfigRepository.findByRoomId(roomId)).thenReturn(Optional.empty());

        List<AlertDTO> result = thresholdService.checkThresholds(roomId, 22.0, 50.0, 50);

        assertTrue(result.isEmpty());
        verify(alertService, never()).createOrUpdateAlert(anyLong(), any(), anyDouble(), anyDouble());
    }

    @Test
    void checkThresholds_shouldReturnActiveAlerts_whenConfigExists() {
        Long roomId = 1L;
        when(thresholdConfigRepository.findByRoomId(roomId)).thenReturn(Optional.of(thresholdConfig));

        Alert mockAlert = new Alert();
        mockAlert.setId(1L);
        mockAlert.setRoomId(roomId);
        when(alertService.getActiveAlerts(roomId)).thenReturn(List.of(mockAlert));

        AlertDTO mockAlertDTO = new AlertDTO(1L, roomId, "TEMPERATURE", 26.0, 27.0, "high", null, null, 1L, "Tip text");
        when(alertService.toDto(mockAlert)).thenReturn(mockAlertDTO);

        List<AlertDTO> result = thresholdService.checkThresholds(roomId, 22.0, 50.0, 50);

        assertNotNull(result);
        assertEquals(1, result.size());
        verify(thresholdConfigRepository).findByRoomId(roomId);
    }

    @Test
    void checkThresholds_shouldNotCreateAlert_whenTemperatureWithinThresholds() {
        Long roomId = 1L;
        when(thresholdConfigRepository.findByRoomId(roomId)).thenReturn(Optional.of(thresholdConfig));
        when(alertService.getActiveAlerts(roomId)).thenReturn(Collections.emptyList());

        thresholdService.checkThresholds(roomId, 22.0, 50.0, 50);

        verify(alertService, never()).createOrUpdateAlert(anyLong(), any(), anyDouble(), anyDouble());
    }

    @Test
    void checkThresholds_shouldNotCreateAlertImmediately_whenTemperatureExceedsMax() {
        Long roomId = 1L;
        when(thresholdConfigRepository.findByRoomId(roomId)).thenReturn(Optional.of(thresholdConfig));
        when(alertService.getActiveAlerts(roomId)).thenReturn(Collections.emptyList());

        thresholdService.checkThresholds(roomId, 27.0, 50.0, 50);

        verify(alertService, never()).createOrUpdateAlert(anyLong(), any(), anyDouble(), anyDouble());
    }

    @Test
    void checkThresholds_shouldCreateAlert_whenConsecutiveViolationsExceedThreshold() {
        Long roomId = 1L;
        when(thresholdConfigRepository.findByRoomId(roomId)).thenReturn(Optional.of(thresholdConfig));
        when(alertService.getActiveAlerts(roomId)).thenReturn(Collections.emptyList());

        thresholdService.checkThresholds(roomId, 27.0, 50.0, 50);
        thresholdService.checkThresholds(roomId, 27.5, 50.0, 50);
        thresholdService.checkThresholds(roomId, 28.0, 50.0, 50);

        verify(alertService, times(1)).createOrUpdateAlert(
                roomId,
                MeasurementType.TEMPERATURE,
                28.0,
                26.0);
    }

    @Test
    void checkThresholds_shouldNotCreateAlert_whenTemperatureExceedsMin() {
        Long roomId = 1L;
        when(thresholdConfigRepository.findByRoomId(roomId)).thenReturn(Optional.of(thresholdConfig));
        when(alertService.getActiveAlerts(roomId)).thenReturn(Collections.emptyList());

        thresholdService.checkThresholds(roomId, 17.0, 50.0, 50);

        verify(alertService, never()).createOrUpdateAlert(anyLong(), any(), anyDouble(), anyDouble());
    }

    @Test
    void checkThresholds_shouldCreateAlert_whenConsecutiveMinViolationsExceedThreshold() {
        Long roomId = 1L;
        when(thresholdConfigRepository.findByRoomId(roomId)).thenReturn(Optional.of(thresholdConfig));
        when(alertService.getActiveAlerts(roomId)).thenReturn(Collections.emptyList());

        thresholdService.checkThresholds(roomId, 17.0, 50.0, 50);
        thresholdService.checkThresholds(roomId, 16.5, 50.0, 50);
        thresholdService.checkThresholds(roomId, 16.0, 50.0, 50);

        verify(alertService, times(1)).createOrUpdateAlert(
                roomId,
                MeasurementType.TEMPERATURE,
                16.0,
                18.0);
    }

    @Test
    void checkThresholds_shouldResetViolationCount_whenMeasurementReturnsToNormal() {
        Long roomId = 1L;
        when(thresholdConfigRepository.findByRoomId(roomId)).thenReturn(Optional.of(thresholdConfig));
        when(alertService.getActiveAlerts(roomId)).thenReturn(Collections.emptyList());

        thresholdService.checkThresholds(roomId, 27.0, 50.0, 50);
        thresholdService.checkThresholds(roomId, 27.5, 50.0, 50);
        thresholdService.checkThresholds(roomId, 22.0, 50.0, 50);

        verify(alertService, never()).createOrUpdateAlert(anyLong(), any(), anyDouble(), anyDouble());
    }

    @Test
    void checkThresholds_shouldHandleNullValues_forOptionalMeasurements() {
        Long roomId = 1L;
        when(thresholdConfigRepository.findByRoomId(roomId)).thenReturn(Optional.of(thresholdConfig));
        when(alertService.getActiveAlerts(roomId)).thenReturn(Collections.emptyList());

        List<AlertDTO> result = thresholdService.checkThresholds(roomId, 22.0, 50.0, null);

        assertNotNull(result);
        verify(alertService, never()).createOrUpdateAlert(anyLong(), any(), anyDouble(), anyDouble());
    }

    @Test
    void checkThresholds_shouldHandleHumidityViolations() {
        Long roomId = 1L;
        when(thresholdConfigRepository.findByRoomId(roomId)).thenReturn(Optional.of(thresholdConfig));
        when(alertService.getActiveAlerts(roomId)).thenReturn(Collections.emptyList());

        thresholdService.checkThresholds(roomId, 22.0, 71.0, 50);
        thresholdService.checkThresholds(roomId, 22.0, 72.0, 50);
        thresholdService.checkThresholds(roomId, 22.0, 75.0, 50);

        verify(alertService, times(1)).createOrUpdateAlert(
                roomId,
                MeasurementType.HUMIDITY,
                75.0,
                70.0);
    }

    @Test
    void checkThresholds_shouldHandleAirQualityViolations() {
        Long roomId = 1L;
        when(thresholdConfigRepository.findByRoomId(roomId)).thenReturn(Optional.of(thresholdConfig));
        when(alertService.getActiveAlerts(roomId)).thenReturn(Collections.emptyList());

        thresholdService.checkThresholds(roomId, 22.0, 50.0, 101);
        thresholdService.checkThresholds(roomId, 22.0, 50.0, 102);
        thresholdService.checkThresholds(roomId, 22.0, 50.0, 105);

        verify(alertService, times(1)).createOrUpdateAlert(
                roomId,
                MeasurementType.AIR_QUALITY,
                105.0,
                100.0);
    }

    @Test
    void checkThresholds_shouldResolveAlert_whenConsecutiveNormalReadingsExceedThreshold() {
        Long roomId = 1L;
        when(thresholdConfigRepository.findByRoomId(roomId)).thenReturn(Optional.of(thresholdConfig));
        when(alertService.getActiveAlerts(roomId)).thenReturn(Collections.emptyList());

        thresholdService.checkThresholds(roomId, 27.0, 50.0, 50);
        thresholdService.checkThresholds(roomId, 27.5, 50.0, 50);
        thresholdService.checkThresholds(roomId, 28.0, 50.0, 50);

        verify(alertService, times(1)).createOrUpdateAlert(
                eq(roomId),
                eq(MeasurementType.TEMPERATURE),
                anyDouble(),
                anyDouble());

        thresholdService.checkThresholds(roomId, 22.0, 50.0, 50);
        thresholdService.checkThresholds(roomId, 22.0, 50.0, 50);
        thresholdService.checkThresholds(roomId, 22.0, 50.0, 50);

        verify(alertService, times(1)).resolveActiveAlert(roomId, MeasurementType.TEMPERATURE);
    }

    @Test
    void checkThresholds_shouldHandleMultipleMeasurementViolationsSimultaneously() {
        Long roomId = 1L;
        when(thresholdConfigRepository.findByRoomId(roomId)).thenReturn(Optional.of(thresholdConfig));
        when(alertService.getActiveAlerts(roomId)).thenReturn(Collections.emptyList());

        thresholdService.checkThresholds(roomId, 27.0, 71.0, 101);
        thresholdService.checkThresholds(roomId, 27.5, 72.0, 102);
        thresholdService.checkThresholds(roomId, 28.0, 75.0, 105);

        verify(alertService, times(1)).createOrUpdateAlert(
                eq(roomId),
                eq(MeasurementType.TEMPERATURE),
                anyDouble(),
                anyDouble());
        verify(alertService, times(1)).createOrUpdateAlert(
                eq(roomId),
                eq(MeasurementType.HUMIDITY),
                anyDouble(),
                anyDouble());
        verify(alertService, times(1)).createOrUpdateAlert(
                eq(roomId),
                eq(MeasurementType.AIR_QUALITY),
                anyDouble(),
                anyDouble());
    }

    @Test
    void checkThresholds_shouldHandleNullThresholds() {
        Long roomId = 1L;
        thresholdConfig.setAirQualityMin(null);
        thresholdConfig.setAirQualityMax(null);
        when(thresholdConfigRepository.findByRoomId(roomId)).thenReturn(Optional.of(thresholdConfig));
        when(alertService.getActiveAlerts(roomId)).thenReturn(Collections.emptyList());

        List<AlertDTO> result = thresholdService.checkThresholds(roomId, 22.0, 50.0, 50);

        assertNotNull(result);
    }

    @Test
    void checkThresholds_shouldHandleIntegerAirQualityConversion() {
        Long roomId = 1L;
        when(thresholdConfigRepository.findByRoomId(roomId)).thenReturn(Optional.of(thresholdConfig));
        when(alertService.getActiveAlerts(roomId)).thenReturn(Collections.emptyList());

        Integer airQuality = 101;
        thresholdService.checkThresholds(roomId, 22.0, 50.0, airQuality);
        thresholdService.checkThresholds(roomId, 22.0, 50.0, airQuality);
        thresholdService.checkThresholds(roomId, 22.0, 50.0, airQuality);

        verify(alertService, times(1)).createOrUpdateAlert(
                eq(roomId),
                eq(MeasurementType.AIR_QUALITY),
                eq(101.0),
                anyDouble());
    }
}
