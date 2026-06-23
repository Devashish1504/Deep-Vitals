package com.deepholistics.deepvitals.presentation.biomarker

import android.widget.Toast
import android.os.Handler
import android.os.Looper
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.*
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.hilt.navigation.compose.hiltViewModel
import com.deepholistics.deepvitals.domain.model.BiomarkerData
import com.deepholistics.deepvitals.domain.model.BiomarkerStatus
import com.deepholistics.deepvitals.domain.model.BiomarkerTestType
import com.deepholistics.deepvitals.presentation.components.SectionHeader
import com.deepholistics.deepvitals.ui.theme.*
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.foundation.lazy.items
import java.io.ByteArrayOutputStream

@Composable
fun BiomarkerScreen(
    viewModel: BiomarkerViewModel = hiltViewModel(),
    onNavigateToProfile: () -> Unit = {}
) {
    val state by viewModel.state.collectAsState()
    val context = LocalContext.current
    
    // Local state for dialog visibility to prevent direct state-change crashes
    var showDialog by remember { mutableStateOf(false) }

    // Sync showDialog with analyzedBiomarkers
    LaunchedEffect(state.analyzedBiomarkers) {
        if (state.analyzedBiomarkers != null) {
            showDialog = true
        }
    }

    // Observe feedback events
    LaunchedEffect(Unit) {
        viewModel.navEvents.collect { event ->
            when (event) {
                is BiomarkerNavEvent.ShowToast -> {
                    Toast.makeText(context, event.message, Toast.LENGTH_SHORT).show()
                    if (event.message == "Saved Successfully") {
                        Handler(Looper.getMainLooper()).postDelayed({
                            showDialog = false
                            // Do not call clearAnalyzedBiomarkers here to avoid race conditions
                            // Logic for health goal analysis will be triggered in ProfileViewModel or on screen entry
                        }, 1000)
                    }
                }
            }
        }
    }

    val galleryLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.GetContent()
    ) { uri ->
        uri?.let {
            val inputStream = context.contentResolver.openInputStream(it)
            val bytes = inputStream?.readBytes()
            val base64 = android.util.Base64.encodeToString(bytes, android.util.Base64.NO_WRAP)
            viewModel.analyzeBiomarkerReport(base64)
        }
    }

    val pdfLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.GetContent()
    ) { uri ->
        uri?.let {
            viewModel.analyzeBiomarkerPdf(it)
        }
    }

    val cameraLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.TakePicturePreview()
    ) { bitmap ->
        bitmap?.let {
            val outputStream = ByteArrayOutputStream()
            it.compress(android.graphics.Bitmap.CompressFormat.JPEG, 90, outputStream)
            val base64 = android.util.Base64.encodeToString(outputStream.toByteArray(), android.util.Base64.NO_WRAP)
            viewModel.analyzeBiomarkerReport(base64)
        }
    }

    // States for filtering categories
    var selectedType by remember { mutableStateOf(com.deepholistics.deepvitals.domain.model.BiomarkerTestType.BLOOD) }
    var showFilterMenu by remember { mutableStateOf(false) }

    LazyColumn(
        modifier = Modifier
            .fillMaxSize()
            .background(MaterialTheme.colorScheme.background)
            .statusBarsPadding()
            // Removed bottom padding for fullscreen visibility
    ) {
        item {
            Row(
                modifier = Modifier.fillMaxWidth().padding(horizontal = 20.dp, vertical = 16.dp),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text(
                    text = "Biomarkers",
                    style = MaterialTheme.typography.headlineLarge.copy(fontWeight = FontWeight.Bold),
                    color = MaterialTheme.colorScheme.onBackground
                )
                Row(horizontalArrangement = Arrangement.spacedBy(4.dp), verticalAlignment = Alignment.CenterVertically) {
                    Box {
                        IconButton(onClick = { showFilterMenu = true }) {
                            Icon(
                                Icons.Filled.FilterList,
                                "Filter",
                                tint = if (state.selectedFilter != null) VitalBlue else MaterialTheme.colorScheme.onBackground
                            )
                        }
                        DropdownMenu(
                            expanded = showFilterMenu,
                            onDismissRequest = { showFilterMenu = false },
                            modifier = Modifier.background(MaterialTheme.colorScheme.surface)
                        ) {
                            DropdownMenuItem(
                                text = { Text("All Markers", color = MaterialTheme.colorScheme.onSurface) },
                                onClick = { viewModel.setFilter(null); showFilterMenu = false }
                            )
                            com.deepholistics.deepvitals.domain.model.BiomarkerStatus.entries.forEach { status ->
                                DropdownMenuItem(
                                    text = { Text(status.displayName, color = MaterialTheme.colorScheme.onSurface) },
                                    onClick = { viewModel.setFilter(status); showFilterMenu = false }
                                )
                            }
                        }
                    }
                    IconButton(onClick = { cameraLauncher.launch(null) }) {
                        Icon(Icons.Filled.CameraAlt, "Camera", tint = VitalBlue)
                    }
                    IconButton(onClick = { galleryLauncher.launch("image/*") }) {
                        Icon(Icons.Filled.PhotoLibrary, "Gallery", tint = VitalBlue)
                    }
                    IconButton(onClick = { pdfLauncher.launch("application/pdf") }) {
                        Icon(Icons.Filled.UploadFile, "Document", tint = VitalGreen)
                    }
                }
            }
        }

        // Top Classification Tabs
        item {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 20.dp, vertical = 8.dp)
                    .clip(RoundedCornerShape(12.dp))
                    .background(MaterialTheme.colorScheme.surface)
                    .padding(4.dp),
                horizontalArrangement = Arrangement.spacedBy(4.dp)
            ) {
                com.deepholistics.deepvitals.domain.model.BiomarkerTestType.entries.forEach { type ->
                    val isSelected = selectedType == type
                    Box(
                        modifier = Modifier
                            .weight(1f)
                            .clip(RoundedCornerShape(8.dp))
                            .background(if (isSelected) MaterialTheme.colorScheme.surfaceVariant else androidx.compose.ui.graphics.Color.Transparent)
                            .border(
                                width = if (isSelected) 1.dp else 0.dp,
                                color = if (isSelected) GlassBorder else androidx.compose.ui.graphics.Color.Transparent,
                                shape = RoundedCornerShape(8.dp)
                            )
                            .clickable { selectedType = type }
                            .padding(vertical = 10.dp),
                        contentAlignment = Alignment.Center
                    ) {
                        Text(
                            text = type.displayName.split(" ")[0], // Shows "Blood", "Gene", "Gut"
                            style = MaterialTheme.typography.labelLarge.copy(
                                fontWeight = if (isSelected) FontWeight.Bold else FontWeight.Medium,
                                fontSize = 14.sp
                            ),
                            color = if (isSelected) MaterialTheme.colorScheme.onSurface else SubtleGray
                        )
                    }
                }
            }
            Spacer(modifier = Modifier.height(16.dp))
        }

        if (state.isAnalyzing) {
            item {
                LinearProgressIndicator(
                    modifier = Modifier.fillMaxWidth().padding(horizontal = 20.dp),
                    color = VitalBlue
                )
                Text(
                    text = state.analyzingProgress ?: "Analyzing report...",
                    modifier = Modifier.padding(horizontal = 20.dp, vertical = 8.dp),
                    style = MaterialTheme.typography.labelSmall,
                    color = SubtleGray
                )
            }
        }

        if (state.error != null) {
            item {
                Box(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(20.dp)
                        .clip(RoundedCornerShape(8.dp))
                        .background(VitalRedSoft)
                        .padding(16.dp)
                ) {
                    Column {
                        Text(text = "Something went wrong", color = VitalRed, style = MaterialTheme.typography.titleSmall, fontWeight = FontWeight.Bold)
                        Text(text = state.error!!, color = VitalRed, style = MaterialTheme.typography.bodySmall)
                        TextButton(onClick = { viewModel.clearAnalyzedBiomarkers() }, modifier = Modifier.align(Alignment.End)) {
                            Text("Dismiss", color = VitalRed)
                        }
                    }
                }
            }
        }

        // Display markers for selected type AND filter
        val filteredMarkers = state.biomarkers
            .filter { it.testType == selectedType }
            .filter { if (state.selectedFilter != null) it.status == state.selectedFilter else true }

        if (filteredMarkers.isNotEmpty()) {
            itemsIndexed(filteredMarkers, key = { _, it -> "${selectedType.name}_${it.name}" }) { index, biomarker ->
                BiomarkerCard(
                    biomarker = biomarker,
                    displayIndex = index + 1
                )
                Spacer(modifier = Modifier.height(12.dp))
            }
        } else {
            item {
                Box(
                    modifier = Modifier.fillMaxWidth().padding(40.dp),
                    contentAlignment = Alignment.Center
                ) {
                    Text(
                        text = if (state.selectedFilter != null) "No markers with status ${state.selectedFilter!!.displayName}." else "No ${selectedType.displayName} data found.",
                        color = SubtleGray,
                        style = MaterialTheme.typography.bodyMedium
                    )
                }
            }
        }

        item { Spacer(modifier = Modifier.height(24.dp)) }
    }

    // Confirmation Dialog for analyzed markers
    if (showDialog && state.analyzedBiomarkers != null) {
        AlertDialog(
            onDismissRequest = { 
                // Do nothing to prevent closure by touching outside or back button
            },
            containerColor = MaterialTheme.colorScheme.surface,
            title = { Text("Confirm Lab Report Data", color = MaterialTheme.colorScheme.onSurface) },
            text = {
                LazyColumn(modifier = Modifier.heightIn(max = 400.dp)) {
                    items(state.analyzedBiomarkers!!) { marker ->
                        BiomarkerCard(biomarker = marker)
                        Spacer(modifier = Modifier.height(8.dp))
                    }
                }
            },
            confirmButton = {
                Button(
                    onClick = { viewModel.saveAnalyzedBiomarkers() },
                    colors = ButtonDefaults.buttonColors(containerColor = VitalBlue),
                    enabled = !state.isSaving
                ) {
                    if (state.isSaving) {
                        CircularProgressIndicator(modifier = Modifier.size(20.dp), strokeWidth = 2.dp, color = PureWhite)
                        Spacer(modifier = Modifier.width(8.dp))
                        Text("Saving...")
                    } else {
                        Text("Save to Profile")
                    }
                }
            },
            dismissButton = {
                TextButton(onClick = { 
                    showDialog = false
                    viewModel.clearAnalyzedBiomarkers() 
                }) {
                    Text("Cancel", color = SubtleGray)
                }
            }
        )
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
                TextButton(onClick = { 
                    viewModel.clearSuggestedGoals()
                    onNavigateToProfile()
                }) {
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
private fun BiomarkerCard(
    biomarker: BiomarkerData,
    displayIndex: Int? = null
) {
    val statusColor = when (biomarker.status) {
        BiomarkerStatus.NORMAL -> VitalGreen
        BiomarkerStatus.LOW -> VitalOrange
        BiomarkerStatus.HIGH -> VitalRed
    }
    val statusBg = when (biomarker.status) {
        BiomarkerStatus.NORMAL -> VitalGreenSoft
        BiomarkerStatus.LOW -> VitalOrangeSoft
        BiomarkerStatus.HIGH -> VitalRedSoft
    }

    Box(
        modifier = Modifier
            .fillMaxWidth()
            .padding(horizontal = 20.dp)
            .clip(CardShape)
            .background(MaterialTheme.colorScheme.surface)
            .border(1.dp, GlassBorder, CardShape)
            .padding(16.dp)
    ) {
        Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Column(modifier = Modifier.weight(1f)) {
                    Text(
                        text = if (displayIndex != null) "$displayIndex. ${biomarker.name}" else biomarker.name,
                        style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.SemiBold),
                        color = MaterialTheme.colorScheme.onSurface,
                        maxLines = 2,
                        overflow = androidx.compose.ui.text.style.TextOverflow.Ellipsis
                    )
                    Text(
                        text = biomarker.category,
                        style = MaterialTheme.typography.labelSmall,
                        color = SubtleGray
                    )
                }
                Spacer(modifier = Modifier.width(8.dp))
                // Status badge
                Box(
                    modifier = Modifier
                        .clip(ChipShape)
                        .background(statusBg)
                        .padding(horizontal = 12.dp, vertical = 4.dp)
                ) {
                    Text(
                        text = biomarker.status.displayName,
                        style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.Bold),
                        color = statusColor,
                        softWrap = false
                    )
                }
            }

            // Value
            Row(
                verticalAlignment = Alignment.Bottom,
                horizontalArrangement = Arrangement.spacedBy(4.dp)
            ) {
                Text(
                    text = if (biomarker.value % 1 == 0f) "${biomarker.value.toInt()}" else "%.1f".format(biomarker.value),
                    style = MaterialTheme.typography.headlineMedium.copy(fontWeight = FontWeight.Bold),
                    color = statusColor
                )
                Text(
                    text = biomarker.unit,
                    style = MaterialTheme.typography.bodySmall,
                    color = SubtleGray,
                    modifier = Modifier.padding(bottom = 4.dp)
                )
                Spacer(modifier = Modifier.weight(1f))
                Text(
                    text = "Range: ${biomarker.normalMin.toInt()}-${biomarker.normalMax.toInt()}",
                    style = MaterialTheme.typography.labelSmall,
                    color = SubtleGray,
                    modifier = Modifier.padding(bottom = 4.dp)
                )
            }

            // Progress bar showing where value falls in range
            val totalRange = biomarker.normalMax - biomarker.normalMin
            val valuePosition = ((biomarker.value - biomarker.normalMin) / (totalRange * 1.5f)).coerceIn(0f, 1f)
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .height(4.dp)
                    .clip(SmallCardShape)
                    .background(DividerColor)
            ) {
                Box(
                    modifier = Modifier
                        .fillMaxHeight()
                        .fillMaxWidth(valuePosition)
                        .clip(SmallCardShape)
                        .background(statusColor)
                )
            }

            // Recommendation
            if (biomarker.recommendation.isNotEmpty()) {
                Text(
                    text = "💡 ${biomarker.recommendation}",
                    style = MaterialTheme.typography.bodySmall,
                    color = TextSecondary,
                    lineHeight = 18.sp
                )
            }
        }
    }
}
