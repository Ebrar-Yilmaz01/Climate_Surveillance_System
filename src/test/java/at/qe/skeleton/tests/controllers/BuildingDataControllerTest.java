package at.qe.skeleton.tests.controllers;

/*
GET /api/building/rooms returns all rooms with their latest climate values and privacy status.

GET /api/building/rooms/{id}/data returns climate history for one room.

It checks raw history for common rooms.
It checks hourly aggregation.
It checks invalid time ranges.
It checks missing rooms.
It checks invalid granularity values.
It checks that office rooms reject unsupported raw/hourly requests.

GET /api/building/alerts returns alerts sorted by newest startTime first.

It uses standalone controller testing only, so it does not test Spring Security or full persistence behavior.
 */

import at.qe.skeleton.controllers.BuildingDataController;
import at.qe.skeleton.dtos.ClimateDataPointDTO;
import at.qe.skeleton.dtos.ClimateHistoryDTO;
import at.qe.skeleton.dtos.RoomClimateDTO;
import at.qe.skeleton.model.Alert;
import at.qe.skeleton.model.ClimateDataPoint;
import at.qe.skeleton.model.Room;
import at.qe.skeleton.model.RoomType;
import at.qe.skeleton.repositories.AlertRepository;
import at.qe.skeleton.repositories.ClimateDataPointRepository;
import at.qe.skeleton.repositories.RoomRepository;
import at.qe.skeleton.services.OccupancyService;
import com.fasterxml.jackson.databind.ObjectMapper;
import com.fasterxml.jackson.databind.SerializationFeature;
import com.fasterxml.jackson.datatype.jsr310.JavaTimeModule;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.http.MediaType;
import org.springframework.http.converter.json.MappingJackson2HttpMessageConverter;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.test.web.servlet.MvcResult;
import org.springframework.test.web.servlet.setup.MockMvcBuilders;
import org.springframework.web.server.ResponseStatusException;

import java.time.LocalDateTime;
import java.util.List;
import java.util.Optional;

import static org.hamcrest.Matchers.hasSize;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

@ExtendWith(MockitoExtension.class)
class BuildingDataControllerTest {

        @Mock
        private RoomRepository roomRepository;

        @Mock
        private ClimateDataPointRepository climateDataPointRepository;

        @Mock
        private AlertRepository alertRepository;

        @Mock
        private OccupancyService occupancyService;

        @InjectMocks
        private BuildingDataController buildingDataController;

        private MockMvc mockMvc;
        private ObjectMapper objectMapper;

        @BeforeEach
        void setUp() {
                objectMapper = new ObjectMapper();
                objectMapper.registerModule(new JavaTimeModule());
                objectMapper.disable(SerializationFeature.WRITE_DATES_AS_TIMESTAMPS);

                mockMvc = MockMvcBuilders.standaloneSetup(buildingDataController)
                                .setMessageConverters(new MappingJackson2HttpMessageConverter(objectMapper))
                                .build();
        }

        @Test
        void getRoomsWithClimateData_shouldReturnLatestClimateForEachRoom() throws Exception {
                Room office = new Room();
                office.setId(1L);
                office.setName("Office A");
                office.setRoomType(RoomType.OFFICE);
                office.setDepartmentId(10L);
                office.setFloor(2);

                Room common = new Room();
                common.setId(2L);
                common.setName("Common Area");
                common.setRoomType(RoomType.COMMON);
                common.setDepartmentId(10L);
                common.setFloor(1);

                ClimateDataPoint officeLatest = new ClimateDataPoint();
                officeLatest.setId(100L);
                officeLatest.setRoomId(1L);
                officeLatest.setTimestamp(LocalDateTime.of(2026, 5, 18, 20, 0));
                officeLatest.setTemperature(23.5);
                officeLatest.setHumidity(45.0);
                officeLatest.setAirQuality(400);

                when(roomRepository.findAll()).thenReturn(List.of(office, common));
                when(climateDataPointRepository.findTopByRoomIdOrderByTimestampDesc(1L))
                                .thenReturn(Optional.of(officeLatest));
                when(climateDataPointRepository.findTopByRoomIdOrderByTimestampDesc(2L)).thenReturn(Optional.empty());
                when(occupancyService.isPrivacyActive(1L)).thenReturn(true);
                when(occupancyService.isPrivacyActive(2L)).thenReturn(false);

                mockMvc.perform(get("/api/building/rooms"))
                                .andExpect(status().isOk())
                                .andExpect(jsonPath("$", hasSize(2)))
                                .andExpect(jsonPath("$[0].roomId").value(1))
                                .andExpect(jsonPath("$[0].roomName").value("Office A"))
                                .andExpect(jsonPath("$[0].roomType").value("OFFICE"))
                                .andExpect(jsonPath("$[0].timestamp").value("2026-05-18T20:00:00"))
                                .andExpect(jsonPath("$[0].temperature").value(23.5))
                                .andExpect(jsonPath("$[0].humidity").value(45.0))
                                .andExpect(jsonPath("$[0].airQuality").value(400))
                                .andExpect(jsonPath("$[0].privacyModeActive").value(true))
                                .andExpect(jsonPath("$[1].roomId").value(2))
                                .andExpect(jsonPath("$[1].timestamp").doesNotExist());

                verify(roomRepository).findAll();
        }

        @Test
        void getRoomHistory_shouldReturnRawPoints_forCommonRoom() throws Exception {
                Room room = new Room();
                room.setId(1L);
                room.setRoomType(RoomType.COMMON);

                LocalDateTime from = LocalDateTime.of(2026, 5, 18, 0, 0);
                LocalDateTime to = LocalDateTime.of(2026, 5, 18, 23, 59);

                ClimateDataPoint p1 = new ClimateDataPoint();
                p1.setTimestamp(LocalDateTime.of(2026, 5, 18, 8, 0));
                p1.setTemperature(21.0);
                p1.setHumidity(40.0);
                p1.setAirQuality(300);

                ClimateDataPoint p2 = new ClimateDataPoint();
                p2.setTimestamp(LocalDateTime.of(2026, 5, 18, 9, 0));
                p2.setTemperature(22.0);
                p2.setHumidity(42.0);
                p2.setAirQuality(320);

                when(roomRepository.findById(1L)).thenReturn(Optional.of(room));
                when(climateDataPointRepository.findByRoomIdAndTimestampBetweenOrderByTimestampAsc(1L, from, to))
                                .thenReturn(List.of(p1, p2));

                mockMvc.perform(get("/api/building/rooms/{id}/data", 1L)
                                .param("from", "2026-05-18T00:00:00")
                                .param("to", "2026-05-18T23:59:00")
                                .param("granularity", "raw"))
                                .andExpect(status().isOk())
                                .andExpect(jsonPath("$.roomId").value(1))
                                .andExpect(jsonPath("$.granularity").value("RAW"))
                                .andExpect(jsonPath("$.points", hasSize(2)))
                                .andExpect(jsonPath("$.points[0].timestamp").value("2026-05-18T08:00:00"))
                                .andExpect(jsonPath("$.points[0].temperature").value(21.0))
                                .andExpect(jsonPath("$.points[1].airQuality").value(320));
        }

        @Test
        void getRoomHistory_shouldAggregateHourly() throws Exception {
                Room room = new Room();
                room.setId(1L);
                room.setRoomType(RoomType.COMMON);

                LocalDateTime from = LocalDateTime.of(2026, 5, 18, 0, 0);
                LocalDateTime to = LocalDateTime.of(2026, 5, 18, 23, 59);

                ClimateDataPoint p1 = new ClimateDataPoint();
                p1.setTimestamp(LocalDateTime.of(2026, 5, 18, 8, 10));
                p1.setTemperature(20.0);
                p1.setHumidity(40.0);
                p1.setAirQuality(300);

                ClimateDataPoint p2 = new ClimateDataPoint();
                p2.setTimestamp(LocalDateTime.of(2026, 5, 18, 8, 50));
                p2.setTemperature(24.0);
                p2.setHumidity(50.0);
                p2.setAirQuality(340);

                when(roomRepository.findById(1L)).thenReturn(Optional.of(room));
                when(climateDataPointRepository.findByRoomIdAndTimestampBetweenOrderByTimestampAsc(1L, from, to))
                                .thenReturn(List.of(p1, p2));

                mockMvc.perform(get("/api/building/rooms/{id}/data", 1L)
                                .param("from", "2026-05-18T00:00:00")
                                .param("to", "2026-05-18T23:59:00")
                                .param("granularity", "hourly"))
                                .andExpect(status().isOk())
                                .andExpect(jsonPath("$.granularity").value("HOURLY"))
                                .andExpect(jsonPath("$.points", hasSize(1)))
                                .andExpect(jsonPath("$.points[0].timestamp").value("2026-05-18T08:00:00"))
                                .andExpect(jsonPath("$.points[0].temperature").value(22.0))
                                .andExpect(jsonPath("$.points[0].humidity").value(45.0))
                                .andExpect(jsonPath("$.points[0].airQuality").value(320));
        }

        @Test
        void getRoomHistory_shouldRejectInvalidDateRange() throws Exception {
                mockMvc.perform(get("/api/building/rooms/{id}/data", 1L)
                                .param("from", "2026-05-18T10:00:00")
                                .param("to", "2026-05-18T09:00:00"))
                                .andExpect(status().isBadRequest());
        }

        @Test
        void getRoomHistory_shouldReturnNotFoundWhenRoomMissing() throws Exception {
                when(roomRepository.findById(99L)).thenReturn(Optional.empty());

                mockMvc.perform(get("/api/building/rooms/{id}/data", 99L)
                                .param("from", "2026-05-18T00:00:00")
                                .param("to", "2026-05-18T23:59:00"))
                                .andExpect(status().isNotFound());
        }

        @Test
        void getRoomHistory_shouldRejectInvalidGranularity() throws Exception {
                Room room = new Room();
                room.setId(1L);
                room.setRoomType(RoomType.COMMON);

                when(roomRepository.findById(1L)).thenReturn(Optional.of(room));

                mockMvc.perform(get("/api/building/rooms/{id}/data", 1L)
                                .param("from", "2026-05-18T00:00:00")
                                .param("to", "2026-05-18T23:59:00")
                                .param("granularity", "weekly"))
                                .andExpect(status().isBadRequest());
        }

        @Test
        void getRoomHistory_shouldRejectRawForOfficeRoom() throws Exception {
                Room room = new Room();
                room.setId(1L);
                room.setRoomType(RoomType.OFFICE);

                when(roomRepository.findById(1L)).thenReturn(Optional.of(room));

                mockMvc.perform(get("/api/building/rooms/{id}/data", 1L)
                                .param("from", "2026-05-18T00:00:00")
                                .param("to", "2026-05-18T23:59:00")
                                .param("granularity", "raw"))
                                .andExpect(status().isBadRequest());
        }

        @Test
        void getRoomHistory_shouldRejectHourlyForOfficeRoom() throws Exception {
                Room room = new Room();
                room.setId(1L);
                room.setRoomType(RoomType.OFFICE);

                when(roomRepository.findById(1L)).thenReturn(Optional.of(room));

                mockMvc.perform(get("/api/building/rooms/{id}/data", 1L)
                                .param("from", "2026-05-18T00:00:00")
                                .param("to", "2026-05-18T23:59:00")
                                .param("granularity", "hourly"))
                                .andExpect(status().isBadRequest());
        }

        @Test
        void getRoomHistory_shouldUseDefaultRawGranularityWhenParameterMissing_forCommonRoom() throws Exception {
                Room room = new Room();
                room.setId(1L);
                room.setRoomType(RoomType.COMMON);

                LocalDateTime from = LocalDateTime.of(2026, 5, 18, 0, 0);
                LocalDateTime to = LocalDateTime.of(2026, 5, 18, 23, 59);

                ClimateDataPoint p1 = new ClimateDataPoint();
                p1.setTimestamp(LocalDateTime.of(2026, 5, 18, 8, 0));
                p1.setTemperature(21.0);
                p1.setHumidity(40.0);
                p1.setAirQuality(300);

                when(roomRepository.findById(1L)).thenReturn(Optional.of(room));
                when(climateDataPointRepository.findByRoomIdAndTimestampBetweenOrderByTimestampAsc(1L, from, to))
                                .thenReturn(List.of(p1));

                mockMvc.perform(get("/api/building/rooms/{id}/data", 1L)
                                .param("from", "2026-05-18T00:00:00")
                                .param("to", "2026-05-18T23:59:00"))
                                .andExpect(status().isOk())
                                .andExpect(jsonPath("$.roomId").value(1))
                                .andExpect(jsonPath("$.granularity").value("RAW"))
                                .andExpect(jsonPath("$.points", hasSize(1)))
                                .andExpect(jsonPath("$.points[0].timestamp").value("2026-05-18T08:00:00"))
                                .andExpect(jsonPath("$.points[0].temperature").value(21.0));
        }

        @Test
        void getRoomHistory_shouldNormalizeGranularityWithWhitespaceAndCase() throws Exception {
                Room room = new Room();
                room.setId(1L);
                room.setRoomType(RoomType.COMMON);

                LocalDateTime from = LocalDateTime.of(2026, 5, 18, 0, 0);
                LocalDateTime to = LocalDateTime.of(2026, 5, 18, 23, 59);

                ClimateDataPoint p1 = new ClimateDataPoint();
                p1.setTimestamp(LocalDateTime.of(2026, 5, 18, 8, 10));
                p1.setTemperature(20.0);
                p1.setHumidity(40.0);
                p1.setAirQuality(300);

                ClimateDataPoint p2 = new ClimateDataPoint();
                p2.setTimestamp(LocalDateTime.of(2026, 5, 18, 8, 50));
                p2.setTemperature(24.0);
                p2.setHumidity(50.0);
                p2.setAirQuality(340);

                when(roomRepository.findById(1L)).thenReturn(Optional.of(room));
                when(climateDataPointRepository.findByRoomIdAndTimestampBetweenOrderByTimestampAsc(1L, from, to))
                                .thenReturn(List.of(p1, p2));

                mockMvc.perform(get("/api/building/rooms/{id}/data", 1L)
                                .param("from", "2026-05-18T00:00:00")
                                .param("to", "2026-05-18T23:59:00")
                                .param("granularity", "  hourly  "))
                                .andExpect(status().isOk())
                                .andExpect(jsonPath("$.granularity").value("HOURLY"))
                                .andExpect(jsonPath("$.points", hasSize(1)))
                                .andExpect(jsonPath("$.points[0].timestamp").value("2026-05-18T08:00:00"))
                                .andExpect(jsonPath("$.points[0].temperature").value(22.0))
                                .andExpect(jsonPath("$.points[0].humidity").value(45.0))
                                .andExpect(jsonPath("$.points[0].airQuality").value(320));
        }

        @Test
        void getRoomHistory_shouldAggregateDaily() throws Exception {
                Room room = new Room();
                room.setId(1L);
                room.setRoomType(RoomType.COMMON);

                LocalDateTime from = LocalDateTime.of(2026, 5, 18, 0, 0);
                LocalDateTime to = LocalDateTime.of(2026, 5, 19, 23, 59);

                ClimateDataPoint p1 = new ClimateDataPoint();
                p1.setTimestamp(LocalDateTime.of(2026, 5, 18, 8, 10));
                p1.setTemperature(20.0);
                p1.setHumidity(40.0);
                p1.setAirQuality(300);

                ClimateDataPoint p2 = new ClimateDataPoint();
                p2.setTimestamp(LocalDateTime.of(2026, 5, 18, 18, 10));
                p2.setTemperature(24.0);
                p2.setHumidity(50.0);
                p2.setAirQuality(340);

                ClimateDataPoint p3 = new ClimateDataPoint();
                p3.setTimestamp(LocalDateTime.of(2026, 5, 19, 9, 0));
                p3.setTemperature(22.0);
                p3.setHumidity(44.0);
                p3.setAirQuality(310);

                when(roomRepository.findById(1L)).thenReturn(Optional.of(room));
                when(climateDataPointRepository.findByRoomIdAndTimestampBetweenOrderByTimestampAsc(1L, from, to))
                                .thenReturn(List.of(p1, p2, p3));

                mockMvc.perform(get("/api/building/rooms/{id}/data", 1L)
                                .param("from", "2026-05-18T00:00:00")
                                .param("to", "2026-05-19T23:59:00")
                                .param("granularity", "daily"))
                                .andExpect(status().isOk())
                                .andExpect(jsonPath("$.granularity").value("DAILY"))
                                .andExpect(jsonPath("$.points", hasSize(2)))
                                .andExpect(jsonPath("$.points[0].timestamp").value("2026-05-18T00:00:00"))
                                .andExpect(jsonPath("$.points[0].temperature").value(22.0))
                                .andExpect(jsonPath("$.points[0].humidity").value(45.0))
                                .andExpect(jsonPath("$.points[0].airQuality").value(320))
                                .andExpect(jsonPath("$.points[1].timestamp").value("2026-05-19T00:00:00"))
                                .andExpect(jsonPath("$.points[1].temperature").value(22.0))
                                .andExpect(jsonPath("$.points[1].humidity").value(44.0))
                                .andExpect(jsonPath("$.points[1].airQuality").value(310));
        }

        @Test
        void getRoomHistory_shouldAggregateMonthly() throws Exception {
                Room room = new Room();
                room.setId(1L);
                room.setRoomType(RoomType.COMMON);

                LocalDateTime from = LocalDateTime.of(2026, 5, 1, 0, 0);
                LocalDateTime to = LocalDateTime.of(2026, 6, 30, 23, 59);

                ClimateDataPoint p1 = new ClimateDataPoint();
                p1.setTimestamp(LocalDateTime.of(2026, 5, 18, 8, 0));
                p1.setTemperature(20.0);
                p1.setHumidity(40.0);
                p1.setAirQuality(300);

                ClimateDataPoint p2 = new ClimateDataPoint();
                p2.setTimestamp(LocalDateTime.of(2026, 5, 25, 8, 0));
                p2.setTemperature(24.0);
                p2.setHumidity(50.0);
                p2.setAirQuality(340);

                ClimateDataPoint p3 = new ClimateDataPoint();
                p3.setTimestamp(LocalDateTime.of(2026, 6, 2, 8, 0));
                p3.setTemperature(22.0);
                p3.setHumidity(44.0);
                p3.setAirQuality(310);

                when(roomRepository.findById(1L)).thenReturn(Optional.of(room));
                when(climateDataPointRepository.findByRoomIdAndTimestampBetweenOrderByTimestampAsc(1L, from, to))
                                .thenReturn(List.of(p1, p2, p3));

                mockMvc.perform(get("/api/building/rooms/{id}/data", 1L)
                                .param("from", "2026-05-01T00:00:00")
                                .param("to", "2026-06-30T23:59:00")
                                .param("granularity", "monthly"))
                                .andExpect(status().isOk())
                                .andExpect(jsonPath("$.granularity").value("MONTHLY"))
                                .andExpect(jsonPath("$.points", hasSize(2)))
                                .andExpect(jsonPath("$.points[0].timestamp").value("2026-05-01T00:00:00"))
                                .andExpect(jsonPath("$.points[0].temperature").value(22.0))
                                .andExpect(jsonPath("$.points[0].humidity").value(45.0))
                                .andExpect(jsonPath("$.points[0].airQuality").value(320))
                                .andExpect(jsonPath("$.points[1].timestamp").value("2026-06-01T00:00:00"))
                                .andExpect(jsonPath("$.points[1].temperature").value(22.0))
                                .andExpect(jsonPath("$.points[1].humidity").value(44.0))
                                .andExpect(jsonPath("$.points[1].airQuality").value(310));
        }

        @Test
        void getRoomHistory_shouldRejectBlankGranularity() throws Exception {
                Room room = new Room();
                room.setId(1L);
                room.setRoomType(RoomType.COMMON);

                when(roomRepository.findById(1L)).thenReturn(Optional.of(room));

                MvcResult result = mockMvc.perform(get("/api/building/rooms/{id}/data", 1L)
                                .param("from", "2026-05-18T00:00:00")
                                .param("to", "2026-05-18T23:59:00")
                                .param("granularity", "   "))
                                .andExpect(status().isBadRequest())
                                .andReturn();

                org.junit.jupiter.api.Assertions.assertTrue(
                                result.getResolvedException() instanceof ResponseStatusException);
                ResponseStatusException ex = (ResponseStatusException) result.getResolvedException();
                org.junit.jupiter.api.Assertions.assertEquals(
                                "400 BAD_REQUEST \"Invalid granularity. Allowed values: raw, hourly, daily, monthly\"",
                                ex.getMessage());
        }

        @Test
        void getAlerts_shouldReturnSortedAlertsByStartTimeDescending() throws Exception {
                Alert older = new Alert();
                older.setId(1L);
                older.setStartTime(LocalDateTime.of(2026, 5, 18, 10, 0));

                Alert newer = new Alert();
                newer.setId(2L);
                newer.setStartTime(LocalDateTime.of(2026, 5, 18, 12, 0));

                when(alertRepository.findAll()).thenReturn(List.of(older, newer));

                mockMvc.perform(get("/api/building/alerts"))
                                .andExpect(status().isOk())
                                .andExpect(jsonPath("$[0].id").value(2))
                                .andExpect(jsonPath("$[1].id").value(1));
        }
}