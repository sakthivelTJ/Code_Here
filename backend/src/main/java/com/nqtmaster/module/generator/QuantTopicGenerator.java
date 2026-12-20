package com.nqtmaster.module.generator;

import com.nqtmaster.module.question.DifficultyLevel;
import com.nqtmaster.module.question.ExamSection;

import java.util.ArrayList;
import java.util.Collections;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Random;
import java.util.Set;

public interface QuantTopicGenerator {

    String topicName();

    boolean supportsSection(ExamSection section);

    GeneratedQuestionSpec generate(ExamSection section, DifficultyLevel difficulty, Random rng);

    static List<GeneratedQuestionSpec.OptionSpec> buildUniqueOptions(
            String correctText,
            List<String> candidateDistractors,
            Random rng,
            String fallbackSuffix
    ) {
        Set<String> distractors = new LinkedHashSet<>();
        for (String d : candidateDistractors) {
            if (d != null && !d.isBlank() && !d.equals(correctText)) {
                distractors.add(d);
            }
            if (distractors.size() == 3) {
                break;
            }
        }
        int extraOffset = 1;
        while (distractors.size() < 3) {
            String candidate = (extraOffset * 3 + 7) + fallbackSuffix;
            if (!candidate.equals(correctText)) {
                distractors.add(candidate);
            }
            extraOffset++;
        }

        List<GeneratedQuestionSpec.OptionSpec> options = new ArrayList<>();
        options.add(new GeneratedQuestionSpec.OptionSpec(correctText, true));
        for (String d : distractors) {
            options.add(new GeneratedQuestionSpec.OptionSpec(d, false));
        }
        Collections.shuffle(options, rng);
        return options;
    }
}
