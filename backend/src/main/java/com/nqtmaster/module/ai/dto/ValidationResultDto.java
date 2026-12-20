package com.nqtmaster.module.ai.dto;

import java.time.Instant;

public record ValidationResultDto(
        Long id,
        Long questionId,
        String questionTextPreview,
        boolean passed,
        boolean schemaValid,
        boolean fieldsComplete,
        boolean uniqueOptions,
        boolean notDuplicate,
        boolean syllabusRelevant,
        boolean difficultyValid,
        boolean ambiguityCheckPassed,
        boolean independentSolverMatched,
        boolean deterministicVerified,
        String rejectionReason,
        Instant validatedAt
) {
}
