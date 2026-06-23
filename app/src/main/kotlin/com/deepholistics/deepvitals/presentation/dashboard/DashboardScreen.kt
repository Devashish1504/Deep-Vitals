package com.deepholistics.deepvitals.presentation.dashboard

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.fadeIn
import androidx.compose.animation.slideInVertically
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.*
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.hilt.navigation.compose.hiltViewModel
import com.deepholistics.deepvitals.domain.model.*
import com.deepholistics.deepvitals.presentation.components.*
import com.deepholistics.deepvitals.ui.theme.*
import java.text.SimpleDateFormat
import java.util.*

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun DashboardScreen(
    viewModel: DashboardViewModel = hiltViewModel(),
    onNavigateToAIChat: () -> Unit = {},
    onNavigateToHydration: () -> Unit = {},
    onNavigateToActivity: () -> Unit = {},
    onNavigateToNutrition: () -> Unit = {},
    onNavigateToSleep: () -> Unit = {},
    onNavigateToSettings: () -> Unit = {},
    onNavigateToNotifications: () -> Unit = {}
) {
    val state by viewModel.state.collectAsState()
    val dateFormat = remember { SimpleDateFormat("EEEE, dd MMM", Locale.getDefault()) }
    val today = remember { dateFormat.format(Date()) }

    var visible by remember { mutableStateOf(false) }
    LaunchedEffect(Unit) { 
        visible = true 
        viewModel.refreshInsights()
    }

    Box(modifier = Modifier.fillMaxSize().background(MaterialTheme.colorScheme.background)) {
        LazyColumn(
            modifier = Modifier
                .fillMaxSize()
                // Removed bottom padding for fullscreen visibility
        ) {
            // Header
            item {
                AnimatedVisibility(visible = visible, enter = fadeIn() + slideInVertically { -40 }) {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(horizontal = 20.dp, vertical = 16.dp)
                            .statusBarsPadding(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Column {
                            Text(
                                text = "Hello, ${state.userName} 👋",
                                style = MaterialTheme.typography.headlineMedium.copy(fontWeight = FontWeight.Bold),
                                color = MaterialTheme.colorScheme.onBackground
                            )
                            Text(text = today, style = MaterialTheme.typography.bodySmall, color = SubtleGray)
                        }
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            IconButton(onClick = onNavigateToNotifications) {
                                BadgedBox(
                                    badge = {
                                        if (state.unreadNotifications > 0) {
                                            Badge(
                                                containerColor = VitalBlue,
                                                contentColor = PureWhite
                                            ) {
                                                Text("${state.unreadNotifications}")
                                            }
                                        }
                                    }
                                ) {
                                    Icon(Icons.Filled.Notifications, "Notifications", tint = MaterialTheme.colorScheme.onBackground)
                                }
                            }
                            IconButton(onClick = onNavigateToSettings) {
                                Icon(Icons.Filled.Settings, "Settings", tint = MaterialTheme.colorScheme.onBackground)
                            }
                        }
                    }
                }
            }

            item { Spacer(modifier = Modifier.height(8.dp)) }

            // Health Score Ring
            item {
                AnimatedVisibility(visible = visible, enter = fadeIn() + slideInVertically { 60 }) {
                    Box(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(horizontal = 20.dp)
                            .clip(CardShape)
                            .background(MaterialTheme.colorScheme.surface)
                            .border(1.dp, GlassBorder, CardShape)
                            .padding(24.dp),
                        contentAlignment = Alignment.Center
                    ) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceEvenly,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Column(
                                horizontalAlignment = Alignment.CenterHorizontally,
                                verticalArrangement = Arrangement.Center
                            ) {
                                AnimatedProgressRing(
                                    progress = state.healthScore.overallScore / 100f,
                                    size = 130.dp,
                                    strokeWidth = 10.dp,
                                    centerValue = "${state.healthScore.overallScore}",
                                    centerUnit = "Health Score",
                                    gradientColors = listOf(VitalGreen, VitalBlue)
                                )
                                
                                Spacer(modifier = Modifier.height(12.dp))
                                
                                val statusColor = when (state.healthScore.overallScore) {
                                    in 90..100 -> VitalGreen
                                    in 80..89 -> VitalBlue
                                    in 60..79 -> VitalOrange
                                    else -> VitalRed
                                }
                                
                                Text(
                                    text = state.healthScore.statusLabel,
                                    style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.Bold),
                                    color = statusColor
                                )
                            }

                            Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                                ScorePill("Biomarkers", state.healthScore.biomarkerScore, VitalCyan)
                                ScorePill("Movement", state.healthScore.movementScore, VitalGreen)
                                ScorePill("Hydration", state.healthScore.hydrationScore, VitalBlue)
                                ScorePill("Nutrition", state.healthScore.nutritionScore, VitalOrange)
                                ScorePill("Sleep", state.healthScore.sleepScore, VitalPurple)
                            }
                        }
                    }
                }
            }

            // Streaks Section
            item {
                Column(modifier = Modifier.padding(top = 24.dp)) {
                    SectionHeader(title = "My Streaks", subtitle = "Stay consistent!")
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(horizontal = 20.dp),
                        horizontalArrangement = Arrangement.spacedBy(10.dp)
                    ) {
                        StreakCard(
                            label = "Health",
                            count = state.streaks.healthStreak,
                            color = VitalPink,
                            modifier = Modifier.weight(1f)
                        )
                        StreakCard(
                            label = "Steps",
                            count = state.streaks.stepsStreak,
                            color = VitalGreen,
                            onClick = onNavigateToActivity,
                            modifier = Modifier.weight(1f)
                        )
                        StreakCard(
                            label = "Hydration",
                            count = state.streaks.hydrationStreak,
                            color = VitalBlue,
                            onClick = onNavigateToHydration,
                            modifier = Modifier.weight(1f)
                        )
                    }
                }
            }

            item { Spacer(modifier = Modifier.height(20.dp)) }

            // Quick Metrics Grid
            item { SectionHeader(title = "Today's Metrics") }

            item {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 20.dp),
                    horizontalArrangement = Arrangement.spacedBy(12.dp)
                ) {
                    HealthMetricCard(
                        title = "Steps",
                        value = "%,d".format(state.activityData.totalSteps),
                        unit = "steps",
                        icon = Icons.Filled.DirectionsWalk,
                        accentColor = VitalGreen,
                        softColor = VitalGreenSoft,
                        progress = state.activityData.totalSteps / state.stepsGoal.toFloat(),
                        modifier = Modifier.weight(1f).clickable { onNavigateToActivity() }
                    )
                    HealthMetricCard(
                        title = "Calories",
                        value = "${state.activityData.caloriesBurned}",
                        unit = "kcal",
                        icon = Icons.Filled.LocalFireDepartment,
                        accentColor = VitalOrange,
                        softColor = VitalOrangeSoft,
                        progress = state.activityData.caloriesBurned / 500f,
                        modifier = Modifier.weight(1f)
                    )
                }
            }

            item { Spacer(modifier = Modifier.height(12.dp)) }

            item {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 20.dp),
                    horizontalArrangement = Arrangement.spacedBy(12.dp)
                ) {
                    HealthMetricCard(
                        title = "Water",
                        value = "${state.todayWaterMl}",
                        unit = "ml",
                        icon = Icons.Filled.WaterDrop,
                        accentColor = VitalBlue,
                        softColor = VitalBlueSoft,
                        progress = state.todayWaterMl.toFloat() / state.waterGoalMl,
                        modifier = Modifier.weight(1f).clickable { onNavigateToHydration() }
                    )
                    HealthMetricCard(
                        title = "Nutrition",
                        value = "${state.todayCalories}",
                        unit = "kcal",
                        icon = Icons.Filled.Restaurant,
                        accentColor = VitalPurple,
                        softColor = VitalPurpleSoft,
                        progress = state.todayCalories / state.calorieGoal.toFloat(),
                        modifier = Modifier.weight(1f).clickable { onNavigateToNutrition() }
                    )
                }
            }

            item { Spacer(modifier = Modifier.height(12.dp)) }

            item {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 20.dp),
                    horizontalArrangement = Arrangement.spacedBy(12.dp)
                ) {
                    HealthMetricCard(
                        title = "Sleep",
                        value = if (state.isSleepMode) "%.1f".format(state.sleepData.durationHours) else "%.1f".format(state.sleepData.durationHours),
                        unit = if (state.isSleepMode) "hrs (Active)" else "hrs",
                        icon = if (state.isSleepMode) Icons.Filled.Bedtime else Icons.Filled.Bedtime,
                        accentColor = if (state.isSleepMode) VitalBlue else VitalCyan,
                        softColor = if (state.isSleepMode) VitalBlueSoft else VitalCyanSoft,
                        progress = state.sleepData.durationHours / state.sleepGoalHours,
                        modifier = Modifier.weight(1f).clickable { onNavigateToSleep() }
                    )
                    HealthMetricCard(
                        title = "Distance",
                        value = "%.1f".format(state.activityData.distanceKm),
                        unit = "km",
                        icon = Icons.Filled.Place,
                        accentColor = VitalPink,
                        softColor = VitalPinkSoft,
                        progress = state.activityData.distanceKm / 5f,
                        modifier = Modifier.weight(1f)
                    )
                }
            }

            // Sleep Tracking Module
            item {
                var targetSleepHours by remember { mutableStateOf(8f) }
                val isSleepMode = state.isSleepMode
                Column {
                    SectionHeader(title = "Sleep Mode", subtitle = "Track your rest")

                    Column(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(horizontal = 20.dp)
                            .clip(CardShape)
                            .background(if (isSleepMode) VitalBlueSoft else MaterialTheme.colorScheme.surface)
                            .border(1.dp, if (isSleepMode) VitalBlue else GlassBorder, CardShape)
                            .padding(16.dp)
                    ) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Row(
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(12.dp)
                            ) {
                                Box(
                                    modifier = Modifier
                                        .size(40.dp)
                                        .clip(CircleShape)
                                        .background(if (isSleepMode) VitalBlue else ElevatedDark),
                                    contentAlignment = Alignment.Center
                                ) {
                                    Icon(
                                        Icons.Filled.Bedtime,
                                        contentDescription = null,
                                        tint = MaterialTheme.colorScheme.onBackground,
                                        modifier = Modifier.size(20.dp)
                                    )
                                }
                                Column {
                                    Text(
                                        text = if (isSleepMode) "Sleeping..." else "Ready for bed?",
                                        style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.Bold),
                                        color = MaterialTheme.colorScheme.onBackground
                                    )
                                    Text(
                                        text = if (isSleepMode) "Tracking session" else "Turn on to start tracking",
                                        style = MaterialTheme.typography.bodySmall,
                                        color = SubtleGray
                                    )
                                }
                            }
                            Switch(
                        checked = isSleepMode,
                        onCheckedChange = {
                            viewModel.toggleSleepMode(it)
                        },
                        colors = SwitchDefaults.colors(
                                    checkedThumbColor = PureWhite,
                                    checkedTrackColor = VitalBlue,
                                    uncheckedThumbColor = SubtleGray,
                                    uncheckedTrackColor = ElevatedDark
                                )
                            )
                        }

                        if (isSleepMode && state.activeDurationHours > 12f) {
                            Button(
                                onClick = { viewModel.toggleSleepMode(false) },
                                modifier = Modifier.fillMaxWidth().padding(top = 12.dp),
                                colors = ButtonDefaults.buttonColors(containerColor = VitalRedSoft, contentColor = VitalRed),
                                shape = CardShape
                            ) {
                                Icon(Icons.Default.Stop, null, modifier = Modifier.size(18.dp))
                                Spacer(modifier = Modifier.width(8.dp))
                                Text("End Session", style = MaterialTheme.typography.labelMedium.copy(fontWeight = FontWeight.Bold))
                            }
                        }

                        AnimatedVisibility(visible = isSleepMode) {
                            Column(modifier = Modifier.fillMaxWidth().padding(top = 16.dp)) {
                                Divider(color = DividerColor, modifier = Modifier.padding(bottom = 12.dp))
                                Row(
                                    modifier = Modifier.fillMaxWidth(),
                                    horizontalArrangement = Arrangement.SpaceBetween,
                                    verticalAlignment = Alignment.CenterVertically
                                ) {
                                    Text("Target Sleep Duration", style = MaterialTheme.typography.labelMedium, color = SubtleGray)
                                    Text("${targetSleepHours.toInt()} hrs", style = MaterialTheme.typography.labelMedium.copy(fontWeight = FontWeight.Bold), color = VitalBlue)
                                }
                                Slider(
                                    value = targetSleepHours,
                                    onValueChange = { targetSleepHours = it },
                                    valueRange = 4f..12f,
                                    steps = 7,
                                    colors = SliderDefaults.colors(
                                        thumbColor = PureWhite,
                                        activeTrackColor = VitalBlue,
                                        inactiveTrackColor = ElevatedDark
                                    ),
                                    modifier = Modifier.fillMaxWidth()
                                )
                                Text(
                                    text = "An alarm will sound to wake you up gently.",
                                    style = MaterialTheme.typography.labelSmall,
                                    color = SubtleGray,
                                    modifier = Modifier.align(Alignment.CenterHorizontally).padding(top = 4.dp)
                                )
                            }
                        }
                    }
                }
            }

            item { Spacer(modifier = Modifier.height(24.dp)) }

            // AI Wellness Insights
            item { SectionHeader(title = "AI Insights", subtitle = "Personalized for you") }

            item {
                when (state.insightsState) {
                    is InsightsState.Loading -> {
                        LazyRow(
                            contentPadding = PaddingValues(horizontal = 20.dp),
                            horizontalArrangement = Arrangement.spacedBy(12.dp)
                        ) {
                            items(3) { InsightSkeleton() }
                        }
                    }
                    is InsightsState.Success -> {
                        LazyRow(
                            contentPadding = PaddingValues(horizontal = 20.dp),
                            horizontalArrangement = Arrangement.spacedBy(12.dp)
                        ) {
                            items(state.wellnessInsights, key = { it.id }) { insight ->
                                InsightCard(insight)
                            }
                        }
                    }
                    is InsightsState.Error -> {
                        Box(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(horizontal = 20.dp)
                                .clip(CardShape)
                                .background(MaterialTheme.colorScheme.surface)
                                .padding(24.dp),
                            contentAlignment = Alignment.Center
                        ) {
                            Text("Unable to load insights", style = MaterialTheme.typography.bodySmall, color = SubtleGray)
                        }
                    }
                }
            }

            item { Spacer(modifier = Modifier.height(24.dp)) }
        }

        // Floating AI Button
        FloatingAIButton(
            onClick = onNavigateToAIChat,
            modifier = Modifier
                .align(Alignment.BottomEnd)
                .padding(end = 20.dp, bottom = 88.dp)
        )
    }
}

@Composable
private fun InsightSkeleton() {
    Box(
        modifier = Modifier
            .width(280.dp)
            .height(100.dp)
            .clip(CardShape)
            .background(MaterialTheme.colorScheme.surface.copy(alpha = 0.5f))
            .border(1.dp, GlassBorder, CardShape)
    )
}

@Composable
private fun ScorePill(label: String, score: Int, color: androidx.compose.ui.graphics.Color) {
    Row(
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(8.dp)
    ) {
        Box(
            modifier = Modifier
                .size(8.dp)
                .clip(androidx.compose.foundation.shape.CircleShape)
                .background(color)
        )
        Column {
            Text(text = label, style = MaterialTheme.typography.labelSmall, color = SubtleGray)
            Text(
                text = "$score%",
                style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.Bold),
                color = MaterialTheme.colorScheme.onBackground
            )
        }
    }
}

@Composable
private fun InsightCard(insight: com.deepholistics.deepvitals.domain.model.WellnessInsight) {
    val categoryColor = when (insight.category) {
        com.deepholistics.deepvitals.domain.model.InsightCategory.ACTIVITY -> VitalGreen
        com.deepholistics.deepvitals.domain.model.InsightCategory.HYDRATION -> VitalBlue
        com.deepholistics.deepvitals.domain.model.InsightCategory.NUTRITION -> VitalOrange
        com.deepholistics.deepvitals.domain.model.InsightCategory.SLEEP -> VitalPurple
        com.deepholistics.deepvitals.domain.model.InsightCategory.BIOMARKER -> VitalCyan
        com.deepholistics.deepvitals.domain.model.InsightCategory.MOTIVATION -> VitalYellow
        else -> SubtleGray
    }

    Box(
        modifier = Modifier
            .width(280.dp)
            .clip(CardShape)
            .background(MaterialTheme.colorScheme.surface)
            .border(1.dp, GlassBorder, CardShape)
            .padding(16.dp)
    ) {
        Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                Box(
                    modifier = Modifier
                        .size(8.dp)
                        .clip(androidx.compose.foundation.shape.CircleShape)
                        .background(categoryColor)
                )
                Text(
                    text = insight.category.displayName,
                    style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.SemiBold),
                    color = categoryColor
                )
            }
            Text(
                text = insight.message,
                style = MaterialTheme.typography.bodySmall,
                color = TextSecondary,
                lineHeight = 18.sp
            )
        }
    }
}
