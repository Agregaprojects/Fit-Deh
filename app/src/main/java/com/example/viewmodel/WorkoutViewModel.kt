package com.example.viewmodel

import android.util.Log
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.example.data.ExerciseProgress
import com.example.data.LocationMode
import com.example.data.ProtocolCatalog
import com.example.data.ProtocolExercise
import com.example.data.UserPreferences
import com.example.data.WorkoutDay
import com.example.data.WorkoutRepository
import com.example.data.WorkoutSession
import com.google.firebase.firestore.FirebaseFirestoreException
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.Job
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.catch
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch
import java.text.SimpleDateFormat
import java.util.Calendar
import java.util.Date
import java.util.Locale

sealed interface UiState<out T> {
    data object Loading : UiState<Nothing>
    data class Success<T>(val data: T) : UiState<T>
    data class Error(val message: String) : UiState<Nothing>
}

enum class CadencePhase(val labelPt: String) {
    ECCENTRIC("Descida Controlada"),
    PEAK("PICO DE CONTRAÇÃO"),
    CONCENTRIC("Subida Firme")
}

data class RestTimerState(
    val isRunning: Boolean = false,
    val exerciseName: String = "",
    val remainingSeconds: Int = 0,
    val totalSeconds: Int = 90,
    val finishedRecently: Boolean = false
)

data class CadencePacerState(
    val exerciseId: String? = null,
    val phase: CadencePhase = CadencePhase.ECCENTRIC,
    val phaseSecondsLeft: Int = 0,
    val repCounter: Int = 1
)

data class ActiveSessionDraft(
    val workoutId: String,
    val startedAtMillis: Long = System.currentTimeMillis(),
    val activationDone: Boolean = false,
    val perExerciseLocationOverride: Map<String, LocationMode> = emptyMap(),
    val sessionCompletedSets: Map<String, Int> = emptyMap(),
    val sessionWeights: Map<String, Double> = emptyMap(),
    val sessionReps: Map<String, Int> = emptyMap()
)

class WorkoutViewModel(
    private val repository: WorkoutRepository,
    private val currentUserId: String,
    private val initialDisplayName: String?
) : ViewModel() {

    val preferencesState: StateFlow<UiState<UserPreferences?>> =
        repository.observeUserPreferences(currentUserId)
            .map<UserPreferences?, UiState<UserPreferences?>> { UiState.Success(it) }
            .catch { error ->
                val firestoreError = unwrapFirestoreErrorOrRethrow(error)
                Log.w(TAG, "Erro ao observar preferências", firestoreError)
                emit(UiState.Error(firestoreError.localizedMessage ?: "Erro ao carregar preferências"))
            }
            .stateIn(viewModelScope, SharingStarted.WhileSubscribed(STOP_TIMEOUT_MS), UiState.Loading)

    val exerciseProgressState: StateFlow<UiState<Map<String, ExerciseProgress>>> =
        repository.observeExerciseProgress(currentUserId)
            .map<Map<String, ExerciseProgress>, UiState<Map<String, ExerciseProgress>>> { UiState.Success(it) }
            .catch { error ->
                val firestoreError = unwrapFirestoreErrorOrRethrow(error)
                Log.w(TAG, "Erro ao observar cargas", firestoreError)
                emit(UiState.Error(firestoreError.localizedMessage ?: "Erro ao carregar cargas"))
            }
            .stateIn(viewModelScope, SharingStarted.WhileSubscribed(STOP_TIMEOUT_MS), UiState.Loading)

    val sessionsState: StateFlow<UiState<List<WorkoutSession>>> =
        repository.observeWorkoutSessions(currentUserId)
            .map<List<WorkoutSession>, UiState<List<WorkoutSession>>> { UiState.Success(it) }
            .catch { error ->
                val firestoreError = unwrapFirestoreErrorOrRethrow(error)
                Log.w(TAG, "Erro ao observar histórico", firestoreError)
                emit(UiState.Error(firestoreError.localizedMessage ?: "Erro ao carregar histórico"))
            }
            .stateIn(viewModelScope, SharingStarted.WhileSubscribed(STOP_TIMEOUT_MS), UiState.Loading)

    private val defaultTodayWorkout: WorkoutDay =
        ProtocolCatalog.workoutForDayOfWeek(Calendar.getInstance().get(Calendar.DAY_OF_WEEK))

    private val _selectedWorkoutId = MutableStateFlow(defaultTodayWorkout.id)
    val selectedWorkoutId: StateFlow<String> = _selectedWorkoutId.asStateFlow()

    private val _globalLocationMode = MutableStateFlow(LocationMode.GYM)
    val globalLocationMode: StateFlow<LocationMode> = _globalLocationMode.asStateFlow()

    private val _activeSession = MutableStateFlow<ActiveSessionDraft?>(null)
    val activeSession: StateFlow<ActiveSessionDraft?> = _activeSession.asStateFlow()

    private val _restTimer = MutableStateFlow(RestTimerState())
    val restTimer: StateFlow<RestTimerState> = _restTimer.asStateFlow()

    private val _cadencePacer = MutableStateFlow(CadencePacerState())
    val cadencePacer: StateFlow<CadencePacerState> = _cadencePacer.asStateFlow()

    private val _snackbarMessage = MutableStateFlow<String?>(null)
    val snackbarMessage: StateFlow<String?> = _snackbarMessage.asStateFlow()

    private var restTimerJob: Job? = null
    private var cadenceJob: Job? = null
    private var locationInitializedFromPrefs = false

    init {
        viewModelScope.launch {
            repository.ensureUserProfile(initialDisplayName)
        }
        viewModelScope.launch {
            preferencesState.collect { state ->
                if (!locationInitializedFromPrefs && state is UiState.Success && state.data != null) {
                    _globalLocationMode.value = state.data.location()
                    locationInitializedFromPrefs = true
                }
            }
        }
    }

    private fun unwrapFirestoreErrorOrRethrow(error: Throwable): Throwable {
        val firestoreError = generateSequence(error) { it.cause }
            .filterIsInstance<FirebaseFirestoreException>()
            .firstOrNull()
        if (firestoreError == null && error is CancellationException) throw error
        return firestoreError ?: error
    }

    fun selectWorkoutDay(workoutId: String) {
        _selectedWorkoutId.value = workoutId
    }

    fun setGlobalLocationMode(mode: LocationMode) {
        _globalLocationMode.value = mode
        locationInitializedFromPrefs = true
        viewModelScope.launch {
            repository.updateDefaultLocation(mode).onFailure {
                _snackbarMessage.value = "Não foi possível salvar a preferência de local."
            }
        }
    }

    fun startWorkout(workoutId: String) {
        val current = _activeSession.value
        if (current != null && current.workoutId == workoutId) return
        val progressMap = (exerciseProgressState.value as? UiState.Success)?.data ?: emptyMap()
        val workout = ProtocolCatalog.workoutById(workoutId)
        val initialWeights = workout.exercises.associate { ex ->
            ex.id to (progressMap[ex.id]?.lastWeightKg ?: 0.0)
        }
        val initialReps = workout.exercises.associate { ex ->
            ex.id to ((progressMap[ex.id]?.lastReps?.toInt())?.takeIf { it > 0 } ?: ex.minReps)
        }
        _activeSession.value = ActiveSessionDraft(
            workoutId = workoutId,
            startedAtMillis = System.currentTimeMillis(),
            activationDone = false,
            sessionCompletedSets = emptyMap(),
            sessionWeights = initialWeights,
            sessionReps = initialReps
        )
    }

    fun closeActiveWorkout() {
        stopRestTimer()
        stopCadencePacer()
        _activeSession.value = null
    }

    fun togglePreWorkoutActivation() {
        _activeSession.update { draft ->
            draft?.copy(activationDone = !draft.activationDone)
        }
    }

    fun effectiveLocationForExercise(exerciseId: String): LocationMode {
        val override = _activeSession.value?.perExerciseLocationOverride?.get(exerciseId)
        return override ?: _globalLocationMode.value
    }

    fun toggleExerciseLocation(exerciseId: String) {
        val currentMode = effectiveLocationForExercise(exerciseId)
        val nextMode = if (currentMode == LocationMode.GYM) LocationMode.HOME else LocationMode.GYM
        _activeSession.update { draft ->
            draft?.copy(
                perExerciseLocationOverride = draft.perExerciseLocationOverride + (exerciseId to nextMode)
            )
        }
    }

    fun toggleSetCompletion(exercise: ProtocolExercise, setIndexOneBased: Int) {
        val draft = _activeSession.value ?: return
        val currentDone = draft.sessionCompletedSets[exercise.id] ?: 0
        val newDone = if (setIndexOneBased <= currentDone) {
            setIndexOneBased - 1
        } else {
            setIndexOneBased
        }.coerceIn(0, exercise.sets)

        val weight = draft.sessionWeights[exercise.id]
            ?: ((exerciseProgressState.value as? UiState.Success)?.data?.get(exercise.id)?.lastWeightKg ?: 0.0)
        val reps = draft.sessionReps[exercise.id]
            ?: ((exerciseProgressState.value as? UiState.Success)?.data?.get(exercise.id)?.lastReps?.toInt()?.takeIf { it > 0 }
                ?: exercise.minReps)

        _activeSession.update { current ->
            current?.copy(
                sessionCompletedSets = current.sessionCompletedSets + (exercise.id to newDone)
            )
        }

        if (newDone > currentDone) {
            startRestTimer(exercise.name, exercise.category.defaultRestSeconds)
        }

        val readyToProgress = newDone >= exercise.sets && reps >= exercise.maxReps && weight > 0.0
        val mode = effectiveLocationForExercise(exercise.id)
        viewModelScope.launch {
            repository.upsertExerciseProgress(
                exerciseId = exercise.id,
                workoutId = exercise.workoutId,
                locationMode = mode,
                weightKg = weight,
                reps = reps,
                completedSets = newDone,
                readyToProgress = readyToProgress
            )
        }
    }

    fun saveExerciseLoadAndReps(
        exercise: ProtocolExercise,
        weightKg: Double,
        reps: Int,
        notes: String?
    ) {
        val boundedWeight = weightKg.coerceIn(0.0, 1000.0)
        val boundedReps = reps.coerceIn(0, 200)
        val currentSets = _activeSession.value?.sessionCompletedSets?.get(exercise.id) ?: 0
        val readyToProgress = boundedReps >= exercise.maxReps && boundedWeight > 0.0
        val mode = effectiveLocationForExercise(exercise.id)

        _activeSession.update { draft ->
            draft?.copy(
                sessionWeights = draft.sessionWeights + (exercise.id to boundedWeight),
                sessionReps = draft.sessionReps + (exercise.id to boundedReps)
            )
        }

        viewModelScope.launch {
            val result = repository.upsertExerciseProgress(
                exerciseId = exercise.id,
                workoutId = exercise.workoutId,
                locationMode = mode,
                weightKg = boundedWeight,
                reps = boundedReps,
                completedSets = currentSets,
                readyToProgress = readyToProgress,
                notes = notes
            )
            result.onSuccess {
                _snackbarMessage.value = if (readyToProgress) {
                    "Carga salva! Limite atingido — pronta para +2% a 5% na próxima semana."
                } else {
                    "Carga e repetições salvas na nuvem."
                }
            }.onFailure {
                _snackbarMessage.value = "Erro ao salvar carga. Tente novamente."
            }
        }
    }

    fun startRestTimer(exerciseName: String, seconds: Int) {
        restTimerJob?.cancel()
        val safeSeconds = seconds.coerceIn(15, 300)
        _restTimer.value = RestTimerState(
            isRunning = true,
            exerciseName = exerciseName,
            remainingSeconds = safeSeconds,
            totalSeconds = safeSeconds,
            finishedRecently = false
        )
        restTimerJob = viewModelScope.launch {
            var remaining = safeSeconds
            while (remaining > 0) {
                delay(1000L)
                remaining -= 1
                _restTimer.update { it.copy(remainingSeconds = remaining) }
            }
            _restTimer.update {
                it.copy(isRunning = false, remainingSeconds = 0, finishedRecently = true)
            }
            delay(3500L)
            _restTimer.update { if (!it.isRunning) it.copy(finishedRecently = false) else it }
        }
    }

    fun addRestSeconds(delta: Int) {
        val current = _restTimer.value
        if (!current.isRunning && current.remainingSeconds == 0) return
        val next = (current.remainingSeconds + delta).coerceIn(5, 300)
        val total = maxOf(current.totalSeconds, next)
        startRestTimer(current.exerciseName, next)
        _restTimer.update { it.copy(totalSeconds = total) }
    }

    fun stopRestTimer() {
        restTimerJob?.cancel()
        restTimerJob = null
        _restTimer.value = RestTimerState()
    }

    fun toggleCadencePacer(exercise: ProtocolExercise) {
        if (_cadencePacer.value.exerciseId == exercise.id) {
            stopCadencePacer()
            return
        }
        stopCadencePacer()
        val ecc = exercise.eccentricSeconds.coerceAtLeast(1)
        val peak = exercise.peakPauseSeconds.coerceAtLeast(1)
        val conc = exercise.concentricSeconds.coerceAtLeast(1)

        cadenceJob = viewModelScope.launch {
            var rep = 1
            while (true) {
                // Phase 1: Eccentric (Descida)
                for (sec in ecc downTo 1) {
                    _cadencePacer.value = CadencePacerState(
                        exerciseId = exercise.id,
                        phase = CadencePhase.ECCENTRIC,
                        phaseSecondsLeft = sec,
                        repCounter = rep
                    )
                    delay(1000L)
                }
                // Phase 2: Concentric (Subida)
                for (sec in conc downTo 1) {
                    _cadencePacer.value = CadencePacerState(
                        exerciseId = exercise.id,
                        phase = CadencePhase.CONCENTRIC,
                        phaseSecondsLeft = sec,
                        repCounter = rep
                    )
                    delay(1000L)
                }
                // Phase 3: Peak Contraction Hold (Pico de Contração)
                for (sec in peak downTo 1) {
                    _cadencePacer.value = CadencePacerState(
                        exerciseId = exercise.id,
                        phase = CadencePhase.PEAK,
                        phaseSecondsLeft = sec,
                        repCounter = rep
                    )
                    delay(1000L)
                }
                rep += 1
            }
        }
    }

    fun stopCadencePacer() {
        cadenceJob?.cancel()
        cadenceJob = null
        _cadencePacer.value = CadencePacerState()
    }

    fun finishActiveWorkout(
        heavyLegsFelt: Boolean,
        lymphaticCooldownDone: Boolean,
        notes: String?,
        onFinished: () -> Unit
    ) {
        val draft = _activeSession.value ?: return
        val workout = ProtocolCatalog.workoutById(draft.workoutId)
        val elapsedMin = (((System.currentTimeMillis() - draft.startedAtMillis) / 60000L).toInt()).coerceIn(1, 360)
        val setsCompleted = draft.sessionCompletedSets.values.sum().coerceAtLeast(1)
        var volume = 0.0
        workout.exercises.forEach { ex ->
            val done = draft.sessionCompletedSets[ex.id] ?: 0
            val w = draft.sessionWeights[ex.id] ?: 0.0
            val r = draft.sessionReps[ex.id] ?: ex.minReps
            if (done > 0 && w > 0.0) {
                volume += done * r * w
            }
        }
        val dateKey = SimpleDateFormat("yyyy-MM-dd", Locale.US).format(Date())
        val mode = _globalLocationMode.value

        viewModelScope.launch {
            val result = repository.logWorkoutSession(
                workoutId = workout.id,
                workoutTitle = "${workout.code} — ${workout.title}",
                locationMode = mode,
                dateKey = dateKey,
                durationMinutes = elapsedMin,
                setsCompleted = setsCompleted,
                totalVolumeKg = volume,
                heavyLegsFelt = heavyLegsFelt,
                activationDone = draft.activationDone,
                lymphaticCooldownDone = lymphaticCooldownDone,
                notes = notes
            )
            result.onSuccess {
                stopRestTimer()
                stopCadencePacer()
                _activeSession.value = null
                _snackbarMessage.value = "Treino concluído e salvo no seu histórico!"
                onFinished()
            }.onFailure {
                _snackbarMessage.value = "Erro ao registrar sessão. Tente novamente."
            }
        }
    }

    fun deleteSession(sessionId: String) {
        viewModelScope.launch {
            repository.deleteWorkoutSession(sessionId).onSuccess {
                _snackbarMessage.value = "Registro removido."
            }.onFailure {
                _snackbarMessage.value = "Erro ao remover registro."
            }
        }
    }

    fun consumeSnackbar() {
        _snackbarMessage.value = null
    }

    override fun onCleared() {
        super.onCleared()
        restTimerJob?.cancel()
        cadenceJob?.cancel()
    }

    private companion object {
        const val TAG = "WorkoutVM"
        const val STOP_TIMEOUT_MS = 5000L
    }
}
