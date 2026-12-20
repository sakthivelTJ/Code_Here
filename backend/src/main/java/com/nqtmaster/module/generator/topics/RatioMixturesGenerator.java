package com.nqtmaster.module.generator.topics;

import com.nqtmaster.module.generator.GeneratedQuestionSpec;
import com.nqtmaster.module.generator.QuantTopicGenerator;
import com.nqtmaster.module.question.DifficultyLevel;
import com.nqtmaster.module.question.ExamSection;
import org.springframework.stereotype.Component;

import java.util.List;
import java.util.Random;

@Component
public class RatioMixturesGenerator implements QuantTopicGenerator {

    @Override
    public String topicName() {
        return "Ratio & Proportion";
    }

    @Override
    public boolean supportsSection(ExamSection section) {
        return section == ExamSection.NUMERICAL || section == ExamSection.ADVANCED_APTITUDE;
    }

    @Override
    public GeneratedQuestionSpec generate(ExamSection section, DifficultyLevel difficulty, Random rng) {
        int a = rng.nextInt(3) + 2; // 2..4
        int b = a + rng.nextInt(3) + 1; // 3..7
        int mult = (rng.nextInt(4) + 2) * 5; // 10..25
        int total = (a + b) * mult;

        if (difficulty == DifficultyLevel.EASY) {
            int shareB = b * mult;
            return new GeneratedQuestionSpec(
                    section,
                    topicName(),
                    "Ratio Sharing",
                    difficulty,
                    String.format("Rs. %d is divided between A and B in the ratio %d:%d. What is B's share?", total, a, b),
                    String.format("Total parts = %d + %d = %d. B's share = (%d / %d) * %d = Rs. %d.", a, b, a + b, b, a + b, total, shareB),
                    String.format("Step 1: Sum of ratio parts = %d.\nStep 2: Value of 1 part = %d / %d = %d.\nStep 3: B's share = %d * %d = Rs. %d.",
                            a + b, total, a + b, mult, b, mult, shareB),
                    "Share = (Part / Sum of Parts) * Total",
                    40,
                    QuantTopicGenerator.buildUniqueOptions(
                            "Rs. " + shareB,
                            List.of(
                                    "Rs. " + (a * mult),
                                    "Rs. " + (shareB + mult),
                                    "Rs. " + (total / 2)
                            ),
                            rng,
                            ""
                    )
            );
        }

        // Mixture addition: milk:water = b:a, total = (a+b)*mult liters. Add water to make ratio 1:1 -> added = (b - a)*mult
        int milk = b * mult;
        int water = a * mult;
        int addedWater = milk - water;

        return new GeneratedQuestionSpec(
                section,
                section == ExamSection.ADVANCED_APTITUDE ? "Complex Percentages & Ratios" : topicName(),
                "Mixtures & Dilution",
                difficulty,
                String.format("A %d-liter mixture contains milk and water in the ratio %d:%d. How many liters of water must be added so that milk and water become equal (1:1)?", total, b, a),
                String.format("Initially milk = %d L and water = %d L. To make them equal, add %d - %d = %d L of water.", milk, water, milk, water, addedWater),
                String.format("Step 1: Total parts = %d + %d = %d -> 1 part = %d L.\nStep 2: Milk = %d L, Water = %d L.\nStep 3: Water needed = %d - %d = %d L.",
                        b, a, a + b, mult, milk, water, milk, water, addedWater),
                "Compare conserved component (milk) across ratios",
                65,
                QuantTopicGenerator.buildUniqueOptions(
                        addedWater + " liters",
                        List.of(
                                (addedWater + mult) + " liters",
                                water + " liters",
                                Math.max(1, addedWater - 5) + " liters"
                        ),
                        rng,
                        " liters"
                )
        );
    }
}
