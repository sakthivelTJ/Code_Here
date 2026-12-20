package com.nqtmaster.module.generator.topics;

import com.nqtmaster.module.generator.GeneratedQuestionSpec;
import com.nqtmaster.module.generator.QuantTopicGenerator;
import com.nqtmaster.module.question.DifficultyLevel;
import com.nqtmaster.module.question.ExamSection;
import org.springframework.stereotype.Component;

import java.util.List;
import java.util.Random;

@Component
public class AveragesAgesGenerator implements QuantTopicGenerator {

    @Override
    public String topicName() {
        return "Averages";
    }

    @Override
    public boolean supportsSection(ExamSection section) {
        return section == ExamSection.NUMERICAL;
    }

    @Override
    public GeneratedQuestionSpec generate(ExamSection section, DifficultyLevel difficulty, Random rng) {
        int count = rng.nextInt(6) + 5; // 5..10
        int avg = rng.nextInt(15) + 20; // 20..34
        int increase = rng.nextInt(3) + 1; // 1..3
        int newMember = avg + (count + 1) * increase;

        return new GeneratedQuestionSpec(
                section,
                topicName(),
                "Group Average Shift",
                difficulty,
                String.format("The average age of %d team members is %d years. When a team lead joins, the average increases by %d year(s). What is the age of the team lead?", count, avg, increase),
                String.format("New sum = %d * %d = %d. Old sum = %d * %d = %d. Lead's age = %d - %d = %d years.",
                        count + 1, avg + increase, (count + 1) * (avg + increase), count, avg, count * avg,
                        (count + 1) * (avg + increase), count * avg, newMember),
                String.format("Step 1: Old total = %d * %d = %d.\nStep 2: New total (%d members) = %d * %d = %d.\nStep 3: Difference = %d years.",
                        count, avg, count * avg, count + 1, count + 1, avg + increase, (count + 1) * (avg + increase), newMember),
                "New Value = Old Avg + (New Count * Avg Increase)",
                50,
                QuantTopicGenerator.buildUniqueOptions(
                        newMember + " years",
                        List.of(
                                (avg + count * increase) + " years",
                                (newMember + 3) + " years",
                                (avg + increase) + " years"
                        ),
                        rng,
                        " years"
                )
        );
    }
}
