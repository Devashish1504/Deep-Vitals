package com.deepholistics.deepvitals.presentation.activity

import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.*
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.hilt.navigation.compose.hiltViewModel
import com.deepholistics.deepvitals.domain.model.ActivityData
import com.deepholistics.deepvitals.presentation.components.AnimatedProgressRing
import com.deepholistics.deepvitals.presentation.components.HealthMetricCard
import com.deepholistics.deepvitals.presentation.components.SectionHeader
import com.deepholistics.deepvitals.ui.theme.*
import java.text.SimpleDateFormat
import java.util.*

@Composable
fun ActivityScreen(
    viewModel: ActivityViewModel = hiltViewModel()
) {
    val state by viewModel.state.collectAsState()
    val todayActivity = state.todayActivity ?: ActivityData()
    
    var selectedDayActivity by remember { mutableStateOf<ActivityData?>(null) }
    var showDetailDialog by remember { mutableStateOf(false) }

    if (showDetailDialog && selectedDayActivity != null) {
        ActivityDetailDialog(
            data = selectedDayActivity!!,
            onDismiss = { showDetailDialog = false }
        )
    }

    val context = androidx.compose.ui.platform.LocalContext.current
    val permissionLauncher = androidx.activity.compose.rememberLauncherForActivityResult(
        androidx.activity.result.contract.ActivityResultContracts.RequestMultiplePermissions()
    ) { _ -> }

    LaunchedEffect(Unit) {
        val permissions = mutableListOf(
            android.Manifest.permission.ACTIVITY_RECOGNITION,
            android.Manifest.permission.POST_NOTIFICATIONS
        )
        permissionLauncher.launch(permissions.toTypedArray())
        
        val intent = android.content.Intent(context, StepTrackingService::class.java)
        if (android.os.Build.VERSION.SDK_INT >= android.os.Build.VERSION_CODES.O) {
            context.startForegroundService(intent)
        } else {
            context.startService(intent)
        }
    }

    LazyColumn(
        modifier = Modifier
            .fillMaxSize()
            .background(MaterialTheme.colorScheme.background)
            .statusBarsPadding()
    ) {
        item {
            Text(
                text = "Activity",
                style = MaterialTheme.typography.headlineLarge.copy(fontWeight = FontWeight.Bold),
                color = MaterialTheme.colorScheme.onBackground,
                modifier = Modifier.padding(horizontal = 20.dp, vertical = 16.dp)
            )
        }

        // Steps Progress
        item {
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
                    val displaySteps = maxOf(todayActivity.totalSteps, todayActivity.slowWalkSteps + todayActivity.normalWalkSteps + todayActivity.briskWalkSteps + todayActivity.runningSteps)
                    
                    AnimatedProgressRing(
                        progress = displaySteps.toFloat() / state.stepsTarget.coerceAtLeast(1),
                        size = 140.dp,
                        strokeWidth = 12.dp,
                        centerValue = "%,d".format(displaySteps),
                        centerUnit = "of %,d steps".format(state.stepsTarget),
                        gradientColors = listOf(VitalGreen, VitalBlue)
                    )

                    Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                        ActivityStatPill("Slow", todayActivity.slowWalkSteps, VitalGreen)
                        ActivityStatPill("Normal", todayActivity.normalWalkSteps, VitalBlue)
                        ActivityStatPill("Brisk", todayActivity.briskWalkSteps, VitalOrange)
                        ActivityStatPill("Running", todayActivity.runningSteps, VitalPurple)
                        
                        Spacer(modifier = Modifier.height(4.dp))
                        
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            Text("🔥", fontSize = 14.sp)
                            Spacer(modifier = Modifier.width(4.dp))
                            Text(
                                text = if (state.streak > 0) "${state.streak} Day Streak" else "Start streak!",
                                style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.Bold),
                                color = VitalOrange
                            )
                        }
                    }
                }
            }
        }

        item { Spacer(modifier = Modifier.height(24.dp)) }

        // Metrics Grid
        item {
            SectionHeader(title = "Health Metrics")
            
            Column(
                modifier = Modifier.padding(horizontal = 20.dp),
                verticalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                Row(horizontalArrangement = Arrangement.spacedBy(12.dp)) {
                    HealthMetricCard(
                        title = "Distance",
                        value = "%.2f".format(todayActivity.distanceKm),
                        unit = "km",
                        icon = Icons.Filled.Route,
                        accentColor = VitalBlue,
                        softColor = VitalBlueSoft,
                        modifier = Modifier.weight(1f)
                    )
                    HealthMetricCard(
                        title = "Calories",
                        value = "${todayActivity.caloriesBurned}",
                        unit = "kcal",
                        icon = Icons.Filled.LocalFireDepartment,
                        accentColor = VitalOrange,
                        softColor = VitalOrangeSoft,
                        modifier = Modifier.weight(1f)
                    )
                }

                Row(horizontalArrangement = Arrangement.spacedBy(12.dp)) {
                    HealthMetricCard(
                        title = "Active",
                        value = "${todayActivity.activeMinutes}",
                        unit = "mins",
                        icon = Icons.Filled.Timer,
                        accentColor = VitalPurple,
                        softColor = VitalPurpleSoft,
                        modifier = Modifier.weight(1f)
                    )
                    HealthMetricCard(
                        title = "Brisk",
                        value = "${todayActivity.briskWalkMinutes}",
                        unit = "mins",
                        icon = Icons.Filled.Bolt,
                        accentColor = VitalCyan,
                        softColor = VitalCyanSoft,
                        modifier = Modifier.weight(1f)
                    )
                }
                
                Row(horizontalArrangement = Arrangement.spacedBy(12.dp)) {
                    HealthMetricCard(
                        title = "Speed",
                        value = "%.1f".format(todayActivity.averageSpeedKmh),
                        unit = "km/h",
                        icon = Icons.Filled.Speed,
                        accentColor = VitalGreen,
                        softColor = VitalGreenSoft,
                        modifier = Modifier.weight(1f)
                    )
                    HealthMetricCard(
                        title = "Sedentary",
                        value = formatMinutes(todayActivity.sedentaryMinutes),
                        unit = "",
                        icon = Icons.Filled.Chair,
                        accentColor = SubtleGray,
                        softColor = ElevatedDark,
                        modifier = Modifier.weight(1f)
                    )
                }
            }
        }

        item { Spacer(modifier = Modifier.height(32.dp)) }

        // Weekly Graph
        item {
            SectionHeader(title = "Weekly Progress", subtitle = "Sun to Sat")
            val weeklyData = remember(state.weeklyActivity, todayActivity) {
                prepareWeeklyChartData(state.weeklyActivity, todayActivity)
            }
            ActivityBarChart(
                data = weeklyData,
                labels = listOf("Sun", "Mon", "Tue", "Wed", "Thu", "Fri", "Sat"),
                targetValue = state.stepsTarget,
                onDayClick = {
                    selectedDayActivity = it
                    showDetailDialog = true
                },
                modifier = Modifier.padding(horizontal = 20.dp, vertical = 12.dp)
            )
        }

        item { Spacer(modifier = Modifier.height(24.dp)) }

        // Monthly Graph
        item {
            val monthName = remember { SimpleDateFormat("MMMM yyyy", Locale.getDefault()).format(Date()) }
            SectionHeader(title = "Monthly Trends", subtitle = monthName)
            val monthlyData = remember(state.monthlyActivity, todayActivity) {
                prepareMonthlyChartData(state.monthlyActivity, todayActivity)
            }
            val monthlyLabels = remember(monthlyData) {
                val maxDays = monthlyData.size
                (1..maxDays).map { day ->
                    when (day) {
                        1 -> "1"
                        5 -> "5"
                        10 -> "10"
                        15 -> "15"
                        20 -> "20"
                        25 -> "25"
                        maxDays -> maxDays.toString()
                        else -> ""
                    }
                }
            }
            ActivityBarChart(
                data = monthlyData,
                labels = monthlyLabels,
                targetValue = state.stepsTarget,
                onDayClick = {
                    selectedDayActivity = it
                    showDetailDialog = true
                },
                modifier = Modifier.padding(horizontal = 20.dp, vertical = 12.dp)
            )
        }

        item { Spacer(modifier = Modifier.height(40.dp)) }
    }
}

private fun prepareWeeklyChartData(historical: List<ActivityData>, today: ActivityData): List<ActivityData> {
    val sdf = SimpleDateFormat("yyyy-MM-dd", Locale.getDefault())
    val result = mutableListOf<ActivityData>()
    val calendar = Calendar.getInstance()
    
    // Set to current week's Sunday
    calendar.set(Calendar.DAY_OF_WEEK, Calendar.SUNDAY)
    // If it moved forward to next Sunday, move back
    if (calendar.time.after(Date())) {
        calendar.add(Calendar.DAY_OF_YEAR, -7)
    }
    
    calendar.set(Calendar.HOUR_OF_DAY, 0)
    calendar.set(Calendar.MINUTE, 0)
    calendar.set(Calendar.SECOND, 0)
    calendar.set(Calendar.MILLISECOND, 0)
    
    val todayStr = sdf.format(Date())

    for (i in 0..6) {
        val dateString = sdf.format(calendar.time)
        val data = when {
            dateString == todayStr -> today.copy(date = dateString)
            else -> {
                historical.find { it.date == dateString } ?: ActivityData(date = dateString, totalSteps = 0)
            }
        }
        result.add(data)
        calendar.add(Calendar.DAY_OF_YEAR, 1)
    }
    return result
}

private fun prepareMonthlyChartData(historical: List<ActivityData>, today: ActivityData): List<ActivityData> {
    val sdf = SimpleDateFormat("yyyy-MM-dd", Locale.getDefault())
    val result = mutableListOf<ActivityData>()
    val calendar = Calendar.getInstance()
    val maxDays = calendar.getActualMaximum(Calendar.DAY_OF_MONTH)
    calendar.set(Calendar.DAY_OF_MONTH, 1)
    calendar.set(Calendar.HOUR_OF_DAY, 0)
    calendar.set(Calendar.MINUTE, 0)
    calendar.set(Calendar.SECOND, 0)
    calendar.set(Calendar.MILLISECOND, 0)
    
    val todayStr = sdf.format(Date())

    for (i in 1..maxDays) {
        val dateString = sdf.format(calendar.time)
        val data = when {
            dateString == todayStr -> today.copy(date = dateString)
            else -> {
                historical.find { it.date == dateString } ?: ActivityData(date = dateString, totalSteps = 0)
            }
        }
        result.add(data)
        calendar.add(Calendar.DAY_OF_YEAR, 1)
    }
    return result
}

@Composable
private fun ActivityStatPill(label: String, value: Int, color: Color) {
    Row(
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(8.dp)
    ) {
        Box(modifier = Modifier.size(8.dp).clip(RoundedCornerShape(2.dp)).background(color))
        Column {
            Text(text = label, style = MaterialTheme.typography.labelSmall, color = SubtleGray)
            Text(
                text = "%,d".format(value),
                style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.Bold),
                color = MaterialTheme.colorScheme.onBackground
            )
        }
    }
}

@Composable
private fun ActivityBarChart(
    data: List<ActivityData>,
    labels: List<String>,
    targetValue: Int = 10000,
    onDayClick: (ActivityData) -> Unit,
    modifier: Modifier = Modifier
) {
    if (data.isEmpty()) return

    // Scale chart based on target or max value in data
    val maxSteps = remember(data, targetValue) { 
        val dataMax = data.maxOfOrNull { it.totalSteps } ?: 0
        maxOf(targetValue, dataMax).coerceAtLeast(1000).toFloat()
    }

    Box(
        modifier = modifier
            .fillMaxWidth()
            .height(220.dp)
            .clip(CardShape)
            .background(MaterialTheme.colorScheme.surface)
            .border(1.dp, GlassBorder, CardShape)
            .padding(16.dp)
    ) {
        Column {
            Row(
                modifier = Modifier
                    .weight(1f)
                    .fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(if (data.size > 7) 2.dp else 12.dp),
                verticalAlignment = Alignment.Bottom
            ) {
                data.forEach { dayData ->
                    val barHeightFactor = dayData.totalSteps.toFloat() / maxSteps
                    
                    Box(
                        modifier = Modifier
                            .weight(1f)
                            .fillMaxHeight()
                            .clickable { onDayClick(dayData) },
                        contentAlignment = Alignment.BottomCenter
                    ) {
                        Canvas(modifier = Modifier
                            .fillMaxWidth()
                            .fillMaxHeight()
                        ) {
                            val canvasHeight = size.height
                            val canvasWidth = size.width
                            
                            // 0 steps -> 4dp (indicator)
                            // > 0 steps -> at least 12dp so it's clearly visible on high resolution screens
                            val barHeightPx = if (dayData.totalSteps > 0) {
                                (canvasHeight * barHeightFactor).coerceAtLeast(12.dp.toPx())
                            } else {
                                4.dp.toPx()
                            }
                            
                            drawRoundRect(
                                brush = Brush.verticalGradient(
                                    colors = if (dayData.totalSteps > 0) listOf(VitalPurple, VitalCyan) else listOf(DividerColor, DividerColor)
                                ),
                                topLeft = Offset(0f, canvasHeight - barHeightPx),
                                size = Size(canvasWidth, barHeightPx),
                                cornerRadius = CornerRadius(2.dp.toPx(), 2.dp.toPx())
                            )
                        }
                    }
                }
            }
            
            Spacer(modifier = Modifier.height(8.dp))
            
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(if (data.size > 7) 2.dp else 12.dp)
            ) {
                labels.forEach { label ->
                    Box(
                        modifier = Modifier.weight(1f),
                        contentAlignment = Alignment.Center
                    ) {
                        Text(
                            text = label,
                            style = MaterialTheme.typography.labelSmall.copy(fontSize = 8.sp),
                            color = SubtleGray,
                            textAlign = TextAlign.Center,
                            maxLines = 1,
                            softWrap = false,
                            overflow = TextOverflow.Visible
                        )
                    }
                }
            }
        }
    }
}

@Composable
private fun ActivityDetailDialog(
    data: ActivityData,
    onDismiss: () -> Unit
) {
    val dateObj = SimpleDateFormat("yyyy-MM-dd", Locale.getDefault()).parse(data.date)
    val displayDate = SimpleDateFormat("dd/MM/yyyy", Locale.getDefault()).format(dateObj ?: Date())
    val fullDayName = SimpleDateFormat("EEEE", Locale.getDefault()).format(dateObj ?: Date())

    AlertDialog(
        onDismissRequest = onDismiss,
        containerColor = MaterialTheme.colorScheme.surface,
        title = {
            Column {
                Text(
                    text = displayDate,
                    style = MaterialTheme.typography.titleLarge.copy(fontWeight = FontWeight.Bold),
                    color = MaterialTheme.colorScheme.onSurface
                )
                Text(
                    text = fullDayName,
                    style = MaterialTheme.typography.labelMedium,
                    color = SubtleGray
                )
            }
        },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
                DetailRow("Total Steps", "%,d".format(data.totalSteps))
                DetailRow("Distance", "%.2f km".format(data.distanceKm))
                DetailRow("Active Minutes", "${data.activeMinutes} mins")
                DetailRow("Brisk Walk", "${data.briskWalkMinutes} mins")
                DetailRow("Calories", "${data.caloriesBurned} kcal")
                DetailRow("Avg Speed", "%.1f km/h".format(data.averageSpeedKmh))
                DetailRow("Sedentary", formatMinutes(data.sedentaryMinutes))
            }
        },
        confirmButton = {
            TextButton(onClick = onDismiss) {
                Text("Close", color = VitalBlue)
            }
        }
    )
}

@Composable
private fun DetailRow(label: String, value: String) {
    Row(
        modifier = Modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.SpaceBetween
    ) {
        Text(text = label, style = MaterialTheme.typography.bodyMedium, color = SubtleGray)
        Text(text = value, style = MaterialTheme.typography.bodyMedium.copy(fontWeight = FontWeight.Bold), color = MaterialTheme.colorScheme.onSurface)
    }
}

private fun formatMinutes(minutes: Int): String {
    val h = minutes / 60
    val m = minutes % 60
    return if (h > 0) "${h}h ${m}m" else "${m}m"
}
