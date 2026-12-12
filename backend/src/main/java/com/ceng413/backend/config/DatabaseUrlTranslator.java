package com.ceng413.backend.config;

import java.net.URLDecoder;
import java.nio.charset.StandardCharsets;

/**
 * Translates a platform-injected {@code DATABASE_URL} into the
 * {@code spring.datasource.*} properties Spring Boot expects.
 *
 * <p>VibeHub injects a URI such as
 * {@code postgres://user:secret@host:5432/dbname} when a Postgres component is
 * linked to the service. Spring needs a {@code jdbc:postgresql://} URL plus a
 * separate username and password, so the value is parsed once before the
 * application context starts.
 *
 * <p>Parsing is done by hand rather than with {@link java.net.URI} because
 * generated passwords may contain {@code @}, {@code /}, {@code ?} or {@code #},
 * which make URI parsing attribute the wrong part of the string to the host.
 * The credential section is split at the <em>last</em> {@code @}, so only the
 * text after it is searched for a port, database name and query string.
 *
 * <p>Explicit {@code SPRING_DATASOURCE_*} environment variables always win:
 * nothing here overwrites a value the operator set deliberately.
 */
public final class DatabaseUrlTranslator {

    private static final int DEFAULT_POSTGRES_PORT = 5432;

    private DatabaseUrlTranslator() {
    }

    public static void applyIfPresent(String databaseUrl) {
        if (databaseUrl == null || databaseUrl.isBlank()) {
            return;
        }

        String raw = databaseUrl.trim();

        // Already a JDBC URL: pass it through untouched.
        if (raw.startsWith("jdbc:")) {
            setUnlessOverridden("spring.datasource.url", "SPRING_DATASOURCE_URL", raw);
            return;
        }

        int schemeEnd = raw.indexOf("://");
        if (schemeEnd < 0) {
            throw new IllegalStateException("DATABASE_URL has no scheme://");
        }
        String rest = raw.substring(schemeEnd + 3);

        // Split credentials from the authority at the LAST '@' so that an '@'
        // inside the password does not get mistaken for the separator.
        int lastAt = rest.lastIndexOf('@');
        String credentials = lastAt >= 0 ? rest.substring(0, lastAt) : null;
        String authority = lastAt >= 0 ? rest.substring(lastAt + 1) : rest;

        String query = null;
        int questionMark = authority.indexOf('?');
        if (questionMark >= 0) {
            query = authority.substring(questionMark + 1);
            authority = authority.substring(0, questionMark);
        }

        String database = "";
        int slash = authority.indexOf('/');
        if (slash >= 0) {
            database = authority.substring(slash + 1);
            authority = authority.substring(0, slash);
        }

        String host = authority;
        int port = DEFAULT_POSTGRES_PORT;
        int colon = authority.lastIndexOf(':');
        if (colon >= 0) {
            host = authority.substring(0, colon);
            String portText = authority.substring(colon + 1);
            try {
                port = Integer.parseInt(portText);
            } catch (NumberFormatException ex) {
                throw new IllegalStateException("DATABASE_URL has a non-numeric port: " + portText, ex);
            }
        }

        if (host.isBlank()) {
            throw new IllegalStateException("DATABASE_URL is missing a host");
        }

        StringBuilder jdbcUrl = new StringBuilder("jdbc:postgresql://")
                .append(host)
                .append(':')
                .append(port)
                .append('/')
                .append(database);
        if (query != null && !query.isBlank()) {
            jdbcUrl.append('?').append(query);
        }

        setUnlessOverridden("spring.datasource.url", "SPRING_DATASOURCE_URL", jdbcUrl.toString());

        if (credentials != null && !credentials.isBlank()) {
            int separator = credentials.indexOf(':');
            String user = separator < 0 ? credentials : credentials.substring(0, separator);
            setUnlessOverridden("spring.datasource.username", "SPRING_DATASOURCE_USERNAME", decode(user));
            if (separator >= 0) {
                // Everything after the first ':' is the password, colons included.
                String password = credentials.substring(separator + 1);
                setUnlessOverridden("spring.datasource.password", "SPRING_DATASOURCE_PASSWORD", decode(password));
            }
        }
    }

    private static void setUnlessOverridden(String property, String environmentVariable, String value) {
        String explicit = System.getenv(environmentVariable);
        if (explicit != null && !explicit.isBlank()) {
            return;
        }
        if (System.getProperty(property) == null) {
            System.setProperty(property, value);
        }
    }

    private static String decode(String value) {
        return URLDecoder.decode(value, StandardCharsets.UTF_8);
    }
}
