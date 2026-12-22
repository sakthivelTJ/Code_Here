package com.nqtmaster.module.ai;

import com.nqtmaster.module.question.DifficultyLevel;
import com.nqtmaster.module.question.ExamSection;

import java.util.List;

public interface AiProviderClient {

    record GenerationPrompt(
            ExamSection section,
            String topic,
            DifficultyLevel difficulty,
            int count,
            String patternGuidance,
            int expectedTimeSeconds
    ) {
    }

    record GeneratedCandidate(
            String topic,
            String subtopic,
            String questionText,
            List<String> options,
            int correctIndex,
            String explanation,
            String solutionSteps,
            String formulaHint,
            Integer expectedTimeSeconds
    ) {
    }

    record IndependentSolution(
            int chosenIndex,
            String reasoning
    ) {
    }

    record ExplanationDraft(
            String explanationText,
            String solutionSteps,
            String shortTrick,
            String alternativeApproach
    ) {
    }

    record GeneratedCodingCase(
            String inputData,
            String expectedOutput,
            String edgeCaseTag
    ) {
    }

    record GeneratedCodingProblem(
            String title,
            String subtopic,
            String problemStatement,
            String inputFormat,
            String outputFormat,
            String constraintsText,
            String sampleExplanation,
            String expectedComplexity,
            String starterCodeJava,
            String starterCodePython,
            String starterCodeCpp,
            String referenceSolutionJava,
            List<GeneratedCodingCase> sampleCases,
            List<GeneratedCodingCase> hiddenCases
    ) {
    }

    boolean isAvailable();

    String providerName();

    List<GeneratedCandidate> generateBatch(GenerationPrompt prompt);

    IndependentSolution solveIndependently(String questionText, List<String> options);

    ExplanationDraft generateStructuredExplanation(String questionText, List<String> options, String correctOptionText);

    GeneratedCodingProblem generateCodingProblem(String topic, DifficultyLevel difficulty);

    default GeneratedCodingProblem generateCodingProblem(
            String topic,
            DifficultyLevel difficulty,
            String patternGuidance
    ) {
        return generateCodingProblem(topic, difficulty);
    }
}
