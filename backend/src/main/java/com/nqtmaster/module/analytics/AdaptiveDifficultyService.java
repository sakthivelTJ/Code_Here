package com.nqtmaster.module.analytics;

import com.nqtmaster.module.coding.CodingVerdict;
import com.nqtmaster.module.question.DifficultyLevel;
import com.nqtmaster.module.question.ExamSection;
import com.nqtmaster.module.user.User;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.math.BigDecimal;
import java.math.RoundingMode;
import java.util.ArrayList;
import java.util.List;

@Service
public class AdaptiveDifficultyService {

    private final AdaptiveLearningProfileRepository profileRepository;

    public AdaptiveDifficultyService(AdaptiveLearningProfileRepository profileRepository) {
        this.profileRepository = profileRepository;
    }

    @Transactional
    public List<AdaptiveLearningProfile> ensureAllSectionProfiles(User user) {
        List<AdaptiveLearningProfile> result = new ArrayList<>();
        for (ExamSection section : ExamSection.values()) {
            AdaptiveLearningProfile p = profileRepository.findByUserIdAndSection(user.getId(), section)
                    .orElseGet(() -> {
                        AdaptiveLearningProfile created = new AdaptiveLearningProfile();
                        created.setUser(user);
                        created.setSection(section);
                        created.setAdaptiveEnabled(true);
                        created.setCurrentDifficulty(DifficultyLevel.MEDIUM);
                        created.setRecommendationNote("Baseline Medium calibration. Complete mocks to adapt automatically.");
                        return profileRepository.save(created);
                    });
            result.add(p);
        }
        return result;
    }

    @Transactional
    public void updateSectionFromPerformance(
            User user,
            ExamSection section,
            double accuracyPct,
            int avgSolvingSeconds,
            int expectedTimeSeconds
    ) {
        AdaptiveLearningProfile profile = profileRepository.findByUserIdAndSection(user.getId(), section)
                .orElseGet(() -> {
                    AdaptiveLearningProfile p = new AdaptiveLearningProfile();
                    p.setUser(user);
                    p.setSection(section);
                    p.setAdaptiveEnabled(true);
                    p.setCurrentDifficulty(DifficultyLevel.MEDIUM);
                    return p;
                });

        profile.setLastAccuracyPct(BigDecimal.valueOf(accuracyPct).setScale(2, RoundingMode.HALF_UP));
        profile.setAvgSolvingSeconds(avgSolvingSeconds);

        if (!profile.isAdaptiveEnabled()) {
            profile.setRecommendationNote("Adaptive mode is paused for " + section.name() + ".");
            profileRepository.save(profile);
            return;
        }

        if (accuracyPct >= 75.0) {
            profile.setConsecutiveHighAccuracy(profile.getConsecutiveHighAccuracy() + 1);
            profile.setConsecutiveLowAccuracy(0);

            if (avgSolvingSeconds > expectedTimeSeconds * 1.35) {
                profile.setRecommendationNote("High accuracy but slow pace (" + avgSolvingSeconds
                        + "s avg). Practice timed drills before increasing difficulty.");
            } else if (profile.getConsecutiveHighAccuracy() >= 2) {
                DifficultyLevel next = stepUp(profile.getCurrentDifficulty());
                profile.setCurrentDifficulty(next);
                profile.setConsecutiveHighAccuracy(0);
                profile.setRecommendationNote("Consistent high accuracy (>=75%). Difficulty calibrated to " + next.name() + ".");
            } else {
                profile.setRecommendationNote("Strong accuracy (" + Math.round(accuracyPct) + "%). One more strong run will promote difficulty.");
            }
        } else if (accuracyPct < 50.0) {
            profile.setConsecutiveLowAccuracy(profile.getConsecutiveLowAccuracy() + 1);
            profile.setConsecutiveHighAccuracy(0);
            DifficultyLevel prev = stepDown(profile.getCurrentDifficulty());
            profile.setCurrentDifficulty(prev);
            profile.setRecommendationNote("Struggling in " + section.name() + " (" + Math.round(accuracyPct)
                    + "%). Stepped down to " + prev.name() + " with guided explanations.");
        } else {
            profile.setConsecutiveHighAccuracy(0);
            profile.setConsecutiveLowAccuracy(0);
            profile.setRecommendationNote("Steady performance (" + Math.round(accuracyPct) + "%). Maintain "
                    + profile.getCurrentDifficulty().name() + " practice.");
        }

        profileRepository.save(profile);
    }

    @Transactional
    public void recordCodingOutcome(User user, CodingVerdict verdict, int passedCases, int totalCases) {
        if (verdict == CodingVerdict.SANDBOX_UNAVAILABLE) {
            return;
        }
        AdaptiveLearningProfile profile = profileRepository.findByUserIdAndSection(user.getId(), ExamSection.CODING)
                .orElseGet(() -> {
                    AdaptiveLearningProfile p = new AdaptiveLearningProfile();
                    p.setUser(user);
                    p.setSection(ExamSection.CODING);
                    p.setAdaptiveEnabled(true);
                    p.setCurrentDifficulty(DifficultyLevel.MEDIUM);
                    return p;
                });

        double passPct = totalCases > 0 ? (passedCases * 100.0 / totalCases) : 0.0;
        profile.setLastAccuracyPct(BigDecimal.valueOf(passPct).setScale(2, RoundingMode.HALF_UP));

        if (!profile.isAdaptiveEnabled()) {
            profileRepository.save(profile);
            return;
        }

        if (verdict == CodingVerdict.ACCEPTED) {
            profile.setConsecutiveHighAccuracy(profile.getConsecutiveHighAccuracy() + 1);
            profile.setConsecutiveLowAccuracy(0);
            if (profile.getConsecutiveHighAccuracy() >= 2) {
                DifficultyLevel next = stepUp(profile.getCurrentDifficulty());
                profile.setCurrentDifficulty(next);
                profile.setConsecutiveHighAccuracy(0);
                profile.setRecommendationNote("Consistent accepted coding solutions. Promoted to " + next.name() + ".");
            } else {
                profile.setRecommendationNote("Accepted solution! Solve one more to advance coding difficulty.");
            }
        } else if (verdict == CodingVerdict.TIME_LIMIT_EXCEEDED) {
            profile.setRecommendationNote("TLE encountered. Practice time-complexity optimization (HashMap, sliding window, prefix sums).");
        } else if (passedCases > 0) {
            profile.setRecommendationNote("Passed " + passedCases + "/" + totalCases
                    + " cases. Practice hidden edge cases: duplicates, boundaries, and 64-bit overflow.");
        } else {
            profile.setConsecutiveLowAccuracy(profile.getConsecutiveLowAccuracy() + 1);
            profile.setConsecutiveHighAccuracy(0);
            DifficultyLevel prev = stepDown(profile.getCurrentDifficulty());
            profile.setCurrentDifficulty(prev);
            profile.setRecommendationNote("Focus on " + prev.name() + " array/string fundamentals and sample tracing.");
        }

        profileRepository.save(profile);
    }

    @Transactional
    public List<AdaptiveLearningProfile> toggleAdaptive(User user, ExamSection section, boolean enabled) {
        List<AdaptiveLearningProfile> profiles = ensureAllSectionProfiles(user);
        for (AdaptiveLearningProfile p : profiles) {
            if (section == null || p.getSection() == section) {
                p.setAdaptiveEnabled(enabled);
                profileRepository.save(p);
            }
        }
        return profileRepository.findByUserIdOrderBySectionAsc(user.getId());
    }

    private DifficultyLevel stepUp(DifficultyLevel current) {
        return switch (current) {
            case EASY -> DifficultyLevel.MEDIUM;
            case MEDIUM -> DifficultyLevel.HARD;
            case HARD, EXPERT -> DifficultyLevel.EXPERT;
        };
    }

    private DifficultyLevel stepDown(DifficultyLevel current) {
        return switch (current) {
            case EXPERT -> DifficultyLevel.HARD;
            case HARD -> DifficultyLevel.MEDIUM;
            case MEDIUM, EASY -> DifficultyLevel.EASY;
        };
    }
}
