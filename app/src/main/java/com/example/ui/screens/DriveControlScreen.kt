package com.example.ui.screens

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
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.KeyboardArrowLeft
import androidx.compose.material.icons.automirrored.filled.KeyboardArrowRight
import androidx.compose.material.icons.filled.AutoMode
import androidx.compose.material.icons.filled.Gamepad
import androidx.compose.material.icons.filled.KeyboardArrowDown
import androidx.compose.material.icons.filled.KeyboardArrowUp
import androidx.compose.material.icons.filled.Shield
import androidx.compose.material.icons.filled.Stop
import androidx.compose.material.icons.filled.Warning
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.FilledTonalButton
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Slider
import androidx.compose.material3.SliderDefaults
import androidx.compose.material3.Switch
import androidx.compose.material3.SwitchDefaults
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.hapticfeedback.HapticFeedbackType
import androidx.compose.ui.platform.LocalHapticFeedback
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import com.example.model.AtlasUiState
import com.example.model.ConnectionState
import com.example.model.DriveMode
import com.example.model.ManualCommand
import com.example.ui.components.RoverRadarCanvas
import com.example.ui.theme.AtlasAmber
import com.example.ui.theme.AtlasBorderCyan
import com.example.ui.theme.AtlasBorderSubtle
import com.example.ui.theme.AtlasCobalt
import com.example.ui.theme.AtlasCrimson
import com.example.ui.theme.AtlasCrimsonDark
import com.example.ui.theme.AtlasCyan
import com.example.ui.theme.AtlasDeepSlate
import com.example.ui.theme.AtlasEmerald
import com.example.ui.theme.AtlasPanelBlue
import com.example.ui.theme.AtlasSurfaceHighlight
import com.example.ui.theme.AtlasTextMuted
import com.example.ui.theme.AtlasTextPrimary
import com.example.ui.theme.AtlasTextSecondary
import com.example.ui.theme.AtlasVoidNavy
import kotlin.math.roundToInt

@Composable
fun DriveControlScreen(
    uiState: AtlasUiState,
    onSelectMode: (DriveMode) -> Unit,
    onManualCommand: (ManualCommand) -> Unit,
    onSpeedChange: (Int) -> Unit,
    onObstacleProtectionChange: (Boolean, Int) -> Unit,
    onNavigateToLink: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val scrollState = rememberScrollState()
    val telemetry = uiState.telemetry
    val isManual = uiState.driveMode == DriveMode.MANUAL || uiState.driveMode == DriveMode.ESTOP

    Box(
        modifier = modifier.fillMaxSize(),
        contentAlignment = Alignment.TopCenter,
    ) {
        Column(
            modifier = Modifier
                .widthIn(max = 600.dp)
                .fillMaxSize()
                .verticalScroll(scrollState)
                .padding(horizontal = 16.dp, vertical = 12.dp),
            verticalArrangement = Arrangement.spacedBy(14.dp),
        ) {
            if (uiState.connectionState != ConnectionState.CONNECTED) {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .clip(RoundedCornerShape(12.dp))
                        .background(AtlasPanelBlue)
                        .border(1.dp, AtlasAmber.copy(alpha = 0.6f), RoundedCornerShape(12.dp))
                        .clickable(onClick = onNavigateToLink)
                        .padding(horizontal = 14.dp, vertical = 10.dp)
                        .testTag("offline_link_banner"),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.SpaceBetween,
                ) {
                    Column(modifier = Modifier.weight(1f)) {
                        Text(
                            text = "ESP32 NOT CONNECTED (${uiState.esp32Ip})",
                            style = MaterialTheme.typography.labelMedium,
                            color = AtlasAmber,
                            fontWeight = FontWeight.Bold,
                        )
                        Text(
                            text = "Tap to configure phone hotspot & ESP32 IP",
                            style = MaterialTheme.typography.bodyMedium,
                            color = AtlasTextSecondary,
                        )
                    }
                    Text(
                        text = "LINK →",
                        style = MaterialTheme.typography.labelLarge,
                        color = AtlasCyan,
                    )
                }
            }

            AnimatedVisibility(visible = uiState.emergencyStopEngaged || telemetry.obstacleInterlockActive) {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .clip(RoundedCornerShape(12.dp))
                        .background(AtlasCrimsonDark.copy(alpha = 0.85f))
                        .border(1.dp, AtlasCrimson, RoundedCornerShape(12.dp))
                        .padding(12.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(10.dp),
                ) {
                    Icon(
                        imageVector = Icons.Default.Warning,
                        contentDescription = "Safety warning",
                        tint = AtlasTextPrimary,
                    )
                    Column {
                        Text(
                            text = if (uiState.emergencyStopEngaged) {
                                "EMERGENCY STOP ACTIVE — MOTORS LOCKED"
                            } else {
                                "ESP32 SAFETY INTERLOCK ACTIVE"
                            },
                            style = MaterialTheme.typography.labelLarge,
                            color = AtlasTextPrimary,
                            fontWeight = FontWeight.Bold,
                        )
                        Text(
                            text = if (uiState.emergencyStopEngaged) {
                                "Tap RESET in the bottom dock to resume operation."
                            } else {
                                val dir = telemetry.blockedDirection ?: "OBSTACLE"
                                "Controller halted motion ($dir within ${uiState.obstacleThresholdCm}cm safety zone)."
                            },
                            style = MaterialTheme.typography.bodyMedium,
                            color = AtlasTextPrimary.copy(alpha = 0.9f),
                        )
                    }
                }
            }

            // Mode Switcher: Manual vs Automatic
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .clip(RoundedCornerShape(14.dp))
                    .background(AtlasDeepSlate)
                    .border(1.dp, AtlasBorderSubtle, RoundedCornerShape(14.dp))
                    .padding(6.dp),
                horizontalArrangement = Arrangement.spacedBy(6.dp),
            ) {
                ModePillButton(
                    label = "MANUAL DRIVE",
                    icon = Icons.Default.Gamepad,
                    selected = uiState.driveMode == DriveMode.MANUAL,
                    onClick = { onSelectMode(DriveMode.MANUAL) },
                    modifier = Modifier
                        .weight(1f)
                        .testTag("mode_manual_button"),
                )
                ModePillButton(
                    label = "AUTO AVOID",
                    icon = Icons.Default.AutoMode,
                    selected = uiState.driveMode == DriveMode.AUTO,
                    onClick = { onSelectMode(DriveMode.AUTO) },
                    modifier = Modifier
                        .weight(1f)
                        .testTag("mode_auto_button"),
                )
            }

            // 3-Sector Live Ultrasonic Radar
            RoverRadarCanvas(
                telemetry = telemetry,
                thresholdCm = uiState.obstacleThresholdCm,
                obstacleProtectionEnabled = uiState.obstacleProtectionEnabled,
            )

            if (isManual) {
                ManualControlDeck(
                    activeCommand = uiState.activeCommand,
                    speedPercent = uiState.speedPercent,
                    enabled = !uiState.emergencyStopEngaged,
                    onCommand = onManualCommand,
                    onSpeedChange = onSpeedChange,
                )
            } else {
                AutonomousStatusCard(
                    telemetry = telemetry,
                    thresholdCm = uiState.obstacleThresholdCm,
                    obstacleProtectionEnabled = uiState.obstacleProtectionEnabled,
                )
            }

            // Obstacle Protection Card (Active across Manual & Automatic)
            ObstacleProtectionCard(
                enabled = uiState.obstacleProtectionEnabled,
                thresholdCm = uiState.obstacleThresholdCm,
                onChanged = onObstacleProtectionChange,
            )

            Spacer(modifier = Modifier.height(6.dp))
        }
    }
}

@Composable
private fun ModePillButton(
    label: String,
    icon: ImageVector,
    selected: Boolean,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val bg = if (selected) AtlasSurfaceHighlight else AtlasDeepSlate
    val border = if (selected) AtlasBorderCyan else AtlasBorderSubtle.copy(alpha = 0.3f)
    val contentColor = if (selected) AtlasCyan else AtlasTextSecondary

    Row(
        modifier = modifier
            .height(48.dp)
            .clip(RoundedCornerShape(10.dp))
            .background(bg)
            .border(1.dp, border, RoundedCornerShape(10.dp))
            .clickable(onClick = onClick)
            .padding(horizontal = 12.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.Center,
    ) {
        Icon(
            imageVector = icon,
            contentDescription = label,
            tint = contentColor,
            modifier = Modifier.size(18.dp),
        )
        Spacer(modifier = Modifier.width(8.dp))
        Text(
            text = label,
            style = MaterialTheme.typography.labelLarge,
            color = contentColor,
            fontWeight = if (selected) FontWeight.Bold else FontWeight.Medium,
        )
    }
}

@Composable
private fun ManualControlDeck(
    activeCommand: ManualCommand,
    speedPercent: Int,
    enabled: Boolean,
    onCommand: (ManualCommand) -> Unit,
    onSpeedChange: (Int) -> Unit,
) {
    val haptic = LocalHapticFeedback.current

    Column(
        modifier = Modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(18.dp))
            .background(AtlasDeepSlate)
            .border(1.dp, AtlasBorderSubtle, RoundedCornerShape(18.dp))
            .padding(16.dp),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.spacedBy(12.dp),
    ) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically,
        ) {
            Text(
                text = "MANUAL DRIVE DECK",
                style = MaterialTheme.typography.labelMedium,
                color = AtlasCyan,
            )
            Text(
                text = "CMD: ${activeCommand.displayLabel}",
                style = MaterialTheme.typography.labelMedium,
                color = if (activeCommand == ManualCommand.STOP) AtlasTextSecondary else AtlasEmerald,
            )
        }

        // Forward Button
        DriveDirectionButton(
            label = "FORWARD",
            icon = Icons.Default.KeyboardArrowUp,
            isActive = activeCommand == ManualCommand.FORWARD,
            enabled = enabled,
            testTag = "btn_forward",
            onClick = {
                haptic.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                onCommand(ManualCommand.FORWARD)
            },
            modifier = Modifier.width(148.dp),
        )

        // Left - Stop - Right Row
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(10.dp, Alignment.CenterHorizontally),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            DriveDirectionButton(
                label = "LEFT",
                icon = Icons.AutoMirrored.Filled.KeyboardArrowLeft,
                isActive = activeCommand == ManualCommand.LEFT,
                enabled = enabled,
                testTag = "btn_left",
                onClick = {
                    haptic.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                    onCommand(ManualCommand.LEFT)
                },
                modifier = Modifier.weight(1f),
            )

            Button(
                onClick = {
                    haptic.performHapticFeedback(HapticFeedbackType.LongPress)
                    onCommand(ManualCommand.STOP)
                },
                colors = ButtonDefaults.buttonColors(
                    containerColor = if (activeCommand == ManualCommand.STOP) AtlasAmber else AtlasPanelBlue,
                    contentColor = if (activeCommand == ManualCommand.STOP) AtlasVoidNavy else AtlasTextPrimary,
                ),
                shape = CircleShape,
                contentPadding = PaddingValues(0.dp),
                modifier = Modifier
                    .size(72.dp)
                    .border(2.dp, AtlasAmber, CircleShape)
                    .testTag("btn_stop"),
            ) {
                Column(horizontalAlignment = Alignment.CenterHorizontally) {
                    Icon(
                        imageVector = Icons.Default.Stop,
                        contentDescription = "Stop motors",
                        modifier = Modifier.size(26.dp),
                    )
                    Text(
                        text = "STOP",
                        style = MaterialTheme.typography.labelSmall,
                        fontWeight = FontWeight.Bold,
                    )
                }
            }

            DriveDirectionButton(
                label = "RIGHT",
                icon = Icons.AutoMirrored.Filled.KeyboardArrowRight,
                isActive = activeCommand == ManualCommand.RIGHT,
                enabled = enabled,
                testTag = "btn_right",
                onClick = {
                    haptic.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                    onCommand(ManualCommand.RIGHT)
                },
                modifier = Modifier.weight(1f),
            )
        }

        // Backward Button
        DriveDirectionButton(
            label = "BACKWARD",
            icon = Icons.Default.KeyboardArrowDown,
            isActive = activeCommand == ManualCommand.BACKWARD,
            enabled = enabled,
            testTag = "btn_backward",
            onClick = {
                haptic.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                onCommand(ManualCommand.BACKWARD)
            },
            modifier = Modifier.width(148.dp),
        )

        // Motor Power / Throttle Slider
        Column(modifier = Modifier.fillMaxWidth()) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
            ) {
                Text(
                    text = "DRIVE THROTTLE",
                    style = MaterialTheme.typography.labelSmall,
                    color = AtlasTextMuted,
                )
                Text(
                    text = "$speedPercent%",
                    style = MaterialTheme.typography.labelMedium,
                    color = AtlasCyan,
                )
            }
            Slider(
                value = speedPercent.toFloat(),
                onValueChange = { onSpeedChange(it.roundToInt()) },
                valueRange = 25f..100f,
                colors = SliderDefaults.colors(
                    thumbColor = AtlasCyan,
                    activeTrackColor = AtlasCyan,
                    inactiveTrackColor = AtlasPanelBlue,
                ),
                modifier = Modifier.testTag("speed_slider"),
            )
        }
    }
}

@Composable
private fun DriveDirectionButton(
    label: String,
    icon: ImageVector,
    isActive: Boolean,
    enabled: Boolean,
    testTag: String,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
) {
    FilledTonalButton(
        onClick = onClick,
        enabled = enabled,
        shape = RoundedCornerShape(14.dp),
        colors = ButtonDefaults.filledTonalButtonColors(
            containerColor = if (isActive) AtlasCyan else AtlasPanelBlue,
            contentColor = if (isActive) AtlasVoidNavy else AtlasTextPrimary,
        ),
        contentPadding = PaddingValues(vertical = 10.dp, horizontal = 8.dp),
        modifier = modifier
            .height(62.dp)
            .border(
                width = 1.dp,
                color = if (isActive) AtlasCyan else AtlasBorderSubtle,
                shape = RoundedCornerShape(14.dp),
            )
            .testTag(testTag),
    ) {
        Column(horizontalAlignment = Alignment.CenterHorizontally) {
            Icon(
                imageVector = icon,
                contentDescription = label,
                modifier = Modifier.size(24.dp),
            )
            Text(
                text = label,
                style = MaterialTheme.typography.labelSmall,
                fontWeight = FontWeight.Bold,
            )
        }
    }
}

@Composable
private fun AutonomousStatusCard(
    telemetry: com.example.model.RobotTelemetry,
    thresholdCm: Int,
    obstacleProtectionEnabled: Boolean,
) {
    Column(
        modifier = Modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(18.dp))
            .background(AtlasDeepSlate)
            .border(1.dp, AtlasBorderCyan.copy(alpha = 0.45f), RoundedCornerShape(18.dp))
            .padding(16.dp),
        verticalArrangement = Arrangement.spacedBy(10.dp),
    ) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically,
        ) {
            Text(
                text = "AUTONOMOUS NAVIGATION",
                style = MaterialTheme.typography.labelMedium,
                color = AtlasCyan,
            )
            Text(
                text = "MOTOR: ${telemetry.motorState}",
                style = MaterialTheme.typography.labelMedium,
                color = AtlasEmerald,
            )
        }
        Text(
            text = "ESP32 onboard controller evaluates Front, Left, and Right sensors continuously and steers away from obstacles closer than ${thresholdCm}cm.",
            style = MaterialTheme.typography.bodyMedium,
            color = AtlasTextSecondary,
        )
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(8.dp),
        ) {
            ZoneSummaryTile("FRONT", telemetry.frontCm, thresholdCm, Modifier.weight(1f))
            ZoneSummaryTile("LEFT", telemetry.leftCm, thresholdCm, Modifier.weight(1f))
            ZoneSummaryTile("RIGHT", telemetry.rightCm, thresholdCm, Modifier.weight(1f))
        }
        if (!obstacleProtectionEnabled) {
            Text(
                text = "Note: Enabling Obstacle Protection is strongly recommended in Auto mode.",
                style = MaterialTheme.typography.bodyMedium,
                color = AtlasAmber,
            )
        }
    }
}

@Composable
private fun ZoneSummaryTile(
    title: String,
    cm: Int?,
    thresholdCm: Int,
    modifier: Modifier = Modifier,
) {
    val statusText = when {
        cm == null -> "WAIT"
        cm <= thresholdCm -> "AVOID"
        cm <= thresholdCm + 20 -> "WARN"
        else -> "CLEAR"
    }
    val statusColor = when {
        cm == null -> AtlasTextMuted
        cm <= thresholdCm -> AtlasCrimson
        cm <= thresholdCm + 20 -> AtlasAmber
        else -> AtlasEmerald
    }
    Column(
        modifier = modifier
            .clip(RoundedCornerShape(10.dp))
            .background(AtlasPanelBlue)
            .border(1.dp, statusColor.copy(alpha = 0.45f), RoundedCornerShape(10.dp))
            .padding(10.dp),
        horizontalAlignment = Alignment.CenterHorizontally,
    ) {
        Text(title, style = MaterialTheme.typography.labelSmall, color = AtlasTextMuted)
        Text(
            text = cm?.let { "${it}cm" } ?: "--",
            style = MaterialTheme.typography.titleMedium,
            color = AtlasTextPrimary,
        )
        Text(
            text = statusText,
            style = MaterialTheme.typography.labelSmall,
            color = statusColor,
            fontWeight = FontWeight.Bold,
            textAlign = TextAlign.Center,
        )
    }
}

@Composable
private fun ObstacleProtectionCard(
    enabled: Boolean,
    thresholdCm: Int,
    onChanged: (Boolean, Int) -> Unit,
) {
    Column(
        modifier = Modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(18.dp))
            .background(AtlasDeepSlate)
            .border(
                1.dp,
                if (enabled) AtlasEmerald.copy(alpha = 0.5f) else AtlasAmber.copy(alpha = 0.5f),
                RoundedCornerShape(18.dp),
            )
            .padding(16.dp),
        verticalArrangement = Arrangement.spacedBy(8.dp),
    ) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.SpaceBetween,
        ) {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                modifier = Modifier.weight(1f),
            ) {
                Icon(
                    imageVector = Icons.Default.Shield,
                    contentDescription = "Obstacle protection",
                    tint = if (enabled) AtlasEmerald else AtlasAmber,
                )
                Spacer(modifier = Modifier.width(10.dp))
                Column {
                    Text(
                        text = "Obstacle Protection (All Modes)",
                        style = MaterialTheme.typography.titleMedium,
                        color = AtlasTextPrimary,
                    )
                    Text(
                        text = "Enforced on ESP32 motor controller",
                        style = MaterialTheme.typography.bodyMedium,
                        color = AtlasTextSecondary,
                    )
                }
            }
            Switch(
                checked = enabled,
                onCheckedChange = { onChanged(it, thresholdCm) },
                colors = SwitchDefaults.colors(
                    checkedThumbColor = AtlasVoidNavy,
                    checkedTrackColor = AtlasEmerald,
                    uncheckedThumbColor = AtlasTextSecondary,
                    uncheckedTrackColor = AtlasPanelBlue,
                ),
                modifier = Modifier.testTag("obstacle_protection_switch"),
            )
        }

        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
        ) {
            Text(
                text = "Controller Stop Threshold",
                style = MaterialTheme.typography.labelSmall,
                color = AtlasTextMuted,
            )
            Text(
                text = "$thresholdCm cm",
                style = MaterialTheme.typography.labelMedium,
                color = AtlasCobalt,
            )
        }
        Slider(
            value = thresholdCm.toFloat(),
            onValueChange = { onChanged(enabled, it.roundToInt()) },
            valueRange = 10f..80f,
            colors = SliderDefaults.colors(
                thumbColor = AtlasEmerald,
                activeTrackColor = AtlasEmerald,
                inactiveTrackColor = AtlasPanelBlue,
            ),
            modifier = Modifier.testTag("obstacle_threshold_slider"),
        )
    }
}
