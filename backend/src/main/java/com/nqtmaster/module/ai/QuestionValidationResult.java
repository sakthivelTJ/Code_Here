package com.nqtmaster.module.ai;

import com.nqtmaster.module.question.Question;
import jakarta.persistence.*;

import java.time.Instant;

@Entity
@Table(name = "question_validation_results")
public class QuestionValidationResult {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @ManyToOne(fetch = FetchType.LAZY)
    @JoinColumn(name = "question_id")
    private Question question;

    @ManyToOne(fetch = FetchType.LAZY)
    @JoinColumn(name = "generation_log_id")
    private QuestionGenerationLog generationLog;

    @Column(name = "question_text_preview", nullable = false, length = 300)
    private String questionTextPreview;

    @Column(name = "passed", nullable = false)
    private boolean passed;

    @Column(name = "schema_valid", nullable = false)
    private boolean schemaValid;

    @Column(name = "fields_complete", nullable = false)
    private boolean fieldsComplete;

    @Column(name = "unique_options", nullable = false)
    private boolean uniqueOptions;

    @Column(name = "not_duplicate", nullable = false)
    private boolean notDuplicate;

    @Column(name = "syllabus_relevant", nullable = false)
    private boolean syllabusRelevant;

    @Column(name = "difficulty_valid", nullable = false)
    private boolean difficultyValid;

    @Column(name = "ambiguity_check_passed", nullable = false)
    private boolean ambiguityCheckPassed;

    @Column(name = "independent_solver_matched", nullable = false)
    private boolean independentSolverMatched;

    @Column(name = "deterministic_verified", nullable = false)
    private boolean deterministicVerified = false;

    @Column(name = "rejection_reason", length = 500)
    private String rejectionReason;

    @Column(name = "validated_at", nullable = false, updatable = false)
    private Instant validatedAt;

    public QuestionValidationResult() {
    }

    @PrePersist
    void prePersist() {
        if (this.validatedAt == null) {
            this.validatedAt = Instant.now();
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

    public QuestionGenerationLog getGenerationLog() {
        return generationLog;
    }

    public void setGenerationLog(QuestionGenerationLog generationLog) {
        this.generationLog = generationLog;
    }

    public String getQuestionTextPreview() {
        return questionTextPreview;
    }

    public void setQuestionTextPreview(String questionTextPreview) {
        this.questionTextPreview = questionTextPreview;
    }

    public boolean isPassed() {
        return passed;
    }

    public void setPassed(boolean passed) {
        this.passed = passed;
    }

    public boolean isSchemaValid() {
        return schemaValid;
    }

    public void setSchemaValid(boolean schemaValid) {
        this.schemaValid = schemaValid;
    }

    public boolean isFieldsComplete() {
        return fieldsComplete;
    }

    public void setFieldsComplete(boolean fieldsComplete) {
        this.fieldsComplete = fieldsComplete;
    }

    public boolean isUniqueOptions() {
        return uniqueOptions;
    }

    public void setUniqueOptions(boolean uniqueOptions) {
        this.uniqueOptions = uniqueOptions;
    }

    public boolean isNotDuplicate() {
        return notDuplicate;
    }

    public void setNotDuplicate(boolean notDuplicate) {
        this.notDuplicate = notDuplicate;
    }

    public boolean isSyllabusRelevant() {
        return syllabusRelevant;
    }

    public void setSyllabusRelevant(boolean syllabusRelevant) {
        this.syllabusRelevant = syllabusRelevant;
    }

    public boolean isDifficultyValid() {
        return difficultyValid;
    }

    public void setDifficultyValid(boolean difficultyValid) {
        this.difficultyValid = difficultyValid;
    }

    public boolean isAmbiguityCheckPassed() {
        return ambiguityCheckPassed;
    }

    public void setAmbiguityCheckPassed(boolean ambiguityCheckPassed) {
        this.ambiguityCheckPassed = ambiguityCheckPassed;
    }

    public boolean isIndependentSolverMatched() {
        return independentSolverMatched;
    }

    public void setIndependentSolverMatched(boolean independentSolverMatched) {
        this.independentSolverMatched = independentSolverMatched;
    }

    public boolean isDeterministicVerified() {
        return deterministicVerified;
    }

    public void setDeterministicVerified(boolean deterministicVerified) {
        this.deterministicVerified = deterministicVerified;
    }

    public String getRejectionReason() {
        return rejectionReason;
    }

    public void setRejectionReason(String rejectionReason) {
        this.rejectionReason = rejectionReason;
    }

    public Instant getValidatedAt() {
        return validatedAt;
    }
}
