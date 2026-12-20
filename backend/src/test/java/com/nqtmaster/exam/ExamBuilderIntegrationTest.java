package com.nqtmaster.exam;

import com.fasterxml.jackson.databind.JsonNode;
import com.fasterxml.jackson.databind.ObjectMapper;
import com.nqtmaster.module.exam.DifficultyFilterMode;
import com.nqtmaster.module.exam.ExamMode;
import com.nqtmaster.module.exam.dto.GenerateExamRequest;
import com.nqtmaster.module.generator.GeneratedQuestionSpec;
import com.nqtmaster.module.generator.QuantGeneratorRegistry;
import com.nqtmaster.module.question.DifficultyLevel;
import com.nqtmaster.module.question.ExamSection;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.autoconfigure.web.servlet.AutoConfigureMockMvc;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.http.MediaType;
import org.springframework.security.test.context.support.WithMockUser;
import org.springframework.test.context.ActiveProfiles;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.test.web.servlet.MvcResult;

import java.util.HashSet;
import java.util.Random;
import java.util.Set;

import static org.assertj.core.api.Assertions.assertThat;
import static org.hamcrest.Matchers.greaterThanOrEqualTo;
import static org.hamcrest.Matchers.hasSize;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

@SpringBootTest
@AutoConfigureMockMvc
@ActiveProfiles("test")
class ExamBuilderIntegrationTest {

    @Autowired
    private MockMvc mockMvc;

    @Autowired
    private ObjectMapper objectMapper;

    @Autowired
    private QuantGeneratorRegistry quantGeneratorRegistry;

    @Test
    void quantGeneratorsAreDeterministicWithSameSeedAndProduceUniqueOptions() {
        GeneratedQuestionSpec first = quantGeneratorRegistry.generateSpec(
                ExamSection.NUMERICAL, DifficultyLevel.MEDIUM, null, new Random(42L)
        );
        GeneratedQuestionSpec second = quantGeneratorRegistry.generateSpec(
                ExamSection.NUMERICAL, DifficultyLevel.MEDIUM, null, new Random(42L)
        );

        assertThat(first.questionText()).isEqualTo(second.questionText());
        assertThat(first.options()).hasSize(4);
        assertThat(first.options().stream().filter(GeneratedQuestionSpec.OptionSpec::correct).count()).isEqualTo(1);
        assertThat(first.options().stream().map(GeneratedQuestionSpec.OptionSpec::text).distinct().count()).isEqualTo(4);
    }

    @Test
    @WithMockUser(username = "builder.test@example.com", roles = "CANDIDATE")
    void generateRandomizedExamProducesFreshUnseenQuestionsWithoutAnswerExposure() throws Exception {
        // Ensure candidate exists via register endpoint first
        String regJson = """
                {"fullName":"Builder Tester","email":"builder.test@example.com","password":"Password@123"}
                """;
        mockMvc.perform(post("/api/auth/register")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(regJson))
                .andExpect(status().isCreated());

        // List exam packs
        mockMvc.perform(get("/api/exams"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$", hasSize(greaterThanOrEqualTo(2))));

        // Invalid custom percentages must fail with 400
        GenerateExamRequest badPctReq = new GenerateExamRequest(
                "QUICK_MOCK", ExamMode.REAL_EXAM, DifficultyFilterMode.CUSTOM,
                50, 50, 10, 0, null, null, null, null, 100L
        );
        mockMvc.perform(post("/api/exams/generate")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(badPctReq)))
                .andExpect(status().isBadRequest());

        // Generate attempt #1
        GenerateExamRequest req1 = new GenerateExamRequest(
                "QUICK_MOCK", ExamMode.REAL_EXAM, DifficultyFilterMode.MIXED,
                null, null, null, null, null, null, null, 10, 101L
        );
        MvcResult res1 = mockMvc.perform(post("/api/exams/generate")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(req1)))
                .andExpect(status().isCreated())
                .andExpect(jsonPath("$.attempt.totalQuestions").value(10))
                .andExpect(jsonPath("$.attempt.randomSeed").value(101))
                .andExpect(jsonPath("$.questions", hasSize(10)))
                .andReturn();

        JsonNode tree1 = objectMapper.readTree(res1.getResponse().getContentAsString());
        Long attemptId1 = tree1.get("attempt").get("attemptId").asLong();
        Set<Long> qIds1 = new HashSet<>();
        for (JsonNode qNode : tree1.get("questions")) {
            qIds1.add(qNode.get("questionId").asLong());
            // Verify answer keys are never exposed in exam payload
            assertThat(qNode.has("explanation")).isFalse();
            assertThat(qNode.get("options").get(0).has("correct")).isFalse();
        }
        assertThat(qIds1).hasSize(10); // zero duplicates within attempt

        // Fetch saved attempt questions
        mockMvc.perform(get("/api/exams/" + attemptId1 + "/questions"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.questions", hasSize(10)));

        // Generate attempt #2 -> should generate fresh unseen questions
        GenerateExamRequest req2 = new GenerateExamRequest(
                "QUICK_MOCK", ExamMode.REAL_EXAM, DifficultyFilterMode.MIXED,
                null, null, null, null, null, null, null, 10, 202L
        );
        MvcResult res2 = mockMvc.perform(post("/api/exams/generate")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(req2)))
                .andExpect(status().isCreated())
                .andExpect(jsonPath("$.questions", hasSize(10)))
                .andReturn();

        JsonNode tree2 = objectMapper.readTree(res2.getResponse().getContentAsString());
        Set<Long> qIds2 = new HashSet<>();
        for (JsonNode qNode : tree2.get("questions")) {
            qIds2.add(qNode.get("questionId").asLong());
        }
        assertThat(qIds2).hasSize(10);
        // Should not repeat questions from attempt #1
        Set<Long> overlap = new HashSet<>(qIds1);
        overlap.retainAll(qIds2);
        assertThat(overlap).isEmpty();
    }
}
