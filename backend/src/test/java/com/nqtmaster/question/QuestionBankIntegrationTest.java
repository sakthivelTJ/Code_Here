package com.nqtmaster.question;

import com.fasterxml.jackson.databind.ObjectMapper;
import com.nqtmaster.module.question.*;
import com.nqtmaster.module.question.dto.CreateQuestionRequest;
import com.nqtmaster.module.question.dto.QuestionOptionRequest;
import com.nqtmaster.module.question.dto.UpdateStatusRequest;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.autoconfigure.web.servlet.AutoConfigureMockMvc;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.http.MediaType;
import org.springframework.mock.web.MockMultipartFile;
import org.springframework.security.test.context.support.WithMockUser;
import org.springframework.test.context.ActiveProfiles;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.test.web.servlet.MvcResult;

import java.math.BigDecimal;
import java.nio.charset.StandardCharsets;
import java.util.List;

import static org.hamcrest.Matchers.*;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.*;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.*;

@SpringBootTest
@AutoConfigureMockMvc
@ActiveProfiles("test")
class QuestionBankIntegrationTest {

    @Autowired
    private MockMvc mockMvc;

    @Autowired
    private ObjectMapper objectMapper;

    @Autowired
    private QuestionService questionService;

    @Test
    @WithMockUser(username = "admin@nqtmaster.local", roles = "ADMIN")
    void adminCrudDuplicateProtectionAndCandidateMasking() throws Exception {
        CreateQuestionRequest req = new CreateQuestionRequest(
                ExamSection.NUMERICAL,
                "Percentages",
                "Successive & Reverse Percentages",
                DifficultyLevel.MEDIUM,
                QuestionType.MCQ,
                SourceType.ADMIN_ADDED,
                QuestionStatus.PENDING,
                "If a number is increased by 25%, by what percent must it be decreased to return to the original value?",
                "Reverse percentage decrease = 25 / 125 * 100 = 20%.",
                "Step 1: Let original = 100. New = 125.\nStep 2: Decrease = 25/125 = 20%.",
                "x / (100 + x) * 100",
                60,
                BigDecimal.ONE,
                BigDecimal.ZERO,
                List.of(
                        new QuestionOptionRequest("15%", false),
                        new QuestionOptionRequest("20%", true),
                        new QuestionOptionRequest("25%", false),
                        new QuestionOptionRequest("30%", false)
                )
        );

        MvcResult created = mockMvc.perform(post("/api/questions")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(req)))
                .andExpect(status().isCreated())
                .andExpect(jsonPath("$.status").value("PENDING"))
                .andExpect(jsonPath("$.options[1].correct").value(true))
                .andExpect(jsonPath("$.explanation").isNotEmpty())
                .andReturn();

        Long createdId = objectMapper.readTree(created.getResponse().getContentAsString()).get("id").asLong();

        // Duplicate must return 409 Conflict
        mockMvc.perform(post("/api/questions")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(req)))
                .andExpect(status().isConflict());

        // Approve the question
        mockMvc.perform(patch("/api/questions/" + createdId + "/status")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(new UpdateStatusRequest(QuestionStatus.APPROVED))))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.status").value("APPROVED"));

        // Verify stats and categories work
        mockMvc.perform(get("/api/questions/stats"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.totalApproved", greaterThanOrEqualTo(1)));

        mockMvc.perform(get("/api/questions/categories"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$", hasSize(greaterThanOrEqualTo(1))));

        // Update question
        CreateQuestionRequest updatedReq = new CreateQuestionRequest(
                ExamSection.NUMERICAL,
                "Percentages",
                "Successive & Reverse Percentages",
                DifficultyLevel.HARD,
                QuestionType.MCQ,
                SourceType.ADMIN_ADDED,
                QuestionStatus.APPROVED,
                "If a salary increases by 25%, by what percent must it be cut to restore the original salary?",
                "25 / 125 = 20%.",
                null,
                null,
                75,
                new BigDecimal("2.00"),
                BigDecimal.ZERO,
                List.of(
                        new QuestionOptionRequest("18%", false),
                        new QuestionOptionRequest("20%", true),
                        new QuestionOptionRequest("22%", false),
                        new QuestionOptionRequest("25%", false)
                )
        );

        mockMvc.perform(put("/api/questions/" + createdId)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(updatedReq)))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.difficulty").value("HARD"))
                .andExpect(jsonPath("$.marks").value(2.0));

        // Delete question
        mockMvc.perform(delete("/api/questions/" + createdId))
                .andExpect(status().isNoContent());
    }

    @Test
    @WithMockUser(username = "candidate@nqtmaster.local", roles = "CANDIDATE")
    void candidateCannotMutateAndCannotSeeAnswerKeys() throws Exception {
        CreateQuestionRequest req = new CreateQuestionRequest(
                ExamSection.VERBAL,
                "Vocabulary",
                "Synonyms & Antonyms",
                DifficultyLevel.EASY,
                QuestionType.MCQ,
                SourceType.ADMIN_ADDED,
                QuestionStatus.APPROVED,
                "Choose the synonym for 'Pragmatic'.",
                "Practical",
                null,
                null,
                40,
                BigDecimal.ONE,
                BigDecimal.ZERO,
                List.of(
                        new QuestionOptionRequest("Practical", true),
                        new QuestionOptionRequest("Idealistic", false)
                )
        );

        questionService.createQuestion(req, "admin@nqtmaster.local");

        mockMvc.perform(post("/api/questions")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(req)))
                .andExpect(status().isForbidden());

        mockMvc.perform(get("/api/questions"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.content[0].explanation").value(nullValue()))
                .andExpect(jsonPath("$.content[0].options[0].correct").value(nullValue()));
    }

    @Test
    @WithMockUser(username = "admin@nqtmaster.local", roles = "ADMIN")
    void csvAndJsonImportShouldImportValidAndSkipDuplicates() throws Exception {
        String csvContent = """
                section,topic,subtopic,difficulty,questionText,optionA,optionB,optionC,optionD,correctOption,explanation,expectedTimeSeconds,marks,sourceType
                REASONING,Coding-Decoding,Letter & Symbol Mapping,EASY,"If CAT is coded as 24, what is DOG coded as using sum of alphabetical positions?",24,26,28,30,B,"D=4, O=15, G=7 => 4+15+7 = 26.",45,1.00,ADMIN_ADDED
                REASONING,Coding-Decoding,Letter & Symbol Mapping,EASY,"If CAT is coded as 24, what is DOG coded as using sum of alphabetical positions?",24,26,28,30,B,"Duplicate row should be skipped.",45,1.00,ADMIN_ADDED
                NUMERICAL,Averages,Weighted Averages,BAD_DIFF,"Invalid difficulty row should fail cleanly.",10,20,30,40,A,"Bad row",60,1.00,ADMIN_ADDED
                """;

        MockMultipartFile file = new MockMultipartFile(
                "file",
                "questions.csv",
                "text/csv",
                csvContent.getBytes(StandardCharsets.UTF_8)
        );

        mockMvc.perform(multipart("/api/questions/import/csv").file(file))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.totalReceived").value(3))
                .andExpect(jsonPath("$.importedCount").value(1))
                .andExpect(jsonPath("$.skippedDuplicateCount").value(1))
                .andExpect(jsonPath("$.failedCount").value(1));
    }
}
