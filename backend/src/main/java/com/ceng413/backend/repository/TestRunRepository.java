package com.ceng413.backend.repository;

import java.util.List;
import java.util.Optional;

import org.springframework.data.jpa.repository.JpaRepository;

import com.ceng413.backend.domain.TestRun;

public interface TestRunRepository extends JpaRepository<TestRun, Long> {

    List<TestRun> findAllByTestCaseIdOrderByStartedAtDesc(Long testCaseId);

    Optional<TestRun> findFirstByTestCaseIdOrderByStartedAtDesc(Long testCaseId);
}
