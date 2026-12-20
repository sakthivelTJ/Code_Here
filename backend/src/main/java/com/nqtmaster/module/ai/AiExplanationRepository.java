package com.nqtmaster.module.ai;

import org.springframework.data.jpa.repository.JpaRepository;

import java.util.Optional;

public interface AiExplanationRepository extends JpaRepository<AiExplanation, Long> {
    Optional<AiExplanation> findByQuestionId(Long questionId);
}
