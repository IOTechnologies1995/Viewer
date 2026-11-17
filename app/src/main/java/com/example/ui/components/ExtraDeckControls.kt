package com.example.ui.components

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.Bookmark
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.GraphicEq
import androidx.compose.material.icons.filled.Loop
import androidx.compose.material.icons.filled.Star
import androidx.compose.material.icons.filled.Tv
import androidx.compose.material.icons.filled.VolumeOff
import androidx.compose.material.icons.filled.VolumeUp
import androidx.compose.material.icons.outlined.StarBorder
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.hapticfeedback.HapticFeedbackType
import androidx.compose.ui.platform.LocalHapticFeedback
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.data.model.CueMarkerEntity
import com.example.player.VcrDeckUiState
import com.example.player.formatVcrTimecode
import com.example.ui.theme.BezelGrey
import com.example.ui.theme.BrushedGrey
import com.example.ui.theme.ButtonSurfaceGrey
import com.example.ui.theme.ChassisBlack
import com.example.ui.theme.CrispSilver
import com.example.ui.theme.CrispWhite
import com.example.ui.theme.DeckPanelDark
import com.example.ui.theme.EngravedSilver
import com.example.ui.theme.VfdCyan
import com.example.ui.theme.VfdCyanContainer
import com.example.ui.theme.VfdGlassBlack

@Composable
fun ExtraDeckControls(
    uiState: VcrDeckUiState,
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
    val hasTape = uiState.currentTape != null
    val haptics = LocalHapticFeedback.current
    val hapticsOn = uiState.settings.hapticsEnabled

    Column(
        modifier = modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(12.dp))
            .background(DeckPanelDark)
            .border(1.5.dp, BezelGrey, RoundedCornerShape(12.dp))
            .padding(10.dp),
        verticalArrangement = Arrangement.spacedBy(10.dp)
    ) {
        // Section 1: A-B Loop & Tape Speed
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(8.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            // A-B Loop Controls
            Column(
                modifier = Modifier.weight(1f),
                verticalArrangement = Arrangement.spacedBy(4.dp)
            ) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(4.dp)
                ) {
                    Icon(
                        imageVector = Icons.Default.Loop,
                        contentDescription = null,
                        tint = VfdCyan,
                        modifier = Modifier.size(13.dp)
                    )
                    Text(
                        text = "A-B LOOP",
                        style = MaterialTheme.typography.labelSmall,
                        color = EngravedSilver
                    )
                    if (uiState.loopStartSeconds != null) {
                        val aStr = formatVcrTimecode(uiState.loopStartSeconds)
                        val bStr = uiState.loopEndSeconds?.let { formatVcrTimecode(it) } ?: "--:--"
                        Text(
                            text = "$aStr→$bStr",
                            style = MaterialTheme.typography.labelSmall,
                            color = VfdCyan
                        )
                    }
                }
                Row(horizontalArrangement = Arrangement.spacedBy(4.dp)) {
                    MiniHardwareButton(
                        text = "SET A",
                        active = uiState.loopStartSeconds != null,
                        enabled = hasTape,
                        onClick = {
                            if (hapticsOn) haptics.performHapticFeedback(HapticFeedbackType.LongPress)
                            onSetLoopA()
                        },
                        modifier = Modifier
                            .weight(1f)
                            .testTag("btn_loop_a")
                    )
                    MiniHardwareButton(
                        text = "SET B",
                        active = uiState.loopEndSeconds != null,
                        enabled = hasTape && uiState.loopStartSeconds != null,
                        onClick = {
                            if (hapticsOn) haptics.performHapticFeedback(HapticFeedbackType.LongPress)
                            onSetLoopB()
                        },
                        modifier = Modifier
                            .weight(1f)
                            .testTag("btn_loop_b")
                    )
                    MiniHardwareButton(
                        text = "CLR",
                        active = false,
                        enabled = hasTape && (uiState.loopStartSeconds != null || uiState.loopEndSeconds != null),
                        onClick = {
                            if (hapticsOn) haptics.performHapticFeedback(HapticFeedbackType.LongPress)
                            onClearLoop()
                        },
                        modifier = Modifier
                            .weight(0.8f)
                            .testTag("btn_loop_clear")
                    )
                }
            }
        }

        // Section 2: Tape Speed Selector (Slow-Mo to 2X)
        Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
            Text(
                text = "TAPE SPEED / SLOW-MO",
                style = MaterialTheme.typography.labelSmall,
                color = EngravedSilver
            )
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(4.dp)
            ) {
                val speeds = listOf(0.25f to "0.25X", 0.5f to "0.5X", 1.0f to "1.0X", 1.5f to "1.5X", 2.0f to "2.0X")
                speeds.forEach { (rate, label) ->
                    MiniHardwareButton(
                        text = label,
                        active = uiState.playbackSpeed == rate,
                        enabled = hasTape,
                        onClick = {
                            if (hapticsOn) haptics.performHapticFeedback(HapticFeedbackType.LongPress)
                            onSelectSpeed(rate)
                        },
                        modifier = Modifier
                            .weight(1f)
                            .testTag("btn_speed_$label")
                    )
                }
            }
        }

        // Section 3: Audio / CRT / OSD / Favorite / +Cue Strip
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .horizontalScroll(rememberScrollState()),
            horizontalArrangement = Arrangement.spacedBy(6.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            HardwareToggleChip(
                icon = if (uiState.isMuted) Icons.Default.VolumeOff else Icons.Default.VolumeUp,
                label = if (uiState.isMuted) "MUTED" else "AUDIO",
                active = uiState.isMuted,
                enabled = hasTape,
                onClick = onToggleMute,
                modifier = Modifier.testTag("chip_mute")
            )
            HardwareToggleChip(
                icon = Icons.Default.Tv,
                label = "CRT FX",
                active = uiState.settings.crtScanlinesEnabled,
                enabled = true,
                onClick = onToggleCrtFx,
                modifier = Modifier.testTag("chip_crt_fx")
            )
            HardwareToggleChip(
                icon = Icons.Default.GraphicEq,
                label = "OSD",
                active = uiState.settings.osdEnabled,
                enabled = true,
                onClick = onToggleOsd,
                modifier = Modifier.testTag("chip_osd")
            )
            HardwareToggleChip(
                icon = if (uiState.currentTape?.isFavorite == true) Icons.Default.Star else Icons.Outlined.StarBorder,
                label = "STAR",
                active = uiState.currentTape?.isFavorite == true,
                enabled = hasTape,
                onClick = onToggleFavorite,
                modifier = Modifier.testTag("chip_favorite")
            )
            HardwareToggleChip(
                icon = Icons.Default.Add,
                label = "ADD CUE",
                active = false,
                enabled = hasTape,
                onClick = onOpenAddCue,
                modifier = Modifier.testTag("chip_add_cue")
            )
        }

        // Section 4: Timestamped Tape Cue Bookmarks
        if (uiState.currentCues.isNotEmpty()) {
            Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(4.dp)
                ) {
                    Icon(
                        imageVector = Icons.Default.Bookmark,
                        contentDescription = null,
                        tint = VfdCyan,
                        modifier = Modifier.size(13.dp)
                    )
                    Text(
                        text = "TAPE CUE MARKERS",
                        style = MaterialTheme.typography.labelSmall,
                        color = EngravedSilver
                    )
                }
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .horizontalScroll(rememberScrollState()),
                    horizontalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    uiState.currentCues.forEach { cue ->
                        Row(
                            modifier = Modifier
                                .clip(RoundedCornerShape(6.dp))
                                .background(VfdGlassBlack)
                                .border(1.dp, VfdCyan.copy(alpha = 0.6f), RoundedCornerShape(6.dp))
                                .clickable {
                                    if (hapticsOn) haptics.performHapticFeedback(HapticFeedbackType.LongPress)
                                    onJumpToCue(cue)
                                }
                                .padding(start = 8.dp, end = 4.dp, top = 6.dp, bottom = 6.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(6.dp)
                        ) {
                            Text(
                                text = formatVcrTimecode(cue.timestampSeconds),
                                style = MaterialTheme.typography.labelMedium,
                                color = VfdCyan
                            )
                            Text(
                                text = cue.label,
                                style = MaterialTheme.typography.labelSmall,
                                color = CrispWhite,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis
                            )
                            Icon(
                                imageVector = Icons.Default.Close,
                                contentDescription = "Delete Cue",
                                tint = EngravedSilver,
                                modifier = Modifier
                                    .size(16.dp)
                                    .clickable { onDeleteCue(cue) }
                            )
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun MiniHardwareButton(
    text: String,
    active: Boolean,
    enabled: Boolean,
    onClick: () -> Unit,
    modifier: Modifier = Modifier
) {
    val shape = RoundedCornerShape(5.dp)
    Box(
        modifier = modifier
            .height(40.dp)
            .clip(shape)
            .background(
                when {
                    active -> VfdCyanContainer
                    enabled -> ButtonSurfaceGrey
                    else -> ChassisBlack
                }
            )
            .border(
                width = 1.dp,
                color = when {
                    active -> VfdCyan
                    enabled -> BezelGrey
                    else -> DeckPanelDark
                },
                shape = shape
            )
            .clickable(enabled = enabled) { onClick() }
            .padding(horizontal = 4.dp),
        contentAlignment = Alignment.Center
    ) {
        Text(
            text = text,
            style = MaterialTheme.typography.labelSmall.copy(fontSize = 10.sp),
            color = when {
                active -> VfdCyan
                enabled -> CrispWhite
                else -> BrushedGrey
            },
            maxLines = 1
        )
    }
}

@Composable
private fun HardwareToggleChip(
    icon: ImageVector,
    label: String,
    active: Boolean,
    enabled: Boolean,
    onClick: () -> Unit,
    modifier: Modifier = Modifier
) {
    val shape = RoundedCornerShape(6.dp)
    Row(
        modifier = modifier
            .height(40.dp)
            .clip(shape)
            .background(if (active) VfdCyanContainer else ButtonSurfaceGrey)
            .border(1.dp, if (active) VfdCyan else BezelGrey, shape)
            .clickable(enabled = enabled) { onClick() }
            .padding(horizontal = 10.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(5.dp)
    ) {
        Icon(
            imageVector = icon,
            contentDescription = label,
            tint = when {
                !enabled -> BrushedGrey
                active -> VfdCyan
                else -> CrispSilver
            },
            modifier = Modifier.size(16.dp)
        )
        Text(
            text = label,
            style = MaterialTheme.typography.labelSmall,
            color = when {
                !enabled -> BrushedGrey
                active -> VfdCyan
                else -> CrispWhite
            },
            maxLines = 1
        )
    }
}
