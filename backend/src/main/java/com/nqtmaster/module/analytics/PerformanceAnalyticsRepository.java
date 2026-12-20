package com.nqtmaster.module.analytics;

import org.springframework.data.jpa.repository.JpaRepository;

import java.util.List;
import java.util.Optional;

public interface PerformanceAnalyticsRepository extends JpaRepository<PerformanceAnalytics, Long> {
    List<PerformanceAnalytics> findByUserIdOrderByCreatedAtAsc(Long userId);
    Optional<PerformanceAnalytics> findByAttemptId(Long attemptId);
}
