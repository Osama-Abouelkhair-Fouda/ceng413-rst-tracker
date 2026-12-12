package com.ceng413.backend.service;

import static org.junit.jupiter.api.Assertions.assertEquals;

import java.util.List;

import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Nested;
import org.junit.jupiter.api.Test;

import com.ceng413.backend.domain.RequirementStatus;
import com.ceng413.backend.domain.StepOutcome;
import com.ceng413.backend.domain.TestCaseStatus;

/**
 * The status derivation rules from the briefing, covered edge case by edge
 * case. These are pure functions, so no Spring context and no mocks.
 */
class StatusRulesTest {

    @Nested
    @DisplayName("Test case status")
    class TestCaseStatusRules {

        @Test
        @DisplayName("any failed step fails the test case")
        void anyFailedStepFailsTheCase() {
            assertEquals(TestCaseStatus.FAILED, StatusRules.deriveTestCaseStatus(
                    3, List.of(StepOutcome.PASS, StepOutcome.FAIL, StepOutcome.PASS)));
        }

        @Test
        @DisplayName("every step passed passes the test case")
        void allStepsPassedPassesTheCase() {
            assertEquals(TestCaseStatus.PASSED, StatusRules.deriveTestCaseStatus(
                    3, List.of(StepOutcome.PASS, StepOutcome.PASS, StepOutcome.PASS)));
        }

        @Test
        @DisplayName("no recorded results means not run")
        void noResultsMeansNotRun() {
            assertEquals(TestCaseStatus.NOT_RUN, StatusRules.deriveTestCaseStatus(3, List.of()));
        }

        @Test
        @DisplayName("a null result collection means not run")
        void nullResultsMeansNotRun() {
            assertEquals(TestCaseStatus.NOT_RUN, StatusRules.deriveTestCaseStatus(3, null));
        }

        @Test
        @DisplayName("passes so far but steps outstanding means in progress")
        void partialPassesMeanInProgress() {
            assertEquals(TestCaseStatus.IN_PROGRESS, StatusRules.deriveTestCaseStatus(
                    3, List.of(StepOutcome.PASS, StepOutcome.PASS)));
        }

        @Test
        @DisplayName("a failure outranks outstanding steps")
        void failureBeatsIncompleteness() {
            assertEquals(TestCaseStatus.FAILED, StatusRules.deriveTestCaseStatus(
                    5, List.of(StepOutcome.FAIL)));
        }

        @Test
        @DisplayName("a test case with no steps cannot pass")
        void noStepsCannotPass() {
            assertEquals(TestCaseStatus.NOT_RUN, StatusRules.deriveTestCaseStatus(
                    0, List.of(StepOutcome.PASS)));
        }

        @Test
        @DisplayName("more results than steps still passes when all passed")
        void moreResultsThanStepsStillPasses() {
            assertEquals(TestCaseStatus.PASSED, StatusRules.deriveTestCaseStatus(
                    2, List.of(StepOutcome.PASS, StepOutcome.PASS, StepOutcome.PASS)));
        }

        @Test
        @DisplayName("a single passing step on a single-step case passes")
        void singleStepPasses() {
            assertEquals(TestCaseStatus.PASSED, StatusRules.deriveTestCaseStatus(
                    1, List.of(StepOutcome.PASS)));
        }
    }

    @Nested
    @DisplayName("Requirement derived status")
    class RequirementStatusRules {

        @Test
        @DisplayName("every linked test case passed verifies the requirement")
        void allPassedVerifies() {
            assertEquals(RequirementStatus.VERIFIED, StatusRules.deriveRequirementStatus(
                    List.of(TestCaseStatus.PASSED, TestCaseStatus.PASSED)));
        }

        @Test
        @DisplayName("any failed test case fails the requirement")
        void anyFailedFails() {
            assertEquals(RequirementStatus.FAILED, StatusRules.deriveRequirementStatus(
                    List.of(TestCaseStatus.PASSED, TestCaseStatus.FAILED, TestCaseStatus.PASSED)));
        }

        @Test
        @DisplayName("an unrun test case leaves the requirement waiting")
        void someNotRunWaits() {
            assertEquals(RequirementStatus.WAITING_FOR_TESTS, StatusRules.deriveRequirementStatus(
                    List.of(TestCaseStatus.PASSED, TestCaseStatus.NOT_RUN)));
        }

        @Test
        @DisplayName("an in-progress test case leaves the requirement waiting")
        void someInProgressWaits() {
            assertEquals(RequirementStatus.WAITING_FOR_TESTS, StatusRules.deriveRequirementStatus(
                    List.of(TestCaseStatus.PASSED, TestCaseStatus.IN_PROGRESS)));
        }

        @Test
        @DisplayName("a failure outranks an unrun test case")
        void failureBeatsWaiting() {
            assertEquals(RequirementStatus.FAILED, StatusRules.deriveRequirementStatus(
                    List.of(TestCaseStatus.NOT_RUN, TestCaseStatus.FAILED)));
        }

        @Test
        @DisplayName("no test cases at all leaves the requirement waiting, not verified")
        void noTestCasesWaits() {
            assertEquals(RequirementStatus.WAITING_FOR_TESTS,
                    StatusRules.deriveRequirementStatus(List.of()));
        }

        @Test
        @DisplayName("a null status collection leaves the requirement waiting")
        void nullStatusesWait() {
            assertEquals(RequirementStatus.WAITING_FOR_TESTS,
                    StatusRules.deriveRequirementStatus(null));
        }

        @Test
        @DisplayName("every test case unrun leaves the requirement waiting")
        void allNotRunWaits() {
            assertEquals(RequirementStatus.WAITING_FOR_TESTS, StatusRules.deriveRequirementStatus(
                    List.of(TestCaseStatus.NOT_RUN, TestCaseStatus.NOT_RUN)));
        }

        @Test
        @DisplayName("a single passing test case verifies the requirement")
        void singlePassedVerifies() {
            assertEquals(RequirementStatus.VERIFIED,
                    StatusRules.deriveRequirementStatus(List.of(TestCaseStatus.PASSED)));
        }
    }
}
