package com.nqtmaster.module.exam;

import org.springframework.data.jpa.repository.JpaRepository;

import java.util.List;

public interface ProctorEventRepository extends JpaRepository<ProctorEvent, Long> {
    List<ProctorEvent> findByAttemptIdOrderByOccurredAtAsc(Long attemptId);
}
