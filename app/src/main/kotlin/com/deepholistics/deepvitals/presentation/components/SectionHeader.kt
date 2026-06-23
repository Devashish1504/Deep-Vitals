package com.deepholistics.deepvitals.presentation.components

import androidx.compose.foundation.layout.*
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.deepholistics.deepvitals.ui.theme.PureWhite
import com.deepholistics.deepvitals.ui.theme.SubtleGray

@Composable
fun SectionHeader(
    title: String,
    modifier: Modifier = Modifier,
    subtitle: String = "",
    action: String = "",
    onAction: (() -> Unit)? = null
) {
    Row(
        modifier = modifier
            .fillMaxWidth()
            .padding(horizontal = 20.dp, vertical = 8.dp),
        horizontalArrangement = Arrangement.SpaceBetween,
        verticalAlignment = Alignment.Bottom
    ) {
        Column {
            Text(
                text = title,
                style = MaterialTheme.typography.titleLarge.copy(
                    fontWeight = FontWeight.Bold
                ),
                color = PureWhite
            )
            if (subtitle.isNotEmpty()) {
                Text(
                    text = subtitle,
                    style = MaterialTheme.typography.bodySmall,
                    color = SubtleGray
                )
            }
        }
        if (action.isNotEmpty() && onAction != null) {
            Text(
                text = action,
                style = MaterialTheme.typography.labelMedium,
                color = SubtleGray,
                modifier = Modifier
                    .padding(bottom = 2.dp)
                    .then(
                        Modifier.padding(4.dp)
                    )
            )
        }
    }
}
