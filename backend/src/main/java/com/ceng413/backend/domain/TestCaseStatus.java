package com.ceng413.backend.domain;

/**
 * Status of a test case, derived from its step results.
 *
 * <p>{@code IN_PROGRESS} is not named in the briefing; it covers a run where
 * some steps are recorded, none failed, and others are still outstanding. For
 * requirement derivation it is treated exactly like {@code NOT_RUN}: not yet
 * proof of anything.
 */
public enum TestCaseStatus {
    NOT_RUN, IN_PROGRESS, PASSED, FAILED
}
