package com.example.ui.components

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBars
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.windowInsetsPadding
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.AutoAwesome
import androidx.compose.material.icons.filled.Gamepad
import androidx.compose.material.icons.filled.MyLocation
import androidx.compose.material.icons.filled.Dangerous
import androidx.compose.material.icons.filled.Refresh
import androidx.compose.material.icons.filled.Router
import androidx.compose.material.icons.outlined.AutoAwesome
import androidx.compose.material.icons.outlined.Gamepad
import androidx.compose.material.icons.outlined.MyLocation
import androidx.compose.material.icons.outlined.Router
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.NavigationBar
import androidx.compose.material3.NavigationBarItem
import androidx.compose.material3.NavigationBarItemDefaults
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.hapticfeedback.HapticFeedbackType
import androidx.compose.ui.platform.LocalHapticFeedback
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.example.model.AtlasTab
import com.example.ui.theme.AtlasAmber
import com.example.ui.theme.AtlasBorderSubtle
import com.example.ui.theme.AtlasCrimson
import com.example.ui.theme.AtlasCrimsonDark
import com.example.ui.theme.AtlasCyan
import com.example.ui.theme.AtlasDeepSlate
import com.example.ui.theme.AtlasPanelBlue
import com.example.ui.theme.AtlasTextMuted
import com.example.ui.theme.AtlasTextPrimary

@Composable
fun AtlasBottomDock(
    selectedTab: AtlasTab,
    emergencyStopEngaged: Boolean,
    onSelectTab: (AtlasTab) -> Unit,
    onEmergencyStop: () -> Unit,
    onResetEmergencyStop: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val haptic = LocalHapticFeedback.current

    Column(
        modifier = modifier
            .fillMaxWidth()
            .background(AtlasDeepSlate)
            .border(1.dp, AtlasBorderSubtle, RoundedCornerShape(topStart = 18.dp, topEnd = 18.dp))
            .windowInsetsPadding(WindowInsets.navigationBars),
    ) {
        // Persistent Emergency Stop Strip across all screens
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 14.dp, vertical = 8.dp),
            horizontalArrangement = Arrangement.spacedBy(10.dp),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            Button(
                onClick = {
                    haptic.performHapticFeedback(HapticFeedbackType.LongPress)
                    onEmergencyStop()
                },
                colors = ButtonDefaults.buttonColors(
                    containerColor = if (emergencyStopEngaged) AtlasCrimsonDark else AtlasCrimson,
                    contentColor = AtlasTextPrimary,
                ),
                shape = RoundedCornerShape(12.dp),
                contentPadding = PaddingValues(horizontal = 16.dp, vertical = 12.dp),
                modifier = Modifier
                    .weight(1f)
                    .height(50.dp)
                    .testTag("emergency_stop_button"),
            ) {
                Icon(
                    imageVector = Icons.Default.Dangerous,
                    contentDescription = "Emergency Stop",
                    modifier = Modifier.size(20.dp),
                )
                Spacer(modifier = Modifier.width(8.dp))
                Text(
                    text = if (emergencyStopEngaged) "E-STOP ENGAGED" else "EMERGENCY STOP",
                    style = MaterialTheme.typography.titleMedium,
                    fontWeight = FontWeight.Bold,
                )
            }

            if (emergencyStopEngaged) {
                Button(
                    onClick = onResetEmergencyStop,
                    colors = ButtonDefaults.buttonColors(
                        containerColor = AtlasAmber,
                        contentColor = AtlasDeepSlate,
                    ),
                    shape = RoundedCornerShape(12.dp),
                    contentPadding = PaddingValues(horizontal = 14.dp, vertical = 12.dp),
                    modifier = Modifier
                        .height(50.dp)
                        .testTag("reset_estop_button"),
                ) {
                    Icon(
                        imageVector = Icons.Default.Refresh,
                        contentDescription = "Reset Emergency Stop",
                        modifier = Modifier.size(18.dp),
                    )
                    Spacer(modifier = Modifier.width(6.dp))
                    Text(
                        text = "RESET",
                        style = MaterialTheme.typography.labelLarge,
                        fontWeight = FontWeight.Bold,
                    )
                }
            }
        }

        NavigationBar(
            containerColor = Color.Transparent,
            contentColor = AtlasTextPrimary,
            tonalElevation = 0.dp,
            windowInsets = WindowInsets(0, 0, 0, 0),
        ) {
            AtlasTab.entries.forEach { tab ->
                val selected = tab == selectedTab
                val (filledIcon, outlinedIcon) = when (tab) {
                    AtlasTab.DRIVE -> Icons.Filled.Gamepad to Icons.Outlined.Gamepad
                    AtlasTab.FOLLOW -> Icons.Filled.MyLocation to Icons.Outlined.MyLocation
                    AtlasTab.GEMINI -> Icons.Filled.AutoAwesome to Icons.Outlined.AutoAwesome
                    AtlasTab.LINK -> Icons.Filled.Router to Icons.Outlined.Router
                }
                NavigationBarItem(
                    selected = selected,
                    onClick = { onSelectTab(tab) },
                    modifier = Modifier.testTag("nav_${tab.name.lowercase()}"),
                    icon = {
                        Icon(
                            imageVector = if (selected) filledIcon else outlinedIcon,
                            contentDescription = tab.label,
                        )
                    },
                    label = {
                        Text(
                            text = tab.label,
                            style = MaterialTheme.typography.labelSmall,
                            fontWeight = if (selected) FontWeight.Bold else FontWeight.Normal,
                        )
                    },
                    colors = NavigationBarItemDefaults.colors(
                        selectedIconColor = AtlasCyan,
                        selectedTextColor = AtlasCyan,
                        indicatorColor = AtlasPanelBlue,
                        unselectedIconColor = AtlasTextMuted,
                        unselectedTextColor = AtlasTextMuted,
                    ),
                )
            }
        }
    }
}
