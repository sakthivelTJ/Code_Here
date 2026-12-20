package com.nqtmaster.module.question;

import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.JpaSpecificationExecutor;
import org.springframework.data.jpa.repository.Query;

import java.util.List;

public interface QuestionRepository extends JpaRepository<Question, Long>, JpaSpecificationExecutor<Question> {

    boolean existsByContentHash(String contentHash);

    boolean existsByContentHashAndIdNot(String contentHash, Long id);

    long countByStatus(QuestionStatus status);

    @Query("SELECT q.section, COUNT(q) FROM Question q WHERE q.status = :status GROUP BY q.section")
    List<Object[]> countGroupedBySection(QuestionStatus status);

    @Query("SELECT q.difficulty, COUNT(q) FROM Question q WHERE q.status = :status GROUP BY q.difficulty")
    List<Object[]> countGroupedByDifficulty(QuestionStatus status);

    @Query("""
            SELECT q FROM Question q
            WHERE q.status = com.nqtmaster.module.question.QuestionStatus.APPROVED
              AND q.section = :section
              AND (:difficulty IS NULL OR q.difficulty = :difficulty)
              AND (:topic IS NULL OR LOWER(q.category.topic) LIKE LOWER(CONCAT('%', :topic, '%')))
            ORDER BY q.usageCount ASC, q.id ASC
            """)
    List<Question> findApprovedPool(
            ExamSection section,
            DifficultyLevel difficulty,
            String topic
    );
}
