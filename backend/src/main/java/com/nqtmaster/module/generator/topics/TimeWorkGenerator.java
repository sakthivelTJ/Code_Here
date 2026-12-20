package com.nqtmaster.module.generator.topics;

import com.nqtmaster.module.generator.GeneratedQuestionSpec;
import com.nqtmaster.module.generator.QuantTopicGenerator;
import com.nqtmaster.module.question.DifficultyLevel;
import com.nqtmaster.module.question.ExamSection;
import org.springframework.stereotype.Component;

import java.util.List;
import java.util.Random;

@Component
public class TimeWorkGenerator implements QuantTopicGenerator {

    // Pairs (A, B) whose harmonic combined time (A*B)/(A+B) is an exact integer
    private static final int[][] CLEAN_PAIRS = {
            {6, 12},   // 4
            {10, 15},  // 6
            {12, 24},  // 8
            {15, 30},  // 10
            {18, 36},  // 12
            {20, 30},  // 12
            {24, 40},  // 15
            {30, 60}   // 20
    };

    @Override
    public String topicName() {
        return "Time & Work";
    }

    @Override
    public boolean supportsSection(ExamSection section) {
        return section == ExamSection.NUMERICAL || section == ExamSection.ADVANCED_APTITUDE;
    }

    @Override
    public GeneratedQuestionSpec generate(ExamSection section, DifficultyLevel difficulty, Random rng) {
        int[] pair = CLEAN_PAIRS[rng.nextInt(CLEAN_PAIRS.length)];
        int a = pair[0];
        int b = pair[1];
        int combined = (a * b) / (a + b);

        if (difficulty == DifficultyLevel.EASY || difficulty == DifficultyLevel.MEDIUM) {
            return new GeneratedQuestionSpec(
                    section,
                    topicName(),
                    "Combined Work Rate",
                    difficulty,
                    String.format("Worker A can complete a task in %d days and Worker B can complete it in %d days. Working together, in how many days will they finish the task?", a, b),
                    String.format("Combined time = (%d * %d) / (%d + %d) = %d days.", a, b, a, b, combined),
                    String.format("Step 1: Rate of A = 1/%d per day; Rate of B = 1/%d per day.\nStep 2: Combined rate = 1/%d per day.\nStep 3: Total time = %d days.",
                            a, b, combined, combined),
                    "Combined Time = (A * B) / (A + B)",
                    50,
                    QuantTopicGenerator.buildUniqueOptions(
                            combined + " days",
                            List.of(
                                    ((a + b) / 2) + " days",
                                    (combined + 2) + " days",
                                    Math.max(1, combined - 1) + " days"
                            ),
                            rng,
                            " days"
                    )
            );
        }

        // HARD / EXPERT: Pipe A + Pipe B fill, Pipe C empties
        // Pick C so net rate 1/combined - 1/C is clean: e.g. C = combined * 2 -> net time = combined * 2
        int c = combined * 2;
        int netHours = c;

        return new GeneratedQuestionSpec(
                section,
                section == ExamSection.ADVANCED_APTITUDE ? "Advanced Time, Work & Speed" : topicName(),
                "Pipes & Cisterns with Drain",
                difficulty,
                String.format("Pipe A fills a tank in %d hours, Pipe B fills it in %d hours, and a drain Pipe C empties the full tank in %d hours. If all three are opened together, how many hours will it take to fill the tank?", a, b, c),
                String.format("Combined fill rate of A and B = 1/%d per hr. Subtract drain rate 1/%d -> net rate = 1/%d per hr -> %d hours.", combined, c, netHours, netHours),
                String.format("Step 1: A + B together take %d hours (rate = 1/%d).\nStep 2: Net rate with drain C = 1/%d - 1/%d = 1/%d.\nStep 3: Time to fill = %d hours.",
                        combined, combined, combined, c, netHours, netHours),
                "Net Rate = 1/A + 1/B - 1/C",
                85,
                QuantTopicGenerator.buildUniqueOptions(
                        netHours + " hours",
                        List.of(
                                combined + " hours",
                                (netHours + 4) + " hours",
                                (a + b - c) + " hours"
                        ),
                        rng,
                        " hours"
                )
        );
    }
}
