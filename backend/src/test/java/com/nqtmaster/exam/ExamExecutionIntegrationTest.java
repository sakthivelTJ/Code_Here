package com.nqtmaster.exam;

import com.fasterxml.jackson.databind.JsonNode;
import com.fasterxml.jackson.databind.ObjectMapper;
import com.nqtmaster.module.coding.CodeExecutionClient;
import com.nqtmaster.module.coding.CodingLanguage;
import com.nqtmaster.module.coding.CodingVerdict;
import com.nqtmaster.module.coding.dto.RunOrSubmitCodeRequest;
import com.nqtmaster.module.exam.DifficultyFilterMode;
import com.nqtmaster.module.exam.ExamMode;
import com.nqtmaster.module.exam.ProctorEventType;
import com.nqtmaster.module.exam.dto.GenerateExamRequest;
import com.nqtmaster.module.exam.dto.ProctorEventRequest;
import com.nqtmaster.module.exam.dto.SaveResponseRequest;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.autoconfigure.web.servlet.AutoConfigureMockMvc;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.http.MediaType;
import org.springframework.test.context.ActiveProfiles;
import org.springframework.test.context.bean.override.mockito.MockitoBean;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.test.web.servlet.MvcResult;

import static org.assertj.core.api.Assertions.assertThat;
import static org.hamcrest.Matchers.*;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.when;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

@SpringBootTest
@AutoConfigureMockMvc
@ActiveProfiles("test")
class ExamExecutionIntegrationTest {

    @Autowired
    private MockMvc mockMvc;

    @Autowired
    private ObjectMapper objectMapper;

    @MockitoBean
    private CodeExecutionClient codeExecutionClient;

    private String registerAndGetToken(String email) throws Exception {
        String regJson = String.format(
                "{\"fullName\":\"Exam Runner Tester\",\"email\":\"%s\",\"password\":\"Password@123\"}",
                email
        );
        MvcResult res = mockMvc.perform(post("/api/auth/register")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(regJson))
                .andExpect(status().isCreated())
                .andReturn();
        return objectMapper.readTree(res.getResponse().getContentAsString()).get("accessToken").asText();
    }

    @Test
    void fullRealExamLifecycleStartAutoSaveRecoveryProctorAndSubmit() throws Exception {
        String token = registerAndGetToken("runner.real@example.com");

        GenerateExamRequest genReq = new GenerateExamRequest(
                "QUICK_MOCK", ExamMode.REAL_EXAM, DifficultyFilterMode.MIXED,
                null, null, null, null, null, null, null, 4, 555L
        );
        MvcResult genRes = mockMvc.perform(post("/api/exams/generate")
                        .header("Authorization", "Bearer " + token)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(genReq)))
                .andExpect(status().isCreated())
                .andReturn();

        Long attemptId = objectMapper.readTree(genRes.getResponse().getContentAsString())
                .get("attempt").get("attemptId").asLong();

        // Start exam
        MvcResult startRes = mockMvc.perform(post("/api/exams/" + attemptId + "/start")
                        .header("Authorization", "Bearer " + token))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.status").value("IN_PROGRESS"))
                .andExpect(jsonPath("$.remainingSeconds", greaterThan(0)))
                .andExpect(jsonPath("$.questions", hasSize(4)))
                .andReturn();

        JsonNode startTree = objectMapper.readTree(startRes.getResponse().getContentAsString());
        Long eq1Id = startTree.get("questions").get(0).get("examQuestionId").asLong();
        Long eq1Opt1 = startTree.get("questions").get(0).get("options").get(0).get("optionId").asLong();
        Long eq2Id = startTree.get("questions").get(1).get("examQuestionId").asLong();

        // Results must be blocked before submit
        mockMvc.perform(get("/api/exams/" + attemptId + "/results")
                        .header("Authorization", "Bearer " + token))
                .andExpect(status().isBadRequest());

        // Save response even with checkAnswer=true -> Real Exam must NOT return practiceFeedback
        SaveResponseRequest save1 = new SaveResponseRequest(eq1Id, eq1Opt1, false, true, 18, true);
        mockMvc.perform(post("/api/exams/" + attemptId + "/responses")
                        .header("Authorization", "Bearer " + token)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(save1)))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.selectedOptionId").value(eq1Opt1))
                .andExpect(jsonPath("$.practiceFeedback").value(nullValue()));

        // Mark Q2 for review without selecting option
        SaveResponseRequest save2 = new SaveResponseRequest(eq2Id, null, true, true, 9, false);
        mockMvc.perform(post("/api/exams/" + attemptId + "/responses")
                        .header("Authorization", "Bearer " + token)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(save2)))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.markedForReview").value(true));

        // Log proctor events
        mockMvc.perform(post("/api/exams/" + attemptId + "/proctor-events")
                        .header("Authorization", "Bearer " + token)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(new ProctorEventRequest(ProctorEventType.TAB_SWITCH, "Hidden tab"))))
                .andExpect(status().isNoContent());

        // Refresh recovery via /start -> returns savedResponses & proctor count
        mockMvc.perform(post("/api/exams/" + attemptId + "/start")
                        .header("Authorization", "Bearer " + token))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.tabSwitchCount").value(1))
                .andExpect(jsonPath("$.savedResponses", hasSize(2)));

        // Submit exam
        MvcResult submitRes = mockMvc.perform(post("/api/exams/" + attemptId + "/submit")
                        .header("Authorization", "Bearer " + token))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.status").value("SUBMITTED"))
                .andExpect(jsonPath("$.totalQuestions").value(4))
                .andExpect(jsonPath("$.attemptedCount").value(1))
                .andExpect(jsonPath("$.skippedCount").value(3))
                .andExpect(jsonPath("$.tabSwitchCount").value(1))
                .andExpect(jsonPath("$.proctorEvents", hasSize(1)))
                .andExpect(jsonPath("$.questionReviews", hasSize(4)))
                .andReturn();

        JsonNode submitTree = objectMapper.readTree(submitRes.getResponse().getContentAsString());
        assertThat(submitTree.get("questionReviews").get(0).get("explanation").asText()).isNotBlank();
    }

    @Test
    void practiceModeReturnsImmediateFeedback() throws Exception {
        String token = registerAndGetToken("runner.practice@example.com");

        GenerateExamRequest genReq = new GenerateExamRequest(
                "TOPIC_PRACTICE", ExamMode.PRACTICE, DifficultyFilterMode.EASY,
                null, null, null, null, null, null, null, 2, 666L
        );
        MvcResult genRes = mockMvc.perform(post("/api/exams/generate")
                        .header("Authorization", "Bearer " + token)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(genReq)))
                .andExpect(status().isCreated())
                .andReturn();

        Long attemptId = objectMapper.readTree(genRes.getResponse().getContentAsString())
                .get("attempt").get("attemptId").asLong();

        MvcResult startRes = mockMvc.perform(post("/api/exams/" + attemptId + "/start")
                        .header("Authorization", "Bearer " + token))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.expiresAt").value(nullValue()))
                .andReturn();

        JsonNode startTree = objectMapper.readTree(startRes.getResponse().getContentAsString());
        Long eq1Id = startTree.get("questions").get(0).get("examQuestionId").asLong();
        Long eq1Opt1 = startTree.get("questions").get(0).get("options").get(0).get("optionId").asLong();

        SaveResponseRequest checkReq = new SaveResponseRequest(eq1Id, eq1Opt1, false, true, 12, true);
        mockMvc.perform(post("/api/exams/" + attemptId + "/responses")
                        .header("Authorization", "Bearer " + token)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(checkReq)))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.practiceFeedback").isNotEmpty())
                .andExpect(jsonPath("$.practiceFeedback.correctOptionId").isNumber())
                .andExpect(jsonPath("$.practiceFeedback.explanation").isNotEmpty());
    }

    @Test
    void examSessionIncludesCodingProblemAndGradesCodingSubmission() throws Exception {
        String token = registerAndGetToken("runner.coding@example.com");

        GenerateExamRequest genReq = new GenerateExamRequest(
                "TOPIC_PRACTICE", ExamMode.REAL_EXAM, DifficultyFilterMode.MIXED,
                null, null, null, null, null,
                com.nqtmaster.module.question.ExamSection.CODING, null, 1, 777L
        );
        MvcResult genRes = mockMvc.perform(post("/api/exams/generate")
                        .header("Authorization", "Bearer " + token)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(genReq)))
                .andExpect(status().isCreated())
                .andReturn();

        Long attemptId = objectMapper.readTree(genRes.getResponse().getContentAsString())
                .get("attempt").get("attemptId").asLong();

        MvcResult startRes = mockMvc.perform(post("/api/exams/" + attemptId + "/start")
                        .header("Authorization", "Bearer " + token))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.questions", hasSize(1)))
                .andExpect(jsonPath("$.questions[0].questionType").value("CODING"))
                .andExpect(jsonPath("$.questions[0].codingProblem").isNotEmpty())
                .andExpect(jsonPath("$.questions[0].codingProblem.sampleTestCases", hasSize(greaterThanOrEqualTo(1))))
                .andReturn();

        Long codingProblemId = objectMapper.readTree(startRes.getResponse().getContentAsString())
                .get("questions").get(0).get("codingProblem").get("id").asLong();

        when(codeExecutionClient.execute(any()))
                .thenReturn(new CodeExecutionClient.ExecutionResult(
                        true, CodingVerdict.ACCEPTED, true, "Accepted", "3", null, null, 19, 12000
                ))
                .thenReturn(new CodeExecutionClient.ExecutionResult(
                        true, CodingVerdict.ACCEPTED, true, "Accepted", "6", null, null, 21, 12000
                ));

        RunOrSubmitCodeRequest codeSubmitReq = new RunOrSubmitCodeRequest(
                codingProblemId, attemptId, CodingLanguage.JAVA_21, "public class Main { public static void main(String[] a) {} }"
        );
        mockMvc.perform(post("/api/coding/submit")
                        .header("Authorization", "Bearer " + token)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(codeSubmitReq)))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.verdict").value("ACCEPTED"));

        mockMvc.perform(post("/api/exams/" + attemptId + "/submit")
                        .header("Authorization", "Bearer " + token))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.correctCount").value(1))
                .andExpect(jsonPath("$.skippedCount").value(0))
                .andExpect(jsonPath("$.score").value(1.00));
    }
}
