package com.nqtmaster.module.question.dto;

import java.util.Map;

public record QuestionBankStatsResponse(
        long totalApproved,
        long totalPending,
        long totalRejected,
        long totalArchived,
        Map<String, Long> approvedBySection,
        Map<String, Long> approvedByDifficulty
) {
}
