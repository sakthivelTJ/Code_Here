package com.nqtmaster.ai;

import com.fasterxml.jackson.databind.ObjectMapper;
import com.nqtmaster.module.ai.AiProviderClient;
import com.nqtmaster.module.ai.dto.GenerateQuestionsRequest;
import com.nqtmaster.module.question.*;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.autoconfigure.web.servlet.AutoConfigureMockMvc;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.http.MediaType;
import org.springframework.security.test.context.support.WithMockUser;
import org.springframework.test.context.ActiveProfiles;
import org.springframework.test.context.bean.override.mockito.MockitoBean;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.test.web.servlet.MvcResult;

import java.math.BigDecimal;
import java.util.List;

import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.anyList;
import static org.mockito.ArgumentMatchers.anyString;
import static org.mockito.Mockito.times;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

@SpringBootTest
@AutoConfigureMockMvc
@ActiveProfiles("test")
class AiGenerationIntegrationTest {

    @Autowired
    private MockMvc mockMvc;

    @Autowired
    private ObjectMapper objectMapper;

    @Autowired
    private QuestionRepository questionRepository;

    @Autowired
    private QuestionCategoryRepository categoryRepository;

    @Autowired
    private QuestionSourceRepository sourceRepository;

    @MockitoBean
    private AiProviderClient aiProviderClient;

    @Test
    @WithMockUser(username = "admin@nqtmaster.local", roles = "ADMIN")
    void offlineFallbackAndValidationPipelineRejectsBadCandidates() throws Exception {
        // 1. Offline fallback
        when(aiProviderClient.isAvailable()).thenReturn(false);
        when(aiProviderClient.providerName()).thenReturn("GOOGLE_GEMINI (test)");

        GenerateQuestionsRequest req = new GenerateQuestionsRequest(
                ExamSection.VERBAL, "Grammar", DifficultyLevel.MEDIUM, 3, SourceType.PATTERN_INSPIRED, true
        );

        mockMvc.perform(post("/api/ai/generate-questions")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(req)))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.status").value("SKIPPED_OFFLINE"));

        // 2. Online batch with 1 valid, 1 independent-solver mismatch, 1 ambiguous
        when(aiProviderClient.isAvailable()).thenReturn(true);

        var validCand = new AiProviderClient.GeneratedCandidate(
                "Grammar", "Subject-Verb Agreement",
                "Each of the software engineers in the team _____ responsible for code reviews.",
                List.of("are", "is", "were", "have been"),
                1,
                "'Each' is a singular indefinite pronoun, requiring the singular verb 'is'.",
                "Step 1: Identify subject 'Each'.\nStep 2: Match singular verb 'is'.",
                "Each/Every + plural noun takes singular verb",
                45
        );

        var mismatchCand = new AiProviderClient.GeneratedCandidate(
                "Vocabulary", "Synonyms",
                "Select the synonym that best matches the word 'Ephemeral' in business writing.",
                List.of("Permanent", "Short-lived", "Rigid", "Mandatory"),
                0, // Wrong claimed index (0 instead of 1)
                "Short-lived means lasting a short time.",
                null,
                null,
                40
        );

        var ambiguousCand = new AiProviderClient.GeneratedCandidate(
                "Grammar", "Modifiers",
                "TODO insert question stem about modifiers and parallel structure.",
                List.of("Option 1", "Option 1", "Option 3", "Option 4"),
                0,
                "Explanation",
                null,
                null,
                40
        );

        when(aiProviderClient.generateBatch(any())).thenReturn(List.of(validCand, mismatchCand, ambiguousCand));
        when(aiProviderClient.solveIndependently(anyString(), anyList()))
                .thenReturn(new AiProviderClient.IndependentSolution(1, "Each takes singular 'is'"))
                .thenReturn(new AiProviderClient.IndependentSolution(1, "Ephemeral means short-lived"))
                .thenReturn(new AiProviderClient.IndependentSolution(0, "Ambiguous"));

        mockMvc.perform(post("/api/ai/generate-questions")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(req)))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.status").value("COMPLETED"))
                .andExpect(jsonPath("$.generatedCount").value(3))
                .andExpect(jsonPath("$.approvedCount").value(1))
                .andExpect(jsonPath("$.rejectedCount").value(2));

        // Verify validation logs recorded
        mockMvc.perform(get("/api/ai/validation-logs"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.length()").value(org.hamcrest.Matchers.greaterThanOrEqualTo(3)));

        // Verify cached AI explanation avoids duplicate API calls
        Question savedQ = seedSampleQuestion();
        when(aiProviderClient.generateStructuredExplanation(anyString(), anyList(), anyString()))
                .thenReturn(new AiProviderClient.ExplanationDraft(
                        "Detailed AI explanation.",
                        "Step 1 -> Step 2",
                        "Quick shortcut",
                        "Alternative approach"
                ));

        mockMvc.perform(post("/api/ai/explanations?questionId=" + savedQ.getId()))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.cached").value(false))
                .andExpect(jsonPath("$.explanationText").value("Detailed AI explanation."));

        mockMvc.perform(post("/api/ai/explanations?questionId=" + savedQ.getId()))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.cached").value(true));

        verify(aiProviderClient, times(1)).generateStructuredExplanation(anyString(), anyList(), anyString());
    }

    @Test
    @WithMockUser(username = "candidate@nqtmaster.local", roles = "CANDIDATE")
    void candidateCanViewPatternsButCannotTriggerAdminAiEndpoints() throws Exception {
        mockMvc.perform(get("/api/ai/patterns"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.length()").value(5));

        GenerateQuestionsRequest req = new GenerateQuestionsRequest(
                ExamSection.VERBAL, "Grammar", DifficultyLevel.EASY, 2, SourceType.AI_GENERATED, true
        );
        mockMvc.perform(post("/api/ai/generate-questions")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(req)))
                .andExpect(status().isForbidden());
    }

    private Question seedSampleQuestion() {
        QuestionCategory cat = categoryRepository.findAll().get(0);
        QuestionSource src = sourceRepository.findBySourceType(SourceType.ADMIN_ADDED).orElseThrow();
        Question q = new Question();
        q.setCategory(cat);
        q.setSource(src);
        q.setSection(ExamSection.VERBAL);
        q.setDifficulty(DifficultyLevel.EASY);
        q.setQuestionType(QuestionType.MCQ);
        q.setStatus(QuestionStatus.APPROVED);
        q.setQuestionText("Sample AI explanation cache verification question text.");
        q.setExplanation("Fallback explanation");
        q.setMarks(BigDecimal.ONE);
        q.setContentHash(QuestionHashUtil.computeContentHash(ExamSection.VERBAL, DifficultyLevel.EASY, q.getQuestionText()));

        QuestionOption o1 = new QuestionOption();
        o1.setOptionLabel("A");
        o1.setOptionText("Alpha");
        o1.setCorrect(true);
        o1.setDisplayOrder(1);

        QuestionOption o2 = new QuestionOption();
        o2.setOptionLabel("B");
        o2.setOptionText("Beta");
        o2.setCorrect(false);
        o2.setDisplayOrder(2);

        q.replaceOptions(List.of(o1, o2));
        return questionRepository.save(q);
    }
}
