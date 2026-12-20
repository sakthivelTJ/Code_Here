package com.nqtmaster.module.ai;

import org.springframework.data.jpa.repository.JpaRepository;

import java.util.List;

public interface QuestionGenerationLogRepository extends JpaRepository<QuestionGenerationLog, Long> {
    List<QuestionGenerationLog> findTop20ByOrderByCreatedAtDesc();
}
