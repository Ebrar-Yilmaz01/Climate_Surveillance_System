package at.qe.skeleton.tests.controllers;

import at.qe.skeleton.configs.JwtAuthenticationFilter;
import at.qe.skeleton.configs.JwtConfig;
import at.qe.skeleton.configs.JwtTokenProvider;
import at.qe.skeleton.configs.TokenAuthenticationFilter;
import at.qe.skeleton.controllers.RaspberryPushController;
import at.qe.skeleton.dtos.RaspberryHintDTO;
import at.qe.skeleton.dtos.RaspberryHintPushDTO;
import at.qe.skeleton.dtos.RaspberryNotifyRequestDTO;
import at.qe.skeleton.services.RaspberryNotifyService;
import at.qe.skeleton.services.UserxService;
import com.fasterxml.jackson.databind.ObjectMapper;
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

/**
 * MVC tests for {@link RaspberryPushController}.
 */
@WebMvcTest(RaspberryPushController.class)
@AutoConfigureMockMvc(addFilters = false)
class RaspberryPushControllerTest {

    @Autowired
    private MockMvc mockMvc;

    @MockitoBean
    private RaspberryNotifyService raspberryNotifyService;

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

    @Test
    void notifyThresholds() throws Exception {
        RaspberryNotifyRequestDTO payload = new RaspberryNotifyRequestDTO("http://raspberry.local");

        mockMvc.perform(MockMvcRequestBuilders.post("/api/raspberry/notify/thresholds")
                .contentType(MediaType.APPLICATION_JSON)
                .content(new ObjectMapper().writeValueAsString(payload)))
            .andExpect(MockMvcResultMatchers.status().isAccepted());

        Mockito.verify(raspberryNotifyService).notifyThresholds("http://raspberry.local");
    }

    @Test
    void notifyOccupancy() throws Exception {
        RaspberryNotifyRequestDTO payload = new RaspberryNotifyRequestDTO("http://raspberry.local");

        mockMvc.perform(MockMvcRequestBuilders.post("/api/raspberry/notify/occupancy")
                .contentType(MediaType.APPLICATION_JSON)
                .content(new ObjectMapper().writeValueAsString(payload)))
            .andExpect(MockMvcResultMatchers.status().isAccepted());

        Mockito.verify(raspberryNotifyService).notifyOccupancy("http://raspberry.local");
    }

    @Test
    void notifySensorStations() throws Exception {
        RaspberryNotifyRequestDTO payload = new RaspberryNotifyRequestDTO("http://raspberry.local");

        mockMvc.perform(MockMvcRequestBuilders.post("/api/raspberry/notify/sensor-stations")
                .contentType(MediaType.APPLICATION_JSON)
                .content(new ObjectMapper().writeValueAsString(payload)))
            .andExpect(MockMvcResultMatchers.status().isAccepted());

        Mockito.verify(raspberryNotifyService).notifySensorStations("http://raspberry.local");
    }

    @Test
    void notifyConfig() throws Exception {
        RaspberryNotifyRequestDTO payload = new RaspberryNotifyRequestDTO("http://raspberry.local");

        mockMvc.perform(MockMvcRequestBuilders.post("/api/raspberry/notify/config")
                .contentType(MediaType.APPLICATION_JSON)
                .content(new ObjectMapper().writeValueAsString(payload)))
            .andExpect(MockMvcResultMatchers.status().isAccepted());

        Mockito.verify(raspberryNotifyService).notifyConfig("http://raspberry.local");
    }

    @Test
    void notifyFull() throws Exception {
        RaspberryNotifyRequestDTO payload = new RaspberryNotifyRequestDTO("http://raspberry.local");

        mockMvc.perform(MockMvcRequestBuilders.post("/api/raspberry/notify/full")
                .contentType(MediaType.APPLICATION_JSON)
                .content(new ObjectMapper().writeValueAsString(payload)))
            .andExpect(MockMvcResultMatchers.status().isAccepted());

        Mockito.verify(raspberryNotifyService).notifyFull("http://raspberry.local");
    }

    @Test
    void notifyHint() throws Exception {
        RaspberryHintDTO hint = new RaspberryHintDTO("S1", "R1", "HINT", "Check sensor", "WARN", "2026-05-25T10:00:00Z");
        RaspberryHintPushDTO payload = new RaspberryHintPushDTO("http://raspberry.local", hint);

        mockMvc.perform(MockMvcRequestBuilders.post("/api/raspberry/notify/hint")
                .contentType(MediaType.APPLICATION_JSON)
                .content(new ObjectMapper().writeValueAsString(payload)))
            .andExpect(MockMvcResultMatchers.status().isAccepted());

        Mockito.verify(raspberryNotifyService).notifyHint("http://raspberry.local", hint);
    }
}

