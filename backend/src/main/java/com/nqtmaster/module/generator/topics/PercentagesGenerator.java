package com.nqtmaster.module.generator.topics;

import com.nqtmaster.module.generator.GeneratedQuestionSpec;
import com.nqtmaster.module.generator.QuantTopicGenerator;
import com.nqtmaster.module.question.DifficultyLevel;
import com.nqtmaster.module.question.ExamSection;
import org.springframework.stereotype.Component;

import java.math.BigDecimal;
import java.math.RoundingMode;
import java.util.List;
import java.util.Random;

@Component
public class PercentagesGenerator implements QuantTopicGenerator {

    @Override
    public String topicName() {
        return "Percentages";
    }

    @Override
    public boolean supportsSection(ExamSection section) {
        return section == ExamSection.NUMERICAL || section == ExamSection.ADVANCED_APTITUDE;
    }

    @Override
    public GeneratedQuestionSpec generate(ExamSection section, DifficultyLevel difficulty, Random rng) {
        if (difficulty == DifficultyLevel.EASY) {
            int base = (rng.nextInt(9) + 2) * 50; // 100..500
            int pct = (rng.nextInt(6) + 1) * 5;   // 5..30
            int delta = (base * pct) / 100;
            int answer = base + delta;

            return new GeneratedQuestionSpec(
                    section,
                    topicName(),
                    "Direct Percentage Increase",
                    difficulty,
                    String.format("A monthly subscription costs Rs. %d. If the price increases by %d%%, what is the new price?", base, pct),
                    String.format("New price = %d + (%d%% of %d) = %d + %d = Rs. %d.", base, pct, base, base, delta, answer),
                    String.format("Step 1: Increase = %d * %d / 100 = %d.\nStep 2: New price = %d + %d = Rs. %d.", base, pct, delta, base, delta, answer),
                    "New Value = Original * (1 + r/100)",
                    40,
                    QuantTopicGenerator.buildUniqueOptions(
                            "Rs. " + answer,
                            List.of(
                                    "Rs. " + (base + pct),
                                    "Rs. " + (answer + 10),
                                    "Rs. " + (base - delta)
                            ),
                            rng,
                            ""
                    )
            );
        }

        if (difficulty == DifficultyLevel.MEDIUM) {
            // Successive % changes yielding exact 2-decimal or integer net %
            int a = (rng.nextInt(4) + 1) * 10; // 10,20,30,40
            int b = (rng.nextInt(3) + 1) * 10; // 10,20,30
            int net = a - b - (a * b) / 100;
            String ansLabel = formatSignedPercent(net);

            return new GeneratedQuestionSpec(
                    section,
                    topicName(),
                    "Successive Percentage Change",
                    difficulty,
                    String.format("The value of an asset first increases by %d%% and then decreases by %d%%. What is the net percentage change?", a, b),
                    String.format("Using x + y + (xy/100): %d + (-%d) + (%d * -%d / 100) = %s.", a, b, a, b, ansLabel),
                    String.format("Step 1: Let initial value = 100.\nStep 2: After +%d%% -> %d.\nStep 3: After -%d%% -> %d * %.2f = %.0f.\nStep 4: Net change = %s.",
                            a, 100 + a, b, 100 + a, (100 - b) / 100.0, (100 + a) * (100 - b) / 100.0, ansLabel),
                    "Net % = x + y + (xy / 100)",
                    55,
                    QuantTopicGenerator.buildUniqueOptions(
                            ansLabel,
                            List.of(
                                    formatSignedPercent(a - b),
                                    formatSignedPercent(a - b + (a * b) / 100),
                                    formatSignedPercent(-(a * b) / 100)
                            ),
                            rng,
                            "% change"
                    )
            );
        }

        // HARD / EXPERT: Reverse percentage with exact clean denominators
        int[] validIncreases = {25, 60, 20, 50};
        int inc = validIncreases[rng.nextInt(validIncreases.length)];
        // Decrease needed = inc / (100 + inc) * 100
        BigDecimal exactDec = BigDecimal.valueOf(inc * 100L)
                .divide(BigDecimal.valueOf(100L + inc), 2, RoundingMode.HALF_UP);
        String ansStr = stripTrailingZeros(exactDec) + "%";

        int extraInc = difficulty == DifficultyLevel.EXPERT ? (rng.nextInt(2) + 1) * 10 : 0;
        if (extraInc > 0) {
            // Two-stage: price rises by inc%, budget can rise by extraInc%, find consumption cut %
            // Cut % = (inc - extraInc) / (100 + inc) * 100
            int effInc = Math.max(inc, extraInc + 15);
            BigDecimal cut = BigDecimal.valueOf((long) (effInc - extraInc) * 100L)
                    .divide(BigDecimal.valueOf(100L + effInc), 2, RoundingMode.HALF_UP);
            String expertAns = stripTrailingZeros(cut) + "%";
            BigDecimal wrongBase = BigDecimal.valueOf((long) (effInc - extraInc) * 100L)
                    .divide(BigDecimal.valueOf(100L + extraInc), 2, RoundingMode.HALF_UP);

            return new GeneratedQuestionSpec(
                    section,
                    "Complex Percentages & Ratios",
                    "Budget-Constrained Consumption",
                    difficulty,
                    String.format("Fuel price increases by %d%%, while a household can raise its fuel budget by only %d%%. By what percentage must fuel consumption be reduced?", effInc, extraInc),
                    String.format("Required reduction = (%d - %d) / (100 + %d) * 100 = %s.", effInc, extraInc, effInc, expertAns),
                    String.format("Step 1: Let initial price = 100, consumption = 100 (budget = 10000).\nStep 2: New price = %d, allowed budget = %d.\nStep 3: New consumption = %d / %d * 100.\nStep 4: Reduction = %s.",
                            100 + effInc, (100 + extraInc) * 100, (100 + extraInc) * 100, 100 + effInc, expertAns),
                    "Reduction % = (Price% - Budget%) / (100 + Price%) * 100",
                    90,
                    QuantTopicGenerator.buildUniqueOptions(
                            expertAns,
                            List.of(
                                    (effInc - extraInc) + "%",
                                    stripTrailingZeros(wrongBase) + "%",
                                    stripTrailingZeros(cut.add(BigDecimal.valueOf(5))) + "%"
                            ),
                            rng,
                            "%"
                    )
            );
        }

        return new GeneratedQuestionSpec(
                section,
                section == ExamSection.ADVANCED_APTITUDE ? "Complex Percentages & Ratios" : topicName(),
                "Reverse Percentage",
                difficulty,
                String.format("If the price of a commodity rises by %d%%, by what percentage must a family reduce its consumption so that total expenditure remains unchanged?", inc),
                String.format("Reduction %% = (%d / (100 + %d)) * 100 = %s.", inc, inc, ansStr),
                String.format("Step 1: Let initial expenditure = 100.\nStep 2: New cost for same quantity = %d.\nStep 3: Must cut %d out of %d -> (%d/%d)*100 = %s.",
                        100 + inc, inc, 100 + inc, inc, 100 + inc, ansStr),
                "Reduction % = r / (100 + r) * 100",
                70,
                QuantTopicGenerator.buildUniqueOptions(
                        ansStr,
                        List.of(
                                inc + "%",
                                stripTrailingZeros(exactDec.add(BigDecimal.valueOf(5))) + "%",
                                stripTrailingZeros(exactDec.subtract(BigDecimal.valueOf(4)).max(BigDecimal.ONE)) + "%"
                        ),
                        rng,
                        "%"
                )
        );
    }

    private static String formatSignedPercent(int val) {
        if (val == 0) return "0% (No change)";
        return val > 0 ? val + "% increase" : Math.abs(val) + "% decrease";
    }

    private static String stripTrailingZeros(BigDecimal val) {
        BigDecimal stripped = val.stripTrailingZeros();
        return stripped.scale() <= 0 ? stripped.toPlainString() : stripped.toPlainString();
    }
}
