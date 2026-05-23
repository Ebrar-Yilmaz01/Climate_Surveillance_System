package at.qe.skeleton.services;

import at.qe.skeleton.model.Raspberry;
import at.qe.skeleton.repositories.RaspberryRepository;
import org.springframework.stereotype.Service;

import java.util.List;

/**
 * Service that notifies Raspberry devices about backend configuration changes.
 */
@Service
public class RaspberryChangeNotifyService {

    private final RaspberryRepository raspberryRepository;
    private final RaspberryNotifyService raspberryNotifyService;

    /**
     * Creates a new notifier service instance.
     *
     * @param raspberryRepository repository for raspberry devices
     * @param raspberryNotifyService service responsible for outbound notifications
     */
    public RaspberryChangeNotifyService(RaspberryRepository raspberryRepository,
                                        RaspberryNotifyService raspberryNotifyService) {
        this.raspberryRepository = raspberryRepository;
        this.raspberryNotifyService = raspberryNotifyService;
    }

    /**
     * Notifies raspberries assigned to the given room to refresh occupancy data.
     *
     * @param roomId room identifier
     */
    public void notifyOccupancyForRoom(Long roomId) {
        notifyRaspberriesByRoom(roomId, NotificationType.OCCUPANCY);
    }

    /**
     * Notifies raspberries assigned to the given room to refresh thresholds.
     *
     * @param roomId room identifier
     */
    public void notifyThresholdsForRoom(Long roomId) {
        notifyRaspberriesByRoom(roomId, NotificationType.THRESHOLDS);
    }

    /**
     * Notifies raspberries assigned to the given room to refresh sensor station assignments.
     *
     * @param roomId room identifier
     */
    public void notifySensorStationsForRoom(Long roomId) {
        notifyRaspberriesByRoom(roomId, NotificationType.SENSOR_STATIONS);
    }

    /**
     * Notifies raspberries assigned to the given room to refresh their full configuration.
     *
     * @param roomId room identifier
     */
    public void notifyConfigForRoom(Long roomId) {
        notifyRaspberriesByRoom(roomId, NotificationType.CONFIG);
    }

    /**
     * Notifies a single raspberry to refresh its configuration.
     *
     * @param raspberryId raspberry identifier
     */
    public void notifyConfigForRaspberry(Long raspberryId) {
        if (raspberryId == null) {
            return;
        }
        raspberryRepository.findById(raspberryId).ifPresent(raspberry -> notifyRaspberry(raspberry, NotificationType.CONFIG));
    }

    private void notifyRaspberriesByRoom(Long roomId, NotificationType type) {
        if (roomId == null) {
            return;
        }
        List<Raspberry> raspberries = raspberryRepository.findByRoomId(roomId);
        for (Raspberry raspberry : raspberries) {
            notifyRaspberry(raspberry, type);
        }
    }

    private void notifyRaspberry(Raspberry raspberry, NotificationType type) {
        if (raspberry == null) {
            return;
        }
        String baseUrl = raspberry.getNotifyBaseUrl();
        if (baseUrl == null || baseUrl.isBlank()) {
            return;
        }

        switch (type) {
            case OCCUPANCY -> raspberryNotifyService.notifyOccupancy(baseUrl);
            case THRESHOLDS -> raspberryNotifyService.notifyThresholds(baseUrl);
            case SENSOR_STATIONS -> raspberryNotifyService.notifySensorStations(baseUrl);
            case CONFIG -> raspberryNotifyService.notifyConfig(baseUrl);
        }
    }

    private enum NotificationType {
        OCCUPANCY,
        THRESHOLDS,
        SENSOR_STATIONS,
        CONFIG
    }
}

