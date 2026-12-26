package com.aigymcoach.app.data.llm

import kotlinx.serialization.SerialName
import kotlinx.serialization.Serializable

// --- OpenAI-compatible Chat Completions Request/Response ---

@Serializable
data class ChatCompletionRequest(
    val model: String,
    val messages: List<ChatMessageDto>,
    val temperature: Double = 0.6,
    @SerialName("max_tokens") val maxTokens: Int = 3000,
    @SerialName("response_format") val responseFormat: ResponseFormatDto? = null,
)

@Serializable
data class ResponseFormatDto(
    val type: String = "json_object",
)

@Serializable
data class ChatMessageDto(
    val role: String,
    val content: kotlinx.serialization.json.JsonElement,
)

@Serializable
data class ContentPartText(
    val type: String = "text",
    val text: String,
)

@Serializable
data class ContentPartImageUrl(
    val type: String = "image_url",
    @SerialName("image_url") val imageUrl: ImageUrlPayload,
)

@Serializable
data class ImageUrlPayload(
    val url: String,
)

@Serializable
data class ChatCompletionResponse(
    val id: String? = null,
    val choices: List<ChatChoiceDto> = emptyList(),
)

@Serializable
data class ChatChoiceDto(
    val index: Int = 0,
    val message: ChatChoiceMessageDto? = null,
)

@Serializable
data class ChatChoiceMessageDto(
    val role: String? = null,
    val content: String? = null,
)

// --- Strict Coach JSON Contracts ---

@Serializable
data class CalibrationPlanPayload(
    val coachMessage: String,
    val emotion: String = "MOTIVATE",
    val tests: List<CalibrationTestDto>,
)

@Serializable
data class CalibrationTestDto(
    val id: String,
    val name: String,
    val unit: String,
    val inputLabel: String,
    val isWeightBased: Boolean = false,
)

@Serializable
data class CalibrationAnalysisPayload(
    val coachMessage: String,
    val emotion: String = "PROUD",
    val startingRankLevel: Int = 1,
    val calibrationSummary: String,
    val estimatedOneRepMaxKg: Map<String, Float> = emptyMap(),
    val workingWeightsKg: Map<String, Float> = emptyMap(),
    val trainingDayKbju: KbjuDto,
    val restDayKbju: KbjuDto,
    val macrocycleTotalMonths: Int = 4,
    val workouts: List<WorkoutPlanDto>,
)

@Serializable
data class KbjuDto(
    val calories: Int,
    val proteinG: Int,
    val fatG: Int,
    val carbsG: Int,
)

@Serializable
data class WorkoutPlanDto(
    val dateOffsetDays: Int,
    val mesocycleNumber: Int = 1,
    val weekNumber: Int = 1,
    val dayTitle: String,
    val format: String = "FULL_BODY",
    val isDeload: Boolean = false,
    val estimatedMinutes: Int = 60,
    val exercises: List<PlannedExerciseDto>,
)

@Serializable
data class PlannedExerciseDto(
    val exerciseId: String,
    val name: String,
    val primaryMuscle: String,
    val secondaryMuscles: List<String> = emptyList(),
    val sets: Int,
    val targetReps: String,
    val targetWeightKg: Float,
    val restSeconds: Int,
    val isBodyweight: Boolean = false,
)

@Serializable
data class MesocyclePlanPayload(
    val coachMessage: String,
    val emotion: String = "MOTIVATE",
    val format: String = "FULL_BODY",
    val trainingDayKbju: KbjuDto? = null,
    val restDayKbju: KbjuDto? = null,
    val workouts: List<WorkoutPlanDto>,
)

@Serializable
data class PostWorkoutAdaptationPayload(
    val coachMessage: String,
    val emotion: String = "PROUD",
    val fatigueIndex: Float = 0.35f,
    val behavioralNoteToAdd: String = "",
    val xpBonus: Int = 0,
    val workingWeightUpdatesKg: Map<String, Float> = emptyMap(),
    val nextWorkoutAdjustments: List<ExerciseWeightAdjustmentDto> = emptyList(),
    val updatedTrainingKbju: KbjuDto? = null,
    val updatedRestKbju: KbjuDto? = null,
)

@Serializable
data class ExerciseWeightAdjustmentDto(
    val exerciseId: String,
    val newTargetWeightKg: Float,
    val newSets: Int? = null,
    val newTargetReps: String? = null,
)

@Serializable
data class PhotoCheckInPayload(
    val coachMessage: String,
    val emotion: String = "PROUD",
    val objectiveVisualNote: String,
    val trainingFocusAdjustment: String = "",
    val updatedTrainingKbju: KbjuDto? = null,
    val updatedRestKbju: KbjuDto? = null,
)

@Serializable
data class RestDayTipPayload(
    val coachMessage: String,
    val emotion: String = "IDLE",
)

@Serializable
data class ConnectionPingPayload(
    val ok: Boolean = true,
    val coachMessage: String = "",
)
