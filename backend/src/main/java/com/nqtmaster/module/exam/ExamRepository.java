package com.nqtmaster.module.exam;

import org.springframework.data.jpa.repository.JpaRepository;

import java.util.List;
import java.util.Optional;

public interface ExamRepository extends JpaRepository<Exam, Long> {
    List<Exam> findByActiveTrueOrderByIdAsc();
    Optional<Exam> findByCodeIgnoreCase(String code);
}
