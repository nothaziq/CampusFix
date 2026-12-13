package com.campusfix.api;

import java.util.Map;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RestController;

/** Liveness check: answers so the app and the release test can see the backend is up. */
@RestController
public class HealthController {

    /**
     * @return {@code {"status": "UP"}} while the backend is running
     */
    @GetMapping("/api/health")
    public Map<String, String> health() {
        return Map.of("status", "UP");
    }
}