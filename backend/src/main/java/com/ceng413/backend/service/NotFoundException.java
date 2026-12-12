package com.ceng413.backend.service;

/** Thrown when an entity referenced by id does not exist. */
public class NotFoundException extends RuntimeException {

    public NotFoundException(String what, Long id) {
        super(what + " " + id + " was not found");
    }
}
