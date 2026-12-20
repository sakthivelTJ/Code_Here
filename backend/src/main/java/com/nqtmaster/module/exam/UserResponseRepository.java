package com.nqtmaster.module.exam;

import org.springframework.data.jpa.repository.JpaRepository;

import java.util.List;
import java.util.Optional;

public interface UserResponseRepository extends JpaRepository<UserResponse, Long> {
    List<UserResponse> findByAttemptId(Long attemptId);
    Optional<UserResponse> findByAttemptIdAndExamQuestionId(Long attemptId, Long examQuestionId);
}
