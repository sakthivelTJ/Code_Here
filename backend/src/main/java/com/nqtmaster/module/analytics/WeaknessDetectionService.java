package com.nqtmaster.module.analytics;

import com.nqtmaster.module.analytics.dto.WeaknessReportResponse;
import com.nqtmaster.module.coding.CodingSubmission;
import com.nqtmaster.module.coding.CodingVerdict;
import com.nqtmaster.module.question.ExamSection;
import org.springframework.stereotype.Service;

import java.util.ArrayList;
import java.util.List;
import java.util.Map;
import java.util.stream.Collectors;

@Service
public class WeaknessDetectionService {

    public WeaknessReportResponse analyze(
            List<PerformanceAnalytics> attemptHistory,
            List<UserTopicProgress> topicProgress,
            List<CodingSubmission> codingSubmissions
    ) {
        List<WeaknessReportResponse.WeaknessItem> weaknesses = new ArrayList<>();

        // Case 1: High accuracy (>=70%) but low speed (avgTime > 85s)
        if (!attemptHistory.isEmpty()) {
            double avgAcc = attemptHistory.stream()
                    .mapToDouble(a -> a.getAccuracyPct().doubleValue())
                    .average()
                    .orElse(0.0);
            double avgTime = attemptHistory.stream()
                    .mapToDouble(a -> a.getAvgTimeSeconds().doubleValue())
                    .average()
                    .orElse(0.0);

            if (avgAcc >= 70.0 && avgTime > 85.0) {
                weaknesses.add(new WeaknessReportResponse.WeaknessItem(
                        "HIGH_ACCURACY_LOW_SPEED",
                        "MEDIUM",
                        "High Accuracy but Slow Pacing",
                        String.format("Average accuracy is %.1f%%, but average solving time is %.1fs/question.", avgAcc, avgTime),
                        "Practice timed Quick Mock sprints to build calculation shortcuts and reduce per-question time.",
                        "QUICK_MOCK",
                        null,
                        "MEDIUM"
                ));
            }
        }

        // Case 2: Low accuracy (<60%) in specific topics
        for (UserTopicProgress tp : topicProgress) {
            if (tp.getAttemptsCount() >= 2 && tp.getAccuracyPct().doubleValue() < 60.0) {
                weaknesses.add(new WeaknessReportResponse.WeaknessItem(
                        "LOW_TOPIC_ACCURACY",
                        "HIGH",
                        "Low Accuracy in " + tp.getTopic(),
                        String.format("%d/%d correct (%.1f%%) in %s.", tp.getCorrectCount(), tp.getAttemptsCount(), tp.getAccuracyPct().doubleValue(), tp.getSection().name()),
                        "Focus on " + tp.getTopic() + " fundamentals in Topic-Wise Practice with step-by-step explanations.",
                        "TOPIC_PRACTICE",
                        tp.getTopic(),
                        "EASY"
                ));
            }
        }

        // Case 4: Good foundation performance (>=70%) but weaker Advanced Aptitude (<60%)
        Map<ExamSection, Double> sectionAcc = topicProgress.stream()
                .collect(Collectors.groupingBy(
                        UserTopicProgress::getSection,
                        Collectors.averagingDouble(t -> t.getAccuracyPct().doubleValue())
                ));
        Double numAcc = sectionAcc.get(ExamSection.NUMERICAL);
        Double advAcc = sectionAcc.get(ExamSection.ADVANCED_APTITUDE);
        if (numAcc != null && advAcc != null && numAcc >= 70.0 && advAcc < 60.0) {
            weaknesses.add(new WeaknessReportResponse.WeaknessItem(
                    "FOUNDATION_STRONG_ADV_WEAK",
                    "HIGH",
                    "Strong Foundation, Lower Advanced Aptitude",
                    String.format("Numerical accuracy is %.1f%% vs %.1f%% in Advanced Aptitude.", numAcc, advAcc),
                    "Practice complex multi-step quantitative, reverse percentage, and conditional P&C problems.",
                    "ADVANCED_APTITUDE",
                    null,
                    "HARD"
            ));
        }

        // Case 3 & Case 5: Coding hidden test case failures & optimization gaps
        List<CodingSubmission> evaluated = codingSubmissions.stream()
                .filter(s -> s.getVerdict() != CodingVerdict.SANDBOX_UNAVAILABLE)
                .toList();

        long partialOrWrong = evaluated.stream()
                .filter(s -> (s.getVerdict() == CodingVerdict.PARTIAL || s.getVerdict() == CodingVerdict.WRONG_ANSWER)
                        && s.getPassedCases() > 0)
                .count();
        if (partialOrWrong > 0) {
            weaknesses.add(new WeaknessReportResponse.WeaknessItem(
                    "CODING_HIDDEN_EDGE_CASES",
                    "HIGH",
                    "Coding Solutions Failing Hidden Edge Cases",
                    partialOrWrong + " submission(s) passed sample/partial cases but failed hidden checks.",
                    "Practice boundary conditions, duplicate handling, negative inputs, and 64-bit integer overflow.",
                    "ADVANCED_CODING",
                    null,
                    "MEDIUM"
            ));
        }

        long tleCount = evaluated.stream()
                .filter(s -> s.getVerdict() == CodingVerdict.TIME_LIMIT_EXCEEDED)
                .count();
        if (tleCount > 0) {
            weaknesses.add(new WeaknessReportResponse.WeaknessItem(
                    "CODING_OPTIMIZATION_GAP",
                    "MEDIUM",
                    "Algorithm Time Complexity Optimization Needed",
                    tleCount + " coding submission(s) hit Time Limit Exceeded.",
                    "Replace nested brute-force loops with HashMap, two pointers, sliding window, or prefix sums.",
                    "ADVANCED_CODING",
                    null,
                    "HARD"
            ));
        }

        // Build prioritized roadmap
        List<WeaknessReportResponse.RoadmapStep> roadmap = new ArrayList<>();
        int priority = 1;
        for (WeaknessReportResponse.WeaknessItem w : weaknesses) {
            roadmap.add(new WeaknessReportResponse.RoadmapStep(
                    priority++,
                    w.title(),
                    w.recommendation(),
                    w.suggestedExamCode()
            ));
        }
        if (roadmap.isEmpty()) {
            roadmap.add(new WeaknessReportResponse.RoadmapStep(
                    1,
                    "Build Baseline Diagnostic Data",
                    "Complete a Quick Mock and at least one Coding Lab problem so the weakness engine can calibrate your roadmap.",
                    "QUICK_MOCK"
            ));
        }

        return new WeaknessReportResponse(weaknesses, roadmap);
    }
}
