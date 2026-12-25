package com.nqtmaster.module.coding;

import org.springframework.data.jpa.repository.JpaRepository;

import java.util.List;
import java.util.Optional;

public interface CodingSubmissionRepository extends JpaRepository<CodingSubmission, Long> {
    Optional<CodingSubmission> findByIdAndUserId(Long id, Long userId);
    List<CodingSubmission> findByUserIdAndCodingProblemIdOrderBySubmittedAtDesc(Long userId, Long codingProblemId);
    List<CodingSubmission> findByUserIdAndCodingProblemIdAndSubmissionModeOrderBySubmittedAtDesc(
            Long userId,
            Long codingProblemId,
            SubmissionMode submissionMode
    );
    List<CodingSubmission> findByUserIdAndAttemptIdAndSubmissionModeOrderBySubmittedAtDesc(
            Long userId,
            Long attemptId,
            SubmissionMode submissionMode
    );
    List<CodingSubmission> findByUserIdOrderBySubmittedAtDesc(Long userId);
}
