package at.qe.skeleton.tests.controllers;

import at.qe.skeleton.configs.JwtAuthenticationFilter;
import at.qe.skeleton.configs.JwtConfig;
import at.qe.skeleton.configs.JwtTokenProvider;
import at.qe.skeleton.configs.TokenAuthenticationFilter;
import at.qe.skeleton.controllers.DeviceAdminController;
import at.qe.skeleton.dtos.AssignmentDTO;
import at.qe.skeleton.dtos.RaspberryCreateDTO;
import at.qe.skeleton.dtos.RaspberryUpdateDTO;
import at.qe.skeleton.dtos.SensorStationCreateDTO;
import at.qe.skeleton.dtos.SensorStationUpdateDTO;
import at.qe.skeleton.model.DeviceStatus;
import at.qe.skeleton.model.Raspberry;
import at.qe.skeleton.model.Room;
import at.qe.skeleton.model.SensorStation;
import at.qe.skeleton.repositories.RaspberryRepository;
import at.qe.skeleton.repositories.RoomRepository;
import at.qe.skeleton.repositories.SensorStationRepository;
import at.qe.skeleton.services.RaspberryChangeNotifyService;
import at.qe.skeleton.services.UserxService;
import com.fasterxml.jackson.databind.ObjectMapper;
import org.junit.jupiter.api.Test;
import org.mockito.ArgumentMatchers;
import org.mockito.Mockito;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.autoconfigure.web.servlet.AutoConfigureMockMvc;
import org.springframework.boot.test.autoconfigure.web.servlet.WebMvcTest;
import org.springframework.http.MediaType;
import org.springframework.security.test.context.support.WithMockUser;
import org.springframework.security.test.web.servlet.request.SecurityMockMvcRequestPostProcessors;
import org.springframework.test.context.bean.override.mockito.MockitoBean;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.test.web.servlet.request.MockMvcRequestBuilders;
import org.springframework.test.web.servlet.result.MockMvcResultMatchers;

import java.util.List;
import java.util.Optional;

import static org.hamcrest.Matchers.startsWith;

/**
 * MVC tests for {@link DeviceAdminController}.
 * Tests cover CRUD operations for Raspberry and SensorStation devices,
 * including room and device assignments, with proper authorization checks.
 */
@WebMvcTest(DeviceAdminController.class)
@AutoConfigureMockMvc(addFilters = false)
class DeviceAdminControllerTest {

    @Autowired
    private MockMvc mockMvc;

    @MockitoBean
    private JwtAuthenticationFilter jwtAuthenticationFilter;

    @MockitoBean
    private JwtTokenProvider jwtTokenProvider;

    @MockitoBean
    private JwtConfig jwtConfig;

    @MockitoBean
    private TokenAuthenticationFilter tokenAuthenticationFilter;

    @MockitoBean
    private UserxService userxService;

    @MockitoBean
    private RaspberryRepository raspberryRepository;

    @MockitoBean
    private SensorStationRepository sensorStationRepository;

    @MockitoBean
    private RoomRepository roomRepository;

    @MockitoBean
    private RaspberryChangeNotifyService raspberryChangeNotifyService;

    @Test
    @WithMockUser(username = "admin", authorities = { "SYSTEM_ADMIN" })
    void getAllRaspberries() throws Exception {
        Raspberry raspberry = new Raspberry();
        raspberry.setId(1L);
        raspberry.setDeviceId("RPI-TEST");
        raspberry.setName("Pi-01");
        raspberry.setStatus(DeviceStatus.ONLINE);

        Mockito.when(raspberryRepository.findAll()).thenReturn(List.of(raspberry));

        mockMvc.perform(MockMvcRequestBuilders.get("/api/admin/raspberries"))
                .andExpect(MockMvcResultMatchers.status().isOk())
                .andExpect(MockMvcResultMatchers.jsonPath("$[0].id").value(1L))
                .andExpect(MockMvcResultMatchers.jsonPath("$[0].deviceId").value("RPI-TEST"));
    }

    @Test
    @WithMockUser(username = "admin", authorities = { "SYSTEM_ADMIN" })
    void getAllRaspberriesEmpty() throws Exception {
        Mockito.when(raspberryRepository.findAll()).thenReturn(List.of());

        mockMvc.perform(MockMvcRequestBuilders.get("/api/admin/raspberries"))
                .andExpect(MockMvcResultMatchers.status().isOk())
                .andExpect(MockMvcResultMatchers.jsonPath("$").isArray())
                .andExpect(MockMvcResultMatchers.jsonPath("$.length()").value(0));
    }

    @Test
    @WithMockUser(username = "admin", authorities = { "SYSTEM_ADMIN" })
    void createRaspberryGeneratesDeviceId() throws Exception {
        RaspberryCreateDTO payload = new RaspberryCreateDTO("Pi-New", DeviceStatus.ONLINE, "http://raspberry.local");

        Mockito.when(raspberryRepository.findByDeviceId(ArgumentMatchers.anyString())).thenReturn(Optional.empty());
        Mockito.when(raspberryRepository.save(ArgumentMatchers.any(Raspberry.class))).thenAnswer(invocation -> {
            Raspberry entity = invocation.getArgument(0);
            entity.setId(11L);
            return entity;
        });

        mockMvc.perform(MockMvcRequestBuilders.post("/api/admin/raspberries")
                .with(SecurityMockMvcRequestPostProcessors.csrf())
                .contentType(MediaType.APPLICATION_JSON)
                .content(new ObjectMapper().writeValueAsString(payload)))
                .andExpect(MockMvcResultMatchers.status().isCreated())
                .andExpect(MockMvcResultMatchers.jsonPath("$.id").value(11L))
                .andExpect(MockMvcResultMatchers.jsonPath("$.deviceId", startsWith("RPI-")))
                .andExpect(MockMvcResultMatchers.jsonPath("$.status").value("ONLINE"));
    }

    @Test
    @WithMockUser(username = "admin", authorities = { "SYSTEM_ADMIN" })
    void createRaspberryDefaultsToOfflineStatus() throws Exception {
        RaspberryCreateDTO payload = new RaspberryCreateDTO("Pi-Offline", null, null);

        Mockito.when(raspberryRepository.findByDeviceId(ArgumentMatchers.anyString())).thenReturn(Optional.empty());
        Mockito.when(raspberryRepository.save(ArgumentMatchers.any(Raspberry.class))).thenAnswer(invocation -> {
            Raspberry entity = invocation.getArgument(0);
            entity.setId(12L);
            return entity;
        });

        mockMvc.perform(MockMvcRequestBuilders.post("/api/admin/raspberries")
                .with(SecurityMockMvcRequestPostProcessors.csrf())
                .contentType(MediaType.APPLICATION_JSON)
                .content(new ObjectMapper().writeValueAsString(payload)))
                .andExpect(MockMvcResultMatchers.status().isCreated())
                .andExpect(MockMvcResultMatchers.jsonPath("$.status").value("OFFLINE"));
    }

    @Test
    @WithMockUser(username = "admin", authorities = { "SYSTEM_ADMIN" })
    void updateRaspberry() throws Exception {
        Long raspberryId = 5L;
        RaspberryUpdateDTO payload = new RaspberryUpdateDTO("Pi-Updated", DeviceStatus.ONLINE, null, null);

        Raspberry existingRaspberry = new Raspberry();
        existingRaspberry.setId(raspberryId);
        existingRaspberry.setDeviceId("RPI-OLD");
        existingRaspberry.setName("Pi-Old");
        existingRaspberry.setStatus(DeviceStatus.OFFLINE);

        Mockito.when(raspberryRepository.findById(raspberryId)).thenReturn(Optional.of(existingRaspberry));
        Mockito.when(raspberryRepository.save(ArgumentMatchers.any(Raspberry.class)))
                .thenAnswer(invocation -> invocation.getArgument(0));

        mockMvc.perform(MockMvcRequestBuilders.put("/api/admin/raspberries/{id}", raspberryId)
                .with(SecurityMockMvcRequestPostProcessors.csrf())
                .contentType(MediaType.APPLICATION_JSON)
                .content(new ObjectMapper().writeValueAsString(payload)))
                .andExpect(MockMvcResultMatchers.status().isOk())
                .andExpect(MockMvcResultMatchers.jsonPath("$.name").value("Pi-Updated"))
                .andExpect(MockMvcResultMatchers.jsonPath("$.status").value("ONLINE"));
    }

    @Test
    @WithMockUser(username = "admin", authorities = { "SYSTEM_ADMIN" })
    void updateRaspberryNotFound() throws Exception {
        Long raspberryId = 999L;
        RaspberryUpdateDTO payload = new RaspberryUpdateDTO("Pi-Update", null, null, null);

        Mockito.when(raspberryRepository.findById(raspberryId)).thenReturn(Optional.empty());

        mockMvc.perform(MockMvcRequestBuilders.put("/api/admin/raspberries/{id}", raspberryId)
                .with(SecurityMockMvcRequestPostProcessors.csrf())
                .contentType(MediaType.APPLICATION_JSON)
                .content(new ObjectMapper().writeValueAsString(payload)))
                .andExpect(MockMvcResultMatchers.status().isNotFound());
    }

    @Test
    @WithMockUser(username = "admin", authorities = { "SYSTEM_ADMIN" })
    void deleteRaspberry() throws Exception {
        Long raspberryId = 6L;
        Raspberry raspberry = new Raspberry();
        raspberry.setId(raspberryId);
        raspberry.setDeviceId("RPI-DEL");

        Mockito.when(raspberryRepository.findById(raspberryId)).thenReturn(Optional.of(raspberry));

        mockMvc.perform(MockMvcRequestBuilders.delete("/api/admin/raspberries/{id}", raspberryId)
                .with(SecurityMockMvcRequestPostProcessors.csrf()))
                .andExpect(MockMvcResultMatchers.status().isNoContent());

        Mockito.verify(raspberryRepository).delete(raspberry);
    }

    @Test
    @WithMockUser(username = "admin", authorities = { "SYSTEM_ADMIN" })
    void deleteRaspberryNotFound() throws Exception {
        Long raspberryId = 999L;
        Mockito.when(raspberryRepository.findById(raspberryId)).thenReturn(Optional.empty());

        mockMvc.perform(MockMvcRequestBuilders.delete("/api/admin/raspberries/{id}", raspberryId)
                .with(SecurityMockMvcRequestPostProcessors.csrf()))
                .andExpect(MockMvcResultMatchers.status().isNotFound());
    }

    @Test
    @WithMockUser(username = "admin", authorities = { "SYSTEM_ADMIN" })
    void assignRaspberryRoom() throws Exception {
        Long raspberryId = 4L;
        Long roomId = 2L;

        Raspberry raspberry = new Raspberry();
        raspberry.setId(raspberryId);
        raspberry.setDeviceId("RPI-AAA");
        raspberry.setName("Pi-Room");
        raspberry.setStatus(DeviceStatus.OFFLINE);

        Mockito.when(raspberryRepository.findById(raspberryId)).thenReturn(Optional.of(raspberry));
        Mockito.when(roomRepository.findById(roomId)).thenReturn(Optional.of(new Room()));
        Mockito.when(raspberryRepository.save(ArgumentMatchers.any(Raspberry.class)))
                .thenAnswer(invocation -> invocation.getArgument(0));

        mockMvc.perform(MockMvcRequestBuilders.put("/api/admin/raspberries/{id}/room", raspberryId)
                .with(SecurityMockMvcRequestPostProcessors.csrf())
                .contentType(MediaType.APPLICATION_JSON)
                .content(new ObjectMapper().writeValueAsString(new AssignmentDTO(roomId, null))))
                .andExpect(MockMvcResultMatchers.status().isOk())
                .andExpect(MockMvcResultMatchers.jsonPath("$.roomId").value(roomId));
    }

    @Test
    @WithMockUser(username = "admin", authorities = { "SYSTEM_ADMIN" })
    void assignRaspberryClearRoom() throws Exception {
        Long raspberryId = 4L;

        Raspberry raspberry = new Raspberry();
        raspberry.setId(raspberryId);
        raspberry.setDeviceId("RPI-AAA");
        raspberry.setName("Pi-Room");
        raspberry.setRoomId(5L);

        Mockito.when(raspberryRepository.findById(raspberryId)).thenReturn(Optional.of(raspberry));
        Mockito.when(raspberryRepository.save(ArgumentMatchers.any(Raspberry.class)))
                .thenAnswer(invocation -> invocation.getArgument(0));

        mockMvc.perform(MockMvcRequestBuilders.put("/api/admin/raspberries/{id}/room", raspberryId)
                .with(SecurityMockMvcRequestPostProcessors.csrf())
                .contentType(MediaType.APPLICATION_JSON)
                .content(new ObjectMapper().writeValueAsString(new AssignmentDTO(null, null))))
                .andExpect(MockMvcResultMatchers.status().isOk())
                .andExpect(MockMvcResultMatchers.jsonPath("$.roomId").doesNotExist());
    }

    @Test
    @WithMockUser(username = "admin", authorities = { "SYSTEM_ADMIN" })
    void assignRaspberryRoomNotFound() throws Exception {
        Long raspberryId = 4L;
        Long invalidRoomId = 999L;

        Raspberry raspberry = new Raspberry();
        raspberry.setId(raspberryId);

        Mockito.when(raspberryRepository.findById(raspberryId)).thenReturn(Optional.of(raspberry));
        Mockito.when(roomRepository.findById(invalidRoomId)).thenReturn(Optional.empty());

        mockMvc.perform(MockMvcRequestBuilders.put("/api/admin/raspberries/{id}/room", raspberryId)
                .with(SecurityMockMvcRequestPostProcessors.csrf())
                .contentType(MediaType.APPLICATION_JSON)
                .content(new ObjectMapper().writeValueAsString(new AssignmentDTO(invalidRoomId, null))))
                .andExpect(MockMvcResultMatchers.status().isNotFound());
    }

    @Test
    @WithMockUser(username = "admin", authorities = { "SYSTEM_ADMIN" })
    void assignRaspberryRaspberryNotFound() throws Exception {
        Long invalidRaspberryId = 999L;

        Mockito.when(raspberryRepository.findById(invalidRaspberryId)).thenReturn(Optional.empty());

        mockMvc.perform(MockMvcRequestBuilders.put("/api/admin/raspberries/{id}/room", invalidRaspberryId)
                .with(SecurityMockMvcRequestPostProcessors.csrf())
                .contentType(MediaType.APPLICATION_JSON)
                .content(new ObjectMapper().writeValueAsString(new AssignmentDTO(1L, null))))
                .andExpect(MockMvcResultMatchers.status().isNotFound());
    }

    // ============ SENSOR STATION TESTS ============

    @Test
    @WithMockUser(username = "admin", authorities = { "SYSTEM_ADMIN" })
    void getAllSensorStations() throws Exception {
        SensorStation station = new SensorStation();
        station.setId(1L);
        station.setDeviceId("SS-TEST");
        station.setName("Sensor-01");
        station.setStatus(DeviceStatus.ONLINE);
        station.setRoomId(5L);

        Mockito.when(sensorStationRepository.findAll()).thenReturn(List.of(station));

        mockMvc.perform(MockMvcRequestBuilders.get("/api/admin/sensorstations"))
                .andExpect(MockMvcResultMatchers.status().isOk())
                .andExpect(MockMvcResultMatchers.jsonPath("$[0].id").value(1L))
                .andExpect(MockMvcResultMatchers.jsonPath("$[0].deviceId").value("SS-TEST"))
                .andExpect(MockMvcResultMatchers.jsonPath("$[0].roomId").value(5L));
    }

    @Test
    @WithMockUser(username = "admin", authorities = { "SYSTEM_ADMIN" })
    void getAllSensorStationsEmpty() throws Exception {
        Mockito.when(sensorStationRepository.findAll()).thenReturn(List.of());

        mockMvc.perform(MockMvcRequestBuilders.get("/api/admin/sensorstations"))
                .andExpect(MockMvcResultMatchers.status().isOk())
                .andExpect(MockMvcResultMatchers.jsonPath("$").isArray())
                .andExpect(MockMvcResultMatchers.jsonPath("$.length()").value(0));
    }

    @Test
    @WithMockUser(username = "admin", authorities = { "SYSTEM_ADMIN" })
    void createSensorStationGeneratesDeviceId() throws Exception {
        SensorStationCreateDTO payload = new SensorStationCreateDTO("Sensor-New", null);

        Mockito.when(sensorStationRepository.findByDeviceId(ArgumentMatchers.anyString())).thenReturn(Optional.empty());
        Mockito.when(sensorStationRepository.save(ArgumentMatchers.any(SensorStation.class))).thenAnswer(invocation -> {
            SensorStation entity = invocation.getArgument(0);
            entity.setId(7L);
            return entity;
        });

        mockMvc.perform(MockMvcRequestBuilders.post("/api/admin/sensorstations")
                .with(SecurityMockMvcRequestPostProcessors.csrf())
                .contentType(MediaType.APPLICATION_JSON)
                .content(new ObjectMapper().writeValueAsString(payload)))
                .andExpect(MockMvcResultMatchers.status().isCreated())
                .andExpect(MockMvcResultMatchers.jsonPath("$.id").value(7L))
                .andExpect(MockMvcResultMatchers.jsonPath("$.deviceId", startsWith("SS-")))
                .andExpect(MockMvcResultMatchers.jsonPath("$.status").value("OFFLINE"));
    }

    @Test
    @WithMockUser(username = "admin", authorities = { "SYSTEM_ADMIN" })
    void createSensorStationWithStatus() throws Exception {
        SensorStationCreateDTO payload = new SensorStationCreateDTO("Sensor-Online", DeviceStatus.ONLINE);

        Mockito.when(sensorStationRepository.findByDeviceId(ArgumentMatchers.anyString())).thenReturn(Optional.empty());
        Mockito.when(sensorStationRepository.save(ArgumentMatchers.any(SensorStation.class))).thenAnswer(invocation -> {
            SensorStation entity = invocation.getArgument(0);
            entity.setId(8L);
            return entity;
        });

        mockMvc.perform(MockMvcRequestBuilders.post("/api/admin/sensorstations")
                .with(SecurityMockMvcRequestPostProcessors.csrf())
                .contentType(MediaType.APPLICATION_JSON)
                .content(new ObjectMapper().writeValueAsString(payload)))
                .andExpect(MockMvcResultMatchers.status().isCreated())
                .andExpect(MockMvcResultMatchers.jsonPath("$.status").value("ONLINE"));
    }

    @Test
    @WithMockUser(username = "admin", authorities = { "SYSTEM_ADMIN" })
    void updateSensorStation() throws Exception {
        Long stationId = 7L;
        SensorStationUpdateDTO payload = new SensorStationUpdateDTO("Sensor-Updated", DeviceStatus.ONLINE);

        SensorStation existing = new SensorStation();
        existing.setId(stationId);
        existing.setDeviceId("SS-OLD");
        existing.setName("Sensor-Old");
        existing.setStatus(DeviceStatus.OFFLINE);

        Mockito.when(sensorStationRepository.findById(stationId)).thenReturn(Optional.of(existing));
        Mockito.when(sensorStationRepository.save(ArgumentMatchers.any(SensorStation.class)))
                .thenAnswer(invocation -> invocation.getArgument(0));

        mockMvc.perform(MockMvcRequestBuilders.put("/api/admin/sensorstations/{id}", stationId)
                .with(SecurityMockMvcRequestPostProcessors.csrf())
                .contentType(MediaType.APPLICATION_JSON)
                .content(new ObjectMapper().writeValueAsString(payload)))
                .andExpect(MockMvcResultMatchers.status().isOk())
                .andExpect(MockMvcResultMatchers.jsonPath("$.name").value("Sensor-Updated"))
                .andExpect(MockMvcResultMatchers.jsonPath("$.status").value("ONLINE"));
    }

    @Test
    @WithMockUser(username = "admin", authorities = { "SYSTEM_ADMIN" })
    void updateSensorStationNotFound() throws Exception {
        Long stationId = 999L;
        SensorStationUpdateDTO payload = new SensorStationUpdateDTO("Sensor-Update", null);

        Mockito.when(sensorStationRepository.findById(stationId)).thenReturn(Optional.empty());

        mockMvc.perform(MockMvcRequestBuilders.put("/api/admin/sensorstations/{id}", stationId)
                .with(SecurityMockMvcRequestPostProcessors.csrf())
                .contentType(MediaType.APPLICATION_JSON)
                .content(new ObjectMapper().writeValueAsString(payload)))
                .andExpect(MockMvcResultMatchers.status().isNotFound());
    }

    @Test
    @WithMockUser(username = "admin", authorities = { "SYSTEM_ADMIN" })
    void deleteSensorStation() throws Exception {
        Long sensorStationId = 20L;

        SensorStation station = new SensorStation();
        station.setId(sensorStationId);

        Mockito.when(sensorStationRepository.findById(sensorStationId)).thenReturn(Optional.of(station));

        mockMvc.perform(MockMvcRequestBuilders.delete("/api/admin/sensorstations/{id}", sensorStationId)
                .with(SecurityMockMvcRequestPostProcessors.csrf()))
                .andExpect(MockMvcResultMatchers.status().isNoContent());

        Mockito.verify(sensorStationRepository).delete(station);
    }

    @Test
    @WithMockUser(username = "admin", authorities = { "SYSTEM_ADMIN" })
    void deleteSensorStationNotFound() throws Exception {
        Long sensorStationId = 999L;
        Mockito.when(sensorStationRepository.findById(sensorStationId)).thenReturn(Optional.empty());

        mockMvc.perform(MockMvcRequestBuilders.delete("/api/admin/sensorstations/{id}", sensorStationId)
                .with(SecurityMockMvcRequestPostProcessors.csrf()))
                .andExpect(MockMvcResultMatchers.status().isNotFound());
    }

    @Test
    @WithMockUser(username = "admin", authorities = { "SYSTEM_ADMIN" })
    void assignSensorStationToRaspberry() throws Exception {
        Long stationId = 10L;
        Long raspberryId = 3L;

        SensorStation station = new SensorStation();
        station.setId(stationId);
        station.setDeviceId("SS-RPI");
        station.setName("Sensor-Rpi");

        Mockito.when(sensorStationRepository.findById(stationId)).thenReturn(Optional.of(station));
        Mockito.when(raspberryRepository.findById(raspberryId)).thenReturn(Optional.of(new Raspberry()));
        Mockito.when(sensorStationRepository.save(ArgumentMatchers.any(SensorStation.class)))
                .thenAnswer(invocation -> invocation.getArgument(0));

        mockMvc.perform(MockMvcRequestBuilders.post("/api/admin/sensorstations/{id}/assign", stationId)
                .with(SecurityMockMvcRequestPostProcessors.csrf())
                .contentType(MediaType.APPLICATION_JSON)
                .content(new ObjectMapper().writeValueAsString(new AssignmentDTO(null, raspberryId))))
                .andExpect(MockMvcResultMatchers.status().isOk())
                .andExpect(MockMvcResultMatchers.jsonPath("$.raspberryId").value(raspberryId));
    }

    @Test
    @WithMockUser(username = "admin", authorities = { "SYSTEM_ADMIN" })
    void assignSensorStationClearRaspberry() throws Exception {
        Long stationId = 10L;

        SensorStation station = new SensorStation();
        station.setId(stationId);
        station.setDeviceId("SS-RPI");
        station.setRaspberryId(3L);

        Mockito.when(sensorStationRepository.findById(stationId)).thenReturn(Optional.of(station));
        Mockito.when(sensorStationRepository.save(ArgumentMatchers.any(SensorStation.class)))
                .thenAnswer(invocation -> invocation.getArgument(0));

        mockMvc.perform(MockMvcRequestBuilders.post("/api/admin/sensorstations/{id}/assign", stationId)
                .with(SecurityMockMvcRequestPostProcessors.csrf())
                .contentType(MediaType.APPLICATION_JSON)
                .content(new ObjectMapper().writeValueAsString(new AssignmentDTO(null, null))))
                .andExpect(MockMvcResultMatchers.status().isOk())
                .andExpect(MockMvcResultMatchers.jsonPath("$.raspberryId").doesNotExist());
    }

    @Test
    @WithMockUser(username = "admin", authorities = { "SYSTEM_ADMIN" })
    void assignSensorStationToRaspberryNotFound() throws Exception {
        Long stationId = 10L;
        Long invalidRaspberryId = 999L;

        SensorStation station = new SensorStation();
        station.setId(stationId);

        Mockito.when(sensorStationRepository.findById(stationId)).thenReturn(Optional.of(station));
        Mockito.when(raspberryRepository.findById(invalidRaspberryId)).thenReturn(Optional.empty());

        mockMvc.perform(MockMvcRequestBuilders.post("/api/admin/sensorstations/{id}/assign", stationId)
                .with(SecurityMockMvcRequestPostProcessors.csrf())
                .contentType(MediaType.APPLICATION_JSON)
                .content(new ObjectMapper().writeValueAsString(new AssignmentDTO(null, invalidRaspberryId))))
                .andExpect(MockMvcResultMatchers.status().isNotFound());
    }

    @Test
    @WithMockUser(username = "admin", authorities = { "SYSTEM_ADMIN" })
    void assignSensorStationSensorStationNotFound() throws Exception {
        Long invalidStationId = 999L;

        Mockito.when(sensorStationRepository.findById(invalidStationId)).thenReturn(Optional.empty());

        mockMvc.perform(MockMvcRequestBuilders.post("/api/admin/sensorstations/{id}/assign", invalidStationId)
                .with(SecurityMockMvcRequestPostProcessors.csrf())
                .contentType(MediaType.APPLICATION_JSON)
                .content(new ObjectMapper().writeValueAsString(new AssignmentDTO(null, 1L))))
                .andExpect(MockMvcResultMatchers.status().isNotFound());
    }

    @Test
    @WithMockUser(username = "admin", authorities = { "SYSTEM_ADMIN" })
    void assignSensorStationRoom() throws Exception {
        Long stationId = 15L;
        Long roomId = 6L;

        SensorStation station = new SensorStation();
        station.setId(stationId);
        station.setDeviceId("SS-ROOM");
        station.setName("Sensor-Room");

        Mockito.when(sensorStationRepository.findById(stationId)).thenReturn(Optional.of(station));
        Mockito.when(roomRepository.findById(roomId)).thenReturn(Optional.of(new Room()));
        Mockito.when(sensorStationRepository.save(ArgumentMatchers.any(SensorStation.class)))
                .thenAnswer(invocation -> invocation.getArgument(0));

        mockMvc.perform(MockMvcRequestBuilders.put("/api/admin/sensorstations/{id}/room", stationId)
                .with(SecurityMockMvcRequestPostProcessors.csrf())
                .contentType(MediaType.APPLICATION_JSON)
                .content(new ObjectMapper().writeValueAsString(new AssignmentDTO(roomId, null))))
                .andExpect(MockMvcResultMatchers.status().isOk())
                .andExpect(MockMvcResultMatchers.jsonPath("$.roomId").value(roomId));
    }

    @Test
    @WithMockUser(username = "admin", authorities = { "SYSTEM_ADMIN" })
    void assignSensorStationClearRoom() throws Exception {
        Long stationId = 15L;

        SensorStation station = new SensorStation();
        station.setId(stationId);
        station.setDeviceId("SS-ROOM");
        station.setRoomId(6L);

        Mockito.when(sensorStationRepository.findById(stationId)).thenReturn(Optional.of(station));
        Mockito.when(sensorStationRepository.save(ArgumentMatchers.any(SensorStation.class)))
                .thenAnswer(invocation -> invocation.getArgument(0));

        mockMvc.perform(MockMvcRequestBuilders.put("/api/admin/sensorstations/{id}/room", stationId)
                .with(SecurityMockMvcRequestPostProcessors.csrf())
                .contentType(MediaType.APPLICATION_JSON)
                .content(new ObjectMapper().writeValueAsString(new AssignmentDTO(null, null))))
                .andExpect(MockMvcResultMatchers.status().isOk())
                .andExpect(MockMvcResultMatchers.jsonPath("$.roomId").doesNotExist());
    }

    @Test
    @WithMockUser(username = "admin", authorities = { "SYSTEM_ADMIN" })
    void assignSensorStationRoomNotFound() throws Exception {
        Long stationId = 15L;
        Long invalidRoomId = 999L;

        SensorStation station = new SensorStation();
        station.setId(stationId);

        Mockito.when(sensorStationRepository.findById(stationId)).thenReturn(Optional.of(station));
        Mockito.when(roomRepository.findById(invalidRoomId)).thenReturn(Optional.empty());

        mockMvc.perform(MockMvcRequestBuilders.put("/api/admin/sensorstations/{id}/room", stationId)
                .with(SecurityMockMvcRequestPostProcessors.csrf())
                .contentType(MediaType.APPLICATION_JSON)
                .content(new ObjectMapper().writeValueAsString(new AssignmentDTO(invalidRoomId, null))))
                .andExpect(MockMvcResultMatchers.status().isNotFound());
    }

    @Test
    @WithMockUser(username = "admin", authorities = { "SYSTEM_ADMIN" })
    void assignSensorStationRoomSensorStationNotFound() throws Exception {
        Long invalidStationId = 999L;

        Mockito.when(sensorStationRepository.findById(invalidStationId)).thenReturn(Optional.empty());

        mockMvc.perform(MockMvcRequestBuilders.put("/api/admin/sensorstations/{id}/room", invalidStationId)
                .with(SecurityMockMvcRequestPostProcessors.csrf())
                .contentType(MediaType.APPLICATION_JSON)
                .content(new ObjectMapper().writeValueAsString(new AssignmentDTO(1L, null))))
                .andExpect(MockMvcResultMatchers.status().isNotFound());
    }
}
