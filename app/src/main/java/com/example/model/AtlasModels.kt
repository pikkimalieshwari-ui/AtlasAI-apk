package com.example.model

enum class AtlasTab(val label: String) {
    DRIVE("Drive"),
    FOLLOW("Follow"),
    GEMINI("Gemini AI"),
    LINK("Link"),
}

enum class DriveMode(val apiValue: String, val displayLabel: String) {
    MANUAL("manual", "MANUAL"),
    AUTO("auto", "AUTO"),
    FOLLOW("follow", "FOLLOW ME"),
    ESTOP("estop", "E-STOP"),
}

enum class ManualCommand(val apiValue: String, val displayLabel: String) {
    FORWARD("forward", "FWD"),
    BACKWARD("backward", "REV"),
    LEFT("left", "LEFT"),
    RIGHT("right", "RIGHT"),
    STOP("stop", "STOP"),
}

enum class ConnectionState {
    DISCONNECTED,
    CONNECTING,
    CONNECTED,
    ERROR,
}

enum class SensorZoneStatus {
    UNKNOWN,
    CLEAR,
    CAUTION,
    CRITICAL,
}

data class RobotTelemetry(
    val batteryPercent: Int? = null,
    val batteryVoltage: Float? = null,
    val wifiRssiDbm: Int? = null,
    val pingMs: Long? = null,
    val frontCm: Int? = null,
    val leftCm: Int? = null,
    val rightCm: Int? = null,
    val obstacleProtectionEnabled: Boolean = true,
    val obstacleInterlockActive: Boolean = false,
    val blockedDirection: String? = null,
    val motorState: String = "IDLE",
    val controllerMode: String = "manual",
    val emergencyStopActive: Boolean = false,
    val firmwareVersion: String? = null,
    val lastUpdatedEpochMs: Long? = null,
) {
    fun zoneStatus(distanceCm: Int?, thresholdCm: Int): SensorZoneStatus {
        if (distanceCm == null || distanceCm < 0) return SensorZoneStatus.UNKNOWN
        return when {
            distanceCm <= thresholdCm -> SensorZoneStatus.CRITICAL
            distanceCm <= thresholdCm + 20 -> SensorZoneStatus.CAUTION
            else -> SensorZoneStatus.CLEAR
        }
    }
}

data class HotspotDiagnostic(
    val phoneIpAddress: String? = null,
    val interfaceName: String? = null,
    val subnetPrefix: String? = null,
    val isHotspotLikelyActive: Boolean = false,
    val wifiConnected: Boolean = false,
    val activeTransportLabel: String = "Checking network…",
)

data class PhoneTrackingState(
    val isTracking: Boolean = false,
    val hasLocationPermission: Boolean = false,
    val latitude: Double? = null,
    val longitude: Double? = null,
    val anchorLatitude: Double? = null,
    val anchorLongitude: Double? = null,
    val distanceFromAnchorMeters: Float? = null,
    val bearingToPhoneDeg: Float? = null,
    val phoneHeadingDeg: Float = 0f,
    val gpsAccuracyMeters: Float? = null,
    val speedMps: Float? = null,
    val lastPacketSentMs: Long? = null,
    val statusMessage: String = "Ready to lock phone GPS & compass",
)

data class HttpLogEntry(
    val id: Long,
    val timestampMs: Long,
    val method: String,
    val endpoint: String,
    val requestBody: String?,
    val statusCode: Int?,
    val responseSummary: String,
    val latencyMs: Long,
    val isError: Boolean,
)

data class ChatMessage(
    val id: String,
    val isUser: Boolean,
    val text: String,
    val isVoiceInput: Boolean = false,
    val timestampMs: Long = System.currentTimeMillis(),
)

sealed interface AiAssistantState {
    data object Idle : AiAssistantState
    data class Listening(val partialTranscript: String) : AiAssistantState
    data object Thinking : AiAssistantState
    data class Streaming(val partialResponse: String) : AiAssistantState
    data class Error(val message: String) : AiAssistantState
}

data class AtlasUiState(
    val selectedTab: AtlasTab = AtlasTab.DRIVE,
    val esp32Ip: String = "192.168.43.100",
    val esp32Port: Int = 80,
    val connectionState: ConnectionState = ConnectionState.DISCONNECTED,
    val connectionMessage: String = "Enter ESP32 IP on your phone hotspot and tap Connect",
    val driveMode: DriveMode = DriveMode.MANUAL,
    val activeCommand: ManualCommand = ManualCommand.STOP,
    val speedPercent: Int = 75,
    val obstacleProtectionEnabled: Boolean = true,
    val obstacleThresholdCm: Int = 25,
    val emergencyStopEngaged: Boolean = false,
    val telemetry: RobotTelemetry = RobotTelemetry(),
    val hotspotDiagnostic: HotspotDiagnostic = HotspotDiagnostic(),
    val isScanningSubnet: Boolean = false,
    val discoveredHosts: List<String> = emptyList(),
    val trackingState: PhoneTrackingState = PhoneTrackingState(),
    val httpLogs: List<HttpLogEntry> = emptyList(),
    val chatMessages: List<ChatMessage> = emptyList(),
    val aiState: AiAssistantState = AiAssistantState.Idle,
    val ttsEnabled: Boolean = false,
    val voiceInputAvailable: Boolean = true,
)
