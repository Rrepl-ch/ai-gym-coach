package com.aigymcoach.app.presentation.components

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.FitnessCenter
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.rememberModalBottomSheetState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.unit.dp
import androidx.compose.ui.viewinterop.AndroidView
import androidx.media3.common.MediaItem
import androidx.media3.common.PlaybackException
import androidx.media3.common.Player
import androidx.media3.common.util.UnstableApi
import androidx.media3.exoplayer.ExoPlayer
import androidx.media3.ui.AspectRatioFrameLayout
import androidx.media3.ui.PlayerView
import coil.compose.SubcomposeAsyncImage
import com.aigymcoach.app.domain.model.ExerciseInfo
import com.aigymcoach.app.domain.model.MediaType
import com.aigymcoach.app.presentation.theme.CoachTheme

/**
 * Clean exercise technique sheet: ONLY looped video/GIF technique
 * and primary/secondary target muscle badges without long text walls.
 */
@OptIn(ExperimentalMaterial3Api::class, ExperimentalLayoutApi::class)
@Composable
fun ExerciseMediaSheet(
    exercise: ExerciseInfo,
    onDismiss: () -> Unit,
) {
    val c = CoachTheme.colors
    val sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true)
    var retryKey by remember(exercise.id) { mutableIntStateOf(0) }

    ModalBottomSheet(
        onDismissRequest = onDismiss,
        sheetState = sheetState,
        containerColor = c.surface,
        shape = c.cardShape,
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 20.dp)
                .padding(bottom = 28.dp),
        ) {
            Text(
                text = exercise.name,
                style = MaterialTheme.typography.headlineSmall,
                color = c.textPrimary,
            )
            Spacer(Modifier.height(6.dp))
            CoachBadge(text = exercise.equipment, highlighted = false)

            Spacer(Modifier.height(16.dp))

            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .aspectRatio(4f / 3f)
                    .clip(c.cardShape)
                    .background(Color.White)
                    .border(1.5.dp, c.border, c.cardShape),
                contentAlignment = Alignment.Center,
            ) {
                when {
                    exercise.mediaUrl.isBlank() -> {
                        MediaErrorPlaceholder(
                            message = "Демо техники недоступно офлайн",
                            showRetry = false,
                            onRetry = {},
                        )
                    }

                    exercise.mediaType == MediaType.MP4 -> {
                        LoopingVideoPlayer(
                            url = exercise.mediaUrl,
                            retryKey = retryKey,
                            onRetry = { retryKey++ },
                            modifier = Modifier.fillMaxSize(),
                        )
                    }

                    else -> {
                        SubcomposeAsyncImage(
                            model = if (retryKey == 0 || !exercise.mediaUrl.startsWith("http")) {
                                exercise.mediaUrl
                            } else {
                                "${exercise.mediaUrl}?r=$retryKey"
                            },
                            contentDescription = exercise.name,
                            contentScale = ContentScale.Fit,
                            modifier = Modifier.fillMaxSize(),
                            loading = {
                                Box(Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
                                    CircularProgressIndicator(color = c.accent)
                                }
                            },
                            error = {
                                MediaErrorPlaceholder(
                                    message = "Не удалось загрузить анимацию",
                                    showRetry = true,
                                    onRetry = { retryKey++ },
                                )
                            },
                        )
                    }
                }
            }

            Spacer(Modifier.height(16.dp))

            Text(
                text = "Основная мышца",
                style = MaterialTheme.typography.labelMedium,
                color = c.textMuted,
            )
            Spacer(Modifier.height(6.dp))
            CoachBadge(text = exercise.primaryMuscle, highlighted = true)

            if (exercise.secondaryMuscles.isNotEmpty()) {
                Spacer(Modifier.height(12.dp))
                Text(
                    text = "Вторичные мышцы",
                    style = MaterialTheme.typography.labelMedium,
                    color = c.textMuted,
                )
                Spacer(Modifier.height(6.dp))
                FlowRow(
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                    verticalArrangement = Arrangement.spacedBy(8.dp),
                ) {
                    exercise.secondaryMuscles.forEach { muscle ->
                        CoachBadge(text = muscle, highlighted = false)
                    }
                }
            }
        }
    }
}

@Composable
private fun MediaErrorPlaceholder(
    message: String,
    showRetry: Boolean,
    onRetry: () -> Unit,
) {
    val c = CoachTheme.colors
    Column(
        modifier = Modifier
            .fillMaxSize()
            .background(c.surfaceElevated)
            .padding(16.dp),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.Center,
    ) {
        Icon(
            imageVector = Icons.Default.FitnessCenter,
            contentDescription = null,
            tint = c.textMuted,
            modifier = Modifier.size(44.dp),
        )
        Spacer(Modifier.height(8.dp))
        Text(
            text = message,
            style = MaterialTheme.typography.labelSmall,
            color = c.textMuted,
        )
        if (showRetry) {
            Spacer(Modifier.height(6.dp))
            TextButton(onClick = onRetry) {
                Text("Повторить", color = c.accent)
            }
        }
    }
}

@androidx.annotation.OptIn(UnstableApi::class)
@Composable
private fun LoopingVideoPlayer(
    url: String,
    retryKey: Int,
    onRetry: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val c = CoachTheme.colors
    val context = LocalContext.current
    var isBuffering by remember(url, retryKey) { mutableStateOf(true) }
    var hasError by remember(url, retryKey) { mutableStateOf(false) }

    val player = remember(url, retryKey) {
        ExoPlayer.Builder(context).build().apply {
            setMediaItem(MediaItem.fromUri(url))
            repeatMode = Player.REPEAT_MODE_ALL
            volume = 0f
            prepare()
            playWhenReady = true
        }
    }

    DisposableEffect(player) {
        val listener = object : Player.Listener {
            override fun onPlaybackStateChanged(playbackState: Int) {
                isBuffering = playbackState == Player.STATE_BUFFERING
                if (playbackState == Player.STATE_READY) {
                    hasError = false
                }
            }

            override fun onPlayerError(error: PlaybackException) {
                isBuffering = false
                hasError = true
            }
        }
        player.addListener(listener)
        onDispose {
            player.removeListener(listener)
            player.release()
        }
    }

    Box(modifier = modifier, contentAlignment = Alignment.Center) {
        if (hasError) {
            MediaErrorPlaceholder(
                message = "Не удалось воспроизвести видео",
                showRetry = true,
                onRetry = onRetry,
            )
        } else {
            AndroidView(
                factory = { ctx ->
                    PlayerView(ctx).apply {
                        this.player = player
                        useController = false
                        resizeMode = AspectRatioFrameLayout.RESIZE_MODE_FIT
                    }
                },
                update = { view ->
                    view.player = player
                },
                modifier = Modifier.fillMaxSize(),
            )
            if (isBuffering) {
                CircularProgressIndicator(color = c.accent)
            }
        }
    }
}
