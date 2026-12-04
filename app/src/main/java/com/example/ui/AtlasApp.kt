package com.example.ui

import androidx.activity.compose.BackHandler
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.padding
import androidx.compose.material3.Scaffold
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Brush
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewmodel.compose.viewModel
import com.example.model.AtlasTab
import com.example.ui.components.AtlasBottomDock
import com.example.ui.components.HudTopBar
import com.example.ui.screens.ConnectionDiagnosticsScreen
import com.example.ui.screens.DriveControlScreen
import com.example.ui.screens.FollowModeScreen
import com.example.ui.screens.GeminiAssistantScreen
import com.example.ui.theme.AtlasDeepSlate
import com.example.ui.theme.AtlasVoidNavy

@Composable
fun AtlasApp(
    viewModel: AtlasViewModel = viewModel(),
) {
    val uiState by viewModel.uiState.collectAsStateWithLifecycle()

    BackHandler(enabled = uiState.selectedTab != AtlasTab.DRIVE) {
        viewModel.selectTab(AtlasTab.DRIVE)
    }

    Scaffold(
        containerColor = AtlasVoidNavy,
        contentWindowInsets = WindowInsets(0, 0, 0, 0),
        topBar = {
            HudTopBar(
                uiState = uiState,
                onConnectionChipClick = { viewModel.selectTab(AtlasTab.LINK) },
            )
        },
        bottomBar = {
            AtlasBottomDock(
                selectedTab = uiState.selectedTab,
                emergencyStopEngaged = uiState.emergencyStopEngaged,
                onSelectTab = viewModel::selectTab,
                onEmergencyStop = viewModel::engageEmergencyStop,
                onResetEmergencyStop = viewModel::resetEmergencyStop,
            )
        },
    ) { innerPadding ->
        Box(
            modifier = Modifier
                .fillMaxSize()
                .background(
                    Brush.verticalGradient(
                        colors = listOf(AtlasVoidNavy, AtlasDeepSlate.copy(alpha = 0.7f), AtlasVoidNavy)
                    )
                )
                .padding(innerPadding)
        ) {
            when (uiState.selectedTab) {
                AtlasTab.DRIVE -> DriveControlScreen(
                    uiState = uiState,
                    onSelectMode = viewModel::setDriveMode,
                    onManualCommand = viewModel::sendManualCommand,
                    onSpeedChange = viewModel::updateSpeed,
                    onObstacleProtectionChange = viewModel::updateObstacleProtection,
                    onNavigateToLink = { viewModel.selectTab(AtlasTab.LINK) },
                )

                AtlasTab.FOLLOW -> FollowModeScreen(
                    uiState = uiState,
                    onLocationPermissionChanged = viewModel::updateLocationPermission,
                    onStartFollow = viewModel::startFollowMode,
                    onStopFollow = viewModel::stopFollowMode,
                    onResetAnchor = viewModel::resetFollowAnchor,
                )

                AtlasTab.GEMINI -> GeminiAssistantScreen(
                    uiState = uiState,
                    onSendMessage = { prompt -> viewModel.sendGeminiMessage(prompt, fromVoice = false) },
                    onStartVoice = viewModel::startVoiceListening,
                    onStopVoice = viewModel::stopVoiceListening,
                    onToggleTts = viewModel::toggleTts,
                    onSpeakMessage = viewModel::speakMessage,
                    onClearChat = viewModel::clearChat,
                )

                AtlasTab.LINK -> ConnectionDiagnosticsScreen(
                    uiState = uiState,
                    onIpChange = viewModel::updateEsp32Ip,
                    onPortChange = viewModel::updateEsp32Port,
                    onConnect = viewModel::connectToEsp32,
                    onDisconnect = viewModel::disconnectEsp32,
                    onRefreshHotspot = viewModel::refreshHotspotDiagnostics,
                    onScanHotspot = viewModel::scanHotspotSubnet,
                    onClearLogs = viewModel::clearHttpLogs,
                )
            }
        }
    }
}
