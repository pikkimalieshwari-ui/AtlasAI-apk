package com.example.data

import android.content.Context
import android.net.ConnectivityManager
import android.net.NetworkCapabilities
import com.example.model.DriveMode
import com.example.model.HotspotDiagnostic
import com.example.model.HttpLogEntry
import com.example.model.ManualCommand
import com.example.model.RobotTelemetry
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.async
import kotlinx.coroutines.awaitAll
import kotlinx.coroutines.coroutineScope
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.sync.Semaphore
import kotlinx.coroutines.sync.withPermit
import kotlinx.coroutines.withContext
import okhttp3.MediaType.Companion.toMediaType
import okhttp3.OkHttpClient
import okhttp3.Request
import okhttp3.RequestBody.Companion.toRequestBody
import org.json.JSONObject
import java.net.Inet4Address
import java.net.NetworkInterface
import java.util.concurrent.TimeUnit
import java.util.concurrent.atomic.AtomicLong

class Esp32Client(private val context: Context) {

    private val jsonMediaType = "application/json; charset=utf-8".toMediaType()
    private val logIdCounter = AtomicLong(1L)

    private val _httpLogs = MutableStateFlow<List<HttpLogEntry>>(emptyList())
    val httpLogs: StateFlow<List<HttpLogEntry>> = _httpLogs.asStateFlow()

    private val client = OkHttpClient.Builder()
        .connectTimeout(2500, TimeUnit.MILLISECONDS)
        .readTimeout(2500, TimeUnit.MILLISECONDS)
        .writeTimeout(2500, TimeUnit.MILLISECONDS)
        .retryOnConnectionFailure(false)
        .build()

    private val probeClient = OkHttpClient.Builder()
        .connectTimeout(380, TimeUnit.MILLISECONDS)
        .readTimeout(450, TimeUnit.MILLISECONDS)
        .writeTimeout(380, TimeUnit.MILLISECONDS)
        .retryOnConnectionFailure(false)
        .build()

    fun isValidIpOrHost(host: String): Boolean {
        val trimmed = host.trim()
        if (trimmed.isBlank()) return false
        val ipv4Regex = Regex(
            "^((25[0-5]|2[0-4]\\d|1\\d\\d|[1-9]?\\d)\\.){3}(25[0-5]|2[0-4]\\d|1\\d\\d|[1-9]?\\d)$"
        )
        if (trimmed.all { it.isDigit() || it == '.' }) {
            return ipv4Regex.matches(trimmed)
        }
        val hostnameRegex = Regex("^[a-zA-Z0-9][a-zA-Z0-9.-]{0,62}$")
        return hostnameRegex.matches(trimmed)
    }

    private fun baseUrl(ip: String, port: Int): String {
        val cleanIp = ip.trim().removePrefix("http://").removePrefix("https://").trimEnd('/')
        return if (port == 80) "http://$cleanIp" else "http://$cleanIp:$port"
    }

    suspend fun fetchStatus(ip: String, port: Int): Result<RobotTelemetry> =
        executeGet(ip, port, "/api/status") { body, latencyMs ->
            parseTelemetryJson(body, latencyMs)
        }

    suspend fun sendManualControl(
        ip: String,
        port: Int,
        command: ManualCommand,
        speedPercent: Int,
        obstacleProtection: Boolean,
        thresholdCm: Int,
    ): Result<RobotTelemetry?> {
        val payload = JSONObject().apply {
            put("mode", DriveMode.MANUAL.apiValue)
            put("command", command.apiValue)
            put("speed", speedPercent)
            put("obstacle_protection", obstacleProtection)
            put("threshold_cm", thresholdCm)
        }
        return executePost(ip, port, "/api/control", payload)
    }

    suspend fun sendMode(
        ip: String,
        port: Int,
        mode: DriveMode,
        obstacleProtection: Boolean,
        thresholdCm: Int,
    ): Result<RobotTelemetry?> {
        val payload = JSONObject().apply {
            put("mode", mode.apiValue)
            put("obstacle_protection", obstacleProtection)
            put("threshold_cm", thresholdCm)
        }
        return executePost(ip, port, "/api/mode", payload)
    }

    suspend fun sendSafetyConfig(
        ip: String,
        port: Int,
        obstacleProtection: Boolean,
        thresholdCm: Int,
    ): Result<RobotTelemetry?> {
        val payload = JSONObject().apply {
            put("obstacle_protection", obstacleProtection)
            put("threshold_cm", thresholdCm)
        }
        return executePost(ip, port, "/api/safety", payload)
    }

    suspend fun sendFollowVector(
        ip: String,
        port: Int,
        followActive: Boolean,
        bearingToPhoneDeg: Float?,
        phoneHeadingDeg: Float,
        distanceMeters: Float?,
        latitude: Double?,
        longitude: Double?,
        accuracyMeters: Float?,
        obstacleProtection: Boolean,
        thresholdCm: Int,
    ): Result<RobotTelemetry?> {
        val payload = JSONObject().apply {
            put("mode", DriveMode.FOLLOW.apiValue)
            put("follow_active", followActive)
            bearingToPhoneDeg?.let { put("target_bearing_deg", it.toDouble()) }
            put("phone_heading_deg", phoneHeadingDeg.toDouble())
            distanceMeters?.let { put("distance_m", it.toDouble()) }
            latitude?.let { put("lat", it) }
            longitude?.let { put("lon", it) }
            accuracyMeters?.let { put("accuracy_m", it.toDouble()) }
            put("obstacle_protection", obstacleProtection)
            put("threshold_cm", thresholdCm)
        }
        return executePost(ip, port, "/api/follow", payload)
    }

    suspend fun sendEmergencyStop(ip: String, port: Int): Result<RobotTelemetry?> {
        val payload = JSONObject().apply {
            put("emergency_stop", true)
            put("command", "stop")
            put("mode", "estop")
        }
        return executePost(ip, port, "/api/estop", payload)
    }

    suspend fun resetEmergencyStop(
        ip: String,
        port: Int,
        obstacleProtection: Boolean,
        thresholdCm: Int,
    ): Result<RobotTelemetry?> {
        val payload = JSONObject().apply {
            put("emergency_stop", false)
            put("mode", DriveMode.MANUAL.apiValue)
            put("command", "stop")
            put("obstacle_protection", obstacleProtection)
            put("threshold_cm", thresholdCm)
        }
        return executePost(ip, port, "/api/estop", payload)
    }

    suspend fun scanHotspotSubnet(port: Int, subnetPrefix: String?): List<String> =
        withContext(Dispatchers.IO) {
            val prefix = subnetPrefix ?: "192.168.43"
            val priorityHosts = listOf(
                "$prefix.100",
                "$prefix.101",
                "$prefix.50",
                "$prefix.2",
                "$prefix.10",
                "192.168.4.1",
            )
            val restHosts = (2..254).map { "$prefix.$it" }
            val candidates = (priorityHosts + restHosts).distinct()
            val semaphore = Semaphore(24)

            coroutineScope {
                candidates.map { host ->
                    async {
                        semaphore.withPermit {
                            val url = "${baseUrl(host, port)}/api/status"
                            val req = Request.Builder().url(url).get().build()
                            try {
                                probeClient.newCall(req).execute().use { resp ->
                                    if (resp.isSuccessful) host else null
                                }
                            } catch (_: Exception) {
                                null
                            }
                        }
                    }
                }.awaitAll().filterNotNull()
            }
        }

    fun inspectHotspotNetwork(): HotspotDiagnostic {
        val cm = context.getSystemService(Context.CONNECTIVITY_SERVICE) as ConnectivityManager
        val activeNetwork = cm.activeNetwork
        val caps = cm.getNetworkCapabilities(activeNetwork)
        val hasWifi = caps?.hasTransport(NetworkCapabilities.TRANSPORT_WIFI) == true
        val hasCellular = caps?.hasTransport(NetworkCapabilities.TRANSPORT_CELLULAR) == true

        val transportLabel = buildString {
            if (hasWifi) append("Wi-Fi")
            if (hasCellular) {
                if (isNotEmpty()) append(" + ")
                append("Cellular")
            }
            if (isEmpty()) append("Local / Offline")
        }

        val interfaces = runCatching { NetworkInterface.getNetworkInterfaces().toList() }.getOrNull().orEmpty()
        var bestHotspotIp: String? = null
        var bestHotspotIface: String? = null
        var fallbackLanIp: String? = null
        var fallbackIface: String? = null

        for (iface in interfaces) {
            if (!iface.isUp || iface.isLoopback) continue
            val name = iface.name.lowercase()
            val addrs = iface.inetAddresses.toList().filterIsInstance<Inet4Address>()
            for (addr in addrs) {
                val ip = addr.hostAddress ?: continue
                if (ip.startsWith("127.")) continue
                val isApInterface = name.contains("ap") ||
                    name.contains("softap") ||
                    name.contains("swlan") ||
                    name.contains("tether") ||
                    ip.startsWith("192.168.43.") ||
                    ip.startsWith("192.168.137.")
                if (isApInterface) {
                    bestHotspotIp = ip
                    bestHotspotIface = iface.name
                    break
                } else if (ip.startsWith("192.168.") || ip.startsWith("10.")) {
                    fallbackLanIp = ip
                    fallbackIface = iface.name
                }
            }
            if (bestHotspotIp != null) break
        }

        val chosenIp = bestHotspotIp ?: fallbackLanIp
        val chosenIface = bestHotspotIface ?: fallbackIface
        val subnet = chosenIp?.substringBeforeLast('.')

        return HotspotDiagnostic(
            phoneIpAddress = chosenIp,
            interfaceName = chosenIface,
            subnetPrefix = subnet,
            isHotspotLikelyActive = bestHotspotIp != null,
            wifiConnected = hasWifi,
            activeTransportLabel = transportLabel,
        )
    }

    private suspend fun <T> executeGet(
        ip: String,
        port: Int,
        endpoint: String,
        parser: (String, Long) -> T,
    ): Result<T> = withContext(Dispatchers.IO) {
        val url = "${baseUrl(ip, port)}$endpoint"
        val start = System.currentTimeMillis()
        val request = Request.Builder().url(url).get().build()
        try {
            client.newCall(request).execute().use { response ->
                val latency = System.currentTimeMillis() - start
                val body = response.body?.string().orEmpty()
                if (!response.isSuccessful) {
                    appendLog("GET", endpoint, null, response.code, body.ifBlank { response.message }, latency, true)
                    return@withContext Result.failure(IllegalStateException("HTTP ${response.code}: ${response.message}"))
                }
                val parsed = parser(body, latency)
                appendLog("GET", endpoint, null, response.code, body.take(180), latency, false)
                Result.success(parsed)
            }
        } catch (e: Exception) {
            val latency = System.currentTimeMillis() - start
            appendLog("GET", endpoint, null, null, e.localizedMessage ?: "Network error", latency, true)
            Result.failure(e)
        }
    }

    private suspend fun executePost(
        ip: String,
        port: Int,
        endpoint: String,
        payload: JSONObject,
    ): Result<RobotTelemetry?> = withContext(Dispatchers.IO) {
        val url = "${baseUrl(ip, port)}$endpoint"
        val payloadString = payload.toString()
        val start = System.currentTimeMillis()
        val request = Request.Builder()
            .url(url)
            .post(payloadString.toRequestBody(jsonMediaType))
            .build()
        try {
            client.newCall(request).execute().use { response ->
                val latency = System.currentTimeMillis() - start
                val body = response.body?.string().orEmpty()
                if (!response.isSuccessful) {
                    appendLog("POST", endpoint, payloadString, response.code, body.ifBlank { response.message }, latency, true)
                    return@withContext Result.failure(IllegalStateException("HTTP ${response.code}: ${response.message}"))
                }
                appendLog("POST", endpoint, payloadString, response.code, body.ifBlank { "OK" }.take(180), latency, false)
                val parsedTelemetry = runCatching {
                    if (body.trimStart().startsWith("{")) parseTelemetryJson(body, latency) else null
                }.getOrNull()
                Result.success(parsedTelemetry)
            }
        } catch (e: Exception) {
            val latency = System.currentTimeMillis() - start
            appendLog("POST", endpoint, payloadString, null, e.localizedMessage ?: "Network error", latency, true)
            Result.failure(e)
        }
    }

    private fun appendLog(
        method: String,
        endpoint: String,
        requestBody: String?,
        statusCode: Int?,
        responseSummary: String,
        latencyMs: Long,
        isError: Boolean,
    ) {
        val entry = HttpLogEntry(
            id = logIdCounter.getAndIncrement(),
            timestampMs = System.currentTimeMillis(),
            method = method,
            endpoint = endpoint,
            requestBody = requestBody,
            statusCode = statusCode,
            responseSummary = responseSummary,
            latencyMs = latencyMs,
            isError = isError,
        )
        _httpLogs.value = (listOf(entry) + _httpLogs.value).take(40)
    }

    fun clearLogs() {
        _httpLogs.value = emptyList()
    }

    private fun parseTelemetryJson(rawBody: String, latencyMs: Long): RobotTelemetry {
        val json = JSONObject(rawBody)
        val sensors = json.optJSONObject("sensors")

        val battery = when {
            json.has("battery_percent") -> json.optInt("battery_percent")
            json.has("battery") -> json.optInt("battery")
            json.has("batteryPercent") -> json.optInt("batteryPercent")
            else -> null
        }
        val voltage = when {
            json.has("battery_voltage") -> json.optDouble("battery_voltage").toFloat()
            json.has("voltage") -> json.optDouble("voltage").toFloat()
            else -> null
        }
        val rssi = when {
            json.has("wifi_rssi") -> json.optInt("wifi_rssi")
            json.has("rssi") -> json.optInt("rssi")
            else -> null
        }
        val front = when {
            sensors?.has("front_cm") == true -> sensors.optInt("front_cm")
            sensors?.has("front") == true -> sensors.optInt("front")
            json.has("front_cm") -> json.optInt("front_cm")
            json.has("front") -> json.optInt("front")
            else -> null
        }
        val left = when {
            sensors?.has("left_cm") == true -> sensors.optInt("left_cm")
            sensors?.has("left") == true -> sensors.optInt("left")
            json.has("left_cm") -> json.optInt("left_cm")
            json.has("left") -> json.optInt("left")
            else -> null
        }
        val right = when {
            sensors?.has("right_cm") == true -> sensors.optInt("right_cm")
            sensors?.has("right") == true -> sensors.optInt("right")
            json.has("right_cm") -> json.optInt("right_cm")
            json.has("right") -> json.optInt("right")
            else -> null
        }

        val obstacleProtection = json.optBoolean(
            "obstacle_protection",
            json.optBoolean("obstacleProtection", true)
        )
        val interlock = json.optBoolean(
            "obstacle_interlock",
            json.optBoolean("obstacle_lock", json.optBoolean("interlock", false))
        )
        val blockedDir = json.optString("blocked_direction", "").takeIf { it.isNotBlank() }
        val motorState = json.optString("motor_state", json.optString("command", "IDLE")).uppercase()
        val mode = json.optString("mode", "manual").lowercase()
        val estop = json.optBoolean("emergency_stop", json.optBoolean("estop", false))
        val firmware = json.optString("firmware", "").takeIf { it.isNotBlank() }

        return RobotTelemetry(
            batteryPercent = battery,
            batteryVoltage = voltage,
            wifiRssiDbm = rssi,
            pingMs = latencyMs,
            frontCm = front,
            leftCm = left,
            rightCm = right,
            obstacleProtectionEnabled = obstacleProtection,
            obstacleInterlockActive = interlock,
            blockedDirection = blockedDir,
            motorState = motorState,
            controllerMode = mode,
            emergencyStopActive = estop,
            firmwareVersion = firmware,
            lastUpdatedEpochMs = System.currentTimeMillis(),
        )
    }
}
