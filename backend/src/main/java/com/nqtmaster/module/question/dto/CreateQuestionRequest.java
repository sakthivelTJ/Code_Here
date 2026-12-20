package com.nqtmaster.module.question.dto;

import com.nqtmaster.module.question.*;
import jakarta.validation.Valid;
import jakarta.validation.constraints.*;

import java.math.BigDecimal;
import java.util.List;

public record CreateQuestionRequest(
        @NotNull(message = "Section is required")
        ExamSection section,

        @NotBlank(message = "Topic is required")
        @Size(max = 120, message = "Topic must be at most 120 characters")
        String topic,

        @Size(max = 120, message = "Subtopic must be at most 120 characters")
        String subtopic,

        @NotNull(message = "Difficulty is required")
        DifficultyLevel difficulty,

        QuestionType questionType,

        SourceType sourceType,

        QuestionStatus status,

        @NotBlank(message = "Question text is required")
        @Size(min = 10, max = 5000, message = "Question text must be between 10 and 5000 characters")
        String questionText,

        @Size(max = 5000, message = "Explanation must be at most 5000 characters")
        String explanation,

        @Size(max = 5000, message = "Solution steps must be at most 5000 characters")
        String solutionSteps,

        @Size(max = 500, message = "Formula hint must be at most 500 characters")
        String formulaHint,

        @Min(value = 10, message = "Expected solving time must be at least 10 seconds")
        @Max(value = 3600, message = "Expected solving time must be at most 3600 seconds")
        Integer expectedTimeSeconds,

        @DecimalMin(value = "0.25", message = "Marks must be >= 0.25")
        @DecimalMax(value = "100.00", message = "Marks must be <= 100.00")
        BigDecimal marks,

        @DecimalMin(value = "0.00", message = "Negative marks must be >= 0.00")
        @DecimalMax(value = "50.00", message = "Negative marks must be <= 50.00")
        BigDecimal negativeMarks,

        @Valid
        List<QuestionOptionRequest> options
) {
}
