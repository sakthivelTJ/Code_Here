package com.nqtmaster.module.exam;

import com.nqtmaster.module.user.User;
import jakarta.persistence.*;

import java.math.BigDecimal;
import java.time.Instant;

@Entity
@Table(name = "exam_attempts")
public class ExamAttempt {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @ManyToOne(fetch = FetchType.LAZY, optional = false)
    @JoinColumn(name = "user_id", nullable = false)
    private User user;

    @ManyToOne(fetch = FetchType.EAGER, optional = false)
    @JoinColumn(name = "exam_id", nullable = false)
    private Exam exam;

    @Enumerated(EnumType.STRING)
    @Column(name = "exam_mode", nullable = false, length = 30)
    private ExamMode examMode;

    @Enumerated(EnumType.STRING)
    @Column(name = "difficulty_mode", nullable = false, length = 20)
    private DifficultyFilterMode difficultyMode = DifficultyFilterMode.MIXED;

    @Column(name = "easy_pct", nullable = false)
    private Integer easyPct = 20;

    @Column(name = "medium_pct", nullable = false)
    private Integer mediumPct = 40;

    @Column(name = "hard_pct", nullable = false)
    private Integer hardPct = 30;

    @Column(name = "expert_pct", nullable = false)
    private Integer expertPct = 10;

    @Column(name = "random_seed", nullable = false)
    private Long randomSeed;

    @Enumerated(EnumType.STRING)
    @Column(name = "status", nullable = false, length = 30)
    private AttemptStatus status = AttemptStatus.GENERATED;

    @Column(name = "active_section_order", nullable = false)
    private Integer activeSectionOrder = 1;

    @Column(name = "total_questions", nullable = false)
    private Integer totalQuestions = 0;

    @Column(name = "total_marks", nullable = false, precision = 7, scale = 2)
    private BigDecimal totalMarks = BigDecimal.ZERO;

    @Column(name = "score", nullable = false, precision = 7, scale = 2)
    private BigDecimal score = BigDecimal.ZERO;

    @Column(name = "accuracy_pct", nullable = false, precision = 5, scale = 2)
    private BigDecimal accuracyPct = BigDecimal.ZERO;

    @Column(name = "tab_switch_count", nullable = false)
    private Integer tabSwitchCount = 0;

    @Column(name = "focus_loss_count", nullable = false)
    private Integer focusLossCount = 0;

    @Column(name = "started_at")
    private Instant startedAt;

    @Column(name = "expires_at")
    private Instant expiresAt;

    @Column(name = "submitted_at")
    private Instant submittedAt;

    @Column(name = "created_at", nullable = false, updatable = false)
    private Instant createdAt;

    public ExamAttempt() {
    }

    @PrePersist
    void prePersist() {
        if (this.createdAt == null) {
            this.createdAt = Instant.now();
        }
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

    public Exam getExam() {
        return exam;
    }

    public void setExam(Exam exam) {
        this.exam = exam;
    }

    public ExamMode getExamMode() {
        return examMode;
    }

    public void setExamMode(ExamMode examMode) {
        this.examMode = examMode;
    }

    public DifficultyFilterMode getDifficultyMode() {
        return difficultyMode;
    }

    public void setDifficultyMode(DifficultyFilterMode difficultyMode) {
        this.difficultyMode = difficultyMode;
    }

    public Integer getEasyPct() {
        return easyPct;
    }

    public void setEasyPct(Integer easyPct) {
        this.easyPct = easyPct;
    }

    public Integer getMediumPct() {
        return mediumPct;
    }

    public void setMediumPct(Integer mediumPct) {
        this.mediumPct = mediumPct;
    }

    public Integer getHardPct() {
        return hardPct;
    }

    public void setHardPct(Integer hardPct) {
        this.hardPct = hardPct;
    }

    public Integer getExpertPct() {
        return expertPct;
    }

    public void setExpertPct(Integer expertPct) {
        this.expertPct = expertPct;
    }

    public Long getRandomSeed() {
        return randomSeed;
    }

    public void setRandomSeed(Long randomSeed) {
        this.randomSeed = randomSeed;
    }

    public AttemptStatus getStatus() {
        return status;
    }

    public void setStatus(AttemptStatus status) {
        this.status = status;
    }

    public Integer getActiveSectionOrder() {
        return activeSectionOrder;
    }

    public void setActiveSectionOrder(Integer activeSectionOrder) {
        this.activeSectionOrder = activeSectionOrder;
    }

    public Integer getTabSwitchCount() {
        return tabSwitchCount;
    }

    public void setTabSwitchCount(Integer tabSwitchCount) {
        this.tabSwitchCount = tabSwitchCount;
    }

    public Integer getFocusLossCount() {
        return focusLossCount;
    }

    public void setFocusLossCount(Integer focusLossCount) {
        this.focusLossCount = focusLossCount;
    }

    public Integer getTotalQuestions() {
        return totalQuestions;
    }

    public void setTotalQuestions(Integer totalQuestions) {
        this.totalQuestions = totalQuestions;
    }

    public BigDecimal getTotalMarks() {
        return totalMarks;
    }

    public void setTotalMarks(BigDecimal totalMarks) {
        this.totalMarks = totalMarks;
    }

    public BigDecimal getScore() {
        return score;
    }

    public void setScore(BigDecimal score) {
        this.score = score;
    }

    public BigDecimal getAccuracyPct() {
        return accuracyPct;
    }

    public void setAccuracyPct(BigDecimal accuracyPct) {
        this.accuracyPct = accuracyPct;
    }

    public Instant getStartedAt() {
        return startedAt;
    }

    public void setStartedAt(Instant startedAt) {
        this.startedAt = startedAt;
    }

    public Instant getExpiresAt() {
        return expiresAt;
    }

    public void setExpiresAt(Instant expiresAt) {
        this.expiresAt = expiresAt;
    }

    public Instant getSubmittedAt() {
        return submittedAt;
    }

    public void setSubmittedAt(Instant submittedAt) {
        this.submittedAt = submittedAt;
    }

    public Instant getCreatedAt() {
        return createdAt;
    }
}
