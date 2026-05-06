package at.qe.skeleton.tests.controllers;

import at.qe.skeleton.configs.JwtAuthenticationFilter;
import at.qe.skeleton.configs.JwtConfig;
import at.qe.skeleton.configs.JwtTokenProvider;
import at.qe.skeleton.configs.TokenAuthenticationFilter;
import at.qe.skeleton.controllers.DepartmentController;
import at.qe.skeleton.model.Absence;
import at.qe.skeleton.model.AbsenceType;
import at.qe.skeleton.model.Alert;
import at.qe.skeleton.model.ClimateDataPoint;
import at.qe.skeleton.model.Room;
import at.qe.skeleton.model.RoomType;
import at.qe.skeleton.model.Userx;
import at.qe.skeleton.repositories.AbsenceRepository;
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
 * MVC tests for {@link DepartmentController}.
 */
@WebMvcTest(DepartmentController.class)
@AutoConfigureMockMvc(addFilters = false)
class DepartmentControllerTest {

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

    @MockitoBean
    private AbsenceRepository absenceRepository;

    /**
     * Verifies that department overview statistics are derived from department-scoped rooms and alerts.
     */
    @Test
    @WithMockUser(username = "head", authorities = {"DEPARTMENT_HEAD"})
    void getOverviewReturnsDepartmentStatistics() throws Exception {
        Userx user = createUser(77L, 3L);
        Room office = createRoom(11L, 3L, RoomType.OFFICE, "Office 11");
        Room common = createRoom(12L, 3L, RoomType.COMMON, "Kitchen");
        Alert activeAlert = createAlert(101L, 11L, null);
        Alert closedAlert = createAlert(102L, 12L, LocalDateTime.of(2026, 4, 20, 12, 0));

        Mockito.when(authenticatedUserService.getAuthenticatedUser()).thenReturn(user);
        Mockito.when(roomRepository.findByDepartmentId(3L)).thenReturn(List.of(office, common));
        Mockito.when(alertRepository.findByRoomIdInOrderByStartTimeDesc(List.of(11L, 12L))).thenReturn(List.of(activeAlert, closedAlert));

        mockMvc.perform(MockMvcRequestBuilders.get("/api/department/overview"))
            .andExpect(MockMvcResultMatchers.status().isOk())
            .andExpect(MockMvcResultMatchers.jsonPath("$.departmentId").value(3L))
            .andExpect(MockMvcResultMatchers.jsonPath("$.totalRooms").value(2))
            .andExpect(MockMvcResultMatchers.jsonPath("$.officeRooms").value(1))
            .andExpect(MockMvcResultMatchers.jsonPath("$.commonRooms").value(1))
            .andExpect(MockMvcResultMatchers.jsonPath("$.totalAlerts").value(2))
            .andExpect(MockMvcResultMatchers.jsonPath("$.activeAlerts").value(1));
    }

    /**
     * Verifies that room summaries include the latest climate values per room.
     */
    @Test
    @WithMockUser(username = "head", authorities = {"DEPARTMENT_HEAD"})
    void getDepartmentRoomsReturnsLatestValues() throws Exception {
        Userx user = createUser(77L, 3L);
        Room office = createRoom(11L, 3L, RoomType.OFFICE, "Office 11");
        ClimateDataPoint latest = createDataPoint(11L, LocalDateTime.of(2026, 4, 21, 9, 0), 22.0, 43.0, 500, false);

        Mockito.when(authenticatedUserService.getAuthenticatedUser()).thenReturn(user);
        Mockito.when(roomRepository.findByDepartmentId(3L)).thenReturn(List.of(office));
        Mockito.when(climateDataPointRepository.findTopByRoomIdOrderByTimestampDesc(11L)).thenReturn(Optional.of(latest));
        Mockito.when(occupancyService.isPrivacyActive(11L)).thenReturn(true);

        mockMvc.perform(MockMvcRequestBuilders.get("/api/department/rooms"))
            .andExpect(MockMvcResultMatchers.status().isOk())
            .andExpect(MockMvcResultMatchers.jsonPath("$[0].roomId").value(11L))
            .andExpect(MockMvcResultMatchers.jsonPath("$[0].temperature").value(22.0))
            .andExpect(MockMvcResultMatchers.jsonPath("$[0].privacyModeActive").value(true));
    }

    /**
     * Verifies that raw history is rejected for office rooms.
     */
    @Test
    @WithMockUser(username = "head", authorities = {"DEPARTMENT_HEAD"})
    void getRoomHistoryRejectsRawGranularityForOffice() throws Exception {
        Userx user = createUser(77L, 3L);
        Room office = createRoom(11L, 3L, RoomType.OFFICE, "Office 11");

        Mockito.when(authenticatedUserService.getAuthenticatedUser()).thenReturn(user);
        Mockito.when(roomRepository.findById(11L)).thenReturn(Optional.of(office));

        mockMvc.perform(MockMvcRequestBuilders.get("/api/department/rooms/11/history")
                .param("from", "2026-04-20T00:00:00")
                .param("to", "2026-04-22T00:00:00")
                .param("granularity", "raw"))
            .andExpect(MockMvcResultMatchers.status().isBadRequest());
    }

    /**
     * Verifies that office history can be retrieved with daily aggregation.
     */
    @Test
    @WithMockUser(username = "head", authorities = {"DEPARTMENT_HEAD"})
    void getRoomHistoryAggregatesOfficeDaily() throws Exception {
        Userx user = createUser(77L, 3L);
        Room office = createRoom(11L, 3L, RoomType.OFFICE, "Office 11");
        List<ClimateDataPoint> points = List.of(
            createDataPoint(11L, LocalDateTime.of(2026, 4, 20, 8, 0), 20.0, 40.0, 450, false),
            createDataPoint(11L, LocalDateTime.of(2026, 4, 20, 10, 0), 22.0, 42.0, 550, false)
        );

        Mockito.when(authenticatedUserService.getAuthenticatedUser()).thenReturn(user);
        Mockito.when(roomRepository.findById(11L)).thenReturn(Optional.of(office));
        Mockito.when(climateDataPointRepository.findByRoomIdAndTimestampBetweenOrderByTimestampAsc(
            Mockito.eq(11L), Mockito.any(LocalDateTime.class), Mockito.any(LocalDateTime.class)
        )).thenReturn(points);

        mockMvc.perform(MockMvcRequestBuilders.get("/api/department/rooms/11/history")
                .param("from", "2026-04-20T00:00:00")
                .param("to", "2026-04-22T00:00:00")
                .param("granularity", "daily"))
            .andExpect(MockMvcResultMatchers.status().isOk())
            .andExpect(MockMvcResultMatchers.jsonPath("$.granularity").value("DAILY"))
            .andExpect(MockMvcResultMatchers.jsonPath("$.points.length()").value(1))
            .andExpect(MockMvcResultMatchers.jsonPath("$.points[0].temperature").value(21.0));
    }

    /**
     * Verifies that department-scoped alerts are returned.
     */
    @Test
    @WithMockUser(username = "head", authorities = {"DEPARTMENT_HEAD"})
    void getDepartmentAlertsReturnsAllDepartmentAlerts() throws Exception {
        Userx user = createUser(77L, 3L);
        Room office = createRoom(11L, 3L, RoomType.OFFICE, "Office 11");
        Alert alert = createAlert(101L, 11L, null);

        Mockito.when(authenticatedUserService.getAuthenticatedUser()).thenReturn(user);
        Mockito.when(roomRepository.findByDepartmentId(3L)).thenReturn(List.of(office));
        Mockito.when(alertRepository.findByRoomIdInOrderByStartTimeDesc(List.of(11L))).thenReturn(List.of(alert));

        mockMvc.perform(MockMvcRequestBuilders.get("/api/department/alerts"))
            .andExpect(MockMvcResultMatchers.status().isOk())
            .andExpect(MockMvcResultMatchers.jsonPath("$[0].id").value(101L))
            .andExpect(MockMvcResultMatchers.jsonPath("$[0].roomId").value(11L));
    }

    /**
     * Verifies that department-scoped absences are returned.
     */
    @Test
    @WithMockUser(username = "head", authorities = {"DEPARTMENT_HEAD"})
    void getDepartmentAbsencesReturnsDepartmentAbsences() throws Exception {
        Userx user = createUser(77L, 3L);
        Absence absence = new Absence();
        absence.setId(300L);
        absence.setUserId(77L);
        absence.setStartDate(LocalDateTime.of(2026, 4, 19, 9, 0));
        absence.setEndDate(LocalDateTime.of(2026, 4, 19, 18, 0));
        absence.setType(AbsenceType.SICK_LEAVE);

        Mockito.when(authenticatedUserService.getAuthenticatedUser()).thenReturn(user);
        Mockito.when(absenceRepository.findByDepartmentIdOrderByStartDateDesc(3L)).thenReturn(List.of(absence));

        mockMvc.perform(MockMvcRequestBuilders.get("/api/department/absences"))
            .andExpect(MockMvcResultMatchers.status().isOk())
            .andExpect(MockMvcResultMatchers.jsonPath("$[0].id").value(300L))
            .andExpect(MockMvcResultMatchers.jsonPath("$[0].userId").value(77L));
    }

    /**
     * Creates a user fixture with a department assignment.
     *
     * @param id user identifier
     * @param departmentId department identifier
     * @return configured user fixture
     */
    private Userx createUser(Long id, Long departmentId) {
        Userx user = new Userx();
        user.setId(id);
        user.setDepartmentId(departmentId);
        return user;
    }

    /**
     * Creates a room fixture.
     *
     * @param id room identifier
     * @param departmentId department identifier
     * @param roomType room type
     * @param name room name
     * @return configured room fixture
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
     * @param roomId room identifier
     * @param timestamp measurement timestamp
     * @param temperature temperature value
     * @param humidity humidity value
     * @param airQuality air-quality value
     * @param privacyMode privacy mode state
     * @return configured climate data point fixture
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

    /**
     * Creates an alert fixture.
     *
     * @param id alert identifier
     * @param roomId room identifier
     * @param endTime end timestamp, may be {@code null}
     * @return configured alert fixture
     */
    private Alert createAlert(Long id, Long roomId, LocalDateTime endTime) {
        Alert alert = new Alert();
        alert.setId(id);
        alert.setRoomId(roomId);
        alert.setMeasurementType("TEMPERATURE");
        alert.setThreshold(25.0);
        alert.setActualValue(30.0);
        alert.setSeverity("HIGH");
        alert.setStartTime(LocalDateTime.of(2026, 4, 20, 10, 0));
        alert.setEndTime(endTime);
        alert.setTipId(5L);
        return alert;
    }
}

