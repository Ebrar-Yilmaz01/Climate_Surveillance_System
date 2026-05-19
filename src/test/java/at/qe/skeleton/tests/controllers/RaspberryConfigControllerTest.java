package at.qe.skeleton.tests.controllers;

/*
Endpoint                Tests
POST /notify/update     happy path + unknown device → 404
GET /thresholds         happy path, resolve by raspberryId, unknown device → 404, no room → 404, missing config → 404
GET /sensorstations     happy path, empty list, /sensor-stations alias, unknown device → 404
GET /occupancy          happy path, privacy active, null minOccupancy when room missing, no room → 404
GET /config             happy path with nested DTO assertions, unknown device → 404, no room → 404
POST /config/status     appliedAt is set, fallback to now when appliedAt null, status not overwritten when null, unknown device → 404
 */


import at.qe.skeleton.configs.JwtAuthenticationFilter;
import at.qe.skeleton.configs.JwtConfig;
import at.qe.skeleton.configs.JwtTokenProvider;
import at.qe.skeleton.configs.TokenAuthenticationFilter;
import at.qe.skeleton.controllers.RaspberryConfigController;
import at.qe.skeleton.dtos.RaspberryConfigDTO;
import at.qe.skeleton.dtos.RoomOccupancyDTO;
import at.qe.skeleton.dtos.ThresholdConfigDTO;
import at.qe.skeleton.model.DeviceStatus;
import at.qe.skeleton.model.Raspberry;
import at.qe.skeleton.model.Room;
import at.qe.skeleton.model.SensorStation;
import at.qe.skeleton.model.ThresholdConfig;
import at.qe.skeleton.repositories.RaspberryRepository;
import at.qe.skeleton.repositories.RoomRepository;
import at.qe.skeleton.repositories.SensorStationRepository;
import at.qe.skeleton.repositories.ThresholdConfigRepository;
import at.qe.skeleton.services.OccupancyService;
import at.qe.skeleton.services.RaspberryConfigService;
import at.qe.skeleton.services.RaspberryUpdateService;
import org.junit.jupiter.api.Test;
import org.mockito.Mockito;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.autoconfigure.web.servlet.AutoConfigureMockMvc;
import org.springframework.boot.test.autoconfigure.web.servlet.WebMvcTest;
import org.springframework.http.MediaType;
import org.springframework.test.context.bean.override.mockito.MockitoBean;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.test.web.servlet.request.MockMvcRequestBuilders;
import org.springframework.test.web.servlet.result.MockMvcResultMatchers;

import java.time.LocalDateTime;
import java.util.List;
import java.util.Optional;

/**
 * MVC tests for {@link RaspberryConfigController}.
 *
 * <p>Security filters are disabled via {@code addFilters = false} because
 * {@code /raspberry/api/**} is already {@code permitAll()} in the security config —
 * no authentication is required for any of these endpoints.
 */
@WebMvcTest(RaspberryConfigController.class)
@AutoConfigureMockMvc(addFilters = false)
class RaspberryConfigControllerTest {

    @Autowired
    private MockMvc mockMvc;

    // --- JWT infrastructure beans required by the application context ---

    @MockitoBean
    private JwtAuthenticationFilter jwtAuthenticationFilter;

    @MockitoBean
    private JwtTokenProvider jwtTokenProvider;

    @MockitoBean
    private JwtConfig jwtConfig;

    @MockitoBean
    private TokenAuthenticationFilter tokenAuthenticationFilter;

    // --- repositories ---

    @MockitoBean
    private RaspberryRepository raspberryRepository;

    @MockitoBean
    private SensorStationRepository sensorStationRepository;

    @MockitoBean
    private ThresholdConfigRepository thresholdConfigRepository;

    @MockitoBean
    private RoomRepository roomRepository;

    // --- services ---

    @MockitoBean
    private OccupancyService occupancyService;

    @MockitoBean
    private RaspberryConfigService raspberryConfigService;

    @MockitoBean
    private RaspberryUpdateService raspberryUpdateService;

    // =========================================================================
    // POST /raspberry/api/notify/update
    // =========================================================================

    /**
     * Verifies that a valid notification returns 202 and delegates to the update service.
     */
    @Test
    void notifyUpdateReturnsAcceptedAndRecordsUpdate() throws Exception {
        Raspberry raspberry = createRaspberry(1L, "dev-001", 10L);
        Mockito.when(raspberryRepository.findByDeviceId("dev-001"))
                .thenReturn(Optional.of(raspberry));

        mockMvc.perform(MockMvcRequestBuilders.post("/raspberry/api/notify/update")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("""
                    {
                      "raspberryDeviceId": "dev-001",
                      "updatedAt": "2026-05-01T10:00:00",
                      "message": "Config updated"
                    }
                    """))
                .andExpect(MockMvcResultMatchers.status().isAccepted());

        Mockito.verify(raspberryUpdateService)
                .recordUpdate(Mockito.eq(raspberry), Mockito.any(LocalDateTime.class));
    }

    /**
     * Verifies that a notification for an unknown device id returns 404.
     */
    @Test
    void notifyUpdateReturnsNotFoundForUnknownDevice() throws Exception {
        Mockito.when(raspberryRepository.findByDeviceId("unknown"))
                .thenReturn(Optional.empty());

        mockMvc.perform(MockMvcRequestBuilders.post("/raspberry/api/notify/update")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("""
                    {
                      "raspberryDeviceId": "unknown",
                      "updatedAt": "2026-05-01T10:00:00",
                      "message": null
                    }
                    """))
                .andExpect(MockMvcResultMatchers.status().isNotFound());
    }

    // =========================================================================
    // GET /raspberry/api/thresholds
    // =========================================================================

    /**
     * Verifies that all threshold fields are correctly serialised in the response.
     */
    @Test
    void getThresholdsReturnsThresholdList() throws Exception {
        Raspberry raspberry = createRaspberry(1L, "dev-001", 10L);
        ThresholdConfig config = createThresholdConfig(10L, 30.0, 18.0, 70.0, 30.0, 1000, 400);

        Mockito.when(raspberryRepository.findByDeviceId("dev-001"))
                .thenReturn(Optional.of(raspberry));
        Mockito.when(thresholdConfigRepository.findByRoomId(10L))
                .thenReturn(Optional.of(config));

        mockMvc.perform(MockMvcRequestBuilders.get("/raspberry/api/thresholds")
                        .param("deviceId", "dev-001"))
                .andExpect(MockMvcResultMatchers.status().isOk())
                .andExpect(MockMvcResultMatchers.jsonPath("$[0].roomId").value(10L))
                .andExpect(MockMvcResultMatchers.jsonPath("$[0].temperatureMax").value(30.0))
                .andExpect(MockMvcResultMatchers.jsonPath("$[0].temperatureMin").value(18.0))
                .andExpect(MockMvcResultMatchers.jsonPath("$[0].humidityMax").value(70.0))
                .andExpect(MockMvcResultMatchers.jsonPath("$[0].humidityMin").value(30.0))
                .andExpect(MockMvcResultMatchers.jsonPath("$[0].airQualityMax").value(1000))
                .andExpect(MockMvcResultMatchers.jsonPath("$[0].airQualityMin").value(400));
    }

    /**
     * Verifies that the endpoint can also be resolved by raspberryId query parameter.
     */
    @Test
    void getThresholdsResolvesRaspberryByDatabaseId() throws Exception {
        Raspberry raspberry = createRaspberry(1L, "dev-001", 10L);
        ThresholdConfig config = createThresholdConfig(10L, 25.0, 15.0, 60.0, 20.0, 900, 300);

        Mockito.when(raspberryRepository.findById(1L))
                .thenReturn(Optional.of(raspberry));
        Mockito.when(thresholdConfigRepository.findByRoomId(10L))
                .thenReturn(Optional.of(config));

        mockMvc.perform(MockMvcRequestBuilders.get("/raspberry/api/thresholds")
                        .param("raspberryId", "1"))
                .andExpect(MockMvcResultMatchers.status().isOk())
                .andExpect(MockMvcResultMatchers.jsonPath("$[0].roomId").value(10L));
    }

    /**
     * Verifies that a request for an unknown device returns 404.
     */
    @Test
    void getThresholdsReturnsNotFoundForUnknownDevice() throws Exception {
        Mockito.when(raspberryRepository.findByDeviceId("unknown"))
                .thenReturn(Optional.empty());

        mockMvc.perform(MockMvcRequestBuilders.get("/raspberry/api/thresholds")
                        .param("deviceId", "unknown"))
                .andExpect(MockMvcResultMatchers.status().isNotFound());
    }

    /**
     * Verifies that 404 is returned when the raspberry has no room assigned.
     */
    @Test
    void getThresholdsReturnsNotFoundWhenRaspberryHasNoRoom() throws Exception {
        Raspberry raspberry = createRaspberry(1L, "dev-001", null);
        Mockito.when(raspberryRepository.findByDeviceId("dev-001"))
                .thenReturn(Optional.of(raspberry));

        mockMvc.perform(MockMvcRequestBuilders.get("/raspberry/api/thresholds")
                        .param("deviceId", "dev-001"))
                .andExpect(MockMvcResultMatchers.status().isNotFound());
    }

    /**
     * Verifies that 404 is returned when no threshold config exists for the room.
     */
    @Test
    void getThresholdsReturnsNotFoundWhenThresholdConfigMissing() throws Exception {
        Raspberry raspberry = createRaspberry(1L, "dev-001", 10L);
        Mockito.when(raspberryRepository.findByDeviceId("dev-001"))
                .thenReturn(Optional.of(raspberry));
        Mockito.when(thresholdConfigRepository.findByRoomId(10L))
                .thenReturn(Optional.empty());

        mockMvc.perform(MockMvcRequestBuilders.get("/raspberry/api/thresholds")
                        .param("deviceId", "dev-001"))
                .andExpect(MockMvcResultMatchers.status().isNotFound());
    }

    // =========================================================================
    // GET /raspberry/api/sensorstations  (also: /sensor-stations)
    // =========================================================================

    /**
     * Verifies that all sensor station fields are correctly mapped and returned.
     */
    @Test
    void getSensorStationsReturnsMappedAssignments() throws Exception {
        Raspberry raspberry = createRaspberry(1L, "dev-001", 10L);
        SensorStation station = createSensorStation("sensor-42", 10L, 1L, "Sensor A", DeviceStatus.ONLINE);

        Mockito.when(raspberryRepository.findByDeviceId("dev-001"))
                .thenReturn(Optional.of(raspberry));
        Mockito.when(sensorStationRepository.findByRaspberryId(1L))
                .thenReturn(List.of(station));

        mockMvc.perform(MockMvcRequestBuilders.get("/raspberry/api/sensorstations")
                        .param("deviceId", "dev-001"))
                .andExpect(MockMvcResultMatchers.status().isOk())
                .andExpect(MockMvcResultMatchers.jsonPath("$[0].sensorStationId").value("sensor-42"))
                .andExpect(MockMvcResultMatchers.jsonPath("$[0].roomId").value(10L))
                .andExpect(MockMvcResultMatchers.jsonPath("$[0].raspberryId").value(1L))
                .andExpect(MockMvcResultMatchers.jsonPath("$[0].name").value("Sensor A"))
                .andExpect(MockMvcResultMatchers.jsonPath("$[0].status").value("ONLINE"));
    }

    /**
     * Verifies that an empty list is returned when no stations are assigned.
     */
    @Test
    void getSensorStationsReturnsEmptyListWhenNoneAssigned() throws Exception {
        Raspberry raspberry = createRaspberry(1L, "dev-001", 10L);
        Mockito.when(raspberryRepository.findByDeviceId("dev-001"))
                .thenReturn(Optional.of(raspberry));
        Mockito.when(sensorStationRepository.findByRaspberryId(1L))
                .thenReturn(List.of());

        mockMvc.perform(MockMvcRequestBuilders.get("/raspberry/api/sensorstations")
                        .param("deviceId", "dev-001"))
                .andExpect(MockMvcResultMatchers.status().isOk())
                .andExpect(MockMvcResultMatchers.jsonPath("$").isEmpty());
    }

    /**
     * Verifies that the hyphenated alias /sensor-stations resolves identically.
     */
    @Test
    void getSensorStationsAlsoResolvesViaDashUrl() throws Exception {
        Raspberry raspberry = createRaspberry(1L, "dev-001", 10L);
        Mockito.when(raspberryRepository.findByDeviceId("dev-001"))
                .thenReturn(Optional.of(raspberry));
        Mockito.when(sensorStationRepository.findByRaspberryId(1L))
                .thenReturn(List.of());

        mockMvc.perform(MockMvcRequestBuilders.get("/raspberry/api/sensor-stations")
                        .param("deviceId", "dev-001"))
                .andExpect(MockMvcResultMatchers.status().isOk());
    }

    /**
     * Verifies that 404 is returned for an unknown device.
     */
    @Test
    void getSensorStationsReturnsNotFoundForUnknownDevice() throws Exception {
        Mockito.when(raspberryRepository.findByDeviceId("unknown"))
                .thenReturn(Optional.empty());

        mockMvc.perform(MockMvcRequestBuilders.get("/raspberry/api/sensorstations")
                        .param("deviceId", "unknown"))
                .andExpect(MockMvcResultMatchers.status().isNotFound());
    }

    // =========================================================================
    // GET /raspberry/api/occupancy
    // =========================================================================

    /**
     * Verifies that all occupancy fields including minOccupancyRequired are returned.
     */
    @Test
    void getOccupancyReturnsOccupancyDto() throws Exception {
        Raspberry raspberry = createRaspberry(1L, "dev-001", 10L);
        Room room = createRoom(10L, 3);

        Mockito.when(raspberryRepository.findByDeviceId("dev-001"))
                .thenReturn(Optional.of(raspberry));
        Mockito.when(occupancyService.calculateCurrentOccupancy(10L)).thenReturn(7);
        Mockito.when(occupancyService.isPrivacyActive(10L)).thenReturn(false);
        Mockito.when(roomRepository.findById(10L)).thenReturn(Optional.of(room));

        mockMvc.perform(MockMvcRequestBuilders.get("/raspberry/api/occupancy")
                        .param("deviceId", "dev-001"))
                .andExpect(MockMvcResultMatchers.status().isOk())
                .andExpect(MockMvcResultMatchers.jsonPath("$[0].roomId").value(10L))
                .andExpect(MockMvcResultMatchers.jsonPath("$[0].minOccupancyRequired").value(3))
                .andExpect(MockMvcResultMatchers.jsonPath("$[0].currentOccupancy").value(7))
                .andExpect(MockMvcResultMatchers.jsonPath("$[0].privacyActive").value(false));
    }

    /**
     * Verifies that privacyActive is true when occupancy is below the minimum.
     */
    @Test
    void getOccupancyReportsPrivacyActiveWhenBelowMinimum() throws Exception {
        Raspberry raspberry = createRaspberry(1L, "dev-001", 10L);
        Room room = createRoom(10L, 5);

        Mockito.when(raspberryRepository.findByDeviceId("dev-001"))
                .thenReturn(Optional.of(raspberry));
        Mockito.when(occupancyService.calculateCurrentOccupancy(10L)).thenReturn(2);
        Mockito.when(occupancyService.isPrivacyActive(10L)).thenReturn(true);
        Mockito.when(roomRepository.findById(10L)).thenReturn(Optional.of(room));

        mockMvc.perform(MockMvcRequestBuilders.get("/raspberry/api/occupancy")
                        .param("deviceId", "dev-001"))
                .andExpect(MockMvcResultMatchers.status().isOk())
                .andExpect(MockMvcResultMatchers.jsonPath("$[0].currentOccupancy").value(2))
                .andExpect(MockMvcResultMatchers.jsonPath("$[0].privacyActive").value(true));
    }

    /**
     * Verifies that minOccupancyRequired is null when the room cannot be found.
     */
    @Test
    void getOccupancyReturnsNullMinOccupancyWhenRoomMissing() throws Exception {
        Raspberry raspberry = createRaspberry(1L, "dev-001", 10L);

        Mockito.when(raspberryRepository.findByDeviceId("dev-001"))
                .thenReturn(Optional.of(raspberry));
        Mockito.when(occupancyService.calculateCurrentOccupancy(10L)).thenReturn(4);
        Mockito.when(occupancyService.isPrivacyActive(10L)).thenReturn(false);
        Mockito.when(roomRepository.findById(10L)).thenReturn(Optional.empty());

        mockMvc.perform(MockMvcRequestBuilders.get("/raspberry/api/occupancy")
                        .param("deviceId", "dev-001"))
                .andExpect(MockMvcResultMatchers.status().isOk())
                .andExpect(MockMvcResultMatchers.jsonPath("$[0].minOccupancyRequired").doesNotExist());
    }

    /**
     * Verifies that 404 is returned when the raspberry has no room assigned.
     */
    @Test
    void getOccupancyReturnsNotFoundWhenRaspberryHasNoRoom() throws Exception {
        Raspberry raspberry = createRaspberry(1L, "dev-001", null);
        Mockito.when(raspberryRepository.findByDeviceId("dev-001"))
                .thenReturn(Optional.of(raspberry));

        mockMvc.perform(MockMvcRequestBuilders.get("/raspberry/api/occupancy")
                        .param("deviceId", "dev-001"))
                .andExpect(MockMvcResultMatchers.status().isNotFound());
    }

    // =========================================================================
    // GET /raspberry/api/config
    // =========================================================================

    /**
     * Verifies that the full config bundle is returned and all top-level fields are present.
     */
    @Test
    void getConfigReturnsBundledConfigDto() throws Exception {
        Raspberry raspberry = createRaspberry(1L, "dev-001", 10L);
        ThresholdConfigDTO thresholdDTO = new ThresholdConfigDTO(10L, 30.0, 18.0, 70.0, 30.0, 1000, 400);
        RoomOccupancyDTO occupancyDTO = new RoomOccupancyDTO(10L, 5, 8, false);
        RaspberryConfigDTO configDTO = new RaspberryConfigDTO(10L, thresholdDTO, List.of(), occupancyDTO, 60, 300, false);

        Mockito.when(raspberryRepository.findByDeviceId("dev-001"))
                .thenReturn(Optional.of(raspberry));
        Mockito.when(raspberryConfigService.buildConfig(raspberry))
                .thenReturn(configDTO);

        mockMvc.perform(MockMvcRequestBuilders.get("/raspberry/api/config")
                        .param("deviceId", "dev-001"))
                .andExpect(MockMvcResultMatchers.status().isOk())
                .andExpect(MockMvcResultMatchers.jsonPath("$.roomId").value(10L))
                .andExpect(MockMvcResultMatchers.jsonPath("$.measurementInterval").value(60))
                .andExpect(MockMvcResultMatchers.jsonPath("$.uploadInterval").value(300))
                .andExpect(MockMvcResultMatchers.jsonPath("$.privacyMode").value(false))
                .andExpect(MockMvcResultMatchers.jsonPath("$.thresholds.temperatureMax").value(30.0))
                .andExpect(MockMvcResultMatchers.jsonPath("$.occupancy.currentOccupancy").value(8))
                .andExpect(MockMvcResultMatchers.jsonPath("$.sensorStations").isArray());
    }

    /**
     * Verifies that 404 is returned for an unknown device.
     */
    @Test
    void getConfigReturnsNotFoundForUnknownDevice() throws Exception {
        Mockito.when(raspberryRepository.findByDeviceId("unknown"))
                .thenReturn(Optional.empty());

        mockMvc.perform(MockMvcRequestBuilders.get("/raspberry/api/config")
                        .param("deviceId", "unknown"))
                .andExpect(MockMvcResultMatchers.status().isNotFound());
    }

    /**
     * Verifies that 404 is returned when the raspberry has no room assigned.
     */
    @Test
    void getConfigReturnsNotFoundWhenNoRoomAssigned() throws Exception {
        Raspberry raspberry = createRaspberry(1L, "dev-001", null);
        Mockito.when(raspberryRepository.findByDeviceId("dev-001"))
                .thenReturn(Optional.of(raspberry));

        mockMvc.perform(MockMvcRequestBuilders.get("/raspberry/api/config")
                        .param("deviceId", "dev-001"))
                .andExpect(MockMvcResultMatchers.status().isNotFound());
    }

    // =========================================================================
    // POST /raspberry/api/config/status
    // =========================================================================

    /**
     * Verifies that the heartbeat timestamp is set to appliedAt and the device is saved.
     */
    @Test
    void confirmConfigStatusUpdatesHeartbeatFromAppliedAt() throws Exception {
        Raspberry raspberry = createRaspberry(1L, "dev-001", 10L);
        Mockito.when(raspberryRepository.findByDeviceId("dev-001"))
                .thenReturn(Optional.of(raspberry));
        Mockito.when(raspberryRepository.save(Mockito.any(Raspberry.class)))
                .thenReturn(raspberry);

        mockMvc.perform(MockMvcRequestBuilders.post("/raspberry/api/config/status")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("""
                    {
                      "raspberryDeviceId": "dev-001",
                      "applied": true,
                      "message": "Config applied successfully",
                      "appliedAt": "2026-05-01T12:00:00",
                      "status": "ONLINE"
                    }
                    """))
                .andExpect(MockMvcResultMatchers.status().isOk());

        Mockito.verify(raspberryRepository).save(Mockito.argThat(r ->
                LocalDateTime.of(2026, 5, 1, 12, 0, 0).equals(r.getLastHeartbeat())
                        && DeviceStatus.ONLINE.equals(r.getStatus())
        ));
    }

    /**
     * Verifies that LocalDateTime.now() is used as fallback when appliedAt is null.
     */
    @Test
    void confirmConfigStatusFallsBackToNowWhenAppliedAtIsNull() throws Exception {
        Raspberry raspberry = createRaspberry(1L, "dev-001", 10L);
        Mockito.when(raspberryRepository.findByDeviceId("dev-001"))
                .thenReturn(Optional.of(raspberry));
        Mockito.when(raspberryRepository.save(Mockito.any(Raspberry.class)))
                .thenReturn(raspberry);

        mockMvc.perform(MockMvcRequestBuilders.post("/raspberry/api/config/status")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("""
                    {
                      "raspberryDeviceId": "dev-001",
                      "applied": true,
                      "message": null,
                      "appliedAt": null,
                      "status": null
                    }
                    """))
                .andExpect(MockMvcResultMatchers.status().isOk());

        // heartbeat must be set to a non-null timestamp as fallback
        Mockito.verify(raspberryRepository).save(Mockito.argThat(r -> r.getLastHeartbeat() != null));
    }

    /**
     * Verifies that the device status is not changed when the payload status field is null.
     */
    @Test
    void confirmConfigStatusDoesNotOverwriteStatusWhenNull() throws Exception {
        Raspberry raspberry = createRaspberry(1L, "dev-001", 10L);
        raspberry.setStatus(DeviceStatus.ONLINE);

        Mockito.when(raspberryRepository.findByDeviceId("dev-001"))
                .thenReturn(Optional.of(raspberry));
        Mockito.when(raspberryRepository.save(Mockito.any(Raspberry.class)))
                .thenReturn(raspberry);

        mockMvc.perform(MockMvcRequestBuilders.post("/raspberry/api/config/status")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("""
                    {
                      "raspberryDeviceId": "dev-001",
                      "applied": true,
                      "message": null,
                      "appliedAt": "2026-05-01T12:00:00",
                      "status": null
                    }
                    """))
                .andExpect(MockMvcResultMatchers.status().isOk());

        // status must not have been changed since payload status was null
        Mockito.verify(raspberryRepository).save(Mockito.argThat(r ->
                DeviceStatus.ONLINE.equals(r.getStatus())
        ));
    }

    /**
     * Verifies that 404 is returned when the raspberry is not found.
     */
    @Test
    void confirmConfigStatusReturnsNotFoundForUnknownDevice() throws Exception {
        Mockito.when(raspberryRepository.findByDeviceId("unknown"))
                .thenReturn(Optional.empty());

        mockMvc.perform(MockMvcRequestBuilders.post("/raspberry/api/config/status")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("""
                    {
                      "raspberryDeviceId": "unknown",
                      "applied": false,
                      "message": null,
                      "appliedAt": null,
                      "status": null
                    }
                    """))
                .andExpect(MockMvcResultMatchers.status().isNotFound());
    }

    // =========================================================================
    // Fixture helpers
    // =========================================================================

    /**
     * Creates a minimal Raspberry fixture with the given identifiers.
     *
     * @param id       database identifier
     * @param deviceId hardware device identifier
     * @param roomId   assigned room identifier, may be {@code null}
     * @return configured raspberry instance
     */
    private Raspberry createRaspberry(Long id, String deviceId, Long roomId) {
        Raspberry raspberry = new Raspberry();
        raspberry.setId(id);
        raspberry.setDeviceId(deviceId);
        raspberry.setRoomId(roomId);
        return raspberry;
    }

    /**
     * Creates a minimal Room fixture.
     *
     * @param id            database identifier
     * @param minOccupancy  minimum occupancy threshold
     * @return configured room instance
     */
    private Room createRoom(Long id, int minOccupancy) {
        Room room = new Room();
        room.setId(id);
        room.setMinOccupancy(minOccupancy);
        return room;
    }

    /**
     * Creates a fully populated ThresholdConfig fixture.
     *
     * @param roomId     associated room identifier
     * @param tempMax    maximum temperature
     * @param tempMin    minimum temperature
     * @param humMax     maximum humidity
     * @param humMin     minimum humidity
     * @param aqMax      maximum air quality
     * @param aqMin      minimum air quality
     * @return configured threshold entity
     */
    private ThresholdConfig createThresholdConfig(Long roomId,
                                                  Double tempMax, Double tempMin,
                                                  Double humMax, Double humMin,
                                                  Integer aqMax, Integer aqMin) {
        ThresholdConfig config = new ThresholdConfig();
        config.setId(1L);
        config.setRoomId(roomId);
        config.setTemperatureMax(tempMax);
        config.setTemperatureMin(tempMin);
        config.setHumidityMax(humMax);
        config.setHumidityMin(humMin);
        config.setAirQualityMax(aqMax);
        config.setAirQualityMin(aqMin);
        return config;
    }

    /**
     * Creates a SensorStation fixture.
     *
     * @param deviceId    hardware identifier
     * @param roomId      associated room
     * @param raspberryId associated raspberry
     * @param name        display name
     * @param status      operational status
     * @return configured sensor station instance
     */
    private SensorStation createSensorStation(String deviceId, Long roomId, Long raspberryId,
                                              String name, DeviceStatus status) {
        SensorStation station = new SensorStation();
        station.setId(42L);
        station.setDeviceId(deviceId);
        station.setRoomId(roomId);
        station.setRaspberryId(raspberryId);
        station.setName(name);
        station.setStatus(status);
        return station;
    }
}