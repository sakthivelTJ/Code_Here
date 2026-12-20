package com.nqtmaster.module.admin.dto;

import com.nqtmaster.module.exam.ExamMode;
import jakarta.validation.Valid;
import jakarta.validation.constraints.DecimalMin;
import jakarta.validation.constraints.Max;
import jakarta.validation.constraints.Min;
import jakarta.validation.constraints.NotNull;

import java.math.BigDecimal;
import java.util.List;

public record UpdateExamSettingsRequest(
        Long examId,

        @NotNull @Min(0) @Max(600)
        Integer totalDurationMinutes,

        ExamMode examMode,

        Boolean sectionNavigationLocked,

        Boolean shuffleOptions,

        Boolean negativeMarkingEnabled,

        Boolean active,

        @Valid
        List<SectionUpdateDto> sections
) {
    public record SectionUpdateDto(
            @NotNull Long sectionId,
            @NotNull @Min(1) @Max(100) Integer questionCount,
            @NotNull @Min(0) @Max(300) Integer durationMinutes,
            @NotNull @DecimalMin("0.25") BigDecimal marksPerQuestion,
            @NotNull @DecimalMin("0.00") BigDecimal negativeMarksPerQuestion
    ) {
    }
}
