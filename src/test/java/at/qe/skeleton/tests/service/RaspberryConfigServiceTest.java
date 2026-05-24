package at.qe.skeleton.tests.service;

import at.qe.skeleton.dtos.RaspberryConfigDTO;
import at.qe.skeleton.model.DeviceStatus;
import at.qe.skeleton.model.Raspberry;
import at.qe.skeleton.model.Room;
import at.qe.skeleton.model.SensorStation;
import at.qe.skeleton.model.ThresholdConfig;
import at.qe.skeleton.repositories.RoomRepository;
import at.qe.skeleton.repositories.SensorStationRepository;
import at.qe.skeleton.repositories.ThresholdConfigRepository;
import at.qe.skeleton.services.OccupancyService;
import at.qe.skeleton.services.RaspberryConfigService;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

import java.util.List;
import java.util.Optional;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.mockito.Mockito.when;

/**
 * Unit tests for {@link RaspberryConfigService}.
 * Tests cover null-guard behavior and full mapping of thresholds, occupancy, and station assignments.
 */
@ExtendWith(MockitoExtension.class)
class RaspberryConfigServiceTest {

    @Mock
    private ThresholdConfigRepository thresholdConfigRepository;

    @Mock
    private SensorStationRepository sensorStationRepository;

    @Mock
    private RoomRepository roomRepository;

    @Mock
    private OccupancyService occupancyService;

    @InjectMocks
    private RaspberryConfigService service;

    @Test
    void buildConfigReturnsNullForNullRaspberryOrMissingRoomId() {
        assertNull(service.buildConfig(null));

        Raspberry withoutRoom = new Raspberry();
        withoutRoom.setId(5L);
        assertNull(service.buildConfig(withoutRoom));
    }

    @Test
    void buildConfigMapsEverythingWhenDataExists() {
        Raspberry raspberry = new Raspberry();
        raspberry.setId(11L);
        raspberry.setRoomId(21L);

        ThresholdConfig threshold = new ThresholdConfig();
        threshold.setRoomId(21L);
        threshold.setTemperatureMax(27.0);
        threshold.setTemperatureMin(19.0);
        threshold.setHumidityMax(65.0);
        threshold.setHumidityMin(35.0);
        threshold.setAirQualityMax(120);
        threshold.setAirQualityMin(40);

        SensorStation station = new SensorStation();
        station.setDeviceId("SS-11");
        station.setRoomId(21L);
        station.setRaspberryId(11L);
        station.setName("Station 11");
        station.setStatus(DeviceStatus.ONLINE);

        Room room = new Room();
        room.setId(21L);
        room.setMinOccupancy(6);

        when(thresholdConfigRepository.findByRoomId(21L)).thenReturn(Optional.of(threshold));
        when(sensorStationRepository.findByRaspberryId(11L)).thenReturn(List.of(station));
        when(roomRepository.findById(21L)).thenReturn(Optional.of(room));
        when(occupancyService.calculateCurrentOccupancy(21L)).thenReturn(4);
        when(occupancyService.isPrivacyActive(21L)).thenReturn(true);

        RaspberryConfigDTO dto = service.buildConfig(raspberry);

        assertNotNull(dto);
        assertEquals(21L, dto.roomId());
        assertNotNull(dto.thresholds());
        assertEquals(27.0, dto.thresholds().temperatureMax());
        assertEquals(19.0, dto.thresholds().temperatureMin());
        assertEquals(65.0, dto.thresholds().humidityMax());
        assertEquals(35.0, dto.thresholds().humidityMin());
        assertEquals(120, dto.thresholds().airQualityMax());
        assertEquals(40, dto.thresholds().airQualityMin());
        assertEquals(1, dto.sensorStations().size());
        assertEquals("SS-11", dto.sensorStations().get(0).sensorStationId());
        assertEquals(21L, dto.sensorStations().get(0).roomId());
        assertEquals(11L, dto.sensorStations().get(0).raspberryId());
        assertEquals("Station 11", dto.sensorStations().get(0).name());
        assertEquals(DeviceStatus.ONLINE, dto.sensorStations().get(0).status());
        assertEquals(21L, dto.occupancy().roomId());
        assertEquals(6, dto.occupancy().minOccupancyRequired());
        assertEquals(4, dto.occupancy().currentOccupancy());
        assertEquals(true, dto.occupancy().privacyActive());
        assertEquals(true, dto.privacyMode());
    }

    @Test
    void buildConfigHandlesMissingThresholdAndMissingRoomMetadata() {
        Raspberry raspberry = new Raspberry();
        raspberry.setId(12L);
        raspberry.setRoomId(22L);

        when(thresholdConfigRepository.findByRoomId(22L)).thenReturn(Optional.empty());
        when(sensorStationRepository.findByRaspberryId(12L)).thenReturn(List.of());
        when(roomRepository.findById(22L)).thenReturn(Optional.empty());
        when(occupancyService.calculateCurrentOccupancy(22L)).thenReturn(2);
        when(occupancyService.isPrivacyActive(22L)).thenReturn(false);

        RaspberryConfigDTO dto = service.buildConfig(raspberry);

        assertNotNull(dto);
        assertNull(dto.thresholds());
        assertEquals(0, dto.sensorStations().size());
        assertNull(dto.occupancy().minOccupancyRequired());
        assertEquals(2, dto.occupancy().currentOccupancy());
        assertEquals(false, dto.privacyMode());
    }
}


