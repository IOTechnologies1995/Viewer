package com.example.ui.components

import androidx.compose.animation.core.animateDpAsState
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.gestures.detectTapGestures
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Eject
import androidx.compose.material.icons.filled.FastForward
import androidx.compose.material.icons.filled.FastRewind
import androidx.compose.material.icons.filled.Pause
import androidx.compose.material.icons.filled.PlayArrow
import androidx.compose.material.icons.filled.Stop
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.hapticfeedback.HapticFeedbackType
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.platform.LocalHapticFeedback
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.R
import com.example.player.TransportMode
import com.example.ui.theme.BezelGrey
import com.example.ui.theme.BrushedGrey
import com.example.ui.theme.ButtonPressedGrey
import com.example.ui.theme.ButtonSurfaceGrey
import com.example.ui.theme.ChassisBlack
import com.example.ui.theme.CrispSilver
import com.example.ui.theme.CrispWhite
import com.example.ui.theme.DeckPanelDark
import com.example.ui.theme.EngravedSilver
import com.example.ui.theme.VfdCyan

@Composable
fun VcrTransportButtonBank(
    hasTape: Boolean,
    transportMode: TransportMode,
    hapticsEnabled: Boolean,
    onRewind: () -> Unit,
    onPlay: () -> Unit,
    onPause: () -> Unit,
    onStop: () -> Unit,
    onFastForward: () -> Unit,
    onEject: () -> Unit,
    modifier: Modifier = Modifier
) {
    Row(
        modifier = modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(10.dp))
            .background(ChassisBlack)
            .border(1.5.dp, BezelGrey, RoundedCornerShape(10.dp))
            .padding(6.dp),
        horizontalArrangement = Arrangement.spacedBy(5.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        VcrPhysicalKey(
            icon = Icons.Default.FastRewind,
            label = "REW",
            contentDescription = stringResource(R.string.cd_rewind),
            isLatched = transportMode == TransportMode.REW || transportMode == TransportMode.SHUTTLE_REV,
            ledColor = VfdCyan,
            enabled = hasTape,
            hapticsEnabled = hapticsEnabled,
            onClick = onRewind,
            modifier = Modifier
                .weight(1f)
                .testTag("btn_rew")
        )
        VcrPhysicalKey(
            icon = Icons.Default.PlayArrow,
            label = "PLAY",
            contentDescription = stringResource(R.string.cd_play),
            isLatched = transportMode == TransportMode.PLAY || transportMode == TransportMode.BUFFERING,
            ledColor = VfdCyan,
            enabled = hasTape,
            hapticsEnabled = hapticsEnabled,
            onClick = onPlay,
            modifier = Modifier
                .weight(1.15f)
                .testTag("btn_play")
        )
        VcrPhysicalKey(
            icon = Icons.Default.Pause,
            label = "PAUSE",
            contentDescription = stringResource(R.string.cd_pause),
            isLatched = transportMode == TransportMode.PAUSE,
            ledColor = CrispWhite,
            enabled = hasTape,
            hapticsEnabled = hapticsEnabled,
            onClick = onPause,
            modifier = Modifier
                .weight(1f)
                .testTag("btn_pause")
        )
        VcrPhysicalKey(
            icon = Icons.Default.Stop,
            label = "STOP",
            contentDescription = stringResource(R.string.cd_stop),
            isLatched = transportMode == TransportMode.STOP || transportMode == TransportMode.ENDED,
            ledColor = CrispSilver,
            enabled = hasTape,
            hapticsEnabled = hapticsEnabled,
            onClick = onStop,
            modifier = Modifier
                .weight(1f)
                .testTag("btn_stop")
        )
        VcrPhysicalKey(
            icon = Icons.Default.FastForward,
            label = "FF",
            contentDescription = stringResource(R.string.cd_fast_forward),
            isLatched = transportMode == TransportMode.FFWD || transportMode == TransportMode.SHUTTLE_FWD,
            ledColor = VfdCyan,
            enabled = hasTape,
            hapticsEnabled = hapticsEnabled,
            onClick = onFastForward,
            modifier = Modifier
                .weight(1f)
                .testTag("btn_ffwd")
        )
        VcrPhysicalKey(
            icon = Icons.Default.Eject,
            label = "EJECT",
            contentDescription = stringResource(R.string.cd_eject),
            isLatched = false,
            ledColor = VfdCyan,
            enabled = true,
            hapticsEnabled = hapticsEnabled,
            onClick = onEject,
            modifier = Modifier
                .weight(1f)
                .testTag("btn_eject")
        )
    }
}

@Composable
private fun VcrPhysicalKey(
    icon: ImageVector,
    label: String,
    contentDescription: String,
    isLatched: Boolean,
    ledColor: Color,
    enabled: Boolean,
    hapticsEnabled: Boolean,
    onClick: () -> Unit,
    modifier: Modifier = Modifier
) {
    val haptics = LocalHapticFeedback.current
    var isPressed by remember { mutableStateOf(false) }
    val depressed = isPressed || isLatched
    val travelOffset by animateDpAsState(
        targetValue = if (depressed) 2.dp else 0.dp,
        label = "key_travel"
    )
    val keyShape = RoundedCornerShape(6.dp)

    // Key Well
    Box(
        modifier = modifier
            .height(64.dp)
            .clip(keyShape)
            .background(DeckPanelDark)
            .padding(bottom = 2.dp)
            .pointerInput(enabled, onClick) {
                if (!enabled) return@pointerInput
                detectTapGestures(
                    onPress = {
                        isPressed = true
                        if (hapticsEnabled) {
                            haptics.performHapticFeedback(HapticFeedbackType.LongPress)
                        }
                        val released = tryAwaitRelease()
                        isPressed = false
                        if (released) {
                            onClick()
                        }
                    }
                )
            }
    ) {
        // Raised Keycap with top specular highlight and physical depression offset
        Column(
            modifier = Modifier
                .matchParentSize()
                .offset(y = travelOffset)
                .clip(keyShape)
                .background(
                    brush = Brush.verticalGradient(
                        colors = if (depressed) {
                            listOf(ButtonPressedGrey, Color(0xFF101317))
                        } else {
                            listOf(Color(0xFF2D333D), ButtonSurfaceGrey, Color(0xFF191D24))
                        }
                    )
                )
                .border(
                    width = 1.dp,
                    color = when {
                        isLatched -> ledColor.copy(alpha = 0.85f)
                        depressed -> BezelGrey
                        else -> BrushedGrey
                    },
                    shape = keyShape
                )
                .padding(vertical = 6.dp, horizontal = 2.dp),
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.SpaceBetween
        ) {
            // Hardware LED Slit
            Box(
                modifier = Modifier
                    .size(width = 20.dp, height = 3.dp)
                    .clip(RoundedCornerShape(2.dp))
                    .background(
                        when {
                            isLatched -> ledColor
                            enabled -> BrushedGrey.copy(alpha = 0.5f)
                            else -> DeckPanelDark
                        }
                    )
            )

            Icon(
                imageVector = icon,
                contentDescription = contentDescription,
                tint = when {
                    !enabled -> BrushedGrey
                    isLatched -> ledColor
                    else -> CrispWhite
                },
                modifier = Modifier.size(22.dp)
            )

            Text(
                text = label,
                style = MaterialTheme.typography.labelSmall.copy(fontSize = 9.sp),
                color = when {
                    !enabled -> BrushedGrey
                    isLatched -> ledColor
                    else -> EngravedSilver
                },
                maxLines = 1
            )
        }
    }
}
