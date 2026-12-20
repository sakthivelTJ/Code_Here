package com.nqtmaster.analytics;

import com.fasterxml.jackson.databind.JsonNode;
import com.fasterxml.jackson.databind.ObjectMapper;
import com.nqtmaster.module.analytics.AdaptiveDifficultyService;
import com.nqtmaster.module.analytics.PerformanceAnalytics;
import com.nqtmaster.module.analytics.UserTopicProgress;
import com.nqtmaster.module.analytics.WeaknessDetectionService;
import com.nqtmaster.module.analytics.dto.AdaptiveToggleRequest;
import com.nqtmaster.module.coding.CodingSubmission;
import com.nqtmaster.module.coding.CodingVerdict;
import com.nqtmaster.module.exam.DifficultyFilterMode;
import com.nqtmaster.module.exam.ExamMode;
import com.nqtmaster.module.exam.dto.GenerateExamRequest;
import com.nqtmaster.module.exam.dto.SaveResponseRequest;
import com.nqtmaster.module.question.DifficultyLevel;
import com.nqtmaster.module.question.ExamSection;
import com.nqtmaster.module.user.User;
import com.nqtmaster.module.user.UserRepository;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.autoconfigure.web.servlet.AutoConfigureMockMvc;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.http.MediaType;
import org.springframework.test.context.ActiveProfiles;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.test.web.servlet.MvcResult;

import java.math.BigDecimal;
import java.util.List;

import static org.assertj.core.api.Assertions.assertThat;
import static org.hamcrest.Matchers.*;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.*;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

@SpringBootTest
@AutoConfigureMockMvc
@ActiveProfiles("test")
class AnalyticsIntegrationTest {

    @Autowired
    private MockMvc mockMvc;

    @Autowired
    private ObjectMapper objectMapper;

    @Autowired
    private AdaptiveDifficultyService adaptiveDifficultyService;

    @Autowired
    private WeaknessDetectionService weaknessDetectionService;

    @Autowired
    private UserRepository userRepository;

    @Test
    void examSubmissionFeedsAnalyticsDashboardWeaknessAndAdaptiveToggle() throws Exception {
        String regJson = """
                {"fullName":"Analytics Tester","email":"analytics.user@example.com","password":"Password@123"}
                """;
        MvcResult regRes = mockMvc.perform(post("/api/auth/register")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(regJson))
                .andExpect(status().isCreated())
                .andReturn();
        String token = objectMapper.readTree(regRes.getResponse().getContentAsString()).get("accessToken").asText();

        // Generate & run a 4-question exam
        GenerateExamRequest genReq = new GenerateExamRequest(
                "QUICK_MOCK", ExamMode.REAL_EXAM, DifficultyFilterMode.MIXED,
                null, null, null, null, null, null, null, 4, 909L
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
                .andReturn();
        JsonNode startTree = objectMapper.readTree(startRes.getResponse().getContentAsString());

        for (int i = 0; i < 2; i++) {
            Long eqId = startTree.get("questions").get(i).get("examQuestionId").asLong();
            Long optId = startTree.get("questions").get(i).get("options").get(0).get("optionId").asLong();
            mockMvc.perform(post("/api/exams/" + attemptId + "/responses")
                            .header("Authorization", "Bearer " + token)
                            .contentType(MediaType.APPLICATION_JSON)
                            .content(objectMapper.writeValueAsString(
                                    new SaveResponseRequest(eqId, optId, false, true, 30, false))))
                    .andExpect(status().isOk());
        }

        mockMvc.perform(post("/api/exams/" + attemptId + "/submit")
                        .header("Authorization", "Bearer " + token))
                .andExpect(status().isOk());

        // Check analytics dashboard
        mockMvc.perform(get("/api/analytics/dashboard")
                        .header("Authorization", "Bearer " + token))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.totalMockAttempts").value(1))
                .andExpect(jsonPath("$.performanceTrend", hasSize(1)))
                .andExpect(jsonPath("$.sectionPerformance", hasSize(greaterThanOrEqualTo(1))))
                .andExpect(jsonPath("$.difficultyPerformance", hasSize(4)))
                .andExpect(jsonPath("$.disclaimer").isNotEmpty());

        // Check recommendations & toggle adaptive off for NUMERICAL
        mockMvc.perform(get("/api/analytics/recommendations")
                        .header("Authorization", "Bearer " + token))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.adaptiveProfiles", hasSize(5)));

        mockMvc.perform(put("/api/analytics/adaptive")
                        .header("Authorization", "Bearer " + token)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(new AdaptiveToggleRequest(ExamSection.NUMERICAL, false))))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$[?(@.section=='NUMERICAL')].adaptiveEnabled").value(contains(false)));

        // Verify adaptive promotion rule directly
        User user = userRepository.findByEmailIgnoreCase("analytics.user@example.com").orElseThrow();
        adaptiveDifficultyService.toggleAdaptive(user, ExamSection.REASONING, true);
        adaptiveDifficultyService.updateSectionFromPerformance(user, ExamSection.REASONING, 85.0, 40, 60);
        adaptiveDifficultyService.updateSectionFromPerformance(user, ExamSection.REASONING, 90.0, 42, 60);
        var profiles = adaptiveDifficultyService.ensureAllSectionProfiles(user);
        var reasoning = profiles.stream().filter(p -> p.getSection() == ExamSection.REASONING).findFirst().orElseThrow();
        assertThat(reasoning.getCurrentDifficulty()).isEqualTo(DifficultyLevel.HARD);
    }

    @Test
    void weaknessDetectionCatchesAllDiagnosticCases() {
        PerformanceAnalytics slowHighAcc = new PerformanceAnalytics();
        slowHighAcc.setAccuracyPct(new BigDecimal("80.00"));
        slowHighAcc.setAvgTimeSeconds(new BigDecimal("110.00"));

        UserTopicProgress numOk = new UserTopicProgress();
        numOk.setSection(ExamSection.NUMERICAL);
        numOk.setTopic("Percentages");
        numOk.setAttemptsCount(5);
        numOk.setCorrectCount(2);
        numOk.setAccuracyPct(new BigDecimal("40.00"));

        UserTopicProgress numStrong = new UserTopicProgress();
        numStrong.setSection(ExamSection.NUMERICAL);
        numStrong.setTopic("Time & Work");
        numStrong.setAttemptsCount(5);
        numStrong.setCorrectCount(5);
        numStrong.setAccuracyPct(new BigDecimal("100.00"));

        UserTopicProgress advWeak = new UserTopicProgress();
        advWeak.setSection(ExamSection.ADVANCED_APTITUDE);
        advWeak.setTopic("Complex Ratios");
        advWeak.setAttemptsCount(4);
        advWeak.setCorrectCount(1);
        advWeak.setAccuracyPct(new BigDecimal("25.00"));

        CodingSubmission partialSub = new CodingSubmission();
        partialSub.setVerdict(CodingVerdict.PARTIAL);
        partialSub.setPassedCases(3);
        partialSub.setTotalCases(5);

        CodingSubmission tleSub = new CodingSubmission();
        tleSub.setVerdict(CodingVerdict.TIME_LIMIT_EXCEEDED);
        tleSub.setPassedCases(2);
        tleSub.setTotalCases(5);

        var report = weaknessDetectionService.analyze(
                List.of(slowHighAcc),
                List.of(numOk, numStrong, advWeak),
                List.of(partialSub, tleSub)
        );

        var codes = report.detectedWeaknesses().stream().map(w -> w.caseCode()).toList();
        assertThat(codes).contains(
                "HIGH_ACCURACY_LOW_SPEED",
                "LOW_TOPIC_ACCURACY",
                "FOUNDATION_STRONG_ADV_WEAK",
                "CODING_HIDDEN_EDGE_CASES",
                "CODING_OPTIMIZATION_GAP"
        );
        assertThat(report.prioritizedRoadmap()).hasSizeGreaterThanOrEqualTo(5);
    }
}
