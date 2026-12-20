package com.nqtmaster.module.question;

import org.springframework.data.jpa.repository.JpaRepository;

import java.util.List;
import java.util.Optional;

public interface QuestionCategoryRepository extends JpaRepository<QuestionCategory, Long> {
    List<QuestionCategory> findAllByOrderBySectionAscTopicAscSubtopicAsc();
    List<QuestionCategory> findBySectionOrderByTopicAscSubtopicAsc(ExamSection section);
    Optional<QuestionCategory> findFirstBySectionAndTopicIgnoreCaseAndSubtopicIgnoreCase(
            ExamSection section, String topic, String subtopic
    );
    Optional<QuestionCategory> findFirstBySectionAndTopicIgnoreCase(ExamSection section, String topic);
}
