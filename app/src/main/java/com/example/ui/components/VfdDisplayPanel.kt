package com.example.ui.components

import androidx.compose.animation.core.LinearEasing
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.tween
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.gestures.detectTapGestures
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
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.drawscope.rotate
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.data.model.CounterDisplayMode
import com.example.player.TransportMode
import com.example.player.VcrDeckUiState
import com.example.player.formatVcrCounter
import com.example.player.formatVcrTimecode
import com.example.ui.theme.BezelGrey
import com.example.ui.theme.BrushedGrey
import com.example.ui.theme.CrispSilver
import com.example.ui.theme.CrispWhite
import com.example.ui.theme.DeckPanelDark
import com.example.ui.theme.EngravedSilver
import com.example.ui.theme.VfdCyan
import com.example.ui.theme.VfdCyanContainer
import com.example.ui.theme.VfdCyanDim
import com.example.ui.theme.VfdGlassBlack
import kotlin.math.cos
import kotlin.math.sin

@Composable
fun VfdDisplayPanel(
    uiState: VcrDeckUiState,
    onCycleCounterMode: () -> Unit,
    onSeekToSeconds: (Double) -> Unit,
    modifier: Modifier = Modifier
) {
    val shape = RoundedCornerShape(10.dp)
    val isMovingForward = uiState.transportMode == TransportMode.PLAY ||
        uiState.transportMode == TransportMode.FFWD ||
        uiState.transportMode == TransportMode.SHUTTLE_FWD
    val isMovingReverse = uiState.transportMode == TransportMode.REW ||
        uiState.transportMode == TransportMode.SHUTTLE_REV
    val isFast = uiState.transportMode == TransportMode.FFWD ||
        uiState.transportMode == TransportMode.REW ||
        uiState.transportMode == TransportMode.SHUTTLE_FWD ||
        uiState.transportMode == TransportMode.SHUTTLE_REV

    Column(
        modifier = modifier
            .fillMaxWidth()
            .clip(shape)
            .background(VfdGlassBlack)
            .border(1.5.dp, BezelGrey, shape)
            .padding(horizontal = 12.dp, vertical = 10.dp),
        verticalArrangement = Arrangement.spacedBy(8.dp)
    ) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.SpaceBetween
        ) {
            // Left: Animated Dual VHS Tape Reels + Mode Badge
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                CassetteReelWindow(
                    isPlayingForward = isMovingForward,
                    isPlayingReverse = isMovingReverse,
                    isFast = isFast
                )
                Column(verticalArrangement = Arrangement.spacedBy(2.dp)) {
                    Text(
                        text = uiState.transportMode.osdLabel,
                        style = MaterialTheme.typography.labelLarge,
                        color = if (uiState.currentTape != null) VfdCyan else EngravedSilver
                    )
                    Text(
                        text = "${uiState.playbackSpeed}X  ${uiState.settings.counterMode.badge}",
                        style = MaterialTheme.typography.labelSmall,
                        color = CrispSilver
                    )
                }
            }

            // Center-Right: Glowing Cyan VFD Timecode (tap to cycle Elapsed / Remain / Counter)
            Column(
                horizontalAlignment = Alignment.End,
                modifier = Modifier
                    .clip(RoundedCornerShape(6.dp))
                    .clickable { onCycleCounterMode() }
                    .padding(horizontal = 6.dp, vertical = 2.dp)
                    .testTag("vfd_timecode_display")
            ) {
                val mainDisplay = when (uiState.settings.counterMode) {
                    CounterDisplayMode.ELAPSED -> formatVcrTimecode(uiState.currentTimeSeconds)
                    CounterDisplayMode.REMAINING -> {
                        val rem = (uiState.durationSeconds - uiState.currentTimeSeconds).coerceAtLeast(0.0)
                        "-${formatVcrTimecode(rem)}"
                    }
                    CounterDisplayMode.COUNTER -> "CNT ${formatVcrCounter(uiState.currentTimeSeconds)}"
                }
                Text(
                    text = mainDisplay,
                    style = MaterialTheme.typography.displaySmall.copy(
                        fontSize = 24.sp,
                        fontWeight = FontWeight.Bold
                    ),
                    color = if (uiState.currentTape != null) VfdCyan else VfdCyanDim
                )
                Row(
                    horizontalArrangement = Arrangement.spacedBy(6.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    if (uiState.isMuted) {
                        VfdBadge(text = "MUTE", active = true)
                    }
                    if (uiState.loopStartSeconds != null || uiState.loopEndSeconds != null) {
                        VfdBadge(
                            text = if (uiState.loopEndSeconds != null) "A↔B" else "A→",
                            active = true
                        )
                    }
                    Text(
                        text = "/ ${formatVcrTimecode(uiState.durationSeconds)}",
                        style = MaterialTheme.typography.labelSmall,
                        color = EngravedSilver
                    )
                }
            }
        }

        // Interactive Tape Track Scrub Bar with A-B Loop Brackets and Cue Markers
        TapeTrackScrubBar(
            currentSeconds = uiState.currentTimeSeconds,
            durationSeconds = uiState.durationSeconds,
            loopStartSeconds = uiState.loopStartSeconds,
            loopEndSeconds = uiState.loopEndSeconds,
            cueTimestamps = uiState.currentCues.map { it.timestampSeconds },
            enabled = uiState.currentTape != null && uiState.durationSeconds > 0.0,
            onSeekToSeconds = onSeekToSeconds
        )
    }
}

@Composable
private fun VfdBadge(text: String, active: Boolean) {
    Box(
        modifier = Modifier
            .clip(RoundedCornerShape(3.dp))
            .background(if (active) VfdCyanContainer else DeckPanelDark)
            .border(1.dp, if (active) VfdCyan else BrushedGrey, RoundedCornerShape(3.dp))
            .padding(horizontal = 5.dp, vertical = 1.dp)
    ) {
        Text(
            text = text,
            style = MaterialTheme.typography.labelSmall,
            color = if (active) VfdCyan else EngravedSilver
        )
    }
}

@Composable
private fun CassetteReelWindow(
    isPlayingForward: Boolean,
    isPlayingReverse: Boolean,
    isFast: Boolean
) {
    val infiniteTransition = rememberInfiniteTransition(label = "tape_reels")
    val animAngle by infiniteTransition.animateFloat(
        initialValue = 0f,
        targetValue = 360f,
        animationSpec = infiniteRepeatable(
            animation = tween(
                durationMillis = if (isFast) 650 else 2400,
                easing = LinearEasing
            ),
            repeatMode = RepeatMode.Restart
        ),
        label = "reel_rotation"
    )

    val effectiveAngle = when {
        isPlayingForward -> animAngle
        isPlayingReverse -> -animAngle
        else -> 18f
    }

    Box(
        modifier = Modifier
            .size(width = 74.dp, height = 36.dp)
            .clip(RoundedCornerShape(6.dp))
            .background(DeckPanelDark)
            .border(1.dp, BezelGrey, RoundedCornerShape(6.dp)),
        contentAlignment = Alignment.Center
    ) {
        Canvas(modifier = Modifier.size(width = 66.dp, height = 28.dp)) {
            val leftCenter = Offset(size.width * 0.27f, size.height / 2f)
            val rightCenter = Offset(size.width * 0.73f, size.height / 2f)
            val outerR = size.height * 0.42f

            // Tape bridge line between reels
            drawLine(
                color = BrushedGrey,
                start = Offset(leftCenter.x, leftCenter.y + outerR * 0.65f),
                end = Offset(rightCenter.x, rightCenter.y + outerR * 0.65f),
                strokeWidth = 2f
            )

            listOf(leftCenter, rightCenter).forEach { center ->
                drawCircle(
                    color = CrispSilver.copy(alpha = 0.35f),
                    radius = outerR,
                    center = center,
                    style = Stroke(width = 2f)
                )
                rotate(degrees = effectiveAngle, pivot = center) {
                    for (i in 0 until 3) {
                        val rad = Math.toRadians((i * 120).toDouble())
                        val endX = center.x + cos(rad).toFloat() * (outerR * 0.78f)
                        val endY = center.y + sin(rad).toFloat() * (outerR * 0.78f)
                        drawLine(
                            color = if (isPlayingForward || isPlayingReverse) VfdCyan else CrispSilver,
                            start = center,
                            end = Offset(endX, endY),
                            strokeWidth = 2.4f,
                            cap = StrokeCap.Round
                        )
                    }
                }
                drawCircle(
                    color = VfdGlassBlack,
                    radius = outerR * 0.28f,
                    center = center
                )
                drawCircle(
                    color = if (isPlayingForward || isPlayingReverse) VfdCyan else EngravedSilver,
                    radius = outerR * 0.28f,
                    center = center,
                    style = Stroke(width = 1.5f)
                )
            }
        }
    }
}

@Composable
private fun TapeTrackScrubBar(
    currentSeconds: Double,
    durationSeconds: Double,
    loopStartSeconds: Double?,
    loopEndSeconds: Double?,
    cueTimestamps: List<Double>,
    enabled: Boolean,
    onSeekToSeconds: (Double) -> Unit
) {
    val progress = if (durationSeconds > 0.0) {
        (currentSeconds / durationSeconds).toFloat().coerceIn(0f, 1f)
    } else {
        0f
    }

    Box(
        modifier = Modifier
            .fillMaxWidth()
            .height(22.dp)
            .pointerInput(enabled, durationSeconds) {
                if (!enabled) return@pointerInput
                detectTapGestures { offset ->
                    val fraction = (offset.x / size.width.toFloat()).coerceIn(0f, 1f)
                    onSeekToSeconds(fraction * durationSeconds)
                }
            }
            .testTag("vfd_scrub_bar"),
        contentAlignment = Alignment.Center
    ) {
        Canvas(
            modifier = Modifier
                .fillMaxWidth()
                .height(14.dp)
        ) {
            val trackHeight = 6.dp.toPx()
            val trackTop = (size.height - trackHeight) / 2f

            // Background recessed track
            drawRoundRect(
                color = Color(0xFF141B20),
                topLeft = Offset(0f, trackTop),
                size = Size(size.width, trackHeight),
                cornerRadius = CornerRadius(3.dp.toPx())
            )

            // A-B Loop Highlight Span
            if (durationSeconds > 0.0 && loopStartSeconds != null) {
                val aFrac = (loopStartSeconds / durationSeconds).toFloat().coerceIn(0f, 1f)
                val bFrac = ((loopEndSeconds ?: currentSeconds) / durationSeconds)
                    .toFloat()
                    .coerceIn(aFrac, 1f)
                val startX = aFrac * size.width
                val spanW = ((bFrac - aFrac) * size.width).coerceAtLeast(3f)
                drawRoundRect(
                    color = VfdCyan.copy(alpha = 0.28f),
                    topLeft = Offset(startX, trackTop - 2.dp.toPx()),
                    size = Size(spanW, trackHeight + 4.dp.toPx()),
                    cornerRadius = CornerRadius(2.dp.toPx())
                )
                drawLine(
                    color = VfdCyan,
                    start = Offset(startX, 0f),
                    end = Offset(startX, size.height),
                    strokeWidth = 2.dp.toPx()
                )
                if (loopEndSeconds != null) {
                    val endX = (loopEndSeconds / durationSeconds).toFloat().coerceIn(0f, 1f) * size.width
                    drawLine(
                        color = VfdCyan,
                        start = Offset(endX, 0f),
                        end = Offset(endX, size.height),
                        strokeWidth = 2.dp.toPx()
                    )
                }
            }

            // Cue Marker Ticks
            if (durationSeconds > 0.0) {
                cueTimestamps.forEach { cueSec ->
                    val cx = (cueSec / durationSeconds).toFloat().coerceIn(0f, 1f) * size.width
                    drawLine(
                        color = CrispWhite.copy(alpha = 0.85f),
                        start = Offset(cx, 1.dp.toPx()),
                        end = Offset(cx, size.height - 1.dp.toPx()),
                        strokeWidth = 1.8.dp.toPx()
                    )
                }
            }

            // Active Cyan Progress Fill
            if (progress > 0f) {
                drawRoundRect(
                    color = VfdCyan,
                    topLeft = Offset(0f, trackTop),
                    size = Size(size.width * progress, trackHeight),
                    cornerRadius = CornerRadius(3.dp.toPx())
                )
            }

            // Playhead Indicator Thumb
            if (enabled) {
                val headX = (size.width * progress).coerceIn(4.dp.toPx(), size.width - 4.dp.toPx())
                drawCircle(
                    color = CrispWhite,
                    radius = 5.5.dp.toPx(),
                    center = Offset(headX, size.height / 2f)
                )
                drawCircle(
                    color = VfdCyan,
                    radius = 3.dp.toPx(),
                    center = Offset(headX, size.height / 2f)
                )
            }
        }
    }
}
