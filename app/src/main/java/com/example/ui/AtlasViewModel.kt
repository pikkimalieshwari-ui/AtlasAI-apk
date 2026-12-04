package com.example.ui

import android.app.Application
import android.util.Log
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.viewModelScope
import com.example.data.AtlasPreferences
import com.example.data.Esp32Client
import com.example.data.GeminiAssistantRepository
import com.example.data.PhoneTrackingManager
import com.example.data.VoiceRecognitionManager
import com.example.model.AiAssistantState
import com.example.model.AtlasTab
import com.example.model.AtlasUiState
import com.example.model.ChatMessage
import com.example.model.ConnectionState
import com.example.model.DriveMode
import com.example.model.ManualCommand
import com.example.model.RobotTelemetry
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.Job
import kotlinx.coroutines.TimeoutCancellationException
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.isActive
import kotlinx.coroutines.launch
import java.util.UUID

private const val TAG = "AtlasViewModel"

class AtlasViewModel(application: Application) : AndroidViewModel(application) {

    private val preferences = AtlasPreferences(application)
    private val esp32Client = Esp32Client(application)
    private val trackingManager = PhoneTrackingManager(application)
    private val voiceManager = VoiceRecognitionManager(application)
    private val geminiRepo = GeminiAssistantRepository()

    private val _uiState = MutableStateFlow(
        AtlasUiState(voiceInputAvailable = voiceManager.isAvailable())
    )
    val uiState: StateFlow<AtlasUiState> = _uiState.asStateFlow()

    private var telemetryPollingJob: Job? = null
    private var followStreamingJob: Job? = null
    private var activeGeminiJob: Job? = null

    init {
        voiceManager.initTts()
        observeSettings()
        observeHttpLogs()
        observeTracking()
        refreshHotspotDiagnostics()
    }

    private fun observeSettings() {
        viewModelScope.launch {
            val saved = preferences.settings.first()
            _uiState.update {
                it.copy(
                    esp32Ip = saved.esp32Ip,
                    esp32Port = saved.esp32Port,
                    obstacleProtectionEnabled = saved.obstacleProtectionEnabled,
                    obstacleThresholdCm = saved.obstacleThresholdCm,
                    speedPercent = saved.speedPercent,
                    ttsEnabled = saved.ttsEnabled,
                )
            }
        }
    }

    private fun observeHttpLogs() {
        viewModelScope.launch {
            esp32Client.httpLogs.collect { logs ->
                _uiState.update { it.copy(httpLogs = logs) }
            }
        }
    }

    private fun observeTracking() {
        viewModelScope.launch {
            trackingManager.trackingState.collect { tracking ->
                _uiState.update { it.copy(trackingState = tracking) }
            }
        }
    }

    fun selectTab(tab: AtlasTab) {
        _uiState.update { it.copy(selectedTab = tab) }
        if (tab == AtlasTab.LINK) {
            refreshHotspotDiagnostics()
        }
    }

    fun updateEsp32Ip(ip: String) {
        _uiState.update { it.copy(esp32Ip = ip) }
    }

    fun updateEsp32Port(portText: String) {
        val parsed = portText.filter { it.isDigit() }.toIntOrNull()?.coerceIn(1, 65535) ?: 80
        _uiState.update { it.copy(esp32Port = parsed) }
    }

    fun refreshHotspotDiagnostics() {
        val diag = esp32Client.inspectHotspotNetwork()
        _uiState.update { it.copy(hotspotDiagnostic = diag) }
    }

    fun scanHotspotSubnet() {
        val state = _uiState.value
        if (state.isScanningSubnet) return
        viewModelScope.launch {
            refreshHotspotDiagnostics()
            val subnet = _uiState.value.hotspotDiagnostic.subnetPrefix
            _uiState.update {
                it.copy(
                    isScanningSubnet = true,
                    discoveredHosts = emptyList(),
                    connectionMessage = "Scanning ${subnet ?: "192.168.43"}.* for ESP32 /api/status…"
                )
            }
            val found = esp32Client.scanHotspotSubnet(state.esp32Port, subnet)
            _uiState.update {
                it.copy(
                    isScanningSubnet = false,
                    discoveredHosts = found,
                    connectionMessage = if (found.isNotEmpty()) {
                        "Found ${found.size} ESP32 node(s) on hotspot"
                    } else {
                        "No ESP32 responded to /api/status on ${subnet ?: "192.168.43"}.*"
                    }
                )
            }
        }
    }

    fun connectToEsp32() {
        val current = _uiState.value
        val ip = current.esp32Ip.trim()
        val port = current.esp32Port

        if (!esp32Client.isValidIpOrHost(ip)) {
            _uiState.update {
                it.copy(
                    connectionState = ConnectionState.ERROR,
                    connectionMessage = "Enter a valid IPv4 address (e.g. 192.168.43.100)"
                )
            }
            return
        }

        viewModelScope.launch {
            preferences.saveEndpoint(ip, port)
            _uiState.update {
                it.copy(
                    esp32Ip = ip,
                    connectionState = ConnectionState.CONNECTING,
                    connectionMessage = "Querying GET http://$ip:$port/api/status…"
                )
            }
            val result = esp32Client.fetchStatus(ip, port)
            result.fold(
                onSuccess = { telemetry ->
                    _uiState.update {
                        it.copy(
                            connectionState = ConnectionState.CONNECTED,
                            connectionMessage = "Connected to ATLAS ($ip:$port)",
                            telemetry = telemetry,
                            emergencyStopEngaged = telemetry.emergencyStopActive,
                        )
                    }
                    startTelemetryPolling()
                },
                onFailure = { error ->
                    stopTelemetryPolling()
                    _uiState.update {
                        it.copy(
                            connectionState = ConnectionState.ERROR,
                            connectionMessage = "Connection failed: ${error.localizedMessage ?: "Unreachable"}"
                        )
                    }
                }
            )
        }
    }

    fun disconnectEsp32() {
        stopTelemetryPolling()
        stopFollowMode()
        _uiState.update {
            it.copy(
                connectionState = ConnectionState.DISCONNECTED,
                connectionMessage = "Disconnected from ESP32",
                activeCommand = ManualCommand.STOP,
            )
        }
    }

    private fun startTelemetryPolling() {
        telemetryPollingJob?.cancel()
        telemetryPollingJob = viewModelScope.launch {
            while (isActive) {
                delay(550L)
                val snap = _uiState.value
                if (snap.connectionState != ConnectionState.CONNECTED) break
                esp32Client.fetchStatus(snap.esp32Ip, snap.esp32Port).fold(
                    onSuccess = { telemetry ->
                        _uiState.update { state ->
                            state.copy(
                                telemetry = telemetry,
                                emergencyStopEngaged = state.emergencyStopEngaged || telemetry.emergencyStopActive,
                            )
                        }
                    },
                    onFailure = { error ->
                        Log.w(TAG, "Telemetry poll failed", error)
                    }
                )
            }
        }
    }

    private fun stopTelemetryPolling() {
        telemetryPollingJob?.cancel()
        telemetryPollingJob = null
    }

    fun setDriveMode(mode: DriveMode) {
        val current = _uiState.value
        if (current.emergencyStopEngaged && mode != DriveMode.ESTOP) {
            _uiState.update {
                it.copy(connectionMessage = "Reset E-STOP before switching to ${mode.displayLabel}")
            }
            return
        }

        if (mode != DriveMode.FOLLOW) {
            stopFollowStreamingLoop()
            if (current.trackingState.isTracking) {
                trackingManager.stopTracking()
            }
        }

        _uiState.update {
            it.copy(
                driveMode = mode,
                activeCommand = if (mode == DriveMode.MANUAL) it.activeCommand else ManualCommand.STOP
            )
        }

        if (current.connectionState == ConnectionState.CONNECTED) {
            viewModelScope.launch {
                esp32Client.sendMode(
                    ip = current.esp32Ip,
                    port = current.esp32Port,
                    mode = mode,
                    obstacleProtection = current.obstacleProtectionEnabled,
                    thresholdCm = current.obstacleThresholdCm,
                ).onSuccess { maybeTelemetry ->
                    maybeTelemetry?.let { t -> _uiState.update { it.copy(telemetry = t) } }
                }
            }
        }
    }

    fun sendManualCommand(command: ManualCommand) {
        val current = _uiState.value
        if (current.emergencyStopEngaged && command != ManualCommand.STOP) {
            _uiState.update {
                it.copy(connectionMessage = "Motion blocked: E-STOP is engaged")
            }
            return
        }
        if (current.driveMode != DriveMode.MANUAL && command != ManualCommand.STOP) {
            setDriveMode(DriveMode.MANUAL)
        }

        _uiState.update { it.copy(activeCommand = command) }

        if (current.connectionState != ConnectionState.CONNECTED) {
            _uiState.update {
                it.copy(connectionMessage = "Connect to ESP32 IP to transmit ${command.displayLabel}")
            }
            return
        }

        viewModelScope.launch {
            esp32Client.sendManualControl(
                ip = current.esp32Ip,
                port = current.esp32Port,
                command = command,
                speedPercent = current.speedPercent,
                obstacleProtection = current.obstacleProtectionEnabled,
                thresholdCm = current.obstacleThresholdCm,
            ).fold(
                onSuccess = { maybeTelemetry ->
                    maybeTelemetry?.let { t -> _uiState.update { it.copy(telemetry = t) } }
                },
                onFailure = { error ->
                    _uiState.update {
                        it.copy(connectionMessage = "Command failed: ${error.localizedMessage}")
                    }
                }
            )
        }
    }

    fun updateSpeed(speedPercent: Int) {
        val clamped = speedPercent.coerceIn(25, 100)
        _uiState.update { it.copy(speedPercent = clamped) }
        viewModelScope.launch { preferences.saveSpeed(clamped) }
    }

    fun updateObstacleProtection(enabled: Boolean, thresholdCm: Int = _uiState.value.obstacleThresholdCm) {
        val clampedThreshold = thresholdCm.coerceIn(10, 80)
        _uiState.update {
            it.copy(
                obstacleProtectionEnabled = enabled,
                obstacleThresholdCm = clampedThreshold,
            )
        }
        viewModelScope.launch {
            preferences.saveSafety(enabled, clampedThreshold)
            val snap = _uiState.value
            if (snap.connectionState == ConnectionState.CONNECTED) {
                esp32Client.sendSafetyConfig(
                    ip = snap.esp32Ip,
                    port = snap.esp32Port,
                    obstacleProtection = enabled,
                    thresholdCm = clampedThreshold,
                ).onSuccess { maybeTelemetry ->
                    maybeTelemetry?.let { t -> _uiState.update { it.copy(telemetry = t) } }
                }
            }
        }
    }

    fun engageEmergencyStop() {
        stopFollowStreamingLoop()
        trackingManager.stopTracking()
        _uiState.update {
            it.copy(
                emergencyStopEngaged = true,
                driveMode = DriveMode.ESTOP,
                activeCommand = ManualCommand.STOP,
                telemetry = it.telemetry.copy(emergencyStopActive = true, motorState = "E-STOP"),
                connectionMessage = "EMERGENCY STOP ENGAGED",
            )
        }

        val snap = _uiState.value
        if (snap.connectionState == ConnectionState.CONNECTED) {
            viewModelScope.launch {
                esp32Client.sendEmergencyStop(snap.esp32Ip, snap.esp32Port)
                    .onSuccess { maybeTelemetry ->
                        maybeTelemetry?.let { t ->
                            _uiState.update { it.copy(telemetry = t.copy(emergencyStopActive = true)) }
                        }
                    }
            }
        }
    }

    fun resetEmergencyStop() {
        val snap = _uiState.value
        _uiState.update {
            it.copy(
                emergencyStopEngaged = false,
                driveMode = DriveMode.MANUAL,
                activeCommand = ManualCommand.STOP,
                telemetry = it.telemetry.copy(emergencyStopActive = false),
                connectionMessage = "E-STOP cleared — Manual standby",
            )
        }
        if (snap.connectionState == ConnectionState.CONNECTED) {
            viewModelScope.launch {
                esp32Client.resetEmergencyStop(
                    ip = snap.esp32Ip,
                    port = snap.esp32Port,
                    obstacleProtection = snap.obstacleProtectionEnabled,
                    thresholdCm = snap.obstacleThresholdCm,
                )
            }
        }
    }

    fun updateLocationPermission(granted: Boolean) {
        trackingManager.updatePermission(granted)
    }

    fun startFollowMode() {
        val current = _uiState.value
        if (current.emergencyStopEngaged) {
            _uiState.update { it.copy(connectionMessage = "Reset E-STOP before starting Follow Mode") }
            return
        }
        if (!current.trackingState.hasLocationPermission) {
            return
        }
        _uiState.update { it.copy(driveMode = DriveMode.FOLLOW, activeCommand = ManualCommand.STOP) }
        trackingManager.startTracking()

        if (current.connectionState == ConnectionState.CONNECTED) {
            viewModelScope.launch {
                esp32Client.sendMode(
                    ip = current.esp32Ip,
                    port = current.esp32Port,
                    mode = DriveMode.FOLLOW,
                    obstacleProtection = current.obstacleProtectionEnabled,
                    thresholdCm = current.obstacleThresholdCm,
                )
            }
        }
        startFollowStreamingLoop()
    }

    fun stopFollowMode() {
        stopFollowStreamingLoop()
        trackingManager.stopTracking()
        val current = _uiState.value
        if (current.driveMode == DriveMode.FOLLOW) {
            _uiState.update { it.copy(driveMode = DriveMode.MANUAL, activeCommand = ManualCommand.STOP) }
        }
        if (current.connectionState == ConnectionState.CONNECTED) {
            viewModelScope.launch {
                esp32Client.sendFollowVector(
                    ip = current.esp32Ip,
                    port = current.esp32Port,
                    followActive = false,
                    bearingToPhoneDeg = current.trackingState.bearingToPhoneDeg,
                    phoneHeadingDeg = current.trackingState.phoneHeadingDeg,
                    distanceMeters = current.trackingState.distanceFromAnchorMeters,
                    latitude = current.trackingState.latitude,
                    longitude = current.trackingState.longitude,
                    accuracyMeters = current.trackingState.gpsAccuracyMeters,
                    obstacleProtection = current.obstacleProtectionEnabled,
                    thresholdCm = current.obstacleThresholdCm,
                )
            }
        }
    }

    fun resetFollowAnchor() {
        trackingManager.resetAnchorToCurrent()
    }

    private fun startFollowStreamingLoop() {
        followStreamingJob?.cancel()
        followStreamingJob = viewModelScope.launch {
            while (isActive) {
                delay(750L)
                val snap = _uiState.value
                if (!snap.trackingState.isTracking || snap.emergencyStopEngaged) break
                if (snap.connectionState == ConnectionState.CONNECTED) {
                    esp32Client.sendFollowVector(
                        ip = snap.esp32Ip,
                        port = snap.esp32Port,
                        followActive = true,
                        bearingToPhoneDeg = snap.trackingState.bearingToPhoneDeg,
                        phoneHeadingDeg = snap.trackingState.phoneHeadingDeg,
                        distanceMeters = snap.trackingState.distanceFromAnchorMeters,
                        latitude = snap.trackingState.latitude,
                        longitude = snap.trackingState.longitude,
                        accuracyMeters = snap.trackingState.gpsAccuracyMeters,
                        obstacleProtection = snap.obstacleProtectionEnabled,
                        thresholdCm = snap.obstacleThresholdCm,
                    ).onSuccess { maybeTelemetry ->
                        trackingManager.markPacketSent(System.currentTimeMillis())
                        maybeTelemetry?.let { t -> _uiState.update { it.copy(telemetry = t) } }
                    }
                }
            }
        }
    }

    private fun stopFollowStreamingLoop() {
        followStreamingJob?.cancel()
        followStreamingJob = null
    }

    fun toggleTts(enabled: Boolean) {
        _uiState.update { it.copy(ttsEnabled = enabled) }
        if (!enabled) voiceManager.stopSpeaking()
        viewModelScope.launch { preferences.saveTtsEnabled(enabled) }
    }

    fun speakMessage(text: String) {
        voiceManager.speak(text)
    }

    fun startVoiceListening() {
        _uiState.update { it.copy(aiState = AiAssistantState.Listening("")) }
        voiceManager.startListening(
            onPartial = { partial ->
                _uiState.update { it.copy(aiState = AiAssistantState.Listening(partial)) }
            },
            onFinal = { finalTranscript ->
                _uiState.update { it.copy(aiState = AiAssistantState.Idle) }
                sendGeminiMessage(finalTranscript, fromVoice = true)
            },
            onError = { errMsg ->
                _uiState.update { it.copy(aiState = AiAssistantState.Error(errMsg)) }
            }
        )
    }

    fun stopVoiceListening() {
        voiceManager.stopListening()
        if (_uiState.value.aiState is AiAssistantState.Listening) {
            _uiState.update { it.copy(aiState = AiAssistantState.Idle) }
        }
    }

    fun sendGeminiMessage(prompt: String, fromVoice: Boolean = false) {
        val cleanPrompt = prompt.trim()
        if (cleanPrompt.isEmpty()) return

        if (fromVoice && cleanPrompt.lowercase().contains("emergency stop")) {
            engageEmergencyStop()
        }

        val userMsg = ChatMessage(
            id = UUID.randomUUID().toString(),
            isUser = true,
            text = cleanPrompt,
            isVoiceInput = fromVoice,
        )
        _uiState.update {
            it.copy(
                chatMessages = it.chatMessages + userMsg,
                aiState = AiAssistantState.Thinking,
            )
        }

        activeGeminiJob?.cancel()
        val snapshot = _uiState.value
        activeGeminiJob = viewModelScope.launch {
            try {
                var finalText = ""
                geminiRepo.streamReply(cleanPrompt, snapshot).collect { partial ->
                    if (partial.isNotBlank()) {
                        finalText = partial
                        _uiState.update { it.copy(aiState = AiAssistantState.Streaming(partial)) }
                    }
                }
                if (finalText.isNotBlank()) {
                    val aiMsg = ChatMessage(
                        id = UUID.randomUUID().toString(),
                        isUser = false,
                        text = finalText,
                    )
                    _uiState.update {
                        it.copy(
                            chatMessages = it.chatMessages + aiMsg,
                            aiState = AiAssistantState.Idle,
                        )
                    }
                    if (_uiState.value.ttsEnabled) {
                        voiceManager.speak(finalText)
                    }
                } else {
                    _uiState.update {
                        it.copy(aiState = AiAssistantState.Error("Gemini returned an empty response."))
                    }
                }
            } catch (e: TimeoutCancellationException) {
                Log.e(TAG, "Gemini streaming timed out", e)
                _uiState.update {
                    it.copy(aiState = AiAssistantState.Error("Gemini request timed out. Check internet/cellular connection and retry."))
                }
            } catch (e: CancellationException) {
                throw e
            } catch (e: Exception) {
                Log.e(TAG, "Gemini streaming failed", e)
                _uiState.update {
                    it.copy(aiState = AiAssistantState.Error(e.localizedMessage ?: "Gemini request failed."))
                }
            }
        }
    }

    fun clearChat() {
        activeGeminiJob?.cancel()
        geminiRepo.clearHistory()
        voiceManager.stopSpeaking()
        _uiState.update {
            it.copy(chatMessages = emptyList(), aiState = AiAssistantState.Idle)
        }
    }

    fun clearHttpLogs() {
        esp32Client.clearLogs()
    }

    override fun onCleared() {
        super.onCleared()
        stopTelemetryPolling()
        stopFollowStreamingLoop()
        trackingManager.stopTracking()
        voiceManager.release()
    }
}
