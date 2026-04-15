package at.qe.skeleton.controllers;

import java.util.Map;

import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RestController;

/**
 * Provides a lightweight health endpoint to verify that the backend service is running.
 */
@RestController
public class HealthCheckController {

    /**
     * Returns the current service health status.
     *
     * @return a JSON object containing {@code {"status":"OK"}}
     */
    @GetMapping("/api/health")
    public Map<String, String> health() {
        return Map.of("status", "OK");
    }
}

