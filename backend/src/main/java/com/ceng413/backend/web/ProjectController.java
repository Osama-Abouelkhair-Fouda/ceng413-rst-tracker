package com.ceng413.backend.web;

import java.util.List;

import org.springframework.http.HttpStatus;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.PutMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.ResponseStatus;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.web.bind.annotation.RestController;

import com.ceng413.backend.service.CatalogService;
import com.ceng413.backend.web.dto.Requests;
import com.ceng413.backend.web.dto.Responses;

import jakarta.validation.Valid;

/**
 * Projects and epics (FR-01 to FR-04).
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
public class ProjectController {

    private final CatalogService catalog;

    public ProjectController(CatalogService catalog) {
        this.catalog = catalog;
    }

    @GetMapping("/projects")
    public List<Responses.ProjectView> listProjects(
            @RequestParam(defaultValue = "false") boolean includeArchived) {
        return catalog.listProjects(includeArchived).stream()
                .map(Responses.ProjectView::of).toList();
    }

    @GetMapping("/projects/{id}")
    public Responses.ProjectView project(@PathVariable Long id) {
        return Responses.ProjectView.of(catalog.project(id));
    }

    @PostMapping("/projects")
    @ResponseStatus(HttpStatus.CREATED)
    public Responses.ProjectView createProject(@Valid @RequestBody Requests.ProjectRequest request) {
        return Responses.ProjectView.of(catalog.createProject(request));
    }

    @PutMapping("/projects/{id}")
    public Responses.ProjectView updateProject(@PathVariable Long id,
                                               @Valid @RequestBody Requests.ProjectRequest request) {
        return Responses.ProjectView.of(catalog.updateProject(id, request));
    }

    @PutMapping("/projects/{id}/archived")
    public Responses.ProjectView archiveProject(@PathVariable Long id,
                                                @RequestParam boolean value) {
        return Responses.ProjectView.of(catalog.setProjectArchived(id, value));
    }

    @GetMapping("/projects/{id}/epics")
    public List<Responses.EpicView> listEpics(@PathVariable Long id,
                                              @RequestParam(defaultValue = "false") boolean includeArchived) {
        return catalog.listEpics(id, includeArchived).stream()
                .map(Responses.EpicView::of).toList();
    }

    @GetMapping("/projects/{id}/requirements")
    public List<Responses.RequirementView> listProjectRequirements(@PathVariable Long id) {
        return catalog.listRequirementsByProject(id).stream()
                .map(Responses.RequirementView::of).toList();
    }

    @PostMapping("/epics")
    @ResponseStatus(HttpStatus.CREATED)
    public Responses.EpicView createEpic(@Valid @RequestBody Requests.EpicRequest request) {
        return Responses.EpicView.of(catalog.createEpic(request));
    }

    @GetMapping("/epics/{id}")
    public Responses.EpicView epic(@PathVariable Long id) {
        return Responses.EpicView.of(catalog.epic(id));
    }

    @PutMapping("/epics/{id}")
    public Responses.EpicView updateEpic(@PathVariable Long id,
                                         @Valid @RequestBody Requests.EpicRequest request) {
        return Responses.EpicView.of(catalog.updateEpic(id, request));
    }

    @PutMapping("/epics/{id}/archived")
    public Responses.EpicView archiveEpic(@PathVariable Long id, @RequestParam boolean value) {
        return Responses.EpicView.of(catalog.setEpicArchived(id, value));
    }
}
