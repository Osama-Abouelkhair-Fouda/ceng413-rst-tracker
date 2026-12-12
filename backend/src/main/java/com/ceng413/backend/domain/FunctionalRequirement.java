package com.ceng413.backend.domain;

import java.util.ArrayList;
import java.util.List;

import jakarta.persistence.CascadeType;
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
import jakarta.persistence.OneToMany;
import jakarta.persistence.Table;
import lombok.Getter;
import lombok.Setter;

/**
 * A functional requirement under an epic (FR-05 to FR-08).
 *
 * <p>{@code derivedStatus} is a cached projection of the linked test cases,
 * recomputed whenever a step result changes. It is stored so the sprint board
 * can be read without walking every run, and it is never set by hand.
 */
@Entity
@Table(name = "functional_requirements")
@Getter
@Setter
public class FunctionalRequirement {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @ManyToOne(fetch = FetchType.LAZY, optional = false)
    @JoinColumn(name = "epic_id", nullable = false)
    private Epic epic;

    @Column(name = "code", nullable = false, length = 30)
    private String code;

    @Column(nullable = false, length = 300)
    private String title;

    @Column(length = 4000)
    private String description;

    @Column(name = "acceptance_criteria", length = 4000)
    private String acceptanceCriteria;

    @Enumerated(EnumType.STRING)
    @Column(name = "derived_status", nullable = false, length = 30)
    private RequirementStatus derivedStatus = RequirementStatus.WAITING_FOR_TESTS;

    @Column(nullable = false)
    private boolean archived = false;

    @ManyToOne(fetch = FetchType.LAZY)
    @JoinColumn(name = "sprint_id")
    private Sprint sprint;

    @OneToMany(mappedBy = "requirement", cascade = CascadeType.ALL, orphanRemoval = true)
    private List<TestCase> testCases = new ArrayList<>();
}
