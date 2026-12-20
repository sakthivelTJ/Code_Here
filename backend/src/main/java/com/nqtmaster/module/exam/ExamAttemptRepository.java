package com.nqtmaster.module.exam;

import org.springframework.data.domain.Pageable;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;

import java.util.List;
import java.util.Optional;

public interface ExamAttemptRepository extends JpaRepository<ExamAttempt, Long> {

    List<ExamAttempt> findByUserIdOrderByCreatedAtDesc(Long userId);

    Optional<ExamAttempt> findByIdAndUserId(Long id, Long userId);

    @Query("SELECT ea.id FROM ExamAttempt ea WHERE ea.user.id = :userId ORDER BY ea.createdAt DESC")
    List<Long> findRecentAttemptIdsByUserId(Long userId, Pageable pageable);
}
