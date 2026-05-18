package at.qe.skeleton.services;

import at.qe.skeleton.model.Raspberry;
import at.qe.skeleton.repositories.RaspberryRepository;
import org.springframework.stereotype.Service;

import java.time.LocalDateTime;
import java.util.List;

/**
 * Service for recording raspberry update notifications after occupancy changes.
 */
@Service
public class RaspberryUpdateService {

    private final RaspberryRepository raspberryRepository;

    /**
     * Creates a new raspberry update service instance.
     *
     * @param raspberryRepository repository for raspberry devices
     */
    public RaspberryUpdateService(RaspberryRepository raspberryRepository) {
        this.raspberryRepository = raspberryRepository;
    }

    /**
     * Records an update notification for all raspberries assigned to the given room.
     *
     * @param roomId room identifier
     */
    public void notifyUpdateForRoom(Long roomId) {
        if (roomId == null) {
            return;
        }
        List<Raspberry> raspberries = raspberryRepository.findByRoomId(roomId);
        LocalDateTime updatedAt = LocalDateTime.now();
        for (Raspberry raspberry : raspberries) {
            recordUpdate(raspberry, updatedAt);
        }
    }

    /**
     * Records the update timestamp on the given raspberry.
     *
     * @param raspberry raspberry device
     * @param updatedAt update timestamp
     */
    public void recordUpdate(Raspberry raspberry, LocalDateTime updatedAt) {
        if (raspberry == null) {
            return;
        }
        raspberry.setLastConfigUpdate(updatedAt != null ? updatedAt : LocalDateTime.now());
        raspberryRepository.save(raspberry);
    }
}

