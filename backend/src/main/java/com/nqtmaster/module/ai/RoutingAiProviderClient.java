package com.nqtmaster.module.ai;

import com.nqtmaster.config.AppProperties;
import com.nqtmaster.module.question.DifficultyLevel;
import org.springframework.stereotype.Service;

import java.util.List;

/**
 * Primary AiProviderClient routing requests to OpenAI or Google Gemini based on configuration.
 */
@Service
public class RoutingAiProviderClient implements AiProviderClient {

    private final AppProperties appProperties;
    private final OpenAiApiClient openAiClient;
    private final GeminiApiClient geminiClient;

    public RoutingAiProviderClient(
            AppProperties appProperties,
            OpenAiApiClient openAiClient,
            GeminiApiClient geminiClient
    ) {
        this.appProperties = appProperties;
        this.openAiClient = openAiClient;
        this.geminiClient = geminiClient;
    }

    @Override
    public boolean isAvailable() {
        return switch (selectedProvider()) {
            case "openai" -> openAiClient.isAvailable();
            case "gemini" -> geminiClient.isAvailable();
            default -> openAiClient.isAvailable() || geminiClient.isAvailable();
        };
    }

    @Override
    public String providerName() {
        return switch (selectedProvider()) {
            case "openai" -> openAiClient.providerName();
            case "gemini" -> geminiClient.providerName();
            default -> {
                if (openAiClient.isAvailable()) yield openAiClient.providerName();
                yield geminiClient.providerName();
            }
        };
    }

    @Override
    public List<GeneratedCandidate> generateBatch(GenerationPrompt prompt) {
        if (useOpenAiPrimary()) {
            try {
                return openAiClient.generateBatch(prompt);
            } catch (RuntimeException ex) {
                if (canFallbackToGemini()) {
                    return geminiClient.generateBatch(prompt);
                }
                throw ex;
            }
        }
        try {
            return geminiClient.generateBatch(prompt);
        } catch (RuntimeException ex) {
            if (canFallbackToOpenAi()) {
                return openAiClient.generateBatch(prompt);
            }
            throw ex;
        }
    }

    @Override
    public IndependentSolution solveIndependently(String questionText, List<String> options) {
        if (useOpenAiPrimary()) {
            try {
                return openAiClient.solveIndependently(questionText, options);
            } catch (RuntimeException ex) {
                if (canFallbackToGemini()) {
                    return geminiClient.solveIndependently(questionText, options);
                }
                throw ex;
            }
        }
        try {
            return geminiClient.solveIndependently(questionText, options);
        } catch (RuntimeException ex) {
            if (canFallbackToOpenAi()) {
                return openAiClient.solveIndependently(questionText, options);
            }
            throw ex;
        }
    }

    @Override
    public ExplanationDraft generateStructuredExplanation(
            String questionText,
            List<String> options,
            String correctOptionText
    ) {
        if (useOpenAiPrimary()) {
            try {
                return openAiClient.generateStructuredExplanation(questionText, options, correctOptionText);
            } catch (RuntimeException ex) {
                if (canFallbackToGemini()) {
                    return geminiClient.generateStructuredExplanation(questionText, options, correctOptionText);
                }
                throw ex;
            }
        }
        try {
            return geminiClient.generateStructuredExplanation(questionText, options, correctOptionText);
        } catch (RuntimeException ex) {
            if (canFallbackToOpenAi()) {
                return openAiClient.generateStructuredExplanation(questionText, options, correctOptionText);
            }
            throw ex;
        }
    }

    @Override
    public GeneratedCodingProblem generateCodingProblem(String topic, DifficultyLevel difficulty) {
        return generateCodingProblem(topic, difficulty, null);
    }

    @Override
    public GeneratedCodingProblem generateCodingProblem(
            String topic,
            DifficultyLevel difficulty,
            String patternGuidance
    ) {
        if (useOpenAiPrimary()) {
            try {
                return openAiClient.generateCodingProblem(topic, difficulty, patternGuidance);
            } catch (RuntimeException ex) {
                if (canFallbackToGemini()) {
                    return geminiClient.generateCodingProblem(topic, difficulty, patternGuidance);
                }
                throw ex;
            }
        }
        try {
            return geminiClient.generateCodingProblem(topic, difficulty, patternGuidance);
        } catch (RuntimeException ex) {
            if (canFallbackToOpenAi()) {
                return openAiClient.generateCodingProblem(topic, difficulty, patternGuidance);
            }
            throw ex;
        }
    }

    private boolean useOpenAiPrimary() {
        String provider = selectedProvider();
        if ("openai".equals(provider)) return true;
        if ("gemini".equals(provider)) return false;
        return openAiClient.isAvailable();
    }

    private boolean canFallbackToGemini() {
        return "auto".equals(selectedProvider()) && geminiClient.isAvailable();
    }

    private boolean canFallbackToOpenAi() {
        return "auto".equals(selectedProvider()) && openAiClient.isAvailable();
    }

    private String selectedProvider() {
        String raw = appProperties.getAi().getProvider();
        return raw == null ? "auto" : raw.trim().toLowerCase();
    }
}
