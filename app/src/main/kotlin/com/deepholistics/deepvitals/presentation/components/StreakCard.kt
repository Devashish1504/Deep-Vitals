package com.deepholistics.deepvitals.presentation.components

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.material3.*
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.deepholistics.deepvitals.ui.theme.*

@Composable
fun StreakCard(
    label: String,
    count: Int,
    color: Color,
    onClick: () -> Unit = {},
    modifier: Modifier = Modifier
) {
    Box(
        modifier = modifier
            .clip(CardShape)
            .background(MaterialTheme.colorScheme.surface)
            .border(1.dp, GlassBorder, CardShape)
            .clickable { onClick() }
            .padding(12.dp)
    ) {
        Column(
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.Center,
            modifier = Modifier.fillMaxWidth()
        ) {
            Text(
                text = if (count > 0) "🔥 $count" else "🔥 0",
                style = MaterialTheme.typography.titleLarge.copy(
                    fontWeight = FontWeight.Bold,
                    fontSize = 20.sp
                ),
                color = color
            )
            Spacer(modifier = Modifier.height(4.dp))
            Text(
                text = label,
                style = MaterialTheme.typography.labelSmall,
                color = SubtleGray
            )
            if (count == 0) {
                Text(
                    text = "Start today!",
                    style = MaterialTheme.typography.labelSmall.copy(fontSize = 8.sp),
                    color = color.copy(alpha = 0.7f)
                )
            }
        }
    }
}

@Composable
fun LargeStreakBadge(
    count: Int,
    modifier: Modifier = Modifier
) {
    Box(
        modifier = modifier
            .clip(CardShape)
            .background(VitalOrange.copy(alpha = 0.15f))
            .border(1.dp, VitalOrange, CardShape)
            .padding(horizontal = 16.dp, vertical = 8.dp)
    ) {
        Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            Text("🔥", fontSize = 20.sp)
            Column {
                Text(
                    text = if (count > 0) "$count Day Streak" else "Start your streak today!",
                    style = MaterialTheme.typography.labelLarge.copy(fontWeight = FontWeight.Bold),
                    color = VitalOrange
                )
                if (count > 0) {
                    Text(
                        text = "You are on fire!",
                        style = MaterialTheme.typography.labelSmall,
                        color = VitalOrange.copy(alpha = 0.8f)
                    )
                }
            }
        }
    }
}
