package com.aigymcoach.app.core.util

import com.aigymcoach.app.domain.model.WorkoutLog

object WorkoutCsvExporter {

    private const val HEADER = "date,day,format,duration_minutes,rpe,wellbeing,comment"
    private const val DETAILED_HEADER =
        "date,day,format,duration_minutes,rpe,wellbeing,comment,exercise,set,weight,reps,completed"

    fun toCsv(workoutLogs: List<WorkoutLog>): String = buildString {
        append(HEADER)
        workoutLogs.forEach { log ->
            append('\n')
            append(row(logValues(log)))
        }
    }

    fun toDetailedCsv(workoutLogs: List<WorkoutLog>): String = buildString {
        append(DETAILED_HEADER)
        workoutLogs.forEach { log ->
            append('\n')
            append(row(logValues(log) + listOf("", "", "", "", "")))
        }
        workoutLogs.forEach { log ->
            log.exercises.forEach { exercise ->
                exercise.sets.forEach { set ->
                    append('\n')
                    append(
                        row(
                            logValues(log) + listOf(
                                exercise.exerciseName,
                                set.setNumber.toString(),
                                set.actualWeightKg.toString(),
                                set.actualReps.toString(),
                                set.completed.toString(),
                            ),
                        ),
                    )
                }
            }
        }
    }

    private fun logValues(log: WorkoutLog): List<String> = listOf(
        log.dateIso,
        log.dayTitle,
        log.format.label,
        log.durationMinutes.toString(),
        log.rpe.toString(),
        log.wellbeing.toString(),
        log.comment,
    )

    private fun row(values: List<String>): String =
        values.joinToString(separator = ",") { escape(it) }

    private fun escape(value: String): String {
        val firstSignificantChar = value
            .trimStart { it.isWhitespace() || it == '\uFEFF' }
            .firstOrNull()
        val neutralizedValue = when (firstSignificantChar) {
            '=', '+', '-', '@' -> "'$value"
            else -> value
        }
        val needsQuotes = neutralizedValue.any { it == ',' || it == '"' || it == '\n' || it == '\r' }
        return if (needsQuotes) {
            "\"${neutralizedValue.replace("\"", "\"\"")}\""
        } else {
            neutralizedValue
        }
    }
}
