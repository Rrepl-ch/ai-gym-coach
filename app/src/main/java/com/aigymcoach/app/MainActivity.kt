package com.aigymcoach.app

import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.padding
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ShowChart
import androidx.compose.material.icons.filled.CalendarMonth
import androidx.compose.material.icons.filled.FitnessCenter
import androidx.compose.material.icons.filled.Person
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.Icon
import androidx.compose.material3.NavigationBar
import androidx.compose.material3.NavigationBarItem
import androidx.compose.material3.NavigationBarItemDefaults
import androidx.compose.material3.Scaffold
import androidx.compose.material3.SnackbarHost
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.unit.dp
import com.aigymcoach.app.presentation.components.CoachCornerOverlay
import com.aigymcoach.app.presentation.components.CoachDetailDialog
import com.aigymcoach.app.presentation.components.ExerciseMediaSheet
import com.aigymcoach.app.presentation.components.PhotoCheckInSheet
import com.aigymcoach.app.presentation.components.UpdateDialog
import com.aigymcoach.app.presentation.screens.FinishWorkoutSheet
import com.aigymcoach.app.presentation.screens.OnboardingScreen
import com.aigymcoach.app.presentation.screens.PlanScreen
import com.aigymcoach.app.presentation.screens.ProfileScreen
import com.aigymcoach.app.presentation.screens.ProgressScreen
import com.aigymcoach.app.presentation.screens.TodayScreen
import com.aigymcoach.app.presentation.theme.AiGymCoachTheme
import com.aigymcoach.app.presentation.theme.CoachTheme
import com.aigymcoach.app.presentation.viewmodel.MainViewModel
import org.koin.androidx.viewmodel.ext.android.viewModel

private enum class MainTab(val label: String, val icon: ImageVector) {
    TODAY("Сегодня", Icons.Default.FitnessCenter),
    PLAN("План", Icons.Default.CalendarMonth),
    PROGRESS("Прогресс", Icons.AutoMirrored.Filled.ShowChart),
    PROFILE("Профиль", Icons.Default.Person),
}

class MainActivity : ComponentActivity() {

    private val viewModel: MainViewModel by viewModel()

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        setContent {
            val state by viewModel.uiState.collectAsState()
            AiGymCoachTheme(mode = state.themeMode) {
                AiGymCoachRoot(viewModel = viewModel)
            }
        }
    }
}

@Composable
private fun AiGymCoachRoot(viewModel: MainViewModel) {
    val state by viewModel.uiState.collectAsState()
    val coachBubble by viewModel.coachBubble.collectAsState()
    val activeWorkout by viewModel.activeWorkout.collectAsState()
    val calibrationTests by viewModel.calibrationTests.collectAsState()
    val selectedExercise by viewModel.selectedExercise.collectAsState()
    val showCoachDetail by viewModel.showCoachDetailDialog.collectAsState()
    val showPhotoSheet by viewModel.showPhotoSheet.collectAsState()
    val showFinishSheet by viewModel.showFinishSheet.collectAsState()
    val visionWarning by viewModel.visionWarning.collectAsState()
    val connectionStatus by viewModel.connectionStatus.collectAsState()
    val updateState by viewModel.updateState.collectAsState()
    val isBusy by viewModel.isBusy.collectAsState()

    val c = CoachTheme.colors
    val snackbarHostState = remember { SnackbarHostState() }
    var currentTab by rememberSaveable { mutableStateOf(MainTab.TODAY) }
    var forceOnboarding by rememberSaveable { mutableStateOf(false) }
    var onboardingInitialStep by rememberSaveable { mutableStateOf(0) }

    LaunchedEffect(Unit) {
        viewModel.events.collect { msg ->
            snackbarHostState.showSnackbar(msg)
        }
    }

    if (!state.isReady) {
        Box(
            modifier = Modifier.fillMaxSize(),
            contentAlignment = Alignment.Center,
        ) {
            CircularProgressIndicator(color = c.accent)
        }
        return
    }

    val needsOnboarding = forceOnboarding || !state.profile.onboardingCompleted

    Scaffold(
        containerColor = c.background,
        snackbarHost = { SnackbarHost(snackbarHostState) },
        bottomBar = {
            if (!needsOnboarding) {
                NavigationBar(
                    containerColor = c.surface,
                    tonalElevation = 0.dp,
                ) {
                    MainTab.entries.forEach { tab ->
                        NavigationBarItem(
                            selected = currentTab == tab,
                            onClick = { currentTab = tab },
                            icon = { Icon(tab.icon, contentDescription = tab.label) },
                            label = { Text(tab.label) },
                            colors = NavigationBarItemDefaults.colors(
                                selectedIconColor = c.accent,
                                selectedTextColor = c.accent,
                                unselectedIconColor = c.textMuted,
                                unselectedTextColor = c.textMuted,
                                indicatorColor = c.accentSoft,
                            ),
                        )
                    }
                }
            }
        },
    ) { innerPadding ->
        Box(
            modifier = Modifier
                .fillMaxSize()
                .padding(innerPadding),
        ) {
            if (needsOnboarding) {
                OnboardingScreen(
                    initialProfile = state.profile,
                    calibrationTests = calibrationTests,
                    initialStep = onboardingInitialStep,
                    isBusy = isBusy,
                    onSwitchTheme = viewModel::switchThemeMode,
                    onPrepareCalibration = viewModel::prepareCalibration,
                    onSkipCalibration = { profile ->
                        viewModel.skipCalibration(profile) {
                            forceOnboarding = false
                            onboardingInitialStep = 0
                            currentTab = MainTab.TODAY
                        }
                    },
                    onSubmitCalibration = { profile, results ->
                        viewModel.submitCalibration(profile, results) {
                            forceOnboarding = false
                            onboardingInitialStep = 0
                            currentTab = MainTab.TODAY
                        }
                    },
                )
            } else {
                when (currentTab) {
                    MainTab.TODAY -> TodayScreen(
                        state = state,
                        activeWorkout = activeWorkout,
                        isBusy = isBusy,
                        onStartWorkout = viewModel::startWorkout,
                        onCancelWorkout = viewModel::cancelWorkout,
                        onToggleSet = viewModel::toggleSetComplete,
                        onUpdateSetValues = viewModel::updateSetValues,
                        onToggleExerciseTag = viewModel::toggleExerciseTag,
                        onUpdateExerciseNote = viewModel::updateExerciseNote,
                        onStopRestTimer = viewModel::stopRestTimer,
                        onOpenFinishSheet = viewModel::openFinishSheet,
                        onOpenPhotoSheet = viewModel::openPhotoSheet,
                        onOpenExerciseMedia = { ex ->
                            viewModel.openExerciseMedia(
                                ex.exerciseId,
                                ex.name,
                                ex.primaryMuscle,
                                ex.secondaryMuscles,
                            )
                        },
                        onMoveNextWorkoutToToday = viewModel::moveNextWorkoutToToday,
                        onRefreshRestTip = viewModel::refreshRestDayTip,
                        onOpenCalibration = {
                            viewModel.prepareCalibration(state.profile)
                            onboardingInitialStep = 1
                            forceOnboarding = true
                        },
                    )

                    MainTab.PLAN -> PlanScreen(
                        state = state,
                        isBusy = isBusy,
                        onGenerateNextMesocycle = viewModel::generateNextMesocycle,
                        onStartWorkout = { plan -> viewModel.startWorkout(plan) },
                        onOpenExerciseMedia = { ex ->
                            viewModel.openExerciseMedia(
                                ex.exerciseId,
                                ex.name,
                                ex.primaryMuscle,
                                ex.secondaryMuscles,
                            )
                        },
                    )

                    MainTab.PROGRESS -> ProgressScreen(
                        state = state,
                        onOpenPhotoSheet = viewModel::openPhotoSheet,
                        onDeletePhotoCheckIn = { viewModel.deletePhotoCheckIn(it) },
                    )

                    MainTab.PROFILE -> ProfileScreen(
                        state = state,
                        connectionStatus = connectionStatus,
                        updateState = updateState,
                        isBusy = isBusy,
                        onSwitchTheme = viewModel::switchThemeMode,
                        onSetDeferredIcon = viewModel::setDeferredIconApply,
                        onSaveProfile = viewModel::saveProfile,
                        onSaveLlmSettings = viewModel::saveLlmSettings,
                        onTestConnection = viewModel::testLlmConnection,
                        onSyncExercises = viewModel::syncExerciseDatabase,
                        onRecalibrate = {
                            viewModel.prepareCalibration(state.profile)
                            onboardingInitialStep = 1
                            forceOnboarding = true
                        },
                        onSyncQueueNow = viewModel::syncPendingQueueNow,
                        onCheckUpdates = viewModel::checkForUpdates,
                    )
                }

                CoachCornerOverlay(
                    state = coachBubble,
                    themeMode = state.themeMode,
                    onToggleExpand = viewModel::toggleCoachBubble,
                    onOpenDetail = viewModel::openCoachDetail,
                    onOpenPhotoCheckIn = viewModel::openPhotoSheet,
                    modifier = Modifier.align(Alignment.BottomEnd),
                )
            }
        }
    }

    selectedExercise?.let { ex ->
        ExerciseMediaSheet(
            exercise = ex,
            onDismiss = viewModel::closeExerciseMedia,
        )
    }

    if (showCoachDetail) {
        CoachDetailDialog(
            state = coachBubble,
            themeMode = state.themeMode,
            onDismiss = viewModel::closeCoachDetail,
            onOpenPhotoCheckIn = viewModel::openPhotoSheet,
        )
    }

    if (showPhotoSheet) {
        PhotoCheckInSheet(
            themeMode = state.themeMode,
            currentWeightKg = state.profile.weightKg,
            isBusy = isBusy,
            onDismiss = viewModel::closePhotoSheet,
            onSubmit = viewModel::submitPhotoCheckIn,
        )
    }

    if (showFinishSheet) {
        FinishWorkoutSheet(
            onDismiss = viewModel::closeFinishSheet,
            onConfirm = viewModel::finishActiveWorkout,
        )
    }

    visionWarning?.let { warning ->
        AlertDialog(
            onDismissRequest = viewModel::dismissVisionWarning,
            containerColor = c.surface,
            shape = c.cardShape,
            title = { Text("Модель без Vision", color = c.textPrimary) },
            text = { Text(warning, color = c.textSecondary) },
            confirmButton = {
                TextButton(onClick = {
                    viewModel.dismissVisionWarning()
                    currentTab = MainTab.PROFILE
                }) {
                    Text("Настройки", color = c.accent)
                }
            },
            dismissButton = {
                TextButton(onClick = viewModel::dismissVisionWarning) {
                    Text("Закрыть", color = c.textSecondary)
                }
            },
        )
    }

    UpdateDialog(
        state = updateState,
        onDownload = viewModel::downloadUpdate,
        onInstall = viewModel::installUpdate,
        onDismiss = viewModel::dismissUpdateDialog,
    )
}
