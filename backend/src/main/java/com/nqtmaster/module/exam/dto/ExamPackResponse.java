package com.nqtmaster.module.exam.dto;

import com.nqtmaster.module.exam.Exam;
import com.nqtmaster.module.exam.ExamMode;
import com.nqtmaster.module.exam.ExamSectionConfig;
import com.nqtmaster.module.question.ExamSection;

import java.math.BigDecimal;
import java.util.List;

public record ExamPackResponse(
        Long id,
        String code,
        String title,
        String description,
        ExamMode examMode,
        Integer totalDurationMinutes,
        boolean practiceModel,
        boolean sectionNavigationLocked,
        boolean shuffleOptions,
        boolean negativeMarkingEnabled,
        List<SectionDto> sections
) {
    public record SectionDto(
            Long id,
            ExamSection sectionType,
            String title,
            Integer sectionOrder,
            Integer questionCount,
            Integer durationMinutes,
            BigDecimal marksPerQuestion,
            BigDecimal negativeMarksPerQuestion
    ) {
        public static SectionDto from(ExamSectionConfig sec) {
            return new SectionDto(
                    sec.getId(),
                    sec.getSectionType(),
                    sec.getTitle(),
                    sec.getSectionOrder(),
                    sec.getQuestionCount(),
                    sec.getDurationMinutes(),
                    sec.getMarksPerQuestion(),
                    sec.getNegativeMarksPerQuestion()
            );
        }
    }

    public static ExamPackResponse from(Exam exam) {
        return new ExamPackResponse(
                exam.getId(),
                exam.getCode(),
                exam.getTitle(),
                exam.getDescription(),
                exam.getExamMode(),
                exam.getTotalDurationMinutes(),
                exam.isPracticeModel(),
                exam.isSectionNavigationLocked(),
                exam.isShuffleOptions(),
                exam.isNegativeMarkingEnabled(),
                exam.getSections().stream().map(SectionDto::from).toList()
        );
    }
}
