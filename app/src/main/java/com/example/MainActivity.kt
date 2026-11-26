package com.example

import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.padding
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.TrendingUp
import androidx.compose.material.icons.automirrored.outlined.TrendingUp
import androidx.compose.material.icons.filled.FitnessCenter
import androidx.compose.material.icons.filled.PlayCircle
import androidx.compose.material.icons.outlined.FitnessCenter
import androidx.compose.material.icons.outlined.PlayCircle
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.NavigationBar
import androidx.compose.material3.NavigationBarItem
import androidx.compose.material3.NavigationRail
import androidx.compose.material3.NavigationRailItem
import androidx.compose.material3.Scaffold
import androidx.compose.material3.SnackbarHost
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.key
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.unit.dp
import androidx.credentials.CredentialManager
import androidx.lifecycle.ViewModelProvider.AndroidViewModelFactory.Companion.APPLICATION_KEY
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewmodel.compose.viewModel
import androidx.lifecycle.viewmodel.initializer
import androidx.lifecycle.viewmodel.viewModelFactory
import com.example.auth.signOutUser
import com.example.data.LocationMode
import com.example.data.ProtocolExercise
import com.example.data.WorkoutRepository
import com.example.ui.components.InAppExecutionVideoSheet
import com.example.ui.screens.AuthScreen
import com.example.ui.screens.ProgressAndProtocolScreen
import com.example.ui.screens.TodayScreen
import com.example.ui.screens.VideoLibraryScreen
import com.example.ui.screens.WorkoutExecutionScreen
import com.example.ui.theme.VetorFitTheme
import com.example.viewmodel.UiState
import com.example.viewmodel.WorkoutViewModel
import com.google.firebase.Firebase
import com.google.firebase.auth.FirebaseAuth
import com.google.firebase.auth.auth
import com.google.firebase.firestore.FirebaseFirestore

class MainActivity : ComponentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge()
        setContent {
            VetorFitTheme {
                VetorFitRoot()
            }
        }
    }
}

private enum class BottomTab(
    val label: String,
    val selectedIcon: ImageVector,
    val unselectedIcon: ImageVector,
    val testTag: String
) {
    TODAY("Ficha", Icons.Filled.FitnessCenter, Icons.Outlined.FitnessCenter, "nav_tab_today"),
    VIDEOS("Execução", Icons.Filled.PlayCircle, Icons.Outlined.PlayCircle, "nav_tab_videos"),
    PROGRESS("Progresso", Icons.AutoMirrored.Filled.TrendingUp, Icons.AutoMirrored.Outlined.TrendingUp, "nav_tab_progress")
}

@Composable
private fun VetorFitRoot() {
    var currentUser by remember { mutableStateOf(Firebase.auth.currentUser) }

    DisposableEffect(Unit) {
        val listener = FirebaseAuth.AuthStateListener { auth ->
            currentUser = auth.currentUser
        }
        Firebase.auth.addAuthStateListener(listener)
        onDispose { Firebase.auth.removeAuthStateListener(listener) }
    }

    val user = currentUser
    if (user == null) {
        AuthScreen(onAuthSuccess = { currentUser = Firebase.auth.currentUser })
    } else {
        key(user.uid) {
            AuthenticatedVetorFitApp(
                currentUserId = user.uid,
                userName = user.displayName,
                userEmail = user.email
            )
        }
    }
}

@Composable
private fun AuthenticatedVetorFitApp(
    currentUserId: String,
    userName: String?,
    userEmail: String?
) {
    val context = LocalContext.current
    val scope = rememberCoroutineScope()
    val credentialManager = remember(context) { CredentialManager.create(context) }

    val viewModel: WorkoutViewModel = viewModel(
        key = currentUserId,
        factory = viewModelFactory {
            initializer {
                val app = checkNotNull(this[APPLICATION_KEY]) {
                    "APPLICATION_KEY ausente em CreationExtras"
                }
                val databaseId = app.getString(R.string.firestore_database_id)
                val db = FirebaseFirestore.getInstance(databaseId)
                WorkoutViewModel(
                    repository = WorkoutRepository(db),
                    currentUserId = currentUserId,
                    initialDisplayName = userName
                )
            }
        }
    )

    val selectedWorkoutId by viewModel.selectedWorkoutId.collectAsStateWithLifecycle()
    val globalLocationMode by viewModel.globalLocationMode.collectAsStateWithLifecycle()
    val activeSession by viewModel.activeSession.collectAsStateWithLifecycle()
    val restTimer by viewModel.restTimer.collectAsStateWithLifecycle()
    val cadencePacer by viewModel.cadencePacer.collectAsStateWithLifecycle()
    val progressState by viewModel.exerciseProgressState.collectAsStateWithLifecycle()
    val sessionsState by viewModel.sessionsState.collectAsStateWithLifecycle()
    val snackbarMessage by viewModel.snackbarMessage.collectAsStateWithLifecycle()

    val progressMap = (progressState as? UiState.Success)?.data ?: emptyMap()
    val sessionsList = (sessionsState as? UiState.Success)?.data ?: emptyList()

    var currentTab by rememberSaveable { mutableStateOf(BottomTab.TODAY) }
    var isInActiveWorkoutScreen by rememberSaveable { mutableStateOf(false) }
    var videoSheetRequest by remember { mutableStateOf<Pair<ProtocolExercise, LocationMode>?>(null) }

    val snackbarHostState = remember { SnackbarHostState() }
    LaunchedEffect(snackbarMessage) {
        snackbarMessage?.let { msg ->
            snackbarHostState.showSnackbar(msg)
            viewModel.consumeSnackbar()
        }
    }

    if (isInActiveWorkoutScreen && activeSession != null) {
        WorkoutExecutionScreen(
            draft = activeSession!!,
            globalLocationMode = globalLocationMode,
            progressMap = progressMap,
            restTimer = restTimer,
            cadencePacer = cadencePacer,
            onNavigateBack = { isInActiveWorkoutScreen = false },
            onToggleActivation = { viewModel.togglePreWorkoutActivation() },
            onToggleExerciseLocation = { exId -> viewModel.toggleExerciseLocation(exId) },
            onToggleSet = { ex, setNum -> viewModel.toggleSetCompletion(ex, setNum) },
            onSaveLoadAndReps = { ex, w, r, notes ->
                viewModel.saveExerciseLoadAndReps(ex, w, r, notes)
            },
            onOpenVideo = { ex, mode -> videoSheetRequest = ex to mode },
            onToggleCadencePacer = { ex -> viewModel.toggleCadencePacer(ex) },
            onStartRestTimer = { name, sec -> viewModel.startRestTimer(name, sec) },
            onAddRestSeconds = { delta -> viewModel.addRestSeconds(delta) },
            onStopRestTimer = { viewModel.stopRestTimer() },
            onFinishWorkout = { heavyLegs, cooldown, notes ->
                viewModel.finishActiveWorkout(
                    heavyLegsFelt = heavyLegs,
                    lymphaticCooldownDone = cooldown,
                    notes = notes,
                    onFinished = {
                        isInActiveWorkoutScreen = false
                        currentTab = BottomTab.PROGRESS
                    }
                )
            }
        )
    } else {
        BoxWithConstraints(modifier = Modifier.fillMaxSize()) {
            val useNavigationRail = maxWidth >= 600.dp

            Scaffold(
                containerColor = MaterialTheme.colorScheme.background,
                snackbarHost = { SnackbarHost(snackbarHostState) },
                bottomBar = {
                    if (!useNavigationRail) {
                        NavigationBar(
                            containerColor = MaterialTheme.colorScheme.surface
                        ) {
                            BottomTab.entries.forEach { tab ->
                                val selected = currentTab == tab
                                NavigationBarItem(
                                    selected = selected,
                                    onClick = { currentTab = tab },
                                    icon = {
                                        Icon(
                                            imageVector = if (selected) tab.selectedIcon else tab.unselectedIcon,
                                            contentDescription = tab.label
                                        )
                                    },
                                    label = { Text(tab.label) },
                                    modifier = Modifier.testTag(tab.testTag)
                                )
                            }
                        }
                    }
                }
            ) { innerPadding ->
                Row(
                    modifier = Modifier
                        .fillMaxSize()
                        .padding(innerPadding)
                ) {
                    if (useNavigationRail) {
                        NavigationRail(
                            containerColor = MaterialTheme.colorScheme.surface
                        ) {
                            BottomTab.entries.forEach { tab ->
                                val selected = currentTab == tab
                                NavigationRailItem(
                                    selected = selected,
                                    onClick = { currentTab = tab },
                                    icon = {
                                        Icon(
                                            imageVector = if (selected) tab.selectedIcon else tab.unselectedIcon,
                                            contentDescription = tab.label
                                        )
                                    },
                                    label = { Text(tab.label) },
                                    modifier = Modifier.testTag(tab.testTag)
                                )
                            }
                        }
                    }

                    Box(modifier = Modifier.weight(1f)) {
                        when (currentTab) {
                            BottomTab.TODAY -> TodayScreen(
                                selectedWorkoutId = selectedWorkoutId,
                                globalLocationMode = globalLocationMode,
                                hasActiveSessionForSelected = activeSession?.workoutId == selectedWorkoutId,
                                progressMap = progressMap,
                                recentSessions = sessionsList,
                                userName = userName,
                                onSelectDay = { viewModel.selectWorkoutDay(it) },
                                onChangeLocationMode = { viewModel.setGlobalLocationMode(it) },
                                onStartWorkout = { workoutId ->
                                    viewModel.startWorkout(workoutId)
                                    isInActiveWorkoutScreen = true
                                },
                                onOpenExerciseVideo = { ex, mode -> videoSheetRequest = ex to mode }
                            )

                            BottomTab.VIDEOS -> VideoLibraryScreen(
                                globalLocationMode = globalLocationMode,
                                onOpenExerciseVideo = { ex, mode -> videoSheetRequest = ex to mode }
                            )

                            BottomTab.PROGRESS -> ProgressAndProtocolScreen(
                                sessions = sessionsList,
                                progressMap = progressMap,
                                userName = userName,
                                userEmail = userEmail,
                                onDeleteSession = { viewModel.deleteSession(it) },
                                onSignOut = {
                                    viewModel.closeActiveWorkout()
                                    signOutUser(credentialManager, scope)
                                }
                            )
                        }
                    }
                }
            }
        }
    }

    // Shared in-app video & technique modal sheet
    videoSheetRequest?.let { (exercise, mode) ->
        InAppExecutionVideoSheet(
            exercise = exercise,
            initialMode = mode,
            onDismiss = { videoSheetRequest = null }
        )
    }
}
