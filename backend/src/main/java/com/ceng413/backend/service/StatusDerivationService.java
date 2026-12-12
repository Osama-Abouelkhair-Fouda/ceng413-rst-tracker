package com.ceng413.backend.service;

import java.util.List;

import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import com.ceng413.backend.domain.FunctionalRequirement;
import com.ceng413.backend.domain.RequirementStatus;
import com.ceng413.backend.domain.StepOutcome;
import com.ceng413.backend.domain.StepResult;
import com.ceng413.backend.domain.TestCase;
import com.ceng413.backend.domain.TestCaseStatus;
import com.ceng413.backend.domain.TestRun;
import com.ceng413.backend.repository.FunctionalRequirementRepository;
import com.ceng413.backend.repository.TestCaseRepository;
import com.ceng413.backend.repository.TestRunRepository;

/**
 * Keeps derived statuses in step with recorded results (FR-21 to FR-24).
 *
 * <p>Called whenever a step result changes. The decision logic lives in
 * {@link StatusRules}; this class only loads, delegates and saves, so the
 * rules stay testable without a database.
 *
 * <p>A test case's status reflects its <em>most recent</em> run. Older runs
 * stay in the history (FR-20) but no longer drive the board: re-running a
 * failed test and passing it must be able to turn a requirement green again.
 */
@Service
public class StatusDerivationService {

    private final TestCaseRepository testCaseRepository;
    private final FunctionalRequirementRepository requirementRepository;
    private final TestRunRepository testRunRepository;

    public StatusDerivationService(TestCaseRepository testCaseRepository,
                                   FunctionalRequirementRepository requirementRepository,
                                   TestRunRepository testRunRepository) {
        this.testCaseRepository = testCaseRepository;
        this.requirementRepository = requirementRepository;
        this.testRunRepository = testRunRepository;
    }

    /**
     * Recomputes the run, then its test case, then the requirement above it.
     * This is the single entry point used after any step result is recorded.
     */
    @Transactional
    public void propagateFromRun(TestRun run) {
        TestCaseStatus runStatus = recalculateRun(run);
        TestCase testCase = run.getTestCase();
        refreshTestCase(testCase, runStatus);
        refreshRequirement(testCase.getRequirement());
    }

    /** Derives and stores the status of a single run. */
    @Transactional
    public TestCaseStatus recalculateRun(TestRun run) {
        int totalSteps = run.getTestCase().orderedSteps().size();
        List<StepOutcome> outcomes = run.getStepResults().stream()
                .map(StepResult::getOutcome)
                .toList();
        TestCaseStatus status = StatusRules.deriveTestCaseStatus(totalSteps, outcomes);
        run.setStatus(status);
        testRunRepository.save(run);
        return status;
    }

    /**
     * Stores {@code status} on the test case. Used right after a run was
     * recalculated, so the latest run's status is already known.
     */
    @Transactional
    public void refreshTestCase(TestCase testCase, TestCaseStatus status) {
        testCase.setDerivedStatus(status);
        testCaseRepository.save(testCase);
    }

    /** Recomputes a test case's status from its latest run. */
    @Transactional
    public void refreshTestCaseFromLatestRun(TestCase testCase) {
        TestCaseStatus status = testRunRepository
                .findFirstByTestCaseIdOrderByStartedAtDesc(testCase.getId())
                .map(TestRun::getStatus)
                .orElse(TestCaseStatus.NOT_RUN);
        refreshTestCase(testCase, status);
    }

    /** Recomputes a requirement's status from the test cases linked to it. */
    @Transactional
    public RequirementStatus refreshRequirement(FunctionalRequirement requirement) {
        List<TestCaseStatus> statuses = testCaseRepository
                .findAllByRequirementIdOrderByIdAsc(requirement.getId())
                .stream()
                .map(TestCase::getDerivedStatus)
                .toList();
        RequirementStatus status = StatusRules.deriveRequirementStatus(statuses);
        requirement.setDerivedStatus(status);
        requirementRepository.save(requirement);
        return status;
    }
}
