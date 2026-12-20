package com.nqtmaster.module.question;

import jakarta.persistence.criteria.Join;
import org.springframework.data.jpa.domain.Specification;

public final class QuestionSpecifications {

    private QuestionSpecifications() {
    }

    public static Specification<Question> withFilters(
            ExamSection section,
            DifficultyLevel difficulty,
            QuestionStatus status,
            SourceType sourceType,
            String topic,
            String search
    ) {
        return (root, query, cb) -> {
            var predicates = cb.conjunction();

            if (section != null) {
                predicates = cb.and(predicates, cb.equal(root.get("section"), section));
            }
            if (difficulty != null) {
                predicates = cb.and(predicates, cb.equal(root.get("difficulty"), difficulty));
            }
            if (status != null) {
                predicates = cb.and(predicates, cb.equal(root.get("status"), status));
            }
            if (sourceType != null) {
                Join<Question, QuestionSource> sourceJoin = root.join("source");
                predicates = cb.and(predicates, cb.equal(sourceJoin.get("sourceType"), sourceType));
            }
            if (topic != null && !topic.isBlank()) {
                Join<Question, QuestionCategory> catJoin = root.join("category");
                predicates = cb.and(
                        predicates,
                        cb.like(cb.lower(catJoin.get("topic")), "%" + topic.trim().toLowerCase() + "%")
                );
            }
            if (search != null && !search.isBlank()) {
                String pattern = "%" + search.trim().toLowerCase() + "%";
                predicates = cb.and(
                        predicates,
                        cb.or(
                                cb.like(cb.lower(root.get("questionText")), pattern),
                                cb.like(cb.lower(root.get("explanation")), pattern)
                        )
                );
            }

            return predicates;
        };
    }
}
