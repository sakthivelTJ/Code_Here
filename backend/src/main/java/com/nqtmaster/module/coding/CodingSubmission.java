package com.nqtmaster.module.coding;

import com.nqtmaster.module.user.User;
import jakarta.persistence.*;

import java.math.BigDecimal;
import java.time.Instant;
import java.util.ArrayList;
import java.util.List;

@Entity
@Table(name = "coding_submissions")
public class CodingSubmission {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @ManyToOne(fetch = FetchType.LAZY, optional = false)
    @JoinColumn(name = "user_id", nullable = false)
    private User user;

    @ManyToOne(fetch = FetchType.EAGER, optional = false)
    @JoinColumn(name = "coding_problem_id", nullable = false)
    private CodingProblem codingProblem;

    @Column(name = "attempt_id")
    private Long attemptId;

    @Enumerated(EnumType.STRING)
    @Column(name = "language", nullable = false, length = 30)
    private CodingLanguage language;

    @Column(name = "source_code", nullable = false, columnDefinition = "MEDIUMTEXT")
    private String sourceCode;

    @Enumerated(EnumType.STRING)
    @Column(name = "submission_mode", nullable = false, length = 20)
    private SubmissionMode submissionMode;

    @Enumerated(EnumType.STRING)
    @Column(name = "verdict", nullable = false, length = 40)
    private CodingVerdict verdict;

    @Column(name = "passed_cases", nullable = false)
    private Integer passedCases = 0;

    @Column(name = "total_cases", nullable = false)
    private Integer totalCases = 0;

    @Column(name = "score_awarded", nullable = false, precision = 6, scale = 2)
    private BigDecimal scoreAwarded = BigDecimal.ZERO;

    @Column(name = "max_score", nullable = false, precision = 6, scale = 2)
    private BigDecimal maxScore = BigDecimal.ZERO;

    @Column(name = "max_runtime_ms")
    private Integer maxRuntimeMs;

    @Column(name = "max_memory_kb")
    private Integer maxMemoryKb;

    @Column(name = "compile_output", columnDefinition = "TEXT")
    private String compileOutput;

    @Column(name = "feedback_summary", columnDefinition = "TEXT")
    private String feedbackSummary;

    @OneToMany(mappedBy = "submission", cascade = CascadeType.ALL, orphanRemoval = true, fetch = FetchType.LAZY)
    private List<CodingTestResult> testResults = new ArrayList<>();

    @Column(name = "submitted_at", nullable = false, updatable = false)
    private Instant submittedAt;

    public CodingSubmission() {
    }

    @PrePersist
    void prePersist() {
        if (this.submittedAt == null) {
            this.submittedAt = Instant.now();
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

    public CodingProblem getCodingProblem() {
        return codingProblem;
    }

    public void setCodingProblem(CodingProblem codingProblem) {
        this.codingProblem = codingProblem;
    }

    public Long getAttemptId() {
        return attemptId;
    }

    public void setAttemptId(Long attemptId) {
        this.attemptId = attemptId;
    }

    public CodingLanguage getLanguage() {
        return language;
    }

    public void setLanguage(CodingLanguage language) {
        this.language = language;
    }

    public String getSourceCode() {
        return sourceCode;
    }

    public void setSourceCode(String sourceCode) {
        this.sourceCode = sourceCode;
    }

    public SubmissionMode getSubmissionMode() {
        return submissionMode;
    }

    public void setSubmissionMode(SubmissionMode submissionMode) {
        this.submissionMode = submissionMode;
    }

    public CodingVerdict getVerdict() {
        return verdict;
    }

    public void setVerdict(CodingVerdict verdict) {
        this.verdict = verdict;
    }

    public Integer getPassedCases() {
        return passedCases;
    }

    public void setPassedCases(Integer passedCases) {
        this.passedCases = passedCases;
    }

    public Integer getTotalCases() {
        return totalCases;
    }

    public void setTotalCases(Integer totalCases) {
        this.totalCases = totalCases;
    }

    public BigDecimal getScoreAwarded() {
        return scoreAwarded;
    }

    public void setScoreAwarded(BigDecimal scoreAwarded) {
        this.scoreAwarded = scoreAwarded;
    }

    public BigDecimal getMaxScore() {
        return maxScore;
    }

    public void setMaxScore(BigDecimal maxScore) {
        this.maxScore = maxScore;
    }

    public Integer getMaxRuntimeMs() {
        return maxRuntimeMs;
    }

    public void setMaxRuntimeMs(Integer maxRuntimeMs) {
        this.maxRuntimeMs = maxRuntimeMs;
    }

    public Integer getMaxMemoryKb() {
        return maxMemoryKb;
    }

    public void setMaxMemoryKb(Integer maxMemoryKb) {
        this.maxMemoryKb = maxMemoryKb;
    }

    public String getCompileOutput() {
        return compileOutput;
    }

    public void setCompileOutput(String compileOutput) {
        this.compileOutput = compileOutput;
    }

    public String getFeedbackSummary() {
        return feedbackSummary;
    }

    public void setFeedbackSummary(String feedbackSummary) {
        this.feedbackSummary = feedbackSummary;
    }

    public List<CodingTestResult> getTestResults() {
        return testResults;
    }

    public Instant getSubmittedAt() {
        return submittedAt;
    }
}
