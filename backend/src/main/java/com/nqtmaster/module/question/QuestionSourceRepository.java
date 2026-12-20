package com.nqtmaster.module.question;

import org.springframework.data.jpa.repository.JpaRepository;

import java.util.Optional;

public interface QuestionSourceRepository extends JpaRepository<QuestionSource, Long> {
    Optional<QuestionSource> findBySourceType(SourceType sourceType);
}
