package com.nqtmaster.module.exam;

import com.fasterxml.jackson.core.type.TypeReference;
import com.fasterxml.jackson.databind.ObjectMapper;
import com.nqtmaster.common.exception.ApiException;
import com.nqtmaster.common.exception.ResourceNotFoundException;
import com.nqtmaster.module.exam.dto.*;
import com.nqtmaster.module.generator.QuantGeneratorRegistry;
import com.nqtmaster.module.question.*;
import com.nqtmaster.module.user.User;
import com.nqtmaster.module.user.UserRepository;
import org.springframework.data.domain.PageRequest;
import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.math.BigDecimal;
import java.security.SecureRandom;
import java.util.*;

@Service
public class ExamBuilderService {

    private static final int RECENT_ATTEMPTS_EXCLUSION_WINDOW = 5;
    private static final SecureRandom SECURE_RANDOM = new SecureRandom();

    private final ExamRepository examRepository;
    private final ExamAttemptRepository attemptRepository;
    private final ExamQuestionRepository examQuestionRepository;
    private final UserQuestionHistoryRepository userHistoryRepository;
    private final QuestionExposureHistoryRepository exposureHistoryRepository;
    private final QuestionRepository questionRepository;
    private final UserRepository userRepository;
    private final QuantGeneratorRegistry quantGeneratorRegistry;
    private final ObjectMapper objectMapper;

    public ExamBuilderService(
            ExamRepository examRepository,
            ExamAttemptRepository attemptRepository,
            ExamQuestionRepository examQuestionRepository,
            UserQuestionHistoryRepository userHistoryRepository,
            QuestionExposureHistoryRepository exposureHistoryRepository,
            QuestionRepository questionRepository,
            UserRepository userRepository,
            QuantGeneratorRegistry quantGeneratorRegistry,
            ObjectMapper objectMapper
    ) {
        this.examRepository = examRepository;
        this.attemptRepository = attemptRepository;
        this.examQuestionRepository = examQuestionRepository;
        this.userHistoryRepository = userHistoryRepository;
        this.exposureHistoryRepository = exposureHistoryRepository;
        this.questionRepository = questionRepository;
        this.userRepository = userRepository;
        this.quantGeneratorRegistry = quantGeneratorRegistry;
        this.objectMapper = objectMapper;
    }

    @Transactional(readOnly = true)
    public List<ExamPackResponse> listExamPacks() {
        return examRepository.findByActiveTrueOrderByIdAsc().stream()
                .map(ExamPackResponse::from)
                .toList();
    }

    @Transactional(readOnly = true)
    public List<ExamAttemptSummaryResponse> listUserAttempts(String email) {
        User user = findUser(email);
        return attemptRepository.findByUserIdOrderByCreatedAtDesc(user.getId()).stream()
                .map(ExamAttemptSummaryResponse::from)
                .toList();
    }

    @Transactional(readOnly = true)
    public GeneratedExamResponse getAttemptQuestions(Long attemptId, String email) {
        User user = findUser(email);
        ExamAttempt attempt = attemptRepository.findByIdAndUserId(attemptId, user.getId())
                .orElseThrow(() -> new ResourceNotFoundException("Exam attempt not found: " + attemptId));

        List<ExamQuestion> eqs = examQuestionRepository.findByAttemptIdOrderByQuestionOrderAsc(attemptId);
        return buildResponse(attempt, eqs, List.of());
    }

    @Transactional
    public GeneratedExamResponse generateExam(GenerateExamRequest request, String email) {
        User user = findUser(email);
        Exam exam = examRepository.findByCodeIgnoreCase(request.examCode().trim())
                .orElseThrow(() -> new ResourceNotFoundException("Exam format not found: " + request.examCode()));

        if (exam.getSections().isEmpty()) {
            throw new ApiException(HttpStatus.BAD_REQUEST, "Exam format has no configured sections.");
        }

        DifficultyFilterMode diffMode = resolveDifficultyMode(request, exam);
        int[] pcts = resolvePercentages(request, diffMode, exam);
        long seed = request.seed() != null ? request.seed() : Math.abs(SECURE_RANDOM.nextLong());
        Random rng = new Random(seed);

        ExamAttempt attempt = new ExamAttempt();
        attempt.setUser(user);
        attempt.setExam(exam);
        attempt.setExamMode(request.examMode() != null ? request.examMode() : exam.getExamMode());
        attempt.setDifficultyMode(diffMode);
        attempt.setEasyPct(pcts[0]);
        attempt.setMediumPct(pcts[1]);
        attempt.setHardPct(pcts[2]);
        attempt.setExpertPct(pcts[3]);
        attempt.setRandomSeed(seed);
        attempt.setStatus(AttemptStatus.GENERATED);
        attempt = attemptRepository.save(attempt);

        Set<Long> recentQuestionIds = loadRecentUserQuestionIds(user.getId());
        Set<Long> usedInAttemptIds = new HashSet<>();
        List<ExamQuestion> createdQuestions = new ArrayList<>();
        List<String> poolNotices = new ArrayList<>();
        int questionOrder = 1;
        BigDecimal totalMarks = BigDecimal.ZERO;

        for (int sIdx = 0; sIdx < exam.getSections().size(); sIdx++) {
            ExamSectionConfig sec = exam.getSections().get(sIdx);
            ExamSection effectiveSection = resolveSectionType(sec, request, exam);
            int targetCount = resolveSectionCount(sec, sIdx, exam.getSections().size(), request);

            DifficultyLevel sectionOverride = request.sectionDifficulties() != null
                    ? request.sectionDifficulties().get(effectiveSection)
                    : null;

            Map<DifficultyLevel, Integer> diffAllocation = allocateDifficulties(targetCount, pcts, sectionOverride);

            int selectedInSection = 0;
            for (Map.Entry<DifficultyLevel, Integer> entry : diffAllocation.entrySet()) {
                DifficultyLevel targetDiff = entry.getKey();
                int needed = entry.getValue();
                if (needed <= 0) continue;

                List<Question> picked = pickQuestionsForSlot(
                        effectiveSection,
                        targetDiff,
                        needed,
                        request.topicFilter(),
                        usedInAttemptIds,
                        recentQuestionIds,
                        rng,
                        sec.getMarksPerQuestion(),
                        exam.isNegativeMarkingEnabled() ? sec.getNegativeMarksPerQuestion() : BigDecimal.ZERO
                );

                for (Question q : picked) {
                    usedInAttemptIds.add(q.getId());
                    ExamQuestion eq = persistExamQuestion(attempt, sec, q, effectiveSection, questionOrder++, exam.isShuffleOptions(), rng);
                    createdQuestions.add(eq);
                    totalMarks = totalMarks.add(eq.getMarks());
                    selectedInSection++;
                }
            }

            if (selectedInSection < targetCount) {
                poolNotices.add(String.format(
                        "%s: selected %d of %d requested questions from verified bank (remaining slots need more bank/AI questions).",
                        effectiveSection.name(), selectedInSection, targetCount
                ));
            }
        }

        attempt.setTotalQuestions(createdQuestions.size());
        attempt.setTotalMarks(totalMarks);
        attempt = attemptRepository.save(attempt);

        return buildResponse(attempt, createdQuestions, poolNotices);
    }

    private List<Question> pickQuestionsForSlot(
            ExamSection section,
            DifficultyLevel difficulty,
            int needed,
            String topicFilter,
            Set<Long> usedInAttemptIds,
            Set<Long> recentUserQuestionIds,
            Random rng,
            BigDecimal marks,
            BigDecimal negativeMarks
    ) {
        List<Question> selected = new ArrayList<>();

        // 1. Prefer unseen approved questions from bank matching exact difficulty & topic
        List<Question> strictPool = questionRepository.findApprovedPool(section, difficulty, normalizeFilter(topicFilter));
        List<Question> unseenStrict = strictPool.stream()
                .filter(q -> !usedInAttemptIds.contains(q.getId()) && !recentUserQuestionIds.contains(q.getId()))
                .toList();
        pickWeightedRandom(unseenStrict, needed, rng, selected, usedInAttemptIds);

        // 2. If Quant section still needs more, generate fresh deterministic code-based questions
        while (selected.size() < needed && quantGeneratorRegistry.supports(section)) {
            Question generated = quantGeneratorRegistry.generateAndPersistQuestion(
                    section, difficulty, topicFilter, rng, marks, negativeMarks
            );
            if (usedInAttemptIds.add(generated.getId())) {
                selected.add(generated);
            } else {
                break;
            }
        }

        // 3. Fallback: relax recent-history exclusion (still no duplicates within same attempt)
        if (selected.size() < needed) {
            List<Question> relaxedHistory = strictPool.stream()
                    .filter(q -> !usedInAttemptIds.contains(q.getId()))
                    .toList();
            pickWeightedRandom(relaxedHistory, needed - selected.size(), rng, selected, usedInAttemptIds);
        }

        // 4. Fallback: relax difficulty within same section if bank is small
        if (selected.size() < needed) {
            List<Question> anyDiffPool = questionRepository.findApprovedPool(section, null, normalizeFilter(topicFilter))
                    .stream()
                    .filter(q -> !usedInAttemptIds.contains(q.getId()))
                    .toList();
            pickWeightedRandom(anyDiffPool, needed - selected.size(), rng, selected, usedInAttemptIds);
        }

        return selected;
    }

    private void pickWeightedRandom(
            List<Question> candidates,
            int countNeeded,
            Random rng,
            List<Question> out,
            Set<Long> usedInAttemptIds
    ) {
        if (candidates.isEmpty() || countNeeded <= 0) return;
        List<Question> pool = new ArrayList<>(candidates);

        while (out.size() < countNeeded && !pool.isEmpty()) {
            double totalWeight = 0.0;
            double[] weights = new double[pool.size()];
            for (int i = 0; i < pool.size(); i++) {
                long usage = pool.get(i).getUsageCount() != null ? pool.get(i).getUsageCount() : 0L;
                double w = 1.0 / (1.0 + usage);
                weights[i] = w;
                totalWeight += w;
            }

            double r = rng.nextDouble() * totalWeight;
            double cumulative = 0.0;
            int chosenIdx = pool.size() - 1;
            for (int i = 0; i < pool.size(); i++) {
                cumulative += weights[i];
                if (r <= cumulative) {
                    chosenIdx = i;
                    break;
                }
            }

            Question chosen = pool.remove(chosenIdx);
            if (usedInAttemptIds.add(chosen.getId())) {
                out.add(chosen);
            }
        }
    }

    private ExamQuestion persistExamQuestion(
            ExamAttempt attempt,
            ExamSectionConfig sec,
            Question q,
            ExamSection effectiveSection,
            int order,
            boolean shuffleOptions,
            Random rng
    ) {
        List<QuestionOption> rawOptions = new ArrayList<>(q.getOptions());
        if (shuffleOptions && rawOptions.size() > 1) {
            Collections.shuffle(rawOptions, rng);
        }

        Long correctOptionId = null;
        List<ShuffledOptionDto> optionDtos = new ArrayList<>();
        for (int i = 0; i < rawOptions.size(); i++) {
            QuestionOption opt = rawOptions.get(i);
            String label = String.valueOf((char) ('A' + i));
            if (opt.isCorrect()) {
                correctOptionId = opt.getId();
            }
            optionDtos.add(new ShuffledOptionDto(opt.getId(), label, opt.getOptionText()));
        }

        String optionsJson;
        try {
            optionsJson = objectMapper.writeValueAsString(optionDtos);
        } catch (Exception ex) {
            throw new IllegalStateException("Failed to serialize shuffled options", ex);
        }

        ExamQuestion eq = new ExamQuestion();
        eq.setAttempt(attempt);
        eq.setExamSection(sec);
        eq.setQuestion(q);
        eq.setSectionType(effectiveSection);
        eq.setQuestionOrder(order);
        eq.setShuffledOptionsJson(optionsJson);
        eq.setCorrectOptionId(correctOptionId);
        eq.setMarks(sec.getMarksPerQuestion());
        eq.setNegativeMarks(attempt.getExam().isNegativeMarkingEnabled() ? sec.getNegativeMarksPerQuestion() : BigDecimal.ZERO);
        eq = examQuestionRepository.save(eq);

        q.setUsageCount((q.getUsageCount() != null ? q.getUsageCount() : 0L) + 1L);
        questionRepository.save(q);

        UserQuestionHistory uqh = new UserQuestionHistory();
        uqh.setUser(attempt.getUser());
        uqh.setQuestion(q);
        uqh.setAttempt(attempt);
        userHistoryRepository.save(uqh);

        QuestionExposureHistory qeh = new QuestionExposureHistory();
        qeh.setQuestion(q);
        qeh.setAttempt(attempt);
        exposureHistoryRepository.save(qeh);

        return eq;
    }

    private GeneratedExamResponse buildResponse(
            ExamAttempt attempt,
            List<ExamQuestion> examQuestions,
            List<String> poolNotices
    ) {
        Map<String, Integer> diffBreakdown = new LinkedHashMap<>();
        for (DifficultyLevel d : DifficultyLevel.values()) {
            diffBreakdown.put(d.name(), 0);
        }
        Map<String, Integer> sectionBreakdown = new LinkedHashMap<>();
        List<ExamQuestionViewResponse> views = new ArrayList<>();

        for (ExamQuestion eq : examQuestions) {
            Question q = eq.getQuestion();
            diffBreakdown.merge(q.getDifficulty().name(), 1, Integer::sum);
            sectionBreakdown.merge(eq.getSectionType().name(), 1, Integer::sum);

            List<ShuffledOptionDto> options;
            try {
                options = objectMapper.readValue(eq.getShuffledOptionsJson(), new TypeReference<>() {});
            } catch (Exception ex) {
                options = List.of();
            }

            views.add(new ExamQuestionViewResponse(
                    eq.getId(),
                    q.getId(),
                    eq.getSectionType(),
                    q.getCategory().getTopic(),
                    q.getCategory().getSubtopic(),
                    q.getDifficulty(),
                    q.getQuestionType(),
                    q.getSource().getSourceType(),
                    q.getSource().getLabel(),
                    eq.getQuestionOrder(),
                    q.getQuestionText(),
                    q.getExpectedTimeSeconds(),
                    eq.getMarks(),
                    eq.getNegativeMarks(),
                    options
            ));
        }

        return new GeneratedExamResponse(
                ExamAttemptSummaryResponse.from(attempt),
                attempt.getExam().getTotalDurationMinutes(),
                attempt.getExam().isSectionNavigationLocked(),
                diffBreakdown,
                sectionBreakdown,
                poolNotices,
                views
        );
    }

    private Set<Long> loadRecentUserQuestionIds(Long userId) {
        List<Long> recentAttemptIds = attemptRepository.findRecentAttemptIdsByUserId(
                userId, PageRequest.of(0, RECENT_ATTEMPTS_EXCLUSION_WINDOW)
        );
        if (recentAttemptIds.isEmpty()) {
            return Set.of();
        }
        return new HashSet<>(userHistoryRepository.findDistinctQuestionIdsByAttemptIdIn(recentAttemptIds));
    }

    private DifficultyFilterMode resolveDifficultyMode(GenerateExamRequest req, Exam exam) {
        if (req.difficultyMode() != null) {
            return req.difficultyMode();
        }
        if ("PRIME_CHALLENGE".equalsIgnoreCase(exam.getCode()) || "DIGITAL_CHALLENGE".equalsIgnoreCase(exam.getCode())) {
            return DifficultyFilterMode.CUSTOM;
        }
        return DifficultyFilterMode.MIXED;
    }

    private int[] resolvePercentages(GenerateExamRequest req, DifficultyFilterMode mode, Exam exam) {
        return switch (mode) {
            case EASY -> new int[]{100, 0, 0, 0};
            case MEDIUM -> new int[]{0, 100, 0, 0};
            case HARD -> new int[]{0, 0, 100, 0};
            case EXPERT -> new int[]{0, 0, 0, 100};
            case MIXED -> new int[]{20, 40, 30, 10};
            case CUSTOM -> {
                if (req.easyPct() == null && "PRIME_CHALLENGE".equalsIgnoreCase(exam.getCode())) {
                    yield new int[]{0, 20, 50, 30};
                }
                if (req.easyPct() == null && "DIGITAL_CHALLENGE".equalsIgnoreCase(exam.getCode())) {
                    yield new int[]{10, 45, 35, 10};
                }
                int e = req.easyPct() != null ? req.easyPct() : 0;
                int m = req.mediumPct() != null ? req.mediumPct() : 0;
                int h = req.hardPct() != null ? req.hardPct() : 0;
                int ex = req.expertPct() != null ? req.expertPct() : 0;
                if (e + m + h + ex != 100) {
                    throw new ApiException(HttpStatus.BAD_REQUEST, "Custom difficulty percentages must sum to 100%.");
                }
                yield new int[]{e, m, h, ex};
            }
        };
    }

    private Map<DifficultyLevel, Integer> allocateDifficulties(
            int total,
            int[] pcts,
            DifficultyLevel sectionOverride
    ) {
        Map<DifficultyLevel, Integer> map = new EnumMap<>(DifficultyLevel.class);
        if (sectionOverride != null) {
            for (DifficultyLevel d : DifficultyLevel.values()) {
                map.put(d, d == sectionOverride ? total : 0);
            }
            return map;
        }

        DifficultyLevel[] levels = DifficultyLevel.values();
        int assigned = 0;
        double[] remainders = new double[4];
        for (int i = 0; i < 4; i++) {
            double exact = (total * pcts[i]) / 100.0;
            int floorVal = (int) Math.floor(exact);
            map.put(levels[i], floorVal);
            remainders[i] = exact - floorVal;
            assigned += floorVal;
        }

        int leftover = total - assigned;
        while (leftover > 0) {
            int bestIdx = 0;
            for (int i = 1; i < 4; i++) {
                if (remainders[i] > remainders[bestIdx]) {
                    bestIdx = i;
                }
            }
            map.put(levels[bestIdx], map.get(levels[bestIdx]) + 1);
            remainders[bestIdx] = -1.0;
            leftover--;
        }
        return map;
    }

    private ExamSection resolveSectionType(ExamSectionConfig sec, GenerateExamRequest req, Exam exam) {
        if ("TOPIC_PRACTICE".equalsIgnoreCase(exam.getCode()) && req.customSection() != null) {
            return req.customSection();
        }
        return sec.getSectionType();
    }

    private int resolveSectionCount(ExamSectionConfig sec, int idx, int totalSections, GenerateExamRequest req) {
        if (req.customQuestionCount() == null) {
            return sec.getQuestionCount();
        }
        if (totalSections == 1) {
            return req.customQuestionCount();
        }
        int base = req.customQuestionCount() / totalSections;
        int rem = req.customQuestionCount() % totalSections;
        return base + (idx < rem ? 1 : 0);
    }

    private String normalizeFilter(String topicFilter) {
        return (topicFilter == null || topicFilter.isBlank()) ? null : topicFilter.trim();
    }

    private User findUser(String email) {
        return userRepository.findByEmailIgnoreCase(email)
                .orElseThrow(() -> new ResourceNotFoundException("User not found: " + email));
    }
}
