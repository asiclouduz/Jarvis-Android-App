package com.example.ui.components

import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.LinearEasing
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.tween
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.size
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import com.example.ui.theme.CyanAccent
import com.example.ui.theme.VioletAccent
import kotlin.math.cos
import kotlin.math.sin

@Composable
fun AiCoreAnimation(
    modifier: Modifier = Modifier,
    size: Dp = 80.dp,
    isThinking: Boolean = true
) {
    val infiniteTransition = rememberInfiniteTransition(label = "ai_core_transition")

    val rotation by infiniteTransition.animateFloat(
        initialValue = 0f,
        targetValue = 360f,
        animationSpec = infiniteRepeatable(
            animation = tween(durationMillis = if (isThinking) 2500 else 8000, easing = LinearEasing),
            repeatMode = RepeatMode.Restart
        ),
        label = "rotation"
    )

    val pulse by infiniteTransition.animateFloat(
        initialValue = 0.85f,
        targetValue = 1.15f,
        animationSpec = infiniteRepeatable(
            animation = tween(durationMillis = if (isThinking) 600 else 1800, easing = FastOutSlowInEasing),
            repeatMode = RepeatMode.Reverse
        ),
        label = "pulse"
    )

    val particleAngle by infiniteTransition.animateFloat(
        initialValue = 360f,
        targetValue = 0f,
        animationSpec = infiniteRepeatable(
            animation = tween(durationMillis = if (isThinking) 1500 else 5000, easing = LinearEasing),
            repeatMode = RepeatMode.Restart
        ),
        label = "particleAngle"
    )

    Box(modifier = modifier.size(size)) {
        Canvas(modifier = Modifier.matchParentSize()) {
            val center = Offset(size.toPx() / 2f, size.toPx() / 2f)
            val baseRadius = (size.toPx() / 2f) * 0.7f * pulse

            // 1. Outer Glow Circle
            drawCircle(
                brush = Brush.radialGradient(
                    colors = listOf(CyanAccent.copy(alpha = 0.35f), Color.Transparent),
                    center = center,
                    radius = baseRadius * 1.5f
                ),
                radius = baseRadius * 1.5f,
                center = center
            )

            // 2. Rotating Hexagon Core
            val hexPath = Path()
            for (i in 0 until 6) {
                val angleDeg = rotation + i * 60f
                val angleRad = Math.toRadians(angleDeg.toDouble())
                val x = center.x + baseRadius * cos(angleRad).toFloat()
                val y = center.y + baseRadius * sin(angleRad).toFloat()
                if (i == 0) hexPath.moveTo(x, y) else hexPath.lineTo(x, y)
            }
            hexPath.close()

            drawPath(
                path = hexPath,
                color = CyanAccent,
                style = Stroke(width = 2.dp.toPx())
            )

            // 3. Inner Violet Triangle / Energy Core
            val triPath = Path()
            for (i in 0 until 3) {
                val angleDeg = -rotation * 1.5f + i * 120f
                val angleRad = Math.toRadians(angleDeg.toDouble())
                val r = baseRadius * 0.6f
                val x = center.x + r * cos(angleRad).toFloat()
                val y = center.y + r * sin(angleRad).toFloat()
                if (i == 0) triPath.moveTo(x, y) else triPath.lineTo(x, y)
            }
            triPath.close()

            drawPath(
                path = triPath,
                color = VioletAccent,
                style = Stroke(width = 1.8.dp.toPx())
            )

            // 4. Center Glowing Dot
            drawCircle(
                color = Color.White,
                radius = 4.dp.toPx() * pulse,
                center = center
            )

            // 5. Orbiting Particles
            val p1Rad = Math.toRadians(particleAngle.toDouble())
            val p1x = center.x + (baseRadius * 1.15f) * cos(p1Rad).toFloat()
            val p1y = center.y + (baseRadius * 1.15f) * sin(p1Rad).toFloat()
            drawCircle(color = CyanAccent, radius = 3.5.dp.toPx(), center = Offset(p1x, p1y))

            val p2Rad = Math.toRadians((particleAngle + 180f).toDouble())
            val p2x = center.x + (baseRadius * 1.15f) * cos(p2Rad).toFloat()
            val p2y = center.y + (baseRadius * 1.15f) * sin(p2Rad).toFloat()
            drawCircle(color = VioletAccent, radius = 2.5.dp.toPx(), center = Offset(p2x, p2y))
        }
    }
}
