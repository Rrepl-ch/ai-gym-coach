package com.aigymcoach.app

import com.aigymcoach.app.domain.model.ExerciseLogEntry
import com.aigymcoach.app.domain.model.PlannedExercise
import com.aigymcoach.app.domain.model.SetLogEntry
import com.aigymcoach.app.domain.model.WorkoutFormat
import com.aigymcoach.app.domain.model.WorkoutPlan
import com.aigymcoach.app.presentation.viewmodel.ActiveWorkoutState
import kotlinx.serialization.json.Json
import org.junit.Assert.assertEquals
import org.junit.Test

class ActiveWorkoutSerializationTest {

    private val json = Json

    @Test
    fun `active workout state survives JSON round trip`() {
        val startedAtMillis = 1_735_689_600_000L
        val state = ActiveWorkoutState(
            plan = WorkoutPlan(
                id = "plan-1",
                dateIso = "2025-01-15",
                mesocycleNumber = 1,
                weekNumber = 2,
                dayTitle = "Full Body",
                format = WorkoutFormat.FULL_BODY,
                exercises = listOf(
                    PlannedExercise(
                        exerciseId = "bench_press",
                        name = "Bench press",
                        primaryMuscle = "Chest",
                        sets = 3,
                        targetReps = "8-10",
                        targetWeightKg = 60f,
                        restSeconds = 90,
                    ),
                ),
            ),
            startedAtMillis = startedAtMillis,
            exerciseLogs = listOf(
                ExerciseLogEntry(
                    exerciseId = "bench_press",
                    exerciseName = "Bench press",
                    sets = listOf(
                        SetLogEntry(
                            setNumber = 1,
                            completed = true,
                            actualWeightKg = 60f,
                            actualReps = 10,
                        ),
                    ),
                ),
            ),
        )

        val encoded = json.encodeToString(ActiveWorkoutState.serializer(), state)
        val decoded = json.decodeFromString(ActiveWorkoutState.serializer(), encoded)

        assertEquals(state.plan.id, decoded.plan.id)
        assertEquals(state.exerciseLogs.size, decoded.exerciseLogs.size)
        assertEquals(startedAtMillis, decoded.startedAtMillis)
    }
}
