package at.qe.skeleton.tests.service;
/*
| Test-Name                                                                       | Was getestet wird                       | Erwartetes Verhalten                                              |
| ------------------------------------------------------------------------------- | --------------------------------------- | ----------------------------------------------------------------- |
| checkThresholds_shouldReturnEmptyList_whenRoomIdIsNull                          | roomId = null                           | Leere Liste, Repository wird nie aufgerufen [Test 1]              |
| checkThresholds_shouldReturnEmptyList_whenConfigNotFound                        | Keine Konfiguration für Raum            | Leere Liste, AlertService nie aufgerufen [Test 2]                 |
| checkThresholds_shouldReturnActiveAlerts_whenConfigExists                       | Konfiguration existiert + aktive Alerts | Liste mit Alerts zurückgeben, Repository wird aufgerufen [Test 3] |
| checkThresholds_shouldNotCreateAlert_whenTemperatureWithinThresholds            | Temperatur 22°C (within 18–26°C)        | Kein Alert erstellt [Test 4]                                      |
| checkThresholds_shouldNotCreateAlertImmediately_whenTemperatureExceedsMax       | 27°C (> 26°C Max), erste Verletzung     | Kein Alert (braucht 3 aufeinanderfolgende) [Test 5]               |
| checkThresholds_shouldCreateAlert_whenConsecutiveViolationsExceedThreshold      | 3x Temperatur > Max (27 → 27.5 → 28°C)  | 1 Alert für TEMPERATURE erstellt [Test 6]                         |
| checkThresholds_shouldNotCreateAlert_whenTemperatureExceedsMin                  | 17°C (< 18°C Min), erste Verletzung     | Kein Alert (braucht 3) [Test 7]                                   |
| checkThresholds_shouldCreateAlert_whenConsecutiveMinViolationsExceedThreshold   | 3x Temperatur < Min (17 → 16.5 → 16°C)  | 1 Alert für TEMPERATURE (low) erstellt [Test 8]                   |
| checkThresholds_shouldResetViolationCount_whenMeasurementReturnsToNormal        | 2x Violation, dann normal               | Zähler zurückgesetzt, kein Alert [Test 9]                         |
| checkThresholds_shouldHandleNullValues_forOptionalMeasurements                  | airQuality = null                       | Kein Exception, Liste nicht null [Test 10]                        |
| checkThresholds_shouldHandleHumidityViolations                                  | 3x Feuchtigkeit > 70% (71 → 72 → 75%)   | 1 Alert für HUMIDITY erstellt [Test 11]                           |
| checkThresholds_shouldHandleAirQualityViolations                                | 3x Luftqualität > 100 (101 → 102 → 105) | 1 Alert für AIR_QUALITY erstellt [Test 12]                        |
| checkThresholds_shouldResolveAlert_whenConsecutiveNormalReadingsExceedThreshold | 3x Violation → Alert, dann 3x normal    | Alert erstellt und später gelöst (resolveActiveAlert) [Test 13]   |
| checkThresholds_shouldHandleMultipleMeasurementViolationsSimultaneously         | Alle 3 Werte gleichzeitig violated      | 3 Alerts (TEMP, HUM, AQ) erstellt [Test 14]                       |
| checkThresholds_shouldHandleNullThresholds                                      | airQualityMin/Max = null                | Kein Exception, Liste nicht null [Test 15]                        |
| checkThresholds_shouldHandleIntegerAirQualityConversion                         | Integer 101 als Luftqualität            | Wird zu 101.0 konvertiert, Alert erstellt [Test 16]               |
 */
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
                eq(roomId),
                eq(MeasurementType.TEMPERATURE),
                eq(28.0),
                eq(26.0));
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
                eq(roomId),
                eq(MeasurementType.TEMPERATURE),
                eq(16.0),
                eq(18.0));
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
                eq(roomId),
                eq(MeasurementType.HUMIDITY),
                eq(75.0),
                eq(70.0));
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
                eq(roomId),
                eq(MeasurementType.AIR_QUALITY),
                eq(105.0),
                eq(100.0));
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