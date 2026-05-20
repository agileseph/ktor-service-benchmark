package com.benchmark

import io.ktor.http.*
import io.ktor.server.application.*
import io.ktor.server.request.*
import io.ktor.server.response.*
import io.ktor.server.routing.*
import kotlinx.coroutines.delay
import kotlinx.serialization.Serializable
import kotlin.math.sqrt
import kotlin.system.measureTimeMillis

@Serializable
data class FastResponse(
    val status: String = "ok",
    val endpoint: String = "fast",
    val description: String = "Instant response — measures raw tool and transport overhead"
)

@Serializable
data class SlowResponse(
    val status: String = "ok",
    val endpoint: String = "slow",
    val delayMs: Long,
    val description: String = "Simulated DB call — measures latency tolerance under I/O wait"
)

@Serializable
data class EchoResponse(
    val status: String = "ok",
    val endpoint: String = "echo",
    val byteCount: Int,
    val body: String,
    val description: String = "POST body reflection — measures payload serialisation overhead"
)

@Serializable
data class CpuResponse(
    val status: String = "ok",
    val endpoint: String = "cpu",
    val iterations: Int,
    val elapsedMs: Long,
    val checksum: Double,
    val description: String = "Compute-bound loop — simulates CPU-intensive business logic"
)

@Serializable
data class ErrorResponse(val status: String = "error", val message: String)

fun Application.configureRouting() {
    routing {
        // ── Health ────────────────────────────────────────────────────────────
        get("/") {
            call.respondText(
                """
                Ktor Benchmark Service  •  localhost:8080
                ─────────────────────────────────────────
                GET  /fast        Instant response (overhead baseline)
                GET  /slow        200 ms delay  (I/O / DB simulation)
                POST /echo        Reflect request body (payload handling)
                GET  /cpu         Compute-bound work (business logic sim)
                """.trimIndent(),
                ContentType.Text.Plain
            )
        }

        // ── /fast ─────────────────────────────────────────────────────────────
        // Baseline: no work, no allocation beyond the response object.
        // Ideal for measuring pure framework + transport overhead.
        get("/fast") {
            call.respond(FastResponse())
        }

        // ── /slow ─────────────────────────────────────────────────────────────
        // Coroutine-based, non-blocking 200 ms delay.
        // Simulates a single async DB round-trip; thread is released during wait.
        get("/slow") {
            val delayMs = call.request.queryParameters["ms"]?.toLongOrNull()
                ?.coerceIn(0L, 10_000L) ?: 200L
            delay(delayMs)
            call.respond(SlowResponse(delayMs = delayMs))
        }

        // ── /echo ─────────────────────────────────────────────────────────────
        // Reads the entire POST body and reflects it back.
        // Cap at 1 MB to prevent runaway allocations.
        post("/echo") {
            val contentLength = call.request.contentLength() ?: 0L
            if (contentLength > 1_048_576L) {
                call.respond(
                    HttpStatusCode.PayloadTooLarge,
                    ErrorResponse(message = "Body exceeds 1 MB limit (got $contentLength bytes)")
                )
                return@post
            }
            val body = call.receiveText()
            call.respond(
                EchoResponse(
                    byteCount = body.encodeToByteArray().size,
                    body = body
                )
            )
        }

        // ── /cpu ──────────────────────────────────────────────────────────────
        // Pure compute: iterates n times computing sqrt sums.
        // Default 500 000 iterations ≈ 5–20 ms on modern hardware.
        // ?n= query param lets the caller tune intensity without restart.
        get("/cpu") {
            val n = call.request.queryParameters["n"]?.toIntOrNull()
                ?.coerceIn(1, 50_000_000) ?: 500_000
            var checksum = 0.0
            val elapsed = measureTimeMillis {
                for (i in 1..n) {
                    checksum += sqrt(i.toDouble())
                }
            }
            call.respond(
                CpuResponse(
                    iterations = n,
                    elapsedMs = elapsed,
                    checksum = checksum
                )
            )
        }
    }
}
