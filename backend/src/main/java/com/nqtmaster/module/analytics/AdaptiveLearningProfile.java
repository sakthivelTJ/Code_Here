package com.nqtmaster.module.analytics;

import com.nqtmaster.module.question.DifficultyLevel;
import com.nqtmaster.module.question.ExamSection;
import com.nqtmaster.module.user.User;
import jakarta.persistence.*;

import java.math.BigDecimal;
import java.time.Instant;

@Entity
@Table(name = "adaptive_learning_profiles")
public class AdaptiveLearningProfile {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @ManyToOne(fetch = FetchType.LAZY, optional = false)
    @JoinColumn(name = "user_id", nullable = false)
    private User user;

    @Enumerated(EnumType.STRING)
    @Column(name = "section", nullable = false, length = 40)
    private ExamSection section;

    @Column(name = "adaptive_enabled", nullable = false)
    private boolean adaptiveEnabled = true;

    @Enumerated(EnumType.STRING)
    @Column(name = "current_difficulty", nullable = false, length = 20)
    private DifficultyLevel currentDifficulty = DifficultyLevel.MEDIUM;

    @Column(name = "consecutive_high_accuracy", nullable = false)
    private Integer consecutiveHighAccuracy = 0;

    @Column(name = "consecutive_low_accuracy", nullable = false)
    private Integer consecutiveLowAccuracy = 0;

    @Column(name = "last_accuracy_pct", nullable = false, precision = 5, scale = 2)
    private BigDecimal lastAccuracyPct = BigDecimal.ZERO;

    @Column(name = "avg_solving_seconds", nullable = false)
    private Integer avgSolvingSeconds = 60;

    @Column(name = "recommendation_note", length = 500)
    private String recommendationNote;

    @Column(name = "updated_at", nullable = false)
    private Instant updatedAt;

    public AdaptiveLearningProfile() {
    }

    @PrePersist
    @PreUpdate
    void touch() {
        this.updatedAt = Instant.now();
    }

    public Long getId() {
        return id;
    }

    public User getUser() {
        return user;
    }

    public void setUser(User user) {
        this.user = user;
    }

    public ExamSection getSection() {
        return section;
    }

    public void setSection(ExamSection section) {
        this.section = section;
    }

    public boolean isAdaptiveEnabled() {
        return adaptiveEnabled;
    }

    public void setAdaptiveEnabled(boolean adaptiveEnabled) {
        this.adaptiveEnabled = adaptiveEnabled;
    }

    public DifficultyLevel getCurrentDifficulty() {
        return currentDifficulty;
    }

    public void setCurrentDifficulty(DifficultyLevel currentDifficulty) {
        this.currentDifficulty = currentDifficulty;
    }

    public Integer getConsecutiveHighAccuracy() {
        return consecutiveHighAccuracy;
    }

    public void setConsecutiveHighAccuracy(Integer consecutiveHighAccuracy) {
        this.consecutiveHighAccuracy = consecutiveHighAccuracy;
    }

    public Integer getConsecutiveLowAccuracy() {
        return consecutiveLowAccuracy;
    }

    public void setConsecutiveLowAccuracy(Integer consecutiveLowAccuracy) {
        this.consecutiveLowAccuracy = consecutiveLowAccuracy;
    }

    public BigDecimal getLastAccuracyPct() {
        return lastAccuracyPct;
    }

    public void setLastAccuracyPct(BigDecimal lastAccuracyPct) {
        this.lastAccuracyPct = lastAccuracyPct;
    }

    public Integer getAvgSolvingSeconds() {
        return avgSolvingSeconds;
    }

    public void setAvgSolvingSeconds(Integer avgSolvingSeconds) {
        this.avgSolvingSeconds = avgSolvingSeconds;
    }

    public String getRecommendationNote() {
        return recommendationNote;
    }

    public void setRecommendationNote(String recommendationNote) {
        this.recommendationNote = recommendationNote;
    }

    public Instant getUpdatedAt() {
        return updatedAt;
    }
}
