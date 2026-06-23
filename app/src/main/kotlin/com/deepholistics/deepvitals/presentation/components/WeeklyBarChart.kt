package com.deepholistics.deepvitals.presentation.components

import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.tween
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.gestures.detectTapGestures
import androidx.compose.foundation.layout.*
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.unit.dp
import com.deepholistics.deepvitals.ui.theme.*

@Composable
fun WeeklyBarChart(
    data: List<Float>,
    labels: List<String> = listOf("M", "T", "W", "T", "F", "S", "S"),
    barColor: Color = VitalGreen,
    modifier: Modifier = Modifier,
    maxValue: Float = data.maxOrNull() ?: 1f,
    onBarClicked: ((Int) -> Unit)? = null
) {
    val animatedValues = remember(data) {
        data.map { Animatable(0f) }
    }

    LaunchedEffect(data) {
        animatedValues.forEachIndexed { index, animatable ->
            animatable.animateTo(
                targetValue = data[index],
                animationSpec = tween(
                    durationMillis = 300,
                    delayMillis = 0,
                    easing = FastOutSlowInEasing
                )
            )
        }
    }

    Column(modifier = modifier.fillMaxWidth()) {
        Canvas(
            modifier = Modifier
                .fillMaxWidth()
                .height(120.dp)
                .then(
                    if (onBarClicked != null) {
                        Modifier.pointerInput(data) {
                            detectTapGestures { offset ->
                                val barCount = animatedValues.size
                                val totalSpacing = this@pointerInput.size.width * 0.4f
                                val barWidth = (this@pointerInput.size.width - totalSpacing) / barCount
                                val spacing = totalSpacing / (barCount + 1)
                                
                                // Find which bar was clicked
                                for (i in 0 until barCount) {
                                    val startX = spacing + i * (barWidth + spacing)
                                    val endX = startX + barWidth
                                    if (offset.x in startX..endX) {
                                        onBarClicked.invoke(i)
                                        break
                                    }
                                }
                            }
                        }
                    } else Modifier
                )
        ) {
            val barCount = animatedValues.size
            val totalSpacing = size.width * 0.4f
            val barWidth = (size.width - totalSpacing) / barCount
            val spacing = totalSpacing / (barCount + 1)
            val safeMax = if (maxValue > 0f) maxValue else 1f

            animatedValues.forEachIndexed { index, animatable ->
                val barHeight = (animatable.value / safeMax) * size.height * 0.85f
                val x = spacing + index * (barWidth + spacing)
                val y = size.height - barHeight

                // Bar background
                drawRoundRect(
                    color = DividerColor,
                    topLeft = Offset(x, size.height * 0.15f),
                    size = Size(barWidth, size.height * 0.85f),
                    cornerRadius = CornerRadius(8f, 8f)
                )

                // Bar value
                drawRoundRect(
                    color = barColor,
                    topLeft = Offset(x, y),
                    size = Size(barWidth, barHeight),
                    cornerRadius = CornerRadius(8f, 8f)
                )
            }
        }

        Spacer(modifier = Modifier.height(8.dp))

        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceAround
        ) {
            labels.take(data.size).forEach { label ->
                Text(
                    text = label,
                    style = MaterialTheme.typography.labelSmall,
                    color = SubtleGray
                )
            }
        }
    }
}
