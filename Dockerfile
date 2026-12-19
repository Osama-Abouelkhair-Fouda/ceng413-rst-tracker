# syntax=docker/dockerfile:1

# ---------------------------------------------------------------------------
# Single-container build: the React bundle is served by Spring Boot as static
# resources, so one VibeHub service (port 8080) serves both the API and the UI.
# Build context is the repository root (service source_path ".").
# ---------------------------------------------------------------------------
#
# Base images are pinned. A floating tag such as node:22-alpine means
# "whatever that label points at today", so the same source can produce
# different containers on different days, with no record of which one you
# got. Pinning makes the build repeatable; the apk upgrade in the runtime
# stage keeps security patches current on top of the fixed base.
#
# Pinned to the Alpine release as well as the language version, because that
# is what otherwise moves underneath you. The Java patch level still floats
# within 21 on the runtime image: Temurin publishes no fully-versioned tag
# for Alpine 3.24 that could be verified, and inventing one would break
# every build.

# ---- Stage 1: build the React frontend -------------------------------------
FROM node:22.23-alpine3.23 AS frontend
WORKDIR /app/frontend

# Install strictly from the committed lock file (reproducible dependencies).
COPY frontend/package.json frontend/package-lock.json ./
RUN npm ci

COPY frontend/ ./
RUN npm run build

# ---- Stage 2: build the Spring Boot jar ------------------------------------
FROM maven:3.9.14-eclipse-temurin-21 AS backend
WORKDIR /app/backend

# Warm the dependency cache first so source edits do not re-download the world.
# The package step below is authoritative and fetches anything missing here.
COPY backend/pom.xml ./
RUN mvn -B -ntp dependency:go-offline || true

COPY backend/src ./src
COPY --from=frontend /app/frontend/dist/ ./src/main/resources/static/

# Tests run here, not skipped: a failing unit test must stop the release.
# They use an in-memory H2 database (see src/test/resources/application.yml),
# so no PostgreSQL is needed during the build.
RUN mvn -B -ntp package

# ---- Stage 3: runtime ------------------------------------------------------
FROM eclipse-temurin:21-jre-alpine-3.24 AS runtime
WORKDIR /app

RUN addgroup -S app && adduser -S app -G app

COPY --from=backend /app/backend/target/*.jar app.jar

# Patch the base image's Alpine packages, while still root. The JRE image
# ships whatever busybox, openssl, sqlite-libs and zlib were current when it
# was built, and the scanner blocks on any HIGH finding in them.
#
# This deliberately sits AFTER the jar is copied. The builder caches layers,
# and an upgrade placed earlier is served from cache on later builds -- so it
# stops fetching anything and silently freezes the packages at whatever was
# current the day the layer was first built, while new CVEs keep appearing.
# The jar changes with every commit, so no layer after it can be cached, and
# the upgrade genuinely re-runs each time.
RUN apk --no-cache upgrade

USER app

# Must match the service's configured port.
EXPOSE 8080

# Exec form: java is PID 1 and receives SIGTERM directly for graceful shutdown.
#
# MaxRAMPercentage is 60, not the more usual 75. The JVM sizes its heap as a
# share of the container's memory limit and claims it up front, but the heap
# is not all the JVM needs: thread stacks, metaspace and the code cache live
# outside it and do not shrink to fit. At this service's 350Mi ceiling, 75%
# left the container running at about 79% of its limit while idle, and
# crossing a memory limit means an immediate kill (exit 137), not a warning.
# 60% trades heap the app does not need for headroom it does.
ENTRYPOINT ["java", "-XX:MaxRAMPercentage=60.0", "-jar", "/app/app.jar"]
