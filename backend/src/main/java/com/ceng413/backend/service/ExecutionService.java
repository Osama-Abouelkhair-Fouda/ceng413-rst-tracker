package com.ceng413.backend.service;

import java.time.Instant;
import java.util.List;

import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import com.ceng413.backend.domain.FunctionalRequirement;
import com.ceng413.backend.domain.RequirementStatus;
import com.ceng413.backend.domain.Sprint;
import com.ceng413.backend.domain.StepResult;
import com.ceng413.backend.domain.TestCase;
import com.ceng413.backend.domain.TestCaseStatus;
import com.ceng413.backend.domain.TestRun;
import com.ceng413.backend.domain.TestStep;
import com.ceng413.backend.repository.FunctionalRequirementRepository;
import com.ceng413.backend.repository.StepResultRepository;
import com.ceng413.backend.repository.TestRunRepository;
import com.ceng413.backend.repository.TestStepRepository;
import com.ceng413.backend.web.dto.Requests;
import com.ceng413.backend.web.dto.Responses;

/**
 * Test execution and the live sprint board (FR-18 to FR-24).
 *
 * <p>Every recorded result goes through
 * {@link StatusDerivationService#propagateFromRun}, so the board reflects a
 * failed step on the next read with no extra bookkeeping.
 */
@Service
public class ExecutionService {

    private final CatalogService catalog;
    private final TestRunRepository runs;
    private final StepResultRepository stepResults;
    private final TestStepRepository steps;
    private final FunctionalRequirementRepository requirements;
    private final StatusDerivationService statusDerivation;

    public ExecutionService(CatalogService catalog, TestRunRepository runs,
                            StepResultRepository stepResults, TestStepRepository steps,
                            FunctionalRequirementRepository requirements,
                            StatusDerivationService statusDerivation) {
        this.catalog = catalog;
        this.runs = runs;
        this.stepResults = stepResults;
        this.steps = steps;
        this.requirements = requirements;
        this.statusDerivation = statusDerivation;
    }

    /** Opens a new run for a test case (FR-18). */
    @Transactional
    public TestRun startRun(Long testCaseId, Requests.StartRunRequest request) {
        TestCase testCase = catalog.testCase(testCaseId);
        if (testCase.orderedSteps().isEmpty()) {
            throw new RuleViolationException(
                    "Add at least one step before running this test case");
        }
        TestRun run = new TestRun();
        run.setTestCase(testCase);
        run.setExecutedBy(request == null ? null : request.executedBy());
        run.setStartedAt(Instant.now());
        run.setStatus(TestCaseStatus.NOT_RUN);
        TestRun saved = runs.save(run);
        statusDerivation.refreshTestCase(testCase, TestCaseStatus.NOT_RUN);
        statusDerivation.refreshRequirement(testCase.getRequirement());
        return saved;
    }

    public TestRun run(Long runId) {
        return runs.findById(runId).orElseThrow(() -> new NotFoundException("Test run", runId));
    }

    /** Records (or corrects) one step result and cascades the status (FR-19). */
    @Transactional
    public TestRun recordStepResult(Long runId, Requests.StepResultRequest request) {
        TestRun run = run(runId);
        TestStep step = steps.findById(request.stepId())
                .orElseThrow(() -> new NotFoundException("Test step", request.stepId()));

        if (!step.getTestCase().getId().equals(run.getTestCase().getId())) {
            throw new RuleViolationException("That step belongs to a different test case");
        }

        StepResult result = stepResults
                .findByTestRunIdAndTestStepId(run.getId(), step.getId())
                .orElseGet(StepResult::new);
        result.setTestRun(run);
        result.setTestStep(step);
        result.setOutcome(request.outcome());
        result.setComment(request.comment());
        result.setRecordedAt(Instant.now());
        stepResults.save(result);

        if (result.getId() != null && run.getStepResults().stream()
                .noneMatch(existing -> existing.getId() != null
                        && existing.getId().equals(result.getId()))) {
            run.getStepResults().add(result);
        }

        statusDerivation.propagateFromRun(run);

        TestCaseStatus status = run.getStatus();
        if (status == TestCaseStatus.PASSED || status == TestCaseStatus.FAILED) {
            run.setFinishedAt(Instant.now());
        } else {
            run.setFinishedAt(null);
        }
        return runs.save(run);
    }

    /** Execution history for a test case, newest first (FR-20). */
    public List<TestRun> history(Long testCaseId) {
        catalog.testCase(testCaseId);
        return runs.findAllByTestCaseIdOrderByStartedAtDesc(testCaseId);
    }

    /** The live sprint board (FR-22 to FR-24). */
    public Responses.SprintBoard board(Long sprintId) {
        Sprint sprint = catalog.sprint(sprintId);
        List<FunctionalRequirement> rows = requirements.findBoardRowsBySprintId(sprintId);

        List<Responses.BoardRow> boardRows = rows.stream()
                .sorted((a, b) -> a.getCode().compareToIgnoreCase(b.getCode()))
                .map(this::toBoardRow)
                .toList();

        int verified = (int) boardRows.stream()
                .filter(row -> row.derivedStatus() == RequirementStatus.VERIFIED).count();
        int failed = (int) boardRows.stream()
                .filter(row -> row.derivedStatus() == RequirementStatus.FAILED).count();
        int waiting = boardRows.size() - verified - failed;

        return new Responses.SprintBoard(sprint.getId(), sprint.getName(), sprint.getState(),
                verified, failed, waiting, boardRows);
    }

    private Responses.BoardRow toBoardRow(FunctionalRequirement requirement) {
        List<TestCase> cases = requirement.getTestCases();
        int passed = (int) cases.stream()
                .filter(c -> c.getDerivedStatus() == TestCaseStatus.PASSED).count();
        int failed = (int) cases.stream()
                .filter(c -> c.getDerivedStatus() == TestCaseStatus.FAILED).count();
        int notRun = cases.size() - passed - failed;
        return new Responses.BoardRow(requirement.getId(), requirement.getCode(),
                requirement.getTitle(), requirement.getEpic().getTitle(),
                requirement.getEpic().getPriority(), requirement.getDerivedStatus(),
                cases.size(), passed, failed, notRun);
    }
}
