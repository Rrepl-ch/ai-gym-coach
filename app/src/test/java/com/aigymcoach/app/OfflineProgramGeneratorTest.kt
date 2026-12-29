package com.aigymcoach.app

import com.aigymcoach.app.data.repository.OfflineProgramGenerator
import com.aigymcoach.app.domain.model.ExperienceLevel
import com.aigymcoach.app.domain.model.UserProfile
import com.aigymcoach.app.domain.model.UserSex
import com.aigymcoach.app.domain.model.WorkoutFormat
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test
import java.time.LocalDate

class OfflineProgramGeneratorTest {

    private fun testProfile(
        experience: ExperienceLevel = ExperienceLevel.INTERMEDIATE,
    ): UserProfile = UserProfile(
        sex = UserSex.MALE,
        experience = experience,
        trainingDays = listOf(1, 3, 5),
    )

    @Test
    fun `generateTrainingOffsets returns sorted offsets inside window matching training days`() {
        val trainingDays = listOf(1, 3, 5)
        val offsets = OfflineProgramGenerator.generateTrainingOffsets(trainingDays, weeks = 4)

        assertEquals(12, offsets.size)
        assertEquals(offsets.sorted(), offsets)
        assertTrue(offsets.all { it in 0 until 28 })

        val today = LocalDate.now()
        assertTrue(offsets.all { today.plusDays(it.toLong()).dayOfWeek.value in trainingDays })
    }

    @Test
    fun `generateTrainingOffsets falls back to default days when input is empty`() {
        val offsets = OfflineProgramGenerator.generateTrainingOffsets(emptyList(), weeks = 4)

        assertEquals(12, offsets.size)
        val today = LocalDate.now()
        assertTrue(offsets.all { today.plusDays(it.toLong()).dayOfWeek.value in listOf(1, 3, 5) })
    }

    @Test
    fun `generateFourWeekPlan covers four weeks with deload on week four`() {
        val plan = OfflineProgramGenerator.generateFourWeekPlan(profile = testProfile())

        assertEquals(12, plan.size)
        assertEquals(setOf(1, 2, 3, 4), plan.map { it.weekNumber }.toSet())
        assertTrue(plan.filter { it.weekNumber == 4 }.all { it.isDeload && it.format == WorkoutFormat.DELOAD })
        assertTrue(plan.filter { it.weekNumber < 4 }.none { it.isDeload })
    }

    @Test
    fun `generateFourWeekPlan produces non negative weights everywhere`() {
        val plan = OfflineProgramGenerator.generateFourWeekPlan(profile = testProfile())
        val exercises = plan.flatMap { it.exercises }

        assertTrue(exercises.isNotEmpty())
        assertTrue(exercises.all { it.targetWeightKg >= 0f })
    }

    @Test
    fun `generateFourWeekPlan increases loading weeks and reduces deload weight`() {
        val plan = OfflineProgramGenerator.generateFourWeekPlan(
            profile = testProfile(),
            baseWeights = mapOf("bench_press" to 100f),
        )
        val weightsByWeek = plan.mapNotNull { day ->
            day.exercises.firstOrNull { it.exerciseId == "bench_press" }?.let {
                day.weekNumber to it.targetWeightKg
            }
        }.toMap()

        assertEquals(4, weightsByWeek.size)
        assertTrue(weightsByWeek.getValue(1) < weightsByWeek.getValue(2))
        assertTrue(weightsByWeek.getValue(2) < weightsByWeek.getValue(3))
        assertTrue(weightsByWeek.getValue(4) < weightsByWeek.getValue(3))
    }

    @Test
    fun `upper lower lower day computes lunges and calf raises from squat base`() {
        val baseSquat = 120f
        val plan = OfflineProgramGenerator.generateFourWeekPlan(
            profile = testProfile(),
            startingFormat = WorkoutFormat.UPPER_LOWER,
            baseWeights = mapOf(
                "bench_press" to 100f,
                "barbell_squat" to baseSquat,
                "dumbbell_shoulder_press" to 30f,
                "seated_cable_row" to 80f,
            ),
        )

        val lowerDays = plan.filter { day -> day.exercises.any { it.exerciseId == "walking_lunges" } }
        assertTrue(lowerDays.isNotEmpty())

        val progressionByWeek = (1..4).associateWith { week ->
            if (week == 4) 0.72f else java.lang.Math.pow(1.025, (week - 1).toDouble()).toFloat()
        }
        lowerDays.forEach { day ->
            val progression = progressionByWeek.getValue(day.weekNumber)
            val lunges = day.exercises.first { it.exerciseId == "walking_lunges" }.targetWeightKg
            val calfRaise = day.exercises.first { it.exerciseId == "calf_raise" }.targetWeightKg

            assertEquals(OfflineProgramGenerator.roundTo2_5(baseSquat * progression * 0.5f), lunges, 0.001f)
            assertEquals(OfflineProgramGenerator.roundTo2_5(baseSquat * progression * 0.35f), calfRaise, 0.001f)
        }

        // Week 1 lower day with squat = 120 kg: lunges = 60 kg, calf raises = 42.5 kg.
        // OHP-based (30 kg) or row-based (80 kg) values would differ.
        val week1Lower = lowerDays.first { it.weekNumber == 1 }
        assertEquals(60f, week1Lower.exercises.first { it.exerciseId == "walking_lunges" }.targetWeightKg, 0.001f)
        assertEquals(42.5f, week1Lower.exercises.first { it.exerciseId == "calf_raise" }.targetWeightKg, 0.001f)
    }

    @Test
    fun `roundTo2_5 rounds to nearest step and keeps minimum`() {
        assertEquals(60f, OfflineProgramGenerator.roundTo2_5(60f), 0.001f)
        assertEquals(42.5f, OfflineProgramGenerator.roundTo2_5(42f), 0.001f)
        assertEquals(2.5f, OfflineProgramGenerator.roundTo2_5(1f), 0.001f)
        assertEquals(2.5f, OfflineProgramGenerator.roundTo2_5(0f), 0.001f)
    }
}
