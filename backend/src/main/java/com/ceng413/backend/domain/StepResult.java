package com.ceng413.backend.domain;

import java.time.Instant;

import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.EnumType;
import jakarta.persistence.Enumerated;
import jakarta.persistence.FetchType;
import jakarta.persistence.GeneratedValue;
import jakarta.persistence.GenerationType;
import jakarta.persistence.Id;
import jakarta.persistence.JoinColumn;
import jakarta.persistence.ManyToOne;
import jakarta.persistence.Table;
import jakarta.persistence.UniqueConstraint;
import lombok.Getter;
import lombok.Setter;

/** Pass/fail recorded against one step of one run (FR-19). */
@Entity
@Table(name = "step_results",
        uniqueConstraints = @UniqueConstraint(columnNames = {"test_run_id", "test_step_id"}))
@Getter
@Setter
public class StepResult {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @ManyToOne(fetch = FetchType.LAZY, optional = false)
    @JoinColumn(name = "test_run_id", nullable = false)
    private TestRun testRun;

    @ManyToOne(fetch = FetchType.LAZY, optional = false)
    @JoinColumn(name = "test_step_id", nullable = false)
    private TestStep testStep;

    @Enumerated(EnumType.STRING)
    @Column(nullable = false, length = 10)
    private StepOutcome outcome;

    @Column(length = 2000)
    private String comment;

    @Column(name = "recorded_at", nullable = false)
    private Instant recordedAt = Instant.now();
}
