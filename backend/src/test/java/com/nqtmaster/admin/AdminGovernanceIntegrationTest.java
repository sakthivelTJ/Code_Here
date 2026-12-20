package com.nqtmaster.admin;

import com.fasterxml.jackson.databind.JsonNode;
import com.fasterxml.jackson.databind.ObjectMapper;
import com.nqtmaster.module.admin.dto.BatchQuestionIdsRequest;
import com.nqtmaster.module.admin.dto.SystemSettingsDto;
import com.nqtmaster.module.admin.dto.UpdateAdminUserRequest;
import com.nqtmaster.module.admin.dto.UpdateExamSettingsRequest;
import com.nqtmaster.module.exam.ExamMode;
import com.nqtmaster.module.question.*;
import com.nqtmaster.module.user.RoleName;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.autoconfigure.web.servlet.AutoConfigureMockMvc;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.http.MediaType;
import org.springframework.security.test.context.support.WithMockUser;
import org.springframework.test.context.ActiveProfiles;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.test.web.servlet.MvcResult;

import java.math.BigDecimal;
import java.util.List;

import static org.hamcrest.Matchers.greaterThanOrEqualTo;
import static org.hamcrest.Matchers.hasSize;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.*;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

@SpringBootTest
@AutoConfigureMockMvc
@ActiveProfiles("test")
class AdminGovernanceIntegrationTest {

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

    @Test
    @WithMockUser(username = "candidate@nqtmaster.local", roles = "CANDIDATE")
    void candidateIsBlockedFromAdminRoutes() throws Exception {
        mockMvc.perform(get("/api/admin/dashboard"))
                .andExpect(status().isForbidden());
        mockMvc.perform(get("/api/admin/users"))
                .andExpect(status().isForbidden());
        mockMvc.perform(get("/api/admin/settings"))
                .andExpect(status().isForbidden());
    }

    @Test
    @WithMockUser(username = "admin@nqtmaster.local", roles = "ADMIN")
    void adminCanManageUsersExamPacksSettingsAndViewAuditLogs() throws Exception {
        // Register a candidate to manage
        String regJson = """
                {"fullName":"Managed Candidate","email":"managed.cand@example.com","password":"Password@123"}
                """;
        mockMvc.perform(post("/api/auth/register")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(regJson))
                .andExpect(status().isCreated());

        MvcResult usersRes = mockMvc.perform(get("/api/admin/users"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$", hasSize(greaterThanOrEqualTo(1))))
                .andReturn();
        Long managedUserId = objectMapper.readTree(usersRes.getResponse().getContentAsString())
                .get(0).get("id").asLong();

        // Update user enabled flag
        mockMvc.perform(patch("/api/admin/users/" + managedUserId)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(new UpdateAdminUserRequest(false, RoleName.ROLE_CANDIDATE))))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.enabled").value(false));

        // Update system settings
        SystemSettingsDto settingsReq = new SystemSettingsDto(15, 200, true, 0, false, false);
        mockMvc.perform(put("/api/admin/settings")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(settingsReq)))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.minQuestionsPerSectionDifficulty").value(15))
                .andExpect(jsonPath("$.dailyGeminiRequestLimit").value(200))
                .andExpect(jsonPath("$.backgroundGenerationEnabled").value(true));

        // Update exam pack settings
        MvcResult packsRes = mockMvc.perform(get("/api/admin/exam-packs"))
                .andExpect(status().isOk())
                .andReturn();
        JsonNode firstPack = objectMapper.readTree(packsRes.getResponse().getContentAsString()).get(0);
        Long examId = firstPack.get("id").asLong();
        Long secId = firstPack.get("sections").get(0).get("id").asLong();

        UpdateExamSettingsRequest examUpdate = new UpdateExamSettingsRequest(
                examId,
                25,
                ExamMode.REAL_EXAM,
                false,
                true,
                false,
                true,
                List.of(new UpdateExamSettingsRequest.SectionUpdateDto(secId, 8, 12, new BigDecimal("1.50"), BigDecimal.ZERO))
        );

        mockMvc.perform(put("/api/admin/exam-settings/" + examId)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(examUpdate)))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.totalDurationMinutes").value(25))
                .andExpect(jsonPath("$.sections[0].questionCount").value(8));

        // Batch approve a pending question
        Question pending = new Question();
        pending.setCategory(categoryRepository.findAll().get(0));
        pending.setSource(sourceRepository.findBySourceType(SourceType.ADMIN_ADDED).orElseThrow());
        pending.setSection(ExamSection.NUMERICAL);
        pending.setDifficulty(DifficultyLevel.EASY);
        pending.setQuestionType(QuestionType.MCQ);
        pending.setStatus(QuestionStatus.PENDING);
        pending.setQuestionText("Pending admin batch moderation test question.");
        pending.setContentHash(QuestionHashUtil.computeContentHash(ExamSection.NUMERICAL, DifficultyLevel.EASY, pending.getQuestionText()));
        pending = questionRepository.save(pending);

        mockMvc.perform(post("/api/admin/questions/approve")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(new BatchQuestionIdsRequest(List.of(pending.getId())))))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.updatedCount").value(1))
                .andExpect(jsonPath("$.status").value("APPROVED"));

        // Verify dashboard & audit logs recorded all governance actions
        mockMvc.perform(get("/api/admin/dashboard"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.recentAuditLogs", hasSize(greaterThanOrEqualTo(4))));
    }
}
