package com.ceng413.backend.repository;

import org.springframework.data.jpa.repository.JpaRepository;

import com.ceng413.backend.domain.TestStep;

public interface TestStepRepository extends JpaRepository<TestStep, Long> {

    java.util.List<TestStep> findAllByTestCaseIdOrderByStepNumberAsc(Long testCaseId);

    void deleteAllByTestCaseId(Long testCaseId);
}
