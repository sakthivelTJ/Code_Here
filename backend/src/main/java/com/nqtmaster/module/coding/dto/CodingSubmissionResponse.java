package com.nqtmaster.module.coding.dto;

import com.nqtmaster.module.coding.*;

import java.math.BigDecimal;
import java.time.Instant;
import java.util.List;

public record CodingSubmissionResponse(
        Long submissionId,
        Long problemId,
        String problemTitle,
        Long attemptId,
        CodingLanguage language,
        SubmissionMode submissionMode,
        CodingVerdict verdict,
        int passedCases,
        int totalCases,
        BigDecimal scoreAwarded,
        BigDecimal maxScore,
        Integer maxRuntimeMs,
        Integer maxMemoryKb,
        String compileOutput,
        String feedbackSummary,
        Instant submittedAt,
        List<TestCaseOutcomeDto> testResults
) {
    public record TestCaseOutcomeDto(
            int caseNumber,
            boolean sample,
            boolean passed,
            String statusLabel,
            Integer runtimeMs,
            Integer memoryKb,
            String inputData,
            String expectedOutput,
            String actualOutput,
            String errorMessage
    ) {
    }

    public static CodingSubmissionResponse from(CodingSubmission sub, List<CodingTestResult> results) {
        List<TestCaseOutcomeDto> dtos = new java.util.ArrayList<>();
        for (int i = 0; i < results.size(); i++) {
            CodingTestResult r = results.get(i);
            boolean sample = r.isSample();
            // Strictly mask hidden test case inputs, expected outputs, actual outputs, and errors
            dtos.add(new TestCaseOutcomeDto(
                    i + 1,
                    sample,
                    r.isPassed(),
                    r.getStatusLabel(),
                    r.getRuntimeMs(),
                    r.getMemoryKb(),
                    sample ? r.getTestCase().getInputData() : null,
                    sample ? r.getTestCase().getExpectedOutput() : null,
                    sample ? r.getActualOutput() : null,
                    sample ? r.getErrorMessage() : null
            ));
        }

        return new CodingSubmissionResponse(
                sub.getId(),
                sub.getCodingProblem().getId(),
                sub.getCodingProblem().getTitle(),
                sub.getAttemptId(),
                sub.getLanguage(),
                sub.getSubmissionMode(),
                sub.getVerdict(),
                sub.getPassedCases(),
                sub.getTotalCases(),
                sub.getScoreAwarded(),
                sub.getMaxScore(),
                sub.getMaxRuntimeMs(),
                sub.getMaxMemoryKb(),
                sub.getCompileOutput(),
                sub.getFeedbackSummary(),
                sub.getSubmittedAt() != null ? sub.getSubmittedAt() : Instant.now(),
                dtos
        );
    }
}
