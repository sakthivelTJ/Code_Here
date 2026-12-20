package com.nqtmaster.module.exam;

import com.nqtmaster.module.question.Question;
import jakarta.persistence.*;

import java.time.Instant;

@Entity
@Table(name = "question_exposure_history")
public class QuestionExposureHistory {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @ManyToOne(fetch = FetchType.LAZY, optional = false)
    @JoinColumn(name = "question_id", nullable = false)
    private Question question;

    @ManyToOne(fetch = FetchType.LAZY, optional = false)
    @JoinColumn(name = "attempt_id", nullable = false)
    private ExamAttempt attempt;

    @Column(name = "exposed_at", nullable = false, updatable = false)
    private Instant exposedAt;

    public QuestionExposureHistory() {
    }

    @PrePersist
    void prePersist() {
        if (this.exposedAt == null) {
            this.exposedAt = Instant.now();
        }
    }

    public Long getId() {
        return id;
    }

    public Question getQuestion() {
        return question;
    }

    public void setQuestion(Question question) {
        this.question = question;
    }

    public ExamAttempt getAttempt() {
        return attempt;
    }

    public void setAttempt(ExamAttempt attempt) {
        this.attempt = attempt;
    }

    public Instant getExposedAt() {
        return exposedAt;
    }
}
