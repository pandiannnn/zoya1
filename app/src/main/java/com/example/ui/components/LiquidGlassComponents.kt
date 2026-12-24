package com.example.ui.components

import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.LinearEasing
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.tween
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ColumnScope
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.CloudOff
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import com.example.R
import com.example.domain.model.VoiceOrbState
import com.example.ui.theme.LocalZoyaGlass
import kotlin.math.PI
import kotlin.math.cos
import kotlin.math.sin

/**
 * Full-bleed atmospheric Liquid Glass gradient canvas with subtle glowing radial orbs.
 */
@Composable
fun LiquidGlassBackdrop(
    modifier: Modifier = Modifier,
    content: @Composable () -> Unit,
) {
    val glass = LocalZoyaGlass.current
    Box(
        modifier = modifier
            .fillMaxSize()
            .background(
                Brush.verticalGradient(
                    colors = listOf(glass.canvasStart, glass.canvasEnd, glass.canvasStart),
                )
            )
    ) {
        Canvas(modifier = Modifier.fillMaxSize()) {
            drawCircle(
                brush = Brush.radialGradient(
                    colors = listOf(
                        glass.glowPrimary.copy(alpha = if (glass.isDark) 0.16f else 0.12f),
                        Color.Transparent,
                    ),
                    center = Offset(size.width * 0.85f, size.height * 0.10f),
                    radius = size.maxDimension * 0.48f,
                ),
                radius = size.maxDimension * 0.48f,
                center = Offset(size.width * 0.85f, size.height * 0.10f),
            )
            drawCircle(
                brush = Brush.radialGradient(
                    colors = listOf(
                        glass.glowSecondary.copy(alpha = if (glass.isDark) 0.18f else 0.10f),
                        Color.Transparent,
                    ),
                    center = Offset(size.width * 0.12f, size.height * 0.72f),
                    radius = size.maxDimension * 0.52f,
                ),
                radius = size.maxDimension * 0.52f,
                center = Offset(size.width * 0.12f, size.height * 0.72f),
            )
        }
        content()
    }
}

/**
 * Translucent Liquid Glass panel with subtle glowing rim and layered specular highlight.
 */
@Composable
fun GlassCard(
    modifier: Modifier = Modifier,
    cornerRadius: Dp = 22.dp,
    elevated: Boolean = false,
    onClick: (() -> Unit)? = null,
    content: @Composable ColumnScope.() -> Unit,
) {
    val glass = LocalZoyaGlass.current
    val shape = RoundedCornerShape(cornerRadius)
    val fill = if (elevated) glass.cardFillElevated else glass.cardFill
    val borderBrush = Brush.linearGradient(
        colors = listOf(
            glass.cardBorder.copy(alpha = if (glass.isDark) 0.45f else 0.9f),
            glass.glowSecondary.copy(alpha = if (glass.isDark) 0.18f else 0.35f),
            glass.cardBorder.copy(alpha = if (glass.isDark) 0.12f else 0.5f),
        )
    )
    val clickMod = if (onClick != null) Modifier.clickable(onClick = onClick) else Modifier
    Column(
        modifier = modifier
            .clip(shape)
            .background(fill)
            .border(BorderStroke(1.dp, borderBrush), shape)
            .then(clickMod)
            .padding(16.dp),
        content = content,
    )
}

/**
 * Compact honest notice banner rendered wherever AI output appears while Firebase AI Logic is disabled.
 */
@Composable
fun AiFirebaseNoticeBanner(modifier: Modifier = Modifier) {
    val glass = LocalZoyaGlass.current
    Surface(
        modifier = modifier
            .fillMaxWidth()
            .testTag("ai_firebase_notice_banner"),
        shape = RoundedCornerShape(14.dp),
        color = glass.warning.copy(alpha = if (glass.isDark) 0.14f else 0.12f),
        border = BorderStroke(1.dp, glass.warning.copy(alpha = 0.45f)),
    ) {
        Row(
            modifier = Modifier.padding(horizontal = 12.dp, vertical = 9.dp),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            Icon(
                imageVector = Icons.Outlined.CloudOff,
                contentDescription = null,
                tint = glass.warning,
                modifier = Modifier.size(18.dp),
            )
            Spacer(Modifier.width(8.dp))
            Text(
                text = stringResource(R.string.ai_firebase_notice),
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurface,
            )
        }
    }
}

/**
 * Animated circular Liquid Glass AI assistant visualizer reacting to state and live mic RMS amplitude.
 */
@Composable
fun ZoyaOrbVisualizer(
    state: VoiceOrbState,
    rmsLevel: Float,
    modifier: Modifier = Modifier,
    size: Dp = 188.dp,
    onTap: (() -> Unit)? = null,
) {
    val glass = LocalZoyaGlass.current
    val transition = rememberInfiniteTransition(label = "zoya_orb")
    val rotation by transition.animateFloat(
        initialValue = 0f,
        targetValue = 360f,
        animationSpec = infiniteRepeatable(
            animation = tween(
                durationMillis = when (state) {
                    VoiceOrbState.THINKING -> 2400
                    VoiceOrbState.LISTENING -> 3200
                    VoiceOrbState.SPEAKING -> 2800
                    else -> 8000
                },
                easing = LinearEasing,
            ),
            repeatMode = RepeatMode.Restart,
        ),
        label = "orb_rotation",
    )
    val pulse by transition.animateFloat(
        initialValue = 0.92f,
        targetValue = 1.06f,
        animationSpec = infiniteRepeatable(
            animation = tween(
                durationMillis = when (state) {
                    VoiceOrbState.LISTENING, VoiceOrbState.SPEAKING -> 620
                    VoiceOrbState.THINKING -> 900
                    else -> 2100
                },
                easing = FastOutSlowInEasing,
            ),
            repeatMode = RepeatMode.Reverse,
        ),
        label = "orb_pulse",
    )

    val activeColor = when (state) {
        VoiceOrbState.LISTENING -> glass.positive
        VoiceOrbState.SPEAKING -> glass.glowPrimary
        VoiceOrbState.THINKING -> glass.accentViolet
        VoiceOrbState.ERROR -> glass.danger
        VoiceOrbState.IDLE -> glass.glowPrimary
    }
    val secondaryColor = when (state) {
        VoiceOrbState.LISTENING -> glass.glowPrimary
        VoiceOrbState.ERROR -> glass.warning
        else -> glass.glowSecondary
    }
    val desc = when (state) {
        VoiceOrbState.IDLE -> "ZOYA assistant idle. Tap to talk."
        VoiceOrbState.LISTENING -> "ZOYA is listening. Tap to stop."
        VoiceOrbState.THINKING -> "ZOYA is processing."
        VoiceOrbState.SPEAKING -> "ZOYA is speaking. Tap to interrupt."
        VoiceOrbState.ERROR -> "Voice error. Tap to retry."
    }

    Box(
        modifier = modifier
            .size(size)
            .clip(CircleShape)
            .semantics { contentDescription = desc }
            .then(if (onTap != null) Modifier.clickable(onClick = onTap) else Modifier)
            .testTag("zoya_orb_visualizer"),
        contentAlignment = Alignment.Center,
    ) {
        Canvas(modifier = Modifier.fillMaxSize()) {
            val cx = this.size.width / 2f
            val cy = this.size.height / 2f
            val baseR = this.size.minDimension / 2f
            val audioBoost = if (state == VoiceOrbState.LISTENING || state == VoiceOrbState.SPEAKING) {
                (rmsLevel.coerceIn(0f, 1f) * 0.14f)
            } else {
                0f
            }

            // Outer ambient glow
            drawCircle(
                brush = Brush.radialGradient(
                    colors = listOf(activeColor.copy(alpha = 0.28f), Color.Transparent),
                    center = Offset(cx, cy),
                    radius = baseR * (0.98f * pulse + audioBoost),
                ),
                radius = baseR * (0.98f * pulse + audioBoost),
                center = Offset(cx, cy),
            )

            // Concentric harmonic wave bars
            val ringRadius = baseR * 0.68f * pulse
            val barCount = 36
            for (i in 0 until barCount) {
                val angleDeg = i * (360f / barCount) + rotation * 0.4f
                val rad = angleDeg * (PI / 180.0)
                val wave = when (state) {
                    VoiceOrbState.LISTENING -> 0.4f + 0.6f * kotlin.math.abs(sin(rad * 4 + rotation * 0.08)) * (0.4f + rmsLevel * 1.4f)
                    VoiceOrbState.SPEAKING -> 0.35f + 0.65f * kotlin.math.abs(sin(rad * 6 - rotation * 0.1))
                    VoiceOrbState.THINKING -> 0.25f + 0.45f * kotlin.math.abs(sin(rad * 3 + rotation * 0.09))
                    VoiceOrbState.ERROR -> 0.25f
                    VoiceOrbState.IDLE -> 0.14f + 0.12f * kotlin.math.abs(sin(rad * 2 + rotation * 0.03))
                }
                val startR = ringRadius
                val endR = (ringRadius + baseR * 0.18f * wave.toFloat()).coerceAtMost(baseR * 0.96f)
                val start = Offset(cx + (cos(rad) * startR).toFloat(), cy + (sin(rad) * startR).toFloat())
                val end = Offset(cx + (cos(rad) * endR).toFloat(), cy + (sin(rad) * endR).toFloat())
                drawLine(
                    color = if (i % 2 == 0) activeColor.copy(alpha = 0.85f) else secondaryColor.copy(alpha = 0.65f),
                    start = start,
                    end = end,
                    strokeWidth = 3.2.dp.toPx(),
                    cap = StrokeCap.Round,
                )
            }

            // Glass core sphere
            val coreR = baseR * 0.56f * (0.98f + audioBoost * 0.4f)
            drawCircle(
                brush = Brush.linearGradient(
                    colors = listOf(
                        activeColor.copy(alpha = 0.88f),
                        secondaryColor.copy(alpha = 0.92f),
                        if (glass.isDark) Color(0xFF0A1D42) else Color(0xFF0284C7),
                    ),
                    start = Offset(cx - coreR, cy - coreR),
                    end = Offset(cx + coreR, cy + coreR),
                ),
                radius = coreR,
                center = Offset(cx, cy),
            )

            // Crisp specular arc
            drawArc(
                color = Color.White.copy(alpha = 0.48f),
                startAngle = rotation,
                sweepAngle = 95f,
                useCenter = false,
                topLeft = Offset(cx - coreR * 0.92f, cy - coreR * 0.92f),
                size = androidx.compose.ui.geometry.Size(coreR * 1.84f, coreR * 1.84f),
                style = Stroke(width = 2.4.dp.toPx(), cap = StrokeCap.Round),
            )
            drawArc(
                color = activeColor.copy(alpha = 0.72f),
                startAngle = rotation + 180f,
                sweepAngle = 70f,
                useCenter = false,
                topLeft = Offset(cx - coreR * 1.08f, cy - coreR * 1.08f),
                size = androidx.compose.ui.geometry.Size(coreR * 2.16f, coreR * 2.16f),
                style = Stroke(width = 2.dp.toPx(), cap = StrokeCap.Round),
            )
        }

        Column(horizontalAlignment = Alignment.CenterHorizontally) {
            Text(
                text = "ZOYA",
                style = MaterialTheme.typography.titleLarge,
                fontWeight = FontWeight.Bold,
                color = Color.White,
            )
            Text(
                text = when (state) {
                    VoiceOrbState.IDLE -> "TAP TO SPEAK"
                    VoiceOrbState.LISTENING -> "LISTENING"
                    VoiceOrbState.THINKING -> "THINKING"
                    VoiceOrbState.SPEAKING -> "SPEAKING"
                    VoiceOrbState.ERROR -> "RETRY"
                },
                style = MaterialTheme.typography.labelSmall,
                color = Color.White.copy(alpha = 0.88f),
            )
        }
    }
}

@Composable
fun GlassStatusPill(
    label: String,
    dotColor: Color,
    modifier: Modifier = Modifier,
) {
    val glass = LocalZoyaGlass.current
    Row(
        modifier = modifier
            .clip(RoundedCornerShape(50))
            .background(glass.cardFillElevated)
            .border(1.dp, glass.cardBorder, RoundedCornerShape(50))
            .padding(horizontal = 10.dp, vertical = 5.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(6.dp),
    ) {
        Box(
            modifier = Modifier
                .size(7.dp)
                .clip(CircleShape)
                .background(dotColor)
        )
        Text(
            text = label,
            style = MaterialTheme.typography.labelSmall,
            color = MaterialTheme.colorScheme.onSurface,
        )
    }
}
