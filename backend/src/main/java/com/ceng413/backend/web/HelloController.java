package com.ceng413.backend.web;

import org.springframework.http.MediaType;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

/**
 * Smoke-test endpoint: proves the browser can reach the API through the Vite
 * dev proxy locally, and through Spring's static resource handler once the
 * React bundle is served from the same container.
 */
@RestController
@RequestMapping("/api")
public class HelloController {

    @GetMapping(value = "/hello", produces = MediaType.TEXT_PLAIN_VALUE)
    public String hello() {
        return "Hello World!";
    }
}
