package com.aigymcoach.app.presentation.components

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.unit.dp
import com.aigymcoach.app.BuildConfig
import com.aigymcoach.app.core.update.AppUpdateInfo
import com.aigymcoach.app.core.update.UpdateState
import com.aigymcoach.app.domain.model.AppThemeMode
import com.aigymcoach.app.presentation.theme.CoachTheme

@Composable
fun UpdateDialog(
    state: UpdateState,
    onDownload: (AppUpdateInfo) -> Unit,
    onInstall: (AppUpdateInfo, java.io.File) -> Unit,
    onDismiss: () -> Unit,
) {
    val c = CoachTheme.colors
    val shouldShow = state is UpdateState.Available ||
        state is UpdateState.Downloading ||
        state is UpdateState.ReadyToInstall ||
        state is UpdateState.NeedsInstallPermission ||
        state is UpdateState.Error

    if (!shouldShow) return

    if (state is UpdateState.Error) {
        AlertDialog(
            onDismissRequest = onDismiss,
            containerColor = c.surface,
            shape = c.cardShape,
            title = {
                Text(
                    text = "Ошибка обновления",
                    style = MaterialTheme.typography.headlineSmall,
                    color = c.textPrimary,
                )
            },
            text = {
                Text(
                    text = state.message,
                    style = MaterialTheme.typography.bodyMedium,
                    color = c.textSecondary,
                )
            },
            confirmButton = {
                TextButton(
                    onClick = onDismiss,
                    modifier = Modifier.heightIn(min = 48.dp),
                ) {
                    Text("Закрыть", color = c.accent)
                }
            },
        )
        return
    }

    val info = when (state) {
        is UpdateState.Available -> state.info
        is UpdateState.Downloading -> state.info
        is UpdateState.ReadyToInstall -> state.info
        is UpdateState.NeedsInstallPermission -> state.info
        else -> return
    }

    AlertDialog(
        onDismissRequest = { if (state !is UpdateState.Downloading) onDismiss() },
        containerColor = c.surface,
        shape = c.cardShape,
        title = {
            Column {
                Text(
                    text = "Доступно обновление",
                    style = MaterialTheme.typography.headlineSmall,
                    color = c.textPrimary,
                )
                Spacer(Modifier.height(6.dp))
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    CoachBadge(text = "v${BuildConfig.VERSION_NAME}")
                    CoachBadge(text = "v${info.version}", highlighted = true)
                }
            }
        },
        text = {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .heightIn(max = 240.dp)
                    .verticalScroll(rememberScrollState()),
            ) {
                when (state) {
                    is UpdateState.Available -> {
                        Text(
                            text = "Свежая сборка с GitHub Releases готова к установке.",
                            style = MaterialTheme.typography.bodyMedium,
                            color = c.textSecondary,
                        )
                        if (info.changelog.isNotBlank()) {
                            Spacer(Modifier.height(8.dp))
                            Text(
                                text = info.changelog,
                                style = MaterialTheme.typography.bodyMedium,
                                color = c.textSecondary,
                            )
                        }
                        if (info.sizeBytes > 0L) {
                            Spacer(Modifier.height(8.dp))
                            val mb = "%.1f МБ".format(info.sizeBytes / (1024f * 1024f))
                            Text(
                                text = "Размер APK: $mb",
                                style = MaterialTheme.typography.labelSmall,
                                color = c.textMuted,
                            )
                        }
                    }

                    is UpdateState.Downloading -> {
                        Text(
                            text = "Скачиваем APK: ${(state.progress * 100).toInt()}%",
                            style = MaterialTheme.typography.bodyMedium,
                            color = c.textPrimary,
                        )
                        Spacer(Modifier.height(10.dp))
                        LinearProgressIndicator(
                            progress = { state.progress },
                            modifier = Modifier
                                .fillMaxWidth()
                                .height(8.dp)
                                .clip(c.chipShape),
                            color = c.accent,
                            trackColor = c.surfaceHighlight,
                            strokeCap = if (c.mode == AppThemeMode.BRUTAL_GYM) StrokeCap.Square else StrokeCap.Round,
                        )
                    }

                    is UpdateState.NeedsInstallPermission -> {
                        Text(
                            text = "Разреши установку из этого источника в настройках Android, затем нажми Установить.",
                            style = MaterialTheme.typography.bodyMedium,
                            color = c.textSecondary,
                        )
                    }

                    is UpdateState.ReadyToInstall -> {
                        Text(
                            text = "Файл загружен. Нажми Установить, чтобы обновить приложение поверх текущей версии.",
                            style = MaterialTheme.typography.bodyMedium,
                            color = c.textSecondary,
                        )
                    }

                    else -> Unit
                }
            }
        },
        confirmButton = {
            when (state) {
                is UpdateState.Available -> TextButton(
                    onClick = { onDownload(info) },
                    modifier = Modifier.heightIn(min = 48.dp),
                ) {
                    Text("Обновить", color = c.accent)
                }
                is UpdateState.ReadyToInstall -> TextButton(
                    onClick = { onInstall(info, state.apkFile) },
                    modifier = Modifier.heightIn(min = 48.dp),
                ) {
                    Text("Установить", color = c.accent)
                }
                is UpdateState.NeedsInstallPermission -> TextButton(
                    onClick = { onInstall(info, state.apkFile) },
                    modifier = Modifier.heightIn(min = 48.dp),
                ) {
                    Text("Установить", color = c.accent)
                }
                else -> Unit
            }
        },
        dismissButton = {
            if (state !is UpdateState.Downloading) {
                TextButton(
                    onClick = onDismiss,
                    modifier = Modifier.heightIn(min = 48.dp),
                ) {
                    Text("Позже", color = c.textSecondary)
                }
            }
        },
    )
}
