package com.example.ui.components

import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.spring
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.gestures.awaitEachGesture
import androidx.compose.foundation.gestures.awaitFirstDown
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.hapticfeedback.HapticFeedbackType
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.platform.LocalHapticFeedback
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.player.WheelMode
import com.example.ui.theme.BezelGrey
import com.example.ui.theme.BrushedGrey
import com.example.ui.theme.ButtonPressedGrey
import com.example.ui.theme.ButtonSurfaceGrey
import com.example.ui.theme.ChassisBlack
import com.example.ui.theme.CrispSilver
import com.example.ui.theme.CrispWhite
import com.example.ui.theme.DeckPanelDark
import com.example.ui.theme.DeckSurfaceGrey
import com.example.ui.theme.EngravedSilver
import com.example.ui.theme.VfdCyan
import com.example.ui.theme.VfdCyanContainer
import com.example.ui.theme.VfdGlassBlack
import kotlin.math.PI
import kotlin.math.abs
import kotlin.math.atan2
import kotlin.math.cos
import kotlin.math.sin

@Composable
fun JogShuttleConsole(
    enabled: Boolean,
    wheelMode: WheelMode,
    jogStepSeconds: Int,
    shuttleMultiplier: Int,
    jogDeltaFeedbackSeconds: Int?,
    hapticsEnabled: Boolean,
    onSelectWheelMode: (WheelMode) -> Unit,
    onSelectJogStep: (Int) -> Unit,
    onJogStep: (Int) -> Unit,
    onShuttleVelocityChange: (Int) -> Unit,
    onShuttleRelease: () -> Unit,
    modifier: Modifier = Modifier
) {
    val haptics = LocalHapticFeedback.current
    val currentEnabled by rememberUpdatedState(enabled)
    val currentWheelMode by rememberUpdatedState(wheelMode)
    val currentHaptics by rememberUpdatedState(hapticsEnabled)
    val currentOnJogStep by rememberUpdatedState(onJogStep)
    val currentOnShuttleChange by rememberUpdatedState(onShuttleVelocityChange)
    val currentOnShuttleRelease by rememberUpdatedState(onShuttleRelease)

    var jogVisualAngle by remember { mutableFloatStateOf(-90f) }
    var shuttleTargetAngle by remember { mutableFloatStateOf(0f) }
    var isTouchingWheel by remember { mutableStateOf(false) }
    var lastShuttleTier by remember { mutableIntStateOf(0) }

    val animatedShuttleAngle by animateFloatAsState(
        targetValue = shuttleTargetAngle,
        animationSpec = spring(dampingRatio = 0.62f, stiffness = 360f),
        label = "shuttle_return"
    )

    val displayAngle = if (wheelMode == WheelMode.JOG) {
        jogVisualAngle
    } else {
        -90f + animatedShuttleAngle
    }

    Row(
        modifier = modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(12.dp))
            .background(DeckPanelDark)
            .border(1.5.dp, BezelGrey, RoundedCornerShape(12.dp))
            .padding(horizontal = 12.dp, vertical = 10.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.SpaceBetween
    ) {
        // Left Hardware Mode Switches (JOG vs SHUTTLE + Step Resolution)
        Column(
            modifier = Modifier.width(106.dp),
            verticalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            Text(
                text = "DIAL MODE",
                style = MaterialTheme.typography.labelSmall,
                color = EngravedSilver
            )
            HardwareSwitchButton(
                label = "JOG",
                subLabel = "STEP SCRUB",
                selected = wheelMode == WheelMode.JOG,
                onClick = {
                    if (hapticsEnabled) haptics.performHapticFeedback(HapticFeedbackType.LongPress)
                    onSelectWheelMode(WheelMode.JOG)
                },
                modifier = Modifier.testTag("wheel_mode_jog")
            )
            HardwareSwitchButton(
                label = "SHUTTLE",
                subLabel = "SPEED RING",
                selected = wheelMode == WheelMode.SHUTTLE,
                onClick = {
                    if (hapticsEnabled) haptics.performHapticFeedback(HapticFeedbackType.LongPress)
                    onSelectWheelMode(WheelMode.SHUTTLE)
                },
                modifier = Modifier.testTag("wheel_mode_shuttle")
            )
        }

        // Centerpiece Precision Jog / Shuttle Dial
        Box(
            modifier = Modifier
                .size(164.dp)
                .semantics { contentDescription = "Jog Shuttle Wheel" }
                .testTag("jog_shuttle_wheel")
                .pointerInput(Unit) {
                    awaitEachGesture {
                        val down = awaitFirstDown(requireUnconsumed = false)
                        if (!currentEnabled) return@awaitEachGesture
                        isTouchingWheel = true
                        val center = Offset(size.width / 2f, size.height / 2f)
                        var prevAngle = atan2(
                            down.position.y - center.y,
                            down.position.x - center.x
                        ) * (180f / PI.toFloat())
                        var jogAccumulator = 0f
                        var shuttleAccumulator = 0f
                        lastShuttleTier = 0

                        while (true) {
                            val event = awaitPointerEvent()
                            val change = event.changes.firstOrNull() ?: break
                            if (!change.pressed) {
                                change.consume()
                                break
                            }
                            change.consume()
                            val curAngle = atan2(
                                change.position.y - center.y,
                                change.position.x - center.x
                            ) * (180f / PI.toFloat())

                            var delta = curAngle - prevAngle
                            if (delta > 180f) delta -= 360f
                            if (delta < -180f) delta += 360f
                            prevAngle = curAngle

                            if (currentWheelMode == WheelMode.JOG) {
                                jogVisualAngle += delta
                                jogAccumulator += delta
                                val threshold = 18f
                                while (abs(jogAccumulator) >= threshold) {
                                    val dir = if (jogAccumulator > 0f) 1 else -1
                                    jogAccumulator -= dir * threshold
                                    if (currentHaptics) {
                                        haptics.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                                    }
                                    currentOnJogStep(dir)
                                }
                            } else {
                                shuttleAccumulator = (shuttleAccumulator + delta).coerceIn(-120f, 120f)
                                shuttleTargetAngle = shuttleAccumulator
                                val tier = when {
                                    shuttleAccumulator >= 90f -> 8
                                    shuttleAccumulator >= 55f -> 4
                                    shuttleAccumulator >= 22f -> 2
                                    shuttleAccumulator <= -90f -> -8
                                    shuttleAccumulator <= -55f -> -4
                                    shuttleAccumulator <= -22f -> -2
                                    else -> 0
                                }
                                if (tier != lastShuttleTier) {
                                    lastShuttleTier = tier
                                    if (currentHaptics) {
                                        haptics.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                                    }
                                    currentOnShuttleChange(tier)
                                }
                            }
                        }

                        isTouchingWheel = false
                        if (currentWheelMode == WheelMode.SHUTTLE) {
                            shuttleTargetAngle = 0f
                            lastShuttleTier = 0
                            currentOnShuttleRelease()
                        }
                    }
                },
            contentAlignment = Alignment.Center
        ) {
            Canvas(modifier = Modifier.fillMaxSize()) {
                val center = Offset(size.width / 2f, size.height / 2f)
                val outerRadius = size.minDimension / 2f - 4.dp.toPx()
                val dialRadius = outerRadius - 12.dp.toPx()

                // Recessed Wheel Well
                drawCircle(
                    color = ChassisBlack,
                    radius = outerRadius,
                    center = center
                )

                // Outer Shuttle/Jog Scale Tick Marks
                val tickCount = 24
                for (i in 0 until tickCount) {
                    val deg = -90f + (i * (360f / tickCount))
                    val rad = Math.toRadians(deg.toDouble())
                    val isCardinal = i % 6 == 0
                    val innerT = outerRadius - (if (isCardinal) 8.dp.toPx() else 5.dp.toPx())
                    val outerT = outerRadius - 1.dp.toPx()
                    drawLine(
                        color = if (isCardinal && enabled) VfdCyan.copy(alpha = 0.7f) else BrushedGrey,
                        start = Offset(
                            center.x + cos(rad).toFloat() * innerT,
                            center.y + sin(rad).toFloat() * innerT
                        ),
                        end = Offset(
                            center.x + cos(rad).toFloat() * outerT,
                            center.y + sin(rad).toFloat() * outerT
                        ),
                        strokeWidth = if (isCardinal) 2.dp.toPx() else 1.2.dp.toPx(),
                        cap = StrokeCap.Round
                    )
                }

                // Active Shuttle Deflection Arc
                if (wheelMode == WheelMode.SHUTTLE && abs(animatedShuttleAngle) > 4f) {
                    val arcPadding = outerRadius - 9.dp.toPx()
                    drawArc(
                        color = VfdCyan,
                        startAngle = -90f,
                        sweepAngle = animatedShuttleAngle,
                        useCenter = false,
                        topLeft = Offset(center.x - arcPadding, center.y - arcPadding),
                        size = Size(arcPadding * 2f, arcPadding * 2f),
                        style = Stroke(width = 4.dp.toPx(), cap = StrokeCap.Round)
                    )
                }

                // Brushed Metallic Dial Body
                drawCircle(
                    brush = Brush.radialGradient(
                        colors = listOf(ButtonSurfaceGrey, DeckSurfaceGrey, Color(0xFF14171C)),
                        center = center,
                        radius = dialRadius
                    ),
                    radius = dialRadius,
                    center = center
                )

                // Knurled Outer Grip Ring
                val gripNotches = 36
                for (i in 0 until gripNotches) {
                    val deg = displayAngle + (i * (360f / gripNotches))
                    val rad = Math.toRadians(deg.toDouble())
                    val r1 = dialRadius - 5.dp.toPx()
                    val r2 = dialRadius - 1.dp.toPx()
                    drawLine(
                        color = CrispSilver.copy(alpha = 0.25f),
                        start = Offset(
                            center.x + cos(rad).toFloat() * r1,
                            center.y + sin(rad).toFloat() * r1
                        ),
                        end = Offset(
                            center.x + cos(rad).toFloat() * r2,
                            center.y + sin(rad).toFloat() * r2
                        ),
                        strokeWidth = 1.5.dp.toPx()
                    )
                }

                // Dial Rim Bevel + Active Cyan Glow Ring
                drawCircle(
                    color = if (isTouchingWheel && enabled) VfdCyan else BezelGrey,
                    radius = dialRadius,
                    center = center,
                    style = Stroke(width = if (isTouchingWheel && enabled) 2.5.dp.toPx() else 1.8.dp.toPx())
                )

                // Recessed Finger Dimple that rotates around the dial
                val dimpleDist = dialRadius * 0.64f
                val dimpleRad = Math.toRadians(displayAngle.toDouble())
                val dimplePos = Offset(
                    center.x + cos(dimpleRad).toFloat() * dimpleDist,
                    center.y + sin(dimpleRad).toFloat() * dimpleDist
                )
                drawCircle(
                    color = ChassisBlack,
                    radius = 13.dp.toPx(),
                    center = dimplePos
                )
                drawCircle(
                    color = if (enabled) VfdCyan else BrushedGrey,
                    radius = 12.dp.toPx(),
                    center = dimplePos,
                    style = Stroke(width = 1.5.dp.toPx())
                )
                drawCircle(
                    color = if (isTouchingWheel && enabled) VfdCyan else CrispSilver.copy(alpha = 0.6f),
                    radius = 3.5.dp.toPx(),
                    center = dimplePos
                )

                // Inner Hub Ring
                drawCircle(
                    color = VfdGlassBlack,
                    radius = dialRadius * 0.36f,
                    center = center
                )
                drawCircle(
                    color = if (enabled) VfdCyan.copy(alpha = 0.55f) else BrushedGrey,
                    radius = dialRadius * 0.36f,
                    center = center,
                    style = Stroke(width = 1.2.dp.toPx())
                )
            }

            // Center Hub Label
            Column(horizontalAlignment = Alignment.CenterHorizontally) {
                val centerText = when {
                    !enabled -> "IDLE"
                    wheelMode == WheelMode.SHUTTLE && shuttleMultiplier != 0 -> {
                        val prefix = if (shuttleMultiplier > 0) "+" else ""
                        "$prefix${shuttleMultiplier}X"
                    }
                    wheelMode == WheelMode.JOG && jogDeltaFeedbackSeconds != null -> {
                        val prefix = if (jogDeltaFeedbackSeconds >= 0) "+" else ""
                        "$prefix${jogDeltaFeedbackSeconds}s"
                    }
                    wheelMode == WheelMode.JOG -> "JOG"
                    else -> "0X"
                }
                Text(
                    text = centerText,
                    style = MaterialTheme.typography.labelLarge.copy(
                        fontSize = 13.sp,
                        fontWeight = FontWeight.Bold
                    ),
                    color = if (enabled) VfdCyan else EngravedSilver
                )
            }
        }

        // Right Precision / Step Controls
        Column(
            modifier = Modifier.width(78.dp),
            verticalArrangement = Arrangement.spacedBy(8.dp),
            horizontalAlignment = Alignment.End
        ) {
            Text(
                text = if (wheelMode == WheelMode.JOG) "STEP" else "RING",
                style = MaterialTheme.typography.labelSmall,
                color = EngravedSilver
            )
            if (wheelMode == WheelMode.JOG) {
                HardwareSwitchButton(
                    label = "1 SEC",
                    subLabel = "FINE",
                    selected = jogStepSeconds == 1,
                    onClick = {
                        if (hapticsEnabled) haptics.performHapticFeedback(HapticFeedbackType.LongPress)
                        onSelectJogStep(1)
                    },
                    modifier = Modifier.testTag("jog_step_1s")
                )
                HardwareSwitchButton(
                    label = "5 SEC",
                    subLabel = "COARSE",
                    selected = jogStepSeconds == 5,
                    onClick = {
                        if (hapticsEnabled) haptics.performHapticFeedback(HapticFeedbackType.LongPress)
                        onSelectJogStep(5)
                    },
                    modifier = Modifier.testTag("jog_step_5s")
                )
            } else {
                Box(
                    modifier = Modifier
                        .fillMaxWidth()
                        .clip(RoundedCornerShape(6.dp))
                        .background(VfdGlassBlack)
                        .border(1.dp, BezelGrey, RoundedCornerShape(6.dp))
                        .padding(horizontal = 6.dp, vertical = 10.dp),
                    contentAlignment = Alignment.Center
                ) {
                    Text(
                        text = if (shuttleMultiplier == 0) "TURN\n& HOLD" else "${shuttleMultiplier}X\nACTIVE",
                        style = MaterialTheme.typography.labelSmall,
                        color = if (shuttleMultiplier != 0) VfdCyan else CrispSilver
                    )
                }
            }
        }
    }
}

@Composable
private fun HardwareSwitchButton(
    label: String,
    subLabel: String,
    selected: Boolean,
    onClick: () -> Unit,
    modifier: Modifier = Modifier
) {
    val shape = RoundedCornerShape(6.dp)
    Box(
        modifier = modifier
            .fillMaxWidth()
            .height(48.dp)
            .clip(shape)
            .background(if (selected) VfdCyanContainer else ButtonSurfaceGrey)
            .border(
                width = 1.2.dp,
                color = if (selected) VfdCyan else BezelGrey,
                shape = shape
            )
            .clickable { onClick() }
            .padding(horizontal = 8.dp, vertical = 4.dp),
        contentAlignment = Alignment.CenterStart
    ) {
        Column {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(5.dp)
            ) {
                Box(
                    modifier = Modifier
                        .size(6.dp)
                        .clip(CircleShape)
                        .background(if (selected) VfdCyan else BrushedGrey)
                )
                Text(
                    text = label,
                    style = MaterialTheme.typography.labelLarge,
                    color = if (selected) VfdCyan else CrispWhite
                )
            }
            Spacer(Modifier.height(1.dp))
            Text(
                text = subLabel,
                style = MaterialTheme.typography.labelSmall.copy(fontSize = 9.sp),
                color = if (selected) CrispSilver else EngravedSilver
            )
        }
    }
}
