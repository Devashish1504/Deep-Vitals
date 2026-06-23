package com.deepholistics.deepvitals.presentation.sleep

import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.tween
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.shape.CircleShape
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
import androidx.compose.ui.graphics.PathEffect
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.hilt.navigation.compose.hiltViewModel
import com.deepholistics.deepvitals.domain.model.SleepData
import com.deepholistics.deepvitals.presentation.components.AnimatedProgressRing
import com.deepholistics.deepvitals.presentation.components.SectionHeader
import com.deepholistics.deepvitals.ui.theme.*
import java.text.SimpleDateFormat
import java.util.*

@Composable
fun SleepScreen(
    viewModel: SleepViewModel = hiltViewModel(),
    onNavigateBack: () -> Unit = {}
) {
    val state by viewModel.state.collectAsState()
    val todaySleep = state.todaySleep ?: SleepData()
    val displaySleep = if (state.isSleepMode) todaySleep else (state.recentCompletedSleep ?: todaySleep)

    var selectedDaySleep by remember { mutableStateOf<SleepData?>(null) }
    var showDetailDialog by remember { mutableStateOf(false) }
    var showManualEntryDialog by remember { mutableStateOf(false) }

    if (showDetailDialog && selectedDaySleep != null) {
        SleepDetailDialog(
            data = selectedDaySleep!!,
            onDismiss = { showDetailDialog = false },
            viewModel = viewModel,
            consistency = state.consistency
        )
    }

    if (showManualEntryDialog) {
        ManualSleepEntryDialog(
            onDismiss = { showManualEntryDialog = false },
            onSave = { start, end, date ->
                viewModel.addManualSleep(start, end, date)
                showManualEntryDialog = false
            }
        )
    }

    LazyColumn(
        modifier = Modifier
            .fillMaxSize()
            .background(MaterialTheme.colorScheme.background)
            .statusBarsPadding()
    ) {
        item {
            Row(
                modifier = Modifier.fillMaxWidth().padding(horizontal = 12.dp, vertical = 8.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                IconButton(onClick = onNavigateBack) {
                    Icon(Icons.Filled.ArrowBack, "Back", tint = MaterialTheme.colorScheme.onBackground)
                }
                Text(
                    text = "Sleep Tracking",
                    style = MaterialTheme.typography.headlineMedium.copy(fontWeight = FontWeight.Bold),
                    color = MaterialTheme.colorScheme.onBackground
                )
            }
        }

        // Quality Progress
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
                    AnimatedProgressRing(
                        progress = displaySleep.quality / 10f,
                        size = 140.dp,
                        strokeWidth = 12.dp,
                        centerValue = "${displaySleep.quality}",
                        centerUnit = "/ 10 Quality",
                        gradientColors = listOf(VitalPurple, VitalCyan)
                    )

                    Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                        Text(
                            text = viewModel.getQualityLabel(displaySleep.quality),
                            style = MaterialTheme.typography.titleLarge.copy(fontWeight = FontWeight.Bold),
                            color = VitalCyan
                        )
                        Text(
                            text = state.consistency,
                            style = MaterialTheme.typography.labelMedium,
                            color = SubtleGray
                        )
                    }
                }
            }
        }

        // Toggle Module
        item {
            Spacer(modifier = Modifier.height(24.dp))
            SectionHeader(title = "Sleep Mode")
            
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 20.dp)
                    .clip(CardShape)
                    .background(if (state.isSleepMode) VitalBlueSoft else MaterialTheme.colorScheme.surface)
                    .border(1.dp, if (state.isSleepMode) VitalBlue else GlassBorder, CardShape)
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
                                .background(if (state.isSleepMode) VitalBlue else ElevatedDark),
                            contentAlignment = Alignment.Center
                        ) {
                            Icon(Icons.Filled.Bedtime, null, tint = PureWhite, modifier = Modifier.size(20.dp))
                        }
                        Column {
                            Text(
                                text = if (state.isSleepMode) "Sleeping..." else "Track Sleep",
                                style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.Bold),
                                color = MaterialTheme.colorScheme.onBackground
                            )
                            Text(
                                text = if (state.isSleepMode) "Session active" else "Turn on when in bed",
                                style = MaterialTheme.typography.bodySmall,
                                color = SubtleGray
                            )
                        }
                    }
                    Switch(
                        checked = state.isSleepMode,
                        onCheckedChange = { viewModel.toggleSleepMode(it) },
                        colors = SwitchDefaults.colors(
                            checkedThumbColor = PureWhite,
                            checkedTrackColor = VitalBlue,
                            uncheckedThumbColor = SubtleGray,
                            uncheckedTrackColor = ElevatedDark
                        )
                    )
                }

                if (state.isSleepMode && state.activeDurationHours > 12f) {
                    Button(
                        onClick = { viewModel.forceEndSleep() },
                        modifier = Modifier.fillMaxWidth().padding(top = 12.dp),
                        colors = ButtonDefaults.buttonColors(containerColor = VitalRedSoft, contentColor = VitalRed),
                        shape = CardShape
                    ) {
                        Icon(Icons.Default.Stop, null, modifier = Modifier.size(18.dp))
                        Spacer(modifier = Modifier.width(8.dp))
                        Text("End Session", style = MaterialTheme.typography.labelMedium.copy(fontWeight = FontWeight.Bold))
                    }
                }

                if (state.isSleepMode && state.activeDurationHours > 12f) {
                    Button(
                        onClick = { viewModel.forceEndSleep() },
                        modifier = Modifier.fillMaxWidth().padding(top = 12.dp),
                        colors = ButtonDefaults.buttonColors(containerColor = VitalRedSoft, contentColor = VitalRed),
                        shape = CardShape
                    ) {
                        Icon(Icons.Default.Stop, null, modifier = Modifier.size(18.dp))
                        Spacer(modifier = Modifier.width(8.dp))
                        Text("End Session", style = MaterialTheme.typography.labelMedium.copy(fontWeight = FontWeight.Bold))
                    }
                }

                // Unified Add Sleep button below the toggle
                Button(
                    onClick = { showManualEntryDialog = true },
                    modifier = Modifier.fillMaxWidth().padding(top = 16.dp),
                    shape = CardShape,
                    colors = ButtonDefaults.buttonColors(containerColor = VitalBlueSoft, contentColor = VitalBlue)
                ) {
                    Icon(Icons.Default.Add, null, modifier = Modifier.size(18.dp))
                    Spacer(modifier = Modifier.width(8.dp))
                    Text("Add Sleep Manually", style = MaterialTheme.typography.labelMedium.copy(fontWeight = FontWeight.Bold))
                }
                
                if (displaySleep.durationHours > 0) {
                    Divider(color = DividerColor, modifier = Modifier.padding(vertical = 12.dp))
                    Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                        Text(if (state.isSleepMode) "Sleep So Far:" else "Most Recent Rest:", style = MaterialTheme.typography.labelMedium, color = SubtleGray)
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            if (state.isSleepMode) {
                                Icon(Icons.Default.Schedule, null, modifier = Modifier.size(14.dp).padding(end = 4.dp), tint = VitalBlue)
                            }
                            Text(
                                text = formatDuration(displaySleep.durationHours),
                                style = MaterialTheme.typography.labelMedium.copy(fontWeight = FontWeight.Bold),
                                color = MaterialTheme.colorScheme.onBackground
                            )
                        }
                    }
                }
            }
        }

        // Weekly Pattern
        item {
            Spacer(modifier = Modifier.height(32.dp))
            SectionHeader(title = "Weekly Pattern", subtitle = "Sun to Sat")
            
            val weeklyData = remember(state.weeklySleep, todaySleep) {
                prepareWeeklySleepData(state.weeklySleep, todaySleep)
            }
            
            SleepBarChart(
                data = weeklyData,
                targetHours = state.sleepTarget,
                onDayClick = { 
                    selectedDaySleep = it
                    showDetailDialog = true
                },
                modifier = Modifier.padding(horizontal = 20.dp, vertical = 12.dp)
            )
        }

        item { Spacer(modifier = Modifier.height(40.dp)) }
    }
}

@Composable
private fun SleepBarChart(
    data: List<SleepData>,
    targetHours: Float,
    onDayClick: (SleepData) -> Unit,
    modifier: Modifier = Modifier
) {
    if (data.isEmpty()) return

    val maxDuration = remember(data, targetHours) { (data.maxOfOrNull { it.durationHours } ?: targetHours).coerceAtLeast(targetHours) }
    val labels = listOf("Sun", "Mon", "Tue", "Wed", "Thu", "Fri", "Sat")
    
    val animationProgress = remember { Animatable(0f) }
    LaunchedEffect(Unit) {
        animationProgress.animateTo(1f, tween(1000))
    }

    Box(
        modifier = modifier
            .fillMaxWidth()
            .height(240.dp)
            .clip(CardShape)
            .background(MaterialTheme.colorScheme.surface)
            .border(1.dp, GlassBorder, CardShape)
            .padding(16.dp)
    ) {
        Column {
            Box(modifier = Modifier.weight(1f).fillMaxWidth()) {
                // Goal Reference Line
                Canvas(modifier = Modifier.fillMaxSize()) {
                    val y = size.height - (size.height * (targetHours / maxDuration))
                    drawLine(
                        color = VitalCyan.copy(alpha = 0.5f),
                        start = Offset(0f, y),
                        end = Offset(size.width, y),
                        strokeWidth = 1.dp.toPx(),
                        pathEffect = PathEffect.dashPathEffect(floatArrayOf(10f, 10f), 0f)
                    )
                }
                
                Text(
                    text = "Goal: ${targetHours.toInt()}hrs",
                    style = MaterialTheme.typography.labelSmall,
                    color = VitalCyan,
                    modifier = Modifier
                        .align(Alignment.TopEnd)
                        .padding(top = (240 - 32 - (240 - 32) * (targetHours / maxDuration)).toInt().coerceAtLeast(0).dp)
                        .padding(end = 4.dp)
                )

                Row(
                    modifier = Modifier.fillMaxSize(),
                    horizontalArrangement = Arrangement.spacedBy(12.dp),
                    verticalAlignment = Alignment.Bottom
                ) {
                    data.forEachIndexed { index, dayData ->
                        val barHeightFactor = (dayData.durationHours / maxDuration) * animationProgress.value
                        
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
                                
                                val barHeightPx = (canvasHeight * barHeightFactor).coerceAtLeast(4.dp.toPx())
                                
                                drawRoundRect(
                                    brush = Brush.verticalGradient(
                                        colors = listOf(VitalPurple, VitalCyan)
                                    ),
                                    topLeft = Offset(0f, canvasHeight - barHeightPx),
                                    size = Size(canvasWidth, barHeightPx),
                                    cornerRadius = CornerRadius(4.dp.toPx(), 4.dp.toPx())
                                )
                            }
                        }
                    }
                }
            }
            
            Spacer(modifier = Modifier.height(8.dp))
            
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                labels.forEach { label ->
                    Text(
                        text = label,
                        modifier = Modifier.weight(1f),
                        style = MaterialTheme.typography.labelSmall,
                        color = SubtleGray,
                        textAlign = TextAlign.Center
                    )
                }
            }
        }
    }
}

private fun prepareWeeklySleepData(historical: List<SleepData>, today: SleepData): List<SleepData> {
    val sdf = SimpleDateFormat("yyyy-MM-dd", Locale.getDefault())
    val result = mutableListOf<SleepData>()
    val calendar = Calendar.getInstance()
    calendar.set(Calendar.DAY_OF_WEEK, Calendar.SUNDAY)
    calendar.set(Calendar.HOUR_OF_DAY, 0)
    calendar.set(Calendar.MINUTE, 0)
    calendar.set(Calendar.SECOND, 0)
    calendar.set(Calendar.MILLISECOND, 0)
    
    val todayStr = sdf.format(Date())

    for (i in 0..6) {
        val dateString = sdf.format(calendar.time)
        val data = when {
            dateString == todayStr -> today.copy(date = calendar.timeInMillis)
            calendar.time.before(Date()) -> {
                // Past days this week: get from history
                historical.find { 
                    try {
                       // Historical date string comparison
                       it.bedTime.isNotEmpty() && sdf.format(Date(it.date)) == dateString
                    } catch(e: Exception) { false }
                } ?: SleepData(durationHours = 0f, date = calendar.timeInMillis)
            }
            else -> {
                // Future days: show 0
                SleepData(durationHours = 0f, date = calendar.timeInMillis)
            }
        }
        result.add(data)
        calendar.add(Calendar.DAY_OF_YEAR, 1)
    }
    return result
}

@Composable
private fun SleepDetailDialog(
    data: SleepData,
    onDismiss: () -> Unit,
    viewModel: SleepViewModel,
    consistency: String
) {
    val dateObj = Date(data.date)
    val displayDate = SimpleDateFormat("dd/MM/yyyy", Locale.getDefault()).format(dateObj)
    val fullDayName = SimpleDateFormat("EEEE", Locale.getDefault()).format(dateObj)

    AlertDialog(
        onDismissRequest = onDismiss,
        containerColor = MaterialTheme.colorScheme.surface,
        title = {
            Column {
                Text(text = displayDate, style = MaterialTheme.typography.titleLarge.copy(fontWeight = FontWeight.Bold), color = MaterialTheme.colorScheme.onSurface)
                Text(text = fullDayName, style = MaterialTheme.typography.labelMedium, color = SubtleGray)
            }
        },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
                DetailRow("Start Time", data.bedTime)
                DetailRow("Wake Time", if (data.wakeTime == "--:--") "In progress" else data.wakeTime)
                DetailRow("Duration", formatDuration(data.durationHours))
                DetailRow("Quality", "${data.quality}/10 (${viewModel.getQualityLabel(data.quality)})")
                DetailRow("Consistency", consistency)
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
private fun ManualSleepEntryDialog(
    onDismiss: () -> Unit,
    onSave: (Long, Long, String) -> Unit
) {
    var sleepTime by remember { mutableStateOf("22:00") }
    var wakeTime by remember { mutableStateOf("06:00") }
    val sdf = SimpleDateFormat("yyyy-MM-dd", Locale.getDefault())
    val yesterday = Calendar.getInstance().apply { add(Calendar.DAY_OF_YEAR, -1) }
    var selectedDate by remember { mutableStateOf(sdf.format(yesterday.time)) }

    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text("Add Sleep Manually") },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
                OutlinedTextField(
                    value = selectedDate,
                    onValueChange = { selectedDate = it },
                    label = { Text("Date (yyyy-MM-dd)") },
                    modifier = Modifier.fillMaxWidth()
                )
                OutlinedTextField(
                    value = sleepTime,
                    onValueChange = { sleepTime = it },
                    label = { Text("Sleep Time (HH:mm)") },
                    modifier = Modifier.fillMaxWidth()
                )
                OutlinedTextField(
                    value = wakeTime,
                    onValueChange = { wakeTime = it },
                    label = { Text("Wake Time (HH:mm)") },
                    modifier = Modifier.fillMaxWidth()
                )
            }
        },
        confirmButton = {
            Button(onClick = {
                try {
                    val dateObj = sdf.parse(selectedDate) ?: Date()
                    val sleepParts = sleepTime.split(":")
                    val wakeParts = wakeTime.split(":")
                    
                    val sleepCal = Calendar.getInstance().apply {
                        time = dateObj
                        set(Calendar.HOUR_OF_DAY, sleepParts[0].toInt())
                        set(Calendar.MINUTE, sleepParts[1].toInt())
                    }
                    
                    val wakeCal = Calendar.getInstance().apply {
                        time = dateObj
                        set(Calendar.HOUR_OF_DAY, wakeParts[0].toInt())
                        set(Calendar.MINUTE, wakeParts[1].toInt())
                    }
                    
                    if (wakeCal.before(sleepCal)) {
                        wakeCal.add(Calendar.DAY_OF_YEAR, 1)
                    }
                    
                    onSave(sleepCal.timeInMillis, wakeCal.timeInMillis, selectedDate)
                } catch (e: Exception) {
                    // Handle parse error
                }
            }) {
                Text("Save")
            }
        },
        dismissButton = {
            TextButton(onClick = onDismiss) {
                Text("Cancel")
            }
        }
    )
}

@Composable
private fun DetailRow(label: String, value: String) {
    Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
        Text(text = label, style = MaterialTheme.typography.bodyMedium, color = SubtleGray)
        Text(text = value, style = MaterialTheme.typography.bodyMedium.copy(fontWeight = FontWeight.Bold), color = MaterialTheme.colorScheme.onSurface)
    }
}

private fun formatDuration(hours: Float): String {
    val h = hours.toInt()
    val m = ((hours - h) * 60).toInt()
    return if (h > 0) "${h}h ${m}m" else "${m}m"
}
