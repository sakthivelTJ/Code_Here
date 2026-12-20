package com.nqtmaster.module.coding;

import jakarta.persistence.*;

@Entity
@Table(name = "coding_test_results")
public class CodingTestResult {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @ManyToOne(fetch = FetchType.LAZY, optional = false)
    @JoinColumn(name = "submission_id", nullable = false)
    private CodingSubmission submission;

    @ManyToOne(fetch = FetchType.EAGER, optional = false)
    @JoinColumn(name = "test_case_id", nullable = false)
    private CodingTestCase testCase;

    @Column(name = "is_sample", nullable = false)
    private boolean isSample;

    @Column(name = "passed", nullable = false)
    private boolean passed;

    @Column(name = "status_label", nullable = false, length = 40)
    private String statusLabel;

    @Column(name = "runtime_ms")
    private Integer runtimeMs;

    @Column(name = "memory_kb")
    private Integer memoryKb;

    @Column(name = "actual_output", columnDefinition = "TEXT")
    private String actualOutput;

    @Column(name = "error_message", columnDefinition = "TEXT")
    private String errorMessage;

    public CodingTestResult() {
    }

    public Long getId() {
        return id;
    }

    public CodingSubmission getSubmission() {
        return submission;
    }

    public void setSubmission(CodingSubmission submission) {
        this.submission = submission;
    }

    public CodingTestCase getTestCase() {
        return testCase;
    }

    public void setTestCase(CodingTestCase testCase) {
        this.testCase = testCase;
    }

    public boolean isSample() {
        return isSample;
    }

    public void setSample(boolean sample) {
        isSample = sample;
    }

    public boolean isPassed() {
        return passed;
    }

    public void setPassed(boolean passed) {
        this.passed = passed;
    }

    public String getStatusLabel() {
        return statusLabel;
    }

    public void setStatusLabel(String statusLabel) {
        this.statusLabel = statusLabel;
    }

    public Integer getRuntimeMs() {
        return runtimeMs;
    }

    public void setRuntimeMs(Integer runtimeMs) {
        this.runtimeMs = runtimeMs;
    }

    public Integer getMemoryKb() {
        return memoryKb;
    }

    public void setMemoryKb(Integer memoryKb) {
        this.memoryKb = memoryKb;
    }

    public String getActualOutput() {
        return actualOutput;
    }

    public void setActualOutput(String actualOutput) {
        this.actualOutput = actualOutput;
    }

    public String getErrorMessage() {
        return errorMessage;
    }

    public void setErrorMessage(String errorMessage) {
        this.errorMessage = errorMessage;
    }
}
