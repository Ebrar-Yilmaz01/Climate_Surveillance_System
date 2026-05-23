package at.qe.skeleton.tests.controllers;

import at.qe.skeleton.configs.JwtAuthenticationFilter;
import at.qe.skeleton.configs.JwtConfig;
import at.qe.skeleton.configs.JwtTokenProvider;
import at.qe.skeleton.configs.TokenAuthenticationFilter;
import at.qe.skeleton.controllers.DeviceAdminController;
import at.qe.skeleton.dtos.AssignmentDTO;
import at.qe.skeleton.dtos.RaspberryCreateDTO;
import at.qe.skeleton.dtos.SensorStationCreateDTO;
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
    @WithMockUser(username = "admin", authorities = {"SYSTEM_ADMIN"})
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
    @WithMockUser(username = "admin", authorities = {"SYSTEM_ADMIN"})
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
    @WithMockUser(username = "admin", authorities = {"SYSTEM_ADMIN"})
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
        Mockito.when(raspberryRepository.save(ArgumentMatchers.any(Raspberry.class))).thenAnswer(invocation -> invocation.getArgument(0));

        mockMvc.perform(MockMvcRequestBuilders.put("/api/admin/raspberries/{id}/room", raspberryId)
                .with(SecurityMockMvcRequestPostProcessors.csrf())
                .contentType(MediaType.APPLICATION_JSON)
                .content(new ObjectMapper().writeValueAsString(new AssignmentDTO(roomId, null))))
            .andExpect(MockMvcResultMatchers.status().isOk())
            .andExpect(MockMvcResultMatchers.jsonPath("$.roomId").value(roomId));
    }

    @Test
    @WithMockUser(username = "admin", authorities = {"SYSTEM_ADMIN"})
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
    @WithMockUser(username = "admin", authorities = {"SYSTEM_ADMIN"})
    void deleteSensorStation() throws Exception {
        Long sensorStationId = 20L;

        SensorStation station = new SensorStation();
        station.setId(sensorStationId);

        Mockito.when(sensorStationRepository.findById(sensorStationId)).thenReturn(Optional.of(station));

        mockMvc.perform(MockMvcRequestBuilders.delete("/api/admin/sensorstations/{id}", sensorStationId)
                .with(SecurityMockMvcRequestPostProcessors.csrf()))
            .andExpect(MockMvcResultMatchers.status().isNoContent());
    }
}

