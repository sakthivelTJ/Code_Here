package com.nqtmaster.module.generator.topics;

import com.nqtmaster.module.generator.GeneratedQuestionSpec;
import com.nqtmaster.module.generator.QuantTopicGenerator;
import com.nqtmaster.module.question.DifficultyLevel;
import com.nqtmaster.module.question.ExamSection;
import org.springframework.stereotype.Component;

import java.util.List;
import java.util.Random;

@Component
public class SimpleCompoundInterestGenerator implements QuantTopicGenerator {

    @Override
    public String topicName() {
        return "Simple & Compound Interest";
    }

    @Override
    public boolean supportsSection(ExamSection section) {
        return section == ExamSection.NUMERICAL || section == ExamSection.ADVANCED_APTITUDE;
    }

    @Override
    public GeneratedQuestionSpec generate(ExamSection section, DifficultyLevel difficulty, Random rng) {
        int rate = (rng.nextInt(3) + 1) * 5 + 5; // 10, 15, 20
        int principal = (rng.nextInt(5) + 2) * 1000; // 2000..6000

        if (difficulty == DifficultyLevel.EASY) {
            int years = rng.nextInt(3) + 2; // 2..4
            int si = (principal * rate * years) / 100;
            return new GeneratedQuestionSpec(
                    section,
                    topicName(),
                    "Simple Interest",
                    difficulty,
                    String.format("Find the simple interest on Rs. %d at %d%% per annum for %d years.", principal, rate, years),
                    String.format("SI = (%d * %d * %d) / 100 = Rs. %d.", principal, rate, years, si),
                    String.format("Step 1: Apply SI = (P * R * T) / 100.\nStep 2: (%d * %d * %d) / 100 = Rs. %d.", principal, rate, years, si),
                    "SI = (P * R * T) / 100",
                    40,
                    QuantTopicGenerator.buildUniqueOptions(
                            "Rs. " + si,
                            List.of(
                                    "Rs. " + (si + principal / 10),
                                    "Rs. " + (si / years),
                                    "Rs. " + (principal + si)
                            ),
                            rng,
                            ""
                    )
            );
        }

        // CI - SI difference for 2 years = P * (R/100)^2
        int diff = (principal * rate * rate) / 10000;
        return new GeneratedQuestionSpec(
                section,
                topicName(),
                "CI vs SI Difference (2 Years)",
                difficulty,
                String.format("What is the difference between compound interest and simple interest on Rs. %d at %d%% per annum for 2 years (compounded annually)?", principal, rate),
                String.format("For 2 years, CI - SI = P * (R / 100)^2 = %d * (%d/100)^2 = Rs. %d.", principal, rate, diff),
                String.format("Step 1: Yearly SI = %d%% of %d = %d.\nStep 2: Extra interest in Year 2 = %d%% of %d = Rs. %d.",
                        rate, principal, (principal * rate) / 100, rate, (principal * rate) / 100, diff),
                "2-year (CI - SI) = P * (R/100)^2",
                65,
                QuantTopicGenerator.buildUniqueOptions(
                        "Rs. " + diff,
                        List.of(
                                "Rs. " + (diff * 2),
                                "Rs. " + (diff + 20),
                                "Rs. " + Math.max(5, diff - 15)
                        ),
                        rng,
                        ""
                )
        );
    }
}
