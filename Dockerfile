# ── Stage 1: Build ────────────────────────────────────────────────────────────
FROM gradle:8.11-jdk21 AS builder

WORKDIR /build
COPY gradle/         gradle/
COPY gradlew         gradlew
COPY build.gradle.kts settings.gradle.kts ./
COPY src/            src/

# Build the fat JAR (task provided by the Ktor Gradle plugin)
RUN gradle buildFatJar --no-daemon --parallel

# ── Stage 2: Runtime ──────────────────────────────────────────────────────────
FROM eclipse-temurin:21-jre-alpine

LABEL org.opencontainers.image.title="ktor-benchmark" \
      org.opencontainers.image.description="Minimal Ktor HTTP benchmark service" \
      org.opencontainers.image.version="0.0.1"

WORKDIR /app
COPY --from=builder /build/build/libs/benchmark-service.jar app.jar

EXPOSE 8080
ENTRYPOINT ["java", "-Xms64m", "-Xmx256m", "-jar", "app.jar"]
