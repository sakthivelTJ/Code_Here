package com.nqtmaster.module.analytics;

import com.nqtmaster.module.question.ExamSection;
import com.nqtmaster.module.user.User;
import jakarta.persistence.*;

import java.math.BigDecimal;
import java.time.Instant;

@Entity
@Table(name = "user_topic_progress")
public class UserTopicProgress {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @ManyToOne(fetch = FetchType.LAZY, optional = false)
    @JoinColumn(name = "user_id", nullable = false)
    private User user;

    @Enumerated(EnumType.STRING)
    @Column(name = "section", nullable = false, length = 40)
    private ExamSection section;

    @Column(name = "topic", nullable = false, length = 120)
    private String topic;

    @Column(name = "attempts_count", nullable = false)
    private Integer attemptsCount = 0;

    @Column(name = "correct_count", nullable = false)
    private Integer correctCount = 0;

    @Column(name = "total_time_seconds", nullable = false)
    private Long totalTimeSeconds = 0L;

    @Column(name = "accuracy_pct", nullable = false, precision = 5, scale = 2)
    private BigDecimal accuracyPct = BigDecimal.ZERO;

    @Column(name = "avg_time_seconds", nullable = false, precision = 6, scale = 2)
    private BigDecimal avgTimeSeconds = BigDecimal.ZERO;

    @Enumerated(EnumType.STRING)
    @Column(name = "mastery_level", nullable = false, length = 20)
    private MasteryLevel masteryLevel = MasteryLevel.BEGINNER;

    @Column(name = "updated_at", nullable = false)
    private Instant updatedAt;

    public UserTopicProgress() {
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

    public String getTopic() {
        return topic;
    }

    public void setTopic(String topic) {
        this.topic = topic;
    }

    public Integer getAttemptsCount() {
        return attemptsCount;
    }

    public void setAttemptsCount(Integer attemptsCount) {
        this.attemptsCount = attemptsCount;
    }

    public Integer getCorrectCount() {
        return correctCount;
    }

    public void setCorrectCount(Integer correctCount) {
        this.correctCount = correctCount;
    }

    public Long getTotalTimeSeconds() {
        return totalTimeSeconds;
    }

    public void setTotalTimeSeconds(Long totalTimeSeconds) {
        this.totalTimeSeconds = totalTimeSeconds;
    }

    public BigDecimal getAccuracyPct() {
        return accuracyPct;
    }

    public void setAccuracyPct(BigDecimal accuracyPct) {
        this.accuracyPct = accuracyPct;
    }

    public BigDecimal getAvgTimeSeconds() {
        return avgTimeSeconds;
    }

    public void setAvgTimeSeconds(BigDecimal avgTimeSeconds) {
        this.avgTimeSeconds = avgTimeSeconds;
    }

    public MasteryLevel getMasteryLevel() {
        return masteryLevel;
    }

    public void setMasteryLevel(MasteryLevel masteryLevel) {
        this.masteryLevel = masteryLevel;
    }

    public Instant getUpdatedAt() {
        return updatedAt;
    }
}
