package com.deepholistics.deepvitals.presentation.profile

import android.widget.Toast
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.*
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.hilt.navigation.compose.hiltViewModel
import com.deepholistics.deepvitals.ui.theme.*

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun ProfileScreen(
    viewModel: ProfileViewModel = hiltViewModel(),
    onNavigateToSettings: () -> Unit = {},
    onNavigateToBiomarkers: () -> Unit = {},
    onNavigateToHydration: () -> Unit = {}
) {
    val state by viewModel.state.collectAsState()
    val user = state.user
    val context = LocalContext.current
    
    var isEditing by remember { mutableStateOf(false) }

    // Trigger analysis if biomarkers exist but goals are empty
    LaunchedEffect(state.healthGoals, state.isLoading, state.biomarkersExist) {
        if (!state.isLoading && state.healthGoals.isEmpty() && state.biomarkersExist) {
            viewModel.analyzeHealthGoalsFromBiomarkers()
        }
    }

    if (user == null && state.isLoading) {
        Box(modifier = Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
            CircularProgressIndicator(color = VitalGreen)
        }
        return
    }

    val displayUser = user ?: com.deepholistics.deepvitals.domain.model.User(name = "User", email = "")

    var showGoalEditDialog by remember { mutableStateOf<String?>(null) }
    var editGoalValue by remember { mutableStateOf("") }

    if (showGoalEditDialog != null) {
        AlertDialog(
            onDismissRequest = { showGoalEditDialog = null },
            containerColor = MaterialTheme.colorScheme.surface,
            title = { Text("Edit $showGoalEditDialog Target", color = MaterialTheme.colorScheme.onSurface) },
            text = {
                OutlinedTextField(
                    value = editGoalValue,
                    onValueChange = { editGoalValue = it },
                    label = { Text("New Target") },
                    keyboardOptions = androidx.compose.foundation.text.KeyboardOptions(keyboardType = androidx.compose.ui.text.input.KeyboardType.Number),
                    colors = OutlinedTextFieldDefaults.colors(
                        focusedTextColor = MaterialTheme.colorScheme.onSurface,
                        unfocusedTextColor = MaterialTheme.colorScheme.onSurface
                    )
                )
            },
            confirmButton = {
                TextButton(onClick = {
                    val value = editGoalValue.toFloatOrNull() ?: 0f
                    when (showGoalEditDialog) {
                        "Water" -> viewModel.updateWaterTarget(value.toInt())
                        "Steps" -> viewModel.updateStepsTarget(value.toInt())
                        "Sleep" -> viewModel.updateSleepTarget(value)
                        "Calories" -> viewModel.updateCalorieTarget(value.toInt())
                    }
                    showGoalEditDialog = null
                }) { Text("Save", color = VitalGreen) }
            },
            dismissButton = {
                TextButton(onClick = { showGoalEditDialog = null }) { Text("Cancel", color = SubtleGray) }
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
        // Header
        Row(
            modifier = Modifier.fillMaxWidth().padding(horizontal = 20.dp, vertical = 16.dp),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            Text(
                text = "Profile",
                style = MaterialTheme.typography.headlineLarge.copy(fontWeight = FontWeight.Bold),
                color = MaterialTheme.colorScheme.onBackground
            )
            IconButton(onClick = onNavigateToSettings) {
                Icon(Icons.Filled.Settings, "Settings", tint = MaterialTheme.colorScheme.onBackground)
            }
        }

        // Avatar + Info
        Box(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 20.dp)
                .clip(CardShape)
                .background(MaterialTheme.colorScheme.surface)
                .border(1.dp, GlassBorder, CardShape)
                .padding(24.dp)
        ) {
            Column(
                horizontalAlignment = Alignment.CenterHorizontally,
                modifier = Modifier.fillMaxWidth()
            ) {
                Box(
                    modifier = Modifier
                        .size(80.dp)
                        .clip(CircleShape)
                        .background(MaterialTheme.colorScheme.surfaceVariant),
                    contentAlignment = Alignment.Center
                ) {
                    Text(
                        text = displayUser.name.take(1).uppercase(),
                        style = MaterialTheme.typography.displaySmall.copy(fontWeight = FontWeight.Bold),
                        color = MaterialTheme.colorScheme.onSurface
                    )
                }
                Spacer(modifier = Modifier.height(12.dp))
                Text(displayUser.name, style = MaterialTheme.typography.headlineMedium.copy(fontWeight = FontWeight.Bold), color = MaterialTheme.colorScheme.onBackground)
                Text(displayUser.email, style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
            }
        }

        Spacer(modifier = Modifier.height(20.dp))

        // BMI Card + Editing
        Box(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 20.dp)
                .clip(CardShape)
                .background(MaterialTheme.colorScheme.surface)
                .border(1.dp, GlassBorder, CardShape)
                .padding(16.dp)
        ) {
            Column {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.Top
                ) {
                    Column(modifier = Modifier.weight(1f)) {
                        Text("BMI", style = MaterialTheme.typography.labelMedium, color = MaterialTheme.colorScheme.onSurfaceVariant)
                        Text(
                            text = "%.1f".format(displayUser.bmi),
                            style = MaterialTheme.typography.headlineLarge.copy(fontWeight = FontWeight.Bold),
                            color = MaterialTheme.colorScheme.onBackground
                        )
                        Text(displayUser.bmiCategory, style = MaterialTheme.typography.labelMedium.copy(fontWeight = FontWeight.SemiBold), color = VitalGreen)
                    }

                    if (!isEditing) {
                        Column(horizontalAlignment = Alignment.End) {
                            InfoRow("Height", "${displayUser.heightCm.toInt()} cm")
                            InfoRow("Weight", "${displayUser.weightKg.toInt()} kg")
                            InfoRow("Gender", displayUser.gender)
                            Spacer(modifier = Modifier.height(8.dp))
                            Button(
                                onClick = { 
                                    isEditing = true
                                    viewModel.toggleEditing(true) 
                                },
                                shape = SmallCardShape,
                                contentPadding = PaddingValues(horizontal = 12.dp, vertical = 4.dp),
                                colors = ButtonDefaults.buttonColors(containerColor = VitalGreenSoft, contentColor = VitalGreen)
                            ) {
                                Text("Edit", style = MaterialTheme.typography.labelSmall)
                            }
                        }
                    } else {
                        Column(horizontalAlignment = Alignment.End, verticalArrangement = Arrangement.spacedBy(8.dp)) {
                            OutlinedTextField(
                                value = state.editName,
                                onValueChange = { viewModel.onNameChange(it) },
                                label = { Text("Name", style = MaterialTheme.typography.labelSmall) },
                                modifier = Modifier.width(200.dp),
                                textStyle = MaterialTheme.typography.bodySmall,
                                singleLine = true
                            )
                            OutlinedTextField(
                                value = state.editHeight,
                                onValueChange = { viewModel.onHeightChange(it) },
                                label = { Text("Height (cm)", style = MaterialTheme.typography.labelSmall) },
                                modifier = Modifier.width(140.dp),
                                textStyle = MaterialTheme.typography.bodySmall,
                                keyboardOptions = androidx.compose.foundation.text.KeyboardOptions(keyboardType = androidx.compose.ui.text.input.KeyboardType.Number)
                            )
                            OutlinedTextField(
                                value = state.editWeight,
                                onValueChange = { viewModel.onWeightChange(it) },
                                label = { Text("Weight (kg)", style = MaterialTheme.typography.labelSmall) },
                                modifier = Modifier.width(140.dp),
                                textStyle = MaterialTheme.typography.bodySmall,
                                keyboardOptions = androidx.compose.foundation.text.KeyboardOptions(keyboardType = androidx.compose.ui.text.input.KeyboardType.Number)
                            )
                            
                            Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(4.dp)) {
                                listOf("Male", "Female", "Other").forEach { g ->
                                    FilterChip(
                                        selected = state.editGender == g,
                                        onClick = { viewModel.onGenderChange(g) },
                                        label = { Text(g, fontSize = 10.sp) }
                                    )
                                }
                            }

                            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                                TextButton(onClick = { 
                                    isEditing = false
                                    viewModel.toggleEditing(false) 
                                }) {
                                    Text("Cancel", color = SubtleGray, style = MaterialTheme.typography.labelSmall)
                                }
                                Button(
                                    onClick = { 
                                        viewModel.saveProfile() 
                                        isEditing = false
                                        Toast.makeText(context, "Profile updated successfully", Toast.LENGTH_SHORT).show()
                                    },
                                    shape = SmallCardShape,
                                    colors = ButtonDefaults.buttonColors(containerColor = VitalGreen)
                                ) {
                                    Text("Save", style = MaterialTheme.typography.labelSmall)
                                }
                            }
                        }
                    }
                }
            }
        }

        Spacer(modifier = Modifier.height(20.dp))

        // Health Goals
        Text(
            text = "Health Goals",
            style = MaterialTheme.typography.titleLarge.copy(fontWeight = FontWeight.Bold),
            color = MaterialTheme.colorScheme.onBackground,
            modifier = Modifier.padding(horizontal = 20.dp, vertical = 8.dp)
        )

        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 20.dp)
                .clip(CardShape)
                .background(MaterialTheme.colorScheme.surface)
                .border(1.dp, GlassBorder, CardShape)
                .padding(vertical = 8.dp)
        ) {
            if (state.healthGoals.isEmpty()) {
                Column(
                    modifier = Modifier.fillMaxWidth().padding(16.dp),
                    horizontalAlignment = Alignment.CenterHorizontally
                ) {
                    Icon(Icons.Default.Info, null, tint = VitalBlue, modifier = Modifier.size(32.dp))
                    Spacer(modifier = Modifier.height(8.dp))
                    Text(
                        text = "Upload your health report in Biomarkers to get personalized health goals",
                        style = MaterialTheme.typography.bodyMedium,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                        textAlign = TextAlign.Center
                    )
                    Spacer(modifier = Modifier.height(12.dp))
                    Button(
                        onClick = onNavigateToBiomarkers,
                        colors = ButtonDefaults.buttonColors(containerColor = VitalBlue),
                        shape = SmallCardShape
                    ) {
                        Text("Go to Biomarkers", style = MaterialTheme.typography.labelSmall)
                    }
                }
            } else {
                GoalItem("Daily Water", "${state.waterTarget} ml", Icons.Default.WaterDrop) {
                    editGoalValue = state.waterTarget.toString()
                    showGoalEditDialog = "Water"
                }
                GoalItem("Daily Steps", "${state.stepsTarget}", Icons.Default.DirectionsWalk) {
                    editGoalValue = state.stepsTarget.toString()
                    showGoalEditDialog = "Steps"
                }
                GoalItem("Sleep Duration", "${state.sleepTarget} hours", Icons.Default.Bedtime) {
                    editGoalValue = state.sleepTarget.toString()
                    showGoalEditDialog = "Sleep"
                }
                GoalItem("Calorie Target", "${state.calorieTarget} kcal", Icons.Default.LocalFireDepartment) {
                    editGoalValue = state.calorieTarget.toString()
                    showGoalEditDialog = "Calories"
                }
                
                Divider(color = MaterialTheme.colorScheme.outlineVariant, modifier = Modifier.padding(horizontal = 16.dp, vertical = 8.dp))
                
                state.healthGoals.forEach { goal ->
                    Column(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(horizontal = 16.dp, vertical = 8.dp),
                        verticalArrangement = Arrangement.spacedBy(4.dp)
                    ) {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(12.dp)
                        ) {
                            Icon(Icons.Filled.CheckCircle, contentDescription = null, tint = VitalGreen, modifier = Modifier.size(20.dp))
                            Text(goal, style = MaterialTheme.typography.bodyMedium.copy(fontWeight = FontWeight.Bold), color = MaterialTheme.colorScheme.onBackground)
                        }
                    }
                }
            }
        }

        Spacer(modifier = Modifier.height(20.dp))

        // Quick Links
        Text(
            text = "Quick Access",
            style = MaterialTheme.typography.titleLarge.copy(fontWeight = FontWeight.Bold),
            color = MaterialTheme.colorScheme.onBackground,
            modifier = Modifier.padding(horizontal = 20.dp, vertical = 8.dp)
        )

        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 20.dp)
                .clip(CardShape)
                .background(MaterialTheme.colorScheme.surface)
                .border(1.dp, GlassBorder, CardShape)
        ) {
            ProfileMenuItem("Biomarker Insights", Icons.Filled.Science, onClick = onNavigateToBiomarkers)
            Divider(color = MaterialTheme.colorScheme.outlineVariant, modifier = Modifier.padding(horizontal = 16.dp))
            ProfileMenuItem("Hydration Tracker", Icons.Filled.WaterDrop, onClick = onNavigateToHydration)
            Divider(color = MaterialTheme.colorScheme.outlineVariant, modifier = Modifier.padding(horizontal = 16.dp))
            ProfileMenuItem("Settings", Icons.Filled.Settings, onClick = onNavigateToSettings)
        }

        Spacer(modifier = Modifier.height(24.dp))
    }

    // AI Goals Suggestion Dialog
    if (state.suggestedGoals != null) {
        val goals = state.suggestedGoals!!
        AlertDialog(
            onDismissRequest = { viewModel.clearSuggestedGoals() },
            containerColor = MaterialTheme.colorScheme.surface,
            title = { Text("AI Health Goals Suggestion", color = MaterialTheme.colorScheme.onSurface, fontWeight = FontWeight.Bold) },
            text = {
                Column(verticalArrangement = Arrangement.spacedBy(16.dp), modifier = Modifier.verticalScroll(rememberScrollState())) {
                    SuggestedGoalItem("\ud83d\udca7 Water Target", "${goals.waterTargetMl}ml/day", goals.explanations.water)
                    SuggestedGoalItem("\ud83d\udeb6 Steps Target", "${goals.stepsTarget} steps/day", goals.explanations.steps)
                    SuggestedGoalItem("\ud83d\ude34 Sleep Target", "${goals.sleepTargetHours} hours", goals.explanations.sleep)
                    SuggestedGoalItem("\ud83d\udd25 Calorie Target", "${goals.calorieTarget} kcal", goals.explanations.calories)
                    
                    Column {
                        Text("\ud83c\udfaf Health Goals:", style = MaterialTheme.typography.titleSmall, color = VitalGreen, fontWeight = FontWeight.Bold)
                        Text(goals.healthGoals.joinToString(", "), style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurface)
                        Text(goals.explanations.goals, style = MaterialTheme.typography.labelSmall, color = SubtleGray, modifier = Modifier.padding(top = 4.dp))
                    }
                }
            },
            confirmButton = {
                Button(onClick = { viewModel.acceptGoals() }, colors = ButtonDefaults.buttonColors(containerColor = VitalGreen)) {
                    Text("Accept All", color = Color.White)
                }
            },
            dismissButton = {
                TextButton(onClick = { viewModel.clearSuggestedGoals() }) {
                    Text("Modify Manually", color = VitalBlue)
                }
            }
        )
    }
}

@Composable
private fun SuggestedGoalItem(label: String, value: String, explanation: String) {
    Column {
        Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
            Text(label, style = MaterialTheme.typography.titleSmall, fontWeight = FontWeight.Bold, color = MaterialTheme.colorScheme.onSurface)
            Text(value, style = MaterialTheme.typography.titleSmall, fontWeight = FontWeight.Bold, color = VitalBlue)
        }
        Text(explanation, style = MaterialTheme.typography.labelSmall, color = SubtleGray, modifier = Modifier.padding(top = 2.dp))
    }
}

@Composable
private fun InfoRow(label: String, value: String) {
    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
        Text(label, style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
        Text(value, style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.SemiBold), color = MaterialTheme.colorScheme.onBackground)
    }
}

@Composable
private fun GoalItem(label: String, value: String, icon: ImageVector, onEdit: () -> Unit) {
    Row(
        modifier = Modifier.fillMaxWidth().padding(horizontal = 16.dp, vertical = 8.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.SpaceBetween
    ) {
        Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(12.dp)) {
            Icon(icon, null, tint = VitalBlue, modifier = Modifier.size(20.dp))
            Column {
                Text(label, style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                Text(value, style = MaterialTheme.typography.bodyMedium.copy(fontWeight = FontWeight.Bold), color = MaterialTheme.colorScheme.onBackground)
            }
        }
        IconButton(onClick = onEdit) {
            Icon(Icons.Default.Edit, "Edit goal", tint = SubtleGray, modifier = Modifier.size(16.dp))
        }
    }
}

@Composable
private fun ProfileMenuItem(
    title: String,
    icon: ImageVector,
    onClick: () -> Unit = {}
) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .clickable { onClick() }
            .padding(horizontal = 16.dp, vertical = 14.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        Icon(icon, contentDescription = null, tint = MaterialTheme.colorScheme.onSurfaceVariant, modifier = Modifier.size(20.dp))
        Text(title, style = MaterialTheme.typography.bodyMedium, color = MaterialTheme.colorScheme.onBackground, modifier = Modifier.weight(1f))
        Icon(Icons.Filled.ChevronRight, contentDescription = null, tint = MaterialTheme.colorScheme.onSurfaceVariant, modifier = Modifier.size(20.dp))
    }
}
