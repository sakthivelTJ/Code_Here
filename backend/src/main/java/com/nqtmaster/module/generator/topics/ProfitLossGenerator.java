package com.nqtmaster.module.generator.topics;

import com.nqtmaster.module.generator.GeneratedQuestionSpec;
import com.nqtmaster.module.generator.QuantTopicGenerator;
import com.nqtmaster.module.question.DifficultyLevel;
import com.nqtmaster.module.question.ExamSection;
import org.springframework.stereotype.Component;

import java.util.List;
import java.util.Random;

@Component
public class ProfitLossGenerator implements QuantTopicGenerator {

    @Override
    public String topicName() {
        return "Profit & Loss";
    }

    @Override
    public boolean supportsSection(ExamSection section) {
        return section == ExamSection.NUMERICAL || section == ExamSection.ADVANCED_APTITUDE;
    }

    @Override
    public GeneratedQuestionSpec generate(ExamSection section, DifficultyLevel difficulty, Random rng) {
        if (difficulty == DifficultyLevel.EASY) {
            int cp = (rng.nextInt(12) + 4) * 50; // 200..750
            int profitPct = (rng.nextInt(5) + 1) * 10; // 10..50
            int sp = cp + (cp * profitPct) / 100;

            return new GeneratedQuestionSpec(
                    section,
                    topicName(),
                    "Cost & Selling Price",
                    difficulty,
                    String.format("A trader buys an item for Rs. %d and sells it at a profit of %d%%. What is the selling price?", cp, profitPct),
                    String.format("SP = %d * (1 + %d/100) = Rs. %d.", cp, profitPct, sp),
                    String.format("Step 1: Profit = %d%% of %d = Rs. %d.\nStep 2: SP = %d + %d = Rs. %d.",
                            profitPct, cp, (cp * profitPct) / 100, cp, (cp * profitPct) / 100, sp),
                    "SP = CP * (100 + Profit%) / 100",
                    40,
                    QuantTopicGenerator.buildUniqueOptions(
                            "Rs. " + sp,
                            List.of(
                                    "Rs. " + (cp + profitPct),
                                    "Rs. " + (sp + 25),
                                    "Rs. " + (cp - (cp * profitPct) / 100)
                            ),
                            rng,
                            ""
                    )
            );
        }

        // Markup + discount -> net profit % (exact integer)
        int markup = (rng.nextInt(4) + 2) * 10; // 20, 30, 40, 50
        int discount = (rng.nextInt(2) + 1) * 10; // 10, 20
        int netProfit = markup - discount - (markup * discount) / 100;
        String ans = netProfit + "%";

        int wrongSum = markup - discount;
        int wrongAdd = markup - discount + (markup * discount) / 100;

        return new GeneratedQuestionSpec(
                section,
                section == ExamSection.ADVANCED_APTITUDE ? "Complex Percentages & Ratios" : topicName(),
                "Markup & Successive Discount",
                difficulty,
                String.format("A shopkeeper marks goods %d%% above cost price and offers a discount of %d%%. What is the actual profit percentage?", markup, discount),
                String.format("Let CP = 100. MP = %d. SP = %d * %.2f = %d. Profit = %d%%.",
                        100 + markup, 100 + markup, (100 - discount) / 100.0, 100 + netProfit, netProfit),
                String.format("Step 1: Assume CP = 100 -> MP = %d.\nStep 2: Discount = %d%% of %d = %d.\nStep 3: SP = %d -> Profit = %d%%.",
                        100 + markup, discount, 100 + markup, (100 + markup) * discount / 100, 100 + netProfit, netProfit),
                "Profit% = Markup% - Discount% - (Markup*Discount)/100",
                difficulty == DifficultyLevel.MEDIUM ? 60 : 80,
                QuantTopicGenerator.buildUniqueOptions(
                        ans,
                        List.of(wrongSum + "%", wrongAdd + "%", (netProfit + 4) + "%"),
                        rng,
                        "%"
                )
        );
    }
}
