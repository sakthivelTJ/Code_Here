package com.nqtmaster.module.analytics;

import com.nqtmaster.module.question.ExamSection;
import org.springframework.data.jpa.repository.JpaRepository;

import java.util.List;
import java.util.Optional;

public interface UserTopicProgressRepository extends JpaRepository<UserTopicProgress, Long> {
    List<UserTopicProgress> findByUserIdOrderByAccuracyPctAsc(Long userId);
    Optional<UserTopicProgress> findByUserIdAndSectionAndTopic(Long userId, ExamSection section, String topic);
}
