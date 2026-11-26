package com.example.ui.screens

import androidx.activity.compose.BackHandler
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.filled.Bolt
import androidx.compose.material.icons.filled.Check
import androidx.compose.material.icons.filled.CheckCircle
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.Edit
import androidx.compose.material.icons.filled.FitnessCenter
import androidx.compose.material.icons.filled.Home
import androidx.compose.material.icons.filled.PlayCircle
import androidx.compose.material.icons.filled.RadioButtonUnchecked
import androidx.compose.material.icons.filled.Stop
import androidx.compose.material.icons.filled.SwapHoriz
import androidx.compose.material.icons.filled.Timer
import androidx.compose.material.icons.automirrored.filled.TrendingUp
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Checkbox
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FilledTonalButton
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Surface
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.TopAppBar
import androidx.compose.material3.TopAppBarDefaults
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.unit.dp
import com.example.data.ExerciseProgress
import com.example.data.LocationMode
import com.example.data.ProtocolCatalog
import com.example.data.ProtocolExercise
import com.example.viewmodel.ActiveSessionDraft
import com.example.viewmodel.CadencePacerState
import com.example.viewmodel.CadencePhase
import com.example.viewmodel.RestTimerState
import java.util.Locale

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun WorkoutExecutionScreen(
    draft: ActiveSessionDraft,
    globalLocationMode: LocationMode,
    progressMap: Map<String, ExerciseProgress>,
    restTimer: RestTimerState,
    cadencePacer: CadencePacerState,
    onNavigateBack: () -> Unit,
    onToggleActivation: () -> Unit,
    onToggleExerciseLocation: (String) -> Unit,
    onToggleSet: (ProtocolExercise, Int) -> Unit,
    onSaveLoadAndReps: (ProtocolExercise, Double, Int, String?) -> Unit,
    onOpenVideo: (ProtocolExercise, LocationMode) -> Unit,
    onToggleCadencePacer: (ProtocolExercise) -> Unit,
    onStartRestTimer: (String, Int) -> Unit,
    onAddRestSeconds: (Int) -> Unit,
    onStopRestTimer: () -> Unit,
    onFinishWorkout: (heavyLegs: Boolean, lymphaticCooldown: Boolean, notes: String?) -> Unit
) {
    BackHandler { onNavigateBack() }

    val workout = ProtocolCatalog.workoutById(draft.workoutId)
    var editingExercise by remember { mutableStateOf<ProtocolExercise?>(null) }
    var showFinishDialog by remember { mutableStateOf(false) }

    val totalTargetSets = workout.exercises.sumOf { it.sets }.coerceAtLeast(1)
    val totalCompletedSets = workout.exercises.sumOf { draft.sessionCompletedSets[it.id] ?: 0 }
    val completionFraction = (totalCompletedSets.toFloat() / totalTargetSets.toFloat()).coerceIn(0f, 1f)

    Scaffold(
        topBar = {
            TopAppBar(
                title = {
                    Column {
                        Text(
                            text = "${workout.code} • ${totalCompletedSets}/${totalTargetSets} séries",
                            style = MaterialTheme.typography.titleMedium,
                            fontWeight = FontWeight.Bold
                        )
                        Text(
                            text = workout.subtitle,
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                },
                navigationIcon = {
                    IconButton(
                        onClick = onNavigateBack,
                        modifier = Modifier.testTag("back_from_workout_button")
                    ) {
                        Icon(
                            imageVector = Icons.AutoMirrored.Filled.ArrowBack,
                            contentDescription = "Voltar para a ficha"
                        )
                    }
                },
                actions = {
                    FilledTonalButton(
                        onClick = { showFinishDialog = true },
                        modifier = Modifier
                            .padding(end = 8.dp)
                            .testTag("open_finish_workout_button")
                    ) {
                        Text("Finalizar", style = MaterialTheme.typography.labelLarge)
                    }
                },
                colors = TopAppBarDefaults.topAppBarColors(
                    containerColor = MaterialTheme.colorScheme.surface
                )
            )
        },
        bottomBar = {
            AnimatedVisibility(visible = restTimer.isRunning || restTimer.finishedRecently) {
                RestTimerFloatingBar(
                    state = restTimer,
                    onAddSeconds = onAddRestSeconds,
                    onStop = onStopRestTimer
                )
            }
        }
    ) { innerPadding ->
        Box(
            modifier = Modifier
                .fillMaxSize()
                .padding(innerPadding),
            contentAlignment = Alignment.TopCenter
        ) {
            LazyColumn(
                modifier = Modifier
                    .fillMaxSize()
                    .widthIn(max = 680.dp),
                contentPadding = PaddingValues(horizontal = 18.dp, vertical = 14.dp),
                verticalArrangement = Arrangement.spacedBy(14.dp)
            ) {
                // Overall session progress bar
                item {
                    Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                        LinearProgressIndicator(
                            progress = { completionFraction },
                            modifier = Modifier
                                .fillMaxWidth()
                                .height(8.dp)
                                .clip(RoundedCornerShape(99.dp)),
                            color = MaterialTheme.colorScheme.primary,
                            trackColor = MaterialTheme.colorScheme.surfaceVariant
                        )
                        Text(
                            text = "Dica Lipedema: controle 3s na descida, segure o pico de contração e respeite o descanso entre séries.",
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                }

                // Pre-workout activation checklist
                workout.preWorkoutActivation?.let { activationText ->
                    item {
                        Surface(
                            shape = RoundedCornerShape(18.dp),
                            color = if (draft.activationDone) {
                                MaterialTheme.colorScheme.secondaryContainer
                            } else {
                                MaterialTheme.colorScheme.surface
                            },
                            border = BorderStroke(
                                1.dp,
                                if (draft.activationDone) MaterialTheme.colorScheme.secondary else MaterialTheme.colorScheme.outlineVariant
                            ),
                            modifier = Modifier
                                .fillMaxWidth()
                                .clip(RoundedCornerShape(18.dp))
                                .clickable(onClick = onToggleActivation)
                                .testTag("pre_workout_activation_card")
                        ) {
                            Row(
                                modifier = Modifier.padding(14.dp),
                                verticalAlignment = Alignment.Top,
                                horizontalArrangement = Arrangement.spacedBy(10.dp)
                            ) {
                                Icon(
                                    imageVector = if (draft.activationDone) Icons.Default.CheckCircle else Icons.Default.RadioButtonUnchecked,
                                    contentDescription = "Marcar ativação pré-treino",
                                    tint = MaterialTheme.colorScheme.secondary,
                                    modifier = Modifier.size(24.dp)
                                )
                                Column(modifier = Modifier.weight(1f)) {
                                    Text(
                                        text = if (draft.activationDone) "Ativação Pré-Treino Concluída" else "Checklist de Ativação Pré-Treino",
                                        style = MaterialTheme.typography.titleSmall,
                                        color = MaterialTheme.colorScheme.onSurface
                                    )
                                    Spacer(Modifier.height(3.dp))
                                    Text(
                                        text = activationText,
                                        style = MaterialTheme.typography.bodySmall,
                                        color = MaterialTheme.colorScheme.onSurfaceVariant
                                    )
                                }
                            }
                        }
                    }
                }

                // Exercise execution cards
                items(workout.exercises, key = { it.id }) { exercise ->
                    val effectiveMode = draft.perExerciseLocationOverride[exercise.id] ?: globalLocationMode
                    val completedSets = draft.sessionCompletedSets[exercise.id] ?: 0
                    val weightKg = draft.sessionWeights[exercise.id]
                        ?: progressMap[exercise.id]?.lastWeightKg
                        ?: 0.0
                    val reps = draft.sessionReps[exercise.id]
                        ?: progressMap[exercise.id]?.lastReps?.toInt()?.takeIf { it > 0 }
                        ?: exercise.minReps
                    val savedNotes = progressMap[exercise.id]?.notes
                    val isPacerRunningHere = cadencePacer.exerciseId == exercise.id

                    ActiveExerciseCard(
                        exercise = exercise,
                        locationMode = effectiveMode,
                        completedSets = completedSets,
                        currentWeightKg = weightKg,
                        currentReps = reps,
                        savedNotes = savedNotes,
                        isPacerActive = isPacerRunningHere,
                        cadencePacer = cadencePacer,
                        onToggleLocation = { onToggleExerciseLocation(exercise.id) },
                        onToggleSet = { setNumber -> onToggleSet(exercise, setNumber) },
                        onEditLoad = { editingExercise = exercise },
                        onOpenVideo = { onOpenVideo(exercise, effectiveMode) },
                        onToggleCadencePacer = { onToggleCadencePacer(exercise) },
                        onManualRestTimer = {
                            onStartRestTimer(exercise.name, exercise.category.defaultRestSeconds)
                        }
                    )
                }

                // Finish button at bottom of list
                item {
                    Button(
                        onClick = { showFinishDialog = true },
                        shape = RoundedCornerShape(16.dp),
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(54.dp)
                            .testTag("bottom_finish_workout_button")
                    ) {
                        Icon(Icons.Default.Check, contentDescription = null)
                        Spacer(Modifier.width(8.dp))
                        Text(
                            text = "Concluir ${workout.code} e Registrar Pós-Treino",
                            style = MaterialTheme.typography.labelLarge
                        )
                    }
                }

                item { Spacer(Modifier.height(24.dp)) }
            }
        }
    }

    // Dialog to edit weight (kg), reps, and notes
    editingExercise?.let { exercise ->
        val currentWeight = draft.sessionWeights[exercise.id]
            ?: progressMap[exercise.id]?.lastWeightKg
            ?: 0.0
        val currentReps = draft.sessionReps[exercise.id]
            ?: progressMap[exercise.id]?.lastReps?.toInt()?.takeIf { it > 0 }
            ?: exercise.minReps
        val currentNotes = progressMap[exercise.id]?.notes ?: ""

        EditLoadDialog(
            exercise = exercise,
            initialWeightKg = currentWeight,
            initialReps = currentReps,
            initialNotes = currentNotes,
            onDismiss = { editingExercise = null },
            onSave = { weight, reps, note ->
                onSaveLoadAndReps(exercise, weight, reps, note)
                editingExercise = null
            }
        )
    }

    // Finish workout & Lipedema post-workout check-in dialog
    if (showFinishDialog) {
        FinishWorkoutDialog(
            workoutTitle = "${workout.code} — ${workout.title}",
            isLowerBody = workout.isLowerBodyFocus,
            onDismiss = { showFinishDialog = false },
            onConfirm = { heavyLegs, cooldownDone, notes ->
                showFinishDialog = false
                onFinishWorkout(heavyLegs, cooldownDone, notes)
            }
        )
    }
}

@Composable
private fun ActiveExerciseCard(
    exercise: ProtocolExercise,
    locationMode: LocationMode,
    completedSets: Int,
    currentWeightKg: Double,
    currentReps: Int,
    savedNotes: String?,
    isPacerActive: Boolean,
    cadencePacer: CadencePacerState,
    onToggleLocation: () -> Unit,
    onToggleSet: (Int) -> Unit,
    onEditLoad: () -> Unit,
    onOpenVideo: () -> Unit,
    onToggleCadencePacer: () -> Unit,
    onManualRestTimer: () -> Unit
) {
    val allSetsDone = completedSets >= exercise.sets
    val title = if (locationMode == LocationMode.GYM) exercise.name else exercise.homeAdaptation.name
    val cue = if (locationMode == LocationMode.GYM) exercise.gymCue else exercise.homeAdaptation.executionCue
    val peakDetail = if (locationMode == LocationMode.GYM) {
        exercise.peakContractionDetail
    } else {
        exercise.homeAdaptation.peakContractionCue
    }
    val nextWeight = exercise.suggestedNextWeightKg(currentWeightKg)
    val showProgressionHint = allSetsDone && currentReps >= exercise.maxReps && nextWeight != null

    Surface(
        shape = RoundedCornerShape(22.dp),
        color = MaterialTheme.colorScheme.surface,
        border = BorderStroke(
            width = if (allSetsDone) 1.5.dp else 1.dp,
            color = if (allSetsDone) MaterialTheme.colorScheme.secondary else MaterialTheme.colorScheme.outlineVariant
        ),
        modifier = Modifier
            .fillMaxWidth()
            .testTag("active_exercise_${exercise.id}")
    ) {
        Column(
            modifier = Modifier.padding(16.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            // Header + Per-exercise Gym/Home swap button
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.Top
            ) {
                Column(modifier = Modifier.weight(1f)) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(6.dp)
                    ) {
                        Text(
                            text = "${exercise.order}.",
                            style = MaterialTheme.typography.titleMedium,
                            color = MaterialTheme.colorScheme.primary,
                            fontWeight = FontWeight.Bold
                        )
                        Text(
                            text = title,
                            style = MaterialTheme.typography.titleMedium,
                            color = MaterialTheme.colorScheme.onSurface
                        )
                    }
                    Spacer(Modifier.height(3.dp))
                    Text(
                        text = "${exercise.setsRepsLabel}  •  ${exercise.cadenceLabel}  •  Descanso ${exercise.category.restRangeLabel}",
                        style = MaterialTheme.typography.labelSmall,
                        color = MaterialTheme.colorScheme.primary
                    )
                }

                // Per-exercise mode switcher chip
                Surface(
                    shape = RoundedCornerShape(12.dp),
                    color = if (locationMode == LocationMode.HOME) {
                        MaterialTheme.colorScheme.secondaryContainer
                    } else {
                        MaterialTheme.colorScheme.surfaceVariant
                    },
                    modifier = Modifier
                        .clip(RoundedCornerShape(12.dp))
                        .clickable(onClick = onToggleLocation)
                        .testTag("swap_mode_${exercise.id}")
                ) {
                    Row(
                        modifier = Modifier.padding(horizontal = 10.dp, vertical = 7.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(4.dp)
                    ) {
                        Icon(
                            imageVector = if (locationMode == LocationMode.GYM) Icons.Default.FitnessCenter else Icons.Default.Home,
                            contentDescription = "Alternar modo academia ou casa",
                            modifier = Modifier.size(14.dp),
                            tint = if (locationMode == LocationMode.HOME) {
                                MaterialTheme.colorScheme.onSecondaryContainer
                            } else {
                                MaterialTheme.colorScheme.onSurfaceVariant
                            }
                        )
                        Text(
                            text = locationMode.labelPt,
                            style = MaterialTheme.typography.labelMedium,
                            color = if (locationMode == LocationMode.HOME) {
                                MaterialTheme.colorScheme.onSecondaryContainer
                            } else {
                                MaterialTheme.colorScheme.onSurfaceVariant
                            }
                        )
                        Icon(
                            imageVector = Icons.Default.SwapHoriz,
                            contentDescription = null,
                            modifier = Modifier.size(14.dp),
                            tint = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                }
            }

            if (locationMode == LocationMode.HOME) {
                Surface(
                    shape = RoundedCornerShape(10.dp),
                    color = MaterialTheme.colorScheme.secondaryContainer.copy(alpha = 0.65f)
                ) {
                    Text(
                        text = "Equipamento em casa: ${exercise.homeAdaptation.equipment}",
                        style = MaterialTheme.typography.labelMedium,
                        color = MaterialTheme.colorScheme.onSecondaryContainer,
                        modifier = Modifier.padding(horizontal = 10.dp, vertical = 6.dp)
                    )
                }
            }

            Text(
                text = cue,
                style = MaterialTheme.typography.bodyMedium,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )

            // Peak Contraction Box + Optional Interactive Cadence Pacer
            Surface(
                shape = RoundedCornerShape(16.dp),
                color = MaterialTheme.colorScheme.tertiaryContainer,
                border = BorderStroke(1.dp, MaterialTheme.colorScheme.tertiary.copy(alpha = 0.28f)),
                modifier = Modifier.fillMaxWidth()
            ) {
                Column(
                    modifier = Modifier.padding(14.dp),
                    verticalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(6.dp),
                            modifier = Modifier.weight(1f)
                        ) {
                            Icon(
                                imageVector = Icons.Default.Bolt,
                                contentDescription = null,
                                tint = MaterialTheme.colorScheme.tertiary,
                                modifier = Modifier.size(16.dp)
                            )
                            Text(
                                text = "PICO DE CONTRAÇÃO",
                                style = MaterialTheme.typography.labelSmall,
                                color = MaterialTheme.colorScheme.onTertiaryContainer,
                                fontWeight = FontWeight.Bold
                            )
                        }

                        if (exercise.eccentricSeconds > 0) {
                            Surface(
                                shape = RoundedCornerShape(10.dp),
                                color = if (isPacerActive) MaterialTheme.colorScheme.tertiary else MaterialTheme.colorScheme.surface,
                                modifier = Modifier
                                    .clip(RoundedCornerShape(10.dp))
                                    .clickable(onClick = onToggleCadencePacer)
                                    .testTag("cadence_pacer_${exercise.id}")
                            ) {
                                Row(
                                    modifier = Modifier.padding(horizontal = 10.dp, vertical = 5.dp),
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.spacedBy(4.dp)
                                ) {
                                    Icon(
                                        imageVector = if (isPacerActive) Icons.Default.Stop else Icons.Default.Timer,
                                        contentDescription = "Guia de cadência",
                                        tint = if (isPacerActive) MaterialTheme.colorScheme.onTertiary else MaterialTheme.colorScheme.tertiary,
                                        modifier = Modifier.size(14.dp)
                                    )
                                    Text(
                                        text = if (isPacerActive) "Parar Guia" else "Guiar Ritmo",
                                        style = MaterialTheme.typography.labelSmall,
                                        color = if (isPacerActive) MaterialTheme.colorScheme.onTertiary else MaterialTheme.colorScheme.onSurface
                                    )
                                }
                            }
                        }
                    }

                    Text(
                        text = exercise.peakContractionTitle,
                        style = MaterialTheme.typography.titleSmall,
                        color = MaterialTheme.colorScheme.onTertiaryContainer,
                        fontWeight = FontWeight.Bold
                    )
                    Text(
                        text = peakDetail,
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onTertiaryContainer
                    )

                    AnimatedVisibility(visible = isPacerActive) {
                        val isPeakNow = cadencePacer.phase == CadencePhase.PEAK
                        Surface(
                            shape = RoundedCornerShape(12.dp),
                            color = if (isPeakNow) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.surface,
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(top = 6.dp)
                        ) {
                            Row(
                                modifier = Modifier.padding(horizontal = 14.dp, vertical = 10.dp),
                                horizontalArrangement = Arrangement.SpaceBetween,
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Column {
                                    Text(
                                        text = "REP #${cadencePacer.repCounter}",
                                        style = MaterialTheme.typography.labelSmall,
                                        color = if (isPeakNow) MaterialTheme.colorScheme.onPrimary.copy(alpha = 0.8f) else MaterialTheme.colorScheme.onSurfaceVariant
                                    )
                                    Text(
                                        text = cadencePacer.phase.labelPt,
                                        style = MaterialTheme.typography.titleSmall,
                                        color = if (isPeakNow) MaterialTheme.colorScheme.onPrimary else MaterialTheme.colorScheme.onSurface,
                                        fontWeight = FontWeight.Bold
                                    )
                                }
                                Text(
                                    text = "${cadencePacer.phaseSecondsLeft}s",
                                    style = MaterialTheme.typography.headlineMedium,
                                    color = if (isPeakNow) MaterialTheme.colorScheme.onPrimary else MaterialTheme.colorScheme.primary
                                )
                            }
                        }
                    }
                }
            }

            // Interactive Set pills (minimum 48dp touch target)
            Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text(
                        text = "Séries concluídas ($completedSets/${exercise.sets})",
                        style = MaterialTheme.typography.labelLarge,
                        color = MaterialTheme.colorScheme.onSurface
                    )
                    TextButton(
                        onClick = onManualRestTimer,
                        contentPadding = PaddingValues(horizontal = 8.dp, vertical = 4.dp)
                    ) {
                        Icon(
                            imageVector = Icons.Default.Timer,
                            contentDescription = null,
                            modifier = Modifier.size(16.dp)
                        )
                        Spacer(Modifier.width(4.dp))
                        Text(
                            text = "Descanso ${exercise.category.defaultRestSeconds}s",
                            style = MaterialTheme.typography.labelMedium
                        )
                    }
                }

                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    for (setNumber in 1..exercise.sets) {
                        val isDone = setNumber <= completedSets
                        Surface(
                            shape = RoundedCornerShape(14.dp),
                            color = if (isDone) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.surfaceContainerLow,
                            border = if (!isDone) BorderStroke(1.dp, MaterialTheme.colorScheme.outline) else null,
                            modifier = Modifier
                                .weight(1f)
                                .height(48.dp)
                                .clip(RoundedCornerShape(14.dp))
                                .clickable { onToggleSet(setNumber) }
                                .testTag("set_${exercise.id}_$setNumber")
                        ) {
                            Box(contentAlignment = Alignment.Center) {
                                Row(
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.spacedBy(4.dp)
                                ) {
                                    if (isDone) {
                                        Icon(
                                            imageVector = Icons.Default.Check,
                                            contentDescription = "Série $setNumber concluída",
                                            tint = MaterialTheme.colorScheme.onPrimary,
                                            modifier = Modifier.size(16.dp)
                                        )
                                    }
                                    Text(
                                        text = "S$setNumber",
                                        style = MaterialTheme.typography.labelLarge,
                                        color = if (isDone) MaterialTheme.colorScheme.onPrimary else MaterialTheme.colorScheme.onSurface
                                    )
                                }
                            }
                        }
                    }
                }
            }

            // Progression hint banner if user hit top rep limit on all sets
            if (showProgressionHint && nextWeight != null) {
                Surface(
                    shape = RoundedCornerShape(12.dp),
                    color = MaterialTheme.colorScheme.secondaryContainer,
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Row(
                        modifier = Modifier.padding(10.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        Icon(
                            imageVector = Icons.AutoMirrored.Filled.TrendingUp,
                            contentDescription = null,
                            tint = MaterialTheme.colorScheme.secondary,
                            modifier = Modifier.size(18.dp)
                        )
                        Text(
                            text = "Limite atingido! Sugestão próxima semana (+2–5%): ${formatWeight(nextWeight)} kg",
                            style = MaterialTheme.typography.labelMedium,
                            color = MaterialTheme.colorScheme.onSecondaryContainer
                        )
                    }
                }
            }

            if (!savedNotes.isNullOrBlank()) {
                Text(
                    text = "Nota: $savedNotes",
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
            }

            // Action footer: Load/Reps button + Watch Execution in-app button
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                OutlinedButton(
                    onClick = onEditLoad,
                    shape = RoundedCornerShape(14.dp),
                    modifier = Modifier
                        .weight(1f)
                        .height(48.dp)
                        .testTag("edit_load_${exercise.id}")
                ) {
                    Icon(
                        imageVector = Icons.Default.Edit,
                        contentDescription = null,
                        modifier = Modifier.size(16.dp)
                    )
                    Spacer(Modifier.width(6.dp))
                    Text(
                        text = if (currentWeightKg > 0.0) {
                            "${formatWeight(currentWeightKg)} kg • ${currentReps}r"
                        } else {
                            "Anotar Carga"
                        },
                        style = MaterialTheme.typography.labelMedium
                    )
                }

                FilledTonalButton(
                    onClick = onOpenVideo,
                    shape = RoundedCornerShape(14.dp),
                    modifier = Modifier
                        .weight(1f)
                        .height(48.dp)
                        .testTag("active_video_${exercise.id}")
                ) {
                    Icon(
                        imageVector = Icons.Default.PlayCircle,
                        contentDescription = null,
                        modifier = Modifier.size(18.dp)
                    )
                    Spacer(Modifier.width(6.dp))
                    Text(
                        text = if (exercise.hasVideo) "Ver Execução" else "Ver Técnica",
                        style = MaterialTheme.typography.labelMedium
                    )
                }
            }
        }
    }
}

@Composable
private fun RestTimerFloatingBar(
    state: RestTimerState,
    onAddSeconds: (Int) -> Unit,
    onStop: () -> Unit
) {
    val minutes = state.remainingSeconds / 60
    val seconds = state.remainingSeconds % 60
    val formatted = String.format(Locale.US, "%02d:%02d", minutes, seconds)
    val progress = if (state.totalSeconds > 0) {
        state.remainingSeconds.toFloat() / state.totalSeconds.toFloat()
    } else 0f

    Surface(
        color = MaterialTheme.colorScheme.primary,
        contentColor = MaterialTheme.colorScheme.onPrimary,
        shadowElevation = 8.dp,
        modifier = Modifier
            .fillMaxWidth()
            .navigationBarsPadding()
            .testTag("rest_timer_bar")
    ) {
        Column {
            LinearProgressIndicator(
                progress = { progress.coerceIn(0f, 1f) },
                modifier = Modifier
                    .fillMaxWidth()
                    .height(3.dp),
                color = MaterialTheme.colorScheme.primaryContainer,
                trackColor = MaterialTheme.colorScheme.primary
            )
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 16.dp, vertical = 10.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween
            ) {
                Column(modifier = Modifier.weight(1f)) {
                    Text(
                        text = if (state.finishedRecently) "DESCANSO FINALIZADO" else "DESCANSO • ${state.exerciseName}",
                        style = MaterialTheme.typography.labelSmall,
                        color = MaterialTheme.colorScheme.onPrimary.copy(alpha = 0.85f),
                        maxLines = 1
                    )
                    Text(
                        text = if (state.finishedRecently) "Pronta para a próxima série!" else formatted,
                        style = MaterialTheme.typography.headlineSmall,
                        color = MaterialTheme.colorScheme.onPrimary
                    )
                }
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(4.dp)
                ) {
                    if (state.isRunning) {
                        TextButton(
                            onClick = { onAddSeconds(15) },
                            colors = ButtonDefaults.textButtonColors(contentColor = MaterialTheme.colorScheme.onPrimary)
                        ) {
                            Text("+15s", style = MaterialTheme.typography.labelLarge)
                        }
                    }
                    IconButton(onClick = onStop) {
                        Icon(
                            imageVector = Icons.Default.Close,
                            contentDescription = "Fechar cronômetro",
                            tint = MaterialTheme.colorScheme.onPrimary
                        )
                    }
                }
            }
        }
    }
}

@Composable
private fun EditLoadDialog(
    exercise: ProtocolExercise,
    initialWeightKg: Double,
    initialReps: Int,
    initialNotes: String,
    onDismiss: () -> Unit,
    onSave: (Double, Int, String?) -> Unit
) {
    var weightText by remember {
        mutableStateOf(if (initialWeightKg > 0.0) formatWeight(initialWeightKg) else "")
    }
    var repsText by remember { mutableStateOf(initialReps.toString()) }
    var notesText by remember { mutableStateOf(initialNotes) }

    val parsedWeight = weightText.replace(",", ".").toDoubleOrNull() ?: 0.0
    val suggestedNext = exercise.suggestedNextWeightKg(parsedWeight)

    AlertDialog(
        onDismissRequest = onDismiss,
        title = {
            Text(
                text = "Registrar Carga",
                style = MaterialTheme.typography.headlineSmall
            )
        },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
                Text(
                    text = "${exercise.name} (${exercise.setsRepsLabel})",
                    style = MaterialTheme.typography.bodyMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
                OutlinedTextField(
                    value = weightText,
                    onValueChange = { weightText = it.take(7) },
                    label = { Text("Carga atual (kg)") },
                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal),
                    singleLine = true,
                    modifier = Modifier
                        .fillMaxWidth()
                        .testTag("weight_input_field")
                )
                OutlinedTextField(
                    value = repsText,
                    onValueChange = { repsText = it.filter { ch -> ch.isDigit() }.take(3) },
                    label = { Text("Repetições limpas (meta ${exercise.minReps}–${exercise.maxReps})") },
                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                    singleLine = true,
                    modifier = Modifier
                        .fillMaxWidth()
                        .testTag("reps_input_field")
                )
                if (suggestedNext != null) {
                    Surface(
                        shape = RoundedCornerShape(12.dp),
                        color = MaterialTheme.colorScheme.secondaryContainer
                    ) {
                        Text(
                            text = "Regra +2% a 5%: ao bater ${exercise.maxReps} reps limpas com pico de contração, suba para ${formatWeight(suggestedNext)} kg.",
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSecondaryContainer,
                            modifier = Modifier.padding(10.dp)
                        )
                    }
                }
                OutlinedTextField(
                    value = notesText,
                    onValueChange = { notesText = it.take(280) },
                    label = { Text("Observação (opcional)") },
                    placeholder = { Text("Ex.: banco furo 3, miniband forte...") },
                    maxLines = 2,
                    modifier = Modifier.fillMaxWidth()
                )
            }
        },
        confirmButton = {
            Button(
                onClick = {
                    val w = weightText.replace(",", ".").toDoubleOrNull() ?: 0.0
                    val r = repsText.toIntOrNull() ?: exercise.minReps
                    onSave(w, r, notesText.trim().ifBlank { null })
                },
                modifier = Modifier.testTag("save_load_confirm_button")
            ) {
                Text("Salvar")
            }
        },
        dismissButton = {
            TextButton(onClick = onDismiss) {
                Text("Cancelar")
            }
        }
    )
}

@Composable
private fun FinishWorkoutDialog(
    workoutTitle: String,
    isLowerBody: Boolean,
    onDismiss: () -> Unit,
    onConfirm: (heavyLegs: Boolean, lymphaticCooldown: Boolean, notes: String?) -> Unit
) {
    var heavyLegs by remember { mutableStateOf(false) }
    var cooldownDone by remember { mutableStateOf(false) }
    var notes by remember { mutableStateOf("") }

    AlertDialog(
        onDismissRequest = onDismiss,
        title = {
            Text(
                text = "Finalizar Treino",
                style = MaterialTheme.typography.headlineSmall
            )
        },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
                Text(
                    text = workoutTitle,
                    style = MaterialTheme.typography.titleSmall,
                    color = MaterialTheme.colorScheme.primary
                )
                if (isLowerBody) {
                    Surface(
                        shape = RoundedCornerShape(14.dp),
                        color = MaterialTheme.colorScheme.secondaryContainer.copy(alpha = 0.7f)
                    ) {
                        Column(
                            modifier = Modifier.padding(12.dp),
                            verticalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            Text(
                                text = "Check-in Pós-Treino (Lipedema)",
                                style = MaterialTheme.typography.labelLarge,
                                color = MaterialTheme.colorScheme.onSecondaryContainer
                            )
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.SpaceBetween,
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Text(
                                    text = "Sentiu sensação de peso nas pernas?",
                                    style = MaterialTheme.typography.bodySmall,
                                    modifier = Modifier.weight(1f)
                                )
                                Switch(
                                    checked = heavyLegs,
                                    onCheckedChange = { heavyLegs = it }
                                )
                            }
                            Row(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .clickable { cooldownDone = !cooldownDone },
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Checkbox(
                                    checked = cooldownDone,
                                    onCheckedChange = { cooldownDone = it }
                                )
                                Text(
                                    text = "Fiz 10 min de caminhada leve/bike ou elevação de pernas",
                                    style = MaterialTheme.typography.bodySmall
                                )
                            }
                            if (heavyLegs && !cooldownDone) {
                                Text(
                                    text = "Recomendação da ficha: finalize com 10 min de caminhada plana leve ou bike sem carga, hidrate-se e eleve as pernas em casa.",
                                    style = MaterialTheme.typography.bodySmall,
                                    color = MaterialTheme.colorScheme.secondary,
                                    fontWeight = FontWeight.Medium
                                )
                            }
                        }
                    }
                }
                OutlinedTextField(
                    value = notes,
                    onValueChange = { notes = it.take(360) },
                    label = { Text("Como foi o treino? (opcional)") },
                    maxLines = 3,
                    modifier = Modifier.fillMaxWidth()
                )
            }
        },
        confirmButton = {
            Button(
                onClick = { onConfirm(heavyLegs, cooldownDone, notes.trim().ifBlank { null }) },
                modifier = Modifier.testTag("confirm_finish_workout_button")
            ) {
                Text("Salvar no Histórico")
            }
        },
        dismissButton = {
            TextButton(onClick = onDismiss) {
                Text("Continuar treinando")
            }
        }
    )
}
