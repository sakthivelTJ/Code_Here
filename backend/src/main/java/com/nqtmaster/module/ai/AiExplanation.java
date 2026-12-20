package com.nqtmaster.module.ai;

import com.nqtmaster.module.question.Question;
import jakarta.persistence.*;

import java.time.Instant;

@Entity
@Table(name = "ai_explanations")
public class AiExplanation {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @OneToOne(fetch = FetchType.LAZY, optional = false)
    @JoinColumn(name = "question_id", nullable = false, unique = true)
    private Question question;

    @Column(name = "explanation_text", nullable = false, columnDefinition = "TEXT")
    private String explanationText;

    @Column(name = "solution_steps", columnDefinition = "TEXT")
    private String solutionSteps;

    @Column(name = "short_trick", length = 500)
    private String shortTrick;

    @Column(name = "alternative_approach", columnDefinition = "TEXT")
    private String alternativeApproach;

    @Column(name = "provider_name", nullable = false, length = 60)
    private String providerName;

    @Column(name = "created_at", nullable = false, updatable = false)
    private Instant createdAt;

    public AiExplanation() {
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

    public Question getQuestion() {
        return question;
    }

    public void setQuestion(Question question) {
        this.question = question;
    }

    public String getExplanationText() {
        return explanationText;
    }

    public void setExplanationText(String explanationText) {
        this.explanationText = explanationText;
    }

    public String getSolutionSteps() {
        return solutionSteps;
    }

    public void setSolutionSteps(String solutionSteps) {
        this.solutionSteps = solutionSteps;
    }

    public String getShortTrick() {
        return shortTrick;
    }

    public void setShortTrick(String shortTrick) {
        this.shortTrick = shortTrick;
    }

    public String getAlternativeApproach() {
        return alternativeApproach;
    }

    public void setAlternativeApproach(String alternativeApproach) {
        this.alternativeApproach = alternativeApproach;
    }

    public String getProviderName() {
        return providerName;
    }

    public void setProviderName(String providerName) {
        this.providerName = providerName;
    }

    public Instant getCreatedAt() {
        return createdAt;
    }
}
