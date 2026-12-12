package com.ceng413.backend.web.dto;

import java.time.LocalDate;
import java.util.List;

import com.ceng413.backend.domain.Priority;
import com.ceng413.backend.domain.SprintState;
import com.ceng413.backend.domain.StepOutcome;

import jakarta.validation.Valid;
import jakarta.validation.constraints.Min;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Size;

/** Inbound payloads, grouped so the API surface reads in one place. */
public final class Requests {

    private Requests() {
    }

    public record ProjectRequest(
            @NotBlank @Size(max = 200) String name,
            @NotBlank @Size(max = 20) String key,
            @Size(max = 2000) String description) {
    }

    public record EpicRequest(
            @NotNull Long projectId,
            @NotBlank @Size(max = 200) String title,
            @Size(max = 2000) String description,
            @NotNull Priority priority) {
    }

    public record RequirementRequest(
            @NotNull Long epicId,
            @NotBlank @Size(max = 30) String code,
            @NotBlank @Size(max = 300) String title,
            @Size(max = 4000) String description,
            @Size(max = 4000) String acceptanceCriteria) {
    }

    public record StepRequest(
            @Min(1) int stepNumber,
            @NotBlank @Size(max = 2000) String action,
            @NotBlank @Size(max = 2000) String expectedResult) {
    }

    public record TestCaseRequest(
            @NotNull Long requirementId,
            @NotBlank @Size(max = 300) String title,
            @Size(max = 2000) String description,
            @Valid List<StepRequest> steps) {
    }

    public record TestCaseUpdateRequest(
            @NotBlank @Size(max = 300) String title,
            @Size(max = 2000) String description,
            @Valid List<StepRequest> steps) {
    }

    public record SprintRequest(
            @NotNull Long projectId,
            @NotBlank @Size(max = 200) String name,
            @Size(max = 2000) String goal,
            LocalDate startDate,
            LocalDate endDate) {
    }

    public record SprintStateRequest(@NotNull SprintState state) {
    }

    public record StartRunRequest(@Size(max = 150) String executedBy) {
    }

    public record StepResultRequest(
            @NotNull Long stepId,
            @NotNull StepOutcome outcome,
            @Size(max = 2000) String comment) {
    }
}
