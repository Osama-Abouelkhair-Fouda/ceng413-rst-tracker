package com.ceng413.backend;

import org.springframework.boot.SpringApplication;
import org.springframework.boot.autoconfigure.SpringBootApplication;

import com.ceng413.backend.config.DatabaseUrlTranslator;

@SpringBootApplication
public class BackendApplication {

	public static void main(String[] args) {
		// Turn a platform-injected DATABASE_URL into spring.datasource.* before
		// the context starts. No-op when the variable is absent (local dev).
		DatabaseUrlTranslator.applyIfPresent(System.getenv("DATABASE_URL"));
		SpringApplication.run(BackendApplication.class, args);
	}

}
