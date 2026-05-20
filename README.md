# Ktor Benchmark Service for testing on local host

A minimal, self-contained HTTP benchmark service built with Kotlin + Ktor.
Zero external dependencies — just run it and start hitting endpoints.

## Quick Start

```bash
./gradlew run
# Service starts on http://localhost:8080
```

> **Requirements:** JDK 21+. The Gradle wrapper downloads everything else automatically.

---

## Endpoints


| Method | Path  | Pattern         | Purpose                                   |
| ------ | ----- | --------------- | ----------------------------------------- |
| GET    | /fast | Instant         | Raw framework + transport overhead        |
| GET    | /slow | 200 ms delay    | Async I/O wait / DB round-trip simulation |
| POST   | /echo | Body reflection | Payload serialisation overhead            |
| GET    | /cpu  | Compute loop    | CPU-bound business logic simulation       |

---

## curl Examples

### `/fast` — overhead baseline

```bash
curl http://localhost:8080/fast
```

```json
{"status":"ok","endpoint":"fast","description":"Instant response — measures raw tool and transport overhead"}
```

### `/slow` — simulated DB call (default 200 ms)

```bash
curl http://localhost:8080/slow
# Custom delay:
curl "http://localhost:8080/slow?ms=500"
```

```json
{"status":"ok","endpoint":"slow","delayMs":200,"description":"Simulated DB call — measures latency tolerance under I/O wait"}
```

### `/echo` — POST body reflection

```bash
curl -X POST http://localhost:8080/echo \
     -H "Content-Type: text/plain" \
     -d '{"hello":"world"}'
```

```json
{"status":"ok","endpoint":"echo","byteCount":17,"body":"{\"hello\":\"world\"}","description":"POST body reflection — measures payload serialisation overhead"}
```

### `/cpu` — compute-bound work

```bash
curl http://localhost:8080/cpu
# Custom intensity (default 500 000, max 50 000 000):
curl "http://localhost:8080/cpu?n=2000000"
```

```json
{"status":"ok","endpoint":"cpu","iterations":500000,"elapsedMs":8,"checksum":3.333332e8,"description":"Compute-bound loop — simulates CPU-intensive business logic"}
```

---

## Load Testing with `hey`

```bash
# Install hey: brew install hey  (macOS) | go install github.com/rakyll/hey@latest
hey -n 10000 -c 100 http://localhost:8080/fast
hey -n 1000  -c 50  http://localhost:8080/slow
hey -n 5000  -c 100 -m POST -d '{"load":"test"}' -T application/json http://localhost:8080/echo
hey -n 500   -c 20  http://localhost:8080/cpu
```

Or with `wrk`:

```bash
wrk -t4 -c100 -d30s http://localhost:8080/fast
wrk -t4 -c50  -d30s http://localhost:8080/slow
```

---

## Docker

### Build the image

```bash
docker build -t ktor-benchmark .
```

### Run the container

```bash
docker run --rm -p 8080:8080 ktor-benchmark
```

### With resource constraints (realistic benchmark isolation)

```bash
docker run --rm -p 8080:8080 \
  --cpus="2" \
  --memory="512m" \
  ktor-benchmark
```

---

## Project Structure

```
ktor-benchmark/
├── src/main/kotlin/com/benchmark/
│   ├── Application.kt   # Entry point — embeddedServer setup
│   ├── Plugins.kt       # ContentNegotiation + CallLogging
│   └── Routing.kt       # All 4 endpoint handlers
├── src/main/resources/
│   └── logback.xml      # Console logging config
├── gradle/
│   ├── libs.versions.toml   # Version catalog
│   └── wrapper/             # Gradle wrapper (no install needed)
├── build.gradle.kts
├── settings.gradle.kts
├── Dockerfile
└── README.md
```

## Tuning


| Query Param | Endpoint | Default | Range         | Effect                           |
| ----------- | -------- | ------- | ------------- | -------------------------------- |
| `?ms=`      | /slow    | 200     | 0–10 000     | Artificial delay in milliseconds |
| `?n=`       | /cpu     | 500 000 | 1–50 000 000 | Number of sqrt iterations        |
| Body size   | /echo    | —      | ≤ 1 MB       | Payload capped to prevent OOM    |
