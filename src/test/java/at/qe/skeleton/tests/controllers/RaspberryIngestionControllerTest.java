package at.qe.skeleton.tests.controllers;
/*
Abgedeckte Endpoints:
        POST /api/raspberry/register mit neuem Raspberry.

        POST /api/raspberry/register mit bestehendem Raspberry.

        POST /api/raspberry/heartbeat erfolgreich.

        POST /api/raspberry/heartbeat mit nicht gefundenem Raspberry.

        POST /api/raspberry/sensordata erfolgreich.

        POST /api/raspberry/sensordata mit aktivem Privacy-Modus.

        POST /api/raspberry/sensordata mit roomId = null in der Messung.

        POST /api/raspberry/sensordata mit nicht gefundenem Raspberry.

        POST /api/raspberry/alerts mit bestehendem tipId.

        POST /api/raspberry/alerts mit eigenem tipText.

        POST /api/raspberry/alerts mit ungültigem Measurement-Typ.

        POST /api/raspberry/status erfolgreich.

        POST /api/raspberry/status mit nicht gefundenem Raspberry.

        POST /api/raspberry/logs erfolgreich.

        POST /api/raspberry/logs mit nicht gefundenem Raspberry.

Branches in register(...)
Getestet wird:

        neuer Raspberry wird via findByDeviceId(...)=Optional.empty() neu angelegt.

        existierender Raspberry wird wiederverwendet.

        roomId wird gesetzt, wenn sie mitgegeben wird.

        status wird beim neuen Raspberry auf ONLINE gesetzt.

        raspberryConfigService.buildConfig(...) wird aufgerufen und im Response zurückgegeben.

Branches in submitHeartbeat(...)
Getestet wird:

        vorhandener Raspberry bekommt neues lastHeartbeat.

        vorhandener Raspberry bekommt neue status.

        fehlender Raspberry führt zu 404 über EntityNotFoundException.

Branches in submitSensorData(...)
Getestet wird:

        mehrere Messungen im Batch.

        Speicherung bei deaktiviertem Privacy-Modus.

        kein Speichern bei aktiviertem Privacy-Modus.

        Fallback von measurement.roomId() auf raspberry.getRoomId().

        Threshold-Prüfung pro Messung.

        Sammeln der gespeicherten IDs.

        Sammeln und Deduplizieren der Alerts über die LinkedHashMap.

Branches in submitAlert(...)
Getestet wird:

        vorhandener tipId wird direkt verwendet.

        wenn kein tipId da ist, aber tipText vorhanden ist, wird ein neuer Tip gespeichert.

        invalid measurementType führt zu 400.

        der Alert wird mit Default-severity "low" gebaut, wenn keine Severity gesendet wird.

Branches in submitStatus(...)
Getestet wird:

        Status und lastHeartbeat werden gesetzt.

        fehlender Raspberry führt zu 404.

        die record-Komponente details ist aktuell zwar im DTO vorhanden, aber in der Testklasse noch nicht explizit geprüft.

Branches in submitLogs(...)
Getestet wird:

        202 Accepted bei vorhandenem Raspberry.

        lastHeartbeat wird aktualisiert.

        fehlender Raspberry führt zu 404.

Was noch nicht drin ist
Nicht abgedeckt sind noch:

        submitSensorData(...) mit kompletter roomId = null und ohne Raspberry-Room als Fallback.

        submitSensorData(...) mit zwei Alerts derselben ID und expliziter Prüfung, dass im Response nur einer bleibt.

        submitAlert(...) mit tipId = null, tipText = null, damit der Fallback über alertService.getTipForAlert(...) geprüft wird.

        submitStatus(...) mit gefülltem details-Feld.

        register(...) mit roomId = null.

        ein expliziter Test, dass submitAlert(...) bei measurementType = air_quality die Enum korrekt normalisiert.
 */
import at.qe.skeleton.controllers.RaspberryIngestionController;
import at.qe.skeleton.controllers.RaspberryIngestionRepositories;
import at.qe.skeleton.dtos.AlertDTO;
import at.qe.skeleton.dtos.AlertReportDTO;
import at.qe.skeleton.dtos.HeartbeatDTO;
import at.qe.skeleton.dtos.LogBatchDTO;
import at.qe.skeleton.dtos.RaspberryConfigDTO;
import at.qe.skeleton.dtos.RaspberryRegistrationDTO;
import at.qe.skeleton.dtos.RoomOccupancyDTO;
import at.qe.skeleton.dtos.SensorDataBatchDTO;
import at.qe.skeleton.dtos.SensorDataUploadResponseDTO;
import at.qe.skeleton.dtos.SensorMeasurementDTO;
import at.qe.skeleton.dtos.StatusUpdateDTO;
import at.qe.skeleton.dtos.ThresholdConfigDTO;
import at.qe.skeleton.exceptions.EntityNotFoundException;
import at.qe.skeleton.model.Alert;
import at.qe.skeleton.model.ClimateDataPoint;
import at.qe.skeleton.model.DeviceStatus;
import at.qe.skeleton.model.MeasurementType;
import at.qe.skeleton.model.Raspberry;
import at.qe.skeleton.model.Tip;
import at.qe.skeleton.model.TipCondition;
import at.qe.skeleton.repositories.AlertRepository;
import at.qe.skeleton.repositories.RaspberryRepository;
import at.qe.skeleton.repositories.TipRepository;
import at.qe.skeleton.services.AlertService;
import at.qe.skeleton.services.ClimateDataPointService;
import at.qe.skeleton.services.OccupancyService;
import at.qe.skeleton.services.RaspberryConfigService;
import at.qe.skeleton.services.ThresholdService;
import com.fasterxml.jackson.databind.ObjectMapper;
import com.fasterxml.jackson.databind.SerializationFeature;
import com.fasterxml.jackson.datatype.jsr310.JavaTimeModule;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.ArgumentCaptor;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.http.MediaType;
import org.springframework.http.converter.json.MappingJackson2HttpMessageConverter;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.test.web.servlet.setup.MockMvcBuilders;
import org.springframework.web.bind.annotation.ExceptionHandler;
import org.springframework.web.bind.annotation.RestControllerAdvice;

import java.time.LocalDateTime;
import java.util.List;
import java.util.Optional;

import static org.hamcrest.Matchers.hasSize;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.anyDouble;
import static org.mockito.ArgumentMatchers.anyInt;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;
import static org.springframework.http.HttpStatus.NOT_FOUND;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;
import static org.mockito.Mockito.times;

@ExtendWith(MockitoExtension.class)
class RaspberryIngestionControllerTest {

    @Mock
    private RaspberryRepository raspberryRepository;

    @Mock
    private ClimateDataPointService climateDataPointService;

    @Mock
    private ThresholdService thresholdService;

    @Mock
    private OccupancyService occupancyService;

    @Mock
    private AlertRepository alertRepository;

    @Mock
    private AlertService alertService;

    @Mock
    private TipRepository tipRepository;

    @Mock
    private RaspberryConfigService raspberryConfigService;

    private RaspberryIngestionController raspberryIngestionController;

    private MockMvc mockMvc;
    private ObjectMapper objectMapper;

    @BeforeEach
    void setUp() {
        objectMapper = new ObjectMapper();
        objectMapper.registerModule(new JavaTimeModule());
        objectMapper.disable(SerializationFeature.WRITE_DATES_AS_TIMESTAMPS);

        RaspberryIngestionRepositories repositories = new RaspberryIngestionRepositories(
                raspberryRepository,
                alertRepository,
                tipRepository
        );
        raspberryIngestionController = new RaspberryIngestionController(
                repositories,
                climateDataPointService,
                thresholdService,
                occupancyService,
                alertService,
                raspberryConfigService
        );

        mockMvc = MockMvcBuilders.standaloneSetup(raspberryIngestionController)
                .setControllerAdvice(new TestExceptionHandler())
                .setMessageConverters(new MappingJackson2HttpMessageConverter(objectMapper))
                .build();
    }

    @RestControllerAdvice
    static class TestExceptionHandler {
        @ExceptionHandler(EntityNotFoundException.class)
        org.springframework.http.ResponseEntity<String> handleEntityNotFound(EntityNotFoundException ex) {
            return org.springframework.http.ResponseEntity.status(NOT_FOUND).body(ex.getMessage());
        }
    }

    @Test
    void register_shouldCreateNewRaspberryAndReturnConfig() throws Exception {
        Raspberry saved = new Raspberry();
        saved.setId(1L);
        saved.setDeviceId("pi-01");
        saved.setRoomId(10L);
        saved.setStatus(DeviceStatus.ONLINE);

        RaspberryConfigDTO config = new RaspberryConfigDTO(
                10L,
                new ThresholdConfigDTO(10L, 28.0, 18.0, 70.0, 30.0, 1200, 300),
                List.of(),
                new RoomOccupancyDTO(10L, 5, 3, true),
                30,
                60,
                true
        );

        when(raspberryRepository.findByDeviceId("pi-01")).thenReturn(Optional.empty());
        when(raspberryRepository.save(any(Raspberry.class))).thenReturn(saved);
        when(raspberryConfigService.buildConfig(saved)).thenReturn(config);

        RaspberryRegistrationDTO dto = new RaspberryRegistrationDTO("pi-01", 10L);

        mockMvc.perform(post("/api/raspberry/register")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(dto)))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.raspberryId").value(1))
                .andExpect(jsonPath("$.config.roomId").value(10))
                .andExpect(jsonPath("$.config.privacyMode").value(true));

        ArgumentCaptor<Raspberry> captor = ArgumentCaptor.forClass(Raspberry.class);
        verify(raspberryRepository).save(captor.capture());
        Raspberry captured = captor.getValue();
        org.junit.jupiter.api.Assertions.assertEquals("pi-01", captured.getDeviceId());
        org.junit.jupiter.api.Assertions.assertEquals(10L, captured.getRoomId());
        org.junit.jupiter.api.Assertions.assertEquals(DeviceStatus.ONLINE, captured.getStatus());
    }

    @Test
    void register_shouldUpdateExistingRaspberry() throws Exception {
        Raspberry existing = new Raspberry();
        existing.setId(5L);
        existing.setDeviceId("pi-02");
        existing.setRoomId(1L);
        existing.setStatus(DeviceStatus.OFFLINE);

        Raspberry saved = new Raspberry();
        saved.setId(5L);
        saved.setDeviceId("pi-02");
        saved.setRoomId(2L);
        saved.setStatus(DeviceStatus.OFFLINE);

        when(raspberryRepository.findByDeviceId("pi-02")).thenReturn(Optional.of(existing));
        when(raspberryRepository.save(any(Raspberry.class))).thenReturn(saved);
        when(raspberryConfigService.buildConfig(saved)).thenReturn(null);

        RaspberryRegistrationDTO dto = new RaspberryRegistrationDTO("pi-02", 2L);

        mockMvc.perform(post("/api/raspberry/register")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(dto)))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.raspberryId").value(5));

        verify(raspberryRepository).save(existing);
        org.junit.jupiter.api.Assertions.assertEquals("pi-02", existing.getDeviceId());
        org.junit.jupiter.api.Assertions.assertEquals(2L, existing.getRoomId());
    }

    @Test
    void submitHeartbeat_shouldUpdateTimestampAndStatus() throws Exception {
        LocalDateTime timestamp = LocalDateTime.of(2026, 5, 18, 20, 0);

        Raspberry raspberry = new Raspberry();
        raspberry.setId(7L);
        raspberry.setDeviceId("pi-07");
        raspberry.setStatus(DeviceStatus.OFFLINE);

        when(raspberryRepository.findById(7L)).thenReturn(Optional.of(raspberry));

        HeartbeatDTO dto = new HeartbeatDTO(7L, timestamp, DeviceStatus.ONLINE, 2);

        mockMvc.perform(post("/api/raspberry/heartbeat")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(dto)))
                .andExpect(status().isOk());

        verify(raspberryRepository).save(raspberry);
        org.junit.jupiter.api.Assertions.assertEquals(timestamp, raspberry.getLastHeartbeat());
        org.junit.jupiter.api.Assertions.assertEquals(DeviceStatus.ONLINE, raspberry.getStatus());
    }

    @Test
    void submitHeartbeat_shouldReturnNotFoundWhenRaspberryMissing() throws Exception {
        HeartbeatDTO dto = new HeartbeatDTO(99L, LocalDateTime.of(2026, 5, 18, 20, 0), DeviceStatus.ONLINE, 1);

        when(raspberryRepository.findById(99L)).thenReturn(Optional.empty());

        mockMvc.perform(post("/api/raspberry/heartbeat")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(dto)))
                .andExpect(status().isNotFound());
    }

    @Test
    void submitSensorData_shouldStorePointsWhenPrivacyInactive_andReturnUploadedIdsAndAlerts() throws Exception {
        LocalDateTime timestamp = LocalDateTime.of(2026, 5, 18, 20, 5);

        Raspberry raspberry = new Raspberry();
        raspberry.setId(1L);
        raspberry.setRoomId(10L);

        ClimateDataPoint savedPoint = new ClimateDataPoint();
        savedPoint.setId(100L);

        AlertDTO alert1 = new AlertDTO(11L, 10L, "TEMPERATURE", 25.0, 30.0, "high", timestamp, null, 5L, "Ventilate");
        AlertDTO alertDuplicate = new AlertDTO(11L, 10L, "TEMPERATURE", 25.0, 30.0, "high", timestamp, null, 5L, "Ventilate");
        AlertDTO alert2 = new AlertDTO(12L, 10L, "HUMIDITY", 70.0, 80.0, "medium", timestamp, null, 6L, "Dehumidify");

        SensorMeasurementDTO measurement1 = new SensorMeasurementDTO("s1", 10L, 24.0, 50.0, 400, timestamp);
        SensorMeasurementDTO measurement2 = new SensorMeasurementDTO("s2", 10L, 26.0, 80.0, 900, timestamp.plusMinutes(1));
        SensorDataBatchDTO batch = new SensorDataBatchDTO(1L, List.of(measurement1, measurement2));

        when(raspberryRepository.findById(1L)).thenReturn(Optional.of(raspberry));
        when(occupancyService.isPrivacyActive(10L)).thenReturn(false);
        when(climateDataPointService.storeClimateDataPoint(any(ClimateDataPoint.class))).thenReturn(Optional.of(savedPoint));
        when(thresholdService.checkThresholds(eq(10L), eq(24.0), eq(50.0), eq(400))).thenReturn(List.of(alert1));
        when(thresholdService.checkThresholds(eq(10L), eq(26.0), eq(80.0), eq(900))).thenReturn(List.of(alertDuplicate, alert2));

        mockMvc.perform(post("/api/raspberry/sensordata")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(batch)))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.uploaded_ids", hasSize(2)))
                .andExpect(jsonPath("$.uploaded_ids[0]").value(100))
                .andExpect(jsonPath("$.uploaded_ids[1]").value(100))
                .andExpect(jsonPath("$.alerts", hasSize(2)))
                .andExpect(jsonPath("$.alerts[0].id").value(11))
                .andExpect(jsonPath("$.alerts[1].id").value(12));

        verify(climateDataPointService, times(2)).storeClimateDataPoint(any(ClimateDataPoint.class));
    }

    @Test
    void submitSensorData_shouldSkipStorageWhenPrivacyActive_butStillCheckThresholds() throws Exception {
        LocalDateTime timestamp = LocalDateTime.of(2026, 5, 18, 20, 10);

        Raspberry raspberry = new Raspberry();
        raspberry.setId(1L);
        raspberry.setRoomId(10L);

        SensorMeasurementDTO measurement = new SensorMeasurementDTO("s1", 10L, 27.0, 60.0, 500, timestamp);
        SensorDataBatchDTO batch = new SensorDataBatchDTO(1L, List.of(measurement));

        AlertDTO alert = new AlertDTO(21L, 10L, "TEMPERATURE", 25.0, 27.0, "medium", timestamp, null, 8L, "Open window");

        when(raspberryRepository.findById(1L)).thenReturn(Optional.of(raspberry));
        when(occupancyService.isPrivacyActive(10L)).thenReturn(true);
        when(thresholdService.checkThresholds(eq(10L), eq(27.0), eq(60.0), eq(500))).thenReturn(List.of(alert));

        mockMvc.perform(post("/api/raspberry/sensordata")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(batch)))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.uploaded_ids", hasSize(0)))
                .andExpect(jsonPath("$.alerts", hasSize(1)))
                .andExpect(jsonPath("$.alerts[0].id").value(21));

        verify(climateDataPointService, never()).storeClimateDataPoint(any());
    }

    @Test
    void submitSensorData_shouldUseRaspberryRoomWhenMeasurementRoomIsNull() throws Exception {
        LocalDateTime timestamp = LocalDateTime.of(2026, 5, 18, 20, 15);

        Raspberry raspberry = new Raspberry();
        raspberry.setId(1L);
        raspberry.setRoomId(15L);

        String json = """
                {
                  "raspberryId": 1,
                  "measurements": [
                    {
                      "sensorStationId": "s1",
                      "roomId": null,
                      "temperature": 22.5,
                      "humidity": 45.0,
                      "airQuality": 350,
                      "timestamp": "2026-05-18T20:15:00"
                    }
                  ]
                }
                """;

        ClimateDataPoint savedPoint = new ClimateDataPoint();
        savedPoint.setId(200L);

        when(raspberryRepository.findById(1L)).thenReturn(Optional.of(raspberry));
        when(occupancyService.isPrivacyActive(15L)).thenReturn(false);
        when(climateDataPointService.storeClimateDataPoint(any(ClimateDataPoint.class))).thenReturn(Optional.of(savedPoint));
        when(thresholdService.checkThresholds(eq(15L), eq(22.5), eq(45.0), eq(350))).thenReturn(List.of());

        mockMvc.perform(post("/api/raspberry/sensordata")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(json))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.uploaded_ids[0]").value(200))
                .andExpect(jsonPath("$.alerts", hasSize(0)));
    }

    @Test
    void submitSensorData_shouldReturnNotFoundWhenRaspberryMissing() throws Exception {
        SensorMeasurementDTO measurement = new SensorMeasurementDTO(
                "s1", 10L, 23.0, 50.0, 400, LocalDateTime.of(2026, 5, 18, 20, 20)
        );
        SensorDataBatchDTO batch = new SensorDataBatchDTO(99L, List.of(measurement));

        when(raspberryRepository.findById(99L)).thenReturn(Optional.empty());

        mockMvc.perform(post("/api/raspberry/sensordata")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(batch)))
                .andExpect(status().isNotFound());
    }

    @Test
    void submitAlert_shouldCreateAlertUsingExistingTipId() throws Exception {
        LocalDateTime startTime = LocalDateTime.of(2026, 5, 18, 20, 30);

        AlertReportDTO dto = new AlertReportDTO(
                10L,
                "Threshold exceeded",
                "temperature",
                25.0,
                29.5,
                "high",
                startTime,
                null,
                77L,
                null
        );

        Alert savedAlert = new Alert();
        savedAlert.setId(300L);
        savedAlert.setRoomId(10L);
        savedAlert.setMeasurementType("TEMPERATURE");
        savedAlert.setThreshold(25.0);
        savedAlert.setActualValue(29.5);
        savedAlert.setSeverity("high");
        savedAlert.setStartTime(startTime);
        savedAlert.setTipId(77L);

        AlertDTO responseDto = new AlertDTO(300L, 10L, "TEMPERATURE", 25.0, 29.5, "high", startTime, null, 77L, "Ventilate");

        when(alertRepository.save(any(Alert.class))).thenReturn(savedAlert);
        when(alertService.toDto(savedAlert)).thenReturn(responseDto);

        mockMvc.perform(post("/api/raspberry/alerts")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(dto)))
                .andExpect(status().isCreated())
                .andExpect(jsonPath("$.id").value(300))
                .andExpect(jsonPath("$.tipId").value(77))
                .andExpect(jsonPath("$.measurementType").value("TEMPERATURE"));

        ArgumentCaptor<Alert> captor = ArgumentCaptor.forClass(Alert.class);
        verify(alertRepository).save(captor.capture());
        Alert captured = captor.getValue();
        org.junit.jupiter.api.Assertions.assertEquals("TEMPERATURE", captured.getMeasurementType());
        org.junit.jupiter.api.Assertions.assertEquals(77L, captured.getTipId());
        org.junit.jupiter.api.Assertions.assertEquals("high", captured.getSeverity());
    }

    @Test
    void submitAlert_shouldCreateAndPersistTipWhenTipTextProvided() throws Exception {
        LocalDateTime startTime = LocalDateTime.of(2026, 5, 18, 20, 35);

        AlertReportDTO dto = new AlertReportDTO(
                10L,
                null,
                "humidity",
                70.0,
                80.0,
                null,
                startTime,
                null,
                null,
                "Use a dehumidifier"
        );

        Tip savedTip = new Tip();
        savedTip.setId(88L);

        Alert savedAlert = new Alert();
        savedAlert.setId(301L);
        savedAlert.setRoomId(10L);
        savedAlert.setMeasurementType("HUMIDITY");
        savedAlert.setThreshold(70.0);
        savedAlert.setActualValue(80.0);
        savedAlert.setSeverity("low");
        savedAlert.setStartTime(startTime);
        savedAlert.setTipId(88L);

        AlertDTO responseDto = new AlertDTO(301L, 10L, "HUMIDITY", 70.0, 80.0, "low", startTime, null, 88L, "Use a dehumidifier");

        when(tipRepository.save(any(Tip.class))).thenReturn(savedTip);
        when(alertRepository.save(any(Alert.class))).thenReturn(savedAlert);
        when(alertService.toDto(savedAlert)).thenReturn(responseDto);

        mockMvc.perform(post("/api/raspberry/alerts")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(dto)))
                .andExpect(status().isCreated())
                .andExpect(jsonPath("$.id").value(301))
                .andExpect(jsonPath("$.tipId").value(88))
                .andExpect(jsonPath("$.severity").value("low"));

        verify(tipRepository).save(any(Tip.class));
        verify(alertService, never()).getTipForAlert(any(), any());
    }

    @Test
    void submitAlert_shouldResolveFallbackTipWhenNoTipIdAndNoTipText() throws Exception {
        LocalDateTime startTime = LocalDateTime.of(2026, 5, 18, 20, 40);

        AlertReportDTO dto = new AlertReportDTO(
                10L,
                null,
                "air_quality",
                1000.0,
                1200.0,
                null,
                startTime,
                null,
                null,
                null
        );

        Tip fallbackTip = new Tip();
        fallbackTip.setId(99L);

        Alert savedAlert = new Alert();
        savedAlert.setId(302L);
        savedAlert.setRoomId(10L);
        savedAlert.setMeasurementType("AIR_QUALITY");
        savedAlert.setThreshold(1000.0);
        savedAlert.setActualValue(1200.0);
        savedAlert.setSeverity("low");
        savedAlert.setStartTime(startTime);
        savedAlert.setTipId(99L);

        AlertDTO responseDto = new AlertDTO(302L, 10L, "AIR_QUALITY", 1000.0, 1200.0, "low", startTime, null, 99L, "Ventilate");

        when(alertService.getTipForAlert(MeasurementType.AIR_QUALITY, TipCondition.TOO_HIGH)).thenReturn(fallbackTip);
        when(alertRepository.save(any(Alert.class))).thenReturn(savedAlert);
        when(alertService.toDto(savedAlert)).thenReturn(responseDto);

        mockMvc.perform(post("/api/raspberry/alerts")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(dto)))
                .andExpect(status().isCreated())
                .andExpect(jsonPath("$.id").value(302))
                .andExpect(jsonPath("$.tipId").value(99));

        verify(alertService).getTipForAlert(MeasurementType.AIR_QUALITY, TipCondition.TOO_HIGH);
    }

    @Test
    void submitAlert_shouldReturnBadRequestWhenMeasurementTypeInvalid() throws Exception {
        AlertReportDTO dto = new AlertReportDTO(
                10L,
                null,
                "noise",
                10.0,
                20.0,
                null,
                LocalDateTime.of(2026, 5, 18, 20, 45),
                null,
                null,
                null
        );

        mockMvc.perform(post("/api/raspberry/alerts")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(dto)))
                .andExpect(status().isBadRequest());
    }

    @Test
    void submitStatus_shouldUpdateStatusAndHeartbeat() throws Exception {
        LocalDateTime timestamp = LocalDateTime.of(2026, 5, 18, 20, 50);

        Raspberry raspberry = new Raspberry();
        raspberry.setId(3L);
        raspberry.setStatus(DeviceStatus.OFFLINE);

        when(raspberryRepository.findById(3L)).thenReturn(Optional.of(raspberry));

        StatusUpdateDTO dto = new StatusUpdateDTO(3L, DeviceStatus.ONLINE, timestamp,null);

        mockMvc.perform(post("/api/raspberry/status")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(dto)))
                .andExpect(status().isOk());

        verify(raspberryRepository).save(raspberry);
        org.junit.jupiter.api.Assertions.assertEquals(DeviceStatus.ONLINE, raspberry.getStatus());
        org.junit.jupiter.api.Assertions.assertEquals(timestamp, raspberry.getLastHeartbeat());
    }

    @Test
    void submitStatus_shouldReturnNotFoundWhenRaspberryMissing() throws Exception {
        StatusUpdateDTO dto = new StatusUpdateDTO(
                404L,
                DeviceStatus.DEGRADED,
                LocalDateTime.of(2026, 5, 18, 20, 55),
                null
        );

        when(raspberryRepository.findById(404L)).thenReturn(Optional.empty());

        mockMvc.perform(post("/api/raspberry/status")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(dto)))
                .andExpect(status().isNotFound());
    }

    @Test
    void submitLogs_shouldAcceptAndUpdateHeartbeat() throws Exception {
        LocalDateTime timestamp = LocalDateTime.of(2026, 5, 18, 21, 0);

        Raspberry raspberry = new Raspberry();
        raspberry.setId(4L);

        when(raspberryRepository.findById(4L)).thenReturn(Optional.of(raspberry));

        LogBatchDTO dto = new LogBatchDTO(4L, timestamp, List.of("boot complete", "sensor connected"));

        mockMvc.perform(post("/api/raspberry/logs")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(dto)))
                .andExpect(status().isAccepted());

        verify(raspberryRepository).save(raspberry);
        org.junit.jupiter.api.Assertions.assertEquals(timestamp, raspberry.getLastHeartbeat());
    }

    @Test
    void submitLogs_shouldReturnNotFoundWhenRaspberryMissing() throws Exception {
        LogBatchDTO dto = new LogBatchDTO(500L, LocalDateTime.of(2026, 5, 18, 21, 5), List.of("error"));

        when(raspberryRepository.findById(500L)).thenReturn(Optional.empty());

        mockMvc.perform(post("/api/raspberry/logs")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(dto)))
                .andExpect(status().isNotFound());
    }
}