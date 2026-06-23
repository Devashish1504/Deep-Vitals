package com.deepholistics.deepvitals.presentation.components

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxScope
import androidx.compose.foundation.layout.padding
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.unit.dp
import com.deepholistics.deepvitals.ui.theme.CardShape
import com.deepholistics.deepvitals.ui.theme.GlassBorder
import com.deepholistics.deepvitals.ui.theme.GlassWhite

@Composable
fun GlassmorphicCard(
    modifier: Modifier = Modifier,
    content: @Composable BoxScope.() -> Unit
) {
    Box(
        modifier = modifier
            .clip(CardShape)
            .background(GlassWhite)
            .border(width = 1.dp, color = GlassBorder, shape = CardShape)
            .padding(16.dp),
        content = content
    )
}
