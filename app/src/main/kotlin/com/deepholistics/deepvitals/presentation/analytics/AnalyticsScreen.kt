package com.deepholistics.deepvitals.presentation.analytics

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.*
import androidx.compose.material3.*
import androidx.compose.material3.TabRowDefaults.tabIndicatorOffset
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.hilt.navigation.compose.hiltViewModel
import com.deepholistics.deepvitals.domain.model.ActivityData
import com.deepholistics.deepvitals.presentation.components.*
import com.deepholistics.deepvitals.ui.theme.*
import java.text.SimpleDateFormat
import java.util.*

@Composable
fun AnalyticsScreen(
    viewModel: AnalyticsViewModel = hiltViewModel()
) {
    val state by viewModel.state.collectAsState()
    val context = androidx.compose.ui.platform.LocalContext.current

    var selectedBarValue by remember { mutableStateOf<String?>(null) }
    var selectedBarLabel by remember { mutableStateOf<String>("") }
    
    if (selectedBarValue != null) {
        AlertDialog(
            onDismissRequest = { selectedBarValue = null },
            containerColor = MaterialTheme.colorScheme.surface,
            title = {
                Text(text = "$selectedBarLabel Details", style = MaterialTheme.typography.titleMedium, color = MaterialTheme.colorScheme.onBackground)
            },
            text = {
                Text(text = "Value: $selectedBarValue", style = MaterialTheme.typography.bodyMedium, color = SubtleGray)
            },
            confirmButton = {
                TextButton(onClick = { selectedBarValue = null }) {
                    Text("OK", color = VitalBlue)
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
            .padding(bottom = 80.dp)
    ) {
        Row(
            modifier = Modifier.fillMaxWidth().padding(horizontal = 20.dp, vertical = 16.dp),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            Text(
                text = "Analytics",
                style = MaterialTheme.typography.headlineLarge.copy(fontWeight = FontWeight.Bold),
                color = MaterialTheme.colorScheme.onBackground
            )
            IconButton(onClick = { 
                com.deepholistics.deepvitals.utils.PdfExportUtil.generateAndSharePdf(context, state)
            }) {
                Icon(Icons.Filled.PictureAsPdf, "Export PDF", tint = MaterialTheme.colorScheme.onBackground)
            }
        }

        // Compliance Score Summary
        val complianceScore = remember(state) {
            val aPercent = (state.todaySteps.toFloat() / state.stepsTarget.coerceAtLeast(1) * 100).coerceAtMost(100f)
            val hPercent = (state.todayWater.toFloat() / state.waterTarget.coerceAtLeast(1) * 100).coerceAtMost(100f)
            
            // Nutrition %: based on calorie budget adherence (within 10%)
            val todayCals = state.todayCalories
            val goal = state.calorieTarget
            val diff = Math.abs(todayCals - goal)
            val nPercent = (100 - (diff.toFloat() / goal.coerceAtLeast(1) * 100)).coerceIn(0f, 100f)
            
            val sPercent = (state.todaySleep / state.sleepTarget.coerceAtLeast(0.1f) * 100).coerceAtMost(100f)
            
            ((aPercent + hPercent + nPercent + sPercent) / 4).toInt()
        }

        val complianceLabel = remember(complianceScore) {
            when {
                complianceScore >= 90 -> "Excellent"
                complianceScore >= 80 -> "Very Good"
                complianceScore >= 70 -> "Good"
                complianceScore >= 60 -> "Needs Improvement"
                else -> "Attention Required"
            }
        }

        Box(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 20.dp)
                .clip(CardShape)
                .background(MaterialTheme.colorScheme.surface)
                .border(1.dp, GlassBorder, CardShape)
                .padding(20.dp)
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Column {
                    Text("Compliance Score", style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.SemiBold), color = MaterialTheme.colorScheme.onBackground)
                    Text("Goal Adherence Report", style = MaterialTheme.typography.bodySmall, color = SubtleGray)
                    Spacer(modifier = Modifier.height(16.dp))
                    Row(horizontalArrangement = Arrangement.spacedBy(16.dp), verticalAlignment = Alignment.CenterVertically) {
                        StatPill("Adherence", "$complianceScore%", VitalGreen)
                        
                        Box(
                            modifier = Modifier
                                .clip(CardShape)
                                .background(VitalOrange.copy(alpha = 0.2f))
                                .border(1.dp, VitalOrange, CardShape)
                                .padding(horizontal = 12.dp, vertical = 6.dp)
                        ) {
                            Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(4.dp)) {
                                Text("🔥", fontSize = 16.sp)
                                Text(
                                    complianceLabel,
                                    style = MaterialTheme.typography.labelMedium.copy(fontWeight = FontWeight.Bold),
                                    color = VitalOrange
                                )
                            }
                        }
                    }
                }
                AnimatedProgressRing(
                    progress = complianceScore / 100f,
                    size = 80.dp,
                    strokeWidth = 8.dp,
                    centerValue = "$complianceScore",
                    gradientColors = listOf(VitalGreen, VitalBlue)
                )
            }
        }

        Spacer(modifier = Modifier.height(24.dp))

        // Tabs
        val tabs = listOf("Weekly", "Monthly")
        TabRow(
            selectedTabIndex = state.selectedTab,
            containerColor = MaterialTheme.colorScheme.background,
            contentColor = MaterialTheme.colorScheme.onBackground,
            indicator = { tabPositions ->
                TabRowDefaults.Indicator(
                    Modifier.tabIndicatorOffset(tabPositions[state.selectedTab]),
                    color = VitalBlue
                )
            }
        ) {
            tabs.forEachIndexed { index, title ->
                Tab(
                    selected = state.selectedTab == index,
                    onClick = { viewModel.setTab(index) },
                    text = { Text(title, fontWeight = if (state.selectedTab == index) FontWeight.Bold else FontWeight.Normal) }
                )
            }
        }

        Spacer(modifier = Modifier.height(24.dp))

        val currentLabels = if (state.selectedTab == 0) {
            listOf("Sun", "Mon", "Tue", "Wed", "Thu", "Fri", "Sat")
        } else {
            (1..30).map { if (it % 5 == 0 || it == 1) it.toString() else "" }
        }

        val stepsDataList = remember(state.stepsData, state.selectedTab, state.todaySteps) {
            if (state.selectedTab == 0) prepareWeeklyChartData(state.stepsData, state.todaySteps)
            else prepareMonthlyChartData(state.stepsData, state.todaySteps)
        }
        
        val caloriesDataList = remember(state.stepsData, state.selectedTab, state.todayCalories) {
            if (state.selectedTab == 0) prepareWeeklyChartDataForCalories(state.stepsData, state.todayCalories)
            else prepareMonthlyChartDataForCalories(state.stepsData, state.todayCalories)
        }

        // Steps Chart
        val currentMonthName = remember { SimpleDateFormat("MMMM yyyy", Locale.getDefault()).format(Date()) }
        SectionHeader(
            title = "Steps", 
            subtitle = if (state.selectedTab == 0) "Weekly" else currentMonthName
        )
        Box(
            modifier = Modifier.fillMaxWidth().padding(horizontal = 20.dp).clip(CardShape).background(MaterialTheme.colorScheme.surface).border(1.dp, GlassBorder, CardShape).padding(16.dp)
        ) {
            WeeklyBarChart(
                data = stepsDataList, 
                labels = currentLabels, 
                barColor = VitalGreen,
                onBarClicked = { index -> 
                    selectedBarLabel = "Day ${index + 1}"
                    selectedBarValue = "${stepsDataList[index].toInt()} steps"
                }
            )
        }

        Spacer(modifier = Modifier.height(20.dp))

        // Calories Chart
        SectionHeader(
            title = "Calorie Intake", 
            subtitle = if (state.selectedTab == 0) "Weekly" else currentMonthName
        )
        Box(
            modifier = Modifier.fillMaxWidth().padding(horizontal = 20.dp).clip(CardShape).background(MaterialTheme.colorScheme.surface).border(1.dp, GlassBorder, CardShape).padding(16.dp)
        ) {
            WeeklyBarChart(
                data = caloriesDataList, 
                labels = currentLabels, 
                barColor = VitalOrange,
                onBarClicked = { index -> 
                    selectedBarLabel = "Day ${index + 1}"
                    selectedBarValue = "${caloriesDataList[index].toInt()} kcal"
                }
            )
        }

        Spacer(modifier = Modifier.height(20.dp))

        // Water Intake Chart
        val waterDataList = remember(state.selectedTab, state.todayWater, state.waterData) {
            val sdf = SimpleDateFormat("yyyy-MM-dd", Locale.getDefault())
            val calendar = Calendar.getInstance()
            val todayStr = sdf.format(Date())
            
            if (state.selectedTab == 0) {
                // Weekly alignment (Sun to Sat)
                calendar.set(Calendar.DAY_OF_WEEK, Calendar.SUNDAY)
                if (calendar.time.after(Date())) {
                    calendar.add(Calendar.DAY_OF_YEAR, -7)
                }
                calendar.set(Calendar.HOUR_OF_DAY, 0)
                calendar.set(Calendar.MINUTE, 0)
                calendar.set(Calendar.SECOND, 0)
                calendar.set(Calendar.MILLISECOND, 0)

                (0..6).map {
                    val dStr = sdf.format(calendar.time)
                    val value = if (dStr == todayStr) state.todayWater.toFloat()
                    else state.waterData.find { it.date == dStr }?.totalAmountMl?.toFloat() ?: 0f
                    calendar.add(Calendar.DAY_OF_YEAR, 1)
                    value
                }
            } else {
                // Monthly alignment
                calendar.set(Calendar.DAY_OF_MONTH, 1)
                calendar.set(Calendar.HOUR_OF_DAY, 0)
                calendar.set(Calendar.MINUTE, 0)
                calendar.set(Calendar.SECOND, 0)
                calendar.set(Calendar.MILLISECOND, 0)
                val maxDays = calendar.getActualMaximum(Calendar.DAY_OF_MONTH)

                (1..maxDays).map {
                    val dStr = sdf.format(calendar.time)
                    val value = if (dStr == todayStr) state.todayWater.toFloat()
                    else state.waterData.find { it.date == dStr }?.totalAmountMl?.toFloat() ?: 0f
                    calendar.add(Calendar.DAY_OF_YEAR, 1)
                    value
                }
            }
        }

        SectionHeader(
            title = "Water Intake", 
            subtitle = if (state.selectedTab == 0) "Weekly" else currentMonthName
        )
        Box(
            modifier = Modifier.fillMaxWidth().padding(horizontal = 20.dp).clip(CardShape).background(MaterialTheme.colorScheme.surface).border(1.dp, GlassBorder, CardShape).padding(16.dp)
        ) {
            WeeklyBarChart(
                data = waterDataList, 
                labels = currentLabels, 
                barColor = VitalBlue,
                onBarClicked = { index -> 
                    selectedBarLabel = "Day ${index + 1}"
                    selectedBarValue = "${waterDataList[index].toInt()} ml"
                }
            )
        }

        Spacer(modifier = Modifier.height(20.dp))

        // AI Wellness Report
        SectionHeader(
            title = "AI Wellness Report",
            modifier = Modifier.padding(top = 8.dp)
        )
        Box(
            modifier = Modifier.fillMaxWidth().padding(horizontal = 20.dp).clip(CardShape).background(MaterialTheme.colorScheme.surface).border(1.dp, GlassBorder, CardShape).padding(16.dp)
        ) {
            val report = state.wellnessReport
            if (report != null) {
                Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Text("📊 Weekly Summary", style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.Bold), color = MaterialTheme.colorScheme.onBackground)
                        if (state.isLoadingReport) {
                            CircularProgressIndicator(modifier = Modifier.size(16.dp), strokeWidth = 2.dp, color = VitalBlue)
                        } else {
                            IconButton(onClick = { viewModel.refreshWellnessReport() }, modifier = Modifier.size(24.dp)) {
                                Icon(Icons.Default.Refresh, null, tint = VitalBlue, modifier = Modifier.size(16.dp))
                            }
                        }
                    }
                    
                    Text(text = report.summary, style = MaterialTheme.typography.bodySmall, color = TextSecondary, lineHeight = 18.sp)
                    Divider(color = DividerColor)
                    Text(text = "🎯 Focus Areas: ${report.focusAreas.joinToString(", ")}", style = MaterialTheme.typography.bodySmall.copy(fontWeight = FontWeight.Medium), color = VitalGreen, lineHeight = 18.sp)
                    Text(text = "Last updated: ${SimpleDateFormat("dd MMM, yyyy", Locale.getDefault()).format(Date(report.lastUpdated))}", style = MaterialTheme.typography.labelSmall, color = SubtleGray)
                }
            } else {
                Column(horizontalAlignment = Alignment.CenterHorizontally, modifier = Modifier.fillMaxWidth().padding(vertical = 12.dp)) {
                    Text("No report available yet.", style = MaterialTheme.typography.bodySmall, color = SubtleGray)
                    Spacer(modifier = Modifier.height(12.dp))
                    Button(
                        onClick = { viewModel.refreshWellnessReport() },
                        enabled = !state.isLoadingReport,
                        shape = CardShape,
                        colors = ButtonDefaults.buttonColors(containerColor = VitalBlue)
                    ) {
                        if (state.isLoadingReport) {
                            CircularProgressIndicator(modifier = Modifier.size(18.dp), color = Color.White)
                        } else {
                            Text("Generate Report Now", style = MaterialTheme.typography.labelMedium)
                        }
                    }
                }
            }
        }

        Spacer(modifier = Modifier.height(24.dp))
    }
}

private fun prepareWeeklyChartData(historical: List<ActivityData>, todaySteps: Int): List<Float> {
    val sdf = SimpleDateFormat("yyyy-MM-dd", Locale.getDefault())
    val calendar = Calendar.getInstance()
    calendar.set(Calendar.DAY_OF_WEEK, Calendar.SUNDAY)
    if (calendar.time.after(Date())) {
        calendar.add(Calendar.DAY_OF_YEAR, -7)
    }
    calendar.set(Calendar.HOUR_OF_DAY, 0)
    calendar.set(Calendar.MINUTE, 0)
    calendar.set(Calendar.SECOND, 0)
    calendar.set(Calendar.MILLISECOND, 0)
    val todayStr = sdf.format(Date())
    
    return (0..6).map {
        val dateStr = sdf.format(calendar.time)
        val value = if (dateStr == todayStr) todaySteps.toFloat()
        else historical.find { it.date == dateStr }?.totalSteps?.toFloat() ?: 0f
        calendar.add(Calendar.DAY_OF_YEAR, 1)
        value
    }
}

private fun prepareMonthlyChartData(historical: List<ActivityData>, todaySteps: Int): List<Float> {
    val sdf = SimpleDateFormat("yyyy-MM-dd", Locale.getDefault())
    val calendar = Calendar.getInstance()
    calendar.set(Calendar.DAY_OF_MONTH, 1)
    calendar.set(Calendar.HOUR_OF_DAY, 0)
    calendar.set(Calendar.MINUTE, 0)
    calendar.set(Calendar.SECOND, 0)
    calendar.set(Calendar.MILLISECOND, 0)
    val maxDays = calendar.getActualMaximum(Calendar.DAY_OF_MONTH)
    val todayStr = sdf.format(Date())

    return (1..maxDays).map {
        val dateStr = sdf.format(calendar.time)
        val value = if (dateStr == todayStr) todaySteps.toFloat()
        else historical.find { it.date == dateStr }?.totalSteps?.toFloat() ?: 0f
        calendar.add(Calendar.DAY_OF_YEAR, 1)
        value
    }
}

private fun prepareWeeklyChartDataForCalories(historical: List<ActivityData>, todayCals: Int): List<Float> {
    val sdf = SimpleDateFormat("yyyy-MM-dd", Locale.getDefault())
    val calendar = Calendar.getInstance()
    calendar.set(Calendar.DAY_OF_WEEK, Calendar.SUNDAY)
    if (calendar.time.after(Date())) {
        calendar.add(Calendar.DAY_OF_YEAR, -7)
    }
    calendar.set(Calendar.HOUR_OF_DAY, 0)
    calendar.set(Calendar.MINUTE, 0)
    calendar.set(Calendar.SECOND, 0)
    calendar.set(Calendar.MILLISECOND, 0)
    val todayStr = sdf.format(Date())
    
    return (0..6).map {
        val dateStr = sdf.format(calendar.time)
        val value = if (dateStr == todayStr) todayCals.toFloat()
        else historical.find { it.date == dateStr }?.caloriesBurned?.toFloat() ?: 0f
        calendar.add(Calendar.DAY_OF_YEAR, 1)
        value
    }
}

private fun prepareMonthlyChartDataForCalories(historical: List<ActivityData>, todayCals: Int): List<Float> {
    val sdf = SimpleDateFormat("yyyy-MM-dd", Locale.getDefault())
    val calendar = Calendar.getInstance()
    calendar.set(Calendar.DAY_OF_MONTH, 1)
    calendar.set(Calendar.HOUR_OF_DAY, 0)
    calendar.set(Calendar.MINUTE, 0)
    calendar.set(Calendar.SECOND, 0)
    calendar.set(Calendar.MILLISECOND, 0)
    val maxDays = calendar.getActualMaximum(Calendar.DAY_OF_MONTH)
    val todayStr = sdf.format(Date())

    return (1..maxDays).map {
        val dateStr = sdf.format(calendar.time)
        val value = if (dateStr == todayStr) todayCals.toFloat()
        else historical.find { it.date == dateStr }?.caloriesBurned?.toFloat() ?: 0f
        calendar.add(Calendar.DAY_OF_YEAR, 1)
        value
    }
}

@Composable
private fun StatPill(label: String, value: String, color: Color) {
    Column {
        Text(text = label, style = MaterialTheme.typography.labelSmall, color = SubtleGray)
        Text(text = value, style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.Bold), color = color)
    }
}
