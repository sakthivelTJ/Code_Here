package com.nqtmaster.module.exam.dto;

import com.nqtmaster.module.question.DifficultyLevel;
import com.nqtmaster.module.question.ExamSection;
import com.nqtmaster.module.question.QuestionType;
import com.nqtmaster.module.question.SourceType;

import java.math.BigDecimal;
import java.util.List;

public record ExamQuestionViewResponse(
        Long examQuestionId,
        Long questionId,
        ExamSection sectionType,
        String topic,
        String subtopic,
        DifficultyLevel difficulty,
        QuestionType questionType,
        SourceType sourceType,
        String sourceLabel,
        Integer questionOrder,
        String questionText,
        Integer expectedTimeSeconds,
        BigDecimal marks,
        BigDecimal negativeMarks,
        List<ShuffledOptionDto> options
) {
}
