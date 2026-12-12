package com.ceng413.backend.web.dto;

import java.time.Instant;
import java.time.LocalDate;
import java.util.List;

import com.ceng413.backend.domain.Epic;
import com.ceng413.backend.domain.FunctionalRequirement;
import com.ceng413.backend.domain.Priority;
import com.ceng413.backend.domain.Project;
import com.ceng413.backend.domain.RequirementStatus;
import com.ceng413.backend.domain.Sprint;
import com.ceng413.backend.domain.SprintState;
import com.ceng413.backend.domain.StepOutcome;
import com.ceng413.backend.domain.StepResult;
import com.ceng413.backend.domain.TestCase;
import com.ceng413.backend.domain.TestCaseStatus;
import com.ceng413.backend.domain.TestRun;
import com.ceng413.backend.domain.TestStep;

/** Outbound payloads plus the mapping from entities, kept out of the web layer. */
public final class Responses {

    private Responses() {
    }

    public record ProjectView(Long id, String name, String key, String description,
                              boolean archived, Instant createdAt, int epicCount) {
        public static ProjectView of(Project project) {
            return new ProjectView(project.getId(), project.getName(), project.getKey(),
                    project.getDescription(), project.isArchived(), project.getCreatedAt(),
                    project.getEpics().size());
        }
    }

    public record EpicView(Long id, Long projectId, String title, String description,
                           Priority priority, boolean archived, int requirementCount) {
        public static EpicView of(Epic epic) {
            return new EpicView(epic.getId(), epic.getProject().getId(), epic.getTitle(),
                    epic.getDescription(), epic.getPriority(), epic.isArchived(),
                    epic.getRequirements().size());
        }
    }

    public record RequirementView(Long id, Long epicId, String epicTitle, String code, String title,
                                  String description, String acceptanceCriteria,
                                  RequirementStatus derivedStatus, boolean archived,
                                  Long sprintId, String sprintName, int testCaseCount) {
        public static RequirementView of(FunctionalRequirement requirement) {
            Sprint sprint = requirement.getSprint();
            return new RequirementView(requirement.getId(), requirement.getEpic().getId(),
                    requirement.getEpic().getTitle(), requirement.getCode(), requirement.getTitle(),
                    requirement.getDescription(), requirement.getAcceptanceCriteria(),
                    requirement.getDerivedStatus(), requirement.isArchived(),
                    sprint == null ? null : sprint.getId(),
                    sprint == null ? null : sprint.getName(),
                    requirement.getTestCases().size());
        }
    }

    public record StepView(Long id, int stepNumber, String action, String expectedResult) {
        public static StepView of(TestStep step) {
            return new StepView(step.getId(), step.getStepNumber(), step.getAction(),
                    step.getExpectedResult());
        }
    }

    public record TestCaseView(Long id, Long requirementId, String requirementCode, String title,
                               String description, TestCaseStatus derivedStatus,
                               List<StepView> steps) {
        public static TestCaseView of(TestCase testCase) {
            return new TestCaseView(testCase.getId(), testCase.getRequirement().getId(),
                    testCase.getRequirement().getCode(), testCase.getTitle(),
                    testCase.getDescription(), testCase.getDerivedStatus(),
                    testCase.orderedSteps().stream().map(StepView::of).toList());
        }
    }

    public record SprintView(Long id, Long projectId, String name, String goal, SprintState state,
                             LocalDate startDate, LocalDate endDate, int requirementCount) {
        public static SprintView of(Sprint sprint) {
            return new SprintView(sprint.getId(), sprint.getProject().getId(), sprint.getName(),
                    sprint.getGoal(), sprint.getState(), sprint.getStartDate(), sprint.getEndDate(),
                    sprint.getRequirements().size());
        }
    }

    public record StepResultView(Long id, Long stepId, int stepNumber, String action,
                                 StepOutcome outcome, String comment, Instant recordedAt) {
        public static StepResultView of(StepResult result) {
            TestStep step = result.getTestStep();
            return new StepResultView(result.getId(), step.getId(), step.getStepNumber(),
                    step.getAction(), result.getOutcome(), result.getComment(),
                    result.getRecordedAt());
        }
    }

    public record TestRunView(Long id, Long testCaseId, String testCaseTitle, String executedBy,
                              Instant startedAt, Instant finishedAt, TestCaseStatus status,
                              List<StepResultView> stepResults) {
        public static TestRunView of(TestRun run) {
            return new TestRunView(run.getId(), run.getTestCase().getId(),
                    run.getTestCase().getTitle(), run.getExecutedBy(), run.getStartedAt(),
                    run.getFinishedAt(), run.getStatus(),
                    run.getStepResults().stream()
                            .sorted((a, b) -> Integer.compare(a.getTestStep().getStepNumber(),
                                    b.getTestStep().getStepNumber()))
                            .map(StepResultView::of).toList());
        }
    }

    /** One row of the live sprint board (FR-22). */
    public record BoardRow(Long requirementId, String code, String title, String epicTitle,
                           Priority epicPriority, RequirementStatus derivedStatus,
                           int testCaseCount, int passedCount, int failedCount,
                           int notRunCount) {
    }

    public record SprintBoard(Long sprintId, String sprintName, SprintState state,
                              int verifiedCount, int failedCount, int waitingCount,
                              List<BoardRow> rows) {
    }
}
