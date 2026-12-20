package com.nqtmaster.module.analytics;

import com.nqtmaster.common.exception.ResourceNotFoundException;
import com.nqtmaster.module.analytics.dto.AnalyticsDashboardResponse;
import com.nqtmaster.module.analytics.dto.RecommendationsResponse;
import com.nqtmaster.module.analytics.dto.WeaknessReportResponse;
import com.nqtmaster.module.coding.CodingSubmission;
import com.nqtmaster.module.coding.CodingSubmissionRepository;
import com.nqtmaster.module.coding.CodingVerdict;
import com.nqtmaster.module.coding.SubmissionMode;
import com.nqtmaster.module.exam.*;
import com.nqtmaster.module.question.DifficultyLevel;
import com.nqtmaster.module.question.ExamSection;
import com.nqtmaster.module.question.Question;
import com.nqtmaster.module.user.User;
import com.nqtmaster.module.user.UserRepository;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.math.BigDecimal;
import java.math.RoundingMode;
import java.util.*;

@Service
public class AnalyticsService {

    private static final String DISCLAIMER =
            "Practice analytics track your preparation progress and do not predict official company hiring outcomes.";

    private final PerformanceAnalyticsRepository analyticsRepository;
    private final UserTopicProgressRepository topicProgressRepository;
    private final AdaptiveDifficultyService adaptiveDifficultyService;
    private final WeaknessDetectionService weaknessDetectionService;
    private final ExamQuestionRepository examQuestionRepository;
    private final UserResponseRepository userResponseRepository;
    private final CodingSubmissionRepository codingSubmissionRepository;
    private final UserRepository userRepository;

    public AnalyticsService(
            PerformanceAnalyticsRepository analyticsRepository,
            UserTopicProgressRepository topicProgressRepository,
            AdaptiveDifficultyService adaptiveDifficultyService,
            WeaknessDetectionService weaknessDetectionService,
            ExamQuestionRepository examQuestionRepository,
            UserResponseRepository userResponseRepository,
            CodingSubmissionRepository codingSubmissionRepository,
            UserRepository userRepository
    ) {
        this.analyticsRepository = analyticsRepository;
        this.topicProgressRepository = topicProgressRepository;
        this.adaptiveDifficultyService = adaptiveDifficultyService;
        this.weaknessDetectionService = weaknessDetectionService;
        this.examQuestionRepository = examQuestionRepository;
        this.userResponseRepository = userResponseRepository;
        this.codingSubmissionRepository = codingSubmissionRepository;
        this.userRepository = userRepository;
    }

    @Transactional
    public void recordCompletedAttempt(ExamAttempt attempt) {
        if (analyticsRepository.findByAttemptId(attempt.getId()).isPresent()) {
            return;
        }

        List<ExamQuestion> eqs = examQuestionRepository.findByAttemptIdOrderByQuestionOrderAsc(attempt.getId());
        Map<Long, UserResponse> respByEq = new HashMap<>();
        for (UserResponse ur : userResponseRepository.findByAttemptId(attempt.getId())) {
            respByEq.put(ur.getExamQuestion().getId(), ur);
        }

        int attempted = 0;
        int skipped = 0;
        long totalTime = 0;

        Map<ExamSection, int[]> secStats = new EnumMap<>(ExamSection.class); // [attempted, correct, totalTime, expectedTime]

        for (ExamQuestion eq : eqs) {
            UserResponse ur = respByEq.get(eq.getId());
            Question q = eq.getQuestion();
            int timeSpent = ur != null ? ur.getTimeSpentSeconds() : 0;
            totalTime += timeSpent;

            if (ur != null && ur.getSelectedOptionId() != null) {
                attempted++;
                boolean right = Boolean.TRUE.equals(ur.getIsCorrect());
                updateTopicProgress(attempt.getUser(), eq.getSectionType(), q.getCategory().getTopic(), right, timeSpent);

                int[] agg = secStats.computeIfAbsent(eq.getSectionType(), k -> new int[4]);
                agg[0] += 1;
                if (right) agg[1] += 1;
                agg[2] += timeSpent;
                agg[3] += (q.getExpectedTimeSeconds() != null ? q.getExpectedTimeSeconds() : 60);
            } else {
                skipped++;
            }
        }

        BigDecimal avgTime = attempted > 0
                ? BigDecimal.valueOf(totalTime * 1.0 / attempted).setScale(2, RoundingMode.HALF_UP)
                : BigDecimal.ZERO;

        PerformanceAnalytics pa = new PerformanceAnalytics();
        pa.setUser(attempt.getUser());
        pa.setAttempt(attempt);
        pa.setScore(attempt.getScore());
        pa.setMaxScore(attempt.getTotalMarks());
        pa.setAccuracyPct(attempt.getAccuracyPct());
        pa.setAttemptedCount(attempted);
        pa.setSkippedCount(skipped);
        pa.setAvgTimeSeconds(avgTime);
        analyticsRepository.save(pa);

        for (Map.Entry<ExamSection, int[]> entry : secStats.entrySet()) {
            int[] agg = entry.getValue();
            if (agg[0] > 0) {
                double acc = agg[1] * 100.0 / agg[0];
                int avgSec = Math.round(agg[2] / (float) agg[0]);
                int expSec = Math.round(agg[3] / (float) agg[0]);
                adaptiveDifficultyService.updateSectionFromPerformance(
                        attempt.getUser(), entry.getKey(), acc, avgSec, expSec
                );
            }
        }
    }

    @Transactional(readOnly = true)
    public AnalyticsDashboardResponse getDashboard(String email) {
        User user = findUser(email);
        List<PerformanceAnalytics> history = analyticsRepository.findByUserIdOrderByCreatedAtAsc(user.getId());
        List<UserTopicProgress> topics = topicProgressRepository.findByUserIdOrderByAccuracyPctAsc(user.getId());
        List<CodingSubmission> codingSubs = codingSubmissionRepository.findByUserIdOrderBySubmittedAtDesc(user.getId());

        int totalAttempts = history.size();
        BigDecimal highestPct = BigDecimal.ZERO;
        BigDecimal sumPct = BigDecimal.ZERO;
        BigDecimal sumAcc = BigDecimal.ZERO;
        long totalAttempted = 0;
        long totalSkipped = 0;
        double sumAvgTime = 0.0;

        List<AnalyticsDashboardResponse.TrendPoint> trend = new ArrayList<>();
        for (int i = 0; i < history.size(); i++) {
            PerformanceAnalytics pa = history.get(i);
            BigDecimal scorePct = pa.getMaxScore().compareTo(BigDecimal.ZERO) > 0
                    ? pa.getScore().multiply(BigDecimal.valueOf(100)).divide(pa.getMaxScore(), 2, RoundingMode.HALF_UP)
                    : BigDecimal.ZERO;
            if (scorePct.compareTo(highestPct) > 0) {
                highestPct = scorePct;
            }
            sumPct = sumPct.add(scorePct);
            sumAcc = sumAcc.add(pa.getAccuracyPct());
            totalAttempted += pa.getAttemptedCount();
            totalSkipped += pa.getSkippedCount();
            sumAvgTime += pa.getAvgTimeSeconds().doubleValue();

            trend.add(new AnalyticsDashboardResponse.TrendPoint(
                    pa.getAttempt().getId(),
                    "Attempt #" + (i + 1),
                    pa.getAttempt().getExam().getTitle(),
                    scorePct,
                    pa.getAccuracyPct(),
                    pa.getAvgTimeSeconds(),
                    pa.getCreatedAt()
            ));
        }

        BigDecimal avgScorePct = totalAttempts > 0
                ? sumPct.divide(BigDecimal.valueOf(totalAttempts), 2, RoundingMode.HALF_UP)
                : BigDecimal.ZERO;
        BigDecimal overallAcc = totalAttempts > 0
                ? sumAcc.divide(BigDecimal.valueOf(totalAttempts), 2, RoundingMode.HALF_UP)
                : BigDecimal.ZERO;
        BigDecimal avgSolvingTime = totalAttempts > 0
                ? BigDecimal.valueOf(sumAvgTime / totalAttempts).setScale(2, RoundingMode.HALF_UP)
                : BigDecimal.ZERO;

        List<CodingSubmission> evaluatedCoding = codingSubs.stream()
                .filter(s -> s.getSubmissionMode() == SubmissionMode.SUBMIT && s.getVerdict() != CodingVerdict.SANDBOX_UNAVAILABLE)
                .toList();
        int codingAccepted = (int) evaluatedCoding.stream()
                .filter(s -> s.getVerdict() == CodingVerdict.ACCEPTED)
                .count();
        BigDecimal codingSuccessRate = !evaluatedCoding.isEmpty()
                ? BigDecimal.valueOf(codingAccepted * 100.0 / evaluatedCoding.size()).setScale(2, RoundingMode.HALF_UP)
                : BigDecimal.ZERO;

        // Section performance from topic progress
        Map<ExamSection, int[]> secAgg = new EnumMap<>(ExamSection.class); // [attempts, correct, time]
        for (UserTopicProgress tp : topics) {
            int[] arr = secAgg.computeIfAbsent(tp.getSection(), k -> new int[3]);
            arr[0] += tp.getAttemptsCount();
            arr[1] += tp.getCorrectCount();
            arr[2] += tp.getTotalTimeSeconds().intValue();
        }
        List<AnalyticsDashboardResponse.SectionMetric> sectionPerf = new ArrayList<>();
        for (Map.Entry<ExamSection, int[]> e : secAgg.entrySet()) {
            int[] a = e.getValue();
            BigDecimal acc = a[0] > 0 ? BigDecimal.valueOf(a[1] * 100.0 / a[0]).setScale(2, RoundingMode.HALF_UP) : BigDecimal.ZERO;
            BigDecimal avgT = a[0] > 0 ? BigDecimal.valueOf(a[2] * 1.0 / a[0]).setScale(2, RoundingMode.HALF_UP) : BigDecimal.ZERO;
            sectionPerf.add(new AnalyticsDashboardResponse.SectionMetric(e.getKey().name(), a[0], acc, avgT));
        }

        // Difficulty performance across submitted attempts
        Map<DifficultyLevel, int[]> diffAgg = new EnumMap<>(DifficultyLevel.class);
        for (DifficultyLevel d : DifficultyLevel.values()) {
            diffAgg.put(d, new int[2]);
        }
        for (PerformanceAnalytics pa : history) {
            List<ExamQuestion> eqs = examQuestionRepository.findByAttemptIdOrderByQuestionOrderAsc(pa.getAttempt().getId());
            Map<Long, UserResponse> rMap = new HashMap<>();
            for (UserResponse ur : userResponseRepository.findByAttemptId(pa.getAttempt().getId())) {
                rMap.put(ur.getExamQuestion().getId(), ur);
            }
            for (ExamQuestion eq : eqs) {
                UserResponse ur = rMap.get(eq.getId());
                if (ur != null && ur.getSelectedOptionId() != null) {
                    int[] arr = diffAgg.get(eq.getQuestion().getDifficulty());
                    arr[0]++;
                    if (Boolean.TRUE.equals(ur.getIsCorrect())) arr[1]++;
                }
            }
        }
        List<AnalyticsDashboardResponse.DifficultyMetric> diffPerf = diffAgg.entrySet().stream()
                .map(e -> {
                    int total = e.getValue()[0];
                    int corr = e.getValue()[1];
                    BigDecimal acc = total > 0
                            ? BigDecimal.valueOf(corr * 100.0 / total).setScale(2, RoundingMode.HALF_UP)
                            : BigDecimal.ZERO;
                    return new AnalyticsDashboardResponse.DifficultyMetric(e.getKey().name(), total, corr, acc);
                })
                .toList();

        List<AnalyticsDashboardResponse.TopicMasteryItem> topicItems = topics.stream()
                .map(t -> new AnalyticsDashboardResponse.TopicMasteryItem(
                        t.getSection(), t.getTopic(), t.getAttemptsCount(), t.getCorrectCount(),
                        t.getAccuracyPct(), t.getAvgTimeSeconds(), t.getMasteryLevel()
                ))
                .toList();

        List<AnalyticsDashboardResponse.TopicMasteryItem> strongTopics = topicItems.stream()
                .filter(t -> t.attemptsCount() >= 2 && t.accuracyPct().doubleValue() >= 75.0)
                .sorted(Comparator.comparing(AnalyticsDashboardResponse.TopicMasteryItem::accuracyPct).reversed())
                .limit(5)
                .toList();

        List<AnalyticsDashboardResponse.TopicMasteryItem> weakTopics = topicItems.stream()
                .filter(t -> t.attemptsCount() >= 2 && (t.accuracyPct().doubleValue() < 60.0 || t.avgTimeSeconds().doubleValue() > 90.0))
                .limit(5)
                .toList();

        WeaknessReportResponse weaknessReport = weaknessDetectionService.analyze(history, topics, codingSubs);
        String nextMockCode = !weaknessReport.detectedWeaknesses().isEmpty()
                ? weaknessReport.detectedWeaknesses().get(0).suggestedExamCode()
                : (totalAttempts == 0 ? "QUICK_MOCK" : "FOUNDATION_MOCK");
        String nextMockReason = !weaknessReport.detectedWeaknesses().isEmpty()
                ? weaknessReport.detectedWeaknesses().get(0).recommendation()
                : "Complete a timed mock exam to calibrate your section-level analytics.";

        return new AnalyticsDashboardResponse(
                totalAttempts,
                highestPct,
                avgScorePct,
                overallAcc,
                totalAttempted,
                totalSkipped,
                avgSolvingTime,
                codingSuccessRate,
                evaluatedCoding.size(),
                codingAccepted,
                trend,
                sectionPerf,
                diffPerf,
                topicItems,
                strongTopics,
                weakTopics,
                nextMockCode,
                nextMockReason,
                DISCLAIMER
        );
    }

    @Transactional(readOnly = true)
    public WeaknessReportResponse getWeaknesses(String email) {
        User user = findUser(email);
        List<PerformanceAnalytics> history = analyticsRepository.findByUserIdOrderByCreatedAtAsc(user.getId());
        List<UserTopicProgress> topics = topicProgressRepository.findByUserIdOrderByAccuracyPctAsc(user.getId());
        List<CodingSubmission> codingSubs = codingSubmissionRepository.findByUserIdOrderBySubmittedAtDesc(user.getId());
        return weaknessDetectionService.analyze(history, topics, codingSubs);
    }

    @Transactional
    public RecommendationsResponse getRecommendations(String email) {
        User user = findUser(email);
        List<AdaptiveLearningProfile> profiles = adaptiveDifficultyService.ensureAllSectionProfiles(user);
        WeaknessReportResponse report = getWeaknesses(email);

        List<RecommendationsResponse.AdaptiveProfileDto> profileDtos = profiles.stream()
                .map(p -> new RecommendationsResponse.AdaptiveProfileDto(
                        p.getSection(),
                        p.isAdaptiveEnabled(),
                        p.getCurrentDifficulty(),
                        p.getLastAccuracyPct(),
                        p.getAvgSolvingSeconds(),
                        p.getConsecutiveHighAccuracy(),
                        p.getConsecutiveLowAccuracy(),
                        p.getRecommendationNote()
                ))
                .toList();

        String summary = report.prioritizedRoadmap().isEmpty()
                ? "Start with a Quick Mock to establish your baseline."
                : report.prioritizedRoadmap().get(0).action();

        return new RecommendationsResponse(profileDtos, report.detectedWeaknesses(), summary);
    }

    @Transactional
    public List<RecommendationsResponse.AdaptiveProfileDto> toggleAdaptive(
            String email,
            ExamSection section,
            boolean enabled
    ) {
        User user = findUser(email);
        return adaptiveDifficultyService.toggleAdaptive(user, section, enabled).stream()
                .map(p -> new RecommendationsResponse.AdaptiveProfileDto(
                        p.getSection(),
                        p.isAdaptiveEnabled(),
                        p.getCurrentDifficulty(),
                        p.getLastAccuracyPct(),
                        p.getAvgSolvingSeconds(),
                        p.getConsecutiveHighAccuracy(),
                        p.getConsecutiveLowAccuracy(),
                        p.getRecommendationNote()
                ))
                .toList();
    }

    private void updateTopicProgress(User user, ExamSection section, String topic, boolean correct, int timeSpent) {
        UserTopicProgress tp = topicProgressRepository.findByUserIdAndSectionAndTopic(user.getId(), section, topic)
                .orElseGet(() -> {
                    UserTopicProgress created = new UserTopicProgress();
                    created.setUser(user);
                    created.setSection(section);
                    created.setTopic(topic);
                    return created;
                });

        int newAttempts = tp.getAttemptsCount() + 1;
        int newCorrect = tp.getCorrectCount() + (correct ? 1 : 0);
        long newTotalTime = tp.getTotalTimeSeconds() + timeSpent;
        BigDecimal acc = BigDecimal.valueOf(newCorrect * 100.0 / newAttempts).setScale(2, RoundingMode.HALF_UP);
        BigDecimal avgT = BigDecimal.valueOf(newTotalTime * 1.0 / newAttempts).setScale(2, RoundingMode.HALF_UP);

        tp.setAttemptsCount(newAttempts);
        tp.setCorrectCount(newCorrect);
        tp.setTotalTimeSeconds(newTotalTime);
        tp.setAccuracyPct(acc);
        tp.setAvgTimeSeconds(avgT);
        tp.setMasteryLevel(classifyMastery(newAttempts, acc.doubleValue()));
        topicProgressRepository.save(tp);
    }

    private MasteryLevel classifyMastery(int attempts, double acc) {
        if (attempts >= 5 && acc >= 85.0) return MasteryLevel.MASTER;
        if (attempts >= 3 && acc >= 70.0) return MasteryLevel.PROFICIENT;
        if (attempts >= 2 && acc >= 50.0) return MasteryLevel.DEVELOPING;
        return MasteryLevel.BEGINNER;
    }

    private User findUser(String email) {
        return userRepository.findByEmailIgnoreCase(email)
                .orElseThrow(() -> new ResourceNotFoundException("User not found: " + email));
    }
}
