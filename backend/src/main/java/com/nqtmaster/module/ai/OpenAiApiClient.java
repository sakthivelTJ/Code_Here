package com.nqtmaster.module.ai;

import com.fasterxml.jackson.core.json.JsonReadFeature;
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

import java.util.List;
import java.util.Map;
import java.util.UUID;

/**
 * OpenAI (and OpenAI-compatible) chat completions provider for question, coding, and explanation generation.
 */
@Component
public class OpenAiApiClient {

    private static final Logger log = LoggerFactory.getLogger(OpenAiApiClient.class);

    private final AppProperties appProperties;
    private final ObjectMapper objectMapper;
    private final ObjectMapper lenientObjectMapper;
    private final RestClient.Builder restClientBuilder;

    public OpenAiApiClient(AppProperties appProperties, ObjectMapper objectMapper, RestClient.Builder builder) {
        this.appProperties = appProperties;
        this.objectMapper = objectMapper;
        this.lenientObjectMapper = objectMapper.copy()
                .configure(JsonReadFeature.ALLOW_UNESCAPED_CONTROL_CHARS.mappedFeature(), true);
        this.restClientBuilder = builder;
    }

    public boolean isAvailable() {
        var cfg = appProperties.getAi().getOpenai();
        return cfg.isEnabled() && cfg.getApiKey() != null && !cfg.getApiKey().isBlank();
    }

    public String providerName() {
        return "OPENAI (" + appProperties.getAi().getOpenai().getModel() + ")";
    }

    public List<AiProviderClient.GeneratedCandidate> generateBatch(AiProviderClient.GenerationPrompt prompt) {
        String promptText = """
                You are an expert placement assessment author creating original multiple-choice questions for practice.
                Do NOT copy or claim any question is an official past exam question.
                Generate exactly %d original MCQ question(s) in strict JSON object format:
                {"questions": [ ... ]}
                Section: %s | Topic: %s | Difficulty: %s | Target solving time: %d seconds.
                Pattern guidance: %s
                Each item in "questions" MUST have exact keys:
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

        String rawJson = callOpenAi(promptText);
        try {
            return lenientObjectMapper.readValue(cleanJsonFence(rawJson), BatchWrapper.class).questions();
        } catch (Exception ex) {
            throw new IllegalStateException("Failed to parse OpenAI batch JSON response: " + ex.getMessage(), ex);
        }
    }

    public AiProviderClient.IndependentSolution solveIndependently(String questionText, List<String> options) {
        StringBuilder optList = new StringBuilder();
        for (int i = 0; i < options.size(); i++) {
            optList.append(i).append(": ").append(options.get(i)).append("\n");
        }

        String promptText = """
                Solve this multiple-choice question independently from scratch and return strict JSON:
                {"chosenIndex": <integer 0-based>, "reasoning": "<short verification>"}
                Question:
                %s
                Options:
                %s
                """.formatted(questionText, optList);

        String rawJson = callOpenAi(promptText);
        try {
            return lenientObjectMapper.readValue(cleanJsonFence(rawJson), AiProviderClient.IndependentSolution.class);
        } catch (Exception ex) {
            throw new IllegalStateException("Failed to parse OpenAI independent verification JSON: " + ex.getMessage(), ex);
        }
    }

    public AiProviderClient.ExplanationDraft generateStructuredExplanation(
            String questionText,
            List<String> options,
            String correctOptionText
    ) {
        String promptText = """
                Provide a clear educational explanation for this placement question in strict JSON:
                {"explanationText":"...", "solutionSteps":"...", "shortTrick":"...", "alternativeApproach":"..."}
                Question: %s
                Options: %s
                Correct Answer: %s
                """.formatted(questionText, String.join(" | ", options), correctOptionText);

        String rawJson = callOpenAi(promptText);
        try {
            return lenientObjectMapper.readValue(cleanJsonFence(rawJson), AiProviderClient.ExplanationDraft.class);
        } catch (Exception ex) {
            throw new IllegalStateException("Failed to parse OpenAI explanation JSON: " + ex.getMessage(), ex);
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
        String promptText = """
                You are an expert placement coding challenge author creating an original DSA programming problem.
                Random variation seed: %s (create a fresh, non-repetitive scenario).
                DSA Topic: %s
                Difficulty Level: %s
                %s
                Return ONLY valid JSON with these exact keys:
                {
                  "title": "concise problem title (under 100 chars)",
                  "subtopic": "%s",
                  "problemStatement": "clear problem statement with example walkthrough",
                  "inputFormat": "exact stdin input format",
                  "outputFormat": "exact stdout output format",
                  "constraintsText": "clear input size and value constraints",
                  "sampleExplanation": "brief explanation of sample #1",
                  "expectedComplexity": "e.g. O(N log N) time, O(1) space",
                  "starterCodeJava": "valid Java 21 template using public class Main with Scanner reading stdin",
                  "starterCodePython": "valid Python 3 template reading from input()/sys.stdin",
                  "starterCodeCpp": "valid C++20 template using #include <iostream> and int main()",
                  "referenceSolutionJava": "complete working Java solution using public class Main",
                  "sampleCases": [
                    {"inputData": "stdin text", "expectedOutput": "exact stdout text", "edgeCaseTag": "sample"}
                  ],
                  "hiddenCases": [
                    {"inputData": "stdin text", "expectedOutput": "exact stdout text", "edgeCaseTag": "boundary_or_large"}
                  ]
                }

                Rules:
                - Include 2 sampleCases and 3 hiddenCases.
                - Ensure every expectedOutput matches the exact stdout for its inputData.
                - Use standard stdin/stdout only (no file I/O).
                """.formatted(seedTag, topic, difficulty.name(), guidanceBlock, topic);

        String rawJson = callOpenAi(promptText);
        try {
            return lenientObjectMapper.readValue(cleanJsonFence(rawJson), AiProviderClient.GeneratedCodingProblem.class);
        } catch (Exception ex) {
            throw new IllegalStateException("Failed to parse OpenAI coding problem JSON: " + ex.getMessage(), ex);
        }
    }

    private String callOpenAi(String promptText) {
        if (!isAvailable()) {
            throw new IllegalStateException("OpenAI API is disabled or OPENAI_API_KEY is not configured.");
        }

        var cfg = appProperties.getAi().getOpenai();
        String base = (cfg.getBaseUrl() == null || cfg.getBaseUrl().isBlank())
                ? "https://api.openai.com"
                : cfg.getBaseUrl().trim().replaceAll("/+$", "");
        String completionsUri = base.endsWith("/v1") ? "/chat/completions" : "/v1/chat/completions";

        RestClient client = restClientBuilder.baseUrl(base).build();
        boolean useJsonFormat = true;

        int maxAttempts = 3;
        long backoffMs = 600L;
        for (int attempt = 1; attempt <= maxAttempts; attempt++) {
            Map<String, Object> body = useJsonFormat
                    ? Map.of(
                            "model", cfg.getModel().trim(),
                            "messages", List.of(
                                    Map.of("role", "system", "content", "Return strict valid JSON only."),
                                    Map.of("role", "user", "content", promptText)
                            ),
                            "temperature", 0.4,
                            "response_format", Map.of("type", "json_object")
                    )
                    : Map.of(
                            "model", cfg.getModel().trim(),
                            "messages", List.of(
                                    Map.of("role", "system", "content", "Return ONLY valid JSON without markdown or extra prose."),
                                    Map.of("role", "user", "content", promptText)
                            ),
                            "temperature", 0.4
                    );

            try {
                JsonNode response = client.post()
                        .uri(completionsUri)
                        .header("Authorization", "Bearer " + cfg.getApiKey().trim())
                        .contentType(MediaType.APPLICATION_JSON)
                        .body(body)
                        .retrieve()
                        .body(JsonNode.class);

                String text = response != null
                        ? response.path("choices").path(0).path("message").path("content").asText("")
                        : "";
                if (text.isBlank()) {
                    throw new IllegalStateException("OpenAI returned empty completion text.");
                }
                return text;
            } catch (HttpStatusCodeException ex) {
                int code = ex.getStatusCode().value();
                String detail = extractErrorMessage(ex.getResponseBodyAsString());
                if (code == 400 && useJsonFormat && attempt < maxAttempts) {
                    log.warn("Provider rejected response_format=json_object ({}); retrying without response_format.", detail);
                    useJsonFormat = false;
                    continue;
                }
                if ((code == 429 || code >= 500) && attempt < maxAttempts) {
                    sleepQuietly(backoffMs);
                    backoffMs *= 2;
                    continue;
                }
                throw new IllegalStateException(
                        "OpenAI HTTP error " + code + (detail != null ? ": " + detail : "")
                );
            } catch (Exception ex) {
                if (attempt < maxAttempts) {
                    sleepQuietly(backoffMs);
                    backoffMs *= 2;
                    continue;
                }
                log.warn("OpenAI call failed after {} attempts: {}", maxAttempts, ex.getMessage());
                throw new IllegalStateException("OpenAI API unavailable: " + ex.getMessage(), ex);
            }
        }
        throw new IllegalStateException("OpenAI call exhausted retries.");
    }

    private String extractErrorMessage(String body) {
        if (body == null || body.isBlank()) return null;
        try {
            JsonNode root = objectMapper.readTree(body);
            String msg = root.path("error").path("message").asText("");
            return msg.isBlank() ? null : msg;
        } catch (Exception ignored) {
            return null;
        }
    }

    private static String cleanJsonFence(String raw) {
        String trimmed = raw.trim();
        if (trimmed.startsWith("```")) {
            trimmed = trimmed.replaceAll("^```(?:json)?\\s*", "").replaceAll("\\s*```$", "");
        }
        trimmed = trimmed.trim();
        int firstBrace = trimmed.indexOf('{');
        int lastBrace = trimmed.lastIndexOf('}');
        if (firstBrace >= 0 && lastBrace > firstBrace) {
            return trimmed.substring(firstBrace, lastBrace + 1);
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

    private record BatchWrapper(List<AiProviderClient.GeneratedCandidate> questions) {
    }
}
