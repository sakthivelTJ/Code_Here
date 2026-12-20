package com.nqtmaster.module.generator;

import com.nqtmaster.module.question.DifficultyLevel;
import com.nqtmaster.module.question.ExamSection;

import java.util.List;

public record GeneratedQuestionSpec(
        ExamSection section,
        String topic,
        String subtopic,
        DifficultyLevel difficulty,
        String questionText,
        String explanation,
        String solutionSteps,
        String formulaHint,
        int expectedTimeSeconds,
        List<OptionSpec> options
) {
    public record OptionSpec(String text, boolean correct) {
    }
}
