package com.example.ui.screens

import androidx.activity.compose.BackHandler
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.FastForward
import androidx.compose.material.icons.filled.FastRewind
import androidx.compose.material.icons.filled.FullscreenExit
import androidx.compose.material.icons.filled.Pause
import androidx.compose.material.icons.filled.PlayArrow
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.unit.dp
import com.example.data.model.CueMarkerEntity
import com.example.player.TransportMode
import com.example.player.VcrDeckUiState
import com.example.player.VcrPlayerCallbacks
import com.example.player.VcrWebViewController
import com.example.player.WheelMode
import com.example.player.YouTubeWebViewMonitor
import com.example.player.formatVcrTimecode
import com.example.ui.components.ExtraDeckControls
import com.example.ui.components.JogShuttleConsole
import com.example.ui.components.VcrTransportButtonBank
import com.example.ui.components.VfdDisplayPanel
import com.example.ui.theme.BezelGrey
import com.example.ui.theme.ChassisBlack
import com.example.ui.theme.CrispWhite
import com.example.ui.theme.DeckPanelDark
import com.example.ui.theme.VfdCyan

@Composable
fun VcrDeckScreen(
    isMonitorVisible: Boolean,
    uiState: VcrDeckUiState,
    webViewController: VcrWebViewController,
    playerCallbacks: VcrPlayerCallbacks,
    onOpenTuner: () -> Unit,
    onOpenLoadLink: () -> Unit,
    onWatchInTunerFallback: (String) -> Unit,
    onToggleFullscreen: () -> Unit,
    onCycleCounterMode: () -> Unit,
    onSeekToSeconds: (Double) -> Unit,
    onRewind: () -> Unit,
    onPlay: () -> Unit,
    onPause: () -> Unit,
    onStop: () -> Unit,
    onFastForward: () -> Unit,
    onEject: () -> Unit,
    onSelectWheelMode: (WheelMode) -> Unit,
    onSelectJogStep: (Int) -> Unit,
    onJogStep: (Int) -> Unit,
    onShuttleVelocityChange: (Int) -> Unit,
    onShuttleRelease: () -> Unit,
    onSetLoopA: () -> Unit,
    onSetLoopB: () -> Unit,
    onClearLoop: () -> Unit,
    onSelectSpeed: (Float) -> Unit,
    onToggleMute: () -> Unit,
    onToggleCrtFx: () -> Unit,
    onToggleOsd: () -> Unit,
    onToggleFavorite: () -> Unit,
    onOpenAddCue: () -> Unit,
    onJumpToCue: (CueMarkerEntity) -> Unit,
    onDeleteCue: (CueMarkerEntity) -> Unit,
    modifier: Modifier = Modifier
) {
    BackHandler(enabled = uiState.isFullscreenMonitor) {
        onToggleFullscreen()
    }

    if (uiState.isFullscreenMonitor) {
        Column(
            modifier = modifier
                .fillMaxSize()
                .background(ChassisBlack)
                .padding(8.dp),
            verticalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            YouTubeWebViewMonitor(
                isVisible = isMonitorVisible,
                uiState = uiState,
                controller = webViewController,
                callbacks = playerCallbacks,
                onOpenTuner = onOpenTuner,
                onOpenLoadLink = onOpenLoadLink,
                onWatchInTunerFallback = onWatchInTunerFallback,
                onToggleFullscreen = onToggleFullscreen,
                modifier = Modifier.weight(1f)
            )
            // Compact Mini VCR Strip in Fullscreen Mode
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .clip(RoundedCornerShape(10.dp))
                    .background(DeckPanelDark)
                    .border(1.dp, BezelGrey, RoundedCornerShape(10.dp))
                    .padding(horizontal = 12.dp, vertical = 4.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween
            ) {
                Text(
                    text = formatVcrTimecode(uiState.currentTimeSeconds),
                    style = MaterialTheme.typography.titleMedium,
                    color = VfdCyan
                )
                Row(horizontalArrangement = Arrangement.spacedBy(4.dp)) {
                    IconButton(onClick = onRewind) {
                        Icon(Icons.Default.FastRewind, contentDescription = "Rewind", tint = CrispWhite)
                    }
                    IconButton(
                        onClick = {
                            if (uiState.transportMode == TransportMode.PLAY) onPause() else onPlay()
                        }
                    ) {
                        Icon(
                            imageVector = if (uiState.transportMode == TransportMode.PLAY) {
                                Icons.Default.Pause
                            } else {
                                Icons.Default.PlayArrow
                            },
                            contentDescription = "Play or Pause",
                            tint = VfdCyan,
                            modifier = Modifier.size(28.dp)
                        )
                    }
                    IconButton(onClick = onFastForward) {
                        Icon(Icons.Default.FastForward, contentDescription = "Fast Forward", tint = CrispWhite)
                    }
                    IconButton(onClick = onToggleFullscreen) {
                        Icon(Icons.Default.FullscreenExit, contentDescription = "Exit Fullscreen", tint = VfdCyan)
                    }
                }
            }
        }
        return
    }

    BoxWithConstraints(
        modifier = modifier
            .fillMaxSize()
            .background(ChassisBlack)
    ) {
        val isWideLayout = maxWidth >= 720.dp

        if (isWideLayout) {
            // Canonical Tablet / Foldable Dual-Pane VCR Studio Layout
            Row(
                modifier = Modifier
                    .fillMaxSize()
                    .padding(12.dp),
                horizontalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                Column(
                    modifier = Modifier
                        .weight(1.1f)
                        .verticalScroll(rememberScrollState()),
                    verticalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    YouTubeWebViewMonitor(
                        isVisible = isMonitorVisible,
                        uiState = uiState,
                        controller = webViewController,
                        callbacks = playerCallbacks,
                        onOpenTuner = onOpenTuner,
                        onOpenLoadLink = onOpenLoadLink,
                        onWatchInTunerFallback = onWatchInTunerFallback,
                        onToggleFullscreen = onToggleFullscreen
                    )
                    VfdDisplayPanel(
                        uiState = uiState,
                        onCycleCounterMode = onCycleCounterMode,
                        onSeekToSeconds = onSeekToSeconds
                    )
                }

                Column(
                    modifier = Modifier
                        .weight(0.9f)
                        .verticalScroll(rememberScrollState()),
                    verticalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    VcrTransportButtonBank(
                        hasTape = uiState.currentTape != null,
                        transportMode = uiState.transportMode,
                        hapticsEnabled = uiState.settings.hapticsEnabled,
                        onRewind = onRewind,
                        onPlay = onPlay,
                        onPause = onPause,
                        onStop = onStop,
                        onFastForward = onFastForward,
                        onEject = onEject
                    )
                    JogShuttleConsole(
                        enabled = uiState.currentTape != null,
                        wheelMode = uiState.wheelMode,
                        jogStepSeconds = uiState.settings.jogStepSeconds,
                        shuttleMultiplier = uiState.shuttleMultiplier,
                        jogDeltaFeedbackSeconds = uiState.jogDeltaFeedbackSeconds,
                        hapticsEnabled = uiState.settings.hapticsEnabled,
                        onSelectWheelMode = onSelectWheelMode,
                        onSelectJogStep = onSelectJogStep,
                        onJogStep = onJogStep,
                        onShuttleVelocityChange = onShuttleVelocityChange,
                        onShuttleRelease = onShuttleRelease
                    )
                    ExtraDeckControls(
                        uiState = uiState,
                        onSetLoopA = onSetLoopA,
                        onSetLoopB = onSetLoopB,
                        onClearLoop = onClearLoop,
                        onSelectSpeed = onSelectSpeed,
                        onToggleMute = onToggleMute,
                        onToggleCrtFx = onToggleCrtFx,
                        onToggleOsd = onToggleOsd,
                        onToggleFavorite = onToggleFavorite,
                        onOpenAddCue = onOpenAddCue,
                        onJumpToCue = onJumpToCue,
                        onDeleteCue = onDeleteCue
                    )
                }
            }
        } else {
            // Mobile Vertical VCR Deck Stack
            Column(
                modifier = Modifier
                    .fillMaxSize()
                    .verticalScroll(rememberScrollState())
                    .padding(horizontal = 12.dp, vertical = 8.dp),
                verticalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                YouTubeWebViewMonitor(
                    isVisible = isMonitorVisible,
                    uiState = uiState,
                    controller = webViewController,
                    callbacks = playerCallbacks,
                    onOpenTuner = onOpenTuner,
                    onOpenLoadLink = onOpenLoadLink,
                    onWatchInTunerFallback = onWatchInTunerFallback,
                    onToggleFullscreen = onToggleFullscreen
                )

                VfdDisplayPanel(
                    uiState = uiState,
                    onCycleCounterMode = onCycleCounterMode,
                    onSeekToSeconds = onSeekToSeconds
                )

                VcrTransportButtonBank(
                    hasTape = uiState.currentTape != null,
                    transportMode = uiState.transportMode,
                    hapticsEnabled = uiState.settings.hapticsEnabled,
                    onRewind = onRewind,
                    onPlay = onPlay,
                    onPause = onPause,
                    onStop = onStop,
                    onFastForward = onFastForward,
                    onEject = onEject
                )

                JogShuttleConsole(
                    enabled = uiState.currentTape != null,
                    wheelMode = uiState.wheelMode,
                    jogStepSeconds = uiState.settings.jogStepSeconds,
                    shuttleMultiplier = uiState.shuttleMultiplier,
                    jogDeltaFeedbackSeconds = uiState.jogDeltaFeedbackSeconds,
                    hapticsEnabled = uiState.settings.hapticsEnabled,
                    onSelectWheelMode = onSelectWheelMode,
                    onSelectJogStep = onSelectJogStep,
                    onJogStep = onJogStep,
                    onShuttleVelocityChange = onShuttleVelocityChange,
                    onShuttleRelease = onShuttleRelease
                )

                ExtraDeckControls(
                    uiState = uiState,
                    onSetLoopA = onSetLoopA,
                    onSetLoopB = onSetLoopB,
                    onClearLoop = onClearLoop,
                    onSelectSpeed = onSelectSpeed,
                    onToggleMute = onToggleMute,
                    onToggleCrtFx = onToggleCrtFx,
                    onToggleOsd = onToggleOsd,
                    onToggleFavorite = onToggleFavorite,
                    onOpenAddCue = onOpenAddCue,
                    onJumpToCue = onJumpToCue,
                    onDeleteCue = onDeleteCue
                )

                Spacer(Modifier.height(6.dp))
            }
        }
    }
}
