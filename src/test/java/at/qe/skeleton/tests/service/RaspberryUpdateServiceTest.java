package at.qe.skeleton.tests.service;

import at.qe.skeleton.model.Raspberry;
import at.qe.skeleton.repositories.RaspberryRepository;
import at.qe.skeleton.services.RaspberryUpdateService;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

import java.time.LocalDateTime;
import java.util.List;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertTrue;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.times;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

/**
 * Unit tests for {@link RaspberryUpdateService}.
 * Tests cover room-batch updates and direct timestamp recording behavior.
 */
@ExtendWith(MockitoExtension.class)
class RaspberryUpdateServiceTest {

    @Mock
    private RaspberryRepository raspberryRepository;

    @InjectMocks
    private RaspberryUpdateService service;

    @Test
    void notifyUpdateForRoomNoopsOnNullRoomId() {
        service.notifyUpdateForRoom(null);

        verify(raspberryRepository, never()).findByRoomId(any());
    }

    @Test
    void notifyUpdateForRoomUpdatesAllRaspberriesInRoom() {
        Raspberry r1 = new Raspberry();
        Raspberry r2 = new Raspberry();
        when(raspberryRepository.findByRoomId(7L)).thenReturn(List.of(r1, r2));

        service.notifyUpdateForRoom(7L);

        verify(raspberryRepository, times(2)).save(any(Raspberry.class));
        assertNotNull(r1.getLastConfigUpdate());
        assertNotNull(r2.getLastConfigUpdate());
    }

    @Test
    void recordUpdateNoopsForNullRaspberry() {
        service.recordUpdate(null, LocalDateTime.now());

        verify(raspberryRepository, never()).save(any(Raspberry.class));
    }

    @Test
    void recordUpdateUsesProvidedTimestamp() {
        Raspberry raspberry = new Raspberry();
        LocalDateTime ts = LocalDateTime.of(2026, 5, 24, 12, 0);

        service.recordUpdate(raspberry, ts);

        assertEquals(ts, raspberry.getLastConfigUpdate());
        verify(raspberryRepository).save(raspberry);
    }

    @Test
    void recordUpdateUsesCurrentTimeWhenTimestampIsNull() {
        Raspberry raspberry = new Raspberry();
        LocalDateTime before = LocalDateTime.now().minusSeconds(1);

        service.recordUpdate(raspberry, null);

        LocalDateTime after = LocalDateTime.now().plusSeconds(1);
        assertNotNull(raspberry.getLastConfigUpdate());
        assertTrue(!raspberry.getLastConfigUpdate().isBefore(before));
        assertTrue(!raspberry.getLastConfigUpdate().isAfter(after));
        verify(raspberryRepository).save(raspberry);
    }
}

