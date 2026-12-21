package com.nqtmaster.module.health;

import com.nqtmaster.config.AppProperties;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

import java.time.Instant;
import java.util.LinkedHashMap;
import java.util.Map;

@RestController
@RequestMapping("/api/health")
public class HealthController {

    private final JdbcTemplate jdbcTemplate;
    private final AppProperties appProperties;

    public HealthController(JdbcTemplate jdbcTemplate, AppProperties appProperties) {
        this.jdbcTemplate = jdbcTemplate;
        this.appProperties = appProperties;
    }

    @GetMapping
    public ResponseEntity<Map<String, Object>> health() {
        boolean dbConnected = checkDatabase();

        Map<String, Object> integrations = new LinkedHashMap<>();
        integrations.put("gemini", Map.of(
                "enabled", appProperties.getAi().getGemini().isEnabled(),
                "configured", !isBlank(appProperties.getAi().getGemini().getApiKey()),
                "phase", "Configured via environment"
        ));
        integrations.put("openai", Map.of(
                "enabled", appProperties.getAi().getOpenai().isEnabled(),
                "configured", !isBlank(appProperties.getAi().getOpenai().getApiKey())
        ));
        integrations.put("judge0", Map.of(
                "enabled", appProperties.getCoding().getJudge0().isEnabled(),
                "configured", !isBlank(appProperties.getCoding().getJudge0().getApiUrl()),
                "phase", "Configured via environment"
        ));
        integrations.put("onlineCompiler", Map.of(
                "enabled", appProperties.getCoding().getOnlineCompiler().isEnabled(),
                "configured", !isBlank(appProperties.getCoding().getOnlineCompiler().getApiKey())
        ));

        Map<String, Object> body = new LinkedHashMap<>();
        body.put("service", "NQT MASTER API");
        body.put("phase", "Phase 8 - Production Ready Platform");
        body.put("status", dbConnected ? "UP" : "DEGRADED");
        body.put("database", dbConnected ? "CONNECTED" : "DISCONNECTED");
        body.put("timestamp", Instant.now());
        body.put("integrations", integrations);

        HttpStatus httpStatus = dbConnected ? HttpStatus.OK : HttpStatus.SERVICE_UNAVAILABLE;
        return ResponseEntity.status(httpStatus).body(body);
    }

    private boolean checkDatabase() {
        try {
            Integer result = jdbcTemplate.queryForObject("SELECT 1", Integer.class);
            return result != null && result == 1;
        } catch (Exception ex) {
            return false;
        }
    }

    private static boolean isBlank(String value) {
        return value == null || value.isBlank();
    }
}
