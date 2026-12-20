package com.nqtmaster.module.analytics;

import com.nqtmaster.module.question.ExamSection;
import org.springframework.data.jpa.repository.JpaRepository;

import java.util.List;
import java.util.Optional;

public interface AdaptiveLearningProfileRepository extends JpaRepository<AdaptiveLearningProfile, Long> {
    List<AdaptiveLearningProfile> findByUserIdOrderBySectionAsc(Long userId);
    Optional<AdaptiveLearningProfile> findByUserIdAndSection(Long userId, ExamSection section);
}
