package com.ceng413.backend.service;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

import java.util.ArrayList;
import java.util.List;
import java.util.Optional;

import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

import com.ceng413.backend.domain.FunctionalRequirement;
import com.ceng413.backend.domain.RequirementStatus;
import com.ceng413.backend.domain.StepOutcome;
import com.ceng413.backend.domain.StepResult;
import com.ceng413.backend.domain.TestCase;
import com.ceng413.backend.domain.TestCaseStatus;
import com.ceng413.backend.domain.TestRun;
import com.ceng413.backend.domain.TestStep;
import com.ceng413.backend.repository.FunctionalRequirementRepository;
import com.ceng413.backend.repository.TestCaseRepository;
import com.ceng413.backend.repository.TestRunRepository;

/**
 * Propagation behaviour: recording a step result must update the run, the
 * test case and the requirement above it, in that order.
 */
@ExtendWith(MockitoExtension.class)
class StatusDerivationServiceTest {

    @Mock
    private TestCaseRepository testCaseRepository;

    @Mock
    private FunctionalRequirementRepository requirementRepository;

    @Mock
    private TestRunRepository testRunRepository;

    @InjectMocks
    private StatusDerivationService service;

    private FunctionalRequirement requirement;
    private TestCase testCase;
    private TestRun run;

    @BeforeEach
    void setUp() {
        requirement = new FunctionalRequirement();
        requirement.setId(10L);
        requirement.setCode("FR-01");
        requirement.setDerivedStatus(RequirementStatus.WAITING_FOR_TESTS);

        testCase = new TestCase();
        testCase.setId(20L);
        testCase.setRequirement(requirement);
        testCase.setSteps(new ArrayList<>(List.of(step(1), step(2))));
        requirement.setTestCases(new ArrayList<>(List.of(testCase)));

        run = new TestRun();
        run.setId(30L);
        run.setTestCase(testCase);
        run.setStepResults(new ArrayList<>());
    }

    private TestStep step(int number) {
        TestStep step = new TestStep();
        step.setId((long) number);
        step.setStepNumber(number);
        step.setAction("action " + number);
        step.setExpectedResult("expected " + number);
        return step;
    }

    private StepResult result(StepOutcome outcome) {
        StepResult stepResult = new StepResult();
        stepResult.setOutcome(outcome);
        stepResult.setTestRun(run);
        return stepResult;
    }

    @Test
    @DisplayName("a failing step turns the requirement red straight away")
    void failingStepFailsRequirement() {
        run.getStepResults().addAll(List.of(result(StepOutcome.PASS), result(StepOutcome.FAIL)));
        when(testCaseRepository.findAllByRequirementIdOrderByIdAsc(10L)).thenReturn(List.of(testCase));

        service.propagateFromRun(run);

        assertEquals(TestCaseStatus.FAILED, run.getStatus());
        assertEquals(TestCaseStatus.FAILED, testCase.getDerivedStatus());
        assertEquals(RequirementStatus.FAILED, requirement.getDerivedStatus());
        verify(testRunRepository).save(run);
        verify(testCaseRepository).save(testCase);
        verify(requirementRepository).save(requirement);
    }

    @Test
    @DisplayName("passing every step verifies the requirement")
    void allStepsPassingVerifiesRequirement() {
        run.getStepResults().addAll(List.of(result(StepOutcome.PASS), result(StepOutcome.PASS)));
        when(testCaseRepository.findAllByRequirementIdOrderByIdAsc(10L)).thenReturn(List.of(testCase));

        service.propagateFromRun(run);

        assertEquals(TestCaseStatus.PASSED, run.getStatus());
        assertEquals(RequirementStatus.VERIFIED, requirement.getDerivedStatus());
    }

    @Test
    @DisplayName("a half-finished run leaves the requirement waiting")
    void partialRunLeavesRequirementWaiting() {
        run.getStepResults().add(result(StepOutcome.PASS));
        when(testCaseRepository.findAllByRequirementIdOrderByIdAsc(10L)).thenReturn(List.of(testCase));

        service.propagateFromRun(run);

        assertEquals(TestCaseStatus.IN_PROGRESS, run.getStatus());
        assertEquals(RequirementStatus.WAITING_FOR_TESTS, requirement.getDerivedStatus());
    }

    @Test
    @DisplayName("a sibling test case that never ran holds the requirement back")
    void unrunSiblingHoldsRequirementBack() {
        TestCase sibling = new TestCase();
        sibling.setId(21L);
        sibling.setRequirement(requirement);
        sibling.setDerivedStatus(TestCaseStatus.NOT_RUN);

        run.getStepResults().addAll(List.of(result(StepOutcome.PASS), result(StepOutcome.PASS)));
        when(testCaseRepository.findAllByRequirementIdOrderByIdAsc(10L))
                .thenReturn(List.of(testCase, sibling));

        service.propagateFromRun(run);

        assertEquals(TestCaseStatus.PASSED, testCase.getDerivedStatus());
        assertEquals(RequirementStatus.WAITING_FOR_TESTS, requirement.getDerivedStatus());
    }

    @Test
    @DisplayName("re-running a failed test case green clears the requirement")
    void rerunCanClearAFailure() {
        testCase.setDerivedStatus(TestCaseStatus.FAILED);
        requirement.setDerivedStatus(RequirementStatus.FAILED);

        TestRun rerun = new TestRun();
        rerun.setId(31L);
        rerun.setTestCase(testCase);
        rerun.setStepResults(new ArrayList<>());
        this.run = rerun;
        rerun.getStepResults().addAll(List.of(result(StepOutcome.PASS), result(StepOutcome.PASS)));

        when(testCaseRepository.findAllByRequirementIdOrderByIdAsc(10L)).thenReturn(List.of(testCase));

        service.propagateFromRun(rerun);

        assertEquals(TestCaseStatus.PASSED, testCase.getDerivedStatus());
        assertEquals(RequirementStatus.VERIFIED, requirement.getDerivedStatus());
    }

    @Test
    @DisplayName("a test case with no runs falls back to not run")
    void testCaseWithoutRunsIsNotRun() {
        testCase.setDerivedStatus(TestCaseStatus.PASSED);
        when(testRunRepository.findFirstByTestCaseIdOrderByStartedAtDesc(20L))
                .thenReturn(Optional.empty());

        service.refreshTestCaseFromLatestRun(testCase);

        assertEquals(TestCaseStatus.NOT_RUN, testCase.getDerivedStatus());
        verify(testCaseRepository).save(any(TestCase.class));
    }
}
