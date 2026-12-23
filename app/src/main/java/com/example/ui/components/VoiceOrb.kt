package com.example.ui.components

import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.LinearEasing
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.Spring
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.spring
import androidx.compose.animation.core.tween
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.clickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.AutoAwesome
import androidx.compose.material.icons.rounded.Code
import androidx.compose.material.icons.rounded.GraphicEq
import androidx.compose.material.icons.rounded.Hearing
import androidx.compose.material.icons.rounded.Mic
import androidx.compose.material.icons.rounded.PhonelinkSetup
import androidx.compose.material.icons.rounded.WarningAmber
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.drawscope.rotate
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.unit.dp
import com.example.data.EngineType
import com.example.data.OrbState
import com.example.ui.theme.CoralRose
import com.example.ui.theme.ElectricCyan
import com.example.ui.theme.EmeraldMint
import com.example.ui.theme.IndigoViolet
import com.example.ui.theme.SoftTeal
import com.example.ui.theme.VoidObsidian
import com.example.ui.theme.WarmAmber
import kotlin.math.cos
import kotlin.math.sin

@Composable
fun VoiceOrb(
    orbState: OrbState,
    engineType: EngineType,
    rmsLevel: Float,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val targetPrimary = when (orbState) {
        OrbState.LISTENING -> ElectricCyan
        OrbState.ARMED -> EmeraldMint
        OrbState.THINKING -> when (engineType) {
            EngineType.GEMINI -> IndigoViolet
            EngineType.HUGGING_FACE -> WarmAmber
            EngineType.OFFLINE_LOCAL -> EmeraldMint
        }
        OrbState.SPEAKING -> SoftTeal
        OrbState.OPERATING -> ElectricCyan
        OrbState.CODING -> WarmAmber
        OrbState.ERROR -> CoralRose
        OrbState.IDLE -> when (engineType) {
            EngineType.GEMINI -> ElectricCyan
            EngineType.HUGGING_FACE -> WarmAmber
            EngineType.OFFLINE_LOCAL -> EmeraldMint
        }
    }

    val targetSecondary = when (orbState) {
        OrbState.THINKING -> ElectricCyan
        OrbState.CODING -> IndigoViolet
        OrbState.ERROR -> WarmAmber
        else -> IndigoViolet
    }

    val primaryColor by animateColorAsState(
        targetValue = targetPrimary,
        animationSpec = tween(420),
        label = "orbPrimary",
    )
    val secondaryColor by animateColorAsState(
        targetValue = targetSecondary,
        animationSpec = tween(420),
        label = "orbSecondary",
    )

    val animatedRms by animateFloatAsState(
        targetValue = when (orbState) {
            OrbState.LISTENING -> rmsLevel.coerceIn(0.12f, 1f)
            OrbState.SPEAKING -> 0.55f
            OrbState.THINKING, OrbState.CODING, OrbState.OPERATING -> 0.42f
            OrbState.ARMED -> 0.22f
            else -> 0.08f
        },
        animationSpec = spring(stiffness = Spring.StiffnessMediumLow),
        label = "orbRms",
    )

    val transition = rememberInfiniteTransition(label = "orbLoop")
    val spin by transition.animateFloat(
        initialValue = 0f,
        targetValue = 360f,
        animationSpec = infiniteRepeatable(
            animation = tween(
                durationMillis = if (orbState == OrbState.THINKING || orbState == OrbState.OPERATING) 2800 else 11000,
                easing = LinearEasing,
            ),
            repeatMode = RepeatMode.Restart,
        ),
        label = "orbSpin",
    )
    val breathe by transition.animateFloat(
        initialValue = 0.92f,
        targetValue = 1.08f,
        animationSpec = infiniteRepeatable(
            animation = tween(2200, easing = FastOutSlowInEasing),
            repeatMode = RepeatMode.Reverse,
        ),
        label = "orbBreathe",
    )

    val centerIcon = when (orbState) {
        OrbState.LISTENING -> Icons.Rounded.Mic
        OrbState.ARMED -> Icons.Rounded.Hearing
        OrbState.THINKING -> Icons.Rounded.AutoAwesome
        OrbState.SPEAKING -> Icons.Rounded.GraphicEq
        OrbState.OPERATING -> Icons.Rounded.PhonelinkSetup
        OrbState.CODING -> Icons.Rounded.Code
        OrbState.ERROR -> Icons.Rounded.WarningAmber
        OrbState.IDLE -> Icons.Rounded.Mic
    }

    Column(
        horizontalAlignment = Alignment.CenterHorizontally,
        modifier = modifier,
    ) {
        Box(
            contentAlignment = Alignment.Center,
            modifier = Modifier
                .size(228.dp)
                .clip(CircleShape)
                .testTag("voice_orb_button")
                .semantics { contentDescription = "Zuby Voice Orb, ${orbState.statusLabel}. Tap to talk or stop." }
                .clickable(
                    interactionSource = remember { MutableInteractionSource() },
                    indication = null,
                    onClick = onClick,
                ),
        ) {
            Canvas(modifier = Modifier.fillMaxSize()) {
                val center = Offset(size.width / 2f, size.height / 2f)
                val maxR = size.minDimension / 2f
                val pulseR = maxR * (0.68f + animatedRms * 0.28f) * breathe

                // Outer ambient halo
                drawCircle(
                    brush = Brush.radialGradient(
                        colors = listOf(
                            primaryColor.copy(alpha = 0.34f),
                            secondaryColor.copy(alpha = 0.10f),
                            Color.Transparent,
                        ),
                        center = center,
                        radius = maxR,
                    ),
                    radius = maxR,
                    center = center,
                )

                // Reactive waveform rings
                drawCircle(
                    color = primaryColor.copy(alpha = 0.28f + animatedRms * 0.35f),
                    radius = pulseR.coerceAtMost(maxR * 0.96f),
                    center = center,
                    style = Stroke(width = 2.dp.toPx()),
                )
                drawCircle(
                    color = secondaryColor.copy(alpha = 0.22f),
                    radius = maxR * 0.78f,
                    center = center,
                    style = Stroke(width = 1.dp.toPx()),
                )

                // Rotating telemetry arcs
                rotate(degrees = spin, pivot = center) {
                    val arcR = maxR * 0.64f
                    val topLeft = Offset(center.x - arcR, center.y - arcR)
                    val arcSize = Size(arcR * 2f, arcR * 2f)
                    drawArc(
                        brush = Brush.sweepGradient(
                            colors = listOf(Color.Transparent, primaryColor, Color.Transparent),
                            center = center,
                        ),
                        startAngle = 0f,
                        sweepAngle = 115f,
                        useCenter = false,
                        topLeft = topLeft,
                        size = arcSize,
                        style = Stroke(width = 3.5.dp.toPx(), cap = StrokeCap.Round),
                    )
                    drawArc(
                        brush = Brush.sweepGradient(
                            colors = listOf(Color.Transparent, secondaryColor, Color.Transparent),
                            center = center,
                        ),
                        startAngle = 190f,
                        sweepAngle = 95f,
                        useCenter = false,
                        topLeft = topLeft,
                        size = arcSize,
                        style = Stroke(width = 2.5.dp.toPx(), cap = StrokeCap.Round),
                    )

                    // Orbiting nodes
                    for (i in 0 until 6) {
                        val angle = Math.toRadians((i * 60).toDouble())
                        val dotR = maxR * 0.85f
                        val px = center.x + (cos(angle) * dotR).toFloat()
                        val py = center.y + (sin(angle) * dotR).toFloat()
                        drawCircle(
                            color = (if (i % 2 == 0) primaryColor else secondaryColor).copy(alpha = 0.75f),
                            radius = if (i % 2 == 0) 3.dp.toPx() else 2.dp.toPx(),
                            center = Offset(px, py),
                        )
                    }
                }

                // Core sphere
                val coreR = maxR * (0.44f + animatedRms * 0.06f)
                drawCircle(
                    brush = Brush.radialGradient(
                        colors = listOf(
                            primaryColor.copy(alpha = 0.92f),
                            secondaryColor.copy(alpha = 0.65f),
                            VoidObsidian.copy(alpha = 0.95f),
                        ),
                        center = Offset(center.x - coreR * 0.25f, center.y - coreR * 0.25f),
                        radius = coreR * 1.45f,
                    ),
                    radius = coreR,
                    center = center,
                )

                drawCircle(
                    color = primaryColor.copy(alpha = 0.75f),
                    radius = coreR,
                    center = center,
                    style = Stroke(width = 1.5.dp.toPx()),
                )
            }

            Icon(
                imageVector = centerIcon,
                contentDescription = null,
                tint = Color.White,
                modifier = Modifier.size(38.dp),
            )
        }

        Spacer(modifier = Modifier.height(6.dp))
        Text(
            text = orbState.statusLabel,
            style = MaterialTheme.typography.titleMedium,
            color = primaryColor,
        )
    }
}
