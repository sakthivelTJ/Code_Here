package com.nqtmaster.module.exam.dto;

import java.util.List;
import java.util.Map;

public record GeneratedExamResponse(
        ExamAttemptSummaryResponse attempt,
        Integer totalDurationMinutes,
        boolean sectionNavigationLocked,
        Map<String, Integer> difficultyBreakdown,
        Map<String, Integer> sectionBreakdown,
        List<String> poolNotices,
        List<ExamQuestionViewResponse> questions
) {
}
