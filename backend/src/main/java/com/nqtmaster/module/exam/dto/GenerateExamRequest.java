package com.nqtmaster.module.exam.dto;

import com.nqtmaster.module.exam.DifficultyFilterMode;
import com.nqtmaster.module.exam.ExamMode;
import com.nqtmaster.module.question.DifficultyLevel;
import com.nqtmaster.module.question.ExamSection;
import jakarta.validation.constraints.Max;
import jakarta.validation.constraints.Min;
import jakarta.validation.constraints.NotBlank;

import java.util.Map;

public record GenerateExamRequest(
        @NotBlank(message = "Exam code is required")
        String examCode,

        ExamMode examMode,

        DifficultyFilterMode difficultyMode,

        @Min(0) @Max(100)
        Integer easyPct,

        @Min(0) @Max(100)
        Integer mediumPct,

        @Min(0) @Max(100)
        Integer hardPct,

        @Min(0) @Max(100)
        Integer expertPct,

        Map<ExamSection, DifficultyLevel> sectionDifficulties,

        ExamSection customSection,

        String topicFilter,

        @Min(1) @Max(100)
        Integer customQuestionCount,

        Long seed
) {
}
