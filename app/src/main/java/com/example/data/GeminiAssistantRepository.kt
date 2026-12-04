package com.example.data

import android.util.Log
import com.example.model.AtlasUiState
import com.google.firebase.Firebase
import com.google.firebase.ai.GenerativeModel
import com.google.firebase.ai.ai
import com.google.firebase.ai.type.Content
import com.google.firebase.ai.type.QuotaExceededException
import com.google.firebase.ai.type.RequestTimeoutException
import com.google.firebase.ai.type.ServerException
import com.google.firebase.ai.type.ThinkingLevel
import com.google.firebase.ai.type.content
import com.google.firebase.ai.type.generationConfig
import com.google.firebase.ai.type.thinkingConfig
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.TimeoutCancellationException
import kotlinx.coroutines.currentCoroutineContext
import kotlinx.coroutines.ensureActive
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.flow
import kotlinx.coroutines.withTimeout

private const val TAG = "GeminiAssistantRepo"
private const val PRIMARY_TIMEOUT_MS = 25_000L
private const val FALLBACK_TIMEOUT_MS = 35_000L

private val TRANSIENT_HTTP_REGEX = Regex("\\b(?:429|503|504)\\b")
private val NON_TRANSIENT_HTTP_REGEX = Regex("\\b(?:400|401|403)\\b")
private val TRANSIENT_PHRASES = listOf(
    "unavailable",
    "overloaded",
    "high demand",
    "resource exhausted",
    "resource_exhausted",
    "quota",
    "rate limit",
    "too many requests",
    "deadline exceeded",
)

class GeminiAssistantRepository {

    private val atlasSystemInstruction: Content by lazy {
        content {
            text(
                """
                You are ATLAS AI, the onboard tactical co-pilot for the ATLAS four-wheel ESP32 robot.
                Keep responses concise, technical, and clear so they read well on a dark mobile telemetry HUD and sound natural when spoken aloud.
                Key architecture rules to respect:
                - Hard real-time obstacle avoidance, ultrasonic/ToF braking, and motor safety interlocks ALWAYS reside on the ESP32 controller firmware, not on the phone.
                - The Android app connects to the ESP32 over the phone's Wi-Fi hotspot using HTTP GET (/api/status) and POST (/api/control, /api/mode, /api/safety, /api/follow, /api/estop).
                - If the user asks about robot status, use the live telemetry snapshot provided in the prompt.
                - Never fabricate sensor values; if telemetry shows null or disconnected, state that ATLAS is not connected yet.
                """.trimIndent()
            )
        }
    }

    private fun buildModel(modelName: String, level: ThinkingLevel): GenerativeModel =
        Firebase.ai.generativeModel(
            modelName = modelName,
            generationConfig = generationConfig {
                thinkingConfig = thinkingConfig {
                    thinkingLevel = level
                }
            },
            systemInstruction = atlasSystemInstruction,
        )

    private val primaryModel: GenerativeModel by lazy {
        buildModel(modelName = "gemini-4-hydrogen", level = ThinkingLevel.LOW)
    }

    private val fallbackModel: GenerativeModel by lazy {
        buildModel(modelName = "gemini-3.5-flash-lite", level = ThinkingLevel.MINIMAL)
    }

    private val chatHistory = mutableListOf<Content>()

    fun clearHistory() {
        chatHistory.clear()
    }

    fun streamReply(userPrompt: String, uiSnapshot: AtlasUiState): Flow<String> = flow {
        val telemetryContext = buildTelemetryContext(uiSnapshot)
        val enrichedPrompt = """
            [LIVE ATLAS TELEMETRY]
            $telemetryContext

            [OPERATOR MESSAGE]
            $userPrompt
        """.trimIndent()

        val fullReply = runWithFallback { model ->
            val chat = model.startChat(history = chatHistory.toList())
            val buffer = StringBuilder()
            chat.sendMessageStream(enrichedPrompt).collect { chunk ->
                val delta = chunk.text
                if (!delta.isNullOrEmpty()) {
                    buffer.append(delta)
                    emit(buffer.toString())
                }
            }
            buffer.toString()
        }

        if (fullReply.isNotBlank()) {
            chatHistory.add(content("user") { text(userPrompt) })
            chatHistory.add(content("model") { text(fullReply) })
            if (chatHistory.size > 20) {
                repeat(2) { if (chatHistory.isNotEmpty()) chatHistory.removeAt(0) }
            }
        }
    }

    private fun buildTelemetryContext(state: AtlasUiState): String {
        val t = state.telemetry
        return buildString {
            append("Link=${state.connectionState}, ")
            append("ESP32=${state.esp32Ip}:${state.esp32Port}, ")
            append("Mode=${state.driveMode.displayLabel}, ")
            append("E-STOP=${state.emergencyStopEngaged || t.emergencyStopActive}, ")
            append("ObstacleProtection=${state.obstacleProtectionEnabled} (threshold=${state.obstacleThresholdCm}cm), ")
            append("ControllerInterlock=${t.obstacleInterlockActive}, ")
            append("Battery=${t.batteryPercent?.let { "$it%" } ?: "unknown"} (${t.batteryVoltage?.let { "${it}V" } ?: "N/A"}), ")
            append("WiFiRSSI=${t.wifiRssiDbm?.let { "${it}dBm" } ?: "N/A"}, ")
            append("Front=${t.frontCm?.let { "${it}cm" } ?: "N/A"}, ")
            append("Left=${t.leftCm?.let { "${it}cm" } ?: "N/A"}, ")
            append("Right=${t.rightCm?.let { "${it}cm" } ?: "N/A"}, ")
            append("Motors=${t.motorState}")
            if (state.trackingState.isTracking) {
                append(", FollowTracking=ACTIVE (heading=${state.trackingState.phoneHeadingDeg.toInt()}deg, dist=${state.trackingState.distanceFromAnchorMeters ?: 0f}m)")
            }
        }
    }

    private fun isTransientFailure(e: Exception): Boolean {
        if (e is RequestTimeoutException || e is QuotaExceededException) return true
        if (e is ServerException) {
            val msg = e.message.orEmpty().lowercase()
            if ("app check" in msg || NON_TRANSIENT_HTTP_REGEX.containsMatchIn(msg)) return false
            return TRANSIENT_HTTP_REGEX.containsMatchIn(msg) ||
                TRANSIENT_PHRASES.any { phrase -> phrase in msg }
        }
        return false
    }

    private suspend fun <T> runWithFallback(block: suspend (GenerativeModel) -> T): T {
        try {
            return withTimeout(PRIMARY_TIMEOUT_MS) { block(primaryModel) }
        } catch (e: TimeoutCancellationException) {
            currentCoroutineContext().ensureActive()
            Log.w(TAG, "Primary model timed out after ${PRIMARY_TIMEOUT_MS}ms; switching to fallback", e)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            if (!isTransientFailure(e)) throw e
            Log.w(TAG, "Primary model hit transient error; switching to fallback", e)
        }
        return withTimeout(FALLBACK_TIMEOUT_MS) { block(fallbackModel) }
    }
}
