package com.deepholistics.deepvitals.presentation.nutrition

import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.foundation.lazy.items
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.clickable
import kotlinx.coroutines.delay
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.rememberScrollState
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
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.hilt.navigation.compose.hiltViewModel
import com.deepholistics.deepvitals.domain.model.MealType
import com.deepholistics.deepvitals.presentation.components.*
import com.deepholistics.deepvitals.ui.theme.*

@Composable
fun NutritionScreen(
    viewModel: NutritionViewModel = hiltViewModel()
) {
    val state by viewModel.state.collectAsState()
    var selectedMealType by remember { mutableStateOf(MealType.BREAKFAST) }

    LazyColumn(
        modifier = Modifier
            .fillMaxSize()
            .background(MaterialTheme.colorScheme.background)
            .statusBarsPadding()
    ) {
        // Header
        item {
            Row(
                modifier = Modifier.fillMaxWidth().padding(horizontal = 20.dp, vertical = 16.dp),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text(
                    text = "Nutrition",
                    style = MaterialTheme.typography.headlineLarge.copy(fontWeight = FontWeight.Bold),
                    color = MaterialTheme.colorScheme.onBackground
                )
                IconButton(onClick = { viewModel.onShowAddDialog(true) }) {
                    Icon(Icons.Filled.Add, "Add meal", tint = MaterialTheme.colorScheme.onBackground)
                }
            }
        }

        // Calorie Overview
        item {
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 20.dp)
                    .clip(CardShape)
                    .background(MaterialTheme.colorScheme.surface)
                    .border(1.dp, GlassBorder, CardShape)
                    .padding(24.dp)
            ) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceEvenly,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    AnimatedProgressRing(
                        progress = state.totalCalories.toFloat() / state.calorieGoal,
                        size = 120.dp,
                        strokeWidth = 10.dp,
                        centerValue = "${state.totalCalories}",
                        centerUnit = "of ${state.calorieGoal} kcal",
                        gradientColors = listOf(VitalOrange, VitalPink)
                    )

                    Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
                        MacroRow("Protein", state.totalProtein, state.proteinGoal, VitalGreen)
                        MacroRow("Carbs", state.totalCarbs, state.carbsGoal, VitalBlue)
                        MacroRow("Fats", state.totalFats, state.fatsGoal, VitalOrange)
                        
                        Spacer(modifier = Modifier.height(4.dp))
                        
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            Text("\ud83d\udd25", fontSize = 14.sp)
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

        // Meals
        MealType.entries.forEach { mealType ->
            val mealsOfType = state.entriesByMealType[mealType] ?: emptyList()
            if (mealsOfType.isNotEmpty()) {
                item(key = "header_${mealType.name}") {
                    SectionHeader(title = mealType.displayName)
                }

                item(key = "container_${mealType.name}") {
                    Column(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(horizontal = 20.dp)
                            .clip(CardShape)
                            .background(MaterialTheme.colorScheme.surface)
                            .border(1.dp, GlassBorder, CardShape)
                    ) {
                        mealsOfType.forEachIndexed { index, entry ->
                            Row(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .clickable { viewModel.selectEntry(entry) }
                                    .padding(horizontal = 16.dp, vertical = 12.dp),
                                horizontalArrangement = Arrangement.SpaceBetween,
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Column(modifier = Modifier.weight(1f)) {
                                    Text(
                                        text = entry.foodName,
                                        style = MaterialTheme.typography.bodyMedium.copy(fontWeight = FontWeight.Medium),
                                        color = MaterialTheme.colorScheme.onBackground
                                    )
                                    Text(
                                        text = "P: ${entry.proteinG.toInt()}g \u2022 C: ${entry.carbsG.toInt()}g \u2022 F: ${entry.fatsG.toInt()}g",
                                        style = MaterialTheme.typography.labelSmall,
                                        color = SubtleGray
                                    )
                                }
                                Text(
                                    text = "${entry.calories} kcal",
                                    style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.SemiBold),
                                    color = VitalOrange
                                )
                            }
                            if (index < mealsOfType.lastIndex) {
                                Divider(color = DividerColor, modifier = Modifier.padding(horizontal = 16.dp))
                            }
                        }
                    }
                }

                item { Spacer(modifier = Modifier.height(16.dp)) }
            }
        }

        // Add meal buttons
        item {
            SectionHeader(title = "Quick Add")
        }
        item {
            Row(
                modifier = Modifier.fillMaxWidth().padding(horizontal = 20.dp),
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                MealType.entries.forEach { type ->
                    OutlinedButton(
                        onClick = {
                            selectedMealType = type
                            viewModel.onShowAddDialog(true)
                        },
                        modifier = Modifier.weight(1f),
                        shape = SmallCardShape,
                        colors = ButtonDefaults.outlinedButtonColors(contentColor = MaterialTheme.colorScheme.onBackground),
                        border = androidx.compose.foundation.BorderStroke(1.dp, DividerColor),
                        contentPadding = PaddingValues(horizontal = 4.dp, vertical = 8.dp)
                    ) {
                        Text(text = type.displayName, style = MaterialTheme.typography.labelSmall)
                    }
                }
            }
        }

        item { Spacer(modifier = Modifier.height(24.dp)) }
    }

    // Add/Edit Food Dialog Logic
    if (state.selectedEntry != null) {
        val entry = state.selectedEntry!!
        AddFoodDialog(
            title = "Edit Food Entry",
            mealType = entry.mealType,
            initialName = entry.foodName,
            initialCalories = entry.calories.toString(),
            initialProtein = "%.1f".format(entry.proteinG),
            initialCarbs = "%.1f".format(entry.carbsG),
            initialFats = "%.1f".format(entry.fatsG),
            isAnalyzing = state.isAnalyzing,
            onDismiss = { viewModel.selectEntry(null) },
            onAdd = { name, type, cal, p, c, f ->
                viewModel.updateEntry(entry.id, name, type, cal, p, c, f)
            },
            onDelete = {
                viewModel.deleteEntry(entry)
            },
            onAnalyzeImage = { base64 -> viewModel.analyzeFoodImage(base64) },
            onRecalculate = { name, qty -> viewModel.recalculateNutrients(name, qty) },
            analyzedEntry = state.analyzedEntry,
            isHomemade = state.isHomemade,
            onUpdateQuantity = { viewModel.updateAnalyzedQuantity(it) },
            onUpdateName = { viewModel.updateAnalyzedName(it) },
            onToggleHomemade = { viewModel.toggleHomemade(it) }
        )
    } else if (state.analyzedEntry != null && state.analyzedEntry!!.id == 0L) {
        AddFoodDialog(
            title = "Confirm AI Detection",
            mealType = selectedMealType,
            initialName = state.analyzedEntry?.foodName ?: "",
            initialCalories = state.analyzedEntry?.calories?.toString() ?: "",
            initialProtein = "%.1f".format(state.analyzedEntry?.proteinG ?: 0f),
            initialCarbs = "%.1f".format(state.analyzedEntry?.carbsG ?: 0f),
            initialFats = "%.1f".format(state.analyzedEntry?.fatsG ?: 0f),
            isAnalyzing = state.isAnalyzing,
            onDismiss = { viewModel.clearAnalyzedEntry() },
            onAdd = { _, type, _, _, _, _ ->
                viewModel.saveAnalyzedEntry(type)
            },
            onAnalyzeImage = { base64 -> viewModel.analyzeFoodImage(base64) },
            onRecalculate = { name, qty -> viewModel.recalculateNutrients(name, qty) },
            analyzedEntry = state.analyzedEntry,
            isHomemade = state.isHomemade,
            onUpdateQuantity = { viewModel.updateAnalyzedQuantity(it) },
            onUpdateName = { viewModel.updateAnalyzedName(it) },
            onToggleHomemade = { viewModel.toggleHomemade(it) }
        )
    } else if (state.showAddDialog) {
        AddFoodDialog(
            title = "Add Food Entry",
            mealType = selectedMealType,
            initialName = "",
            initialCalories = "",
            initialProtein = "",
            initialCarbs = "",
            initialFats = "",
            isAnalyzing = state.isAnalyzing,
            onDismiss = { viewModel.onShowAddDialog(false) },
            onAdd = { name, type, cal, p, c, f ->
                viewModel.addEntry(name, type, cal, p, c, f)
            },
            onAnalyzeImage = { base64 -> viewModel.analyzeFoodImage(base64) },
            onRecalculate = { name, qty -> viewModel.recalculateNutrients(name, qty) },
            analyzedEntry = state.analyzedEntry,
            isHomemade = state.isHomemade,
            onUpdateQuantity = { viewModel.updateAnalyzedQuantity(it) },
            onUpdateName = { viewModel.updateAnalyzedName(it) },
            onToggleHomemade = { viewModel.toggleHomemade(it) }
        )
    }
}

@Composable
private fun MacroRow(label: String, current: Float, goal: Float, color: androidx.compose.ui.graphics.Color) {
    Column {
        Row(
            horizontalArrangement = Arrangement.SpaceBetween,
            modifier = Modifier.width(120.dp)
        ) {
            Text(text = label, style = MaterialTheme.typography.labelSmall, color = SubtleGray)
            Text(
                text = "${current.toInt()}/${goal.toInt()}g",
                style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.SemiBold),
                color = color
            )
        }
        Spacer(modifier = Modifier.height(4.dp))
        Box(
            modifier = Modifier
                .width(120.dp)
                .height(4.dp)
                .clip(SmallCardShape)
                .background(DividerColor)
        ) {
            Box(
                modifier = Modifier
                    .fillMaxHeight()
                    .fillMaxWidth((current / goal).coerceIn(0f, 1f))
                    .clip(SmallCardShape)
                    .background(color)
            )
        }
    }
}

@Composable
private fun AddFoodDialog(
    title: String,
    mealType: MealType,
    initialName: String = "",
    initialCalories: String = "",
    initialProtein: String = "",
    initialCarbs: String = "",
    initialFats: String = "",
    isAnalyzing: Boolean = false,
    onDismiss: () -> Unit,
    onAdd: (String, MealType, Int, Float, Float, Float) -> Unit,
    onDelete: (() -> Unit)? = null,
    onAnalyzeImage: (String) -> Unit,
    onRecalculate: (String, Float) -> Unit,
    analyzedEntry: com.deepholistics.deepvitals.domain.model.NutritionEntry? = null,
    isHomemade: Boolean = true,
    onUpdateQuantity: ((Float) -> Unit)? = null,
    onUpdateName: ((String) -> Unit)? = null,
    onToggleHomemade: ((Boolean) -> Unit)? = null
) {
    var foodName by remember(initialName) { mutableStateOf(initialName) }
    var calories by remember(initialCalories) { mutableStateOf(initialCalories) }
    var protein by remember(initialProtein) { mutableStateOf(initialProtein) }
    var carbs by remember(initialCarbs) { mutableStateOf(initialCarbs) }
    var fats by remember(initialFats) { mutableStateOf(initialFats) }
    var quantityGrams by remember { mutableStateOf(analyzedEntry?.estimatedGrams ?: 100f) }
    var selectedType by remember(mealType) { mutableStateOf(mealType) }
    var showTypeMenu by remember { mutableStateOf(false) }

    // Update fields when analyzedEntry changes from AI
    LaunchedEffect(analyzedEntry) {
        analyzedEntry?.let {
            foodName = it.foodName
            calories = it.calories.toString()
            protein = "%.1f".format(it.proteinG)
            carbs = "%.1f".format(it.carbsG)
            fats = "%.1f".format(it.fatsG)
            quantityGrams = it.estimatedGrams
        }
    }

    val context = androidx.compose.ui.platform.LocalContext.current

    val galleryLauncher = rememberLauncherForActivityResult(
        contract = androidx.activity.result.contract.ActivityResultContracts.GetContent()
    ) { uri: android.net.Uri? ->
        uri?.let {
            val inputStream = context.contentResolver.openInputStream(it)
            val bytes = inputStream?.readBytes()
            val base64 = android.util.Base64.encodeToString(bytes, android.util.Base64.NO_WRAP)
            onAnalyzeImage(base64)
        }
    }

    val cameraLauncher = rememberLauncherForActivityResult(
        contract = androidx.activity.result.contract.ActivityResultContracts.TakePicturePreview()
    ) { bitmap: android.graphics.Bitmap? ->
        bitmap?.let {
            val outputStream = java.io.ByteArrayOutputStream()
            it.compress(android.graphics.Bitmap.CompressFormat.JPEG, 90, outputStream)
            val bytes = outputStream.toByteArray()
            val base64 = android.util.Base64.encodeToString(bytes, android.util.Base64.NO_WRAP)
            onAnalyzeImage(base64)
        }
    }

    AlertDialog(
        onDismissRequest = onDismiss,
        containerColor = MaterialTheme.colorScheme.surface,
        title = {
            Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = Alignment.CenterVertically) {
                Text(title, color = MaterialTheme.colorScheme.onBackground, fontWeight = FontWeight.Bold)
                if (onDelete != null) {
                    IconButton(onClick = onDelete) {
                        Icon(Icons.Default.Delete, "Delete", tint = VitalRed)
                    }
                }
            }
        },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(12.dp), modifier = Modifier.verticalScroll(rememberScrollState())) {
                // Homemade vs Restaurant Toggle
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .clip(SmallCardShape)
                        .background(MaterialTheme.colorScheme.surfaceVariant)
                        .padding(4.dp),
                    horizontalArrangement = Arrangement.spacedBy(4.dp)
                ) {
                    Button(
                        onClick = { onToggleHomemade?.invoke(true) },
                        modifier = Modifier.weight(1f),
                        shape = SmallCardShape,
                        colors = ButtonDefaults.buttonColors(
                            containerColor = if (isHomemade) VitalGreen else Color.Transparent,
                            contentColor = if (isHomemade) Color.White else SubtleGray
                        ),
                        contentPadding = PaddingValues(vertical = 8.dp)
                    ) {
                        Text("\ud83c\udfe0 Homemade", style = MaterialTheme.typography.labelMedium)
                    }
                    Button(
                        onClick = { onToggleHomemade?.invoke(false) },
                        modifier = Modifier.weight(1f),
                        shape = SmallCardShape,
                        colors = ButtonDefaults.buttonColors(
                            containerColor = if (!isHomemade) VitalGreen else Color.Transparent,
                            contentColor = if (!isHomemade) Color.White else SubtleGray
                        ),
                        contentPadding = PaddingValues(vertical = 8.dp)
                    ) {
                        Text("\ud83c\udf7d\ufe0f Restaurant", style = MaterialTheme.typography.labelMedium)
                    }
                }

                // Confidence Badge
                analyzedEntry?.let {
                    val badgeColor = when(it.confidence.lowercase()) {
                        "high" -> VitalGreen
                        "medium" -> VitalOrange
                        else -> VitalRed
                    }
                    Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        Surface(
                            color = badgeColor.copy(alpha = 0.1f),
                            shape = RoundedCornerShape(4.dp),
                            border = androidx.compose.foundation.BorderStroke(1.dp, badgeColor)
                        ) {
                            Text(
                                text = it.confidence.uppercase(),
                                modifier = Modifier.padding(horizontal = 8.dp, vertical = 2.dp),
                                style = MaterialTheme.typography.labelSmall,
                                color = badgeColor,
                                fontWeight = FontWeight.Bold
                            )
                        }
                        if (it.confidence.lowercase() == "low") {
                            Text(
                                text = "Please verify the dish name",
                                style = MaterialTheme.typography.labelSmall,
                                color = VitalRed
                            )
                        }
                    }
                }

                // Meal Type Selector
                Box(modifier = Modifier.fillMaxWidth()) {
                    OutlinedButton(
                        onClick = { showTypeMenu = true },
                        modifier = Modifier.fillMaxWidth(),
                        colors = ButtonDefaults.outlinedButtonColors(contentColor = MaterialTheme.colorScheme.onBackground),
                        border = androidx.compose.foundation.BorderStroke(1.dp, DividerColor),
                        shape = SmallCardShape
                    ) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Text("Meal: ${selectedType.displayName}")
                            Icon(Icons.Default.ArrowDropDown, null)
                        }
                    }
                    DropdownMenu(
                        expanded = showTypeMenu,
                        onDismissRequest = { showTypeMenu = false },
                        modifier = Modifier.background(MaterialTheme.colorScheme.surface)
                    ) {
                        MealType.entries.forEach { type ->
                            DropdownMenuItem(
                                text = { Text(type.displayName) },
                                onClick = {
                                    selectedType = type
                                    showTypeMenu = false
                                }
                            )
                        }
                    }
                }

                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    OutlinedButton(
                        onClick = { cameraLauncher.launch(null) },
                        modifier = Modifier.weight(1f),
                        colors = ButtonDefaults.outlinedButtonColors(contentColor = VitalPurple),
                        border = androidx.compose.foundation.BorderStroke(1.dp, VitalPurple)
                    ) {
                        Icon(Icons.Filled.CameraAlt, null, modifier = Modifier.size(18.dp))
                        Spacer(modifier = Modifier.width(4.dp))
                        Text("Camera")
                    }
                    OutlinedButton(
                        onClick = { galleryLauncher.launch("image/*") },
                        modifier = Modifier.weight(1f),
                        colors = ButtonDefaults.outlinedButtonColors(contentColor = VitalPurple),
                        border = androidx.compose.foundation.BorderStroke(1.dp, VitalPurple)
                    ) {
                        Icon(Icons.Filled.PhotoLibrary, null, modifier = Modifier.size(18.dp))
                        Spacer(modifier = Modifier.width(4.dp))
                        Text("Gallery")
                    }
                }

                Divider(color = DividerColor, modifier = Modifier.padding(vertical = 4.dp))

                // Food Name and AI Recalculate
                Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    OutlinedTextField(
                        value = foodName,
                        onValueChange = { 
                            foodName = it
                            onUpdateName?.invoke(it)
                        },
                        label = { Text("Food name") },
                        modifier = Modifier.weight(1f),
                        colors = OutlinedTextFieldDefaults.colors(focusedTextColor = MaterialTheme.colorScheme.onBackground, unfocusedTextColor = MaterialTheme.colorScheme.onBackground,
                            focusedContainerColor = MaterialTheme.colorScheme.surfaceVariant, unfocusedContainerColor = MaterialTheme.colorScheme.surfaceVariant,
                            focusedBorderColor = MaterialTheme.colorScheme.onBackground, unfocusedBorderColor = DividerColor, focusedLabelColor = MaterialTheme.colorScheme.onBackground, unfocusedLabelColor = SubtleGray)
                    )
                    IconButton(
                        onClick = { onRecalculate(foodName, quantityGrams) },
                        enabled = !isAnalyzing && foodName.isNotBlank()
                    ) {
                        if (isAnalyzing) {
                            CircularProgressIndicator(modifier = Modifier.size(24.dp), strokeWidth = 2.dp, color = VitalBlue)
                        } else {
                            Icon(Icons.Default.Refresh, "Recalculate", tint = VitalBlue)
                        }
                    }
                }

                // Quantity Selector (Grams)
                Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.SpaceBetween, modifier = Modifier.fillMaxWidth()) {
                    Text("Quantity:", style = MaterialTheme.typography.bodyMedium, color = MaterialTheme.colorScheme.onBackground)
                    Row(verticalAlignment = Alignment.CenterVertically, modifier = Modifier.clip(SmallCardShape).background(DividerColor)) {
                        IconButton(onClick = { 
                            val newQty = (quantityGrams - 10f).coerceAtLeast(10f)
                            quantityGrams = newQty
                            onUpdateQuantity?.invoke(newQty)
                        }) {
                            Icon(Icons.Default.Remove, null, tint = MaterialTheme.colorScheme.onBackground)
                        }
                        Text(
                            text = "${quantityGrams.toInt()}g",
                            style = MaterialTheme.typography.titleMedium,
                            color = MaterialTheme.colorScheme.onBackground,
                            modifier = Modifier.padding(horizontal = 8.dp)
                        )
                        IconButton(onClick = { 
                            val newQty = quantityGrams + 10f
                            quantityGrams = newQty
                            onUpdateQuantity?.invoke(newQty)
                        }) {
                            Icon(Icons.Default.Add, null, tint = MaterialTheme.colorScheme.onBackground)
                        }
                    }
                }

                // Breakdown per dish
                analyzedEntry?.let { entry ->
                    if (entry.dishBreakdown.size > 1) {
                        Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
                            Text("Dish Breakdown", style = MaterialTheme.typography.labelSmall, color = SubtleGray)
                            entry.dishBreakdown.forEach { dish ->
                                Row(
                                    modifier = Modifier.fillMaxWidth(),
                                    horizontalArrangement = Arrangement.SpaceBetween
                                ) {
                                    Text("${dish.name} (${dish.grams.toInt()}g)", style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.onBackground)
                                    Text("${dish.calories} kcal", style = MaterialTheme.typography.labelSmall, color = VitalOrange)
                                }
                            }
                            Divider(color = DividerColor, modifier = Modifier.padding(top = 4.dp))
                        }
                    }
                }

                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    OutlinedTextField(value = calories, onValueChange = { calories = it }, label = { Text("Cal") },
                        modifier = Modifier.weight(1f),
                        colors = OutlinedTextFieldDefaults.colors(focusedTextColor = MaterialTheme.colorScheme.onBackground, unfocusedTextColor = MaterialTheme.colorScheme.onBackground,
                            focusedContainerColor = MaterialTheme.colorScheme.surfaceVariant, unfocusedContainerColor = MaterialTheme.colorScheme.surfaceVariant,
                            focusedBorderColor = MaterialTheme.colorScheme.onBackground, unfocusedBorderColor = DividerColor, focusedLabelColor = MaterialTheme.colorScheme.onBackground, unfocusedLabelColor = SubtleGray))
                    OutlinedTextField(value = protein, onValueChange = { protein = it }, label = { Text("Prot (g)") },
                        modifier = Modifier.weight(1f),
                        colors = OutlinedTextFieldDefaults.colors(focusedTextColor = MaterialTheme.colorScheme.onBackground, unfocusedTextColor = MaterialTheme.colorScheme.onBackground,
                            focusedContainerColor = MaterialTheme.colorScheme.surfaceVariant, unfocusedContainerColor = MaterialTheme.colorScheme.surfaceVariant,
                            focusedBorderColor = MaterialTheme.colorScheme.onBackground, unfocusedBorderColor = DividerColor, focusedLabelColor = MaterialTheme.colorScheme.onBackground, unfocusedLabelColor = SubtleGray))
                }
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    OutlinedTextField(value = carbs, onValueChange = { carbs = it }, label = { Text("Carbs (g)") },
                        modifier = Modifier.weight(1f),
                        colors = OutlinedTextFieldDefaults.colors(focusedTextColor = MaterialTheme.colorScheme.onBackground, unfocusedTextColor = MaterialTheme.colorScheme.onBackground,
                            focusedContainerColor = MaterialTheme.colorScheme.surfaceVariant, unfocusedContainerColor = MaterialTheme.colorScheme.surfaceVariant,
                            focusedBorderColor = MaterialTheme.colorScheme.onBackground, unfocusedBorderColor = DividerColor, focusedLabelColor = MaterialTheme.colorScheme.onBackground, unfocusedLabelColor = SubtleGray))
                    OutlinedTextField(value = fats, onValueChange = { fats = it }, label = { Text("Fats (g)") },
                        modifier = Modifier.weight(1f),
                        colors = OutlinedTextFieldDefaults.colors(focusedTextColor = MaterialTheme.colorScheme.onBackground, unfocusedTextColor = MaterialTheme.colorScheme.onBackground,
                            focusedContainerColor = MaterialTheme.colorScheme.surfaceVariant, unfocusedContainerColor = MaterialTheme.colorScheme.surfaceVariant,
                            focusedBorderColor = MaterialTheme.colorScheme.onBackground, unfocusedBorderColor = DividerColor, focusedLabelColor = MaterialTheme.colorScheme.onBackground, unfocusedLabelColor = SubtleGray))
                }
            }
        },
        confirmButton = {
            TextButton(onClick = {
                onAdd(
                    foodName.ifEmpty { "Custom food" },
                    selectedType,
                    calories.toIntOrNull() ?: 0,
                    protein.toFloatOrNull() ?: 0f,
                    carbs.toFloatOrNull() ?: 0f,
                    fats.toFloatOrNull() ?: 0f
                )
            }) { Text(if (onDelete != null) "Update" else "Save", color = MaterialTheme.colorScheme.onBackground, fontWeight = FontWeight.Bold) }
        },
        dismissButton = {
            TextButton(onClick = onDismiss) { Text("Cancel", color = SubtleGray) }
        }
    )
}
