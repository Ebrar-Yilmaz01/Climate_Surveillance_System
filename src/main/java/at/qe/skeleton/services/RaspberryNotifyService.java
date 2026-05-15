package at.qe.skeleton.services;

import at.qe.skeleton.dtos.RaspberryHintDTO;
import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Service;
import org.springframework.web.client.RestClient;
import org.springframework.web.client.RestClientResponseException;
import org.springframework.web.server.ResponseStatusException;

import java.util.Map;

/**
 * Service for pushing notifications from the backend to the Raspberry notify server.
 */
@Service
public class RaspberryNotifyService {

    private final RestClient restClient;

    /**
     * Creates a new Raspberry notify service instance.
     *
     * @param restClientBuilder builder used to construct REST clients
     */
    public RaspberryNotifyService(RestClient.Builder restClientBuilder) {
        this.restClient = restClientBuilder.build();
    }

    /**
     * Requests the Raspberry to sync threshold configurations.
     *
     * @param baseUrl base URL of the Raspberry notify server
     */
    public void notifyThresholds(String baseUrl) {
        postNotify(baseUrl, "/notify/thresholds", Map.of());
    }

    /**
     * Requests the Raspberry to sync occupancy information.
     *
     * @param baseUrl base URL of the Raspberry notify server
     */
    public void notifyOccupancy(String baseUrl) {
        postNotify(baseUrl, "/notify/occupancy", Map.of());
    }

    /**
     * Requests the Raspberry to sync sensor station assignments.
     *
     * @param baseUrl base URL of the Raspberry notify server
     */
    public void notifySensorStations(String baseUrl) {
        postNotify(baseUrl, "/notify/sensor-stations", Map.of());
    }

    /**
     * Requests the Raspberry to sync the full configuration bundle.
     *
     * @param baseUrl base URL of the Raspberry notify server
     */
    public void notifyConfig(String baseUrl) {
        postNotify(baseUrl, "/notify/config", Map.of());
    }

    /**
     * Requests the Raspberry to perform a full synchronization cycle.
     *
     * @param baseUrl base URL of the Raspberry notify server
     */
    public void notifyFull(String baseUrl) {
        postNotify(baseUrl, "/notify/full", Map.of());
    }

    /**
     * Pushes a hint message to the Raspberry.
     *
     * @param baseUrl base URL of the Raspberry notify server
     * @param hint hint payload to send
     */
    public void notifyHint(String baseUrl, RaspberryHintDTO hint) {
        postNotify(baseUrl, "/notify/hint", hint);
    }

    private void postNotify(String baseUrl, String path, Object payload) {
        String targetUrl = buildUrl(baseUrl, path);
        try {
            restClient.post()
                .uri(targetUrl)
                .body(payload)
                .retrieve()
                .toBodilessEntity();
        } catch (RestClientResponseException ex) {
            throw new ResponseStatusException(
                HttpStatus.BAD_GATEWAY,
                "Raspberry notify request failed with status " + ex.getStatusCode(),
                ex
            );
        } catch (IllegalArgumentException ex) {
            throw new ResponseStatusException(HttpStatus.BAD_REQUEST, "Invalid raspberry baseUrl", ex);
        }
    }

    private String buildUrl(String baseUrl, String path) {
        String sanitizedBase = baseUrl == null ? "" : baseUrl.trim();
        if (sanitizedBase.endsWith("/")) {
            sanitizedBase = sanitizedBase.substring(0, sanitizedBase.length() - 1);
        }
        String normalizedPath = path.startsWith("/") ? path : "/" + path;
        return sanitizedBase + normalizedPath;
    }
}

