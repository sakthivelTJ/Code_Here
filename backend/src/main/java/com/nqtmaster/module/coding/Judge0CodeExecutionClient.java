package com.nqtmaster.module.coding;

import com.fasterxml.jackson.databind.JsonNode;
import com.nqtmaster.config.AppProperties;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.http.MediaType;
import org.springframework.stereotype.Component;
import org.springframework.web.client.RestClient;

import java.util.LinkedHashMap;
import java.util.Map;

@Component
public class Judge0CodeExecutionClient {

    private static final Logger log = LoggerFactory.getLogger(Judge0CodeExecutionClient.class);

    private final AppProperties appProperties;
    private final RestClient.Builder restClientBuilder;

    public Judge0CodeExecutionClient(AppProperties appProperties, RestClient.Builder restClientBuilder) {
        this.appProperties = appProperties;
        this.restClientBuilder = restClientBuilder;
    }

    public boolean isSandboxReady() {
        var cfg = appProperties.getCoding().getJudge0();
        return cfg.isEnabled() && cfg.getApiUrl() != null && !cfg.getApiUrl().isBlank();
    }

    public CodeExecutionClient.ExecutionResult execute(CodeExecutionClient.ExecutionRequest request) {
        if (!isSandboxReady()) {
            return new CodeExecutionClient.ExecutionResult(
                    false,
                    CodingVerdict.SANDBOX_UNAVAILABLE,
                    false,
                    "SANDBOX_UNAVAILABLE",
                    null,
                    "Judge0 sandbox is disabled (JUDGE0_ENABLED=false). Enable self-hosted Judge0 Docker or RapidAPI in .env.",
                    null,
                    null,
                    null
            );
        }

        var cfg = appProperties.getCoding().getJudge0();
        try {
            RestClient client = restClientBuilder.baseUrl(cfg.getApiUrl().trim()).build();

            Map<String, Object> payload = new LinkedHashMap<>();
            payload.put("language_id", request.language().getJudge0LanguageId());
            payload.put("source_code", request.sourceCode());
            payload.put("stdin", request.stdin() != null ? request.stdin() : "");
            payload.put("cpu_time_limit", Math.max(1.0, request.timeLimitMs() / 1000.0));
            payload.put("memory_limit", request.memoryLimitKb());

            var spec = client.post()
                    .uri("/submissions?base64_encoded=false&wait=true")
                    .contentType(MediaType.APPLICATION_JSON)
                    .body(payload);

            if (cfg.getApiKey() != null && !cfg.getApiKey().isBlank()) {
                spec = spec.header("X-RapidAPI-Key", cfg.getApiKey().trim());
            }

            JsonNode res = spec.retrieve().body(JsonNode.class);
            if (res == null) {
                return unavailable("Empty response from Judge0 sandbox.");
            }

            int statusId = res.path("status").path("id").asInt(0);
            String statusDesc = res.path("status").path("description").asText("Unknown");
            String stdout = normalizeText(res.path("stdout").asText(null));
            String stderr = res.path("stderr").asText(null);
            String compileOut = res.path("compile_output").asText(null);
            Integer timeMs = parseRuntimeMs(res.path("time").asText(null));
            Integer memKb = res.path("memory").isMissingNode() || res.path("memory").isNull()
                    ? null
                    : res.path("memory").asInt();

            // Judge0 Status IDs: 3 = Accepted, 4 = Wrong Answer, 5 = Time Limit Exceeded, 6 = Compilation Error
            if (statusId == 6) {
                return new CodeExecutionClient.ExecutionResult(true, CodingVerdict.COMPILATION_ERROR, false, "Compilation Error",
                        stdout, stderr, compileOut, timeMs, memKb);
            }
            if (statusId == 5) {
                return new CodeExecutionClient.ExecutionResult(true, CodingVerdict.TIME_LIMIT_EXCEEDED, false, "Time Limit Exceeded",
                        stdout, stderr, compileOut, timeMs, memKb);
            }
            if (statusId >= 7 && statusId <= 12) {
                return new CodeExecutionClient.ExecutionResult(true, CodingVerdict.RUNTIME_ERROR, false, statusDesc,
                        stdout, stderr, compileOut, timeMs, memKb);
            }

            String expectedNorm = normalizeText(request.expectedOutput());
            boolean passed = statusId == 3 && Objects.equals(stdout, expectedNorm);
            CodingVerdict verdict = passed ? CodingVerdict.ACCEPTED : CodingVerdict.WRONG_ANSWER;
            String label = passed ? "Accepted" : "Wrong Answer";

            return new CodeExecutionClient.ExecutionResult(true, verdict, passed, label, stdout, stderr, compileOut, timeMs, memKb);
        } catch (Exception ex) {
            log.warn("Judge0 execution request failed: {}", ex.getMessage());
            return unavailable("Unable to reach Judge0 sandbox at " + cfg.getApiUrl() + ": " + ex.getMessage());
        }
    }

    private static CodeExecutionClient.ExecutionResult unavailable(String reason) {
        return new CodeExecutionClient.ExecutionResult(
                false,
                CodingVerdict.SANDBOX_UNAVAILABLE,
                false,
                "SANDBOX_UNAVAILABLE",
                null,
                reason,
                null,
                null,
                null
        );
    }

    private static String normalizeText(String raw) {
        if (raw == null) return "";
        return raw.replace("\r\n", "\n").trim();
    }

    private static Integer parseRuntimeMs(String timeSec) {
        if (timeSec == null || timeSec.isBlank()) return null;
        try {
            return (int) Math.round(Double.parseDouble(timeSec) * 1000.0);
        } catch (NumberFormatException ex) {
            return null;
        }
    }

    private static final class Objects {
        static boolean equals(String a, String b) {
            return java.util.Objects.equals(a, b);
        }
    }
}
