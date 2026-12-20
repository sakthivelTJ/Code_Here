package com.nqtmaster.module.question;

import jakarta.persistence.*;
import java.time.Instant;

@Entity
@Table(name = "question_sources")
public class QuestionSource {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @Enumerated(EnumType.STRING)
    @Column(name = "source_type", nullable = false, unique = true, length = 40)
    private SourceType sourceType;

    @Column(name = "label", nullable = false, length = 120)
    private String label;

    @Column(name = "reference_note", length = 255)
    private String referenceNote;

    @Column(name = "confidence_level", nullable = false, length = 30)
    private String confidenceLevel = "HIGH";

    @Column(name = "created_at", nullable = false, updatable = false)
    private Instant createdAt;

    public QuestionSource() {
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

    public void setId(Long id) {
        this.id = id;
    }

    public SourceType getSourceType() {
        return sourceType;
    }

    public void setSourceType(SourceType sourceType) {
        this.sourceType = sourceType;
    }

    public String getLabel() {
        return label;
    }

    public void setLabel(String label) {
        this.label = label;
    }

    public String getReferenceNote() {
        return referenceNote;
    }

    public void setReferenceNote(String referenceNote) {
        this.referenceNote = referenceNote;
    }

    public String getConfidenceLevel() {
        return confidenceLevel;
    }

    public void setConfidenceLevel(String confidenceLevel) {
        this.confidenceLevel = confidenceLevel;
    }

    public Instant getCreatedAt() {
        return createdAt;
    }
}
