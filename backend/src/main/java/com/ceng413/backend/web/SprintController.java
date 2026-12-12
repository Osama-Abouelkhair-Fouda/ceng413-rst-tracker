package com.ceng413.backend.web;

import java.util.List;

import org.springframework.http.HttpStatus;
import org.springframework.web.bind.annotation.DeleteMapping;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.PutMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.ResponseStatus;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.web.bind.annotation.RestController;

import com.ceng413.backend.service.CatalogService;
import com.ceng413.backend.service.ExecutionService;
import com.ceng413.backend.web.dto.Requests;
import com.ceng413.backend.web.dto.Responses;

import jakarta.validation.Valid;

/**
 * Sprints and the live board (FR-14 to FR-17, FR-22).
 *
 * <p>Mapping entities to DTOs touches lazily loaded associations and
 * open-in-view is deliberately off, so the persistence session has to still
 * be open while the response records are built. The class-level transaction
 * keeps it open for the whole handler; it closes before serialization, by
 * which point the records hold plain values and no longer reach the database.
 */
@RestController
@RequestMapping("/api")
@Transactional
public class SprintController {

    private final CatalogService catalog;
    private final ExecutionService execution;

    public SprintController(CatalogService catalog, ExecutionService execution) {
        this.catalog = catalog;
        this.execution = execution;
    }

    @GetMapping("/projects/{projectId}/sprints")
    public List<Responses.SprintView> list(@PathVariable Long projectId) {
        return catalog.listSprints(projectId).stream().map(Responses.SprintView::of).toList();
    }

    @GetMapping("/sprints/{id}")
    public Responses.SprintView sprint(@PathVariable Long id) {
        return Responses.SprintView.of(catalog.sprint(id));
    }

    @PostMapping("/sprints")
    @ResponseStatus(HttpStatus.CREATED)
    public Responses.SprintView create(@Valid @RequestBody Requests.SprintRequest request) {
        return Responses.SprintView.of(catalog.createSprint(request));
    }

    @PutMapping("/sprints/{id}")
    public Responses.SprintView update(@PathVariable Long id,
                                       @Valid @RequestBody Requests.SprintRequest request) {
        return Responses.SprintView.of(catalog.updateSprint(id, request));
    }

    @PutMapping("/sprints/{id}/state")
    public Responses.SprintView changeState(@PathVariable Long id,
                                            @Valid @RequestBody Requests.SprintStateRequest request) {
        return Responses.SprintView.of(catalog.changeSprintState(id, request.state()));
    }

    @GetMapping("/sprints/{id}/requirements")
    public List<Responses.RequirementView> requirements(@PathVariable Long id) {
        // One query, not one per row: the board already counts statuses, this
        // endpoint only needs the requirements themselves.
        return catalog.listRequirementsBySprint(id).stream()
                .map(Responses.RequirementView::of)
                .toList();
    }

    @PostMapping("/sprints/{id}/requirements/{requirementId}")
    public Responses.RequirementView addRequirement(@PathVariable Long id,
                                                    @PathVariable Long requirementId) {
        return Responses.RequirementView.of(catalog.addRequirementToSprint(id, requirementId));
    }

    @DeleteMapping("/sprints/{id}/requirements/{requirementId}")
    public Responses.RequirementView removeRequirement(@PathVariable Long id,
                                                       @PathVariable Long requirementId) {
        return Responses.RequirementView.of(catalog.removeRequirementFromSprint(id, requirementId));
    }

    /** Requirements and their real-time derived statuses (FR-22). */
    @GetMapping("/sprints/{id}/board")
    public Responses.SprintBoard board(@PathVariable Long id) {
        return execution.board(id);
    }
}
