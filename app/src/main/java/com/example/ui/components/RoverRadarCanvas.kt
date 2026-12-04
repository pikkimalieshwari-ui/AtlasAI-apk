package com.example.ui.components

import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.tween
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.example.model.RobotTelemetry
import com.example.model.SensorZoneStatus
import com.example.ui.theme.AtlasAmber
import com.example.ui.theme.AtlasBorderSubtle
import com.example.ui.theme.AtlasCobalt
import com.example.ui.theme.AtlasCrimson
import com.example.ui.theme.AtlasCyan
import com.example.ui.theme.AtlasDeepSlate
import com.example.ui.theme.AtlasEmerald
import com.example.ui.theme.AtlasPanelBlue
import com.example.ui.theme.AtlasTextMuted
import com.example.ui.theme.AtlasTextSecondary

@Composable
fun RoverRadarCanvas(
    telemetry: RobotTelemetry,
    thresholdCm: Int,
    obstacleProtectionEnabled: Boolean,
    modifier: Modifier = Modifier,
) {
    val pulseTransition = rememberInfiniteTransition(label = "radarPulse")
    val pulseAlpha by pulseTransition.animateFloat(
        initialValue = 0.25f,
        targetValue = 0.85f,
        animationSpec = infiniteRepeatable(
            animation = tween(900),
            repeatMode = RepeatMode.Reverse,
        ),
        label = "pulseAlpha",
    )

    val frontStatus = telemetry.zoneStatus(telemetry.frontCm, thresholdCm)
    val leftStatus = telemetry.zoneStatus(telemetry.leftCm, thresholdCm)
    val rightStatus = telemetry.zoneStatus(telemetry.rightCm, thresholdCm)

    Column(
        modifier = modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(18.dp))
            .background(
                Brush.radialGradient(
                    colors = listOf(AtlasPanelBlue, AtlasDeepSlate)
                )
            )
            .border(1.dp, AtlasBorderSubtle, RoundedCornerShape(18.dp))
            .padding(14.dp),
        verticalArrangement = Arrangement.spacedBy(10.dp),
    ) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically,
        ) {
            Text(
                text = "3-SECTOR OBSTACLE RADAR",
                style = MaterialTheme.typography.labelMedium,
                color = AtlasCyan,
            )
            Text(
                text = if (obstacleProtectionEnabled) "GUARD ≤ ${thresholdCm}cm" else "GUARD OFF",
                style = MaterialTheme.typography.labelSmall,
                color = if (obstacleProtectionEnabled) AtlasEmerald else AtlasAmber,
            )
        }

        Box(
            modifier = Modifier
                .fillMaxWidth()
                .height(175.dp),
            contentAlignment = Alignment.Center,
        ) {
            Canvas(modifier = Modifier.fillMaxSize()) {
                val cx = size.width / 2f
                val cy = size.height * 0.58f
                val maxRadius = size.minDimension * 0.44f

                // Concentric radar rings
                listOf(0.55f, 0.82f, 1.05f).forEach { scale ->
                    drawCircle(
                        color = AtlasCyan.copy(alpha = 0.14f),
                        radius = maxRadius * scale,
                        center = Offset(cx, cy),
                        style = Stroke(width = 1.2.dp.toPx()),
                    )
                }

                // Draw sector arcs: Front (-125 to -55), Left (-195 to -135), Right (-45 to +15)
                drawSensorCone(
                    center = Offset(cx, cy),
                    radius = maxRadius * 1.05f,
                    startAngle = -125f,
                    sweepAngle = 70f,
                    status = frontStatus,
                    pulseAlpha = pulseAlpha,
                )
                drawSensorCone(
                    center = Offset(cx, cy),
                    radius = maxRadius * 0.95f,
                    startAngle = 165f,
                    sweepAngle = 55f,
                    status = leftStatus,
                    pulseAlpha = pulseAlpha,
                )
                drawSensorCone(
                    center = Offset(cx, cy),
                    radius = maxRadius * 0.95f,
                    startAngle = -40f,
                    sweepAngle = 55f,
                    status = rightStatus,
                    pulseAlpha = pulseAlpha,
                )

                // Draw 4-Wheel ATLAS Rover top-down schematic
                val chassisW = 46.dp.toPx()
                val chassisH = 68.dp.toPx()
                val wheelW = 11.dp.toPx()
                val wheelH = 20.dp.toPx()

                // 4 wheels
                val wheelPositions = listOf(
                    Offset(cx - chassisW / 2 - wheelW + 2.dp.toPx(), cy - chassisH / 2 + 6.dp.toPx()),
                    Offset(cx + chassisW / 2 - 2.dp.toPx(), cy - chassisH / 2 + 6.dp.toPx()),
                    Offset(cx - chassisW / 2 - wheelW + 2.dp.toPx(), cy + chassisH / 2 - wheelH - 6.dp.toPx()),
                    Offset(cx + chassisW / 2 - 2.dp.toPx(), cy + chassisH / 2 - wheelH - 6.dp.toPx()),
                )
                wheelPositions.forEach { topLeft ->
                    drawRoundRect(
                        color = AtlasCobalt,
                        topLeft = topLeft,
                        size = Size(wheelW, wheelH),
                        cornerRadius = CornerRadius(3.dp.toPx()),
                    )
                }

                // Chassis body
                drawRoundRect(
                    color = AtlasDeepSlate,
                    topLeft = Offset(cx - chassisW / 2, cy - chassisH / 2),
                    size = Size(chassisW, chassisH),
                    cornerRadius = CornerRadius(10.dp.toPx()),
                )
                drawRoundRect(
                    color = AtlasCyan,
                    topLeft = Offset(cx - chassisW / 2, cy - chassisH / 2),
                    size = Size(chassisW, chassisH),
                    cornerRadius = CornerRadius(10.dp.toPx()),
                    style = Stroke(width = 2.dp.toPx()),
                )

                // Forward heading indicator
                drawCircle(
                    color = AtlasCyan,
                    radius = 4.dp.toPx(),
                    center = Offset(cx, cy - chassisH / 2 + 12.dp.toPx()),
                )
            }

            // Sensor Distance Labels positioned around radar
            SensorBadge(
                label = "FRONT",
                cm = telemetry.frontCm,
                status = frontStatus,
                modifier = Modifier.align(Alignment.TopCenter),
            )
            SensorBadge(
                label = "LEFT",
                cm = telemetry.leftCm,
                status = leftStatus,
                modifier = Modifier.align(Alignment.CenterStart),
            )
            SensorBadge(
                label = "RIGHT",
                cm = telemetry.rightCm,
                status = rightStatus,
                modifier = Modifier.align(Alignment.CenterEnd),
            )
        }
    }
}

private fun androidx.compose.ui.graphics.drawscope.DrawScope.drawSensorCone(
    center: Offset,
    radius: Float,
    startAngle: Float,
    sweepAngle: Float,
    status: SensorZoneStatus,
    pulseAlpha: Float,
) {
    val baseColor = when (status) {
        SensorZoneStatus.CLEAR -> AtlasEmerald
        SensorZoneStatus.CAUTION -> AtlasAmber
        SensorZoneStatus.CRITICAL -> AtlasCrimson
        SensorZoneStatus.UNKNOWN -> AtlasCyan
    }
    val fillAlpha = when (status) {
        SensorZoneStatus.CRITICAL -> pulseAlpha * 0.45f
        SensorZoneStatus.CAUTION -> 0.25f
        SensorZoneStatus.CLEAR -> 0.16f
        SensorZoneStatus.UNKNOWN -> 0.08f
    }
    drawArc(
        color = baseColor.copy(alpha = fillAlpha),
        startAngle = startAngle,
        sweepAngle = sweepAngle,
        useCenter = true,
        topLeft = Offset(center.x - radius, center.y - radius),
        size = Size(radius * 2f, radius * 2f),
    )
    drawArc(
        color = baseColor.copy(alpha = 0.7f),
        startAngle = startAngle,
        sweepAngle = sweepAngle,
        useCenter = false,
        topLeft = Offset(center.x - radius, center.y - radius),
        size = Size(radius * 2f, radius * 2f),
        style = Stroke(width = 2.dp.toPx()),
    )
}

@Composable
private fun SensorBadge(
    label: String,
    cm: Int?,
    status: SensorZoneStatus,
    modifier: Modifier = Modifier,
) {
    val color = when (status) {
        SensorZoneStatus.CLEAR -> AtlasEmerald
        SensorZoneStatus.CAUTION -> AtlasAmber
        SensorZoneStatus.CRITICAL -> AtlasCrimson
        SensorZoneStatus.UNKNOWN -> AtlasTextSecondary
    }
    Column(
        modifier = modifier
            .clip(RoundedCornerShape(10.dp))
            .background(AtlasDeepSlate.copy(alpha = 0.9f))
            .border(1.dp, color.copy(alpha = 0.55f), RoundedCornerShape(10.dp))
            .padding(horizontal = 10.dp, vertical = 5.dp),
        horizontalAlignment = Alignment.CenterHorizontally,
    ) {
        Text(
            text = label,
            style = MaterialTheme.typography.labelSmall,
            color = AtlasTextMuted,
        )
        Text(
            text = cm?.let { "$it cm" } ?: "-- cm",
            style = MaterialTheme.typography.labelMedium,
            color = color,
            fontWeight = FontWeight.Bold,
        )
    }
}
