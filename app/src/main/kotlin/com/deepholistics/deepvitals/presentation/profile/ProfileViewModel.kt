package com.deepholistics.deepvitals.presentation.profile

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.deepholistics.deepvitals.data.local.preferences.PreferencesManager
import com.deepholistics.deepvitals.domain.model.User
import com.deepholistics.deepvitals.domain.repository.AuthRepository
import dagger.hilt.android.lifecycle.HiltViewModel
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.flow.*
import kotlinx.coroutines.launch
import javax.inject.Inject

data class ProfileState(
    val user: User? = null,
    val waterTarget: Int = 2000,
    val stepsTarget: Int = 10000,
    val sleepTarget: Float = 8f,
    val calorieTarget: Int = 2000,
    val healthGoals: List<String> = emptyList(),
    val suggestedGoals: com.deepholistics.deepvitals.domain.model.HealthGoalSuggestion? = null,
    val biomarkersExist: Boolean = false,
    val isSuggestingGoals: Boolean = false,
    val isEditing: Boolean = false,
    val isLoading: Boolean = true,
    val editName: String = "",
    val editHeight: String = "",
    val editWeight: String = "",
    val editGender: String = ""
)

@HiltViewModel
class ProfileViewModel @Inject constructor(
    private val authRepository: AuthRepository,
    private val healthRepository: com.deepholistics.deepvitals.domain.repository.HealthRepository,
    private val preferencesManager: PreferencesManager,
    private val biomarkerDao: com.deepholistics.deepvitals.data.local.dao.BiomarkerDao,
    private val userProfileDao: com.deepholistics.deepvitals.data.local.dao.UserProfileDao
) : ViewModel() {

    private val _state = MutableStateFlow(ProfileState())
    val state: StateFlow<ProfileState> = _state.asStateFlow()

    private val _refreshTrigger = MutableSharedFlow<Unit>(replay = 1).apply { tryEmit(Unit) }

    init {
        loadProfileData()
    }

    @OptIn(ExperimentalCoroutinesApi::class)
    private fun loadProfileData() {
        viewModelScope.launch {
            _refreshTrigger.flatMapLatest {
                val userFlow = flow { 
                    try {
                        emit(authRepository.getCurrentUser())
                    } catch (e: Exception) {
                        emit(null)
                    }
                }.onStart { emit(null) }
                
                val targetsFlow = combine(
                    preferencesManager.waterTarget.onStart { emit(2000) },
                    preferencesManager.stepsTarget.onStart { emit(10000) },
                    preferencesManager.sleepTarget.onStart { emit(8f) },
                    preferencesManager.calorieTarget.onStart { emit(2000) },
                    preferencesManager.healthGoals.onStart { emit(emptyList()) },
                    biomarkerDao.getAllBiomarkers().map { it.isNotEmpty() }.onStart { emit(false) }
                ) { args: Array<Any?> ->
                    Targets(
                        water = args[0] as Int,
                        steps = args[1] as Int,
                        sleep = args[2] as Float,
                        calories = args[3] as Int,
                        goals = args[4] as List<String>,
                        biomarkersExist = args[5] as Boolean
                    )
                }

                userFlow.combine(targetsFlow) { user, targets ->
                    ProfileState(
                        user = user,
                        waterTarget = targets.water,
                        stepsTarget = targets.steps,
                        sleepTarget = targets.sleep,
                        calorieTarget = targets.calories,
                        healthGoals = targets.goals,
                        biomarkersExist = targets.biomarkersExist,
                        isLoading = false,
                        editName = user?.name ?: "",
                        editHeight = user?.heightCm?.toInt()?.toString() ?: "",
                        editWeight = user?.weightKg?.toInt()?.toString() ?: "",
                        editGender = user?.gender ?: ""
                    )
                }
            }.catch { e ->
                emit(ProfileState(isLoading = false))
            }.collect { newState ->
                _state.value = newState
            }
        }
    }

    private data class Targets(
        val water: Int,
        val steps: Int,
        val sleep: Float,
        val calories: Int,
        val goals: List<String>,
        val biomarkersExist: Boolean
    )

    fun toggleEditing(editing: Boolean) {
        _state.update { it.copy(isEditing = editing) }
    }

    fun onNameChange(name: String) {
        _state.update { it.copy(editName = name) }
    }

    fun onHeightChange(height: String) {
        _state.update { it.copy(editHeight = height) }
    }

    fun onWeightChange(weight: String) {
        _state.update { it.copy(editWeight = weight) }
    }

    fun onGenderChange(gender: String) {
        _state.update { it.copy(editGender = gender) }
    }

    fun saveProfile() {
        val s = _state.value
        val name = s.editName
        val height = s.editHeight.toFloatOrNull() ?: 0f
        val weight = s.editWeight.toFloatOrNull() ?: 0f
        val gender = s.editGender

        viewModelScope.launch {
            try {
                authRepository.updateProfile(name, height, weight, gender)
                preferencesManager.setUserProfile(height, weight, gender)
                
                // Save to Room Database
                val uid = authRepository.currentUserId ?: ""
                if (uid.isNotEmpty()) {
                    userProfileDao.insertProfile(
                        com.deepholistics.deepvitals.data.local.entity.UserProfileEntity(
                            uid = uid,
                            name = name,
                            heightCm = height,
                            weightKg = weight,
                            gender = gender
                        )
                    )
                }

                _refreshTrigger.emit(Unit)
                _state.update { it.copy(isEditing = false) }
            } catch (e: Exception) {
            }
        }
    }

    fun updateWaterTarget(target: Int) {
        viewModelScope.launch { preferencesManager.setWaterTarget(target) }
    }

    fun updateStepsTarget(target: Int) {
        viewModelScope.launch { preferencesManager.setStepsTarget(target) }
    }

    fun updateSleepTarget(target: Float) {
        viewModelScope.launch { preferencesManager.setSleepTarget(target) }
    }

    fun updateCalorieTarget(target: Int) {
        viewModelScope.launch { preferencesManager.setCalorieTarget(target) }
    }

    fun analyzeHealthGoalsFromBiomarkers() {
        viewModelScope.launch {
            _state.update { it.copy(isSuggestingGoals = true) }
            val result = healthRepository.getBiomarkers().firstOrNull()?.let { biomarkers ->
                if (biomarkers.isEmpty()) null
                else healthRepository.suggestHealthGoals(biomarkers)
            }
            
            result?.onSuccess { suggestion ->
                _state.update { it.copy(suggestedGoals = suggestion, isSuggestingGoals = false) }
            }?.onFailure {
                _state.update { it.copy(isSuggestingGoals = false) }
            } ?: _state.update { it.copy(isSuggestingGoals = false) }
        }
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
        }
    }

    fun clearSuggestedGoals() {
        _state.update { it.copy(suggestedGoals = null) }
    }
}
