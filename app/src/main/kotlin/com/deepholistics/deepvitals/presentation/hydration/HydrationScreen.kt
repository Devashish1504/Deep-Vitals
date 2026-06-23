package com.deepholistics.deepvitals.presentation.hydration

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.*
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.hilt.navigation.compose.hiltViewModel
import com.deepholistics.deepvitals.domain.model.HydrationEntry
import com.deepholistics.deepvitals.presentation.components.*
import com.deepholistics.deepvitals.ui.theme.*
import java.text.SimpleDateFormat
import java.util.*

@Composable
fun HydrationScreen(
    viewModel: HydrationViewModel = hiltViewModel()
) {
    val state by viewModel.state.collectAsState()
    val progress = (state.todayIntakeMl.toFloat() / state.goalMl).coerceIn(0f, 1f)
    var entryToDelete by remember { mutableStateOf<HydrationEntry?>(null) }

    if (entryToDelete != null) {
        AlertDialog(
            onDismissRequest = { entryToDelete = null },
            title = { Text("Delete Entry") },
            text = { Text("Are you sure you want to remove this water intake entry?") },
            confirmButton = {
                TextButton(onClick = {
                    viewModel.deleteWater(entryToDelete!!)
                    entryToDelete = null
                }) {
                    Text("Delete", color = VitalRed)
                }
            },
            dismissButton = {
                TextButton(onClick = { entryToDelete = null }) {
                    Text("Cancel")
                }
            }
        )
    }

    Column(
        modifier = Modifier
            .fillMaxSize()
            .background(MaterialTheme.colorScheme.background)
            .verticalScroll(rememberScrollState())
            .statusBarsPadding()
            .padding(bottom = 80.dp),
        horizontalAlignment = Alignment.CenterHorizontally
    ) {
        Text(
            text = "Hydration",
            style = MaterialTheme.typography.headlineLarge.copy(fontWeight = FontWeight.Bold),
            color = MaterialTheme.colorScheme.onBackground,
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 20.dp, vertical = 16.dp)
        )

        Spacer(modifier = Modifier.height(16.dp))

        // Water Progress Ring
        Box(
            modifier = Modifier
                .padding(horizontal = 20.dp)
                .fillMaxWidth()
                .clip(CardShape)
                .background(MaterialTheme.colorScheme.surface)
                .border(1.dp, GlassBorder, CardShape)
                .padding(32.dp),
            contentAlignment = Alignment.Center
        ) {
            Column(horizontalAlignment = Alignment.CenterHorizontally) {
                AnimatedProgressRing(
                    progress = progress,
                    size = 180.dp,
                    strokeWidth = 14.dp,
                    centerValue = "${state.todayIntakeMl}",
                    centerUnit = "ml",
                    label = "of ${state.goalMl}ml",
                    gradientColors = listOf(VitalBlue, VitalCyan)
                )

                Spacer(modifier = Modifier.height(16.dp))

                Text(
                    text = "${(progress * 100).toInt()}% of daily goal",
                    style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.SemiBold),
                    color = VitalBlue
                )

                Spacer(modifier = Modifier.height(16.dp))

                LargeStreakBadge(count = state.streak)
            }
        }

        Spacer(modifier = Modifier.height(28.dp))

        // Quick add buttons
        SectionHeader(title = "Quick Add")

        var showCustomSlider by remember { mutableStateOf(false) }
        var customAmount by remember { mutableStateOf(100f) }

        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 20.dp),
            horizontalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            listOf(250 to "+250ml", 350 to "+350ml", 500 to "+500ml").forEach { (ml, label) ->
                Column(
                    modifier = Modifier
                        .weight(1f)
                        .clip(CardShape)
                        .background(MaterialTheme.colorScheme.surface)
                        .border(1.dp, GlassBorder, CardShape)
                        .clickable { viewModel.addWater(ml) }
                        .padding(vertical = 16.dp),
                    horizontalAlignment = Alignment.CenterHorizontally
                ) {
                    Icon(
                        Icons.Filled.WaterDrop,
                        contentDescription = null,
                        tint = VitalBlue,
                        modifier = Modifier.size(24.dp)
                    )
                    Spacer(modifier = Modifier.height(6.dp))
                    Text(
                        text = label,
                        style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.Bold),
                        color = MaterialTheme.colorScheme.onBackground
                    )
                }
            }

            // Custom Button
            Column(
                modifier = Modifier
                    .weight(1f)
                    .clip(CardShape)
                    .background(if (showCustomSlider) VitalBlueSoft else MaterialTheme.colorScheme.surface)
                    .border(1.dp, if (showCustomSlider) VitalBlue else GlassBorder, CardShape)
                    .clickable { showCustomSlider = !showCustomSlider }
                    .padding(vertical = 16.dp),
                horizontalAlignment = Alignment.CenterHorizontally
            ) {
                Icon(
                    Icons.Filled.Add,
                    contentDescription = null,
                    tint = if (showCustomSlider) PureWhite else VitalBlue,
                    modifier = Modifier.size(24.dp)
                )
                Spacer(modifier = Modifier.height(6.dp))
                Text(
                    text = "Custom",
                    style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.Bold),
                    color = MaterialTheme.colorScheme.onBackground
                )
            }
        }

        AnimatedVisibility(visible = showCustomSlider) {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(20.dp)
                    .clip(CardShape)
                    .background(MaterialTheme.colorScheme.surface)
                    .border(1.dp, VitalBlue.copy(alpha = 0.5f), CardShape)
                    .padding(20.dp),
                horizontalAlignment = Alignment.CenterHorizontally
            ) {
                Text(
                    text = "${customAmount.toInt()} ml",
                    style = MaterialTheme.typography.headlineMedium.copy(fontWeight = FontWeight.Bold),
                    color = VitalBlue
                )
                Slider(
                    value = customAmount,
                    onValueChange = { customAmount = it },
                    valueRange = 50f..1000f,
                    steps = 19,
                    colors = SliderDefaults.colors(
                        thumbColor = VitalBlue,
                        activeTrackColor = VitalCyan,
                        inactiveTrackColor = DividerColor
                    )
                )
                Spacer(modifier = Modifier.height(8.dp))
                Button(
                    onClick = {
                        viewModel.addWater(customAmount.toInt())
                        showCustomSlider = false
                    },
                    colors = ButtonDefaults.buttonColors(containerColor = VitalBlue),
                    modifier = Modifier.fillMaxWidth(),
                    shape = CardShape
                ) {
                    Text("Add Water", color = PureWhite, fontWeight = FontWeight.Bold)
                }
            }
        }

        Spacer(modifier = Modifier.height(28.dp))

        // Today's Log
        SectionHeader(title = "Today's Log")

        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 20.dp)
                .clip(CardShape)
                .background(MaterialTheme.colorScheme.surface)
                .border(1.dp, GlassBorder, CardShape)
        ) {
            if (state.entries.isEmpty()) {
                Text(
                    text = "No entries yet. Start drinking! 💧",
                    style = MaterialTheme.typography.bodyMedium,
                    color = SubtleGray,
                    modifier = Modifier.padding(16.dp)
                )
            } else {
                state.entries.forEachIndexed { index, entry ->
                    val timeFormat = remember { SimpleDateFormat("hh:mm a", Locale.getDefault()) }
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(horizontal = 16.dp, vertical = 12.dp),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(12.dp),
                            modifier = Modifier.weight(1f)
                        ) {
                            Box(
                                modifier = Modifier
                                    .size(32.dp)
                                    .clip(CircleShape)
                                    .background(VitalBlueSoft),
                                contentAlignment = Alignment.Center
                            ) {
                                Icon(
                                    Icons.Filled.WaterDrop,
                                    contentDescription = null,
                                    tint = VitalBlue,
                                    modifier = Modifier.size(16.dp)
                                )
                            }
                            Column {
                                Text(
                                    text = "${entry.amountMl}ml",
                                    style = MaterialTheme.typography.bodyMedium.copy(fontWeight = FontWeight.Medium),
                                    color = MaterialTheme.colorScheme.onBackground
                                )
                                Text(
                                    text = timeFormat.format(Date(entry.timestamp)),
                                    style = MaterialTheme.typography.labelSmall,
                                    color = SubtleGray
                                )
                            }
                        }
                        IconButton(onClick = { entryToDelete = entry }) {
                            Icon(Icons.Filled.Delete, "Delete entry", tint = SubtleGray.copy(alpha = 0.5f))
                        }
                    }
                    if (index < state.entries.lastIndex) {
                        Divider(color = MaterialTheme.colorScheme.outlineVariant, modifier = Modifier.padding(horizontal = 16.dp))
                    }
                }
            }
        }

        Spacer(modifier = Modifier.height(24.dp))
    }
}
