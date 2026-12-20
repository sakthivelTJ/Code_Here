package com.nqtmaster.module.coding;

import org.springframework.data.jpa.repository.JpaRepository;

import java.util.List;

public interface CodingTestCaseRepository extends JpaRepository<CodingTestCase, Long> {
    List<CodingTestCase> findByCodingProblemIdOrderByDisplayOrderAsc(Long codingProblemId);
    List<CodingTestCase> findByCodingProblemIdAndIsSampleTrueOrderByDisplayOrderAsc(Long codingProblemId);
}
