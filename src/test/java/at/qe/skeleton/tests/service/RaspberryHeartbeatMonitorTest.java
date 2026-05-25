package at.qe.skeleton.tests.service;

import at.qe.skeleton.model.Raspberry;
import at.qe.skeleton.repositories.RaspberryRepository;
import at.qe.skeleton.services.RaspberryHeartbeatMonitor;
import org.junit.jupiter.api.Assertions;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.Mockito;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.test.util.ReflectionTestUtils;

import java.time.LocalDateTime;
import java.util.List;
import java.util.Set;

/**
 * Unit tests for {@link RaspberryHeartbeatMonitor}.
 */
@ExtendWith(MockitoExtension.class)
class RaspberryHeartbeatMonitorTest {

    private RaspberryRepository raspberryRepository;
    private RaspberryHeartbeatMonitor monitor;

    @BeforeEach
    void setUp() {
        raspberryRepository = Mockito.mock(RaspberryRepository.class);
        monitor = new RaspberryHeartbeatMonitor(raspberryRepository, 5);
    }

    @Test
    void checkHeartbeatsTracksMissingDevices() {
        Raspberry missingByNull = new Raspberry();
        missingByNull.setId(1L);
        missingByNull.setDeviceId("RPI-NULL");
        missingByNull.setLastHeartbeat(null);

        Raspberry missingByAge = new Raspberry();
        missingByAge.setId(2L);
        missingByAge.setDeviceId("RPI-OLD");
        missingByAge.setLastHeartbeat(LocalDateTime.now().minusMinutes(10));

        Mockito.when(raspberryRepository.findAll()).thenReturn(List.of(missingByNull, missingByAge));

        monitor.checkHeartbeats();

        @SuppressWarnings("unchecked")
        Set<Long> missingIds = (Set<Long>) ReflectionTestUtils.getField(monitor, "missingRaspberryIds");
        Assertions.assertNotNull(missingIds);
        Assertions.assertTrue(missingIds.contains(1L));
        Assertions.assertTrue(missingIds.contains(2L));
    }

    @Test
    void checkHeartbeatsRemovesRecoveredDevices() {
        Raspberry recovered = new Raspberry();
        recovered.setId(3L);
        recovered.setDeviceId("RPI-OK");
        recovered.setLastHeartbeat(LocalDateTime.now());

        Mockito.when(raspberryRepository.findAll()).thenReturn(List.of(recovered));

        @SuppressWarnings("unchecked")
        Set<Long> missingIds = (Set<Long>) ReflectionTestUtils.getField(monitor, "missingRaspberryIds");
        Assertions.assertNotNull(missingIds);
        missingIds.add(3L);

        monitor.checkHeartbeats();

        Assertions.assertFalse(missingIds.contains(3L));
    }
}

