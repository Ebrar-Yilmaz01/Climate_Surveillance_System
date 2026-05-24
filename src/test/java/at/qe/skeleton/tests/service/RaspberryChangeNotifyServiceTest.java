package at.qe.skeleton.tests.service;

import at.qe.skeleton.model.Raspberry;
import at.qe.skeleton.repositories.RaspberryRepository;
import at.qe.skeleton.services.RaspberryChangeNotifyService;
import at.qe.skeleton.services.RaspberryNotifyService;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

import java.util.List;
import java.util.Optional;

import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

/**
 * Unit tests for {@link RaspberryChangeNotifyService}.
 * Tests cover room-wide and single-device notification paths, including guard clauses.
 */
@ExtendWith(MockitoExtension.class)
class RaspberryChangeNotifyServiceTest {

    @Mock
    private RaspberryRepository raspberryRepository;

    @Mock
    private RaspberryNotifyService raspberryNotifyService;

    @InjectMocks
    private RaspberryChangeNotifyService service;

    @Test
    void notifyOccupancyForRoomNotifiesOnlyDevicesWithUsableBaseUrl() {
        Raspberry ok = new Raspberry();
        ok.setNotifyBaseUrl("http://pi-1");

        Raspberry blank = new Raspberry();
        blank.setNotifyBaseUrl(" ");

        when(raspberryRepository.findByRoomId(1L)).thenReturn(java.util.Arrays.asList(ok, blank, null));

        service.notifyOccupancyForRoom(1L);

        verify(raspberryNotifyService).notifyOccupancy("http://pi-1");
        verify(raspberryNotifyService, never()).notifyOccupancy(" ");
    }

    @Test
    void notifyThresholdsForRoomTriggersThresholdNotification() {
        Raspberry raspberry = new Raspberry();
        raspberry.setNotifyBaseUrl("http://pi-2");
        when(raspberryRepository.findByRoomId(2L)).thenReturn(List.of(raspberry));

        service.notifyThresholdsForRoom(2L);

        verify(raspberryNotifyService).notifyThresholds("http://pi-2");
    }

    @Test
    void notifySensorStationsForRoomTriggersSensorStationNotification() {
        Raspberry raspberry = new Raspberry();
        raspberry.setNotifyBaseUrl("http://pi-3");
        when(raspberryRepository.findByRoomId(3L)).thenReturn(List.of(raspberry));

        service.notifySensorStationsForRoom(3L);

        verify(raspberryNotifyService).notifySensorStations("http://pi-3");
    }

    @Test
    void notifyConfigForRoomTriggersConfigNotification() {
        Raspberry raspberry = new Raspberry();
        raspberry.setNotifyBaseUrl("http://pi-4");
        when(raspberryRepository.findByRoomId(4L)).thenReturn(List.of(raspberry));

        service.notifyConfigForRoom(4L);

        verify(raspberryNotifyService).notifyConfig("http://pi-4");
    }

    @Test
    void notifyRoomMethodsIgnoreNullRoomId() {
        service.notifyOccupancyForRoom(null);
        service.notifyThresholdsForRoom(null);
        service.notifySensorStationsForRoom(null);
        service.notifyConfigForRoom(null);

        verify(raspberryRepository, never()).findByRoomId(org.mockito.ArgumentMatchers.anyLong());
    }

    @Test
    void notifyConfigForRaspberryNoopsForNullOrMissingRaspberry() {
        when(raspberryRepository.findById(99L)).thenReturn(Optional.empty());

        service.notifyConfigForRaspberry(null);
        service.notifyConfigForRaspberry(99L);

        verify(raspberryNotifyService, never()).notifyConfig(org.mockito.ArgumentMatchers.anyString());
    }

    @Test
    void notifyConfigForRaspberryNotifiesWhenDeviceExistsAndHasBaseUrl() {
        Raspberry raspberry = new Raspberry();
        raspberry.setNotifyBaseUrl("http://pi-5");
        when(raspberryRepository.findById(5L)).thenReturn(Optional.of(raspberry));

        service.notifyConfigForRaspberry(5L);

        verify(raspberryNotifyService).notifyConfig("http://pi-5");
    }
}



