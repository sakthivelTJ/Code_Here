package com.nqtmaster.module.exam;

import com.nqtmaster.module.question.ExamSection;
import com.nqtmaster.module.question.Question;
import jakarta.persistence.*;

import java.math.BigDecimal;

@Entity
@Table(name = "exam_questions")
public class ExamQuestion {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @ManyToOne(fetch = FetchType.LAZY, optional = false)
    @JoinColumn(name = "attempt_id", nullable = false)
    private ExamAttempt attempt;

    @ManyToOne(fetch = FetchType.LAZY)
    @JoinColumn(name = "exam_section_id")
    private ExamSectionConfig examSection;

    @ManyToOne(fetch = FetchType.EAGER, optional = false)
    @JoinColumn(name = "question_id", nullable = false)
    private Question question;

    @Enumerated(EnumType.STRING)
    @Column(name = "section_type", nullable = false, length = 40)
    private ExamSection sectionType;

    @Column(name = "question_order", nullable = false)
    private Integer questionOrder;

    @Column(name = "shuffled_options_json", nullable = false, columnDefinition = "TEXT")
    private String shuffledOptionsJson;

    @Column(name = "correct_option_id")
    private Long correctOptionId;

    @Column(name = "marks", nullable = false, precision = 5, scale = 2)
    private BigDecimal marks = BigDecimal.ONE;

    @Column(name = "negative_marks", nullable = false, precision = 5, scale = 2)
    private BigDecimal negativeMarks = BigDecimal.ZERO;

    public ExamQuestion() {
    }

    public Long getId() {
        return id;
    }

    public ExamAttempt getAttempt() {
        return attempt;
    }

    public void setAttempt(ExamAttempt attempt) {
        this.attempt = attempt;
    }

    public ExamSectionConfig getExamSection() {
        return examSection;
    }

    public void setExamSection(ExamSectionConfig examSection) {
        this.examSection = examSection;
    }

    public Question getQuestion() {
        return question;
    }

    public void setQuestion(Question question) {
        this.question = question;
    }

    public ExamSection getSectionType() {
        return sectionType;
    }

    public void setSectionType(ExamSection sectionType) {
        this.sectionType = sectionType;
    }

    public Integer getQuestionOrder() {
        return questionOrder;
    }

    public void setQuestionOrder(Integer questionOrder) {
        this.questionOrder = questionOrder;
    }

    public String getShuffledOptionsJson() {
        return shuffledOptionsJson;
    }

    public void setShuffledOptionsJson(String shuffledOptionsJson) {
        this.shuffledOptionsJson = shuffledOptionsJson;
    }

    public Long getCorrectOptionId() {
        return correctOptionId;
    }

    public void setCorrectOptionId(Long correctOptionId) {
        this.correctOptionId = correctOptionId;
    }

    public BigDecimal getMarks() {
        return marks;
    }

    public void setMarks(BigDecimal marks) {
        this.marks = marks;
    }

    public BigDecimal getNegativeMarks() {
        return negativeMarks;
    }

    public void setNegativeMarks(BigDecimal negativeMarks) {
        this.negativeMarks = negativeMarks;
    }
}
