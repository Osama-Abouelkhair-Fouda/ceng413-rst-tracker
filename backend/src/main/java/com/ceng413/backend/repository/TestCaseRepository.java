package com.ceng413.backend.repository;

import java.util.List;

import org.springframework.data.jpa.repository.JpaRepository;

import com.ceng413.backend.domain.TestCase;

public interface TestCaseRepository extends JpaRepository<TestCase, Long> {

    List<TestCase> findAllByRequirementIdOrderByIdAsc(Long requirementId);
}
