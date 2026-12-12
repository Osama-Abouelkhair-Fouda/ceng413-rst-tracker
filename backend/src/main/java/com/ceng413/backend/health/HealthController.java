package com.ceng413.backend.health;

import java.sql.Connection;
import java.util.Map;

import javax.sql.DataSource;

import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RestController;

/**
 * Platform health probes. Both endpoints are unauthenticated and must stay
 * ahead of any future auth filter, because the cluster calls them directly.
 *
 * <ul>
 *   <li>{@code /healthz} — liveness: the process is up. Never touches the
 *       database, so a database outage does not get the pod killed.</li>
 *   <li>{@code /readyz} — readiness: the process can serve traffic, which
 *       includes reaching the database.</li>
 * </ul>
 */
@RestController
public class HealthController {

    /** Readiness probe timeout is 1s, so the connection check stays under it. */
    private static final int VALIDATION_TIMEOUT_SECONDS = 1;

    private final DataSource dataSource;

    public HealthController(DataSource dataSource) {
        this.dataSource = dataSource;
    }

    @GetMapping("/healthz")
    public Map<String, String> liveness() {
        return Map.of("status", "ok");
    }

    @GetMapping("/readyz")
    public ResponseEntity<Map<String, String>> readiness() {
        try (Connection connection = dataSource.getConnection()) {
            if (connection.isValid(VALIDATION_TIMEOUT_SECONDS)) {
                return ResponseEntity.ok(Map.of("status", "ready"));
            }
        } catch (Exception ex) {
            return ResponseEntity.status(503)
                    .body(Map.of("status", "not-ready", "reason", "database unreachable"));
        }
        return ResponseEntity.status(503)
                .body(Map.of("status", "not-ready", "reason", "database connection invalid"));
    }
}
