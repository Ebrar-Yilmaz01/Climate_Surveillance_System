package at.qe.skeleton.tests.controllers;

import at.qe.skeleton.configs.JwtAuthenticationFilter;
import at.qe.skeleton.configs.JwtConfig;
import at.qe.skeleton.configs.JwtTokenProvider;
import at.qe.skeleton.configs.TokenAuthenticationFilter;
import at.qe.skeleton.controllers.ClimateConfigController;
import at.qe.skeleton.dtos.ThresholdConfigDTO;
import at.qe.skeleton.dtos.TipCreateDTO;
import at.qe.skeleton.dtos.TipDTO;
import at.qe.skeleton.model.MeasurementType;
import at.qe.skeleton.model.TipCondition;
import at.qe.skeleton.services.ClimateConfigService;
import at.qe.skeleton.services.UserxService;
import com.fasterxml.jackson.databind.ObjectMapper;
import org.junit.jupiter.api.Test;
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

/**
 * MVC tests for {@link ClimateConfigController}.
 */
@WebMvcTest(ClimateConfigController.class)
@AutoConfigureMockMvc(addFilters = false)
class ClimateConfigControllerTest {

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
    private ClimateConfigService climateConfigService;

    @Test
    @WithMockUser(username = "building", authorities = {"BUILDING_ADMIN"})
    void getThresholds() throws Exception {
        ThresholdConfigDTO thresholdConfigDTO = new ThresholdConfigDTO(3L, 25.0, 19.0, 60.0, 30.0, 1200, 400);
        Mockito.when(climateConfigService.getThresholds(3L)).thenReturn(thresholdConfigDTO);

        mockMvc.perform(MockMvcRequestBuilders.get("/api/building/rooms/3/thresholds"))
            .andExpect(MockMvcResultMatchers.status().isOk())
            .andExpect(MockMvcResultMatchers.jsonPath("$.roomId").value(3L))
            .andExpect(MockMvcResultMatchers.jsonPath("$.temperatureMax").value(25.0));
    }

    @Test
    @WithMockUser(username = "building", authorities = {"BUILDING_ADMIN"})
    void createTip() throws Exception {
        TipCreateDTO payload = new TipCreateDTO(MeasurementType.TEMPERATURE, TipCondition.TOO_HIGH,
            "Open windows for better cooling.");
        TipDTO created = new TipDTO(5L, MeasurementType.TEMPERATURE, TipCondition.TOO_HIGH,
            "Open windows for better cooling.");

        Mockito.when(climateConfigService.createTip(payload)).thenReturn(created);

        mockMvc.perform(MockMvcRequestBuilders.post("/api/building/tips")
                .with(SecurityMockMvcRequestPostProcessors.csrf())
                .contentType(MediaType.APPLICATION_JSON)
                .content(new ObjectMapper().writeValueAsString(payload)))
            .andExpect(MockMvcResultMatchers.status().isCreated())
            .andExpect(MockMvcResultMatchers.jsonPath("$.id").value(5L))
            .andExpect(MockMvcResultMatchers.jsonPath("$.condition").value("TOO_HIGH"));
    }

    @Test
    @WithMockUser(username = "building", authorities = {"BUILDING_ADMIN"})
    void getTips() throws Exception {
        List<TipDTO> tipDTOs = List.of(new TipDTO(1L, MeasurementType.HUMIDITY, TipCondition.TOO_LOW, "Use a humidifier."));
        Mockito.when(climateConfigService.getTips()).thenReturn(tipDTOs);

        mockMvc.perform(MockMvcRequestBuilders.get("/api/building/tips"))
            .andExpect(MockMvcResultMatchers.status().isOk())
            .andExpect(MockMvcResultMatchers.jsonPath("$[0].measurementType").value("HUMIDITY"));
    }
}

