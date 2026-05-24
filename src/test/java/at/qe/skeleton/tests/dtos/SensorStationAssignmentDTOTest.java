package at.qe.skeleton.tests.dtos;

import at.qe.skeleton.dtos.SensorStationAssignmentDTO;
import at.qe.skeleton.model.DeviceStatus;
import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNotEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

/**
 * Unit tests for {@link SensorStationAssignmentDTO}.
 */
class SensorStationAssignmentDTOTest {

    @Test
    void accessorsEqualityHashAndToString() {
        SensorStationAssignmentDTO dto = new SensorStationAssignmentDTO("SS-1", 2L, 3L, "Station", DeviceStatus.ONLINE);
        SensorStationAssignmentDTO same = new SensorStationAssignmentDTO("SS-1", 2L, 3L, "Station", DeviceStatus.ONLINE);
        SensorStationAssignmentDTO different = new SensorStationAssignmentDTO("SS-2", 2L, 3L, "Station", DeviceStatus.ONLINE);

        assertEquals("SS-1", dto.sensorStationId());
        assertEquals(2L, dto.roomId());
        assertEquals(3L, dto.raspberryId());
        assertEquals("Station", dto.name());
        assertEquals(DeviceStatus.ONLINE, dto.status());
        assertEquals(dto, same);
        assertEquals(dto.hashCode(), same.hashCode());
        assertNotEquals(dto, different);
        assertTrue(dto.toString().contains("SensorStationAssignmentDTO"));
        assertTrue(dto.toString().contains("sensorStationId=SS-1"));
    }
}

