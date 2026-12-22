package com.nqtmaster.module.ai;

import com.fasterxml.jackson.core.json.JsonReadFeature;
import com.fasterxml.jackson.core.type.TypeReference;
import com.fasterxml.jackson.databind.JsonNode;
import com.fasterxml.jackson.databind.ObjectMapper;
import com.nqtmaster.config.AppProperties;
import com.nqtmaster.module.question.DifficultyLevel;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.http.MediaType;
import org.springframework.stereotype.Component;
import org.springframework.web.client.HttpStatusCodeException;
import org.springframework.web.client.RestClient;

import java.util.ArrayList;
import java.util.Comparator;
import java.util.LinkedHashMap;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.UUID;
import java.util.concurrent.atomic.AtomicReference;

@Component
public class GeminiApiClient {

    private static final Logger log = LoggerFactory.getLogger(GeminiApiClient.class);
    private static final String GEMINI_BASE_URL = "https://generativelanguage.googleapis.com";

    private final AppProperties appProperties;
    private final ObjectMapper objectMapper;
    private final ObjectMapper lenientObjectMapper;
    private final RestClient restClient;
    private final AtomicReference<String> resolvedModel = new AtomicReference<>();

    public GeminiApiClient(AppProperties appProperties, ObjectMapper objectMapper, RestClient.Builder builder) {
        this.appProperties = appProperties;
        this.objectMapper = objectMapper;
        this.lenientObjectMapper = objectMapper.copy()
                .configure(JsonReadFeature.ALLOW_UNESCAPED_CONTROL_CHARS.mappedFeature(), true);
        this.restClient = builder.baseUrl(GEMINI_BASE_URL).build();
    }

    public boolean isAvailable() {
        var cfg = appProperties.getAi().getGemini();
        return cfg.isEnabled() && cfg.getApiKey() != null && !cfg.getApiKey().isBlank();
    }

    public String providerName() {
        String active = resolvedModel.get();
        String model = (active != null && !active.isBlank()) ? active : appProperties.getAi().getGemini().getModel();
        return "GOOGLE_GEMINI (" + model + ")";
    }

    public List<AiProviderClient.GeneratedCandidate> generateBatch(AiProviderClient.GenerationPrompt prompt) {
        String systemPrompt = """
                You are an expert placement assessment author creating original multiple-choice questions for practice.
                Do NOT copy or claim any question is an official past exam question.
                Generate exactly %d original MCQ question(s) in strict JSON array format.
                Section: %s | Topic: %s | Difficulty: %s | Target solving time: %d seconds.
                Pattern guidance: %s
                Each JSON array item MUST have exact keys:
                "topic" (string), "subtopic" (string), "questionText" (string),
                "options" (array of 4 distinct strings), "correctIndex" (integer 0-3),
                "explanation" (string), "solutionSteps" (string), "formulaHint" (string), "expectedTimeSeconds" (integer).
                """.formatted(
                prompt.count(),
                prompt.section().name(),
                prompt.topic(),
                prompt.difficulty().name(),
                prompt.expectedTimeSeconds(),
                prompt.patternGuidance()
        );

        String rawJson = callGeminiWithRetry(systemPrompt);
        try {
            return lenientObjectMapper.readValue(cleanJsonFence(rawJson), new TypeReference<>() {});
        } catch (Exception ex) {
            throw new IllegalStateException("Failed to parse Gemini batch JSON response: " + ex.getMessage(), ex);
        }
    }

    public AiProviderClient.IndependentSolution solveIndependently(String questionText, List<String> options) {
        StringBuilder optList = new StringBuilder();
        for (int i = 0; i < options.size(); i++) {
            optList.append(i).append(": ").append(options.get(i)).append("\n");
        }

        String solverPrompt = """
                Solve this multiple-choice question independently from scratch and return strict JSON:
                {"chosenIndex": <integer 0-based>, "reasoning": "<short verification>"}
                Question:
                %s
                Options:
                %s
                """.formatted(questionText, optList);

        String rawJson = callGeminiWithRetry(solverPrompt);
        try {
            return lenientObjectMapper.readValue(cleanJsonFence(rawJson), AiProviderClient.IndependentSolution.class);
        } catch (Exception ex) {
            throw new IllegalStateException("Failed to parse Gemini independent verification JSON: " + ex.getMessage(), ex);
        }
    }

    public AiProviderClient.ExplanationDraft generateStructuredExplanation(String questionText, List<String> options, String correctOptionText) {
        String prompt = """
                Provide a clear educational explanation for this placement question in strict JSON:
                {"explanationText":"...", "solutionSteps":"...", "shortTrick":"...", "alternativeApproach":"..."}
                Question: %s
                Options: %s
                Correct Answer: %s
                """.formatted(questionText, String.join(" | ", options), correctOptionText);

        String rawJson = callGeminiWithRetry(prompt);
        try {
            return lenientObjectMapper.readValue(cleanJsonFence(rawJson), AiProviderClient.ExplanationDraft.class);
        } catch (Exception ex) {
            throw new IllegalStateException("Failed to parse Gemini explanation JSON: " + ex.getMessage(), ex);
        }
    }

    public AiProviderClient.GeneratedCodingProblem generateCodingProblem(String topic, DifficultyLevel difficulty) {
        return generateCodingProblem(topic, difficulty, null);
    }

    public AiProviderClient.GeneratedCodingProblem generateCodingProblem(
            String topic,
            DifficultyLevel difficulty,
            String patternGuidance
    ) {
        String seedTag = UUID.randomUUID().toString().substring(0, 8);
        String guidanceBlock = (patternGuidance != null && !patternGuidance.isBlank())
                ? "Pattern guidance: " + patternGuidance + "\n"
                : "";
        String prompt = """
                You are an expert placement coding challenge author creating an original DSA programming problem.
                Random variation seed: %s (create a fresh, non-repetitive scenario).
                DSA Topic: %s
                Difficulty Level: %s
                %s
                Return ONLY valid JSON with these exact keys:
                {
                  "title": "concise problem title (under 100 chars)",
                  "subtopic": "%s",
                  "problemStatement": "clear, concise problem statement (under 160 words) with one brief example",
                  "inputFormat": "exact stdin input format",
                  "outputFormat": "exact stdout output format",
                  "constraintsText": "clear input size and value constraints",
                  "sampleExplanation": "one-sentence explanation of sample #1",
                  "expectedComplexity": "e.g. O(N log N) time, O(1) space",
                  "sampleCases": [
                    {"inputData": "stdin text", "expectedOutput": "exact stdout text", "edgeCaseTag": "sample"}
                  ],
                  "hiddenCases": [
                    {"inputData": "stdin text", "expectedOutput": "exact stdout text", "edgeCaseTag": "boundary_or_large"}
                  ]
                }

                Rules:
                - Include 2 sampleCases and 3 hiddenCases with short inputs and exact stdout expectedOutputs.
                - Use standard stdin/stdout only (no file I/O).
                """.formatted(seedTag, topic, difficulty.name(), guidanceBlock, topic);

        String rawJson = callGeminiWithRetry(prompt);
        try {
            return lenientObjectMapper.readValue(cleanJsonFence(rawJson), AiProviderClient.GeneratedCodingProblem.class);
        } catch (Exception ex) {
            throw new IllegalStateException("Failed to parse Gemini coding problem JSON: " + ex.getMessage(), ex);
        }
    }

    private String callGeminiWithRetry(String promptText) {
        if (!isAvailable()) {
            throw new IllegalStateException("Gemini API is disabled or GEMINI_API_KEY is not configured.");
        }

        var cfg = appProperties.getAi().getGemini();
        String apiKey = cfg.getApiKey().trim();
        String configuredModel = normalizeModelId(cfg.getModel());
        String initialModel = resolvedModel.get() != null ? resolvedModel.get() : configuredModel;

        try {
            return invokeModelWithRetry(initialModel, apiKey, promptText, 1);
        } catch (ModelFailoverException firstFail) {
            log.warn("Gemini model '{}' failed ({}): {}; trying alternative models.", initialModel, firstFail.statusCode, firstFail.getMessage());
            if (firstFail.statusCode == 404 || firstFail.statusCode == 504) {
                resolvedModel.compareAndSet(initialModel, null);
            }

            List<String> attempts = new ArrayList<>();
            attempts.add(initialModel + ": " + firstFail.getMessage());

            List<String> candidates = discoverCandidateModels(apiKey, initialModel);
            int tried = 0;
            for (String candidate : candidates) {
                if (tried >= 3) break;
                tried++;
                try {
                    String text = invokeModelWithRetry(candidate, apiKey, promptText, 1);
                    if (firstFail.statusCode == 404 || firstFail.statusCode == 504) {
                        resolvedModel.set(candidate);
                    }
                    log.info("Gemini failover succeeded with model: {}", candidate);
                    return text;
                } catch (ModelFailoverException nextFail) {
                    attempts.add(candidate + ": " + nextFail.getMessage());
                }
            }
            throw new IllegalStateException(String.join(" | ", attempts), firstFail);
        }
    }

    private Map<String, Object> buildRequestBody(
            String promptText,
            String modelId,
            boolean allowThinkingConfig,
            boolean allowJsonMimeType
    ) {
        Map<String, Object> genConfig = new LinkedHashMap<>();
        genConfig.put("temperature", 0.4);
        if (allowJsonMimeType) {
            genConfig.put("responseMimeType", "application/json");
        }
        genConfig.put("maxOutputTokens", 1800);

        if (allowThinkingConfig && supportsThinkingBudgetZero(modelId)) {
            genConfig.put("thinkingConfig", Map.of("thinkingBudget", 0));
        }

        return Map.of(
                "contents", List.of(Map.of("parts", List.of(Map.of("text", promptText)))),
                "generationConfig", genConfig
        );
    }

    private static boolean supportsThinkingBudgetZero(String modelId) {
        String lower = modelId.toLowerCase();
        return !lower.contains("lite")
                && !lower.contains("2.0")
                && !lower.contains("1.5")
                && !lower.contains("pro")
                && (lower.contains("2.5") || lower.contains("flash-latest"));
    }

    private String invokeModelWithRetry(String modelId, String apiKey, String promptText, int maxAttempts) {
        String uri = "/v1beta/models/" + modelId + ":generateContent?key=" + apiKey;
        long backoffMs = 500L;
        boolean allowThinkingConfig = supportsThinkingBudgetZero(modelId);
        boolean allowJsonMimeType = true;

        for (int attempt = 1; attempt <= maxAttempts; attempt++) {
            Map<String, Object> body = buildRequestBody(promptText, modelId, allowThinkingConfig, allowJsonMimeType);
            try {
                String rawBody = restClient.post()
                        .uri(uri)
                        .contentType(MediaType.APPLICATION_JSON)
                        .accept(MediaType.APPLICATION_JSON)
                        .body(body)
                        .retrieve()
                        .body(String.class);

                JsonNode response = (rawBody != null && !rawBody.isBlank())
                        ? lenientObjectMapper.readTree(rawBody)
                        : null;

                String text = response != null
                        ? response.path("candidates").path(0).path("content").path("parts").path(0).path("text").asText("")
                        : "";
                if (text.isBlank()) {
                    throw new IllegalStateException("Gemini returned empty candidate text.");
                }
                return text;
            } catch (HttpStatusCodeException ex) {
                int code = ex.getStatusCode().value();
                String detail = extractGeminiErrorMessage(ex.getResponseBodyAsString());
                boolean isApiKeyError = detail != null && detail.toLowerCase().contains("api key");
                if (code == 400 && !isApiKeyError) {
                    if (allowThinkingConfig) {
                        allowThinkingConfig = false;
                        attempt--;
                        continue;
                    }
                    if (allowJsonMimeType) {
                        allowJsonMimeType = false;
                        attempt--;
                        continue;
                    }
                }
                if (code == 404) {
                    throw new ModelFailoverException(
                            404,
                            "Gemini HTTP error 404 for model '" + modelId + "'" + (detail != null ? ": " + detail : "")
                    );
                }
                if (code == 429 || code >= 500) {
                    if (attempt < maxAttempts) {
                        sleepQuietly(backoffMs);
                        backoffMs *= 2;
                        continue;
                    }
                    throw new ModelFailoverException(
                            code,
                            "Gemini HTTP error " + code + (detail != null ? ": " + detail : "")
                    );
                }
                throw new IllegalStateException(
                        "Gemini HTTP error " + code + (detail != null ? ": " + detail : "")
                );
            } catch (ModelFailoverException ex) {
                throw ex;
            } catch (Exception ex) {
                if (attempt < maxAttempts) {
                    sleepQuietly(backoffMs);
                    backoffMs *= 2;
                    continue;
                }
                log.warn("Gemini call failed on model '{}': {}", modelId, ex.getMessage());
                throw new ModelFailoverException(504, "Gemini API request timed out or unavailable: " + ex.getMessage());
            }
        }
        throw new IllegalStateException("Gemini call exhausted retries.");
    }

    private List<String> discoverCandidateModels(String apiKey, String failedModel) {
        Set<String> ordered = new LinkedHashSet<>();
        try {
            String rawList = restClient.get()
                    .uri("/v1beta/models?key=" + apiKey)
                    .accept(MediaType.APPLICATION_JSON)
                    .retrieve()
                    .body(String.class);
            JsonNode listRes = (rawList != null && !rawList.isBlank()) ? lenientObjectMapper.readTree(rawList) : null;

            if (listRes != null && listRes.has("models") && listRes.get("models").isArray()) {
                List<String> compatible = new ArrayList<>();
                for (JsonNode m : listRes.get("models")) {
                    String rawName = m.path("name").asText("");
                    String id = normalizeModelId(rawName);
                    if (id.isBlank() || id.equals(failedModel) || !supportsGenerateContent(m) || isNonTextModel(id)) {
                        continue;
                    }
                    compatible.add(id);
                }
                compatible.sort(Comparator.comparingInt(GeminiApiClient::modelPriority));
                for (int i = 0; i < Math.min(4, compatible.size()); i++) {
                    ordered.add(compatible.get(i));
                }
            }
        } catch (Exception ex) {
            log.warn("Unable to list Gemini models dynamically: {}", ex.getMessage());
        }

        for (String fallback : List.of("gemini-3.5-flash-lite", "gemini-3.8-flash", "gemini-flash-latest", "gemini-2.5-flash")) {
            if (!fallback.equals(failedModel)) {
                ordered.add(fallback);
            }
        }
        return new ArrayList<>(ordered);
    }

    private static boolean supportsGenerateContent(JsonNode modelNode) {
        JsonNode methods = modelNode.path("supportedGenerationMethods");
        if (!methods.isArray()) return false;
        for (JsonNode m : methods) {
            if ("generateContent".equals(m.asText())) return true;
        }
        return false;
    }

    private static boolean isNonTextModel(String id) {
        String lower = id.toLowerCase();
        return lower.contains("embedding")
                || lower.contains("imagen")
                || lower.contains("veo")
                || lower.contains("tts")
                || lower.contains("image")
                || lower.contains("audio")
                || lower.contains("aqa")
                || lower.contains("robotics");
    }

    private static int modelPriority(String id) {
        String lower = id.toLowerCase();
        if (lower.equals("gemini-3.5-flash-lite")) return 0;
        if (lower.equals("gemini-3.5-flash")) return 1;
        if (lower.contains("3.5") && lower.contains("flash")) return 2;
        if (lower.contains("3.") && lower.contains("flash")) return 3;
        if (lower.equals("gemini-flash-latest")) return 4;
        if (lower.contains("2.5") && lower.contains("flash")) return 5;
        if (lower.contains("flash")) return 6;
        if (lower.contains("pro")) return 7;
        return 10;
    }

    private static String normalizeModelId(String raw) {
        if (raw == null || raw.isBlank()) return "gemini-3.5-flash-lite";
        String trimmed = raw.trim();
        return trimmed.startsWith("models/") ? trimmed.substring("models/".length()) : trimmed;
    }

    private String extractGeminiErrorMessage(String body) {
        if (body == null || body.isBlank()) return null;
        try {
            JsonNode root = objectMapper.readTree(body);
            String msg = root.path("error").path("message").asText("");
            return msg.isBlank() ? null : msg;
        } catch (Exception ignored) {
            return null;
        }
    }

    private static final class ModelFailoverException extends RuntimeException {
        final int statusCode;

        ModelFailoverException(int statusCode, String message) {
            super(message);
            this.statusCode = statusCode;
        }
    }

    private static String cleanJsonFence(String raw) {
        String trimmed = raw.trim();
        if (trimmed.startsWith("```")) {
            trimmed = trimmed.replaceAll("^```(?:json)?\\s*", "").replaceAll("\\s*```$", "").trim();
        }
        if (!(trimmed.startsWith("{") || trimmed.startsWith("["))) {
            int firstObj = trimmed.indexOf('{');
            int firstArr = trimmed.indexOf('[');
            int start = (firstObj >= 0 && (firstArr < 0 || firstObj < firstArr)) ? firstObj : firstArr;
            int end = (start == firstObj) ? trimmed.lastIndexOf('}') : trimmed.lastIndexOf(']');
            if (start >= 0 && end > start) {
                return trimmed.substring(start, end + 1).trim();
            }
        }
        return trimmed;
    }

    private static void sleepQuietly(long ms) {
        try {
            Thread.sleep(ms);
        } catch (InterruptedException ignored) {
            Thread.currentThread().interrupt();
        }
    }
}
