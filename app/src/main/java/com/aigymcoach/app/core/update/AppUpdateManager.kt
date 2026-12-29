package com.aigymcoach.app.core.update

import android.content.Context
import android.content.Intent
import android.net.Uri
import android.os.Build
import android.provider.Settings
import androidx.core.content.FileProvider
import com.aigymcoach.app.BuildConfig
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.ensureActive
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.withContext
import kotlinx.serialization.SerialName
import kotlinx.serialization.Serializable
import kotlinx.serialization.json.Json
import okhttp3.OkHttpClient
import okhttp3.Request
import java.io.File
import java.io.FileOutputStream

data class AppUpdateInfo(
    val version: String,
    val tagName: String,
    val changelog: String,
    val downloadUrl: String,
    val sizeBytes: Long,
)

sealed interface UpdateState {
    data object Idle : UpdateState
    data object Checking : UpdateState
    data object UpToDate : UpdateState
    data class Available(val info: AppUpdateInfo) : UpdateState
    data class Downloading(val info: AppUpdateInfo, val progress: Float) : UpdateState
    data class ReadyToInstall(val info: AppUpdateInfo, val apkFile: File) : UpdateState
    data class NeedsInstallPermission(val info: AppUpdateInfo, val apkFile: File) : UpdateState
    data class Error(val message: String) : UpdateState
}

@Serializable
private data class GitHubReleaseDto(
    @SerialName("tag_name") val tagName: String = "",
    val body: String? = null,
    val draft: Boolean? = null,
    val prerelease: Boolean? = null,
    val assets: List<GitHubAssetDto>? = null,
)

@Serializable
private data class GitHubAssetDto(
    val name: String = "",
    val size: Long = 0L,
    @SerialName("browser_download_url") val downloadUrl: String = "",
)

/**
 * Checks GitHub Releases for newer APKs, downloads with progress,
 * and launches Android package installer via FileProvider.
 */
class AppUpdateManager(
    private val context: Context,
    private val json: Json,
    private val httpClient: OkHttpClient,
) {
    private val _state = MutableStateFlow<UpdateState>(UpdateState.Idle)
    val state: StateFlow<UpdateState> = _state.asStateFlow()

    private var dismissedTag: String? = null

    fun dismiss() {
        val current = _state.value
        if (current is UpdateState.Available) {
            dismissedTag = current.info.tagName
        }
        if (current !is UpdateState.Downloading) {
            _state.value = UpdateState.Idle
        }
    }

    private fun isInstallInProgress(state: UpdateState): Boolean =
        state is UpdateState.Downloading ||
            state is UpdateState.ReadyToInstall ||
            state is UpdateState.NeedsInstallPermission

    suspend fun checkForUpdates(silent: Boolean = false): UpdateState = withContext(Dispatchers.IO) {
        if (!silent && !isInstallInProgress(_state.value)) {
            _state.value = UpdateState.Checking
        }
        val result = runCatching {
            val url = "https://api.github.com/repos/${BuildConfig.GITHUB_REPO}/releases/latest"
            val request = Request.Builder()
                .url(url)
                .addHeader("Accept", "application/vnd.github+json")
                .addHeader("User-Agent", "AiGymCoach-Android/${BuildConfig.VERSION_NAME}")
                .build()

            httpClient.newCall(request).execute().use { response ->
                if (response.code == 404) {
                    return@use null
                }
                if (!response.isSuccessful) {
                    error("Ошибка проверки обновлений: HTTP ${response.code}")
                }
                val body = response.body?.string().orEmpty()
                json.decodeFromString(GitHubReleaseDto.serializer(), body)
            }
        }

        val newState = result.fold(
            onSuccess = { release ->
                if (release == null || release.draft == true) {
                    if (silent) UpdateState.Idle else UpdateState.UpToDate
                } else {
                    val remoteVersion = release.tagName.trim().removePrefix("v").removePrefix("V")
                    val apkAsset = release.assets.orEmpty().firstOrNull {
                        it.name.endsWith(".apk", ignoreCase = true) && it.downloadUrl.isNotBlank()
                    }
                    val isNewer = isRemoteVersionNewer(remoteVersion, BuildConfig.VERSION_NAME)
                    when {
                        !isNewer || apkAsset == null -> if (silent) UpdateState.Idle else UpdateState.UpToDate
                        silent && dismissedTag == release.tagName -> UpdateState.Idle
                        else -> UpdateState.Available(
                            AppUpdateInfo(
                                version = remoteVersion,
                                tagName = release.tagName,
                                changelog = release.body.orEmpty().trim(),
                                downloadUrl = apkAsset.downloadUrl,
                                sizeBytes = apkAsset.size,
                            ),
                        )
                    }
                }
            },
            onFailure = { err ->
                if (err is CancellationException) throw err
                if (silent) UpdateState.Idle else UpdateState.Error(err.message ?: "Нет связи с GitHub")
            },
        )
        if (!isInstallInProgress(_state.value)) {
            _state.value = newState
        }
        newState
    }

    suspend fun downloadAndInstall(info: AppUpdateInfo) = withContext(Dispatchers.IO) {
        _state.value = UpdateState.Downloading(info, 0f)
        val result = runCatching {
            val updatesDir = File(context.cacheDir, "apk_updates").apply { mkdirs() }
            updatesDir.listFiles()?.forEach { runCatching { it.delete() } }
            val outFile = File(updatesDir, "ai-gym-coach-${info.version}.apk")

            val request = Request.Builder()
                .url(info.downloadUrl)
                .addHeader("User-Agent", "AiGymCoach-Android/${BuildConfig.VERSION_NAME}")
                .build()

            httpClient.newCall(request).execute().use { response ->
                if (!response.isSuccessful) {
                    error("Ошибка загрузки APK: HTTP ${response.code}")
                }
                val body = response.body ?: error("Пустой файл обновления")
                val totalBytes = if (body.contentLength() > 0L) body.contentLength() else info.sizeBytes

                body.byteStream().use { input ->
                    FileOutputStream(outFile).use { output ->
                        val buffer = ByteArray(16 * 1024)
                        var copied = 0L
                        var lastReportedPercent = -1
                        while (true) {
                            ensureActive()
                            val read = input.read(buffer)
                            if (read == -1) break
                            output.write(buffer, 0, read)
                            copied += read
                            if (totalBytes > 0L) {
                                val fraction = (copied.toFloat() / totalBytes.toFloat()).coerceIn(0f, 1f)
                                val percent = (fraction * 100f).toInt()
                                if (percent != lastReportedPercent) {
                                    lastReportedPercent = percent
                                    _state.value = UpdateState.Downloading(info, fraction)
                                }
                            }
                        }
                        output.flush()
                    }
                }
            }
            outFile
        }

        result.onSuccess { file ->
            withContext(Dispatchers.Main) {
                triggerInstall(info, file)
            }
        }.onFailure { err ->
            if (err is CancellationException) throw err
            val detail = err.message?.takeIf { it.isNotBlank() }
            _state.value = UpdateState.Error(
                detail?.let { "Не удалось скачать обновление: $it" }
                    ?: "Не удалось скачать обновление. Проверь подключение к интернету и попробуй ещё раз",
            )
        }
    }

    fun triggerInstall(info: AppUpdateInfo, apkFile: File) {
        if (!apkFile.exists()) {
            _state.value = UpdateState.Error("Файл обновления не найден")
            return
        }
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O && !context.packageManager.canRequestPackageInstalls()) {
            _state.value = UpdateState.NeedsInstallPermission(info, apkFile)
            val settingsIntent = Intent(
                Settings.ACTION_MANAGE_UNKNOWN_APP_SOURCES,
                Uri.parse("package:${context.packageName}"),
            ).addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
            runCatching { context.startActivity(settingsIntent) }
            return
        }

        _state.value = UpdateState.ReadyToInstall(info, apkFile)
        val uri = FileProvider.getUriForFile(
            context,
            "${context.packageName}.fileprovider",
            apkFile,
        )
        val intent = Intent(Intent.ACTION_VIEW).apply {
            setDataAndType(uri, "application/vnd.android.package-archive")
            addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION)
            addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
        }
        runCatching { context.startActivity(intent) }.onFailure { err ->
            val detail = err.message?.takeIf { it.isNotBlank() }
            _state.value = UpdateState.Error(
                detail?.let { "Не удалось открыть установщик: $it" }
                    ?: "Не удалось открыть установщик. Попробуй ещё раз",
            )
        }
    }

    fun isRemoteVersionNewer(remote: String, local: String): Boolean {
        val rParts = remote.split(".", "-", "+").mapNotNull { it.toIntOrNull() }
        val lParts = local.split(".", "-", "+").mapNotNull { it.toIntOrNull() }
        val maxLen = maxOf(rParts.size, lParts.size)
        for (i in 0 until maxLen) {
            val r = rParts.getOrElse(i) { 0 }
            val l = lParts.getOrElse(i) { 0 }
            if (r > l) return true
            if (r < l) return false
        }
        return false
    }
}
