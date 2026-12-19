# RST Tracker

Requirements, Sprints and Tests tracker — CENG413 term project.

Live: <https://ceng413-220218319.okan-uni.atptech.services>

Tracks the chain from a project down to a single test step, and derives a
live verification status back up it:

```
Project -> Epic -> Functional requirement -> Test case -> Test step
                                                   |
                                              Step result
                                                   |
                                          Derived live status
```

When QA records a step result, the test case status and the requirement
status are recomputed immediately, and the sprint board reflects it on the
next read.

---

## Status derivation rules

These are the rules the whole project is built around, implemented in
`StatusRules.java` and covered by 18 unit tests.

**Test case**

| Condition | Status |
|---|---|
| Any step failed | `FAILED` |
| Every step passed | `PASSED` |
| Some passed, others outstanding | `IN_PROGRESS` |
| Nothing recorded | `NOT_RUN` |

**Requirement**

| Condition | Status |
|---|---|
| Any linked test case failed | `FAILED` |
| Every linked test case passed | `VERIFIED` |
| Anything else, including no test cases | `WAITING_FOR_TESTS` |

Three decisions worth stating, because the briefing does not settle them:

- **A failure outranks everything**, at both levels. One failed step fails
  the case; one failed case fails the requirement.
- **A requirement with no test cases is `WAITING_FOR_TESTS`, not
  `VERIFIED`.** Nothing has been proven about it.
- **A test case follows its most recent run.** Earlier runs stay in the
  history, but do not drive the board — otherwise re-running a failed test
  and passing it could never clear a requirement.

`IN_PROGRESS` is not named in the briefing. It covers a run with some steps
recorded, none failed, and others outstanding. For requirement derivation it
is treated exactly like `NOT_RUN`.

---

## Features

| Block | Features | Where |
|---|---|---|
| Projects and epics | FR-01 to FR-04 | Projects page, Project page |
| Requirements | FR-05 to FR-08 | Project page |
| Test cases | FR-09 to FR-13 | Requirement page, Test case page |
| Sprints | FR-14 to FR-17 | Sprints page |
| Execution and live status | FR-18 to FR-24 | Test run page, Sprint board |

Epics carry a priority (Low, Medium, High, Critical). Requirements carry
acceptance criteria and can be filtered by derived status. Test cases hold
ordered steps and can be duplicated. Sprints move between Planned, Active
and Completed, and requirements are added to and removed from them.

---

## Technology

| Layer | Choice |
|---|---|
| Backend | Java 21, Spring Boot 4.2, Spring Data JPA, Hibernate 7 |
| Database | PostgreSQL 16 (H2 in memory for tests) |
| Frontend | React 19, Vite 8, React Router 7, axios |
| Container | Multi-stage Docker build, non-root runtime |
| Platform | VibeHub (build, scan, deploy) |

The React bundle is compiled during the image build and copied into Spring
Boot's static resources, so **one container on port 8080 serves both the API
and the UI**. That removes cross-origin configuration entirely and matches
the single service the platform provides.

---

## Running locally

### Prerequisites

- Java 21
- Node.js 20 or newer
- PostgreSQL 16, running

Maven is not needed separately — the project includes `./mvnw`.

### 1. Create the database

```bash
psql -h localhost -U postgres -c "CREATE DATABASE rst_tracker_db;"
```

### 2. Local credentials

Local-only settings live in `backend/src/main/resources/application-local.properties`,
which is gitignored and never enters the container. Create it:

```properties
spring.datasource.url=jdbc:postgresql://localhost:5432/rst_tracker_db
spring.datasource.username=postgres
spring.datasource.password=your-password
spring.jpa.show-sql=true
```

Nothing else is needed: `application.yml` falls back to sensible local
defaults for every other value.

### 3. Backend — first terminal

```bash
cd backend
./mvnw -ntp spring-boot:run
```

Wait for `Started BackendApplication`. Tables are created automatically on
first start.

To fill an empty database with a worked example — one verified, one failed
and one waiting requirement, so all three statuses are visible at once:

```bash
SEED_DEMO_DATA=true ./mvnw -ntp spring-boot:run
```

The seeder refuses to run if any project already exists, so restarting never
duplicates data.

### 4. Frontend — second terminal

```bash
cd frontend
npm install
npm run dev
```

Open the URL it prints, usually <http://localhost:5173>.

Both terminals must stay running. The backend answers on port 8080; Vite
serves the page and proxies `/api` calls to the backend, which is why the
page shows an error if only the frontend is running.

> Note: `http://localhost:8080/` has no page in development — the React
> bundle only lives inside the built image. Use the Vite URL. The API itself
> is reachable at `http://localhost:8080/api/...`.

---

## Running with Docker

One image, built from the repository root, serving both halves:

```bash
docker build -t rst-tracker .

# --add-host is needed on Linux: host.docker.internal does not resolve there
# by default, and the database is running on the host, not in the container.
docker run --rm -p 8080:8080 \
  --add-host=host.docker.internal:host-gateway \
  -e DATABASE_URL="postgres://postgres:your-password@host.docker.internal:5432/rst_tracker_db" \
  rst-tracker
```

PostgreSQL must also be listening on the host's network interface, not only
on localhost, for the container to reach it.

Then open <http://localhost:8080>.

The build runs the full test suite; a failing test stops the image being
produced.

---

## Configuration

Every environment-specific value comes from an environment variable with a
local fallback. No credentials are in source control.

| Variable | Purpose | Default |
|---|---|---|
| `DATABASE_URL` | Postgres URI, injected by the platform when a database component is linked | — |
| `SPRING_DATASOURCE_URL` | JDBC URL, overrides the above | local database |
| `SPRING_DATASOURCE_USERNAME` | Database user | `postgres` |
| `SPRING_DATASOURCE_PASSWORD` | Database password | empty |
| `PORT` | HTTP port | `8080` |
| `SEED_DEMO_DATA` | Seed a worked example into an empty database | `false` |
| `JPA_DDL_AUTO` | Hibernate schema handling | `update` |
| `JPA_SHOW_SQL` | Log SQL statements | `false` |
| `DB_POOL_MAX` | Hikari pool size | `10` |
| `LOG_LEVEL_ROOT`, `LOG_LEVEL_APP` | Log levels | `INFO` |

`DATABASE_URL` arrives as `postgres://user:password@host:5432/database`,
which Spring cannot consume directly. `DatabaseUrlTranslator` converts it
into `spring.datasource.*` before the application context starts. It parses
by hand rather than with `java.net.URI`, because generated passwords may
contain `@`, `/`, `?` or `#`, which make URI parsing attribute the wrong
part of the string to the host.

---

## Health endpoints

| Endpoint | Purpose |
|---|---|
| `/healthz` | Liveness. Process is up. Never touches the database, so a database outage does not get the container killed. |
| `/readyz` | Readiness. Can serve traffic, which includes reaching the database. |
| `/actuator/health` | Spring Boot Actuator. Health only, with `show-details: never` so no component detail leaks to an unauthenticated caller. |

---

## Tests

```bash
cd backend
./mvnw -ntp test
```

25 tests, no database server required — they run against H2 in memory.

| Test class | Count | Covers |
|---|---|---|
| `StatusRulesTest` | 18 | Every derivation edge case: nulls, zero steps, partial runs, failure outranking everything at both levels |
| `StatusDerivationServiceTest` | 6 | Propagation with Mockito — failing a step turns the requirement red, re-running green clears it |
| `BackendApplicationTests` | 1 | The application context starts |

These run **inside the build pipeline**, not just locally. The Dockerfile
builds with `mvn package`, so a failing test stops the image being built and
therefore stops the release.

---

## Deployment

Deployed on VibeHub. Every release passes five gates, all enforcing:

| Gate | Checks |
|---|---|
| Unit tests | 25 tests inside the image build |
| Secret scan | No credentials committed |
| SAST | Static analysis of the source |
| SCA | Known vulnerabilities in dependencies |
| Image scan | Known vulnerabilities in the container's OS packages |

A failure in any one of them stops the release.

The container runs as a non-root user, builds from pinned base images, holds
no durable state on disk, reads all configuration from the environment, and
handles `SIGTERM` with graceful shutdown so in-flight requests finish during
a rollout.

Base images are pinned to a fixed language version and Alpine release
(`node:22.23-alpine3.23`, `maven:3.9.14-eclipse-temurin-21`,
`eclipse-temurin:21-jre-alpine-3.24`), so the same source produces the same
container. Security patches stay current regardless, because the runtime
stage runs `apk upgrade` on every build.

---

## Project structure

```
.
├── Dockerfile                  one image, both halves
├── backend/
│   └── src/main/java/com/ceng413/backend/
│       ├── domain/             8 entities and 5 enums
│       ├── repository/         Spring Data repositories
│       ├── service/            StatusRules, StatusDerivationService,
│       │                       CatalogService, ExecutionService
│       ├── web/                controllers and DTOs
│       ├── config/             DATABASE_URL translation, SPA forwarding
│       ├── health/             /healthz and /readyz
│       └── seed/               demo data
└── frontend/
    └── src/
        ├── api/                endpoints and the loading hook
        ├── components/         layout, badges, shared UI
        └── pages/              7 screens
```

Start with `service/StatusRules.java` — it is the smallest file and holds
the rules the rest of the project exists to serve.

---

## AI use log

Required by the course. AI assistance was used throughout; this records
what, for which tasks, what was changed by hand, and what the assistant got
wrong.

### Tool

Claude (Opus 5), through the Claude desktop app, with access to the project
folder, a shell, and the VibeHub platform tools.

### What it was used for

| Task | Extent |
|---|---|
| Domain model, repositories, services | Written by the assistant from the briefing |
| Status derivation rules and 25 unit tests | Written by the assistant |
| REST API, 36 endpoints | Written by the assistant |
| React frontend, 7 screens | Written by the assistant |
| Dockerfile, health endpoints, configuration | Written by the assistant |
| VibeHub build, deploy, scan triages | Driven by the assistant through platform tools |
| Pushing to GitHub, VibeHub settings, publishing | Done by hand — the assistant has no push access and the platform refuses settings changes from an agent |

### Mistakes it made

Recorded honestly, because they are the useful part.

1. **Every list endpoint returned HTTP 500.** It set
   `spring.jpa.open-in-view: false` — correct practice — but mapped entities
   to DTOs *after* the service returned, by which point the persistence
   session had closed. The first request for the project list threw
   `LazyInitializationException`. Found by using the app, not by any test.
   Fixed by making the controllers transactional. The textbook fix is to map
   inside the service layer; that remains the known shortcut here.

2. **A security step that silently stopped running.** It added
   `apk --no-cache upgrade` to patch the container's OS packages, which
   worked and produced a clean scan. Five days later the same scan failed
   with 7 HIGH findings in the exact packages that step had fixed. The step
   had been placed where nothing above it changed between builds, so the
   builder served it from cache and it never ran again, freezing the
   packages while new CVEs were published. Fixed by moving it below the jar
   copy, which changes every commit.

3. **The build skipped the tests it had just written.** The original
   Dockerfile used `mvn -DskipTests package`, so the test suite never ran in
   the pipeline and a broken test could not have stopped a release.

4. **A feature with no way to reach it.** The requirement edit form and its
   `PUT` endpoint were both written, but no button ever opened the form with
   an existing requirement, so a requirement could be created and then never
   changed. Found by using the app.

5. **Table columns that did not line up.** To make wide tables scroll on
   small screens it made each table row its own table, so every row sized
   its columns independently and nothing aligned.


### Rules followed

- No key or password was put in the repository or in a chat with the
  assistant. The secret scan passes on every build.
- All assistant-written code goes through the same pipeline gates as
  anything else.
- Every file can be explained; the comments in the source record why each
  non-obvious decision was made.
