package com.ceng413.backend.seed;

import java.time.LocalDate;
import java.util.List;

import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.boot.ApplicationArguments;
import org.springframework.boot.ApplicationRunner;
import org.springframework.boot.autoconfigure.condition.ConditionalOnProperty;
import org.springframework.stereotype.Component;
import org.springframework.transaction.annotation.Transactional;

import com.ceng413.backend.domain.Epic;
import com.ceng413.backend.domain.FunctionalRequirement;
import com.ceng413.backend.domain.Priority;
import com.ceng413.backend.domain.Project;
import com.ceng413.backend.domain.Sprint;
import com.ceng413.backend.domain.SprintState;
import com.ceng413.backend.domain.StepOutcome;
import com.ceng413.backend.domain.TestCase;
import com.ceng413.backend.domain.TestRun;
import com.ceng413.backend.domain.TestStep;
import com.ceng413.backend.repository.ProjectRepository;
import com.ceng413.backend.service.CatalogService;
import com.ceng413.backend.service.ExecutionService;
import com.ceng413.backend.web.dto.Requests;

/**
 * Fills an empty database with a worked example, so the app opens on
 * something demonstrable instead of blank screens.
 *
 * <p>Off unless {@code SEED_DEMO_DATA=true}. It also refuses to run when any
 * project already exists, so restarting a seeded environment does not pile up
 * duplicates.
 *
 * <p>The seed deliberately leaves the three requirement statuses visible at
 * once -- one verified, one failed, one waiting -- because a board showing a
 * single colour demonstrates nothing.
 *
 * <p>It writes through the ordinary services rather than the repositories, so
 * the statuses it produces come from the real derivation rules rather than
 * being asserted by hand.
 *
 * <p>Caveat for multiple replicas: the emptiness check is not a distributed
 * lock. This service runs a single replica, and seeding is a development
 * convenience, so that is acceptable here; it would not be for real data.
 */
@Component
@ConditionalOnProperty(name = "app.seed-demo-data", havingValue = "true")
public class DemoDataSeeder implements ApplicationRunner {

    private static final Logger log = LoggerFactory.getLogger(DemoDataSeeder.class);

    private final ProjectRepository projects;
    private final CatalogService catalog;
    private final ExecutionService execution;

    public DemoDataSeeder(ProjectRepository projects, CatalogService catalog,
                          ExecutionService execution) {
        this.projects = projects;
        this.catalog = catalog;
        this.execution = execution;
    }

    @Override
    @Transactional
    public void run(ApplicationArguments args) {
        if (projects.count() > 0) {
            log.info("Demo seed skipped: the database already holds projects.");
            return;
        }

        log.info("Seeding demo data.");

        Project project = catalog.createProject(new Requests.ProjectRequest(
                "RST Tracker", "RST",
                "Tracks requirements, sprints and tests for the CENG413 term project."));

        Epic authoring = catalog.createEpic(new Requests.EpicRequest(project.getId(),
                "Requirement authoring",
                "Capturing requirements and their acceptance criteria.", Priority.HIGH));

        Epic execution_ = catalog.createEpic(new Requests.EpicRequest(project.getId(),
                "Test execution",
                "Running tests and deriving live status.", Priority.CRITICAL));

        FunctionalRequirement verified = catalog.createRequirement(
                new Requests.RequirementRequest(authoring.getId(), "FR-01",
                        "Create a functional requirement under an epic",
                        "An analyst can add a requirement to an epic.",
                        "Given an epic, when the analyst saves a requirement, "
                                + "then it appears under that epic with a code and a title."));

        FunctionalRequirement failed = catalog.createRequirement(
                new Requests.RequirementRequest(authoring.getId(), "FR-02",
                        "Record acceptance criteria",
                        "Each requirement carries acceptance criteria.",
                        "Given a requirement, when criteria are saved, "
                                + "then they are shown on the requirement page."));

        FunctionalRequirement waiting = catalog.createRequirement(
                new Requests.RequirementRequest(execution_.getId(), "FR-03",
                        "Derive requirement status from test results",
                        "Status follows the linked test cases automatically.",
                        "Given every linked test passes, then the requirement reads Verified."));

        TestCase passing = catalog.createTestCase(new Requests.TestCaseRequest(
                verified.getId(), "Create a requirement successfully",
                "Happy path for requirement creation.",
                List.of(
                        new Requests.StepRequest(1, "Open an epic",
                                "The epic page lists its requirements"),
                        new Requests.StepRequest(2, "Save a new requirement with a code and title",
                                "The requirement appears in the list"))));

        TestCase failing = catalog.createTestCase(new Requests.TestCaseRequest(
                failed.getId(), "Acceptance criteria survive a reload",
                "Checks the criteria are persisted, not just displayed.",
                List.of(
                        new Requests.StepRequest(1, "Save acceptance criteria on a requirement",
                                "The criteria are shown"),
                        new Requests.StepRequest(2, "Reload the requirement page",
                                "The criteria are still shown"))));

        // Left unrun on purpose: this is what keeps FR-03 waiting.
        catalog.createTestCase(new Requests.TestCaseRequest(
                waiting.getId(), "Status turns red when a step fails",
                "Covers the derivation rule for failures.",
                List.of(
                        new Requests.StepRequest(1, "Fail one step of a linked test",
                                "The test case reads Failed"),
                        new Requests.StepRequest(2, "Open the sprint board",
                                "The requirement reads Failed"))));

        Sprint sprint = catalog.createSprint(new Requests.SprintRequest(project.getId(),
                "Sprint 1", "Verify requirement authoring end to end.",
                LocalDate.now().minusDays(3), LocalDate.now().plusDays(11)));
        catalog.changeSprintState(sprint.getId(), SprintState.ACTIVE);

        catalog.addRequirementToSprint(sprint.getId(), verified.getId());
        catalog.addRequirementToSprint(sprint.getId(), failed.getId());
        catalog.addRequirementToSprint(sprint.getId(), waiting.getId());

        recordRun(passing, StepOutcome.PASS, StepOutcome.PASS);
        recordRun(failing, StepOutcome.PASS, StepOutcome.FAIL);

        log.info("Demo seed complete: project {} with sprint {}.",
                project.getKey(), sprint.getName());
    }

    /** Runs a test case, recording one outcome per step in order. */
    private void recordRun(TestCase testCase, StepOutcome... outcomes) {
        TestRun run = execution.startRun(testCase.getId(),
                new Requests.StartRunRequest("Demo QA"));
        List<TestStep> steps = testCase.orderedSteps();
        for (int index = 0; index < outcomes.length && index < steps.size(); index++) {
            execution.recordStepResult(run.getId(), new Requests.StepResultRequest(
                    steps.get(index).getId(), outcomes[index], null));
        }
    }
}
