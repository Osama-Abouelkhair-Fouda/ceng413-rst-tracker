package com.ceng413.backend.repository;

import org.springframework.data.jpa.repository.JpaRepository;

import com.ceng413.backend.domain.StepResult;

public interface StepResultRepository extends JpaRepository<StepResult, Long> {

    java.util.List<StepResult> findAllByTestRunId(Long testRunId);

    java.util.Optional<StepResult> findByTestRunIdAndTestStepId(Long testRunId, Long testStepId);
}
