package com.deepholistics.deepvitals.presentation.biomarker

import android.content.Context
import android.net.Uri
import android.util.Log
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.deepholistics.deepvitals.domain.model.BiomarkerData
import com.deepholistics.deepvitals.domain.repository.HealthRepository
import com.deepholistics.deepvitals.utils.ReportProcessorUtil
import dagger.hilt.android.lifecycle.HiltViewModel
import dagger.hilt.android.qualifiers.ApplicationContext
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.*
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import javax.inject.Inject

data class BiomarkerState(
    val biomarkers: List<BiomarkerData> = emptyList(),
    val isAnalyzing: Boolean = false,
    val analyzedBiomarkers: List<BiomarkerData>? = null,
    val suggestedGoals: com.deepholistics.deepvitals.domain.model.HealthGoalSuggestion? = null,
    val isSuggestingGoals: Boolean = false,
    val error: String? = null,
    val selectedFilter: com.deepholistics.deepvitals.domain.model.BiomarkerStatus? = null,
    val analyzingProgress: String? = null,
    val isSaving: Boolean = false
)

sealed class BiomarkerNavEvent {
    data class ShowToast(val message: String) : BiomarkerNavEvent()
}

@HiltViewModel
class BiomarkerViewModel @Inject constructor(
    @ApplicationContext private val context: Context,
    private val healthRepository: HealthRepository,
    private val preferencesManager: com.deepholistics.deepvitals.data.local.preferences.PreferencesManager
) : ViewModel() {
    private val _state = MutableStateFlow(BiomarkerState())
    val state: StateFlow<BiomarkerState> = _state.asStateFlow()

    private val _navEvents = MutableSharedFlow<BiomarkerNavEvent>()
    val navEvents = _navEvents.asSharedFlow()

    init {
        // Live link to database
        viewModelScope.launch {
            healthRepository.getBiomarkers()
                .flowOn(Dispatchers.IO)
                .collect { list ->
                    Log.d("DeepVitalsUI", "VM REFRESH: UI receiving ${list.size} markers from DB")
                    _state.update { it.copy(biomarkers = list) }
                }
        }
    }

    fun setFilter(status: com.deepholistics.deepvitals.domain.model.BiomarkerStatus?) {
        _state.update { it.copy(selectedFilter = status) }
    }

    fun analyzeBiomarkerReport(base64: String) {
        viewModelScope.launch {
            _state.update { it.copy(isAnalyzing = true, error = null, analyzingProgress = "Analyzing image...") }
            val result = healthRepository.analyzeBiomarkerReport(base64)
            result.onSuccess { list ->
                if (list.isEmpty()) _state.update { it.copy(isAnalyzing = false, error = "No biomarkers found.") }
                else _state.update { it.copy(analyzedBiomarkers = list, isAnalyzing = false) }
            }
            result.onFailure { error ->
                _state.update { it.copy(isAnalyzing = false, error = "Analysis failed: ${error.message}") }
            }
        }
    }

    fun analyzeBiomarkerPdf(uri: Uri) {
        viewModelScope.launch {
            _state.update { it.copy(isAnalyzing = true, error = null, analyzingProgress = "Reading...") }
            val pages = try { ReportProcessorUtil.extractTextFromPdf(context, uri) } catch (e: Exception) { emptyList<String>() }
            if (pages.isEmpty()) {
                _state.update { it.copy(isAnalyzing = false, error = "Empty file") }
                return@launch
            }
            val result = healthRepository.analyzeBiomarkerPdf(context, uri) { cur, tot ->
                _state.update { it.copy(analyzingProgress = "Page $cur of $tot...") }
            }
            result.onSuccess { list -> _state.update { it.copy(analyzedBiomarkers = list, isAnalyzing = false) } }
            result.onFailure { error -> _state.update { it.copy(isAnalyzing = false, error = error.message) } }
        }
    }

    /**
     * CORE SAVE FUNCTION - STRIPPED TO ABSOLUTE MINIMUM
     * No auto-dismiss, no auto-navigation, no delays.
     */
    fun saveAnalyzedBiomarkers() {
        val newData = _state.value.analyzedBiomarkers ?: return
        if (_state.value.isSaving) return

        viewModelScope.launch {
            try {
                _state.update { it.copy(isSaving = true) }
                
                withContext(Dispatchers.IO) {
                    healthRepository.deleteAllBiomarkers()
                    healthRepository.saveBiomarkers(newData)
                }

                _state.update { it.copy(isSaving = false) }
                _navEvents.emit(BiomarkerNavEvent.ShowToast("Saved Successfully"))
            } catch (e: Exception) {
                _state.update { it.copy(isSaving = false) }
                _navEvents.emit(BiomarkerNavEvent.ShowToast("Save Failed"))
            }
        }
    }

    fun analyzeHealthGoalsFromBiomarkers() {
        // Handled in ProfileViewModel triggered by screen navigation or state sync
    }

    fun acceptGoals() {
        val goals = _state.value.suggestedGoals ?: return
        viewModelScope.launch {
            preferencesManager.setWaterTarget(goals.waterTargetMl)
            preferencesManager.setStepsTarget(goals.stepsTarget)
            preferencesManager.setSleepTarget(goals.sleepTargetHours)
            preferencesManager.setCalorieTarget(goals.calorieTarget)
            preferencesManager.setHealthGoals(goals.healthGoals)
            _state.update { it.copy(suggestedGoals = null) }
            _navEvents.emit(BiomarkerNavEvent.ShowToast("Health goals updated!"))
        }
    }

    fun clearSuggestedGoals() {
        _state.update { it.copy(suggestedGoals = null) }
    }

    fun clearAnalyzedBiomarkers() {
        _state.update { it.copy(analyzedBiomarkers = null, analyzingProgress = null, error = null, isSaving = false) }
    }
}
