package com.nqtmaster.module.exam;

import com.fasterxml.jackson.core.type.TypeReference;
import com.fasterxml.jackson.databind.ObjectMapper;
import com.nqtmaster.common.exception.ApiException;
import com.nqtmaster.common.exception.ResourceNotFoundException;
import com.nqtmaster.module.analytics.AnalyticsService;
import com.nqtmaster.module.exam.dto.*;
import com.nqtmaster.module.question.Question;
import com.nqtmaster.module.question.QuestionRepository;
import com.nqtmaster.module.user.User;
import com.nqtmaster.module.user.UserRepository;
import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.math.BigDecimal;
import java.math.RoundingMode;
import java.time.Duration;
import java.time.Instant;
import java.util.*;

@Service
public class ExamExecutionService {

    private static final long TIMER_GRACE_SECONDS = 3L;

    private final ExamAttemptRepository attemptRepository;
    private final ExamQuestionRepository examQuestionRepository;
    private final UserResponseRepository userResponseRepository;
    private final ProctorEventRepository proctorEventRepository;
    private final QuestionRepository questionRepository;
    private final UserRepository userRepository;
    private final AnalyticsService analyticsService;
    private final ObjectMapper objectMapper;

    public ExamExecutionService(
            ExamAttemptRepository attemptRepository,
            ExamQuestionRepository examQuestionRepository,
            UserResponseRepository userResponseRepository,
            ProctorEventRepository proctorEventRepository,
            QuestionRepository questionRepository,
            UserRepository userRepository,
            AnalyticsService analyticsService,
            ObjectMapper objectMapper
    ) {
        this.attemptRepository = attemptRepository;
        this.examQuestionRepository = examQuestionRepository;
        this.userResponseRepository = userResponseRepository;
        this.proctorEventRepository = proctorEventRepository;
        this.questionRepository = questionRepository;
        this.userRepository = userRepository;
        this.analyticsService = analyticsService;
        this.objectMapper = objectMapper;
    }

    @Transactional
    public ExamSessionResponse startOrResumeExam(Long attemptId, String email) {
        ExamAttempt attempt = loadOwnedAttempt(attemptId, email);

        if (attempt.getStatus() == AttemptStatus.SUBMITTED || attempt.getStatus() == AttemptStatus.TIMED_OUT) {
            throw new ApiException(HttpStatus.CONFLICT, "This exam attempt has already been submitted.");
        }

        Instant now = Instant.now();
        if (attempt.getStatus() == AttemptStatus.GENERATED) {
            attempt.setStatus(AttemptStatus.IN_PROGRESS);
            attempt.setStartedAt(now);
            attempt.setActiveSectionOrder(1);
            int durationMin = attempt.getExam().getTotalDurationMinutes() != null
                    ? attempt.getExam().getTotalDurationMinutes()
                    : 0;
            if (attempt.getExamMode() == ExamMode.REAL_EXAM && durationMin > 0) {
                attempt.setExpiresAt(now.plus(Duration.ofMinutes(durationMin)));
            }
            attempt = attemptRepository.save(attempt);
        } else if (isExpired(attempt, now)) {
            gradeAndFinalize(attempt, true);
            throw new ApiException(HttpStatus.CONFLICT, "Exam time has expired and your attempt was auto-submitted.");
        }

        List<ExamQuestion> eqs = examQuestionRepository.findByAttemptIdOrderByQuestionOrderAsc(attemptId);
        List<UserResponse> saved = userResponseRepository.findByAttemptId(attemptId);

        Long remainingSeconds = attempt.getExpiresAt() != null
                ? Math.max(0L, Duration.between(now, attempt.getExpiresAt()).getSeconds())
                : null;

        List<ExamSessionResponse.SessionSectionDto> sectionDtos = attempt.getExam().getSections().stream()
                .map(s -> new ExamSessionResponse.SessionSectionDto(
                        s.getId(),
                        s.getSectionType(),
                        s.getTitle(),
                        s.getSectionOrder(),
                        s.getDurationMinutes()
                ))
                .toList();

        List<ExamSessionResponse.SessionQuestionDto> questionDtos = eqs.stream()
                .map(eq -> new ExamSessionResponse.SessionQuestionDto(
                        eq.getId(),
                        eq.getQuestion().getId(),
                        eq.getExamSection() != null ? eq.getExamSection().getSectionOrder() : 1,
                        eq.getSectionType(),
                        eq.getQuestion().getCategory().getTopic(),
                        eq.getQuestion().getCategory().getSubtopic(),
                        eq.getQuestion().getDifficulty().name(),
                        eq.getQuestion().getQuestionType().name(),
                        eq.getQuestion().getSource().getLabel(),
                        eq.getQuestionOrder(),
                        eq.getQuestion().getQuestionText(),
                        eq.getQuestion().getExpectedTimeSeconds(),
                        eq.getMarks(),
                        eq.getNegativeMarks(),
                        parseOptions(eq.getShuffledOptionsJson())
                ))
                .toList();

        List<ExamSessionResponse.SavedResponseDto> savedDtos = saved.stream()
                .map(r -> new ExamSessionResponse.SavedResponseDto(
                        r.getExamQuestion().getId(),
                        r.getSelectedOptionId(),
                        r.isMarkedForReview(),
                        r.isVisited(),
                        r.getTimeSpentSeconds()
                ))
                .toList();

        return new ExamSessionResponse(
                attempt.getId(),
                attempt.getExam().getCode(),
                attempt.getExam().getTitle(),
                attempt.getExamMode(),
                attempt.getStatus(),
                attempt.getExam().isSectionNavigationLocked(),
                attempt.getActiveSectionOrder(),
                attempt.getExam().getTotalDurationMinutes(),
                attempt.getStartedAt(),
                attempt.getExpiresAt(),
                now,
                remainingSeconds,
                attempt.getTabSwitchCount(),
                attempt.getFocusLossCount(),
                sectionDtos,
                questionDtos,
                savedDtos
        );
    }

    @Transactional
    public SaveResponseResult saveResponse(Long attemptId, SaveResponseRequest req, String email) {
        ExamAttempt attempt = loadOwnedAttempt(attemptId, email);
        if (attempt.getStatus() == AttemptStatus.GENERATED) {
            throw new ApiException(HttpStatus.BAD_REQUEST, "Exam has not been started yet.");
        }
        if (attempt.getStatus() == AttemptStatus.SUBMITTED || attempt.getStatus() == AttemptStatus.TIMED_OUT) {
            throw new ApiException(HttpStatus.CONFLICT, "Exam has already been submitted.");
        }

        Instant now = Instant.now();
        if (isExpiredWithGrace(attempt, now)) {
            gradeAndFinalize(attempt, true);
            return new SaveResponseResult(
                    req.examQuestionId(),
                    req.selectedOptionId(),
                    Boolean.TRUE.equals(req.markedForReview()),
                    true,
                    req.timeSpentSeconds() != null ? req.timeSpentSeconds() : 0,
                    now,
                    true,
                    null
            );
        }

        ExamQuestion eq = examQuestionRepository.findById(req.examQuestionId())
                .filter(item -> item.getAttempt().getId().equals(attemptId))
                .orElseThrow(() -> new ResourceNotFoundException("Question does not belong to this exam attempt."));

        int eqSectionOrder = eq.getExamSection() != null ? eq.getExamSection().getSectionOrder() : 1;
        if (attempt.getExamMode() == ExamMode.REAL_EXAM
                && attempt.getExam().isSectionNavigationLocked()
                && eqSectionOrder != attempt.getActiveSectionOrder()) {
            throw new ApiException(HttpStatus.BAD_REQUEST, "Cannot modify questions outside the active locked section.");
        }

        if (req.selectedOptionId() != null) {
            List<ShuffledOptionDto> validOpts = parseOptions(eq.getShuffledOptionsJson());
            boolean matches = validOpts.stream().anyMatch(o -> o.optionId().equals(req.selectedOptionId()));
            if (!matches) {
                throw new ApiException(HttpStatus.BAD_REQUEST, "Selected option is invalid for this question.");
            }
        }

        UserResponse response = userResponseRepository
                .findByAttemptIdAndExamQuestionId(attemptId, eq.getId())
                .orElseGet(() -> {
                    UserResponse ur = new UserResponse();
                    ur.setAttempt(attempt);
                    ur.setExamQuestion(eq);
                    return ur;
                });

        response.setSelectedOptionId(req.selectedOptionId());
        if (req.markedForReview() != null) {
            response.setMarkedForReview(req.markedForReview());
        }
        response.setVisited(req.visited() != null ? req.visited() : true);
        if (req.timeSpentSeconds() != null) {
            response.setTimeSpentSeconds(Math.max(response.getTimeSpentSeconds(), req.timeSpentSeconds()));
        }
        response.setAnsweredAt(req.selectedOptionId() != null ? now : null);
        response = userResponseRepository.save(response);

        SaveResponseResult.PracticeFeedback feedback = null;
        if (attempt.getExamMode() == ExamMode.PRACTICE
                && Boolean.TRUE.equals(req.checkAnswer())
                && req.selectedOptionId() != null) {
            boolean isCorrect = Objects.equals(req.selectedOptionId(), eq.getCorrectOptionId());
            Question q = eq.getQuestion();
            feedback = new SaveResponseResult.PracticeFeedback(
                    isCorrect,
                    eq.getCorrectOptionId(),
                    q.getExplanation(),
                    q.getSolutionSteps(),
                    q.getFormulaHint()
            );
        }

        return new SaveResponseResult(
                eq.getId(),
                response.getSelectedOptionId(),
                response.isMarkedForReview(),
                response.isVisited(),
                response.getTimeSpentSeconds(),
                now,
                false,
                feedback
        );
    }

    @Transactional
    public ExamSessionResponse advanceSection(Long attemptId, String email) {
        ExamAttempt attempt = loadOwnedAttempt(attemptId, email);
        if (attempt.getStatus() != AttemptStatus.IN_PROGRESS) {
            throw new ApiException(HttpStatus.BAD_REQUEST, "Exam is not currently in progress.");
        }
        int maxOrder = attempt.getExam().getSections().stream()
                .mapToInt(ExamSectionConfig::getSectionOrder)
                .max()
                .orElse(1);
        if (attempt.getActiveSectionOrder() < maxOrder) {
            attempt.setActiveSectionOrder(attempt.getActiveSectionOrder() + 1);
            attemptRepository.save(attempt);
        }
        return startOrResumeExam(attemptId, email);
    }

    @Transactional
    public void logProctorEvent(Long attemptId, ProctorEventRequest req, String email) {
        ExamAttempt attempt = loadOwnedAttempt(attemptId, email);
        if (attempt.getStatus() != AttemptStatus.IN_PROGRESS) {
            return;
        }

        ProctorEvent event = new ProctorEvent();
        event.setAttempt(attempt);
        event.setUser(attempt.getUser());
        event.setEventType(req.eventType());
        event.setDetails(req.details());
        proctorEventRepository.save(event);

        if (req.eventType() == ProctorEventType.TAB_SWITCH) {
            attempt.setTabSwitchCount(attempt.getTabSwitchCount() + 1);
        } else if (req.eventType() == ProctorEventType.FOCUS_LOST) {
            attempt.setFocusLossCount(attempt.getFocusLossCount() + 1);
        }
        attemptRepository.save(attempt);
    }

    @Transactional
    public ExamResultResponse submitExam(Long attemptId, String email) {
        ExamAttempt attempt = loadOwnedAttempt(attemptId, email);
        if (attempt.getStatus() == AttemptStatus.GENERATED) {
            throw new ApiException(HttpStatus.BAD_REQUEST, "Cannot submit an exam that has not started.");
        }
        if (attempt.getStatus() == AttemptStatus.SUBMITTED || attempt.getStatus() == AttemptStatus.TIMED_OUT) {
            return buildResultResponse(attempt);
        }

        boolean timedOut = isExpiredWithGrace(attempt, Instant.now());
        gradeAndFinalize(attempt, timedOut);
        return buildResultResponse(attempt);
    }

    @Transactional(readOnly = true)
    public ExamResultResponse getResults(Long attemptId, String email) {
        ExamAttempt attempt = loadOwnedAttempt(attemptId, email);
        if (attempt.getStatus() != AttemptStatus.SUBMITTED && attempt.getStatus() != AttemptStatus.TIMED_OUT) {
            throw new ApiException(HttpStatus.BAD_REQUEST, "Results are only available after exam submission.");
        }
        return buildResultResponse(attempt);
    }

    private void gradeAndFinalize(ExamAttempt attempt, boolean timedOut) {
        List<ExamQuestion> examQuestions = examQuestionRepository.findByAttemptIdOrderByQuestionOrderAsc(attempt.getId());
        Map<Long, UserResponse> responseByEqId = new HashMap<>();
        for (UserResponse ur : userResponseRepository.findByAttemptId(attempt.getId())) {
            responseByEqId.put(ur.getExamQuestion().getId(), ur);
        }

        BigDecimal totalScore = BigDecimal.ZERO;
        int attempted = 0;
        int correct = 0;

        for (ExamQuestion eq : examQuestions) {
            UserResponse ur = responseByEqId.get(eq.getId());
            if (ur == null) {
                ur = new UserResponse();
                ur.setAttempt(attempt);
                ur.setExamQuestion(eq);
            }

            Question q = eq.getQuestion();
            if (ur.getSelectedOptionId() != null) {
                attempted++;
                boolean isRight = Objects.equals(ur.getSelectedOptionId(), eq.getCorrectOptionId());
                ur.setIsCorrect(isRight);
                if (isRight) {
                    correct++;
                    ur.setMarksAwarded(eq.getMarks());
                    totalScore = totalScore.add(eq.getMarks());
                    q.setCorrectCount((q.getCorrectCount() != null ? q.getCorrectCount() : 0L) + 1L);
                } else {
                    BigDecimal neg = eq.getNegativeMarks() != null ? eq.getNegativeMarks() : BigDecimal.ZERO;
                    ur.setMarksAwarded(neg.negate());
                    totalScore = totalScore.subtract(neg);
                }
                q.setAttemptCount((q.getAttemptCount() != null ? q.getAttemptCount() : 0L) + 1L);
                questionRepository.save(q);
            } else {
                ur.setIsCorrect(null);
                ur.setMarksAwarded(BigDecimal.ZERO);
            }
            userResponseRepository.save(ur);
        }

        BigDecimal accuracy = attempted > 0
                ? BigDecimal.valueOf(correct * 100.0 / attempted).setScale(2, RoundingMode.HALF_UP)
                : BigDecimal.ZERO;

        attempt.setScore(totalScore.setScale(2, RoundingMode.HALF_UP));
        attempt.setAccuracyPct(accuracy);
        attempt.setSubmittedAt(Instant.now());
        attempt.setStatus(timedOut ? AttemptStatus.TIMED_OUT : AttemptStatus.SUBMITTED);
        attempt = attemptRepository.save(attempt);
        analyticsService.recordCompletedAttempt(attempt);
    }

    private ExamResultResponse buildResultResponse(ExamAttempt attempt) {
        List<ExamQuestion> examQuestions = examQuestionRepository.findByAttemptIdOrderByQuestionOrderAsc(attempt.getId());
        Map<Long, UserResponse> responseByEqId = new HashMap<>();
        for (UserResponse ur : userResponseRepository.findByAttemptId(attempt.getId())) {
            responseByEqId.put(ur.getExamQuestion().getId(), ur);
        }

        int attempted = 0;
        int correct = 0;
        int wrong = 0;
        int skipped = 0;

        Map<String, BreakdownAccumulator> secMap = new LinkedHashMap<>();
        Map<String, BreakdownAccumulator> topicMap = new LinkedHashMap<>();
        Map<String, BreakdownAccumulator> diffMap = new LinkedHashMap<>();
        List<ExamResultResponse.QuestionReviewDto> reviews = new ArrayList<>();

        for (ExamQuestion eq : examQuestions) {
            UserResponse ur = responseByEqId.get(eq.getId());
            Long selectedOptId = ur != null ? ur.getSelectedOptionId() : null;
            boolean isSkipped = selectedOptId == null;
            boolean isRight = !isSkipped && Boolean.TRUE.equals(ur.getIsCorrect());
            BigDecimal awarded = ur != null ? ur.getMarksAwarded() : BigDecimal.ZERO;
            int timeSpent = ur != null ? ur.getTimeSpentSeconds() : 0;

            if (isSkipped) {
                skipped++;
            } else {
                attempted++;
                if (isRight) correct++;
                else wrong++;
            }

            Question q = eq.getQuestion();
            secMap.computeIfAbsent(eq.getSectionType().name(), BreakdownAccumulator::new)
                    .record(isSkipped, isRight, awarded, eq.getMarks());
            topicMap.computeIfAbsent(q.getCategory().getTopic(), BreakdownAccumulator::new)
                    .record(isSkipped, isRight, awarded, eq.getMarks());
            diffMap.computeIfAbsent(q.getDifficulty().name(), BreakdownAccumulator::new)
                    .record(isSkipped, isRight, awarded, eq.getMarks());

            reviews.add(new ExamResultResponse.QuestionReviewDto(
                    eq.getId(),
                    q.getId(),
                    eq.getQuestionOrder(),
                    eq.getSectionType(),
                    q.getCategory().getTopic(),
                    q.getDifficulty(),
                    q.getSource().getLabel(),
                    q.getQuestionText(),
                    parseOptions(eq.getShuffledOptionsJson()),
                    selectedOptId,
                    eq.getCorrectOptionId(),
                    isRight,
                    isSkipped,
                    awarded,
                    eq.getMarks(),
                    timeSpent,
                    q.getExplanation(),
                    q.getSolutionSteps(),
                    q.getFormulaHint()
            ));
        }

        List<ExamResultResponse.ProctorEventDto> proctorDtos = proctorEventRepository
                .findByAttemptIdOrderByOccurredAtAsc(attempt.getId())
                .stream()
                .map(pe -> new ExamResultResponse.ProctorEventDto(pe.getEventType(), pe.getDetails(), pe.getOccurredAt()))
                .toList();

        long usedSeconds = (attempt.getStartedAt() != null && attempt.getSubmittedAt() != null)
                ? Math.max(0L, Duration.between(attempt.getStartedAt(), attempt.getSubmittedAt()).getSeconds())
                : 0L;

        return new ExamResultResponse(
                attempt.getId(),
                attempt.getExam().getCode(),
                attempt.getExam().getTitle(),
                attempt.getExamMode(),
                attempt.getStatus(),
                attempt.getRandomSeed(),
                attempt.getStartedAt(),
                attempt.getSubmittedAt(),
                usedSeconds,
                examQuestions.size(),
                attempted,
                correct,
                wrong,
                skipped,
                attempt.getTotalMarks(),
                attempt.getScore(),
                attempt.getAccuracyPct(),
                attempt.getTabSwitchCount(),
                attempt.getFocusLossCount(),
                secMap.values().stream().map(BreakdownAccumulator::toDto).toList(),
                topicMap.values().stream().map(BreakdownAccumulator::toDto).toList(),
                diffMap.values().stream().map(BreakdownAccumulator::toDto).toList(),
                proctorDtos,
                reviews
        );
    }

    private ExamAttempt loadOwnedAttempt(Long attemptId, String email) {
        User user = userRepository.findByEmailIgnoreCase(email)
                .orElseThrow(() -> new ResourceNotFoundException("User not found: " + email));
        return attemptRepository.findByIdAndUserId(attemptId, user.getId())
                .orElseThrow(() -> new ResourceNotFoundException("Exam attempt not found: " + attemptId));
    }

    private boolean isExpired(ExamAttempt attempt, Instant now) {
        return attempt.getExpiresAt() != null && now.isAfter(attempt.getExpiresAt());
    }

    private boolean isExpiredWithGrace(ExamAttempt attempt, Instant now) {
        return attempt.getExpiresAt() != null && now.isAfter(attempt.getExpiresAt().plusSeconds(TIMER_GRACE_SECONDS));
    }

    private List<ShuffledOptionDto> parseOptions(String json) {
        try {
            return objectMapper.readValue(json, new TypeReference<>() {});
        } catch (Exception ex) {
            return List.of();
        }
    }

    private static class BreakdownAccumulator {
        private final String name;
        private int total;
        private int correct;
        private int wrong;
        private int skipped;
        private BigDecimal score = BigDecimal.ZERO;
        private BigDecimal maxScore = BigDecimal.ZERO;

        BreakdownAccumulator(String name) {
            this.name = name;
        }

        void record(boolean isSkipped, boolean isRight, BigDecimal awarded, BigDecimal max) {
            total++;
            maxScore = maxScore.add(max);
            score = score.add(awarded);
            if (isSkipped) skipped++;
            else if (isRight) correct++;
            else wrong++;
        }

        ExamResultResponse.BreakdownItem toDto() {
            int attempted = correct + wrong;
            BigDecimal acc = attempted > 0
                    ? BigDecimal.valueOf(correct * 100.0 / attempted).setScale(2, RoundingMode.HALF_UP)
                    : BigDecimal.ZERO;
            return new ExamResultResponse.BreakdownItem(name, total, correct, wrong, skipped, score, maxScore, acc);
        }
    }
}
