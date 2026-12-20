package com.nqtmaster.module.coding;

import com.nqtmaster.module.question.Question;
import jakarta.persistence.*;

import java.time.Instant;
import java.util.ArrayList;
import java.util.List;

@Entity
@Table(name = "coding_problems")
public class CodingProblem {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @OneToOne(fetch = FetchType.EAGER, optional = false)
    @JoinColumn(name = "question_id", nullable = false, unique = true)
    private Question question;

    @Column(name = "slug", nullable = false, unique = true, length = 120)
    private String slug;

    @Column(name = "title", nullable = false, length = 180)
    private String title;

    @Column(name = "input_format", nullable = false, columnDefinition = "TEXT")
    private String inputFormat;

    @Column(name = "output_format", nullable = false, columnDefinition = "TEXT")
    private String outputFormat;

    @Column(name = "constraints_text", nullable = false, columnDefinition = "TEXT")
    private String constraintsText;

    @Column(name = "sample_explanation", columnDefinition = "TEXT")
    private String sampleExplanation;

    @Column(name = "time_limit_ms", nullable = false)
    private Integer timeLimitMs = 2000;

    @Column(name = "memory_limit_kb", nullable = false)
    private Integer memoryLimitKb = 262144;

    @Column(name = "partial_scoring_enabled", nullable = false)
    private boolean partialScoringEnabled = true;

    @Column(name = "starter_code_java", nullable = false, columnDefinition = "TEXT")
    private String starterCodeJava;

    @Column(name = "starter_code_python", nullable = false, columnDefinition = "TEXT")
    private String starterCodePython;

    @Column(name = "starter_code_cpp", nullable = false, columnDefinition = "TEXT")
    private String starterCodeCpp;

    @Column(name = "reference_solution_java", columnDefinition = "TEXT")
    private String referenceSolutionJava;

    @Column(name = "expected_complexity", length = 120)
    private String expectedComplexity;

    @OneToMany(mappedBy = "codingProblem", cascade = CascadeType.ALL, orphanRemoval = true, fetch = FetchType.LAZY)
    @OrderBy("displayOrder ASC")
    private List<CodingTestCase> testCases = new ArrayList<>();

    @Column(name = "created_at", nullable = false, updatable = false)
    private Instant createdAt;

    public CodingProblem() {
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

    public String getSlug() {
        return slug;
    }

    public void setSlug(String slug) {
        this.slug = slug;
    }

    public String getTitle() {
        return title;
    }

    public void setTitle(String title) {
        this.title = title;
    }

    public String getInputFormat() {
        return inputFormat;
    }

    public void setInputFormat(String inputFormat) {
        this.inputFormat = inputFormat;
    }

    public String getOutputFormat() {
        return outputFormat;
    }

    public void setOutputFormat(String outputFormat) {
        this.outputFormat = outputFormat;
    }

    public String getConstraintsText() {
        return constraintsText;
    }

    public void setConstraintsText(String constraintsText) {
        this.constraintsText = constraintsText;
    }

    public String getSampleExplanation() {
        return sampleExplanation;
    }

    public void setSampleExplanation(String sampleExplanation) {
        this.sampleExplanation = sampleExplanation;
    }

    public Integer getTimeLimitMs() {
        return timeLimitMs;
    }

    public void setTimeLimitMs(Integer timeLimitMs) {
        this.timeLimitMs = timeLimitMs;
    }

    public Integer getMemoryLimitKb() {
        return memoryLimitKb;
    }

    public void setMemoryLimitKb(Integer memoryLimitKb) {
        this.memoryLimitKb = memoryLimitKb;
    }

    public boolean isPartialScoringEnabled() {
        return partialScoringEnabled;
    }

    public void setPartialScoringEnabled(boolean partialScoringEnabled) {
        this.partialScoringEnabled = partialScoringEnabled;
    }

    public String getStarterCodeJava() {
        return starterCodeJava;
    }

    public void setStarterCodeJava(String starterCodeJava) {
        this.starterCodeJava = starterCodeJava;
    }

    public String getStarterCodePython() {
        return starterCodePython;
    }

    public void setStarterCodePython(String starterCodePython) {
        this.starterCodePython = starterCodePython;
    }

    public String getStarterCodeCpp() {
        return starterCodeCpp;
    }

    public void setStarterCodeCpp(String starterCodeCpp) {
        this.starterCodeCpp = starterCodeCpp;
    }

    public String getReferenceSolutionJava() {
        return referenceSolutionJava;
    }

    public void setReferenceSolutionJava(String referenceSolutionJava) {
        this.referenceSolutionJava = referenceSolutionJava;
    }

    public String getExpectedComplexity() {
        return expectedComplexity;
    }

    public void setExpectedComplexity(String expectedComplexity) {
        this.expectedComplexity = expectedComplexity;
    }

    public List<CodingTestCase> getTestCases() {
        return testCases;
    }
}
