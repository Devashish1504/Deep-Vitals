package com.deepholistics.deepvitals.presentation.nutrition

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.deepholistics.deepvitals.domain.model.MealType
import com.deepholistics.deepvitals.domain.model.NutritionEntry
import com.deepholistics.deepvitals.domain.repository.NutritionRepository
import com.deepholistics.deepvitals.domain.repository.HealthRepository
import dagger.hilt.android.lifecycle.HiltViewModel
import kotlinx.coroutines.flow.*
import kotlinx.coroutines.launch
import javax.inject.Inject

data class NutritionState(
    val entries: List<NutritionEntry> = emptyList(),
    val entriesByMealType: Map<MealType, List<NutritionEntry>> = emptyMap(),
    val totalCalories: Int = 0,
    val totalProtein: Float = 0f,
    val totalCarbs: Float = 0f,
    val totalFats: Float = 0f,
    val calorieGoal: Int = 2000,
    val proteinGoal: Float = 150f,
    val carbsGoal: Float = 250f,
    val fatsGoal: Float = 70f,
    val streak: Int = 0,
    val isLoading: Boolean = true,
    val isAnalyzing: Boolean = false,
    val analyzedEntry: NutritionEntry? = null,
    val analyzedP100: Float = 0f,
    val analyzedC100: Float = 0f,
    val analyzedF100: Float = 0f,
    val analyzedFib100: Float = 0f,
    val analyzedDishP100: Map<String, Float> = emptyMap(),
    val analyzedDishC100: Map<String, Float> = emptyMap(),
    val analyzedDishF100: Map<String, Float> = emptyMap(),
    val isHomemade: Boolean = true,
    val selectedEntry: NutritionEntry? = null,
    val showAddDialog: Boolean = false
)

@HiltViewModel
class NutritionViewModel @Inject constructor(
    private val nutritionRepository: NutritionRepository,
    private val healthRepository: HealthRepository,
    private val preferencesManager: com.deepholistics.deepvitals.data.local.preferences.PreferencesManager
) : ViewModel() {

    private val _state = MutableStateFlow(NutritionState())
    val state: StateFlow<NutritionState> = _state.asStateFlow()

    init {
        viewModelScope.launch {
            combine(
                nutritionRepository.getTodayEntries(),
                healthRepository.getStreaks(),
                preferencesManager.calorieTarget
            ) { entries, streaks, calorieGoal ->
                val totalCal = entries.sumOf { it.calories }
                val totalP = entries.sumOf { it.proteinG.toDouble() }.toFloat()
                val totalC = entries.sumOf { it.carbsG.toDouble() }.toFloat()
                val totalF = entries.sumOf { it.fatsG.toDouble() }.toFloat()
                
                val streak = streaks?.calorieStreak ?: 0
                
                _state.value.copy(
                    entries = entries,
                    entriesByMealType = entries.groupBy { it.mealType },
                    totalCalories = totalCal,
                    totalProtein = totalP,
                    totalCarbs = totalC,
                    totalFats = totalF,
                    calorieGoal = calorieGoal,
                    streak = streak,
                    isLoading = false
                )
            }.collect { newState ->
                _state.value = newState
                
                // Rule 4: Immediate streak update on achievement (within 10% range)
                val totalCal = newState.totalCalories
                val goal = newState.calorieGoal
                if (Math.abs(totalCal - goal) <= goal * 0.1) {
                    healthRepository.checkGoalCompletion("nutrition", totalCal.toFloat())
                }
            }
        }
    }

    fun onShowAddDialog(show: Boolean) {
        _state.update { it.copy(showAddDialog = show, analyzedEntry = null) }
    }

    fun addEntry(name: String, type: MealType, cal: Int, p: Float, c: Float, f: Float) {
        viewModelScope.launch {
            val entry = NutritionEntry(
                mealType = type,
                foodName = name,
                calories = cal,
                proteinG = p,
                carbsG = c,
                fatsG = f,
                timestamp = System.currentTimeMillis()
            )
            nutritionRepository.addEntry(entry)
            onShowAddDialog(false)
        }
    }

    fun updateEntry(id: Long, name: String, type: MealType, cal: Int, p: Float, c: Float, f: Float) {
        viewModelScope.launch {
            val entry = NutritionEntry(
                id = id,
                mealType = type,
                foodName = name,
                calories = cal,
                proteinG = p,
                carbsG = c,
                fatsG = f,
                timestamp = System.currentTimeMillis()
            )
            nutritionRepository.updateEntry(entry)
            selectEntry(null)
        }
    }

    fun deleteEntry(entry: NutritionEntry) {
        viewModelScope.launch {
            nutritionRepository.deleteEntry(entry)
            selectEntry(null)
        }
    }

    fun selectEntry(entry: NutritionEntry?) {
        _state.update { it.copy(selectedEntry = entry) }
    }

    fun analyzeFoodImage(base64: String) {
        viewModelScope.launch {
            _state.update { it.copy(isAnalyzing = true) }
            val result = healthRepository.analyzeFoodImage(base64)
            result.onSuccess { entry ->
                // The repository now returns already multiplied values.
                // To support UI toggles (Homemade <-> Restaurant), we need to extract the BASE fat.
                val fatMultiplierUsed = if (entry.isHomemade) 0.8f else 1.3f
                
                val p100 = (entry.proteinG * 100f) / entry.estimatedGrams
                val c100 = (entry.carbsG * 100f) / entry.estimatedGrams
                val baseF100 = ((entry.fatsG / fatMultiplierUsed) * 100f) / entry.estimatedGrams
                
                _state.update { it.copy(
                    analyzedEntry = entry, 
                    analyzedP100 = p100,
                    analyzedC100 = c100,
                    analyzedF100 = baseF100,
                    isHomemade = entry.isHomemade,
                    isAnalyzing = false 
                ) }
            }.onFailure {
                _state.update { it.copy(isAnalyzing = false) }
            }
        }
    }

    fun recalculateNutrients(name: String, quantity: Float) {
        viewModelScope.launch {
            _state.update { it.copy(isAnalyzing = true) }
            val result = healthRepository.analyzeFoodText(name, quantity)
            result.onSuccess { entry ->
                val fatMultiplierUsed = if (entry.isHomemade) 0.8f else 1.3f
                
                val p100 = (entry.proteinG * 100f) / entry.estimatedGrams
                val c100 = (entry.carbsG * 100f) / entry.estimatedGrams
                val baseF100 = ((entry.fatsG / fatMultiplierUsed) * 100f) / entry.estimatedGrams

                _state.update { it.copy(
                    analyzedEntry = entry,
                    analyzedP100 = p100,
                    analyzedC100 = c100,
                    analyzedF100 = baseF100,
                    isHomemade = entry.isHomemade,
                    isAnalyzing = false
                ) }
            }.onFailure {
                _state.update { it.copy(isAnalyzing = false) }
            }
        }
    }

    fun updateAnalyzedQuantity(newTotalGrams: Float) {
        val s = _state.value
        val entry = s.analyzedEntry ?: return
        if (newTotalGrams <= 0) return

        val fatMultiplier = if (s.isHomemade) 0.8f else 1.3f
        
        val p = (s.analyzedP100 * newTotalGrams) / 100f
        val c = (s.analyzedC100 * newTotalGrams) / 100f
        val f = ((s.analyzedF100 * newTotalGrams) / 100f) * fatMultiplier
        val cal = (p * 4f) + (c * 4f) + (f * 9f)

        _state.update { it.copy(
            analyzedEntry = entry.copy(
                estimatedGrams = newTotalGrams,
                proteinG = p,
                carbsG = c,
                fatsG = f,
                calories = cal.toInt(),
                isHomemade = s.isHomemade
            )
        ) }
    }

    fun toggleHomemade(isHomemade: Boolean) {
        _state.update { it.copy(isHomemade = isHomemade) }
        updateAnalyzedQuantity(_state.value.analyzedEntry?.estimatedGrams ?: 0f)
    }

    fun updateAnalyzedName(newName: String) {
        _state.update { it.copy(analyzedEntry = it.analyzedEntry?.copy(foodName = newName)) }
    }

    fun saveAnalyzedEntry(mealType: MealType) {
        val entry = _state.value.analyzedEntry ?: return
        viewModelScope.launch {
            nutritionRepository.addEntry(entry.copy(mealType = mealType, timestamp = System.currentTimeMillis()))
            clearAnalyzedEntry()
            onShowAddDialog(false)
        }
    }

    fun clearAnalyzedEntry() {
        _state.update { it.copy(analyzedEntry = null, selectedEntry = null) }
    }
}
