package com.nqtmaster.module.coding;

import com.nqtmaster.common.exception.ApiException;
import com.nqtmaster.module.ai.AiProviderClient;
import com.nqtmaster.module.ai.GenerationLogStatus;
import com.nqtmaster.module.ai.PatternAnalyzerService;
import com.nqtmaster.module.ai.QuestionGenerationLog;
import com.nqtmaster.module.ai.QuestionGenerationLogRepository;
import com.nqtmaster.module.ai.SystemSetting;
import com.nqtmaster.module.ai.SystemSettingRepository;
import com.nqtmaster.module.coding.dto.CodingProblemResponse;
import com.nqtmaster.module.coding.dto.GenerateCodingProblemRequest;
import com.nqtmaster.module.question.*;
import com.nqtmaster.module.user.User;
import com.nqtmaster.module.user.UserRepository;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Service;
import org.springframework.transaction.support.TransactionTemplate;

import java.math.BigDecimal;
import java.time.LocalDate;
import java.time.ZoneOffset;
import java.util.List;
import java.util.Locale;
import java.util.UUID;

/**
 * Generates original DSA coding problems for a chosen topic and difficulty using the configured AI provider.
 */
@Service
public class CodingGenerationService {

    private final AiProviderClient aiProviderClient;
    private final QuestionCategoryRepository categoryRepository;
    private final QuestionSourceRepository sourceRepository;
    private final QuestionRepository questionRepository;
    private final CodingProblemRepository codingProblemRepository;
    private final QuestionGenerationLogRepository generationLogRepository;
    private final SystemSettingRepository settingRepository;
    private final UserRepository userRepository;
    private final TransactionTemplate transactionTemplate;
    private final PatternAnalyzerService patternAnalyzerService;

    public CodingGenerationService(
            AiProviderClient aiProviderClient,
            QuestionCategoryRepository categoryRepository,
            QuestionSourceRepository sourceRepository,
            QuestionRepository questionRepository,
            CodingProblemRepository codingProblemRepository,
            QuestionGenerationLogRepository generationLogRepository,
            SystemSettingRepository settingRepository,
            UserRepository userRepository,
            TransactionTemplate transactionTemplate
    ) {
        this(aiProviderClient, categoryRepository, sourceRepository, questionRepository,
                codingProblemRepository, generationLogRepository, settingRepository,
                userRepository, transactionTemplate, new PatternAnalyzerService());
    }

    @Autowired
    public CodingGenerationService(
            AiProviderClient aiProviderClient,
            QuestionCategoryRepository categoryRepository,
            QuestionSourceRepository sourceRepository,
            QuestionRepository questionRepository,
            CodingProblemRepository codingProblemRepository,
            QuestionGenerationLogRepository generationLogRepository,
            SystemSettingRepository settingRepository,
            UserRepository userRepository,
            TransactionTemplate transactionTemplate,
            PatternAnalyzerService patternAnalyzerService
    ) {
        this.aiProviderClient = aiProviderClient;
        this.categoryRepository = categoryRepository;
        this.sourceRepository = sourceRepository;
        this.questionRepository = questionRepository;
        this.codingProblemRepository = codingProblemRepository;
        this.generationLogRepository = generationLogRepository;
        this.settingRepository = settingRepository;
        this.userRepository = userRepository;
        this.transactionTemplate = transactionTemplate;
        this.patternAnalyzerService = patternAnalyzerService;
    }

    public CodingProblemResponse generateForTopicAndDifficulty(
            GenerateCodingProblemRequest req,
            String userEmail
    ) {
        String topic = req.topic().trim();
        DifficultyLevel difficulty = req.difficulty();

        if (!aiProviderClient.isAvailable()) {
            throw new ApiException(
                    HttpStatus.SERVICE_UNAVAILABLE,
                    "Gemini AI is disabled. Set GEMINI_ENABLED=true and GEMINI_API_KEY in backend environment variables."
            );
        }

        User requester = transactionTemplate.execute(status -> {
            resetDailyQuotaIfNeeded();
            int dailyLimit = getIntSetting("daily_gemini_request_limit", 100);
            int usedToday = getIntSetting("gemini_requests_today", 0);
            if (usedToday >= dailyLimit) {
                throw new ApiException(
                        HttpStatus.TOO_MANY_REQUESTS,
                        "Daily Gemini API request limit reached (" + dailyLimit + ")."
                );
            }
            return userRepository.findByEmailIgnoreCase(userEmail).orElse(null);
        });

        QuestionGenerationLog genLog = new QuestionGenerationLog();
        genLog.setRequestedBy(requester);
        genLog.setProviderName(aiProviderClient.providerName());
        genLog.setSection(ExamSection.CODING);
        genLog.setTopic(topic);
        genLog.setDifficulty(difficulty);
        genLog.setSourceType(SourceType.AI_GENERATED);
        genLog.setRequestedCount(1);

        AiProviderClient.GeneratedCodingProblem generated;
        try {
            String codingGuidance = patternAnalyzerService.buildCodingPatternGuidance(topic, difficulty);
            generated = aiProviderClient.generateCodingProblem(topic, difficulty, codingGuidance);
            validateGenerated(generated);
        } catch (ApiException ex) {
            throw ex;
        } catch (Exception ex) {
            transactionTemplate.executeWithoutResult(status -> {
                genLog.setStatus(GenerationLogStatus.FAILED);
                genLog.setApiCallsUsed(1);
                genLog.setRejectedCount(1);
                genLog.setErrorMessage(truncate(ex.getMessage(), 500));
                generationLogRepository.save(genLog);
            });
            throw new ApiException(
                    HttpStatus.BAD_GATEWAY,
                    "Failed to generate coding problem with Gemini AI (" + aiProviderClient.providerName() + "): " + ex.getMessage()
            );
        }

        return transactionTemplate.execute(status -> {
            incrementSettingCounter("gemini_requests_today", 1);
            return persistGeneratedProblem(topic, difficulty, requester, genLog, generated);
        });
    }

    private CodingProblemResponse persistGeneratedProblem(
            String topic,
            DifficultyLevel difficulty,
            User requester,
            QuestionGenerationLog genLog,
            AiProviderClient.GeneratedCodingProblem generated
    ) {

        String subtopic = notBlankOr(generated.subtopic(), topic);
        QuestionCategory category = categoryRepository
                .findFirstBySectionAndTopicIgnoreCaseAndSubtopicIgnoreCase(ExamSection.CODING, topic, subtopic)
                .or(() -> categoryRepository.findFirstBySectionAndTopicIgnoreCase(ExamSection.CODING, topic))
                .orElseGet(() -> {
                    QuestionCategory created = new QuestionCategory();
                    created.setSection(ExamSection.CODING);
                    created.setTopic(topic);
                    created.setSubtopic(subtopic);
                    return categoryRepository.save(created);
                });

        QuestionSource source = sourceRepository.findBySourceType(SourceType.AI_GENERATED)
                .orElseThrow(() -> new ApiException(HttpStatus.INTERNAL_SERVER_ERROR, "AI_GENERATED source missing."));

        Question question = new Question();
        question.setCategory(category);
        question.setSource(source);
        question.setSection(ExamSection.CODING);
        question.setDifficulty(difficulty);
        question.setQuestionType(QuestionType.CODING);
        question.setStatus(QuestionStatus.APPROVED);
        question.setQuestionText(generated.problemStatement().trim());
        question.setExplanation(truncate(notBlankOr(generated.sampleExplanation(), "Solve using optimal DSA logic."), 2000));
        question.setExpectedTimeSeconds(defaultCodingTime(difficulty));
        question.setMarks(marksForDifficulty(difficulty));
        question.setNegativeMarks(BigDecimal.ZERO);
        question.setContentHash(QuestionHashUtil.computeContentHash(
                ExamSection.CODING,
                difficulty,
                generated.title().trim() + "\n" + generated.problemStatement().trim()
        ));
        question.setCreatedBy(requester);
        Question savedQuestion = questionRepository.save(question);

        CodingProblem cp = new CodingProblem();
        cp.setQuestion(savedQuestion);
        cp.setSlug(buildUniqueSlug(generated.title()));
        cp.setTitle(truncate(generated.title().trim(), 180));
        cp.setInputFormat(generated.inputFormat().trim());
        cp.setOutputFormat(generated.outputFormat().trim());
        cp.setConstraintsText(notBlankOr(generated.constraintsText(), "Standard placement constraints apply."));
        cp.setSampleExplanation(generated.sampleExplanation() != null ? generated.sampleExplanation().trim() : null);
        cp.setTimeLimitMs(2000);
        cp.setMemoryLimitKb(262144);
        cp.setPartialScoringEnabled(true);
        cp.setStarterCodeJava(notBlankOr(generated.starterCodeJava(), DEFAULT_JAVA_STARTER));
        cp.setStarterCodePython(notBlankOr(generated.starterCodePython(), DEFAULT_PYTHON_STARTER));
        cp.setStarterCodeCpp(notBlankOr(generated.starterCodeCpp(), DEFAULT_CPP_STARTER));
        cp.setReferenceSolutionJava(generated.referenceSolutionJava());
        cp.setExpectedComplexity(truncate(notBlankOr(generated.expectedComplexity(), "Optimal complexity"), 120));

        int order = 1;
        for (AiProviderClient.GeneratedCodingCase sc : generated.sampleCases()) {
            CodingTestCase tc = new CodingTestCase();
            tc.setCodingProblem(cp);
            tc.setInputData(sc.inputData() != null ? sc.inputData() : "");
            tc.setExpectedOutput(sc.expectedOutput().trim());
            tc.setSample(true);
            tc.setWeight(1);
            tc.setDisplayOrder(order++);
            tc.setEdgeCaseTag(truncate(notBlankOr(sc.edgeCaseTag(), "sample"), 80));
            cp.getTestCases().add(tc);
        }
        for (AiProviderClient.GeneratedCodingCase hc : generated.hiddenCases()) {
            CodingTestCase tc = new CodingTestCase();
            tc.setCodingProblem(cp);
            tc.setInputData(hc.inputData() != null ? hc.inputData() : "");
            tc.setExpectedOutput(hc.expectedOutput().trim());
            tc.setSample(false);
            tc.setWeight(2);
            tc.setDisplayOrder(order++);
            tc.setEdgeCaseTag(truncate(notBlankOr(hc.edgeCaseTag(), "hidden_edge_case"), 80));
            cp.getTestCases().add(tc);
        }

        CodingProblem savedProblem = codingProblemRepository.save(cp);

        genLog.setStatus(GenerationLogStatus.COMPLETED);
        genLog.setGeneratedCount(1);
        genLog.setApprovedCount(1);
        genLog.setApiCallsUsed(1);
        generationLogRepository.save(genLog);

        List<CodingTestCase> sampleCases = savedProblem.getTestCases().stream()
                .filter(CodingTestCase::isSample)
                .toList();
        return CodingProblemResponse.from(savedProblem, sampleCases);
    }

    private void validateGenerated(AiProviderClient.GeneratedCodingProblem g) {
        if (g == null
                || isBlank(g.title())
                || isBlank(g.problemStatement())
                || isBlank(g.inputFormat())
                || isBlank(g.outputFormat())
                || g.sampleCases() == null || g.sampleCases().isEmpty()
                || g.hiddenCases() == null || g.hiddenCases().isEmpty()) {
            throw new IllegalStateException("AI response missed mandatory problem fields or test cases.");
        }
        for (AiProviderClient.GeneratedCodingCase c : g.sampleCases()) {
            if (c == null || isBlank(c.expectedOutput())) {
                throw new IllegalStateException("Generated sample test case has empty expected output.");
            }
        }
        for (AiProviderClient.GeneratedCodingCase c : g.hiddenCases()) {
            if (c == null || isBlank(c.expectedOutput())) {
                throw new IllegalStateException("Generated hidden test case has empty expected output.");
            }
        }
    }

    private static String buildUniqueSlug(String title) {
        String base = title.toLowerCase(Locale.ROOT)
                .replaceAll("[^a-z0-9]+", "-")
                .replaceAll("^-+|-+$", "");
        if (base.isBlank()) base = "ai-coding-problem";
        if (base.length() > 90) base = base.substring(0, 90);
        return base + "-" + UUID.randomUUID().toString().substring(0, 8);
    }

    private static int defaultCodingTime(DifficultyLevel d) {
        return switch (d) {
            case EASY -> 1200;
            case MEDIUM -> 1800;
            case HARD -> 2700;
            case EXPERT -> 3600;
        };
    }

    private static BigDecimal marksForDifficulty(DifficultyLevel d) {
        return switch (d) {
            case EASY -> new BigDecimal("10.00");
            case MEDIUM -> new BigDecimal("15.00");
            case HARD -> new BigDecimal("20.00");
            case EXPERT -> new BigDecimal("25.00");
        };
    }

    private void resetDailyQuotaIfNeeded() {
        String today = LocalDate.now(ZoneOffset.UTC).toString();
        String recorded = getSettingValue("gemini_quota_date", today);
        if (!today.equals(recorded)) {
            setSettingValue("gemini_quota_date", today);
            setSettingValue("gemini_requests_today", "0");
        }
    }

    private int getIntSetting(String key, int fallback) {
        try {
            return Integer.parseInt(getSettingValue(key, String.valueOf(fallback)));
        } catch (NumberFormatException ex) {
            return fallback;
        }
    }

    private String getSettingValue(String key, String fallback) {
        return settingRepository.findBySettingKey(key)
                .map(SystemSetting::getSettingValue)
                .orElse(fallback);
    }

    private void setSettingValue(String key, String value) {
        SystemSetting setting = settingRepository.findBySettingKey(key)
                .orElseGet(() -> new SystemSetting(key, value, key));
        setting.setSettingValue(value);
        settingRepository.save(setting);
    }

    private void incrementSettingCounter(String key, int delta) {
        setSettingValue(key, String.valueOf(getIntSetting(key, 0) + delta));
    }

    private static boolean isBlank(String s) {
        return s == null || s.isBlank();
    }

    private static String notBlankOr(String value, String fallback) {
        return isBlank(value) ? fallback : value.trim();
    }

    private static String truncate(String s, int max) {
        if (s == null) return null;
        return s.length() <= max ? s : s.substring(0, max);
    }

    private static final String DEFAULT_JAVA_STARTER = """
            import java.util.*;

            public class Main {
                public static void main(String[] args) {
                    Scanner sc = new Scanner(System.in);
                    // Write your solution here
                }
            }
            """;

    private static final String DEFAULT_PYTHON_STARTER = """
            import sys

            def solve():
                data = sys.stdin.read().split()
                # Write your solution here

            if __name__ == "__main__":
                solve()
            """;

    private static final String DEFAULT_CPP_STARTER = """
            #include <iostream>
            using namespace std;

            int main() {
                ios::sync_with_stdio(false);
                cin.tie(nullptr);
                // Write your solution here
                return 0;
            }
            """;
}
