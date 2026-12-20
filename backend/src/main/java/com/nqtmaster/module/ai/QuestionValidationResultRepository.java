package com.nqtmaster.module.ai;

import org.springframework.data.jpa.repository.JpaRepository;

import java.util.List;

public interface QuestionValidationResultRepository extends JpaRepository<QuestionValidationResult, Long> {
    List<QuestionValidationResult> findTop30ByOrderByValidatedAtDesc();
    long countByPassed(boolean passed);
}
