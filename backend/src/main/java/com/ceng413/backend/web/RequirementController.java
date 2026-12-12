package com.ceng413.backend.web;

import java.util.List;

import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.DeleteMapping;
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

import com.ceng413.backend.domain.RequirementStatus;
import com.ceng413.backend.service.CatalogService;
import com.ceng413.backend.web.dto.Requests;
import com.ceng413.backend.web.dto.Responses;

import jakarta.validation.Valid;

/**
 * Functional requirements and test cases (FR-05 to FR-13).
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
public class RequirementController {

    private final CatalogService catalog;

    public RequirementController(CatalogService catalog) {
        this.catalog = catalog;
    }

    @GetMapping("/epics/{epicId}/requirements")
    public List<Responses.RequirementView> listByEpic(
            @PathVariable Long epicId,
            @RequestParam(required = false) RequirementStatus status) {
        return catalog.listRequirementsByEpic(epicId, status).stream()
                .map(Responses.RequirementView::of).toList();
    }

    @GetMapping("/requirements/{id}")
    public Responses.RequirementView requirement(@PathVariable Long id) {
        return Responses.RequirementView.of(catalog.requirement(id));
    }

    @PostMapping("/requirements")
    @ResponseStatus(HttpStatus.CREATED)
    public Responses.RequirementView create(
            @Valid @RequestBody Requests.RequirementRequest request) {
        return Responses.RequirementView.of(catalog.createRequirement(request));
    }

    @PutMapping("/requirements/{id}")
    public Responses.RequirementView update(@PathVariable Long id,
                                            @Valid @RequestBody Requests.RequirementRequest request) {
        return Responses.RequirementView.of(catalog.updateRequirement(id, request));
    }

    @PutMapping("/requirements/{id}/archived")
    public Responses.RequirementView archive(@PathVariable Long id, @RequestParam boolean value) {
        return Responses.RequirementView.of(catalog.setRequirementArchived(id, value));
    }

    /** Every test case linked to a requirement (FR-08). */
    @GetMapping("/requirements/{id}/test-cases")
    public List<Responses.TestCaseView> testCases(@PathVariable Long id) {
        return catalog.listTestCases(id).stream().map(Responses.TestCaseView::of).toList();
    }

    @GetMapping("/test-cases/{id}")
    public Responses.TestCaseView testCase(@PathVariable Long id) {
        return Responses.TestCaseView.of(catalog.testCase(id));
    }

    @PostMapping("/test-cases")
    @ResponseStatus(HttpStatus.CREATED)
    public Responses.TestCaseView createTestCase(
            @Valid @RequestBody Requests.TestCaseRequest request) {
        return Responses.TestCaseView.of(catalog.createTestCase(request));
    }

    @PutMapping("/test-cases/{id}")
    public Responses.TestCaseView updateTestCase(
            @PathVariable Long id,
            @Valid @RequestBody Requests.TestCaseUpdateRequest request) {
        return Responses.TestCaseView.of(catalog.updateTestCase(id, request));
    }

    /** Duplicate an existing test case with its steps (FR-13). */
    @PostMapping("/test-cases/{id}/duplicate")
    @ResponseStatus(HttpStatus.CREATED)
    public Responses.TestCaseView duplicate(@PathVariable Long id) {
        return Responses.TestCaseView.of(catalog.duplicateTestCase(id));
    }

    @DeleteMapping("/test-cases/{id}")
    public ResponseEntity<Void> deleteTestCase(@PathVariable Long id) {
        catalog.deleteTestCase(id);
        return ResponseEntity.noContent().build();
    }
}
