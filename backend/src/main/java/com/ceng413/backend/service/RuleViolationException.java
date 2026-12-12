package com.ceng413.backend.service;

/** Thrown when a request is well formed but breaks a domain rule. */
public class RuleViolationException extends RuntimeException {

    public RuleViolationException(String message) {
        super(message);
    }
}
