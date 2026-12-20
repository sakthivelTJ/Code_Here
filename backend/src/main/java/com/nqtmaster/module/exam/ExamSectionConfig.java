package com.nqtmaster.module.exam;

import com.nqtmaster.module.question.ExamSection;
import jakarta.persistence.*;

import java.math.BigDecimal;

@Entity
@Table(name = "exam_sections")
public class ExamSectionConfig {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @ManyToOne(fetch = FetchType.LAZY, optional = false)
    @JoinColumn(name = "exam_id", nullable = false)
    private Exam exam;

    @Enumerated(EnumType.STRING)
    @Column(name = "section_type", nullable = false, length = 40)
    private ExamSection sectionType;

    @Column(name = "title", nullable = false, length = 140)
    private String title;

    @Column(name = "section_order", nullable = false)
    private Integer sectionOrder;

    @Column(name = "question_count", nullable = false)
    private Integer questionCount;

    @Column(name = "duration_minutes", nullable = false)
    private Integer durationMinutes;

    @Column(name = "marks_per_question", nullable = false, precision = 5, scale = 2)
    private BigDecimal marksPerQuestion = BigDecimal.ONE;

    @Column(name = "negative_marks_per_question", nullable = false, precision = 5, scale = 2)
    private BigDecimal negativeMarksPerQuestion = BigDecimal.ZERO;

    public ExamSectionConfig() {
    }

    public Long getId() {
        return id;
    }

    public Exam getExam() {
        return exam;
    }

    public void setExam(Exam exam) {
        this.exam = exam;
    }

    public ExamSection getSectionType() {
        return sectionType;
    }

    public void setSectionType(ExamSection sectionType) {
        this.sectionType = sectionType;
    }

    public String getTitle() {
        return title;
    }

    public void setTitle(String title) {
        this.title = title;
    }

    public Integer getSectionOrder() {
        return sectionOrder;
    }

    public void setSectionOrder(Integer sectionOrder) {
        this.sectionOrder = sectionOrder;
    }

    public Integer getQuestionCount() {
        return questionCount;
    }

    public void setQuestionCount(Integer questionCount) {
        this.questionCount = questionCount;
    }

    public Integer getDurationMinutes() {
        return durationMinutes;
    }

    public void setDurationMinutes(Integer durationMinutes) {
        this.durationMinutes = durationMinutes;
    }

    public BigDecimal getMarksPerQuestion() {
        return marksPerQuestion;
    }

    public void setMarksPerQuestion(BigDecimal marksPerQuestion) {
        this.marksPerQuestion = marksPerQuestion;
    }

    public BigDecimal getNegativeMarksPerQuestion() {
        return negativeMarksPerQuestion;
    }

    public void setNegativeMarksPerQuestion(BigDecimal negativeMarksPerQuestion) {
        this.negativeMarksPerQuestion = negativeMarksPerQuestion;
    }
}
