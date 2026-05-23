package at.qe.skeleton.services;

import at.qe.skeleton.model.Raspberry;
import at.qe.skeleton.repositories.RaspberryRepository;
import lombok.extern.slf4j.Slf4j;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.scheduling.annotation.Scheduled;
import org.springframework.stereotype.Service;

import java.time.LocalDateTime;
import java.util.Set;
import java.util.concurrent.ConcurrentHashMap;

/**
 * Scheduled service that detects missing Raspberry heartbeats and logs warnings.
 */
@Slf4j
@Service
public class RaspberryHeartbeatMonitor {

    private final RaspberryRepository raspberryRepository;
    private final long missingAfterMinutes;
    private final Set<Long> missingRaspberryIds = ConcurrentHashMap.newKeySet();

    /**
     * Creates a new heartbeat monitor.
     *
     * @param raspberryRepository repository used to fetch Raspberry devices
     * @param missingAfterMinutes heartbeat age in minutes that marks a device as missing
     */
    public RaspberryHeartbeatMonitor(RaspberryRepository raspberryRepository,
                                     @Value("${app.heartbeat.missing-after-minutes:5}") long missingAfterMinutes) {
        this.raspberryRepository = raspberryRepository;
        this.missingAfterMinutes = missingAfterMinutes;
    }

    /**
     * Checks heartbeats on a fixed schedule and logs missing devices once per outage.
     */
    @Scheduled(fixedDelayString = "${app.heartbeat.check-interval-ms:60000}")
    public void checkHeartbeats() {
        LocalDateTime now = LocalDateTime.now();
        LocalDateTime missingBefore = now.minusMinutes(missingAfterMinutes);

        for (Raspberry raspberry : raspberryRepository.findAll()) {
            LocalDateTime lastHeartbeat = raspberry.getLastHeartbeat();
            boolean missing = lastHeartbeat == null || lastHeartbeat.isBefore(missingBefore);
            Long raspberryId = raspberry.getId();

            if (missing && raspberryId != null) {
                if (missingRaspberryIds.add(raspberryId)) {
                    log.warn("Raspberry heartbeat missing: id={} deviceId={} lastHeartbeat={}",
                        raspberryId,
                        raspberry.getDeviceId(),
                        lastHeartbeat);
                }
            } else if (!missing && raspberryId != null) {
                missingRaspberryIds.remove(raspberryId);
            }
        }
    }
}

