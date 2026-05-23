package at.qe.skeleton.controllers;

import at.qe.skeleton.repositories.AlertRepository;
import at.qe.skeleton.repositories.RaspberryRepository;
import at.qe.skeleton.repositories.TipRepository;
import org.springframework.stereotype.Component;

/**
 * Aggregates repositories used by the raspberry ingestion controller.
 */
@Component
public class RaspberryIngestionRepositories {

    private final RaspberryRepository raspberryRepository;
    private final AlertRepository alertRepository;
    private final TipRepository tipRepository;

    public RaspberryIngestionRepositories(RaspberryRepository raspberryRepository,
                                          AlertRepository alertRepository,
                                          TipRepository tipRepository) {
        this.raspberryRepository = raspberryRepository;
        this.alertRepository = alertRepository;
        this.tipRepository = tipRepository;
    }

    public RaspberryRepository getRaspberryRepository() {
        return raspberryRepository;
    }

    public AlertRepository getAlertRepository() {
        return alertRepository;
    }

    public TipRepository getTipRepository() {
        return tipRepository;
    }
}

