package com.nqtmaster.ai;

import com.nqtmaster.module.ai.PatternAnalyzerService;
import com.nqtmaster.module.question.DifficultyLevel;
import com.nqtmaster.module.question.ExamSection;
import org.junit.jupiter.api.Test;

import static org.assertj.core.api.Assertions.assertThat;

class PatternAnalyzerServiceUnitTest {

    private final PatternAnalyzerService service = new PatternAnalyzerService();

    @Test
    void returnsProfilesForAllFiveExamSections() {
        var profiles = service.getAllProfiles();
        assertThat(profiles).hasSize(5);
        for (ExamSection section : ExamSection.values()) {
            var p = service.getProfile(section);
            assertThat(p.commonTopics()).isNotEmpty();
            assertThat(p.repeatedStructures()).isNotEmpty();
            assertThat(p.solvingTechniques()).isNotEmpty();
            assertThat(p.difficultyFocus()).isNotBlank();
        }
    }

    @Test
    void includesTopicSpecificGuidanceForAptitudeAndVerbal() {
        String avgGuidance = service.buildPromptGuidance(ExamSection.NUMERICAL, "Averages");
        assertThat(avgGuidance).contains("wrong-entry correction").contains("Quality rule:");

        String idiomGuidance = service.buildPromptGuidance(ExamSection.VERBAL, "4-Blank Idioms");
        assertThat(idiomGuidance).contains("4-blank cohesive");

        String bloodGuidance = service.buildPromptGuidance(ExamSection.REASONING, "Blood Relations");
        assertThat(bloodGuidance).contains("symbol-coded relation expressions");

        String advGuidance = service.buildPromptGuidance(ExamSection.ADVANCED_APTITUDE, "Probability");
        assertThat(advGuidance).contains("stopping-game odds");
    }

    @Test
    void includesStoryAndAlgorithmicGuidanceForCodingProblems() {
        String windowGuidance = service.buildCodingPatternGuidance("Sliding Window & Prefix Sums", DifficultyLevel.MEDIUM);
        assertThat(windowGuidance)
                .contains("Difficulty target (MEDIUM)")
                .contains("continuous subarray sum = K")
                .contains("64-bit");

        String gridGuidance = service.buildCodingPatternGuidance("Matrices & Graphs", DifficultyLevel.HARD);
        assertThat(gridGuidance)
                .contains("Difficulty target (HARD)")
                .contains("4-directional connected component");
    }
}
