package com.nqtmaster.module.question.dto;

import com.nqtmaster.module.question.QuestionOption;

public record QuestionOptionResponse(
        Long id,
        String optionLabel,
        String optionText,
        Boolean correct,
        Integer displayOrder
) {
    public static QuestionOptionResponse from(QuestionOption option, boolean includeAnswer) {
        return new QuestionOptionResponse(
                option.getId(),
                option.getOptionLabel(),
                option.getOptionText(),
                includeAnswer ? option.isCorrect() : null,
                option.getDisplayOrder()
        );
    }
}
