package com.example.ui.components

import android.graphics.Matrix
import android.graphics.SweepGradient
import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.LinearEasing
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.spring
import androidx.compose.animation.core.tween
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Shader
import androidx.compose.ui.graphics.ShaderBrush
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.toArgb
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.unit.dp
import com.example.model.MayaOrbState
import com.example.ui.theme.CyberBlue
import com.example.ui.theme.CyberCyan
import com.example.ui.theme.CyberGold
import com.example.ui.theme.CyberPink
import com.example.ui.theme.CyberPurple
import com.example.ui.theme.CyberTurquoise

@Composable
fun MayaScreenRimVisualizer(
    orbState: MayaOrbState,
    isLiveMode: Boolean,
    audioLevel: Float,
    modifier: Modifier = Modifier
) {
    val isActive = orbState != MayaOrbState.IDLE || isLiveMode

    val visibilityAlpha by animateFloatAsState(
        targetValue = if (isActive) 1f else 0f,
        animationSpec = tween(durationMillis = 420, easing = FastOutSlowInEasing),
        label = "rim_visibility_alpha"
    )

    if (visibilityAlpha <= 0.01f) return

    val smoothAudio by animateFloatAsState(
        targetValue = audioLevel.coerceIn(0f, 1f),
        animationSpec = spring(dampingRatio = 0.55f, stiffness = 300f),
        label = "rim_audio_level"
    )

    val infinite = rememberInfiniteTransition(label = "rim_infinite_transition")

    val primaryRotation by infinite.animateFloat(
        initialValue = 0f,
        targetValue = 360f,
        animationSpec = infiniteRepeatable(
            animation = tween(durationMillis = 3600, easing = LinearEasing),
            repeatMode = RepeatMode.Restart
        ),
        label = "rim_primary_rotation"
    )

    val counterRotation by infinite.animateFloat(
        initialValue = 360f,
        targetValue = 0f,
        animationSpec = infiniteRepeatable(
            animation = tween(durationMillis = 5200, easing = LinearEasing),
            repeatMode = RepeatMode.Restart
        ),
        label = "rim_counter_rotation"
    )

    val pulseBreath by infinite.animateFloat(
        initialValue = 0f,
        targetValue = 1f,
        animationSpec = infiniteRepeatable(
            animation = tween(durationMillis = 1300, easing = FastOutSlowInEasing),
            repeatMode = RepeatMode.Reverse
        ),
        label = "rim_pulse_breath"
    )

    val stateBoost = when (orbState) {
        MayaOrbState.SPEAKING -> 1.15f
        MayaOrbState.LISTENING -> 1.05f
        MayaOrbState.PROCESSING -> 0.95f
        MayaOrbState.IDLE -> if (isLiveMode) 0.72f else 0f
    }

    val primaryColors = remember {
        intArrayOf(
            CyberBlue.toArgb(),
            CyberCyan.toArgb(),
            CyberPurple.toArgb(),
            CyberPink.toArgb(),
            CyberGold.toArgb(),
            CyberTurquoise.toArgb(),
            CyberBlue.toArgb()
        )
    }

    val secondaryColors = remember {
        intArrayOf(
            CyberCyan.toArgb(),
            CyberGold.toArgb(),
            CyberPink.toArgb(),
            CyberPurple.toArgb(),
            CyberBlue.toArgb(),
            CyberCyan.toArgb()
        )
    }

    val primaryPositions = remember {
        floatArrayOf(0f, 0.17f, 0.34f, 0.52f, 0.70f, 0.85f, 1f)
    }

    Canvas(
        modifier = modifier
            .fillMaxSize()
            .testTag("maya_screen_rim_visualizer")
    ) {
        val cx = size.width / 2f
        val cy = size.height / 2f
        val cornerPx = 26.dp.toPx()
        val cornerRadius = CornerRadius(cornerPx, cornerPx)

        val primaryBrush = object : ShaderBrush() {
            override fun createShader(size: Size): Shader {
                val matrix = Matrix().apply { setRotate(primaryRotation, cx, cy) }
                return SweepGradient(cx, cy, primaryColors, primaryPositions).apply {
                    setLocalMatrix(matrix)
                }
            }
        }

        val secondaryBrush = object : ShaderBrush() {
            override fun createShader(size: Size): Shader {
                val matrix = Matrix().apply { setRotate(counterRotation, cx, cy) }
                return SweepGradient(cx, cy, secondaryColors, null).apply {
                    setLocalMatrix(matrix)
                }
            }
        }

        val dynamicFactor = (0.35f + smoothAudio * 0.65f + pulseBreath * 0.22f) * stateBoost

        // Outer diffuse luminous halo along all four screen edges
        val outerStrokePx = (22.dp.toPx() + smoothAudio * 14.dp.toPx()) * stateBoost.coerceAtLeast(0.7f)
        drawRoundRect(
            brush = primaryBrush,
            topLeft = Offset.Zero,
            size = size,
            cornerRadius = cornerRadius,
            alpha = (0.14f * visibilityAlpha * dynamicFactor).coerceIn(0f, 0.28f),
            style = Stroke(width = outerStrokePx)
        )

        // Mid glowing neon rim aura
        val midStrokePx = (11.dp.toPx() + smoothAudio * 8.dp.toPx()) * stateBoost.coerceAtLeast(0.75f)
        drawRoundRect(
            brush = secondaryBrush,
            topLeft = Offset(1.5.dp.toPx(), 1.5.dp.toPx()),
            size = Size(size.width - 3.dp.toPx(), size.height - 3.dp.toPx()),
            cornerRadius = cornerRadius,
            alpha = (0.28f * visibilityAlpha * dynamicFactor).coerceIn(0f, 0.5f),
            style = Stroke(width = midStrokePx)
        )

        // Crisp primary rotating multi-color rim light bar
        val coreStrokePx = 3.8.dp.toPx() + smoothAudio * 2.8.dp.toPx()
        drawRoundRect(
            brush = primaryBrush,
            topLeft = Offset(coreStrokePx / 2f, coreStrokePx / 2f),
            size = Size(size.width - coreStrokePx, size.height - coreStrokePx),
            cornerRadius = cornerRadius,
            alpha = (0.94f * visibilityAlpha).coerceIn(0f, 1f),
            style = Stroke(width = coreStrokePx)
        )

        // Fine inner counter-rotating highlight thread for extra Gemini-style shimmer
        val innerStrokePx = 1.6.dp.toPx() + smoothAudio * 1.2.dp.toPx()
        val inset = coreStrokePx + innerStrokePx
        drawRoundRect(
            brush = secondaryBrush,
            topLeft = Offset(inset, inset),
            size = Size(size.width - inset * 2f, size.height - inset * 2f),
            cornerRadius = cornerRadius,
            alpha = (0.55f * visibilityAlpha * (0.65f + pulseBreath * 0.35f)).coerceIn(0f, 0.85f),
            style = Stroke(width = innerStrokePx)
        )
    }
}
