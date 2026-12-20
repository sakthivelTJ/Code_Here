package com.nqtmaster.module.admin.dto;

import java.time.Instant;
import java.util.List;

public record AdminDashboardResponse(
        long totalUsers,
        long activeUsers,
        long totalExamAttempts,
        long submittedAttempts,
        long approvedQuestions,
        long pendingQuestions,
        long totalCodingSubmissions,
        long acceptedCodingSubmissions,
        int geminiRequestsToday,
        int dailyGeminiLimit,
        List<CodingMonitorItem> recentCodingSubmissions,
        List<AuditLogDto> recentAuditLogs
) {
    public record CodingMonitorItem(
            Long submissionId,
            String userEmail,
            String problemTitle,
            String language,
            String verdict,
            int passedCases,
            int totalCases,
            Instant submittedAt
    ) {
    }

    public record AuditLogDto(
            Long id,
            String actorEmail,
            String action,
            String targetEntity,
            String targetId,
            String details,
            Instant createdAt
    ) {
    }
}
