package com.nqtmaster.module.exam;

import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;

import java.util.Collection;
import java.util.List;

public interface UserQuestionHistoryRepository extends JpaRepository<UserQuestionHistory, Long> {

    @Query("SELECT DISTINCT h.question.id FROM UserQuestionHistory h WHERE h.attempt.id IN :attemptIds")
    List<Long> findDistinctQuestionIdsByAttemptIdIn(Collection<Long> attemptIds);
}
