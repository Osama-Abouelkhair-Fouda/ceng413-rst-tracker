package com.ceng413.backend.service;

import java.util.Collection;

import com.ceng413.backend.domain.RequirementStatus;
import com.ceng413.backend.domain.StepOutcome;
import com.ceng413.backend.domain.TestCaseStatus;

/**
 * The status derivation rules from the course briefing, as pure functions.
 *
 * <p>Deliberately free of Spring, JPA and entities so the rules can be unit
 * tested directly. {@link StatusDerivationService} is the thin layer that
 * loads data, calls these methods and persists the outcome.
 *
 * <p><b>Test case</b>
 * <ul>
 *   <li>any step failed -&gt; FAILED</li>
 *   <li>every step passed -&gt; PASSED</li>
 *   <li>nothing recorded -&gt; NOT_RUN</li>
 *   <li>some recorded, none failed, some outstanding -&gt; IN_PROGRESS</li>
 * </ul>
 *
 * <p><b>Requirement</b>
 * <ul>
 *   <li>any linked test case failed -&gt; FAILED</li>
 *   <li>every linked test case passed -&gt; VERIFIED</li>
 *   <li>anything else, including no test cases at all
 *       -&gt; WAITING_FOR_TESTS</li>
 * </ul>
 *
 * <p>FAILED always wins: one failure outranks any number of passes, at both
 * levels. A requirement with no test cases is WAITING_FOR_TESTS rather than
 * VERIFIED, because nothing has been proven about it.
 */
public final class StatusRules {

    private StatusRules() {
    }

    /**
     * Derives a test case's status.
     *
     * @param totalSteps       how many steps the test case defines
     * @param recordedOutcomes outcomes recorded so far in the run
     */
    public static TestCaseStatus deriveTestCaseStatus(int totalSteps,
                                                      Collection<StepOutcome> recordedOutcomes) {
        if (recordedOutcomes == null || recordedOutcomes.isEmpty()) {
            return TestCaseStatus.NOT_RUN;
        }
        if (recordedOutcomes.contains(StepOutcome.FAIL)) {
            return TestCaseStatus.FAILED;
        }
        if (totalSteps <= 0) {
            // No steps defined, so nothing can be proven by passing them.
            return TestCaseStatus.NOT_RUN;
        }
        return recordedOutcomes.size() >= totalSteps
                ? TestCaseStatus.PASSED
                : TestCaseStatus.IN_PROGRESS;
    }

    /**
     * Derives a requirement's status from the statuses of its test cases.
     */
    public static RequirementStatus deriveRequirementStatus(
            Collection<TestCaseStatus> testCaseStatuses) {
        if (testCaseStatuses == null || testCaseStatuses.isEmpty()) {
            return RequirementStatus.WAITING_FOR_TESTS;
        }
        if (testCaseStatuses.contains(TestCaseStatus.FAILED)) {
            return RequirementStatus.FAILED;
        }
        boolean allPassed = testCaseStatuses.stream()
                .allMatch(status -> status == TestCaseStatus.PASSED);
        return allPassed ? RequirementStatus.VERIFIED : RequirementStatus.WAITING_FOR_TESTS;
    }
}
