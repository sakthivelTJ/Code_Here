package com.nqtmaster.module.generator.topics;

import com.nqtmaster.module.generator.GeneratedQuestionSpec;
import com.nqtmaster.module.generator.QuantTopicGenerator;
import com.nqtmaster.module.question.DifficultyLevel;
import com.nqtmaster.module.question.ExamSection;
import org.springframework.stereotype.Component;

import java.util.List;
import java.util.Random;

@Component
public class PermutationsProbabilityGenerator implements QuantTopicGenerator {

    @Override
    public String topicName() {
        return "Permutations, Combinations & Probability";
    }

    @Override
    public boolean supportsSection(ExamSection section) {
        return section == ExamSection.NUMERICAL || section == ExamSection.ADVANCED_APTITUDE;
    }

    @Override
    public GeneratedQuestionSpec generate(ExamSection section, DifficultyLevel difficulty, Random rng) {
        if (difficulty == DifficultyLevel.EASY || difficulty == DifficultyLevel.MEDIUM) {
            int n = rng.nextInt(4) + 6; // 6..9
            int r = rng.nextInt(2) + 2; // 2 or 3
            long combinations = nCr(n, r);
            long permutations = nPr(n, r);

            return new GeneratedQuestionSpec(
                    section,
                    section == ExamSection.ADVANCED_APTITUDE ? "Advanced Probability & P&C" : topicName(),
                    "Committee Selection",
                    difficulty,
                    String.format("In how many ways can a committee of %d members be selected from %d candidates?", r, n),
                    String.format("Order does not matter, so use C(%d, %d) = %d.", n, r, combinations),
                    String.format("Step 1: Selection uses combinations nCr = n! / (r!(n-r)!).\nStep 2: C(%d, %d) = %d.", n, r, combinations),
                    "nCr = n! / (r! * (n - r)!)",
                    55,
                    QuantTopicGenerator.buildUniqueOptions(
                            combinations + " ways",
                            List.of(
                                    permutations + " ways",
                                    (combinations + r * 3L) + " ways",
                                    Math.max(1, combinations - n) + " ways"
                            ),
                            rng,
                            " ways"
                    )
            );
        }

        // HARD / EXPERT: At least one head/red ball via complement: C(total, k) - C(nonRed, k)
        int red = rng.nextInt(3) + 3;  // 3..5
        int blue = rng.nextInt(3) + 4; // 4..6
        int pick = 3;
        long totalWays = nCr(red + blue, pick);
        long noRedWays = nCr(blue, pick);
        long atLeastOneRed = totalWays - noRedWays;

        return new GeneratedQuestionSpec(
                section,
                section == ExamSection.ADVANCED_APTITUDE ? "Advanced Probability & P&C" : topicName(),
                "Restricted Selection (At Least One)",
                difficulty,
                String.format("A box contains %d red balls and %d blue balls. In how many ways can %d balls be drawn such that at least one ball is red?", red, blue, pick),
                String.format("Total selections = C(%d, 3) = %d. Selections with 0 red (all blue) = C(%d, 3) = %d. Valid ways = %d - %d = %d.",
                        red + blue, totalWays, blue, noRedWays, totalWays, noRedWays, atLeastOneRed),
                String.format("Step 1: Total ways = C(%d, %d) = %d.\nStep 2: All-blue ways = C(%d, %d) = %d.\nStep 3: At least one red = %d - %d = %d.",
                        red + blue, pick, totalWays, blue, pick, noRedWays, totalWays, noRedWays, atLeastOneRed),
                "At least one = Total - None",
                85,
                QuantTopicGenerator.buildUniqueOptions(
                        atLeastOneRed + " ways",
                        List.of(
                                totalWays + " ways",
                                noRedWays + " ways",
                                (red * nCr(blue, pick - 1)) + " ways"
                        ),
                        rng,
                        " ways"
                )
        );
    }

    private static long nCr(int n, int r) {
        if (r > n || r < 0) return 0;
        long res = 1;
        for (int i = 1; i <= r; i++) {
            res = res * (n - i + 1) / i;
        }
        return res;
    }

    private static long nPr(int n, int r) {
        long res = 1;
        for (int i = 0; i < r; i++) {
            res *= (n - i);
        }
        return res;
    }
}
