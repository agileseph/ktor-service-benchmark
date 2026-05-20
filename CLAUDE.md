# CLAUDE.md

This file provides guidance to Claude Code (claude.ai/code) when working with code in this repository.

## Commands

```bash
# Run locally (starts on http://localhost:8080)
./gradlew run

# Build fat JAR (output: build/libs/benchmark-service.jar)
./gradlew buildFatJar

# Run tests
./gradlew test

# Docker build + run
docker build -t ktor-benchmark .
docker run --rm -p 8080:8080 ktor-benchmark
```

Requirements: JDK 21+

## Architecture

Minimal Ktor HTTP service using Netty engine. Entry point is `Application.kt` which starts an `embeddedServer`. Plugin installation (ContentNegotiation with kotlinx.json, CallLogging) happens in `Plugins.kt` via `Application.module()`. All four route handlers live in `Routing.kt` via `Application.configureRouting()`.

The three files form a linear call chain: `main()` → `module()` → `configureRouting()`.

## Endpoints

| Method | Path   | Query Params | Notes |
|--------|--------|--------------|-------|
| GET    | /fast  | —            | Baseline, no work |
| GET    | /slow  | `?ms=` (0–10000, default 200) | Non-blocking `delay()` |
| POST   | /echo  | —            | Body capped at 1 MB |
| GET    | /cpu   | `?n=` (1–50000000, default 500000) | sqrt loop |

## Key Dependencies

- Ktor 3.1.3 (server-core, server-netty, content-negotiation, call-logging)
- Kotlin 2.1.0 with `kotlinx.serialization` for JSON responses
- JVM target: 21
- Fat JAR produced by the Ktor Gradle plugin (`io.ktor.plugin`)
