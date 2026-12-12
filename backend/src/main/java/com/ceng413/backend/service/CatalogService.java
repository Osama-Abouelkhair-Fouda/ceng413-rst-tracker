package com.ceng413.backend.service;

import java.util.ArrayList;
import java.util.List;

import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import com.ceng413.backend.domain.Epic;
import com.ceng413.backend.domain.FunctionalRequirement;
import com.ceng413.backend.domain.Project;
import com.ceng413.backend.domain.RequirementStatus;
import com.ceng413.backend.domain.Sprint;
import com.ceng413.backend.domain.SprintState;
import com.ceng413.backend.domain.TestCase;
import com.ceng413.backend.domain.TestCaseStatus;
import com.ceng413.backend.domain.TestStep;
import com.ceng413.backend.repository.EpicRepository;
import com.ceng413.backend.repository.FunctionalRequirementRepository;
import com.ceng413.backend.repository.ProjectRepository;
import com.ceng413.backend.repository.SprintRepository;
import com.ceng413.backend.repository.TestCaseRepository;
import com.ceng413.backend.web.dto.Requests;

/**
 * CRUD and structural rules for the traceability tree:
 * project -&gt; epic -&gt; requirement -&gt; test case -&gt; step (FR-01 to FR-17).
 *
 * <p>Execution and derived status live in {@link ExecutionService} and
 * {@link StatusDerivationService}.
 */
@Service
public class CatalogService {

    private final ProjectRepository projects;
    private final EpicRepository epics;
    private final FunctionalRequirementRepository requirements;
    private final TestCaseRepository testCases;
    private final SprintRepository sprints;
    private final StatusDerivationService statusDerivation;

    public CatalogService(ProjectRepository projects, EpicRepository epics,
                          FunctionalRequirementRepository requirements,
                          TestCaseRepository testCases, SprintRepository sprints,
                          StatusDerivationService statusDerivation) {
        this.projects = projects;
        this.epics = epics;
        this.requirements = requirements;
        this.testCases = testCases;
        this.sprints = sprints;
        this.statusDerivation = statusDerivation;
    }

    // ----------------------------------------------------------------- lookups

    public Project project(Long id) {
        return projects.findById(id).orElseThrow(() -> new NotFoundException("Project", id));
    }

    public Epic epic(Long id) {
        return epics.findById(id).orElseThrow(() -> new NotFoundException("Epic", id));
    }

    public FunctionalRequirement requirement(Long id) {
        return requirements.findById(id)
                .orElseThrow(() -> new NotFoundException("Requirement", id));
    }

    public TestCase testCase(Long id) {
        return testCases.findById(id).orElseThrow(() -> new NotFoundException("Test case", id));
    }

    public Sprint sprint(Long id) {
        return sprints.findById(id).orElseThrow(() -> new NotFoundException("Sprint", id));
    }

    // ---------------------------------------------------------------- projects

    public List<Project> listProjects(boolean includeArchived) {
        return includeArchived
                ? projects.findAll().stream()
                        .sorted((a, b) -> a.getName().compareToIgnoreCase(b.getName())).toList()
                : projects.findAllByArchivedFalseOrderByNameAsc();
    }

    @Transactional
    public Project createProject(Requests.ProjectRequest request) {
        if (projects.existsByKeyIgnoreCase(request.key())) {
            throw new RuleViolationException("Project key '" + request.key() + "' is already in use");
        }
        Project project = new Project();
        project.setName(request.name());
        project.setKey(request.key().toUpperCase());
        project.setDescription(request.description());
        return projects.save(project);
    }

    @Transactional
    public Project updateProject(Long id, Requests.ProjectRequest request) {
        Project project = project(id);
        if (!project.getKey().equalsIgnoreCase(request.key())
                && projects.existsByKeyIgnoreCase(request.key())) {
            throw new RuleViolationException("Project key '" + request.key() + "' is already in use");
        }
        project.setName(request.name());
        project.setKey(request.key().toUpperCase());
        project.setDescription(request.description());
        return projects.save(project);
    }

    @Transactional
    public Project setProjectArchived(Long id, boolean archived) {
        Project project = project(id);
        project.setArchived(archived);
        return projects.save(project);
    }

    // ------------------------------------------------------------------- epics

    public List<Epic> listEpics(Long projectId, boolean includeArchived) {
        project(projectId);
        return includeArchived
                ? epics.findAllByProjectIdOrderByPriorityDescIdAsc(projectId)
                : epics.findAllByProjectIdAndArchivedFalseOrderByPriorityDescIdAsc(projectId);
    }

    @Transactional
    public Epic createEpic(Requests.EpicRequest request) {
        Epic epic = new Epic();
        epic.setProject(project(request.projectId()));
        epic.setTitle(request.title());
        epic.setDescription(request.description());
        epic.setPriority(request.priority());
        return epics.save(epic);
    }

    @Transactional
    public Epic updateEpic(Long id, Requests.EpicRequest request) {
        Epic epic = epic(id);
        epic.setTitle(request.title());
        epic.setDescription(request.description());
        epic.setPriority(request.priority());
        return epics.save(epic);
    }

    @Transactional
    public Epic setEpicArchived(Long id, boolean archived) {
        Epic epic = epic(id);
        epic.setArchived(archived);
        return epics.save(epic);
    }

    // ------------------------------------------------------------ requirements

    public List<FunctionalRequirement> listRequirementsByEpic(Long epicId,
                                                              RequirementStatus status) {
        epic(epicId);
        return status == null
                ? requirements.findAllByEpicIdOrderByIdAsc(epicId)
                : requirements.findAllByEpicIdAndDerivedStatus(epicId, status);
    }

    public List<FunctionalRequirement> listRequirementsByProject(Long projectId) {
        project(projectId);
        return requirements.findAllByProjectId(projectId);
    }

    @Transactional
    public FunctionalRequirement createRequirement(Requests.RequirementRequest request) {
        FunctionalRequirement requirement = new FunctionalRequirement();
        requirement.setEpic(epic(request.epicId()));
        requirement.setCode(request.code());
        requirement.setTitle(request.title());
        requirement.setDescription(request.description());
        requirement.setAcceptanceCriteria(request.acceptanceCriteria());
        requirement.setDerivedStatus(RequirementStatus.WAITING_FOR_TESTS);
        return requirements.save(requirement);
    }

    @Transactional
    public FunctionalRequirement updateRequirement(Long id, Requests.RequirementRequest request) {
        FunctionalRequirement requirement = requirement(id);
        requirement.setCode(request.code());
        requirement.setTitle(request.title());
        requirement.setDescription(request.description());
        requirement.setAcceptanceCriteria(request.acceptanceCriteria());
        return requirements.save(requirement);
    }

    @Transactional
    public FunctionalRequirement setRequirementArchived(Long id, boolean archived) {
        FunctionalRequirement requirement = requirement(id);
        requirement.setArchived(archived);
        return requirements.save(requirement);
    }

    // -------------------------------------------------------------- test cases

    public List<TestCase> listTestCases(Long requirementId) {
        requirement(requirementId);
        return testCases.findAllByRequirementIdOrderByIdAsc(requirementId);
    }

    @Transactional
    public TestCase createTestCase(Requests.TestCaseRequest request) {
        TestCase testCase = new TestCase();
        testCase.setRequirement(requirement(request.requirementId()));
        testCase.setTitle(request.title());
        testCase.setDescription(request.description());
        testCase.setDerivedStatus(TestCaseStatus.NOT_RUN);
        applySteps(testCase, request.steps());
        TestCase saved = testCases.save(testCase);
        statusDerivation.refreshRequirement(saved.getRequirement());
        return saved;
    }

    @Transactional
    public TestCase updateTestCase(Long id, Requests.TestCaseUpdateRequest request) {
        TestCase testCase = testCase(id);
        testCase.setTitle(request.title());
        testCase.setDescription(request.description());
        if (request.steps() != null) {
            testCase.getSteps().clear();
            applySteps(testCase, request.steps());
        }
        return testCases.save(testCase);
    }

    /**
     * Copies a test case and its steps under the same requirement (FR-13).
     * The copy starts unrun: results belong to the original's history.
     */
    @Transactional
    public TestCase duplicateTestCase(Long id) {
        TestCase source = testCase(id);
        TestCase copy = new TestCase();
        copy.setRequirement(source.getRequirement());
        copy.setTitle(source.getTitle() + " (copy)");
        copy.setDescription(source.getDescription());
        copy.setDerivedStatus(TestCaseStatus.NOT_RUN);
        for (TestStep step : source.orderedSteps()) {
            TestStep stepCopy = new TestStep();
            stepCopy.setTestCase(copy);
            stepCopy.setStepNumber(step.getStepNumber());
            stepCopy.setAction(step.getAction());
            stepCopy.setExpectedResult(step.getExpectedResult());
            copy.getSteps().add(stepCopy);
        }
        TestCase saved = testCases.save(copy);
        statusDerivation.refreshRequirement(saved.getRequirement());
        return saved;
    }

    @Transactional
    public void deleteTestCase(Long id) {
        TestCase testCase = testCase(id);
        FunctionalRequirement requirement = testCase.getRequirement();
        testCases.delete(testCase);
        testCases.flush();
        statusDerivation.refreshRequirement(requirement);
    }

    /** Replaces the step list, renumbering 1..n in the order given. */
    private void applySteps(TestCase testCase, List<Requests.StepRequest> stepRequests) {
        if (stepRequests == null) {
            return;
        }
        List<Requests.StepRequest> ordered = new ArrayList<>(stepRequests);
        ordered.sort((a, b) -> Integer.compare(a.stepNumber(), b.stepNumber()));
        int number = 1;
        for (Requests.StepRequest stepRequest : ordered) {
            TestStep step = new TestStep();
            step.setTestCase(testCase);
            step.setStepNumber(number++);
            step.setAction(stepRequest.action());
            step.setExpectedResult(stepRequest.expectedResult());
            testCase.getSteps().add(step);
        }
    }

    // ----------------------------------------------------------------- sprints

    public List<Sprint> listSprints(Long projectId) {
        project(projectId);
        return sprints.findAllByProjectIdOrderByIdDesc(projectId);
    }

    @Transactional
    public Sprint createSprint(Requests.SprintRequest request) {
        if (request.startDate() != null && request.endDate() != null
                && request.endDate().isBefore(request.startDate())) {
            throw new RuleViolationException("Sprint end date cannot be before its start date");
        }
        Sprint sprint = new Sprint();
        sprint.setProject(project(request.projectId()));
        sprint.setName(request.name());
        sprint.setGoal(request.goal());
        sprint.setStartDate(request.startDate());
        sprint.setEndDate(request.endDate());
        sprint.setState(SprintState.PLANNED);
        return sprints.save(sprint);
    }

    @Transactional
    public Sprint updateSprint(Long id, Requests.SprintRequest request) {
        Sprint sprint = sprint(id);
        if (request.startDate() != null && request.endDate() != null
                && request.endDate().isBefore(request.startDate())) {
            throw new RuleViolationException("Sprint end date cannot be before its start date");
        }
        sprint.setName(request.name());
        sprint.setGoal(request.goal());
        sprint.setStartDate(request.startDate());
        sprint.setEndDate(request.endDate());
        return sprints.save(sprint);
    }

    /** Requirements currently assigned to a sprint (FR-17). */
    public List<FunctionalRequirement> listRequirementsBySprint(Long sprintId) {
        sprint(sprintId);
        return requirements.findAllBySprintIdOrderByIdAsc(sprintId);
    }

    @Transactional
    public Sprint changeSprintState(Long id, SprintState state) {
        Sprint sprint = sprint(id);
        sprint.setState(state);
        return sprints.save(sprint);
    }

    /** Puts a requirement into a sprint (FR-17). */
    @Transactional
    public FunctionalRequirement addRequirementToSprint(Long sprintId, Long requirementId) {
        Sprint sprint = sprint(sprintId);
        FunctionalRequirement requirement = requirement(requirementId);
        if (sprint.getState() == SprintState.COMPLETED) {
            throw new RuleViolationException("A completed sprint cannot take new requirements");
        }
        Long sprintProject = sprint.getProject().getId();
        Long requirementProject = requirement.getEpic().getProject().getId();
        if (!sprintProject.equals(requirementProject)) {
            throw new RuleViolationException(
                    "Requirement belongs to another project than this sprint");
        }
        requirement.setSprint(sprint);
        return requirements.save(requirement);
    }

    @Transactional
    public FunctionalRequirement removeRequirementFromSprint(Long sprintId, Long requirementId) {
        Sprint sprint = sprint(sprintId);
        FunctionalRequirement requirement = requirement(requirementId);
        if (requirement.getSprint() == null
                || !requirement.getSprint().getId().equals(sprint.getId())) {
            throw new RuleViolationException("Requirement is not in this sprint");
        }
        requirement.setSprint(null);
        return requirements.save(requirement);
    }
}
