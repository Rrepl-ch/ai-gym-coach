package com.aigymcoach.app

import com.aigymcoach.app.core.util.WorkoutCsvExporter
import com.aigymcoach.app.domain.model.ExerciseLogEntry
import com.aigymcoach.app.domain.model.SetLogEntry
import com.aigymcoach.app.domain.model.WorkoutFormat
import com.aigymcoach.app.domain.model.WorkoutLog
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test

class WorkoutCsvExporterTest {

    private val header = "date,day,format,duration_minutes,rpe,wellbeing,comment"
    private val detailedHeader =
        "date,day,format,duration_minutes,rpe,wellbeing,comment,exercise,set,weight,reps,completed"

    private fun log(
        dateIso: String = "2025-01-15",
        dayTitle: String = "База A",
        format: WorkoutFormat = WorkoutFormat.FULL_BODY,
        durationMinutes: Int = 60,
        rpe: Int = 8,
        wellbeing: Int = 7,
        comment: String = "",
        exercises: List<ExerciseLogEntry> = emptyList(),
    ): WorkoutLog = WorkoutLog(
        id = "log-1",
        planId = "plan-1",
        dateIso = dateIso,
        dayTitle = dayTitle,
        format = format,
        durationMinutes = durationMinutes,
        rpe = rpe,
        wellbeing = wellbeing,
        comment = comment,
        totalVolumeKg = 1500f,
        exercises = exercises,
    )

    @Test
    fun `toCsv with empty list returns header only`() {
        assertEquals(header, WorkoutCsvExporter.toCsv(emptyList()))
    }

    @Test
    fun `toCsv escapes quotes commas and newlines in comment`() {
        val comment = "Отлично, \"тяжело\"\nвторая строка"
        val csv = WorkoutCsvExporter.toCsv(listOf(log(comment = comment)))

        val expectedRow = "2025-01-15,База A,Full Body,60,8,7," +
            "\"Отлично, \"\"тяжело\"\"\nвторая строка\""
        assertEquals(header + "\n" + expectedRow, csv)
    }

    @Test
    fun `toCsv neutralizes equals formula prefix in comment`() {
        val csv = WorkoutCsvExporter.toCsv(listOf(log(comment = "=1+1")))

        assertEquals(
            header + "\n" +
                "2025-01-15,База A,Full Body,60,8,7,'=1+1",
            csv,
        )
    }

    @Test
    fun `toCsv neutralizes plus formula prefix in comment`() {
        val csv = WorkoutCsvExporter.toCsv(listOf(log(comment = "+cmd")))

        assertEquals(
            header + "\n" +
                "2025-01-15,База A,Full Body,60,8,7,'+cmd",
            csv,
        )
    }

    @Test
    fun `toCsv neutralizes at formula prefix before CSV quoting`() {
        val csv = WorkoutCsvExporter.toCsv(listOf(log(comment = "@SUM(1,1)")))

        assertEquals(
            header + "\n" +
                "2025-01-15,База A,Full Body,60,8,7,\"'@SUM(1,1)\"",
            csv,
        )
    }

    @Test
    fun `toCsv neutralizes formula prefixes after leading whitespace and BOM`() {
        val prefixes = listOf("", " ", "\t", "\r", "\n", "\uFEFF", " \t\r\n\uFEFF")
        val formulas = listOf("=1+1", "+cmd", "-cmd", "@cmd")

        prefixes.forEach { prefix ->
            formulas.forEach { formula ->
                val csv = WorkoutCsvExporter.toCsv(listOf(log(comment = prefix + formula)))
                val expectedComment = if (prefix.any { it == '\n' || it == '\r' }) {
                    "\"'$prefix$formula\""
                } else {
                    "'$prefix$formula"
                }

                assertEquals(
                    "prefix=$prefix, formula=$formula",
                    header + "\n2025-01-15,База A,Full Body,60,8,7," + expectedComment,
                    csv,
                )
            }
        }
    }

    @Test
    fun `toCsv quotes day title containing comma`() {
        val csv = WorkoutCsvExporter.toCsv(listOf(log(dayTitle = "День, особый")))
        assertTrue(csv.lines()[1].startsWith("2025-01-15,\"День, особый\","))
    }

    @Test
    fun `toCsv with several records has header exactly once`() {
        val logs = listOf(
            log(dateIso = "2025-01-15"),
            log(dateIso = "2025-01-16", dayTitle = "База B"),
            log(dateIso = "2025-01-17", dayTitle = "База C"),
        )
        val lines = WorkoutCsvExporter.toCsv(logs).lines()

        assertEquals(4, lines.size)
        assertEquals(header, lines.first())
        assertEquals(1, lines.count { it == header })
    }

    @Test
    fun `toDetailedCsv with empty list returns detailed header only`() {
        assertEquals(detailedHeader, WorkoutCsvExporter.toDetailedCsv(emptyList()))
    }

    @Test
    fun `toDetailedCsv returns one table with summary and set rows`() {
        val exercises = listOf(
            ExerciseLogEntry(
                exerciseId = "exercise-1",
                exerciseName = "Bench Press",
                sets = listOf(
                    SetLogEntry(
                        setNumber = 1,
                        completed = true,
                        actualWeightKg = 60f,
                        actualReps = 10,
                    ),
                    SetLogEntry(
                        setNumber = 2,
                        completed = false,
                        actualWeightKg = 62.5f,
                        actualReps = 8,
                    ),
                ),
            ),
        )

        val csv = WorkoutCsvExporter.toDetailedCsv(listOf(log(exercises = exercises)))

        val expected = detailedHeader + "\n" +
            "2025-01-15,База A,Full Body,60,8,7,,,,,," + "\n" +
            "2025-01-15,База A,Full Body,60,8,7,,Bench Press,1,60.0,10,true" + "\n" +
            "2025-01-15,База A,Full Body,60,8,7,,Bench Press,2,62.5,8,false"
        assertEquals(expected, csv)
    }
}
