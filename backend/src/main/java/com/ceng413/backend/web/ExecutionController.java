package com.ceng413.backend.web;

import java.util.List;

import org.springframework.http.HttpStatus;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.ResponseStatus;
import org.springframework.web.bind.annotation.RestController;

import com.ceng413.backend.service.ExecutionService;
import com.ceng413.backend.web.dto.Requests;
import com.ceng413.backend.web.dto.Responses;

import jakarta.validation.Valid;

/** Test execution: runs, step results and history (FR-18 to FR-21). */
@RestController
@RequestMapping("/api")
public class ExecutionController {

    private final ExecutionService execution;

    public ExecutionController(ExecutionService execution) {
        this.execution = execution;
    }

    @PostMapping("/test-cases/{testCaseId}/runs")
    @ResponseStatus(HttpStatus.CREATED)
    public Responses.TestRunView startRun(@PathVariable Long testCaseId,
                                          @RequestBody(required = false) Requests.StartRunRequest request) {
        return Responses.TestRunView.of(execution.startRun(testCaseId, request));
    }

    /** Execution history, newest first (FR-20). */
    @GetMapping("/test-cases/{testCaseId}/runs")
    public List<Responses.TestRunView> history(@PathVariable Long testCaseId) {
        return execution.history(testCaseId).stream().map(Responses.TestRunView::of).toList();
    }

    @GetMapping("/runs/{runId}")
    public Responses.TestRunView run(@PathVariable Long runId) {
        return Responses.TestRunView.of(execution.run(runId));
    }

    /**
     * Records pass/fail for one step. The response carries the run's new
     * status, so the UI can show the knock-on effect immediately (FR-21).
     */
    @PostMapping("/runs/{runId}/results")
    public Responses.TestRunView recordResult(@PathVariable Long runId,
                                              @Valid @RequestBody Requests.StepResultRequest request) {
        return Responses.TestRunView.of(execution.recordStepResult(runId, request));
    }
}
