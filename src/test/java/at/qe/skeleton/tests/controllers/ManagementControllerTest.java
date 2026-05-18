package at.qe.skeleton.tests.controllers;
/*
Covered cases:
GET /api/management/dashboard with two rooms and latest climate points returns aggregated company averages plus per-department metrics,
sorted by department name.

GET /api/management/dashboard with no latest climate data returns zero averages and no department metrics.

GET /api/management/violations/departments with a valid date range returns violation counts per department.

GET /api/management/violations/departments with from > to returns 400 Bad Request.

GET /api/management/trends with weekly granularity returns one weekly bucket with averaged values.

GET /api/management/trends with monthly granularity returns one monthly bucket with averaged values.

GET /api/management/trends with invalid granularity returns 400 Bad Request.

GET /api/management/trends with from > to returns 400 Bad Request.
 */
import at.qe.skeleton.controllers.ManagementController;
import at.qe.skeleton.model.ClimateDataPoint;
import at.qe.skeleton.model.Department;
import at.qe.skeleton.model.Room;
import at.qe.skeleton.repositories.AlertRepository;
import at.qe.skeleton.repositories.ClimateDataPointRepository;
import at.qe.skeleton.repositories.DepartmentRepository;
import at.qe.skeleton.repositories.RoomRepository;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.format.support.DefaultFormattingConversionService;
import org.springframework.http.converter.json.MappingJackson2HttpMessageConverter;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.test.web.servlet.setup.MockMvcBuilders;

import java.time.LocalDateTime;
import java.util.List;
import java.util.Optional;

import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.Mockito.when;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;


import com.fasterxml.jackson.databind.ObjectMapper;
import com.fasterxml.jackson.databind.SerializationFeature;
import com.fasterxml.jackson.datatype.jsr310.JavaTimeModule;

@ExtendWith(MockitoExtension.class)
class ManagementControllerTest {

    @Mock
    private RoomRepository roomRepository;

    @Mock
    private DepartmentRepository departmentRepository;

    @Mock
    private AlertRepository alertRepository;

    @Mock
    private ClimateDataPointRepository climateDataPointRepository;

    @InjectMocks
    private ManagementController managementController;

    private MockMvc mockMvc;

    @BeforeEach
    void setUp() {
        ObjectMapper objectMapper = new ObjectMapper();
        objectMapper.registerModule(new JavaTimeModule());
        objectMapper.disable(SerializationFeature.WRITE_DATES_AS_TIMESTAMPS);

        mockMvc = MockMvcBuilders.standaloneSetup(managementController)
                .setMessageConverters(new MappingJackson2HttpMessageConverter(objectMapper))
                .build();
    }

    @Test
    void getDashboard_shouldReturnAggregatedMetrics() throws Exception {
        Room room1 = new Room();
        room1.setId(1L);
        room1.setDepartmentId(10L);

        Room room2 = new Room();
        room2.setId(2L);
        room2.setDepartmentId(20L);

        ClimateDataPoint point1 = new ClimateDataPoint();
        point1.setRoomId(1L);
        point1.setTimestamp(LocalDateTime.of(2026, 5, 1, 10, 0));
        point1.setTemperature(22.0);
        point1.setHumidity(40.0);
        point1.setAirQuality(500);

        ClimateDataPoint point2 = new ClimateDataPoint();
        point2.setRoomId(2L);
        point2.setTimestamp(LocalDateTime.of(2026, 5, 1, 11, 0));
        point2.setTemperature(24.0);
        point2.setHumidity(50.0);
        point2.setAirQuality(700);

        Department departmentA = new Department();
        departmentA.setId(20L);
        departmentA.setName("HR");

        Department departmentB = new Department();
        departmentB.setId(10L);
        departmentB.setName("Engineering");

        when(roomRepository.findAll()).thenReturn(List.of(room1, room2));
        when(climateDataPointRepository.findTopByRoomIdOrderByTimestampDesc(1L)).thenReturn(Optional.of(point1));
        when(climateDataPointRepository.findTopByRoomIdOrderByTimestampDesc(2L)).thenReturn(Optional.of(point2));
        when(alertRepository.countByEndTimeIsNull()).thenReturn(3L);
        when(departmentRepository.findAll()).thenReturn(List.of(departmentA, departmentB));

        mockMvc.perform(get("/api/management/dashboard"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.averageTemperature").value(23.0))
                .andExpect(jsonPath("$.averageHumidity").value(45.0))
                .andExpect(jsonPath("$.averageAirQuality").value(600))
                .andExpect(jsonPath("$.totalActiveAlerts").value(3))
                .andExpect(jsonPath("$.departmentMetrics.length()").value(2))
                .andExpect(jsonPath("$.departmentMetrics[0].departmentId").value(10))
                .andExpect(jsonPath("$.departmentMetrics[0].departmentName").value("Engineering"))
                .andExpect(jsonPath("$.departmentMetrics[0].averageTemperature").value(22.0))
                .andExpect(jsonPath("$.departmentMetrics[0].averageHumidity").value(40.0))
                .andExpect(jsonPath("$.departmentMetrics[0].averageAirQuality").value(500))
                .andExpect(jsonPath("$.departmentMetrics[1].departmentId").value(20))
                .andExpect(jsonPath("$.departmentMetrics[1].departmentName").value("HR"))
                .andExpect(jsonPath("$.departmentMetrics[1].averageTemperature").value(24.0))
                .andExpect(jsonPath("$.departmentMetrics[1].averageHumidity").value(50.0))
                .andExpect(jsonPath("$.departmentMetrics[1].averageAirQuality").value(700));
    }

    @Test
    void getDashboard_shouldReturnZeros_whenNoClimateDataExists() throws Exception {
        Room room = new Room();
        room.setId(1L);
        room.setDepartmentId(10L);

        Department department = new Department();
        department.setId(10L);
        department.setName("Engineering");

        when(roomRepository.findAll()).thenReturn(List.of(room));
        when(climateDataPointRepository.findTopByRoomIdOrderByTimestampDesc(1L)).thenReturn(Optional.empty());
        when(alertRepository.countByEndTimeIsNull()).thenReturn(0L);
        when(departmentRepository.findAll()).thenReturn(List.of(department));

        mockMvc.perform(get("/api/management/dashboard"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.averageTemperature").value(0.0))
                .andExpect(jsonPath("$.averageHumidity").value(0.0))
                .andExpect(jsonPath("$.averageAirQuality").value(0))
                .andExpect(jsonPath("$.totalActiveAlerts").value(0))
                .andExpect(jsonPath("$.departmentMetrics.length()").value(0));
    }

    @Test
    void getDepartmentViolations_shouldReturnCountsPerDepartment() throws Exception {
        Room room1 = new Room();
        room1.setId(1L);
        room1.setDepartmentId(10L);

        Room room2 = new Room();
        room2.setId(2L);
        room2.setDepartmentId(10L);

        Room room3 = new Room();
        room3.setId(3L);
        room3.setDepartmentId(20L);

        Department departmentA = new Department();
        departmentA.setId(20L);
        departmentA.setName("HR");

        Department departmentB = new Department();
        departmentB.setId(10L);
        departmentB.setName("engineering");

        LocalDateTime from = LocalDateTime.of(2026, 5, 1, 0, 0);
        LocalDateTime to = LocalDateTime.of(2026, 5, 31, 23, 59);

        when(roomRepository.findAll()).thenReturn(List.of(room1, room2, room3));
        when(departmentRepository.findAll()).thenReturn(List.of(departmentA, departmentB));
        when(alertRepository.countByRoomIdInAndStartTimeBetween(eq(List.of(1L, 2L)), eq(from), eq(to))).thenReturn(5L);
        when(alertRepository.countByRoomIdInAndStartTimeBetween(eq(List.of(3L)), eq(from), eq(to))).thenReturn(2L);

        mockMvc.perform(get("/api/management/violations/departments")
                        .param("from", "2026-05-01T00:00:00")
                        .param("to", "2026-05-31T23:59:00"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.length()").value(2))
                .andExpect(jsonPath("$[0].departmentId").value(10))
                .andExpect(jsonPath("$[0].departmentName").value("engineering"))
                .andExpect(jsonPath("$[0].violationCount").value(5))
                .andExpect(jsonPath("$[1].departmentId").value(20))
                .andExpect(jsonPath("$[1].departmentName").value("HR"))
                .andExpect(jsonPath("$[1].violationCount").value(2));
    }

    @Test
    void getDepartmentViolations_shouldReturnBadRequest_whenFromIsAfterTo() throws Exception {
        mockMvc.perform(get("/api/management/violations/departments")
                        .param("from", "2026-06-01T00:00:00")
                        .param("to", "2026-05-01T00:00:00"))
                .andExpect(status().isBadRequest());
    }

    @Test
    void getTrends_shouldReturnWeeklyBuckets() throws Exception {
        ClimateDataPoint point1 = new ClimateDataPoint();
        point1.setTimestamp(LocalDateTime.of(2026, 5, 4, 10, 0));
        point1.setTemperature(20.0);
        point1.setHumidity(40.0);
        point1.setAirQuality(400);

        ClimateDataPoint point2 = new ClimateDataPoint();
        point2.setTimestamp(LocalDateTime.of(2026, 5, 6, 12, 0));
        point2.setTemperature(24.0);
        point2.setHumidity(50.0);
        point2.setAirQuality(600);

        when(climateDataPointRepository.findByTimestampBetweenOrderByTimestampAsc(any(), any()))
                .thenReturn(List.of(point1, point2));

        mockMvc.perform(get("/api/management/trends")
                        .param("granularity", "weekly")
                        .param("from", "2026-05-01T00:00:00")
                        .param("to", "2026-05-31T23:59:00"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.length()").value(1))
                .andExpect(jsonPath("$[0].periodStart").value("2026-05-04T00:00:00"))
                .andExpect(jsonPath("$[0].averageTemperature").value(22.0))
                .andExpect(jsonPath("$[0].averageHumidity").value(45.0))
                .andExpect(jsonPath("$[0].averageAirQuality").value(500));
    }

    @Test
    void getTrends_shouldReturnMonthlyBuckets() throws Exception {
        ClimateDataPoint point1 = new ClimateDataPoint();
        point1.setTimestamp(LocalDateTime.of(2026, 5, 4, 10, 0));
        point1.setTemperature(20.0);
        point1.setHumidity(40.0);
        point1.setAirQuality(400);

        ClimateDataPoint point2 = new ClimateDataPoint();
        point2.setTimestamp(LocalDateTime.of(2026, 5, 20, 12, 0));
        point2.setTemperature(24.0);
        point2.setHumidity(50.0);
        point2.setAirQuality(600);

        when(climateDataPointRepository.findByTimestampBetweenOrderByTimestampAsc(any(), any()))
                .thenReturn(List.of(point1, point2));

        mockMvc.perform(get("/api/management/trends")
                        .param("granularity", "monthly")
                        .param("from", "2026-05-01T00:00:00")
                        .param("to", "2026-05-31T23:59:00"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.length()").value(1))
                .andExpect(jsonPath("$[0].periodStart").value("2026-05-01T00:00:00"))
                .andExpect(jsonPath("$[0].averageTemperature").value(22.0))
                .andExpect(jsonPath("$[0].averageHumidity").value(45.0))
                .andExpect(jsonPath("$[0].averageAirQuality").value(500));
    }

    @Test
    void getTrends_shouldReturnBadRequest_whenGranularityIsInvalid() throws Exception {
        mockMvc.perform(get("/api/management/trends")
                        .param("granularity", "daily")
                        .param("from", "2026-05-01T00:00:00")
                        .param("to", "2026-05-31T23:59:00"))
                .andExpect(status().isBadRequest());
    }

    @Test
    void getTrends_shouldReturnBadRequest_whenFromIsAfterTo() throws Exception {
        mockMvc.perform(get("/api/management/trends")
                        .param("granularity", "weekly")
                        .param("from", "2026-06-01T00:00:00")
                        .param("to", "2026-05-01T00:00:00"))
                .andExpect(status().isBadRequest());
    }
}