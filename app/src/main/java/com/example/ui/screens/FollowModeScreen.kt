package com.example.ui.screens

import android.Manifest
import android.content.pm.PackageManager
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.border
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
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Explore
import androidx.compose.material.icons.filled.GpsFixed
import androidx.compose.material.icons.filled.MyLocation
import androidx.compose.material.icons.filled.PlayArrow
import androidx.compose.material.icons.filled.Stop
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.core.content.ContextCompat
import com.example.model.AtlasUiState
import com.example.ui.theme.AtlasAmber
import com.example.ui.theme.AtlasBorderCyan
import com.example.ui.theme.AtlasBorderSubtle
import com.example.ui.theme.AtlasCobalt
import com.example.ui.theme.AtlasCyan
import com.example.ui.theme.AtlasDeepSlate
import com.example.ui.theme.AtlasEmerald
import com.example.ui.theme.AtlasPanelBlue
import com.example.ui.theme.AtlasTextMuted
import com.example.ui.theme.AtlasTextPrimary
import com.example.ui.theme.AtlasTextSecondary
import com.example.ui.theme.AtlasVoidNavy
import kotlin.math.cos
import kotlin.math.roundToInt
import kotlin.math.sin

@Composable
fun FollowModeScreen(
    uiState: AtlasUiState,
    onLocationPermissionChanged: (Boolean) -> Unit,
    onStartFollow: () -> Unit,
    onStopFollow: () -> Unit,
    onResetAnchor: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val context = LocalContext.current
    val tracking = uiState.trackingState

    val permissionLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.RequestMultiplePermissions()
    ) { results ->
        val fine = results[Manifest.permission.ACCESS_FINE_LOCATION] == true
        val coarse = results[Manifest.permission.ACCESS_COARSE_LOCATION] == true
        onLocationPermissionChanged(fine || coarse)
    }

    LaunchedEffect(Unit) {
        val fine = ContextCompat.checkSelfPermission(
            context,
            Manifest.permission.ACCESS_FINE_LOCATION
        ) == PackageManager.PERMISSION_GRANTED
        val coarse = ContextCompat.checkSelfPermission(
            context,
            Manifest.permission.ACCESS_COARSE_LOCATION
        ) == PackageManager.PERMISSION_GRANTED
        onLocationPermissionChanged(fine || coarse)
    }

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
            if (!tracking.hasLocationPermission) {
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .clip(RoundedCornerShape(16.dp))
                        .background(AtlasPanelBlue)
                        .border(1.dp, AtlasAmber.copy(alpha = 0.7f), RoundedCornerShape(16.dp))
                        .padding(16.dp),
                    verticalArrangement = Arrangement.spacedBy(10.dp),
                ) {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Icon(
                            imageVector = Icons.Default.GpsFixed,
                            contentDescription = "Location permission",
                            tint = AtlasAmber,
                        )
                        Spacer(modifier = Modifier.width(8.dp))
                        Text(
                            text = "Location & Compass Access Needed",
                            style = MaterialTheme.typography.titleMedium,
                            color = AtlasTextPrimary,
                        )
                    }
                    Text(
                        text = "Follow My Phone mode reads your phone's GPS coordinates and compass heading to stream target vectors to ATLAS via POST /api/follow.",
                        style = MaterialTheme.typography.bodyMedium,
                        color = AtlasTextSecondary,
                    )
                    Button(
                        onClick = {
                            permissionLauncher.launch(
                                arrayOf(
                                    Manifest.permission.ACCESS_FINE_LOCATION,
                                    Manifest.permission.ACCESS_COARSE_LOCATION,
                                )
                            )
                        },
                        colors = ButtonDefaults.buttonColors(
                            containerColor = AtlasCyan,
                            contentColor = AtlasVoidNavy,
                        ),
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(48.dp)
                            .testTag("grant_location_button"),
                    ) {
                        Text("GRANT LOCATION ACCESS", fontWeight = FontWeight.Bold)
                    }
                }
            }

            // Live Phone Heading & Bearing Compass Scope
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .clip(RoundedCornerShape(18.dp))
                    .background(
                        Brush.radialGradient(listOf(AtlasPanelBlue, AtlasDeepSlate))
                    )
                    .border(
                        1.dp,
                        if (tracking.isTracking) AtlasBorderCyan else AtlasBorderSubtle,
                        RoundedCornerShape(18.dp),
                    )
                    .padding(16.dp),
                verticalArrangement = Arrangement.spacedBy(10.dp),
                horizontalAlignment = Alignment.CenterHorizontally,
            ) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    Text(
                        text = "FOLLOW MY PHONE VECTOR",
                        style = MaterialTheme.typography.labelMedium,
                        color = AtlasCyan,
                    )
                    Text(
                        text = if (tracking.isTracking) "STREAMING" else "STANDBY",
                        style = MaterialTheme.typography.labelMedium,
                        color = if (tracking.isTracking) AtlasEmerald else AtlasTextMuted,
                    )
                }

                Box(
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(180.dp),
                    contentAlignment = Alignment.Center,
                ) {
                    Canvas(modifier = Modifier.fillMaxSize()) {
                        val center = Offset(size.width / 2f, size.height / 2f)
                        val radius = size.minDimension * 0.42f

                        drawCircle(
                            color = AtlasCyan.copy(alpha = 0.25f),
                            radius = radius,
                            center = center,
                            style = Stroke(width = 2.dp.toPx()),
                        )
                        drawCircle(
                            color = AtlasCobalt.copy(alpha = 0.2f),
                            radius = radius * 0.6f,
                            center = center,
                            style = Stroke(width = 1.dp.toPx()),
                        )

                        // Phone heading vector (cyan)
                        val headingRad = Math.toRadians((tracking.phoneHeadingDeg - 90f).toDouble())
                        val headingEnd = Offset(
                            x = center.x + (radius * 0.88f * cos(headingRad)).toFloat(),
                            y = center.y + (radius * 0.88f * sin(headingRad)).toFloat(),
                        )
                        drawLine(
                            color = AtlasCyan,
                            start = center,
                            end = headingEnd,
                            strokeWidth = 3.5.dp.toPx(),
                            cap = StrokeCap.Round,
                        )

                        // Anchor-to-phone bearing vector (emerald)
                        tracking.bearingToPhoneDeg?.let { bearing ->
                            val bearingRad = Math.toRadians((bearing - 90f).toDouble())
                            val bearingEnd = Offset(
                                x = center.x + (radius * 0.72f * cos(bearingRad)).toFloat(),
                                y = center.y + (radius * 0.72f * sin(bearingRad)).toFloat(),
                            )
                            drawLine(
                                color = AtlasEmerald,
                                start = center,
                                end = bearingEnd,
                                strokeWidth = 3.dp.toPx(),
                                cap = StrokeCap.Round,
                            )
                            drawCircle(
                                color = AtlasEmerald,
                                radius = 6.dp.toPx(),
                                center = bearingEnd,
                            )
                        }

                        drawCircle(
                            color = AtlasTextPrimary,
                            radius = 5.dp.toPx(),
                            center = center,
                        )
                    }
                }

                Text(
                    text = tracking.statusMessage,
                    style = MaterialTheme.typography.bodyMedium,
                    color = AtlasTextSecondary,
                )

                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(10.dp),
                ) {
                    Button(
                        onClick = {
                            if (tracking.isTracking) onStopFollow() else onStartFollow()
                        },
                        enabled = tracking.hasLocationPermission && !uiState.emergencyStopEngaged,
                        colors = ButtonDefaults.buttonColors(
                            containerColor = if (tracking.isTracking) AtlasAmber else AtlasCyan,
                            contentColor = AtlasVoidNavy,
                        ),
                        shape = RoundedCornerShape(12.dp),
                        contentPadding = PaddingValues(horizontal = 14.dp, vertical = 12.dp),
                        modifier = Modifier
                            .weight(1f)
                            .height(50.dp)
                            .testTag("toggle_follow_button"),
                    ) {
                        Icon(
                            imageVector = if (tracking.isTracking) Icons.Default.Stop else Icons.Default.PlayArrow,
                            contentDescription = "Toggle follow tracking",
                        )
                        Spacer(modifier = Modifier.width(6.dp))
                        Text(
                            text = if (tracking.isTracking) "STOP FOLLOW" else "START FOLLOW",
                            fontWeight = FontWeight.Bold,
                        )
                    }

                    OutlinedButton(
                        onClick = onResetAnchor,
                        enabled = tracking.latitude != null,
                        shape = RoundedCornerShape(12.dp),
                        modifier = Modifier
                            .height(50.dp)
                            .testTag("reset_anchor_button"),
                    ) {
                        Icon(
                            imageVector = Icons.Default.MyLocation,
                            contentDescription = "Zero anchor",
                            tint = AtlasCyan,
                            modifier = Modifier.size(18.dp),
                        )
                        Spacer(modifier = Modifier.width(6.dp))
                        Text("ZERO", color = AtlasCyan)
                    }
                }
            }

            // Tracking Telemetry Readout Cards
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(10.dp),
            ) {
                TrackingMetricTile(
                    label = "PHONE HEADING",
                    value = "${tracking.phoneHeadingDeg.roundToInt()}°",
                    icon = Icons.Default.Explore,
                    modifier = Modifier.weight(1f),
                )
                TrackingMetricTile(
                    label = "TARGET BEARING",
                    value = tracking.bearingToPhoneDeg?.let { "${it.roundToInt()}°" } ?: "--",
                    icon = Icons.Default.MyLocation,
                    modifier = Modifier.weight(1f),
                )
            }

            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(10.dp),
            ) {
                TrackingMetricTile(
                    label = "ANCHOR OFFSET",
                    value = tracking.distanceFromAnchorMeters?.let { "${"%.1f".format(it)} m" } ?: "--",
                    icon = Icons.Default.GpsFixed,
                    modifier = Modifier.weight(1f),
                )
                TrackingMetricTile(
                    label = "GPS ACCURACY",
                    value = tracking.gpsAccuracyMeters?.let { "±${it.roundToInt()} m" } ?: "--",
                    icon = Icons.Default.GpsFixed,
                    modifier = Modifier.weight(1f),
                )
            }

            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .clip(RoundedCornerShape(14.dp))
                    .background(AtlasDeepSlate)
                    .border(1.dp, AtlasBorderSubtle, RoundedCornerShape(14.dp))
                    .padding(14.dp),
                verticalArrangement = Arrangement.spacedBy(4.dp),
            ) {
                Text(
                    text = "LIVE COORDINATES & SAFETY",
                    style = MaterialTheme.typography.labelSmall,
                    color = AtlasTextMuted,
                )
                Text(
                    text = if (tracking.latitude != null && tracking.longitude != null) {
                        "LAT ${"%.6f".format(tracking.latitude)} • LON ${"%.6f".format(tracking.longitude)}"
                    } else {
                        "Awaiting GPS fix…"
                    },
                    style = MaterialTheme.typography.labelMedium,
                    color = AtlasCyan,
                )
                Text(
                    text = "Obstacle protection (${if (uiState.obstacleProtectionEnabled) "ON ≤ ${uiState.obstacleThresholdCm}cm" else "OFF"}) remains enforced by the ESP32 controller while following.",
                    style = MaterialTheme.typography.bodyMedium,
                    color = AtlasTextSecondary,
                )
            }
        }
    }
}

@Composable
private fun TrackingMetricTile(
    label: String,
    value: String,
    icon: androidx.compose.ui.graphics.vector.ImageVector,
    modifier: Modifier = Modifier,
) {
    Column(
        modifier = modifier
            .clip(RoundedCornerShape(14.dp))
            .background(AtlasDeepSlate)
            .border(1.dp, AtlasBorderSubtle, RoundedCornerShape(14.dp))
            .padding(14.dp),
        verticalArrangement = Arrangement.spacedBy(6.dp),
    ) {
        Row(verticalAlignment = Alignment.CenterVertically) {
            Icon(
                imageVector = icon,
                contentDescription = label,
                tint = AtlasCyan,
                modifier = Modifier.size(16.dp),
            )
            Spacer(modifier = Modifier.width(6.dp))
            Text(
                text = label,
                style = MaterialTheme.typography.labelSmall,
                color = AtlasTextMuted,
            )
        }
        Text(
            text = value,
            style = MaterialTheme.typography.headlineMedium,
            color = AtlasTextPrimary,
        )
    }
}
