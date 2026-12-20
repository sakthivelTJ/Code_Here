package com.nqtmaster.module.exam;

import org.springframework.data.jpa.repository.JpaRepository;

import java.util.List;

public interface ExamQuestionRepository extends JpaRepository<ExamQuestion, Long> {
    List<ExamQuestion> findByAttemptIdOrderByQuestionOrderAsc(Long attemptId);
}
