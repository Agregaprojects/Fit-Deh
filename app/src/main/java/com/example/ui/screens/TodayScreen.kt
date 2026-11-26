package com.example.ui.screens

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
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Bolt
import androidx.compose.material.icons.filled.CheckCircle
import androidx.compose.material.icons.filled.FitnessCenter
import androidx.compose.material.icons.filled.Home
import androidx.compose.material.icons.filled.PlayArrow
import androidx.compose.material.icons.filled.PlayCircle
import androidx.compose.material.icons.filled.Shield
import androidx.compose.material.icons.automirrored.filled.TrendingUp
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.SegmentedButton
import androidx.compose.material3.SegmentedButtonDefaults
import androidx.compose.material3.SingleChoiceSegmentedButtonRow
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.example.data.ExerciseProgress
import com.example.data.LocationMode
import com.example.data.ProtocolCatalog
import com.example.data.ProtocolExercise
import com.example.data.WorkoutDay
import com.example.data.WorkoutSession
import com.example.ui.theme.WineDark
import com.example.ui.theme.WinePrimary
import java.util.Locale

@Composable
fun TodayScreen(
    selectedWorkoutId: String,
    globalLocationMode: LocationMode,
    hasActiveSessionForSelected: Boolean,
    progressMap: Map<String, ExerciseProgress>,
    recentSessions: List<WorkoutSession>,
    userName: String?,
    onSelectDay: (String) -> Unit,
    onChangeLocationMode: (LocationMode) -> Unit,
    onStartWorkout: (String) -> Unit,
    onOpenExerciseVideo: (ProtocolExercise, LocationMode) -> Unit
) {
    val selectedWorkout = ProtocolCatalog.workoutById(selectedWorkoutId)
    val completedWorkoutIdsThisWeek = recentSessions.take(7).map { it.workoutId }.toSet()
    val firstName = userName?.trim()?.substringBefore(" ")?.takeIf { it.isNotBlank() }

    Box(
        modifier = Modifier.fillMaxSize(),
        contentAlignment = Alignment.TopCenter
    ) {
        LazyColumn(
            modifier = Modifier
                .fillMaxSize()
                .widthIn(max = 680.dp),
            contentPadding = PaddingValues(horizontal = 20.dp, vertical = 16.dp),
            verticalArrangement = Arrangement.spacedBy(16.dp)
        ) {
            // Editorial greeting + Location mode toggle
            item {
                Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Column(modifier = Modifier.weight(1f)) {
                            Text(
                                text = "PROTOCOLO BAIXO IMPACTO",
                                style = MaterialTheme.typography.labelSmall,
                                color = MaterialTheme.colorScheme.primary
                            )
                            Spacer(Modifier.height(2.dp))
                            Text(
                                text = if (firstName != null) "Olá, $firstName" else "Sua Ficha Semanal",
                                style = MaterialTheme.typography.headlineLarge,
                                color = MaterialTheme.colorScheme.onBackground
                            )
                        }
                        Surface(
                            shape = RoundedCornerShape(14.dp),
                            color = MaterialTheme.colorScheme.secondaryContainer
                        ) {
                            Row(
                                modifier = Modifier.padding(horizontal = 10.dp, vertical = 6.dp),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(4.dp)
                            ) {
                                Icon(
                                    imageVector = Icons.Default.Shield,
                                    contentDescription = "Proteção ao lipedema",
                                    tint = MaterialTheme.colorScheme.secondary,
                                    modifier = Modifier.size(16.dp)
                                )
                                Text(
                                    text = "Zero Impacto",
                                    style = MaterialTheme.typography.labelMedium,
                                    color = MaterialTheme.colorScheme.onSecondaryContainer
                                )
                            }
                        }
                    }

                    // Global Gym vs Home mode switcher
                    SingleChoiceSegmentedButtonRow(
                        modifier = Modifier
                            .fillMaxWidth()
                            .testTag("global_location_toggle")
                    ) {
                        LocationMode.entries.forEachIndexed { index, mode ->
                            SegmentedButton(
                                selected = globalLocationMode == mode,
                                onClick = { onChangeLocationMode(mode) },
                                shape = SegmentedButtonDefaults.itemShape(
                                    index = index,
                                    count = LocationMode.entries.size
                                ),
                                icon = {
                                    Icon(
                                        imageVector = if (mode == LocationMode.GYM) Icons.Default.FitnessCenter else Icons.Default.Home,
                                        contentDescription = null,
                                        modifier = Modifier.size(18.dp)
                                    )
                                },
                                modifier = Modifier.testTag("mode_${mode.name.lowercase(Locale.ROOT)}_button")
                            ) {
                                Text(
                                    text = if (mode == LocationMode.GYM) "Na Academia" else "Em Casa",
                                    style = MaterialTheme.typography.labelLarge
                                )
                            }
                        }
                    }
                }
            }

            // 7-day weekly schedule strip
            item {
                LazyRow(
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    items(ProtocolCatalog.weeklyPlan, key = { it.id }) { day ->
                        DayPill(
                            day = day,
                            selected = day.id == selectedWorkout.id,
                            completedRecently = day.id in completedWorkoutIdsThisWeek,
                            onClick = { onSelectDay(day.id) }
                        )
                    }
                }
            }

            // Hero Wine Card for the selected workout day
            item {
                HeroWorkoutCard(
                    workout = selectedWorkout,
                    locationMode = globalLocationMode,
                    hasActiveSession = hasActiveSessionForSelected,
                    onStartWorkout = { onStartWorkout(selectedWorkout.id) }
                )
            }

            // Pre-workout activation card (when applicable)
            selectedWorkout.preWorkoutActivation?.let { activation ->
                item {
                    Surface(
                        shape = RoundedCornerShape(18.dp),
                        color = MaterialTheme.colorScheme.secondaryContainer.copy(alpha = 0.65f),
                        border = BorderStroke(1.dp, MaterialTheme.colorScheme.secondary.copy(alpha = 0.25f)),
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Column(modifier = Modifier.padding(16.dp)) {
                            Text(
                                text = "PRÉ-TREINO & ATIVAÇÃO",
                                style = MaterialTheme.typography.labelSmall,
                                color = MaterialTheme.colorScheme.secondary,
                                fontWeight = FontWeight.Bold
                            )
                            Spacer(Modifier.height(4.dp))
                            Text(
                                text = activation,
                                style = MaterialTheme.typography.bodyMedium,
                                color = MaterialTheme.colorScheme.onSecondaryContainer
                            )
                        }
                    }
                }
            }

            // Section heading for exercises
            item {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text(
                        text = if (globalLocationMode == LocationMode.GYM) {
                            "Exercícios da Ficha (${selectedWorkout.exercises.size})"
                        } else {
                            "Versão Adaptada para Casa (${selectedWorkout.exercises.size})"
                        },
                        style = MaterialTheme.typography.titleMedium,
                        color = MaterialTheme.colorScheme.onBackground
                    )
                    Text(
                        text = selectedWorkout.dayFull,
                        style = MaterialTheme.typography.labelMedium,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
            }

            // Preview cards for every exercise with Peak Contraction + in-app video trigger
            items(selectedWorkout.exercises, key = { it.id }) { exercise ->
                ExercisePreviewCard(
                    exercise = exercise,
                    locationMode = globalLocationMode,
                    savedProgress = progressMap[exercise.id],
                    onOpenVideo = { onOpenExerciseVideo(exercise, globalLocationMode) }
                )
            }

            // Bottom spacing
            item { Spacer(Modifier.height(20.dp)) }
        }
    }
}

@Composable
private fun DayPill(
    day: WorkoutDay,
    selected: Boolean,
    completedRecently: Boolean,
    onClick: () -> Unit
) {
    val bgColor = when {
        selected -> MaterialTheme.colorScheme.primary
        day.isLowerBodyFocus -> MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.55f)
        else -> MaterialTheme.colorScheme.surface
    }
    val textColor = when {
        selected -> MaterialTheme.colorScheme.onPrimary
        else -> MaterialTheme.colorScheme.onSurface
    }
    val subColor = when {
        selected -> MaterialTheme.colorScheme.onPrimary.copy(alpha = 0.85f)
        else -> MaterialTheme.colorScheme.onSurfaceVariant
    }

    Surface(
        shape = RoundedCornerShape(16.dp),
        color = bgColor,
        border = if (!selected) BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant) else null,
        modifier = Modifier
            .width(68.dp)
            .clip(RoundedCornerShape(16.dp))
            .clickable(onClick = onClick)
            .testTag("day_pill_${day.id}")
    ) {
        Column(
            modifier = Modifier.padding(vertical = 10.dp, horizontal = 6.dp),
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.spacedBy(4.dp)
        ) {
            Text(
                text = day.dayShort,
                style = MaterialTheme.typography.labelSmall,
                color = subColor,
                fontWeight = FontWeight.Bold
            )
            Text(
                text = when (day.id) {
                    "treino_a" -> "A"
                    "treino_b" -> "B"
                    "treino_c" -> "C"
                    "treino_d" -> "D"
                    "treino_e" -> "E"
                    "sabado" -> "Crd"
                    else -> "Rec"
                },
                style = MaterialTheme.typography.titleMedium,
                color = textColor,
                fontWeight = FontWeight.Bold
            )
            if (completedRecently) {
                Icon(
                    imageVector = Icons.Default.CheckCircle,
                    contentDescription = "Concluído recentemente",
                    tint = if (selected) MaterialTheme.colorScheme.onPrimary else MaterialTheme.colorScheme.secondary,
                    modifier = Modifier.size(14.dp)
                )
            } else {
                Box(
                    modifier = Modifier
                        .size(6.dp)
                        .clip(CircleShape)
                        .background(
                            if (day.isLowerBodyFocus) {
                                if (selected) Color.White.copy(alpha = 0.7f) else MaterialTheme.colorScheme.primary.copy(alpha = 0.5f)
                            } else Color.Transparent
                        )
                )
            }
        }
    }
}

@Composable
private fun HeroWorkoutCard(
    workout: WorkoutDay,
    locationMode: LocationMode,
    hasActiveSession: Boolean,
    onStartWorkout: () -> Unit
) {
    val gradient = Brush.linearGradient(
        colors = listOf(WinePrimary, WineDark)
    )

    Surface(
        shape = RoundedCornerShape(24.dp),
        color = Color.Transparent,
        modifier = Modifier.fillMaxWidth()
    ) {
        Box(
            modifier = Modifier
                .background(gradient)
                .padding(20.dp)
        ) {
            Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Surface(
                        shape = RoundedCornerShape(10.dp),
                        color = Color.White.copy(alpha = 0.16f)
                    ) {
                        Text(
                            text = "${workout.code.uppercase(Locale.ROOT)} • ${workout.dayFull.uppercase(Locale.ROOT)}",
                            style = MaterialTheme.typography.labelSmall,
                            color = Color.White,
                            modifier = Modifier.padding(horizontal = 10.dp, vertical = 5.dp)
                        )
                    }
                    Surface(
                        shape = RoundedCornerShape(10.dp),
                        color = if (locationMode == LocationMode.HOME) {
                            Color(0xFF93D4C5).copy(alpha = 0.25f)
                        } else {
                            Color.White.copy(alpha = 0.16f)
                        }
                    ) {
                        Row(
                            modifier = Modifier.padding(horizontal = 9.dp, vertical = 5.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(4.dp)
                        ) {
                            Icon(
                                imageVector = if (locationMode == LocationMode.GYM) Icons.Default.FitnessCenter else Icons.Default.Home,
                                contentDescription = null,
                                tint = Color.White,
                                modifier = Modifier.size(13.dp)
                            )
                            Text(
                                text = locationMode.labelPt,
                                style = MaterialTheme.typography.labelSmall,
                                color = Color.White
                            )
                        }
                    }
                }

                Text(
                    text = workout.title,
                    style = MaterialTheme.typography.headlineMedium,
                    color = Color.White
                )

                Text(
                    text = workout.vectorObjective,
                    style = MaterialTheme.typography.bodyMedium,
                    color = Color.White.copy(alpha = 0.88f)
                )

                Spacer(Modifier.height(4.dp))

                Button(
                    onClick = onStartWorkout,
                    shape = RoundedCornerShape(14.dp),
                    colors = ButtonDefaults.buttonColors(
                        containerColor = Color.White,
                        contentColor = WineDark
                    ),
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(50.dp)
                        .testTag("start_workout_button")
                ) {
                    Icon(
                        imageVector = Icons.Default.PlayArrow,
                        contentDescription = null,
                        modifier = Modifier.size(20.dp)
                    )
                    Spacer(Modifier.width(8.dp))
                    Text(
                        text = if (hasActiveSession) "Continuar Treino em Andamento" else "Iniciar ${workout.code}",
                        style = MaterialTheme.typography.labelLarge,
                        fontWeight = FontWeight.Bold
                    )
                }
            }
        }
    }
}

@Composable
private fun ExercisePreviewCard(
    exercise: ProtocolExercise,
    locationMode: LocationMode,
    savedProgress: ExerciseProgress?,
    onOpenVideo: () -> Unit
) {
    val displayTitle = if (locationMode == LocationMode.GYM) exercise.name else exercise.homeAdaptation.name
    val displayPeak = if (locationMode == LocationMode.GYM) {
        exercise.peakContractionDetail
    } else {
        exercise.homeAdaptation.peakContractionCue
    }

    Surface(
        shape = RoundedCornerShape(20.dp),
        color = MaterialTheme.colorScheme.surface,
        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
        modifier = Modifier
            .fillMaxWidth()
            .testTag("preview_card_${exercise.id}")
    ) {
        Column(
            modifier = Modifier.padding(16.dp),
            verticalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.Top
            ) {
                Row(
                    modifier = Modifier.weight(1f),
                    horizontalArrangement = Arrangement.spacedBy(10.dp),
                    verticalAlignment = Alignment.Top
                ) {
                    Surface(
                        shape = CircleShape,
                        color = MaterialTheme.colorScheme.primaryContainer,
                        modifier = Modifier.size(30.dp)
                    ) {
                        Box(contentAlignment = Alignment.Center) {
                            Text(
                                text = "${exercise.order}",
                                style = MaterialTheme.typography.labelMedium,
                                color = MaterialTheme.colorScheme.primary,
                                fontWeight = FontWeight.Bold
                            )
                        }
                    }
                    Column(modifier = Modifier.weight(1f)) {
                        Text(
                            text = displayTitle,
                            style = MaterialTheme.typography.titleMedium,
                            color = MaterialTheme.colorScheme.onSurface
                        )
                        Spacer(Modifier.height(2.dp))
                        Text(
                            text = "${exercise.setsRepsLabel}  •  ${exercise.cadenceLabel}",
                            style = MaterialTheme.typography.labelSmall,
                            color = MaterialTheme.colorScheme.primary
                        )
                        if (locationMode == LocationMode.HOME) {
                            Spacer(Modifier.height(4.dp))
                            Text(
                                text = "Em casa: ${exercise.homeAdaptation.equipment}",
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.secondary
                            )
                        }
                    }
                }
            }

            // Peak contraction highlight
            Surface(
                shape = RoundedCornerShape(14.dp),
                color = MaterialTheme.colorScheme.tertiaryContainer.copy(alpha = 0.75f),
                modifier = Modifier.fillMaxWidth()
            ) {
                Column(modifier = Modifier.padding(12.dp)) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(6.dp)
                    ) {
                        Icon(
                            imageVector = Icons.Default.Bolt,
                            contentDescription = null,
                            tint = MaterialTheme.colorScheme.tertiary,
                            modifier = Modifier.size(15.dp)
                        )
                        Text(
                            text = "PICO: ${exercise.peakContractionTitle}",
                            style = MaterialTheme.typography.labelMedium,
                            color = MaterialTheme.colorScheme.onTertiaryContainer,
                            fontWeight = FontWeight.Bold,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                    }
                    Spacer(Modifier.height(4.dp))
                    Text(
                        text = displayPeak,
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onTertiaryContainer
                    )
                }
            }

            // Footer row: last weight + ready-to-progress badge + watch in app button
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                if (savedProgress != null && savedProgress.lastWeightKg > 0.0) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(6.dp)
                    ) {
                        Text(
                            text = "Última: ${formatWeight(savedProgress.lastWeightKg)} kg",
                            style = MaterialTheme.typography.labelSmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                        if (savedProgress.readyToProgress) {
                            Surface(
                                shape = RoundedCornerShape(8.dp),
                                color = MaterialTheme.colorScheme.secondaryContainer
                            ) {
                                Row(
                                    modifier = Modifier.padding(horizontal = 6.dp, vertical = 2.dp),
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.spacedBy(3.dp)
                                ) {
                                    Icon(
                                        imageVector = Icons.AutoMirrored.Filled.TrendingUp,
                                        contentDescription = null,
                                        tint = MaterialTheme.colorScheme.secondary,
                                        modifier = Modifier.size(12.dp)
                                    )
                                    Text(
                                        text = "+2–5%",
                                        style = MaterialTheme.typography.labelSmall,
                                        color = MaterialTheme.colorScheme.onSecondaryContainer
                                    )
                                }
                            }
                        }
                    }
                } else {
                    Text(
                        text = "Descanso: ${exercise.category.restRangeLabel}",
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }

                TextButton(
                    onClick = onOpenVideo,
                    modifier = Modifier.testTag("watch_execution_${exercise.id}")
                ) {
                    Icon(
                        imageVector = Icons.Default.PlayCircle,
                        contentDescription = null,
                        modifier = Modifier.size(18.dp)
                    )
                    Spacer(Modifier.width(5.dp))
                    Text(
                        text = if (exercise.hasVideo) "Ver Execução" else "Ver Técnica",
                        style = MaterialTheme.typography.labelMedium
                    )
                }
            }
        }
    }
}

fun formatWeight(weight: Double): String {
    return if (weight % 1.0 == 0.0) weight.toInt().toString()
    else String.format(Locale.getDefault(), "%.1f", weight)
}
