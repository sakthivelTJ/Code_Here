package com.nqtmaster.module.ai;

import com.nqtmaster.module.question.ExamSection;
import org.springframework.stereotype.Service;

import java.util.List;

@Service
public class PatternAnalyzerService {

    public record PatternProfile(
            ExamSection section,
            List<String> commonTopics,
            List<String> repeatedStructures,
            List<String> solvingTechniques,
            String difficultyFocus,
            String disclaimer
    ) {
    }

    private static final String DISCLAIMER =
            "Derived from publicly available sample patterns for original practice question design; generated questions are not real past exam questions.";

    public List<PatternProfile> getAllProfiles() {
        return List.of(
                getProfile(ExamSection.NUMERICAL),
                getProfile(ExamSection.VERBAL),
                getProfile(ExamSection.REASONING),
                getProfile(ExamSection.ADVANCED_APTITUDE),
                getProfile(ExamSection.CODING)
        );
    }

    public PatternProfile getProfile(ExamSection section) {
        return switch (section) {
            case NUMERICAL -> new PatternProfile(
                    ExamSection.NUMERICAL,
                    List.of("Percentages & Reverse %", "Profit, Loss & Discounts", "Time & Work / Pipes", "Speed, Distance & Trains", "Mixtures & Ratios", "SI/CI & Data Interpretation"),
                    List.of("Successive % changes", "2-pipe + drain net rate", "Harmonic average speed", "Weighted table DI comparisons"),
                    List.of("LCM unit-work method", "Base-100 assumption", "Ratio multiplier shortcuts"),
                    "45-75s direct & two-step calculations",
                    DISCLAIMER
            );
            case VERBAL -> new PatternProfile(
                    ExamSection.VERBAL,
                    List.of("Reading Comprehension", "Error Spotting & Grammar", "Sentence Correction", "Para-jumbles", "Cloze & Vocabulary"),
                    List.of("Subject-verb proximity traps", "Preposition & tense consistency", "4-sentence logical ordering", "Inference from short business passages"),
                    List.of("Eliminate modifier mismatches", "Track pronoun antecedents & transition connectors"),
                    "35-60s contextual accuracy",
                    DISCLAIMER
            );
            case REASONING -> new PatternProfile(
                    ExamSection.REASONING,
                    List.of("Number & Letter Series", "Coding-Decoding", "Syllogisms", "Blood Relations", "Seating Arrangements", "Data Sufficiency"),
                    List.of("Alternating or 2nd-order difference series", "Circular/linear constraint grids", "2-statement data sufficiency"),
                    List.of("Venn diagrams for syllogisms", "Directional coordinate tracking", "Check Statement I & II independently first"),
                    "45-90s structured deduction",
                    DISCLAIMER
            );
            case ADVANCED_APTITUDE -> new PatternProfile(
                    ExamSection.ADVANCED_APTITUDE,
                    List.of("Complex Percentages & Ratios", "Multi-stage Time/Work/Speed", "Restricted P&C & Conditional Probability", "Multi-variable Puzzles"),
                    List.of("Variable efficiency shifts", "Complementary counting ('at least one')", "Multi-constraint ratio equations"),
                    List.of("Complement counting", "Invariant conservation in mixtures", "Ratio chaining"),
                    "75-120s multi-step reasoning",
                    DISCLAIMER
            );
            case CODING -> new PatternProfile(
                    ExamSection.CODING,
                    List.of("Arrays & Hashing", "Sliding Window & Prefix Sums", "Strings & Frequency Maps", "Binary Search & Greedy", "Dynamic Programming & BFS/DFS"),
                    List.of("Subarray sum with negatives", "Duplicate-pair counting", "Frequency/anagram constraints", "Matrix traversal"),
                    List.of("Prefix-sum + HashMap", "Two pointers after sorting", "64-bit integer overflow prevention"),
                    "15-45 min optimal O(N)/O(N log N) solutions",
                    DISCLAIMER
            );
        };
    }

    public String buildPromptGuidance(ExamSection section) {
        PatternProfile p = getProfile(section);
        return "Common structures: " + String.join("; ", p.repeatedStructures())
                + ". Preferred techniques: " + String.join("; ", p.solvingTechniques())
                + ". Target pacing: " + p.difficultyFocus();
    }
}
