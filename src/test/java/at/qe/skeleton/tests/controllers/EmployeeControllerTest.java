package at.qe.skeleton.tests.controllers;

import at.qe.skeleton.configs.JwtAuthenticationFilter;
import at.qe.skeleton.configs.JwtConfig;
import at.qe.skeleton.configs.JwtTokenProvider;
import at.qe.skeleton.configs.TokenAuthenticationFilter;
import at.qe.skeleton.controllers.EmployeeController;
import at.qe.skeleton.model.Alert;
import at.qe.skeleton.model.ClimateDataPoint;
import at.qe.skeleton.model.Room;
import at.qe.skeleton.model.RoomType;
import at.qe.skeleton.model.Userx;
import at.qe.skeleton.repositories.AlertRepository;
import at.qe.skeleton.repositories.ClimateDataPointRepository;
import at.qe.skeleton.repositories.RoomRepository;
import at.qe.skeleton.services.AuthenticatedUserService;
import at.qe.skeleton.services.OccupancyService;
import at.qe.skeleton.services.UserxService;
import org.junit.jupiter.api.Test;
import org.mockito.Mockito;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.autoconfigure.web.servlet.AutoConfigureMockMvc;
import org.springframework.boot.test.autoconfigure.web.servlet.WebMvcTest;
import org.springframework.security.test.context.support.WithMockUser;
import org.springframework.test.context.bean.override.mockito.MockitoBean;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.test.web.servlet.request.MockMvcRequestBuilders;
import org.springframework.test.web.servlet.result.MockMvcResultMatchers;

import java.time.LocalDateTime;
import java.util.List;
import java.util.Optional;

/**
 * MVC tests for {@link EmployeeController}.
 * Tests cover climate data retrieval, climate history aggregation, common
 * areas, and alert management,
 * with proper privacy mode validation, granularity handling, and error cases.
 */
@WebMvcTest(EmployeeController.class)
@AutoConfigureMockMvc(addFilters = false)
class EmployeeControllerTest {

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
    private AuthenticatedUserService authenticatedUserService;

    @MockitoBean
    private OccupancyService occupancyService;

    @MockitoBean
    private RoomRepository roomRepository;

    @MockitoBean
    private ClimateDataPointRepository climateDataPointRepository;

    @MockitoBean
    private AlertRepository alertRepository;

    // ============ OFFICE CLIMATE TESTS ============

    @Test
    @WithMockUser(username = "employee", authorities = { "EMPLOYEE" })
    void getOwnOfficeClimateReturnsLatestValue() throws Exception {
        Userx user = createUser(7L, 3L, 11L);
        Room office = createRoom(11L, 3L, RoomType.OFFICE, "Office 11");
        ClimateDataPoint latest = createDataPoint(11L, LocalDateTime.of(2026, 4, 16, 8, 0), 22.5, 45.0, 700, false);

        Mockito.when(authenticatedUserService.getAuthenticatedUser()).thenReturn(user);
        Mockito.when(roomRepository.findById(11L)).thenReturn(Optional.of(office));
        Mockito.when(occupancyService.isPrivacyActive(11L)).thenReturn(false);
        Mockito.when(climateDataPointRepository.findTopByRoomIdOrderByTimestampDesc(11L))
                .thenReturn(Optional.of(latest));

        mockMvc.perform(MockMvcRequestBuilders.get("/api/user/office/climate"))
                .andExpect(MockMvcResultMatchers.status().isOk())
                .andExpect(MockMvcResultMatchers.jsonPath("$.roomId").value(11L))
                .andExpect(MockMvcResultMatchers.jsonPath("$.roomName").value("Office 11"))
                .andExpect(MockMvcResultMatchers.jsonPath("$.temperature").value(22.5))
                .andExpect(MockMvcResultMatchers.jsonPath("$.humidity").value(45.0))
                .andExpect(MockMvcResultMatchers.jsonPath("$.airQuality").value(700));
    }

    @Test
    @WithMockUser(username = "employee", authorities = { "EMPLOYEE" })
    void getOwnOfficeClimateReturns422WhenPrivacyModeActive() throws Exception {
        Userx user = createUser(7L, 3L, 11L);
        Room office = createRoom(11L, 3L, RoomType.OFFICE, "Office 11");

        Mockito.when(authenticatedUserService.getAuthenticatedUser()).thenReturn(user);
        Mockito.when(roomRepository.findById(11L)).thenReturn(Optional.of(office));
        Mockito.when(occupancyService.isPrivacyActive(11L)).thenReturn(true);

        mockMvc.perform(MockMvcRequestBuilders.get("/api/user/office/climate"))
                .andExpect(MockMvcResultMatchers.status().isUnprocessableEntity());
    }

    @Test
    @WithMockUser(username = "employee", authorities = { "EMPLOYEE" })
    void getOwnOfficeClimateReturns401WhenUserNotAuthenticated() throws Exception {
        Mockito.when(authenticatedUserService.getAuthenticatedUser()).thenReturn(null);

        mockMvc.perform(MockMvcRequestBuilders.get("/api/user/office/climate"))
                .andExpect(MockMvcResultMatchers.status().isUnauthorized());
    }

    @Test
    @WithMockUser(username = "employee", authorities = { "EMPLOYEE" })
    void getOwnOfficeClimateReturns404WhenUserHasNoRoomAssigned() throws Exception {
        Userx user = createUser(7L, 3L, null);

        Mockito.when(authenticatedUserService.getAuthenticatedUser()).thenReturn(user);

        mockMvc.perform(MockMvcRequestBuilders.get("/api/user/office/climate"))
                .andExpect(MockMvcResultMatchers.status().isNotFound());
    }

    @Test
    @WithMockUser(username = "employee", authorities = { "EMPLOYEE" })
    void getOwnOfficeClimateReturns404WhenRoomNotFound() throws Exception {
        Userx user = createUser(7L, 3L, 99L);

        Mockito.when(authenticatedUserService.getAuthenticatedUser()).thenReturn(user);
        Mockito.when(roomRepository.findById(99L)).thenReturn(Optional.empty());

        mockMvc.perform(MockMvcRequestBuilders.get("/api/user/office/climate"))
                .andExpect(MockMvcResultMatchers.status().isNotFound());
    }

    @Test
    @WithMockUser(username = "employee", authorities = { "EMPLOYEE" })
    void getOwnOfficeClimateReturns404WhenRoomIsNotOffice() throws Exception {
        Userx user = createUser(7L, 3L, 21L);
        Room commonRoom = createRoom(21L, 3L, RoomType.COMMON, "Common Area");

        Mockito.when(authenticatedUserService.getAuthenticatedUser()).thenReturn(user);
        Mockito.when(roomRepository.findById(21L)).thenReturn(Optional.of(commonRoom));

        mockMvc.perform(MockMvcRequestBuilders.get("/api/user/office/climate"))
                .andExpect(MockMvcResultMatchers.status().isNotFound());
    }

    @Test
    @WithMockUser(username = "employee", authorities = { "EMPLOYEE" })
    void getOwnOfficeClimateReturns404WhenNoClimateDataFound() throws Exception {
        Userx user = createUser(7L, 3L, 11L);
        Room office = createRoom(11L, 3L, RoomType.OFFICE, "Office 11");

        Mockito.when(authenticatedUserService.getAuthenticatedUser()).thenReturn(user);
        Mockito.when(roomRepository.findById(11L)).thenReturn(Optional.of(office));
        Mockito.when(occupancyService.isPrivacyActive(11L)).thenReturn(false);
        Mockito.when(climateDataPointRepository.findTopByRoomIdOrderByTimestampDesc(11L)).thenReturn(Optional.empty());

        mockMvc.perform(MockMvcRequestBuilders.get("/api/user/office/climate"))
                .andExpect(MockMvcResultMatchers.status().isNotFound());
    }

    // ============ OFFICE HISTORY TESTS ============

    @Test
    @WithMockUser(username = "employee", authorities = { "EMPLOYEE" })
    void getOwnOfficeHistoryReturnsRawGranularity() throws Exception {
        Userx user = createUser(7L, 3L, 11L);
        Room office = createRoom(11L, 3L, RoomType.OFFICE, "Office 11");

        ClimateDataPoint point1 = createDataPoint(11L, LocalDateTime.of(2026, 4, 16, 8, 0), 22.5, 45.0, 700, false);
        ClimateDataPoint point2 = createDataPoint(11L, LocalDateTime.of(2026, 4, 16, 9, 0), 23.0, 46.0, 710, false);

        Mockito.when(authenticatedUserService.getAuthenticatedUser()).thenReturn(user);
        Mockito.when(roomRepository.findById(11L)).thenReturn(Optional.of(office));
        Mockito.when(occupancyService.isPrivacyActive(11L)).thenReturn(false);
        Mockito.when(climateDataPointRepository.findByRoomIdAndTimestampBetweenOrderByTimestampAsc(
                11L, LocalDateTime.of(2026, 4, 16, 8, 0), LocalDateTime.of(2026, 4, 16, 10, 0)))
                .thenReturn(List.of(point1, point2));

        mockMvc.perform(MockMvcRequestBuilders.get("/api/user/office/history")
                .param("from", "2026-04-16T08:00:00")
                .param("to", "2026-04-16T10:00:00")
                .param("granularity", "raw"))
                .andExpect(MockMvcResultMatchers.status().isOk())
                .andExpect(MockMvcResultMatchers.jsonPath("$.roomId").value(11L))
                .andExpect(MockMvcResultMatchers.jsonPath("$.granularity").value("RAW"))
                .andExpect(MockMvcResultMatchers.jsonPath("$.points.length()").value(2));
    }

    @Test
    @WithMockUser(username = "employee", authorities = { "EMPLOYEE" })
    void getOwnOfficeHistoryReturnsHourlyGranularity() throws Exception {
        Userx user = createUser(7L, 3L, 11L);
        Room office = createRoom(11L, 3L, RoomType.OFFICE, "Office 11");

        ClimateDataPoint point1 = createDataPoint(11L, LocalDateTime.of(2026, 4, 16, 8, 15), 22.5, 45.0, 700, false);
        ClimateDataPoint point2 = createDataPoint(11L, LocalDateTime.of(2026, 4, 16, 8, 45), 22.8, 45.5, 705, false);

        Mockito.when(authenticatedUserService.getAuthenticatedUser()).thenReturn(user);
        Mockito.when(roomRepository.findById(11L)).thenReturn(Optional.of(office));
        Mockito.when(occupancyService.isPrivacyActive(11L)).thenReturn(false);
        Mockito.when(climateDataPointRepository.findByRoomIdAndTimestampBetweenOrderByTimestampAsc(
                11L, LocalDateTime.of(2026, 4, 16, 8, 0), LocalDateTime.of(2026, 4, 16, 10, 0)))
                .thenReturn(List.of(point1, point2));

        mockMvc.perform(MockMvcRequestBuilders.get("/api/user/office/history")
                .param("from", "2026-04-16T08:00:00")
                .param("to", "2026-04-16T10:00:00")
                .param("granularity", "hourly"))
                .andExpect(MockMvcResultMatchers.status().isOk())
                .andExpect(MockMvcResultMatchers.jsonPath("$.granularity").value("HOURLY"))
                .andExpect(MockMvcResultMatchers.jsonPath("$.points.length()").value(1));
    }

    @Test
    @WithMockUser(username = "employee", authorities = { "EMPLOYEE" })
    void getOwnOfficeHistoryReturnsDailyGranularity() throws Exception {
        Userx user = createUser(7L, 3L, 11L);
        Room office = createRoom(11L, 3L, RoomType.OFFICE, "Office 11");

        ClimateDataPoint point1 = createDataPoint(11L, LocalDateTime.of(2026, 4, 16, 8, 0), 22.5, 45.0, 700, false);
        ClimateDataPoint point2 = createDataPoint(11L, LocalDateTime.of(2026, 4, 17, 9, 0), 23.0, 46.0, 710, false);

        Mockito.when(authenticatedUserService.getAuthenticatedUser()).thenReturn(user);
        Mockito.when(roomRepository.findById(11L)).thenReturn(Optional.of(office));
        Mockito.when(occupancyService.isPrivacyActive(11L)).thenReturn(false);
        Mockito.when(climateDataPointRepository.findByRoomIdAndTimestampBetweenOrderByTimestampAsc(
                11L, LocalDateTime.of(2026, 4, 16, 0, 0), LocalDateTime.of(2026, 4, 17, 23, 59, 59)))
                .thenReturn(List.of(point1, point2));

        mockMvc.perform(MockMvcRequestBuilders.get("/api/user/office/history")
                .param("from", "2026-04-16T00:00:00")
                .param("to", "2026-04-17T23:59:59")
                .param("granularity", "daily"))
                .andExpect(MockMvcResultMatchers.status().isOk())
                .andExpect(MockMvcResultMatchers.jsonPath("$.granularity").value("DAILY"))
                .andExpect(MockMvcResultMatchers.jsonPath("$.points.length()").value(2));
    }

    @Test
    @WithMockUser(username = "employee", authorities = { "EMPLOYEE" })
    void getOwnOfficeHistoryReturnsDefaultRawGranularity() throws Exception {
        Userx user = createUser(7L, 3L, 11L);
        Room office = createRoom(11L, 3L, RoomType.OFFICE, "Office 11");

        ClimateDataPoint point1 = createDataPoint(11L, LocalDateTime.of(2026, 4, 16, 8, 0), 22.5, 45.0, 700, false);

        Mockito.when(authenticatedUserService.getAuthenticatedUser()).thenReturn(user);
        Mockito.when(roomRepository.findById(11L)).thenReturn(Optional.of(office));
        Mockito.when(occupancyService.isPrivacyActive(11L)).thenReturn(false);
        Mockito.when(climateDataPointRepository.findByRoomIdAndTimestampBetweenOrderByTimestampAsc(
                11L, LocalDateTime.of(2026, 4, 16, 8, 0), LocalDateTime.of(2026, 4, 16, 10, 0)))
                .thenReturn(List.of(point1));

        mockMvc.perform(MockMvcRequestBuilders.get("/api/user/office/history")
                .param("from", "2026-04-16T08:00:00")
                .param("to", "2026-04-16T10:00:00"))
                .andExpect(MockMvcResultMatchers.status().isOk())
                .andExpect(MockMvcResultMatchers.jsonPath("$.granularity").value("RAW"));
    }

    @Test
    @WithMockUser(username = "employee", authorities = { "EMPLOYEE" })
    void getOwnOfficeHistoryReturns400WhenFromAfterTo() throws Exception {
        mockMvc.perform(MockMvcRequestBuilders.get("/api/user/office/history")
                .param("from", "2026-04-16T12:00:00")
                .param("to", "2026-04-16T08:00:00"))
                .andExpect(MockMvcResultMatchers.status().isBadRequest());
    }

    @Test
    @WithMockUser(username = "employee", authorities = { "EMPLOYEE" })
    void getOwnOfficeHistoryReturns400WhenInvalidGranularity() throws Exception {
        Userx user = createUser(7L, 3L, 11L);
        Room office = createRoom(11L, 3L, RoomType.OFFICE, "Office 11");

        Mockito.when(authenticatedUserService.getAuthenticatedUser()).thenReturn(user);
        Mockito.when(roomRepository.findById(11L)).thenReturn(Optional.of(office));
        Mockito.when(occupancyService.isPrivacyActive(11L)).thenReturn(false);

        mockMvc.perform(MockMvcRequestBuilders.get("/api/user/office/history")
                .param("from", "2026-04-16T08:00:00")
                .param("to", "2026-04-16T10:00:00")
                .param("granularity", "invalid"))
                .andExpect(MockMvcResultMatchers.status().isBadRequest());
    }

    @Test
    @WithMockUser(username = "employee", authorities = { "EMPLOYEE" })
    void getOwnOfficeHistoryReturns422WhenPrivacyModeActive() throws Exception {
        Userx user = createUser(7L, 3L, 11L);
        Room office = createRoom(11L, 3L, RoomType.OFFICE, "Office 11");

        Mockito.when(authenticatedUserService.getAuthenticatedUser()).thenReturn(user);
        Mockito.when(roomRepository.findById(11L)).thenReturn(Optional.of(office));
        Mockito.when(occupancyService.isPrivacyActive(11L)).thenReturn(true);

        mockMvc.perform(MockMvcRequestBuilders.get("/api/user/office/history")
                .param("from", "2026-04-16T08:00:00")
                .param("to", "2026-04-16T12:00:00")
                .param("granularity", "hourly"))
                .andExpect(MockMvcResultMatchers.status().isUnprocessableEntity());
    }

    @Test
    @WithMockUser(username = "employee", authorities = { "EMPLOYEE" })
    void getOwnOfficeHistoryReturns404WhenUserNotAuthenticated() throws Exception {
        Mockito.when(authenticatedUserService.getAuthenticatedUser()).thenReturn(null);

        mockMvc.perform(MockMvcRequestBuilders.get("/api/user/office/history")
                .param("from", "2026-04-16T08:00:00")
                .param("to", "2026-04-16T10:00:00"))
                .andExpect(MockMvcResultMatchers.status().isUnauthorized());
    }

    // ============ COMMON AREAS TESTS ============

    @Test
    @WithMockUser(username = "employee", authorities = { "EMPLOYEE" })
    void getDepartmentCommonAreasClimateReturnsDepartmentCommonAreas() throws Exception {
        Userx user = createUser(7L, 3L, 11L);
        Room commonA = createRoom(21L, 3L, RoomType.COMMON, "Common A");
        Room commonB = createRoom(22L, 3L, RoomType.COMMON, "Common B");

        ClimateDataPoint pointA = createDataPoint(21L, LocalDateTime.of(2026, 4, 16, 9, 0), 21.0, 40.0, 500, false);
        ClimateDataPoint pointB = createDataPoint(22L, LocalDateTime.of(2026, 4, 16, 9, 30), 23.0, 43.0, 550, false);

        Mockito.when(authenticatedUserService.getAuthenticatedUser()).thenReturn(user);
        Mockito.when(roomRepository.findByDepartmentIdAndRoomType(3L, RoomType.COMMON))
                .thenReturn(List.of(commonA, commonB));
        Mockito.when(climateDataPointRepository.findTopByRoomIdOrderByTimestampDesc(21L))
                .thenReturn(Optional.of(pointA));
        Mockito.when(climateDataPointRepository.findTopByRoomIdOrderByTimestampDesc(22L))
                .thenReturn(Optional.of(pointB));

        mockMvc.perform(MockMvcRequestBuilders.get("/api/user/common-areas"))
                .andExpect(MockMvcResultMatchers.status().isOk())
                .andExpect(MockMvcResultMatchers.jsonPath("$.length()").value(2))
                .andExpect(MockMvcResultMatchers.jsonPath("$[0].roomId").value(21L))
                .andExpect(MockMvcResultMatchers.jsonPath("$[0].roomName").value("Common A"))
                .andExpect(MockMvcResultMatchers.jsonPath("$[1].roomId").value(22L));
    }

    @Test
    @WithMockUser(username = "employee", authorities = { "EMPLOYEE" })
    void getDepartmentCommonAreasClimateReturnsEmptyList() throws Exception {
        Userx user = createUser(7L, 3L, 11L);

        Mockito.when(authenticatedUserService.getAuthenticatedUser()).thenReturn(user);
        Mockito.when(roomRepository.findByDepartmentIdAndRoomType(3L, RoomType.COMMON)).thenReturn(List.of());

        mockMvc.perform(MockMvcRequestBuilders.get("/api/user/common-areas"))
                .andExpect(MockMvcResultMatchers.status().isOk())
                .andExpect(MockMvcResultMatchers.jsonPath("$").isArray())
                .andExpect(MockMvcResultMatchers.jsonPath("$.length()").value(0));
    }

    @Test
    @WithMockUser(username = "employee", authorities = { "EMPLOYEE" })
    void getDepartmentCommonAreasClimateFiltersOutAreasWithoutData() throws Exception {
        Userx user = createUser(7L, 3L, 11L);
        Room commonA = createRoom(21L, 3L, RoomType.COMMON, "Common A");
        Room commonB = createRoom(22L, 3L, RoomType.COMMON, "Common B");

        ClimateDataPoint pointA = createDataPoint(21L, LocalDateTime.of(2026, 4, 16, 9, 0), 21.0, 40.0, 500, false);

        Mockito.when(authenticatedUserService.getAuthenticatedUser()).thenReturn(user);
        Mockito.when(roomRepository.findByDepartmentIdAndRoomType(3L, RoomType.COMMON))
                .thenReturn(List.of(commonA, commonB));
        Mockito.when(climateDataPointRepository.findTopByRoomIdOrderByTimestampDesc(21L))
                .thenReturn(Optional.of(pointA));
        Mockito.when(climateDataPointRepository.findTopByRoomIdOrderByTimestampDesc(22L)).thenReturn(Optional.empty());

        mockMvc.perform(MockMvcRequestBuilders.get("/api/user/common-areas"))
                .andExpect(MockMvcResultMatchers.status().isOk())
                .andExpect(MockMvcResultMatchers.jsonPath("$.length()").value(1))
                .andExpect(MockMvcResultMatchers.jsonPath("$[0].roomId").value(21L));
    }

    @Test
    @WithMockUser(username = "employee", authorities = { "EMPLOYEE" })
    void getDepartmentCommonAreasClimateReturns404WhenUserNotAuthenticated() throws Exception {
        Mockito.when(authenticatedUserService.getAuthenticatedUser()).thenReturn(null);

        mockMvc.perform(MockMvcRequestBuilders.get("/api/user/common-areas"))
                .andExpect(MockMvcResultMatchers.status().isUnauthorized());
    }

    @Test
    @WithMockUser(username = "employee", authorities = { "EMPLOYEE" })
    void getDepartmentCommonAreasClimateReturns404WhenUserHasNoDepartment() throws Exception {
        Userx user = createUser(7L, null, 11L);

        Mockito.when(authenticatedUserService.getAuthenticatedUser()).thenReturn(user);

        mockMvc.perform(MockMvcRequestBuilders.get("/api/user/common-areas"))
                .andExpect(MockMvcResultMatchers.status().isNotFound());
    }

    // ============ ACTIVE ALERTS TESTS ============

    @Test
    @WithMockUser(username = "employee", authorities = { "EMPLOYEE" })
    void getOwnOfficeActiveAlertsReturnsOwnOfficeAlerts() throws Exception {
        Userx user = createUser(7L, 3L, 11L);
        Room office = createRoom(11L, 3L, RoomType.OFFICE, "Office 11");

        Alert alert = new Alert();
        alert.setId(100L);
        alert.setRoomId(11L);
        alert.setMeasurementType("TEMPERATURE");
        alert.setThreshold(25.0);
        alert.setActualValue(29.0);
        alert.setSeverity("HIGH");
        alert.setStartTime(LocalDateTime.of(2026, 4, 16, 10, 0));
        alert.setTipId(5L);

        Mockito.when(authenticatedUserService.getAuthenticatedUser()).thenReturn(user);
        Mockito.when(roomRepository.findById(11L)).thenReturn(Optional.of(office));
        Mockito.when(alertRepository.findByRoomIdAndEndTimeIsNull(11L)).thenReturn(List.of(alert));

        mockMvc.perform(MockMvcRequestBuilders.get("/api/user/alerts/active"))
                .andExpect(MockMvcResultMatchers.status().isOk())
                .andExpect(MockMvcResultMatchers.jsonPath("$.length()").value(1))
                .andExpect(MockMvcResultMatchers.jsonPath("$[0].id").value(100L))
                .andExpect(MockMvcResultMatchers.jsonPath("$[0].roomId").value(11L))
                .andExpect(MockMvcResultMatchers.jsonPath("$[0].severity").value("HIGH"));
    }

    @Test
    @WithMockUser(username = "employee", authorities = { "EMPLOYEE" })
    void getOwnOfficeActiveAlertsReturnsEmptyList() throws Exception {
        Userx user = createUser(7L, 3L, 11L);
        Room office = createRoom(11L, 3L, RoomType.OFFICE, "Office 11");

        Mockito.when(authenticatedUserService.getAuthenticatedUser()).thenReturn(user);
        Mockito.when(roomRepository.findById(11L)).thenReturn(Optional.of(office));
        Mockito.when(alertRepository.findByRoomIdAndEndTimeIsNull(11L)).thenReturn(List.of());

        mockMvc.perform(MockMvcRequestBuilders.get("/api/user/alerts/active"))
                .andExpect(MockMvcResultMatchers.status().isOk())
                .andExpect(MockMvcResultMatchers.jsonPath("$").isArray())
                .andExpect(MockMvcResultMatchers.jsonPath("$.length()").value(0));
    }

    @Test
    @WithMockUser(username = "employee", authorities = { "EMPLOYEE" })
    void getOwnOfficeActiveAlertsReturns401WhenUserNotAuthenticated() throws Exception {
        Mockito.when(authenticatedUserService.getAuthenticatedUser()).thenReturn(null);

        mockMvc.perform(MockMvcRequestBuilders.get("/api/user/alerts/active"))
                .andExpect(MockMvcResultMatchers.status().isUnauthorized());
    }

    @Test
    @WithMockUser(username = "employee", authorities = { "EMPLOYEE" })
    void getOwnOfficeActiveAlertsReturns404WhenUserHasNoRoomAssigned() throws Exception {
        Userx user = createUser(7L, 3L, null);

        Mockito.when(authenticatedUserService.getAuthenticatedUser()).thenReturn(user);

        mockMvc.perform(MockMvcRequestBuilders.get("/api/user/alerts/active"))
                .andExpect(MockMvcResultMatchers.status().isNotFound());
    }

    @Test
    @WithMockUser(username = "employee", authorities = { "EMPLOYEE" })
    void getOwnOfficeActiveAlertsReturns404WhenRoomNotFound() throws Exception {
        Userx user = createUser(7L, 3L, 99L);

        Mockito.when(authenticatedUserService.getAuthenticatedUser()).thenReturn(user);
        Mockito.when(roomRepository.findById(99L)).thenReturn(Optional.empty());

        mockMvc.perform(MockMvcRequestBuilders.get("/api/user/alerts/active"))
                .andExpect(MockMvcResultMatchers.status().isNotFound());
    }

    /**
     * Creates a user fixture.
     *
     * @param id           user id
     * @param departmentId department id
     * @param roomId       room id
     * @return configured user
     */
    private Userx createUser(Long id, Long departmentId, Long roomId) {
        Userx user = new Userx();
        user.setId(id);
        user.setDepartmentId(departmentId);
        user.setRoomId(roomId);
        return user;
    }

    /**
     * Creates a room fixture.
     *
     * @param id           room id
     * @param departmentId department id
     * @param roomType     room type
     * @param name         room name
     * @return configured room
     */
    private Room createRoom(Long id, Long departmentId, RoomType roomType, String name) {
        Room room = new Room();
        room.setId(id);
        room.setDepartmentId(departmentId);
        room.setRoomType(roomType);
        room.setName(name);
        return room;
    }

    /**
     * Creates a climate data point fixture.
     *
     * @param roomId      room id
     * @param timestamp   measurement timestamp
     * @param temperature temperature value
     * @param humidity    humidity value
     * @param airQuality  air-quality value
     * @param privacyMode privacy mode value
     * @return configured climate data point
     */
    private ClimateDataPoint createDataPoint(Long roomId,
            LocalDateTime timestamp,
            double temperature,
            double humidity,
            int airQuality,
            boolean privacyMode) {
        ClimateDataPoint point = new ClimateDataPoint();
        point.setRoomId(roomId);
        point.setTimestamp(timestamp);
        point.setTemperature(temperature);
        point.setHumidity(humidity);
        point.setAirQuality(airQuality);
        point.setPrivacyMode(privacyMode);
        return point;
    }
}
