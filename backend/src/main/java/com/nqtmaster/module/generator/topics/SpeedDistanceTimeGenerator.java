package com.nqtmaster.module.generator.topics;

import com.nqtmaster.module.generator.GeneratedQuestionSpec;
import com.nqtmaster.module.generator.QuantTopicGenerator;
import com.nqtmaster.module.question.DifficultyLevel;
import com.nqtmaster.module.question.ExamSection;
import org.springframework.stereotype.Component;

import java.util.List;
import java.util.Random;

@Component
public class SpeedDistanceTimeGenerator implements QuantTopicGenerator {

    private static final int[][] HARMONIC_SPEEDS = {
            {20, 30, 24},
            {30, 60, 40},
            {40, 60, 48},
            {20, 60, 30},
            {60, 90, 72}
    };

    @Override
    public String topicName() {
        return "Speed, Distance & Time";
    }

    @Override
    public boolean supportsSection(ExamSection section) {
        return section == ExamSection.NUMERICAL || section == ExamSection.ADVANCED_APTITUDE;
    }

    @Override
    public GeneratedQuestionSpec generate(ExamSection section, DifficultyLevel difficulty, Random rng) {
        if (difficulty == DifficultyLevel.EASY) {
            int speedKmh = (rng.nextInt(5) + 2) * 18; // 36, 54, 72, 90, 108 km/h -> exact m/s
            int speedMs = (speedKmh * 5) / 18;
            int timeSec = (rng.nextInt(4) + 2) * 5; // 10..25 s
            int distance = speedMs * timeSec;

            return new GeneratedQuestionSpec(
                    section,
                    topicName(),
                    "Unit Conversion & Distance",
                    difficulty,
                    String.format("A train travels at %d km/h. What distance (in meters) does it cover in %d seconds?", speedKmh, timeSec),
                    String.format("Speed = %d * (5/18) = %d m/s. Distance = %d * %d = %d meters.", speedKmh, speedMs, speedMs, timeSec, distance),
                    String.format("Step 1: Convert km/h to m/s: %d * 5/18 = %d m/s.\nStep 2: Distance = Speed * Time = %d * %d = %d m.",
                            speedKmh, speedMs, speedMs, timeSec, distance),
                    "1 km/h = 5/18 m/s",
                    45,
                    QuantTopicGenerator.buildUniqueOptions(
                            distance + " m",
                            List.of(
                                    (speedKmh * timeSec) + " m",
                                    (distance + 50) + " m",
                                    Math.max(10, distance - 40) + " m"
                            ),
                            rng,
                            " m"
                    )
            );
        }

        int[] triple = HARMONIC_SPEEDS[rng.nextInt(HARMONIC_SPEEDS.length)];
        int s1 = triple[0];
        int s2 = triple[1];
        int avg = triple[2];
        int arithmeticMean = (s1 + s2) / 2;

        return new GeneratedQuestionSpec(
                section,
                section == ExamSection.ADVANCED_APTITUDE ? "Advanced Time, Work & Speed" : topicName(),
                "Average Speed (Harmonic Mean)",
                difficulty,
                String.format("A car travels from City P to City Q at %d km/h and returns along the same route at %d km/h. What is the average speed for the entire round trip?", s1, s2),
                String.format("For equal distances, average speed = 2xy / (x + y) = (2 * %d * %d) / (%d + %d) = %d km/h.", s1, s2, s1, s2, avg),
                String.format("Step 1: Do not take arithmetic mean (%d km/h).\nStep 2: Apply 2 * %d * %d / (%d + %d) = %d km/h.",
                        arithmeticMean, s1, s2, s1, s2, avg),
                "Average Speed = 2 * v1 * v2 / (v1 + v2)",
                65,
                QuantTopicGenerator.buildUniqueOptions(
                        avg + " km/h",
                        List.of(
                                arithmeticMean + " km/h",
                                (avg + 4) + " km/h",
                                (avg - 4) + " km/h"
                        ),
                        rng,
                        " km/h"
                )
        );
    }
}
