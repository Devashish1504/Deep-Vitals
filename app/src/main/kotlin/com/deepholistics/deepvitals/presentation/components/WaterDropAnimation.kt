package com.deepholistics.deepvitals.presentation.components

import androidx.compose.animation.core.*
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.layout.*
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.drawscope.Fill
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.deepholistics.deepvitals.ui.theme.*

@Composable
fun WaterDropAnimation(
    currentMl: Int,
    goalMl: Int,
    modifier: Modifier = Modifier
) {
    val progress = (currentMl.toFloat() / goalMl.toFloat()).coerceIn(0f, 1f)
    val animatedProgress = remember { Animatable(0f) }

    LaunchedEffect(progress) {
        animatedProgress.animateTo(
            targetValue = progress,
            animationSpec = tween(durationMillis = 1000, easing = FastOutSlowInEasing)
        )
    }

    val infiniteTransition = rememberInfiniteTransition(label = "wave")
    val waveOffset by infiniteTransition.animateFloat(
        initialValue = 0f,
        targetValue = 360f,
        animationSpec = infiniteRepeatable(
            animation = tween(3000, easing = LinearEasing),
            repeatMode = RepeatMode.Restart
        ),
        label = "waveOffset"
    )

    Column(
        modifier = modifier,
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        Canvas(modifier = Modifier.size(140.dp)) {
            val centerX = size.width / 2
            val centerY = size.height / 2
            val radius = size.minDimension / 2 * 0.85f

            // Outer ring
            drawCircle(
                color = DividerColor,
                radius = radius,
                center = Offset(centerX, centerY),
                style = androidx.compose.ui.graphics.drawscope.Stroke(width = 3f)
            )

            // Water fill
            val waterLevel = centerY + radius - (2 * radius * animatedProgress.value)
            val path = Path().apply {
                val waveHeight = 6f
                val waveRad = Math.toRadians(waveOffset.toDouble())

                moveTo(centerX - radius, waterLevel)
                for (x in (centerX - radius).toInt()..(centerX + radius).toInt()) {
                    val xNorm = (x - (centerX - radius)) / (2 * radius)
                    val wave = Math.sin(xNorm * 4 * Math.PI + waveRad).toFloat() * waveHeight
                    lineTo(x.toFloat(), waterLevel + wave)
                }
                lineTo(centerX + radius, centerY + radius)
                lineTo(centerX - radius, centerY + radius)
                close()
            }

            // Clip to circle
            drawContext.canvas.save()
            drawCircle(
                color = Color.Black,
                radius = radius - 2f,
                center = Offset(centerX, centerY)
            )
            drawPath(
                path = path,
                color = VitalBlue.copy(alpha = 0.3f),
                style = Fill
            )
            drawContext.canvas.restore()
        }

        Text(
            text = "${currentMl}ml",
            style = MaterialTheme.typography.headlineLarge.copy(
                fontWeight = FontWeight.Bold
            ),
            color = VitalBlue
        )

        Text(
            text = "of ${goalMl}ml goal",
            style = MaterialTheme.typography.bodySmall,
            color = SubtleGray
        )
    }
}
