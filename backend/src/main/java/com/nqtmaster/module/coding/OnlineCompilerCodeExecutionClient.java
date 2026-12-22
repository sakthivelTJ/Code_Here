package com.nqtmaster.module.coding;

import com.fasterxml.jackson.databind.JsonNode;
import com.nqtmaster.config.AppProperties;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.http.MediaType;
import org.springframework.stereotype.Component;
import org.springframework.web.client.HttpStatusCodeException;
import org.springframework.web.client.RestClient;

import java.util.LinkedHashMap;
import java.util.Map;
import java.util.Objects;

/**
 * Code execution delegate backed by the OnlineCompiler.io synchronous run API.
 */
@Component
public class OnlineCompilerCodeExecutionClient {

    private static final Logger log = LoggerFactory.getLogger(OnlineCompilerCodeExecutionClient.class);

    private final AppProperties appProperties;
    private final RestClient.Builder restClientBuilder;

    public OnlineCompilerCodeExecutionClient(AppProperties appProperties, RestClient.Builder restClientBuilder) {
        this.appProperties = appProperties;
        this.restClientBuilder = restClientBuilder;
    }

    public boolean isSandboxReady() {
        var cfg = appProperties.getCoding().getOnlineCompiler();
        return cfg.isEnabled()
                && cfg.getApiUrl() != null && !cfg.getApiUrl().isBlank()
                && cfg.getApiKey() != null && !cfg.getApiKey().isBlank();
    }

    public CodeExecutionClient.ExecutionResult execute(CodeExecutionClient.ExecutionRequest request) {
        if (!isSandboxReady()) {
            return unavailable("OnlineCompiler sandbox is disabled (ONLINECOMPILER_ENABLED=false or missing API key).");
        }

        var cfg = appProperties.getCoding().getOnlineCompiler();
        try {
            Map<String, Object> payload = new LinkedHashMap<>();
            payload.put("compiler", mapCompiler(request.language()));
            payload.put("code", request.sourceCode() != null ? request.sourceCode() : "");
            payload.put("input", request.stdin() != null ? request.stdin() : "");

            JsonNode res = postWithThrottleRetry(cfg.getApiUrl().trim(), cfg.getApiKey().trim(), payload);

            if (res == null) {
                return unavailable("Empty response from OnlineCompiler sandbox.");
            }

            String status = res.path("status").asText("");
            int exitCode = res.path("exit_code").asInt(-1);
            String stdout = normalizeText(res.path("output").asText(""));
            String errorText = res.path("error").asText("");
            Integer timeMs = parseRuntimeMs(res.path("time").asText(null));
            Integer memKb = parseInt(res.path("memory").asText(null));

            if ("timeout".equalsIgnoreCase(status)
                    || (timeMs != null && request.timeLimitMs() > 0 && timeMs > request.timeLimitMs() && exitCode != 0)) {
                return new CodeExecutionClient.ExecutionResult(
                        true,
                        CodingVerdict.TIME_LIMIT_EXCEEDED,
                        false,
                        "Time Limit Exceeded",
                        stdout,
                        errorText,
                        null,
                        timeMs,
                        memKb
                );
            }

            if (exitCode != 0 || "error".equalsIgnoreCase(status)) {
                boolean compileErr = isCompilationError(request.language(), errorText);
                CodingVerdict verdict = compileErr ? CodingVerdict.COMPILATION_ERROR : CodingVerdict.RUNTIME_ERROR;
                String label = compileErr ? "Compilation Error" : "Runtime Error";
                return new CodeExecutionClient.ExecutionResult(
                        true,
                        verdict,
                        false,
                        label,
                        stdout,
                        errorText,
                        compileErr ? errorText : null,
                        timeMs,
                        memKb
                );
            }

            String expectedNorm = normalizeText(request.expectedOutput());
            boolean passed = Objects.equals(stdout, expectedNorm);
            CodingVerdict verdict = passed ? CodingVerdict.ACCEPTED : CodingVerdict.WRONG_ANSWER;
            String label = passed ? "Accepted" : "Wrong Answer";

            return new CodeExecutionClient.ExecutionResult(
                    true,
                    verdict,
                    passed,
                    label,
                    stdout,
                    errorText,
                    null,
                    timeMs,
                    memKb
            );
        } catch (Exception ex) {
            log.warn("OnlineCompiler execution request failed: {}", ex.getMessage());
            return unavailable("Unable to reach OnlineCompiler sandbox: " + ex.getMessage());
        }
    }

    private JsonNode postWithThrottleRetry(String apiUrl, String apiKey, Map<String, Object> payload) {
        RestClient client = restClientBuilder.build();
        int maxAttempts = 2;
        for (int attempt = 1; attempt <= maxAttempts; attempt++) {
            try {
                return client.post()
                        .uri(apiUrl)
                        .header("Authorization", apiKey)
                        .contentType(MediaType.APPLICATION_JSON)
                        .body(payload)
                        .retrieve()
                        .body(JsonNode.class);
            } catch (HttpStatusCodeException ex) {
                int code = ex.getStatusCode().value();
                if ((code == 429 || code == 503) && attempt < maxAttempts) {
                    try {
                        Thread.sleep(650L);
                    } catch (InterruptedException ie) {
                        Thread.currentThread().interrupt();
                        throw ex;
                    }
                    continue;
                }
                throw ex;
            }
        }
        return null;
    }

    static String mapCompiler(CodingLanguage language) {
        return switch (language) {
            case JAVA_11, JAVA_17, JAVA_21 -> "openjdk-25";
            case PYTHON_3 -> "python-3.14";
            case CPP -> "g++-15-cpp20";
        };
    }

    private static boolean isCompilationError(CodingLanguage language, String errorText) {
        if (errorText == null || errorText.isBlank()) {
            return false;
        }
        String lower = errorText.toLowerCase();
        if (lower.contains("compilation failed") || lower.contains("error: compilation")) {
            return true;
        }
        if (language == CodingLanguage.PYTHON_3) {
            return lower.contains("syntaxerror:") || lower.contains("indentationerror:");
        }
        return (errorText.contains(".java:") || errorText.contains(".cpp:") || errorText.contains("main.cpp:"))
                && lower.contains("error:");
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
            return (int) Math.round(Double.parseDouble(timeSec.trim()) * 1000.0);
        } catch (NumberFormatException ex) {
            return null;
        }
    }

    private static Integer parseInt(String raw) {
        if (raw == null || raw.isBlank()) return null;
        try {
            return Integer.parseInt(raw.trim());
        } catch (NumberFormatException ex) {
            return null;
        }
    }
}
