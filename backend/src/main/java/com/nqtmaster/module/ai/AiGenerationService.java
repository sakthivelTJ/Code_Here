package com.nqtmaster.module.ai;

import com.nqtmaster.common.exception.ResourceNotFoundException;
import com.nqtmaster.config.AppProperties;
import com.nqtmaster.module.ai.dto.AiExplanationResponse;
import com.nqtmaster.module.ai.dto.GenerateQuestionsRequest;
import com.nqtmaster.module.ai.dto.GenerationStatusResponse;
import com.nqtmaster.module.ai.dto.ValidationResultDto;
import com.nqtmaster.module.question.*;
import com.nqtmaster.module.user.User;
import com.nqtmaster.module.user.UserRepository;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.scheduling.annotation.Scheduled;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.math.BigDecimal;
import java.time.LocalDate;
import java.time.ZoneOffset;
import java.util.ArrayList;
import java.util.List;

@Service
public class AiGenerationService {

    private static final Logger log = LoggerFactory.getLogger(AiGenerationService.class);

    private final AiProviderClient aiProviderClient;
    private final PatternAnalyzerService patternAnalyzerService;
    private final QuestionValidationPipeline validationPipeline;
    private final QuestionRepository questionRepository;
    private final QuestionCategoryRepository categoryRepository;
    private final QuestionSourceRepository sourceRepository;
    private final QuestionGenerationLogRepository generationLogRepository;
    private final QuestionValidationResultRepository validationResultRepository;
    private final AiExplanationRepository aiExplanationRepository;
    private final SystemSettingRepository settingRepository;
    private final UserRepository userRepository;
    private final AppProperties appProperties;

    public AiGenerationService(
            AiProviderClient aiProviderClient,
            PatternAnalyzerService patternAnalyzerService,
            QuestionValidationPipeline validationPipeline,
            QuestionRepository questionRepository,
            QuestionCategoryRepository categoryRepository,
            QuestionSourceRepository sourceRepository,
            QuestionGenerationLogRepository generationLogRepository,
            QuestionValidationResultRepository validationResultRepository,
            AiExplanationRepository aiExplanationRepository,
            SystemSettingRepository settingRepository,
            UserRepository userRepository,
            AppProperties appProperties
    ) {
        this.aiProviderClient = aiProviderClient;
        this.patternAnalyzerService = patternAnalyzerService;
        this.validationPipeline = validationPipeline;
        this.questionRepository = questionRepository;
        this.categoryRepository = categoryRepository;
        this.sourceRepository = sourceRepository;
        this.generationLogRepository = generationLogRepository;
        this.validationResultRepository = validationResultRepository;
        this.aiExplanationRepository = aiExplanationRepository;
        this.settingRepository = settingRepository;
        this.userRepository = userRepository;
        this.appProperties = appProperties;
    }

    @Transactional
    public GenerationStatusResponse.LogDto generateAndValidateBatch(
            GenerateQuestionsRequest req,
            String adminEmail
    ) {
        User requester = adminEmail != null ? userRepository.findByEmailIgnoreCase(adminEmail).orElse(null) : null;
        int requestedCount = req.count() != null ? req.count() : 5;
        SourceType sourceType = req.sourceType() != null ? req.sourceType() : SourceType.PATTERN_INSPIRED;
        if (sourceType != SourceType.AI_GENERATED && sourceType != SourceType.PATTERN_INSPIRED) {
            sourceType = SourceType.AI_GENERATED;
        }
        boolean autoApprove = req.autoApproveValidated() == null || req.autoApproveValidated();

        QuestionGenerationLog genLog = new QuestionGenerationLog();
        genLog.setRequestedBy(requester);
        genLog.setProviderName(aiProviderClient.providerName());
        genLog.setSection(req.section());
        genLog.setTopic(req.topic().trim());
        genLog.setDifficulty(req.difficulty());
        genLog.setSourceType(sourceType);
        genLog.setRequestedCount(requestedCount);

        if (!aiProviderClient.isAvailable()) {
            genLog.setStatus(GenerationLogStatus.SKIPPED_OFFLINE);
            genLog.setErrorMessage("Gemini API is disabled or GEMINI_API_KEY is not configured. Using verified question bank & code generators.");
            genLog = generationLogRepository.save(genLog);
            return toLogDto(genLog);
        }

        resetDailyQuotaIfNeeded();
        int dailyLimit = getIntSetting("daily_gemini_request_limit", 100);
        int usedToday = getIntSetting("gemini_requests_today", 0);
        if (usedToday >= dailyLimit) {
            genLog.setStatus(GenerationLogStatus.QUOTA_EXCEEDED);
            genLog.setErrorMessage("Daily Gemini API request limit reached (" + dailyLimit + ").");
            genLog = generationLogRepository.save(genLog);
            return toLogDto(genLog);
        }

        genLog.setStatus(GenerationLogStatus.COMPLETED);
        genLog = generationLogRepository.save(genLog);

        int apiCalls = 0;
        int approvedCount = 0;
        int rejectedCount = 0;

        try {
            String guidance = patternAnalyzerService.buildPromptGuidance(req.section());
            List<AiProviderClient.GeneratedCandidate> candidates = aiProviderClient.generateBatch(
                    new AiProviderClient.GenerationPrompt(
                            req.section(),
                            req.topic().trim(),
                            req.difficulty(),
                            requestedCount,
                            guidance,
                            defaultTimeForDifficulty(req.difficulty())
                    )
            );
            apiCalls++;

            genLog.setGeneratedCount(candidates.size());

            for (AiProviderClient.GeneratedCandidate cand : candidates) {
                AiProviderClient.IndependentSolution solverRes = null;
                if (cand != null && cand.questionText() != null && cand.options() != null && cand.options().size() >= 2) {
                    if (usedToday + apiCalls < dailyLimit) {
                        try {
                            solverRes = aiProviderClient.solveIndependently(cand.questionText(), cand.options());
                            apiCalls++;
                        } catch (Exception ex) {
                            log.warn("Independent verification call failed: {}", ex.getMessage());
                        }
                    }
                }

                QuestionValidationPipeline.ValidationOutcome outcome = validationPipeline.validateCandidate(
                        req.section(), req.difficulty(), cand, solverRes
                );

                Question savedQuestion = null;
                if (outcome.passed()) {
                    savedQuestion = persistValidatedQuestion(req.section(), req.difficulty(), sourceType, cand, autoApprove, requester);
                    approvedCount++;
                } else {
                    rejectedCount++;
                }

                QuestionValidationResult vr = new QuestionValidationResult();
                vr.setQuestion(savedQuestion);
                vr.setGenerationLog(genLog);
                String preview = cand != null && cand.questionText() != null
                        ? cand.questionText().trim()
                        : "(missing question text)";
                vr.setQuestionTextPreview(preview.length() > 280 ? preview.substring(0, 280) : preview);
                vr.setPassed(outcome.passed());
                vr.setSchemaValid(outcome.schemaValid());
                vr.setFieldsComplete(outcome.fieldsComplete());
                vr.setUniqueOptions(outcome.uniqueOptions());
                vr.setNotDuplicate(outcome.notDuplicate());
                vr.setSyllabusRelevant(outcome.syllabusRelevant());
                vr.setDifficultyValid(outcome.difficultyValid());
                vr.setAmbiguityCheckPassed(outcome.ambiguityCheckPassed());
                vr.setIndependentSolverMatched(outcome.independentSolverMatched());
                vr.setDeterministicVerified(false);
                vr.setRejectionReason(outcome.rejectionReason());
                validationResultRepository.save(vr);
            }

            genLog.setApprovedCount(approvedCount);
            genLog.setRejectedCount(rejectedCount);
            genLog.setApiCallsUsed(apiCalls);
            genLog.setStatus(GenerationLogStatus.COMPLETED);
        } catch (Exception ex) {
            log.warn("AI batch generation failed: {}", ex.getMessage());
            genLog.setApiCallsUsed(apiCalls);
            genLog.setStatus(GenerationLogStatus.FAILED);
            genLog.setErrorMessage(truncate(ex.getMessage(), 480));
        }

        if (apiCalls > 0) {
            incrementSettingCounter("gemini_requests_today", apiCalls);
        }

        genLog = generationLogRepository.save(genLog);
        return toLogDto(genLog);
    }

    @Transactional
    public AiExplanationResponse getOrGenerateExplanation(Long questionId) {
        Question q = questionRepository.findById(questionId)
                .orElseThrow(() -> new ResourceNotFoundException("Question not found: " + questionId));

        var cached = aiExplanationRepository.findByQuestionId(questionId);
        if (cached.isPresent()) {
            AiExplanation exp = cached.get();
            return new AiExplanationResponse(
                    questionId,
                    exp.getExplanationText(),
                    exp.getSolutionSteps(),
                    exp.getShortTrick(),
                    exp.getAlternativeApproach(),
                    exp.getProviderName(),
                    true
            );
        }

        resetDailyQuotaIfNeeded();
        int dailyLimit = getIntSetting("daily_gemini_request_limit", 100);
        int usedToday = getIntSetting("gemini_requests_today", 0);

        if (aiProviderClient.isAvailable() && usedToday < dailyLimit) {
            try {
                List<String> optTexts = q.getOptions().stream().map(QuestionOption::getOptionText).toList();
                String correctText = q.getOptions().stream()
                        .filter(QuestionOption::isCorrect)
                        .map(QuestionOption::getOptionText)
                        .findFirst()
                        .orElse("");

                AiProviderClient.ExplanationDraft draft = aiProviderClient.generateStructuredExplanation(
                        q.getQuestionText(), optTexts, correctText
                );
                incrementSettingCounter("gemini_requests_today", 1);

                AiExplanation entity = new AiExplanation();
                entity.setQuestion(q);
                entity.setExplanationText(draft.explanationText());
                entity.setSolutionSteps(draft.solutionSteps());
                entity.setShortTrick(truncate(draft.shortTrick(), 480));
                entity.setAlternativeApproach(draft.alternativeApproach());
                entity.setProviderName(aiProviderClient.providerName());
                aiExplanationRepository.save(entity);

                return new AiExplanationResponse(
                        questionId,
                        entity.getExplanationText(),
                        entity.getSolutionSteps(),
                        entity.getShortTrick(),
                        entity.getAlternativeApproach(),
                        entity.getProviderName(),
                        false
                );
            } catch (Exception ex) {
                log.warn("Gemini explanation fallback for question {}: {}", questionId, ex.getMessage());
            }
        }

        return new AiExplanationResponse(
                questionId,
                q.getExplanation() != null ? q.getExplanation() : "Review the correct option and topic fundamentals.",
                q.getSolutionSteps(),
                q.getFormulaHint(),
                null,
                "VERIFIED_BANK_FALLBACK",
                false
        );
    }

    @Transactional(readOnly = true)
    public GenerationStatusResponse getStatus() {
        int threshold = getIntSetting("min_questions_per_section_difficulty", 10);
        int dailyLimit = getIntSetting("daily_gemini_request_limit", 100);
        int usedToday = getIntSetting("gemini_requests_today", 0);
        boolean bgEnabled = "true".equalsIgnoreCase(getSettingValue("background_generation_enabled", "false"));

        List<GenerationStatusResponse.LogDto> logs = generationLogRepository.findTop20ByOrderByCreatedAtDesc()
                .stream()
                .map(this::toLogDto)
                .toList();

        return new GenerationStatusResponse(
                appProperties.getAi().getGemini().isEnabled(),
                aiProviderClient.isAvailable(),
                aiProviderClient.providerName(),
                bgEnabled,
                threshold,
                dailyLimit,
                usedToday,
                validationResultRepository.countByPassed(true),
                validationResultRepository.countByPassed(false),
                logs
        );
    }

    @Transactional(readOnly = true)
    public List<ValidationResultDto> listValidationResults() {
        return validationResultRepository.findTop30ByOrderByValidatedAtDesc().stream()
                .map(v -> new ValidationResultDto(
                        v.getId(),
                        v.getQuestion() != null ? v.getQuestion().getId() : null,
                        v.getQuestionTextPreview(),
                        v.isPassed(),
                        v.isSchemaValid(),
                        v.isFieldsComplete(),
                        v.isUniqueOptions(),
                        v.isNotDuplicate(),
                        v.isSyllabusRelevant(),
                        v.isDifficultyValid(),
                        v.isAmbiguityCheckPassed(),
                        v.isIndependentSolverMatched(),
                        v.isDeterministicVerified(),
                        v.getRejectionReason(),
                        v.getValidatedAt()
                ))
                .toList();
    }

    @Scheduled(fixedDelay = 300_000, initialDelay = 60_000)
    public void scheduledPoolRefill() {
        boolean bgEnabled = "true".equalsIgnoreCase(getSettingValue("background_generation_enabled", "false"));
        if (!bgEnabled || !aiProviderClient.isAvailable()) {
            return;
        }
        int threshold = getIntSetting("min_questions_per_section_difficulty", 10);
        for (ExamSection sec : List.of(ExamSection.VERBAL, ExamSection.REASONING)) {
            int count = questionRepository.findApprovedPool(sec, DifficultyLevel.MEDIUM, null).size();
            if (count < threshold) {
                log.info("Background refill triggered for {} MEDIUM (available={}, threshold={})", sec, count, threshold);
                generateAndValidateBatch(
                        new GenerateQuestionsRequest(sec, sec.name() + " Mixed", DifficultyLevel.MEDIUM, 3, SourceType.PATTERN_INSPIRED, true),
                        null
                );
                break; // Refill one section per cycle to control API cost
            }
        }
    }

    private Question persistValidatedQuestion(
            ExamSection section,
            DifficultyLevel difficulty,
            SourceType sourceType,
            AiProviderClient.GeneratedCandidate cand,
            boolean autoApprove,
            User creator
    ) {
        String topic = cand.topic().trim();
        String subtopic = cand.subtopic() != null && !cand.subtopic().isBlank() ? cand.subtopic().trim() : "General";

        QuestionCategory category = categoryRepository
                .findFirstBySectionAndTopicIgnoreCaseAndSubtopicIgnoreCase(section, topic, subtopic)
                .or(() -> categoryRepository.findFirstBySectionAndTopicIgnoreCase(section, topic))
                .orElseGet(() -> {
                    QuestionCategory created = new QuestionCategory();
                    created.setSection(section);
                    created.setTopic(topic);
                    created.setSubtopic(subtopic);
                    return categoryRepository.save(created);
                });

        QuestionSource source = sourceRepository.findBySourceType(sourceType)
                .orElseGet(() -> sourceRepository.findBySourceType(SourceType.AI_GENERATED).orElseThrow());

        Question q = new Question();
        q.setCategory(category);
        q.setSource(source);
        q.setSection(section);
        q.setDifficulty(difficulty);
        q.setQuestionType(QuestionType.MCQ);
        q.setStatus(autoApprove ? QuestionStatus.APPROVED : QuestionStatus.PENDING);
        q.setQuestionText(cand.questionText().trim());
        q.setExplanation(cand.explanation().trim());
        q.setSolutionSteps(cand.solutionSteps() != null ? cand.solutionSteps().trim() : null);
        q.setFormulaHint(truncate(cand.formulaHint(), 480));
        q.setExpectedTimeSeconds(cand.expectedTimeSeconds() != null ? cand.expectedTimeSeconds() : defaultTimeForDifficulty(difficulty));
        q.setMarks(BigDecimal.ONE);
        q.setNegativeMarks(BigDecimal.ZERO);
        q.setContentHash(QuestionHashUtil.computeContentHash(section, difficulty, cand.questionText()));
        q.setCreatedBy(creator);

        List<QuestionOption> optionEntities = new ArrayList<>();
        for (int i = 0; i < cand.options().size(); i++) {
            QuestionOption opt = new QuestionOption();
            opt.setOptionLabel(String.valueOf((char) ('A' + i)));
            opt.setOptionText(cand.options().get(i).trim());
            opt.setCorrect(i == cand.correctIndex());
            opt.setDisplayOrder(i + 1);
            optionEntities.add(opt);
        }
        q.replaceOptions(optionEntities);

        return questionRepository.save(q);
    }

    private void resetDailyQuotaIfNeeded() {
        String today = LocalDate.now(ZoneOffset.UTC).toString();
        String recordedDate = getSettingValue("gemini_quota_date", today);
        if (!today.equals(recordedDate)) {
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
        int current = getIntSetting(key, 0);
        setSettingValue(key, String.valueOf(current + delta));
    }

    private GenerationStatusResponse.LogDto toLogDto(QuestionGenerationLog l) {
        return new GenerationStatusResponse.LogDto(
                l.getId(),
                l.getProviderName(),
                l.getSection(),
                l.getTopic(),
                l.getDifficulty(),
                l.getSourceType(),
                l.getRequestedCount(),
                l.getGeneratedCount(),
                l.getApprovedCount(),
                l.getRejectedCount(),
                l.getApiCallsUsed(),
                l.getStatus(),
                l.getErrorMessage(),
                l.getCreatedAt()
        );
    }

    private static int defaultTimeForDifficulty(DifficultyLevel d) {
        return switch (d) {
            case EASY -> 45;
            case MEDIUM -> 60;
            case HARD -> 90;
            case EXPERT -> 120;
        };
    }

    private static String truncate(String s, int max) {
        if (s == null) return null;
        return s.length() <= max ? s : s.substring(0, max);
    }
}
