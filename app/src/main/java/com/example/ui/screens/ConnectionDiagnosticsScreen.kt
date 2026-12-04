package com.example.ui.screens

import android.content.Intent
import android.provider.Settings
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Code
import androidx.compose.material.icons.filled.DeleteSweep
import androidx.compose.material.icons.filled.ExpandLess
import androidx.compose.material.icons.filled.ExpandMore
import androidx.compose.material.icons.filled.Link
import androidx.compose.material.icons.filled.LinkOff
import androidx.compose.material.icons.filled.Radar
import androidx.compose.material.icons.filled.Refresh
import androidx.compose.material.icons.filled.Settings
import androidx.compose.material.icons.filled.WifiTethering
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.OutlinedTextFieldDefaults
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.unit.dp
import com.example.model.AtlasUiState
import com.example.model.ConnectionState
import com.example.ui.theme.AtlasAmber
import com.example.ui.theme.AtlasBorderCyan
import com.example.ui.theme.AtlasBorderSubtle
import com.example.ui.theme.AtlasCrimson
import com.example.ui.theme.AtlasCyan
import com.example.ui.theme.AtlasDeepSlate
import com.example.ui.theme.AtlasEmerald
import com.example.ui.theme.AtlasPanelBlue
import com.example.ui.theme.AtlasTextMuted
import com.example.ui.theme.AtlasTextPrimary
import com.example.ui.theme.AtlasTextSecondary
import com.example.ui.theme.AtlasVoidNavy

@Composable
fun ConnectionDiagnosticsScreen(
    uiState: AtlasUiState,
    onIpChange: (String) -> Unit,
    onPortChange: (String) -> Unit,
    onConnect: () -> Unit,
    onDisconnect: () -> Unit,
    onRefreshHotspot: () -> Unit,
    onScanHotspot: () -> Unit,
    onClearLogs: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val context = LocalContext.current
    var showApiSpec by rememberSaveable { mutableStateOf(false) }

    Box(
        modifier = modifier.fillMaxSize(),
        contentAlignment = Alignment.TopCenter,
    ) {
        Column(
            modifier = Modifier
                .widthIn(max = 600.dp)
                .fillMaxSize()
                .verticalScroll(rememberScrollState())
                .padding(horizontal = 16.dp, vertical = 12.dp),
            verticalArrangement = Arrangement.spacedBy(14.dp),
        ) {
            // ESP32 IP Address & HTTP Link Card
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .clip(RoundedCornerShape(18.dp))
                    .background(AtlasDeepSlate)
                    .border(1.dp, AtlasBorderSubtle, RoundedCornerShape(18.dp))
                    .padding(16.dp),
                verticalArrangement = Arrangement.spacedBy(10.dp),
            ) {
                Text(
                    text = "ESP32 HTTP ENDPOINT",
                    style = MaterialTheme.typography.labelMedium,
                    color = AtlasCyan,
                )

                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                ) {
                    OutlinedTextField(
                        value = uiState.esp32Ip,
                        onValueChange = onIpChange,
                        label = { Text("ESP32 IP Address") },
                        placeholder = { Text("192.168.43.100") },
                        singleLine = true,
                        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Uri),
                        colors = OutlinedTextFieldDefaults.colors(
                            focusedBorderColor = AtlasCyan,
                            unfocusedBorderColor = AtlasBorderSubtle,
                            focusedTextColor = AtlasTextPrimary,
                            unfocusedTextColor = AtlasTextPrimary,
                            focusedLabelColor = AtlasCyan,
                            unfocusedLabelColor = AtlasTextSecondary,
                        ),
                        shape = RoundedCornerShape(12.dp),
                        modifier = Modifier
                            .weight(1f)
                            .testTag("esp32_ip_input"),
                    )

                    OutlinedTextField(
                        value = uiState.esp32Port.toString(),
                        onValueChange = onPortChange,
                        label = { Text("Port") },
                        singleLine = true,
                        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                        colors = OutlinedTextFieldDefaults.colors(
                            focusedBorderColor = AtlasCyan,
                            unfocusedBorderColor = AtlasBorderSubtle,
                            focusedTextColor = AtlasTextPrimary,
                            unfocusedTextColor = AtlasTextPrimary,
                            focusedLabelColor = AtlasCyan,
                            unfocusedLabelColor = AtlasTextSecondary,
                        ),
                        shape = RoundedCornerShape(12.dp),
                        modifier = Modifier
                            .width(88.dp)
                            .testTag("esp32_port_input"),
                    )
                }

                // Quick-fill common Android hotspot IPs
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                ) {
                    listOf("192.168.43.100", "192.168.137.100", "192.168.4.1").forEach { preset ->
                        Box(
                            modifier = Modifier
                                .clip(RoundedCornerShape(8.dp))
                                .background(AtlasPanelBlue)
                                .border(1.dp, AtlasBorderSubtle, RoundedCornerShape(8.dp))
                                .clickable { onIpChange(preset) }
                                .padding(horizontal = 8.dp, vertical = 6.dp),
                        ) {
                            Text(
                                text = preset,
                                style = MaterialTheme.typography.labelSmall,
                                color = AtlasTextSecondary,
                            )
                        }
                    }
                }

                Text(
                    text = uiState.connectionMessage,
                    style = MaterialTheme.typography.bodyMedium,
                    color = when (uiState.connectionState) {
                        ConnectionState.CONNECTED -> AtlasEmerald
                        ConnectionState.ERROR -> AtlasCrimson
                        ConnectionState.CONNECTING -> AtlasAmber
                        ConnectionState.DISCONNECTED -> AtlasTextSecondary
                    },
                )

                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(10.dp),
                ) {
                    val isConnected = uiState.connectionState == ConnectionState.CONNECTED
                    Button(
                        onClick = if (isConnected) onDisconnect else onConnect,
                        colors = ButtonDefaults.buttonColors(
                            containerColor = if (isConnected) AtlasAmber else AtlasCyan,
                            contentColor = AtlasVoidNavy,
                        ),
                        shape = RoundedCornerShape(12.dp),
                        contentPadding = PaddingValues(horizontal = 16.dp, vertical = 12.dp),
                        modifier = Modifier
                            .weight(1f)
                            .height(48.dp)
                            .testTag("connect_esp32_button"),
                    ) {
                        Icon(
                            imageVector = if (isConnected) Icons.Default.LinkOff else Icons.Default.Link,
                            contentDescription = "Connect or disconnect ESP32",
                        )
                        Spacer(modifier = Modifier.width(6.dp))
                        Text(
                            text = if (isConnected) "DISCONNECT" else "CONNECT ESP32",
                            fontWeight = FontWeight.Bold,
                        )
                    }
                }
            }

            // Phone Wi-Fi Hotspot Diagnostic & Subnet Scanner
            val hotspot = uiState.hotspotDiagnostic
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .clip(RoundedCornerShape(18.dp))
                    .background(AtlasDeepSlate)
                    .border(
                        1.dp,
                        if (hotspot.isHotspotLikelyActive) AtlasBorderCyan else AtlasBorderSubtle,
                        RoundedCornerShape(18.dp),
                    )
                    .padding(16.dp),
                verticalArrangement = Arrangement.spacedBy(10.dp),
            ) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Icon(
                            imageVector = Icons.Default.WifiTethering,
                            contentDescription = "Phone Hotspot",
                            tint = if (hotspot.isHotspotLikelyActive) AtlasEmerald else AtlasCyan,
                        )
                        Spacer(modifier = Modifier.width(8.dp))
                        Text(
                            text = "PHONE HOTSPOT LINK",
                            style = MaterialTheme.typography.labelMedium,
                            color = AtlasCyan,
                        )
                    }
                    IconButton(onClick = onRefreshHotspot) {
                        Icon(
                            imageVector = Icons.Default.Refresh,
                            contentDescription = "Refresh hotspot status",
                            tint = AtlasTextSecondary,
                        )
                    }
                }

                Text(
                    text = "Network: ${hotspot.activeTransportLabel} • Interface: ${hotspot.interfaceName ?: "none"} • Phone IP: ${hotspot.phoneIpAddress ?: "not detected"}",
                    style = MaterialTheme.typography.bodyMedium,
                    color = AtlasTextSecondary,
                )

                if (uiState.isScanningSubnet) {
                    LinearProgressIndicator(
                        modifier = Modifier.fillMaxWidth(),
                        color = AtlasCyan,
                        trackColor = AtlasPanelBlue,
                    )
                }

                if (uiState.discoveredHosts.isNotEmpty()) {
                    Text(
                        text = "Discovered ESP32 nodes (tap to select):",
                        style = MaterialTheme.typography.labelSmall,
                        color = AtlasEmerald,
                    )
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                    ) {
                        uiState.discoveredHosts.forEach { host ->
                            Box(
                                modifier = Modifier
                                    .clip(RoundedCornerShape(8.dp))
                                    .background(AtlasEmerald.copy(alpha = 0.2f))
                                    .border(1.dp, AtlasEmerald, RoundedCornerShape(8.dp))
                                    .clickable {
                                        onIpChange(host)
                                        onConnect()
                                    }
                                    .padding(horizontal = 10.dp, vertical = 8.dp),
                            ) {
                                Text(
                                    text = host,
                                    style = MaterialTheme.typography.labelMedium,
                                    color = AtlasEmerald,
                                )
                            }
                        }
                    }
                }

                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(10.dp),
                ) {
                    OutlinedButton(
                        onClick = onScanHotspot,
                        enabled = !uiState.isScanningSubnet,
                        shape = RoundedCornerShape(12.dp),
                        modifier = Modifier
                            .weight(1f)
                            .height(48.dp)
                            .testTag("scan_hotspot_button"),
                    ) {
                        Icon(
                            imageVector = Icons.Default.Radar,
                            contentDescription = "Scan hotspot subnet",
                            tint = AtlasCyan,
                            modifier = Modifier.size(18.dp),
                        )
                        Spacer(modifier = Modifier.width(6.dp))
                        Text("SCAN SUBNET", color = AtlasCyan)
                    }

                    OutlinedButton(
                        onClick = {
                            runCatching {
                                context.startActivity(Intent(Settings.ACTION_WIRELESS_SETTINGS))
                            }
                        },
                        shape = RoundedCornerShape(12.dp),
                        modifier = Modifier
                            .weight(1f)
                            .height(48.dp)
                            .testTag("hotspot_settings_button"),
                    ) {
                        Icon(
                            imageVector = Icons.Default.Settings,
                            contentDescription = "Open hotspot settings",
                            tint = AtlasTextSecondary,
                            modifier = Modifier.size(18.dp),
                        )
                        Spacer(modifier = Modifier.width(6.dp))
                        Text("HOTSPOT", color = AtlasTextSecondary)
                    }
                }
            }

            // Full Battery, Wi-Fi & Sensor Telemetry Readout
            val t = uiState.telemetry
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .clip(RoundedCornerShape(18.dp))
                    .background(AtlasDeepSlate)
                    .border(1.dp, AtlasBorderSubtle, RoundedCornerShape(18.dp))
                    .padding(16.dp),
                verticalArrangement = Arrangement.spacedBy(8.dp),
            ) {
                Text(
                    text = "TELEMETRY SNAPSHOT",
                    style = MaterialTheme.typography.labelMedium,
                    color = AtlasCyan,
                )
                TelemetryRow("Battery", "${t.batteryPercent ?: "--"}% (${t.batteryVoltage?.let { "${it}V" } ?: "--"})")
                TelemetryRow("Wi-Fi Signal", t.wifiRssiDbm?.let { "$it dBm" } ?: "--")
                TelemetryRow("HTTP Latency", t.pingMs?.let { "$it ms" } ?: "--")
                TelemetryRow("Front / Left / Right", "${t.frontCm ?: "--"} / ${t.leftCm ?: "--"} / ${t.rightCm ?: "--"} cm")
                TelemetryRow("Motor State", t.motorState)
                TelemetryRow("Controller Firmware", t.firmwareVersion ?: "ESP32 ATLAS")
            }

            // Expandable ESP32 HTTP API Contract Reference
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .clip(RoundedCornerShape(18.dp))
                    .background(AtlasDeepSlate)
                    .border(1.dp, AtlasBorderSubtle, RoundedCornerShape(18.dp))
                    .padding(16.dp),
                verticalArrangement = Arrangement.spacedBy(8.dp),
            ) {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .clickable { showApiSpec = !showApiSpec },
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Icon(
                            imageVector = Icons.Default.Code,
                            contentDescription = "ESP32 API spec",
                            tint = AtlasCyan,
                        )
                        Spacer(modifier = Modifier.width(8.dp))
                        Text(
                            text = "ESP32 HTTP API SPECIFICATION",
                            style = MaterialTheme.typography.labelMedium,
                            color = AtlasCyan,
                        )
                    }
                    Icon(
                        imageVector = if (showApiSpec) Icons.Default.ExpandLess else Icons.Default.ExpandMore,
                        contentDescription = "Toggle API spec",
                        tint = AtlasTextSecondary,
                    )
                }

                AnimatedVisibility(visible = showApiSpec) {
                    Text(
                        text = """
                        GET  /api/status
                        -> {"battery_percent":84,"battery_voltage":11.9,"wifi_rssi":-52,"front_cm":78,"left_cm":62,"right_cm":85,"obstacle_protection":true,"obstacle_interlock":false,"motor_state":"IDLE","mode":"manual","emergency_stop":false}

                        POST /api/control
                        <- {"mode":"manual","command":"forward|backward|left|right|stop","speed":75,"obstacle_protection":true,"threshold_cm":25}

                        POST /api/mode
                        <- {"mode":"manual|auto|follow","obstacle_protection":true,"threshold_cm":25}

                        POST /api/safety
                        <- {"obstacle_protection":true,"threshold_cm":25}

                        POST /api/follow
                        <- {"mode":"follow","follow_active":true,"target_bearing_deg":142.0,"phone_heading_deg":138.0,"distance_m":3.4,"lat":...,"lon":...}

                        POST /api/estop
                        <- {"emergency_stop":true,"command":"stop"}
                        """.trimIndent(),
                        style = MaterialTheme.typography.labelSmall,
                        color = AtlasTextSecondary,
                    )
                }
            }

            // Live HTTP GET & POST Traffic Inspector
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .clip(RoundedCornerShape(18.dp))
                    .background(AtlasDeepSlate)
                    .border(1.dp, AtlasBorderSubtle, RoundedCornerShape(18.dp))
                    .padding(16.dp),
                verticalArrangement = Arrangement.spacedBy(8.dp),
            ) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    Text(
                        text = "HTTP GET / POST LOG (${uiState.httpLogs.size})",
                        style = MaterialTheme.typography.labelMedium,
                        color = AtlasCyan,
                    )
                    if (uiState.httpLogs.isNotEmpty()) {
                        IconButton(onClick = onClearLogs) {
                            Icon(
                                imageVector = Icons.Default.DeleteSweep,
                                contentDescription = "Clear HTTP logs",
                                tint = AtlasTextSecondary,
                            )
                        }
                    }
                }

                if (uiState.httpLogs.isEmpty()) {
                    Text(
                        text = "No HTTP traffic yet. Tap Connect or send a drive command.",
                        style = MaterialTheme.typography.bodyMedium,
                        color = AtlasTextMuted,
                    )
                } else {
                    uiState.httpLogs.take(12).forEach { log ->
                        Column(
                            modifier = Modifier
                                .fillMaxWidth()
                                .clip(RoundedCornerShape(10.dp))
                                .background(AtlasPanelBlue)
                                .padding(10.dp),
                            verticalArrangement = Arrangement.spacedBy(2.dp),
                        ) {
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.SpaceBetween,
                            ) {
                                Text(
                                    text = "${log.method} ${log.endpoint}",
                                    style = MaterialTheme.typography.labelMedium,
                                    color = if (log.isError) AtlasCrimson else AtlasEmerald,
                                )
                                Text(
                                    text = "${log.statusCode ?: "ERR"} • ${log.latencyMs}ms",
                                    style = MaterialTheme.typography.labelSmall,
                                    color = AtlasTextMuted,
                                )
                            }
                            log.requestBody?.let { req ->
                                Text(
                                    text = "TX: $req",
                                    style = MaterialTheme.typography.labelSmall,
                                    color = AtlasTextSecondary,
                                )
                            }
                            Text(
                                text = "RX: ${log.responseSummary}",
                                style = MaterialTheme.typography.labelSmall,
                                color = if (log.isError) AtlasCrimson else AtlasTextMuted,
                            )
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun TelemetryRow(label: String, value: String) {
    Row(
        modifier = Modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.SpaceBetween,
    ) {
        Text(
            text = label,
            style = MaterialTheme.typography.bodyMedium,
            color = AtlasTextSecondary,
        )
        Text(
            text = value,
            style = MaterialTheme.typography.labelMedium,
            color = AtlasTextPrimary,
        )
    }
}
