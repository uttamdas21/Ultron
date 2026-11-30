package com.ultron.assistant.ui.components

import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.LinearEasing
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.tween
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.clickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.size
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.drawscope.rotate
import androidx.compose.ui.unit.dp
import com.ultron.assistant.data.model.AssistantStatus
import com.ultron.assistant.ui.theme.UltronAmber
import com.ultron.assistant.ui.theme.UltronCyan
import com.ultron.assistant.ui.theme.UltronRedDark
import com.ultron.assistant.ui.theme.UltronRedGlow
import com.ultron.assistant.ui.theme.UltronRedPrimary
import kotlin.math.cos
import kotlin.math.sin

@Composable
fun GlowingOrb(
    status: AssistantStatus,
    rmsLevel: Float, // 0.0 to 1.0
    onClick: () -> Unit,
    modifier: Modifier = Modifier
) {
    val infiniteTransition = rememberInfiniteTransition(label = "orb_rotation")

    val rotationClockwise by infiniteTransition.animateFloat(
        initialValue = 0f,
        targetValue = 360f,
        animationSpec = infiniteRepeatable(
            animation = tween(12000, easing = LinearEasing),
            repeatMode = RepeatMode.Restart
        ),
        label = "cw_rotation"
    )

    val rotationCounter by infiniteTransition.animateFloat(
        initialValue = 360f,
        targetValue = 0f,
        animationSpec = infiniteRepeatable(
            animation = tween(9000, easing = LinearEasing),
            repeatMode = RepeatMode.Restart
        ),
        label = "ccw_rotation"
    )

    val idlePulse by infiniteTransition.animateFloat(
        initialValue = 0.95f,
        targetValue = 1.08f,
        animationSpec = infiniteRepeatable(
            animation = tween(2200, easing = FastOutSlowInEasing),
            repeatMode = RepeatMode.Reverse
        ),
        label = "idle_pulse"
    )

    // Dynamic scale driven by audio RMS level + status
    val animatedRms by animateFloatAsState(
        targetValue = if (status == AssistantStatus.LISTENING || status == AssistantStatus.SPEAKING) rmsLevel else 0f,
        animationSpec = tween(durationMillis = 80),
        label = "rms_anim"
    )

    val coreColor by animateColorAsState(
        targetValue = when (status) {
            AssistantStatus.IDLE -> UltronRedPrimary
            AssistantStatus.LISTENING -> UltronRedPrimary
            AssistantStatus.PROCESSING -> UltronCyan
            AssistantStatus.SPEAKING -> UltronRedPrimary
            AssistantStatus.ERROR -> UltronAmber
        },
        animationSpec = tween(400),
        label = "core_color"
    )

    val glowColor by animateColorAsState(
        targetValue = when (status) {
            AssistantStatus.IDLE -> UltronRedGlow
            AssistantStatus.LISTENING -> UltronRedGlow
            AssistantStatus.PROCESSING -> Color(0x6600F0FF)
            AssistantStatus.SPEAKING -> UltronRedGlow
            AssistantStatus.ERROR -> Color(0x66FFB020)
        },
        animationSpec = tween(400),
        label = "glow_color"
    )

    Box(
        modifier = modifier
            .size(240.dp)
            .clickable(
                interactionSource = remember { MutableInteractionSource() },
                indication = null,
                onClick = onClick
            ),
        contentAlignment = Alignment.Center
    ) {
        Canvas(modifier = Modifier.fillMaxSize()) {
            val center = Offset(size.width / 2f, size.height / 2f)
            val baseRadius = size.minDimension / 4f
            val dynamicRadius = baseRadius * idlePulse * (1f + animatedRms * 0.45f)

            // Outer Radial Aura Glow
            drawCircle(
                brush = Brush.radialGradient(
                    colors = listOf(glowColor, Color.Transparent),
                    center = center,
                    radius = dynamicRadius * 2.2f
                ),
                radius = dynamicRadius * 2.2f,
                center = center
            )

            // Outer Orbit Arc Ring (Rotating Clockwise)
            rotate(rotationClockwise, pivot = center) {
                drawCircle(
                    color = coreColor.copy(alpha = 0.25f),
                    radius = baseRadius * 1.6f,
                    center = center,
                    style = Stroke(width = 2.dp.toPx())
                )

                // Arc segments
                drawArc(
                    color = coreColor,
                    startAngle = 0f,
                    sweepAngle = 70f,
                    useCenter = false,
                    topLeft = Offset(center.x - baseRadius * 1.6f, center.y - baseRadius * 1.6f),
                    size = androidx.compose.ui.geometry.Size(baseRadius * 3.2f, baseRadius * 3.2f),
                    style = Stroke(width = 3.5.dp.toPx(), cap = StrokeCap.Round)
                )

                drawArc(
                    color = coreColor,
                    startAngle = 180f,
                    sweepAngle = 70f,
                    useCenter = false,
                    topLeft = Offset(center.x - baseRadius * 1.6f, center.y - baseRadius * 1.6f),
                    size = androidx.compose.ui.geometry.Size(baseRadius * 3.2f, baseRadius * 3.2f),
                    style = Stroke(width = 3.5.dp.toPx(), cap = StrokeCap.Round)
                )
            }

            // Inner Tech Dial Marks (Rotating Counter-Clockwise)
            rotate(rotationCounter, pivot = center) {
                drawCircle(
                    color = coreColor.copy(alpha = 0.15f),
                    radius = baseRadius * 1.25f,
                    center = center,
                    style = Stroke(width = 1.dp.toPx())
                )

                val tickCount = 12
                val innerR = baseRadius * 1.2f
                val outerR = baseRadius * 1.35f
                for (i in 0 until tickCount) {
                    val angle = Math.toRadians((i * (360.0 / tickCount)))
                    val start = Offset(
                        center.x + (innerR * cos(angle)).toFloat(),
                        center.y + (innerR * sin(angle)).toFloat()
                    )
                    val end = Offset(
                        center.x + (outerR * cos(angle)).toFloat(),
                        center.y + (outerR * sin(angle)).toFloat()
                    )
                    drawLine(
                        color = coreColor.copy(alpha = 0.6f),
                        start = start,
                        end = end,
                        strokeWidth = 2.dp.toPx()
                    )
                }
            }

            // Solid Core Glowing Energy Mass
            drawCircle(
                brush = Brush.radialGradient(
                    colors = listOf(
                        Color.White,
                        coreColor,
                        UltronRedDark
                    ),
                    center = center,
                    radius = dynamicRadius
                ),
                radius = dynamicRadius,
                center = center
            )

            // Inner Core Sharp Ring
            drawCircle(
                color = Color.White.copy(alpha = 0.7f),
                radius = dynamicRadius * 0.45f,
                center = center,
                style = Stroke(width = 2.dp.toPx())
            )
        }
    }
}
