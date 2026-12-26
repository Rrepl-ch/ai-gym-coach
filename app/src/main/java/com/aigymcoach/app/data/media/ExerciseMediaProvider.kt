package com.aigymcoach.app.data.media

import com.aigymcoach.app.data.local.EntityMappers
import com.aigymcoach.app.data.local.ExerciseCacheDao
import com.aigymcoach.app.domain.model.ExerciseInfo
import com.aigymcoach.app.domain.model.MediaType
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.withContext
import kotlinx.serialization.json.Json
import kotlinx.serialization.json.jsonArray
import kotlinx.serialization.json.jsonObject
import kotlinx.serialization.json.jsonPrimitive
import okhttp3.OkHttpClient
import okhttp3.Request
import java.util.concurrent.TimeUnit

interface ExerciseMediaProvider {
    fun observeCatalog(): Flow<List<ExerciseInfo>>
    suspend fun ensureSeeded()
    suspend fun getById(id: String): ExerciseInfo?
    suspend fun getCompactIndex(): List<ExerciseInfo>
    suspend fun syncFromRemote(customApiUrl: String = "", customApiKey: String = ""): Result<Int>
}

/**
 * Default extensible provider combining a curated Russian gym catalog with verified
 * animated GIFs (ExerciseGymGifsDB via jsDelivr) and looping 3D MP4 videos (MoveKit),
 * plus a pluggable adapter hook for MuscleWiki / ExerciseDB / custom parsers.
 */
class DefaultExerciseMediaProvider(
    private val dao: ExerciseCacheDao,
    private val mappers: EntityMappers,
    private val json: Json,
) : ExerciseMediaProvider {

    private val httpClient = OkHttpClient.Builder()
        .connectTimeout(20, TimeUnit.SECONDS)
        .readTimeout(30, TimeUnit.SECONDS)
        .build()

    override fun observeCatalog(): Flow<List<ExerciseInfo>> =
        dao.observeAll().map { list -> list.map(mappers::toDomain) }

    override suspend fun ensureSeeded() {
        val existing = dao.getAll()
        val needsUpgrade = existing.isEmpty() || existing.any {
            it.source == "builtin" && it.mediaUrl.contains("free-exercise-db")
        }
        if (needsUpgrade) {
            dao.upsertAll(builtInCatalog().map { mappers.toEntity(it) })
        }
    }

    override suspend fun getById(id: String): ExerciseInfo? {
        ensureSeeded()
        val builtin = builtInCatalog().firstOrNull { it.id == id }
        val cached = dao.getById(id)?.let(mappers::toDomain)
        return when {
            cached != null && !cached.mediaUrl.contains("free-exercise-db") && cached.mediaUrl.isNotBlank() -> cached
            builtin != null -> builtin
            else -> cached
        }
    }

    override suspend fun getCompactIndex(): List<ExerciseInfo> {
        ensureSeeded()
        return dao.getAll().map(mappers::toDomain).take(45)
    }

    override suspend fun syncFromRemote(customApiUrl: String, customApiKey: String): Result<Int> =
        withContext(Dispatchers.IO) {
            runCatching {
                ensureSeeded()
                val targetUrl = customApiUrl.trim().ifBlank { MOVEKIT_EXERCISES_URL }
                val reqBuilder = Request.Builder().url(targetUrl)
                if (customApiKey.isNotBlank()) {
                    reqBuilder.addHeader("Authorization", "Bearer ${customApiKey.trim()}")
                }
                httpClient.newCall(reqBuilder.build()).execute().use { response ->
                    if (!response.isSuccessful) {
                        error("Ошибка загрузки базы: HTTP ${response.code}")
                    }
                    val body = response.body?.string().orEmpty()
                    val parsed = parseFlexibleExerciseArray(
                        raw = body,
                        source = if (customApiUrl.isBlank()) "movekit" else "custom",
                    )
                    if (parsed.isNotEmpty()) {
                        dao.upsertAll(parsed.take(120).map { mappers.toEntity(it) })
                    }
                    parsed.size.coerceAtMost(120)
                }
            }
        }

    private fun parseFlexibleExerciseArray(raw: String, source: String): List<ExerciseInfo> {
        val root = json.parseToJsonElement(raw)
        val array = when {
            root is kotlinx.serialization.json.JsonArray -> root
            root is kotlinx.serialization.json.JsonObject && root["exercises"] != null ->
                root["exercises"]!!.jsonArray
            root is kotlinx.serialization.json.JsonObject && root["data"] != null ->
                root["data"]!!.jsonArray
            else -> return emptyList()
        }
        return array.mapNotNull { elem ->
            val obj = runCatching { elem.jsonObject }.getOrNull() ?: return@mapNotNull null
            val id = obj["slug"]?.jsonPrimitive?.content?.trim()
                ?: obj["id"]?.jsonPrimitive?.content?.trim()
                ?: ""
            val name = obj["name"]?.jsonPrimitive?.content?.trim().orEmpty()
            if (id.isEmpty() || name.isEmpty()) return@mapNotNull null

            val primary = obj["primaryMuscle"]?.jsonPrimitive?.content
                ?: obj["target"]?.jsonPrimitive?.content
                ?: obj["bodyPart"]?.jsonPrimitive?.content
                ?: obj["primaryMuscles"]?.let {
                    runCatching { it.jsonArray.firstOrNull()?.jsonPrimitive?.content }.getOrNull()
                }
                ?: "Всё тело"

            val secondary = obj["secondaryMuscles"]?.let {
                runCatching { it.jsonArray.mapNotNull { s -> runCatching { s.jsonPrimitive.content }.getOrNull() } }
                    .getOrDefault(emptyList())
            }.orEmpty()

            val mediaUrl = obj["preview"]?.jsonPrimitive?.content
                ?: obj["videoUrl"]?.jsonPrimitive?.content
                ?: obj["gifUrl"]?.jsonPrimitive?.content
                ?: obj["mediaUrl"]?.jsonPrimitive?.content
                ?: obj["previewUrl"]?.jsonPrimitive?.content
                ?: ""

            val equipment = obj["equipment"]?.let { el ->
                runCatching { el.jsonPrimitive.content }.getOrNull()
                    ?: runCatching { el.jsonArray.firstOrNull()?.jsonPrimitive?.content }.getOrNull()
            } ?: "Свободный вес"

            val cleanUrl = mediaUrl.substringBefore('?').lowercase()
            val mediaType = if (cleanUrl.endsWith(".mp4") || cleanUrl.endsWith(".webm")) {
                MediaType.MP4
            } else {
                MediaType.GIF
            }

            ExerciseInfo(
                id = id.lowercase().replace(Regex("[^a-z0-9_]+"), "_").trim('_'),
                name = name,
                primaryMuscle = primary,
                secondaryMuscles = secondary,
                equipment = equipment,
                mediaUrl = mediaUrl,
                mediaType = mediaType,
                source = source,
            )
        }
    }

    companion object {
        const val MOVEKIT_EXERCISES_URL =
            "https://cdn.jsdelivr.net/gh/movekit-dev/exercise-database@main/data/exercises.json"

        private const val GIF_CDN =
            "https://cdn.jsdelivr.net/gh/JahelCuadrado/ExerciseGymGifsDB@v1.1.0"

        private const val MOVEKIT_PREVIEW =
            "https://previews.movekit.com/exercises"

        fun builtInCatalog(): List<ExerciseInfo> = listOf(
            ExerciseInfo(
                id = "barbell_squat",
                name = "Приседания со штангой",
                primaryMuscle = "Квадрицепсы",
                secondaryMuscles = listOf("Ягодицы", "Кор"),
                equipment = "Штанга",
                mediaUrl = "$GIF_CDN/glutes/barbell-full-squat.gif",
                mediaType = MediaType.GIF,
            ),
            ExerciseInfo(
                id = "goblet_squat",
                name = "Гоблет-приседания",
                primaryMuscle = "Квадрицепсы",
                secondaryMuscles = listOf("Ягодицы", "Кор"),
                equipment = "Гантель",
                mediaUrl = "$GIF_CDN/quads/dumbbell-goblet-squat.gif",
                mediaType = MediaType.GIF,
            ),
            ExerciseInfo(
                id = "leg_press",
                name = "Жим ногами",
                primaryMuscle = "Квадрицепсы",
                secondaryMuscles = listOf("Ягодицы", "Бицепс бедра"),
                equipment = "Тренажёр",
                mediaUrl = "$GIF_CDN/glutes/sled-45-leg-press.gif",
                mediaType = MediaType.GIF,
            ),
            ExerciseInfo(
                id = "romanian_deadlift",
                name = "Румынская тяга",
                primaryMuscle = "Бицепс бедра",
                secondaryMuscles = listOf("Ягодицы", "Поясница"),
                equipment = "Штанга",
                mediaUrl = "$GIF_CDN/glutes/barbell-romanian-deadlift.gif",
                mediaType = MediaType.GIF,
            ),
            ExerciseInfo(
                id = "barbell_deadlift",
                name = "Становая тяга",
                primaryMuscle = "Спина",
                secondaryMuscles = listOf("Ягодицы", "Бицепс бедра"),
                equipment = "Штанга",
                mediaUrl = "$GIF_CDN/glutes/barbell-deadlift.gif",
                mediaType = MediaType.GIF,
            ),
            ExerciseInfo(
                id = "bench_press",
                name = "Жим штанги лёжа",
                primaryMuscle = "Грудь",
                secondaryMuscles = listOf("Трицепс", "Передняя дельта"),
                equipment = "Штанга",
                mediaUrl = "$GIF_CDN/pectorals/barbell-bench-press.gif",
                mediaType = MediaType.GIF,
            ),
            ExerciseInfo(
                id = "dumbbell_bench_press",
                name = "Жим гантелей лёжа",
                primaryMuscle = "Грудь",
                secondaryMuscles = listOf("Трицепс", "Передняя дельта"),
                equipment = "Гантели",
                mediaUrl = "$GIF_CDN/pectorals/dumbbell-bench-press.gif",
                mediaType = MediaType.GIF,
            ),
            ExerciseInfo(
                id = "incline_dumbbell_press",
                name = "Жим гантелей на наклонной скамье",
                primaryMuscle = "Верх груди",
                secondaryMuscles = listOf("Передняя дельта", "Трицепс"),
                equipment = "Гантели",
                mediaUrl = "$GIF_CDN/pectorals/dumbbell-incline-bench-press.gif",
                mediaType = MediaType.GIF,
            ),
            ExerciseInfo(
                id = "pushups",
                name = "Отжимания от пола",
                primaryMuscle = "Грудь",
                secondaryMuscles = listOf("Трицепс", "Кор"),
                equipment = "Вес тела",
                mediaUrl = "$GIF_CDN/pectorals/push-up.gif",
                mediaType = MediaType.GIF,
            ),
            ExerciseInfo(
                id = "lat_pulldown",
                name = "Тяга верхнего блока",
                primaryMuscle = "Широчайшие",
                secondaryMuscles = listOf("Бицепс", "Задняя дельта"),
                equipment = "Блок",
                mediaUrl = "$MOVEKIT_PREVIEW/lat-pulldown/video.mp4",
                mediaType = MediaType.MP4,
            ),
            ExerciseInfo(
                id = "pullups",
                name = "Подтягивания",
                primaryMuscle = "Широчайшие",
                secondaryMuscles = listOf("Бицепс", "Предплечья"),
                equipment = "Турник",
                mediaUrl = "$GIF_CDN/lats/pull-up.gif",
                mediaType = MediaType.GIF,
            ),
            ExerciseInfo(
                id = "seated_cable_row",
                name = "Тяга горизонтального блока",
                primaryMuscle = "Средняя спина",
                secondaryMuscles = listOf("Широчайшие", "Бицепс"),
                equipment = "Блок",
                mediaUrl = "$GIF_CDN/upper-back/cable-seated-row.gif",
                mediaType = MediaType.GIF,
            ),
            ExerciseInfo(
                id = "barbell_row",
                name = "Тяга штанги в наклоне",
                primaryMuscle = "Спина",
                secondaryMuscles = listOf("Задняя дельта", "Бицепс"),
                equipment = "Штанга",
                mediaUrl = "$GIF_CDN/upper-back/barbell-bent-over-row.gif",
                mediaType = MediaType.GIF,
            ),
            ExerciseInfo(
                id = "overhead_press",
                name = "Армейский жим стоя",
                primaryMuscle = "Плечи",
                secondaryMuscles = listOf("Трицепс", "Кор"),
                equipment = "Штанга",
                mediaUrl = "$MOVEKIT_PREVIEW/barbell-overhead-press/video.mp4",
                mediaType = MediaType.MP4,
            ),
            ExerciseInfo(
                id = "dumbbell_shoulder_press",
                name = "Жим гантелей сидя",
                primaryMuscle = "Плечи",
                secondaryMuscles = listOf("Трицепс"),
                equipment = "Гантели",
                mediaUrl = "$GIF_CDN/delts/dumbbell-seated-shoulder-press.gif",
                mediaType = MediaType.GIF,
            ),
            ExerciseInfo(
                id = "lateral_raise",
                name = "Махи гантелями в стороны",
                primaryMuscle = "Средняя дельта",
                secondaryMuscles = listOf("Трапеции"),
                equipment = "Гантели",
                mediaUrl = "$GIF_CDN/delts/dumbbell-lateral-raise.gif",
                mediaType = MediaType.GIF,
            ),
            ExerciseInfo(
                id = "dumbbell_curl",
                name = "Подъём гантелей на бицепс",
                primaryMuscle = "Бицепс",
                secondaryMuscles = listOf("Предплечья"),
                equipment = "Гантели",
                mediaUrl = "$GIF_CDN/biceps/dumbbell-biceps-curl.gif",
                mediaType = MediaType.GIF,
            ),
            ExerciseInfo(
                id = "triceps_pushdown",
                name = "Разгибания рук на блоке",
                primaryMuscle = "Трицепс",
                secondaryMuscles = listOf("Предплечья"),
                equipment = "Блок",
                mediaUrl = "$GIF_CDN/triceps/cable-pushdown.gif",
                mediaType = MediaType.GIF,
            ),
            ExerciseInfo(
                id = "walking_lunges",
                name = "Выпады с гантелями",
                primaryMuscle = "Квадрицепсы",
                secondaryMuscles = listOf("Ягодицы", "Бицепс бедра"),
                equipment = "Гантели",
                mediaUrl = "$GIF_CDN/glutes/dumbbell-lunge.gif",
                mediaType = MediaType.GIF,
            ),
            ExerciseInfo(
                id = "hip_thrust",
                name = "Ягодичный мост со штангой",
                primaryMuscle = "Ягодицы",
                secondaryMuscles = listOf("Бицепс бедра", "Кор"),
                equipment = "Штанга",
                mediaUrl = "$GIF_CDN/glutes/barbell-glute-bridge.gif",
                mediaType = MediaType.GIF,
            ),
            ExerciseInfo(
                id = "calf_raise",
                name = "Подъём на носки стоя",
                primaryMuscle = "Икры",
                secondaryMuscles = listOf(),
                equipment = "Свободный вес",
                mediaUrl = "$GIF_CDN/calves/barbell-standing-calf-raise.gif",
                mediaType = MediaType.GIF,
            ),
            ExerciseInfo(
                id = "plank",
                name = "Планка",
                primaryMuscle = "Кор",
                secondaryMuscles = listOf("Плечи", "Ягодицы"),
                equipment = "Вес тела",
                mediaUrl = "$GIF_CDN/abs/weighted-front-plank.gif",
                mediaType = MediaType.GIF,
            ),
        )
    }
}
