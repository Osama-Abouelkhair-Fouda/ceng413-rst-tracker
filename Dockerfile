# syntax=docker/dockerfile:1

# ---------------------------------------------------------------------------
# Single-container build: the React bundle is served by Spring Boot as static
# resources, so one VibeHub service (port 8080) serves both the API and the UI.
# Build context is the repository root (service source_path ".").
# ---------------------------------------------------------------------------

# ---- Stage 1: build the React frontend -------------------------------------
FROM node:22-alpine AS frontend
WORKDIR /app/frontend

# Install strictly from the committed lock file (reproducible dependencies).
COPY frontend/package.json frontend/package-lock.json ./
RUN npm ci

COPY frontend/ ./
RUN npm run build

# ---- Stage 2: build the Spring Boot jar ------------------------------------
FROM maven:3.9-eclipse-temurin-21 AS backend
WORKDIR /app/backend

# Warm the dependency cache first so source edits do not re-download the world.
# The package step below is authoritative and fetches anything missing here.
COPY backend/pom.xml ./
RUN mvn -B -ntp dependency:go-offline || true

COPY backend/src ./src
COPY --from=frontend /app/frontend/dist/ ./src/main/resources/static/
RUN mvn -B -ntp -DskipTests package

# ---- Stage 3: runtime ------------------------------------------------------
FROM eclipse-temurin:21-jre-alpine AS runtime
WORKDIR /app

RUN addgroup -S app && adduser -S app -G app

COPY --from=backend /app/backend/target/*.jar app.jar
USER app

# Must match the service's configured port.
EXPOSE 8080

# Exec form: java is PID 1 and receives SIGTERM directly for graceful shutdown.
ENTRYPOINT ["java", "-XX:MaxRAMPercentage=75.0", "-jar", "/app/app.jar"]
