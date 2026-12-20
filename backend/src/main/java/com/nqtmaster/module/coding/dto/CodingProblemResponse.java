package com.nqtmaster.module.coding.dto;

import com.nqtmaster.module.coding.CodingProblem;
import com.nqtmaster.module.coding.CodingTestCase;
import com.nqtmaster.module.question.DifficultyLevel;

import java.math.BigDecimal;
import java.util.List;

public record CodingProblemResponse(
        Long id,
        Long questionId,
        String slug,
        String title,
        String topic,
        DifficultyLevel difficulty,
        String statement,
        String inputFormat,
        String outputFormat,
        String constraints,
        String sampleExplanation,
        int timeLimitMs,
        int memoryLimitKb,
        boolean partialScoringEnabled,
        BigDecimal maxMarks,
        String starterCodeJava,
        String starterCodePython,
        String starterCodeCpp,
        String expectedComplexity,
        List<SampleTestCaseDto> sampleTestCases
) {
    public record SampleTestCaseDto(
            Long id,
            int displayOrder,
            String inputData,
            String expectedOutput
    ) {
    }

    public static CodingProblemResponse from(CodingProblem cp, List<CodingTestCase> sampleCases) {
        return new CodingProblemResponse(
                cp.getId(),
                cp.getQuestion().getId(),
                cp.getSlug(),
                cp.getTitle(),
                cp.getQuestion().getCategory().getTopic(),
                cp.getQuestion().getDifficulty(),
                cp.getQuestion().getQuestionText(),
                cp.getInputFormat(),
                cp.getOutputFormat(),
                cp.getConstraintsText(),
                cp.getSampleExplanation(),
                cp.getTimeLimitMs(),
                cp.getMemoryLimitKb(),
                cp.isPartialScoringEnabled(),
                cp.getQuestion().getMarks(),
                cp.getStarterCodeJava(),
                cp.getStarterCodePython(),
                cp.getStarterCodeCpp(),
                cp.getExpectedComplexity(),
                sampleCases.stream()
                        .filter(CodingTestCase::isSample)
                        .map(tc -> new SampleTestCaseDto(tc.getId(), tc.getDisplayOrder(), tc.getInputData(), tc.getExpectedOutput()))
                        .toList()
        );
    }
}
