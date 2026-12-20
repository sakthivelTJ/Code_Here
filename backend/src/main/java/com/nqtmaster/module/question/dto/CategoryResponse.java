package com.nqtmaster.module.question.dto;

import com.nqtmaster.module.question.ExamSection;

public record CategoryResponse(
        Long id,
        ExamSection section,
        String topic,
        String subtopic,
        String description
) {
}
