package com.example.ui.components

import androidx.compose.animation.animateColorAsState
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.BatteryChargingFull
import androidx.compose.material.icons.filled.BatteryStd
import androidx.compose.material.icons.filled.Sensors
import androidx.compose.material.icons.filled.Wifi
import androidx.compose.material.icons.filled.WifiOff
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.example.model.AtlasUiState
import com.example.model.ConnectionState
import com.example.ui.theme.AtlasAmber
import com.example.ui.theme.AtlasBorderSubtle
import com.example.ui.theme.AtlasCrimson
import com.example.ui.theme.AtlasCyan
import com.example.ui.theme.AtlasDeepSlate
import com.example.ui.theme.AtlasEmerald
import com.example.ui.theme.AtlasPanelBlue
import com.example.ui.theme.AtlasTextMuted
import com.example.ui.theme.AtlasTextPrimary
import com.example.ui.theme.AtlasTextSecondary

@Composable
fun HudTopBar(
    uiState: AtlasUiState,
    onConnectionChipClick: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val telemetry = uiState.telemetry
    val linkColor by animateColorAsState(
        targetValue = when {
            uiState.emergencyStopEngaged -> AtlasCrimson
            uiState.connectionState == ConnectionState.CONNECTED -> AtlasEmerald
            uiState.connectionState == ConnectionState.CONNECTING -> AtlasAmber
            uiState.connectionState == ConnectionState.ERROR -> AtlasCrimson
            else -> AtlasTextMuted
        },
        label = "linkColor",
    )

    Column(
        modifier = modifier
            .fillMaxWidth()
            .background(
                Brush.verticalGradient(
                    colors = listOf(AtlasDeepSlate, AtlasDeepSlate.copy(alpha = 0.92f))
                )
            )
            .statusBarsPadding()
            .padding(horizontal = 16.dp, vertical = 10.dp),
        verticalArrangement = Arrangement.spacedBy(8.dp),
    ) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.SpaceBetween,
        ) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                Box(
                    modifier = Modifier
                        .size(10.dp)
                        .clip(CircleShape)
                        .background(linkColor)
                )
                Spacer(modifier = Modifier.width(8.dp))
                Column {
                    Text(
                        text = "ATLAS",
                        style = MaterialTheme.typography.headlineMedium,
                        color = AtlasTextPrimary,
                    )
                    Text(
                        text = "4WD AI ROVER • ${uiState.driveMode.displayLabel}",
                        style = MaterialTheme.typography.labelSmall,
                        color = AtlasCyan,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                    )
                }
            }

            Row(
                modifier = Modifier
                    .clip(RoundedCornerShape(50))
                    .background(AtlasPanelBlue)
                    .border(1.dp, linkColor.copy(alpha = 0.6f), RoundedCornerShape(50))
                    .clickable(onClick = onConnectionChipClick)
                    .padding(horizontal = 12.dp, vertical = 6.dp)
                    .testTag("hud_connection_chip"),
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Icon(
                    imageVector = if (uiState.connectionState == ConnectionState.CONNECTED) {
                        Icons.Default.Wifi
                    } else {
                        Icons.Default.WifiOff
                    },
                    contentDescription = "Wi-Fi connection status",
                    tint = linkColor,
                    modifier = Modifier.size(16.dp),
                )
                Spacer(modifier = Modifier.width(6.dp))
                Text(
                    text = when (uiState.connectionState) {
                        ConnectionState.CONNECTED -> telemetry.pingMs?.let { "${it}ms" } ?: "ONLINE"
                        ConnectionState.CONNECTING -> "LINKING"
                        ConnectionState.ERROR -> "ERR"
                        ConnectionState.DISCONNECTED -> "OFFLINE"
                    },
                    style = MaterialTheme.typography.labelMedium,
                    color = linkColor,
                    fontWeight = FontWeight.Bold,
                )
            }
        }

        // Compact Telemetry Strip: Battery, Wi-Fi RSSI, Closest Sensor
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(8.dp),
        ) {
            val batteryText = when {
                telemetry.batteryPercent != null && telemetry.batteryVoltage != null ->
                    "${telemetry.batteryPercent}% • ${"%.1f".format(telemetry.batteryVoltage)}V"
                telemetry.batteryPercent != null -> "${telemetry.batteryPercent}%"
                telemetry.batteryVoltage != null -> "${"%.1f".format(telemetry.batteryVoltage)}V"
                else -> "--"
            }
            val batteryColor = when {
                telemetry.batteryPercent == null -> AtlasTextSecondary
                telemetry.batteryPercent <= 20 -> AtlasCrimson
                telemetry.batteryPercent <= 40 -> AtlasAmber
                else -> AtlasEmerald
            }

            HudMetricPill(
                icon = if ((telemetry.batteryPercent ?: 100) > 85) Icons.Default.BatteryChargingFull else Icons.Default.BatteryStd,
                label = "BAT",
                value = batteryText,
                accentColor = batteryColor,
                modifier = Modifier.weight(1f),
            )

            val wifiText = telemetry.wifiRssiDbm?.let { "${it} dBm" }
                ?: if (uiState.hotspotDiagnostic.isHotspotLikelyActive) "AP UP" else "--"
            HudMetricPill(
                icon = Icons.Default.Wifi,
                label = "WI-FI",
                value = wifiText,
                accentColor = if (uiState.connectionState == ConnectionState.CONNECTED) AtlasCyan else AtlasTextSecondary,
                modifier = Modifier.weight(1f),
            )

            val minObstacle = listOfNotNull(telemetry.frontCm, telemetry.leftCm, telemetry.rightCm).minOrNull()
            val sensorColor = when {
                minObstacle == null -> AtlasTextSecondary
                minObstacle <= uiState.obstacleThresholdCm -> AtlasCrimson
                minObstacle <= uiState.obstacleThresholdCm + 20 -> AtlasAmber
                else -> AtlasEmerald
            }
            HudMetricPill(
                icon = Icons.Default.Sensors,
                label = "MIN OBJ",
                value = minObstacle?.let { "${it}cm" } ?: "--",
                accentColor = sensorColor,
                modifier = Modifier.weight(1f),
            )
        }
    }
}

@Composable
private fun HudMetricPill(
    icon: androidx.compose.ui.graphics.vector.ImageVector,
    label: String,
    value: String,
    accentColor: Color,
    modifier: Modifier = Modifier,
) {
    Row(
        modifier = modifier
            .clip(RoundedCornerShape(10.dp))
            .background(AtlasPanelBlue.copy(alpha = 0.85f))
            .border(1.dp, AtlasBorderSubtle, RoundedCornerShape(10.dp))
            .padding(horizontal = 8.dp, vertical = 6.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(6.dp),
    ) {
        Icon(
            imageVector = icon,
            contentDescription = label,
            tint = accentColor,
            modifier = Modifier.size(15.dp),
        )
        Column {
            Text(
                text = label,
                style = MaterialTheme.typography.labelSmall,
                color = AtlasTextMuted,
                maxLines = 1,
            )
            Text(
                text = value,
                style = MaterialTheme.typography.labelMedium,
                color = accentColor,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
            )
        }
    }
}
