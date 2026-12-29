package com.aigymcoach.app.presentation.components

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.scaleIn
import androidx.compose.animation.scaleOut
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.CameraAlt
import androidx.compose.material.icons.filled.Close
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.aigymcoach.app.domain.model.AppThemeMode
import com.aigymcoach.app.domain.model.CoachEmotion
import com.aigymcoach.app.presentation.theme.CoachAssetResolver
import com.aigymcoach.app.presentation.theme.CoachTheme
import com.aigymcoach.app.presentation.viewmodel.CoachBubbleState

@Composable
fun CoachCornerOverlay(
    state: CoachBubbleState,
    themeMode: AppThemeMode,
    onToggleExpand: () -> Unit,
    onOpenDetail: () -> Unit,
    onOpenPhotoCheckIn: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val c = CoachTheme.colors
    val context = LocalContext.current
    val avatarRes = remember(themeMode, state.emotion) {
        CoachAssetResolver.resolveDrawableRes(context, themeMode, state.emotion)
    }
    val avatarShape = if (themeMode == AppThemeMode.BRUTAL_GYM) c.cardShape else CircleShape
    val emotionColor = when (state.emotion) {
        CoachEmotion.IDLE -> c.textMuted
        CoachEmotion.MOTIVATE -> c.accent
        CoachEmotion.PROUD -> c.success
        CoachEmotion.STRICT_OR_WORRIED -> c.danger
        CoachEmotion.THINKING -> c.warning
    }

    Row(
        modifier = modifier.padding(horizontal = 12.dp, vertical = 8.dp),
        verticalAlignment = Alignment.Bottom,
        horizontalArrangement = Arrangement.End,
    ) {
        AnimatedVisibility(
            visible = state.expanded && state.message.isNotBlank(),
            enter = fadeIn() + scaleIn(),
            exit = fadeOut() + scaleOut(),
        ) {
            Surface(
                modifier = Modifier
                    .widthIn(max = 240.dp)
                    .padding(end = 8.dp)
                    .clickable(onClick = onOpenDetail),
                shape = c.bubbleShape,
                color = c.surface,
                border = BorderStroke(1.5.dp, c.accent.copy(alpha = 0.7f)),
                shadowElevation = 6.dp,
            ) {
                Column(modifier = Modifier.padding(10.dp)) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically,
                    ) {
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            Text(
                                text = themeMode.coachName,
                                style = MaterialTheme.typography.labelMedium,
                                color = c.accent,
                            )
                            Spacer(Modifier.width(6.dp))
                            Box(
                                modifier = Modifier
                                    .size(7.dp)
                                    .clip(CircleShape)
                                    .background(emotionColor),
                            )
                        }
                        IconButton(
                            onClick = onToggleExpand,
                            modifier = Modifier.size(48.dp),
                        ) {
                            Icon(
                                imageVector = Icons.Default.Close,
                                contentDescription = "Свернуть реплику",
                                tint = c.textMuted,
                                modifier = Modifier.size(14.dp),
                            )
                        }
                    }
                    Spacer(Modifier.height(4.dp))
                    Text(
                        text = state.message,
                        style = MaterialTheme.typography.bodyMedium,
                        color = c.textPrimary,
                        maxLines = 3,
                        overflow = TextOverflow.Ellipsis,
                    )
                }
            }
        }

        Box(
            modifier = Modifier
                .size(58.dp)
                .clip(avatarShape)
                .border(2.dp, emotionColor, avatarShape)
                .background(c.surfaceElevated)
                .clickable(onClick = if (state.expanded) onOpenDetail else onToggleExpand),
        ) {
            Image(
                painter = painterResource(id = avatarRes),
                contentDescription = themeMode.coachName,
                contentScale = ContentScale.Crop,
                modifier = Modifier.matchParentSize(),
            )
            Box(
                modifier = Modifier
                    .align(Alignment.BottomEnd)
                    .size(48.dp)
                    .clickable(onClick = onOpenPhotoCheckIn),
                contentAlignment = Alignment.BottomEnd,
            ) {
                Box(
                    modifier = Modifier
                        .size(20.dp)
                        .clip(CircleShape)
                        .background(c.accent),
                    contentAlignment = Alignment.Center,
                ) {
                    Icon(
                        imageVector = Icons.Default.CameraAlt,
                        contentDescription = "Фотоотчёт",
                        tint = if (c.isDark) c.background else androidx.compose.ui.graphics.Color.White,
                        modifier = Modifier.size(12.dp),
                    )
                }
            }
        }
    }
}

@Composable
fun CoachDetailDialog(
    state: CoachBubbleState,
    themeMode: AppThemeMode,
    onDismiss: () -> Unit,
    onOpenPhotoCheckIn: () -> Unit,
) {
    val c = CoachTheme.colors
    val context = LocalContext.current
    val avatarRes = remember(themeMode, state.emotion) {
        CoachAssetResolver.resolveDrawableRes(context, themeMode, state.emotion)
    }

    AlertDialog(
        onDismissRequest = onDismiss,
        containerColor = c.surface,
        shape = c.cardShape,
        title = {
            Row(verticalAlignment = Alignment.CenterVertically) {
                Image(
                    painter = painterResource(id = avatarRes),
                    contentDescription = themeMode.coachName,
                    contentScale = ContentScale.Crop,
                    modifier = Modifier
                        .size(48.dp)
                        .clip(if (themeMode == AppThemeMode.BRUTAL_GYM) c.cardShape else CircleShape)
                        .border(1.5.dp, c.accent, if (themeMode == AppThemeMode.BRUTAL_GYM) c.cardShape else CircleShape),
                )
                Spacer(Modifier.width(12.dp))
                Column {
                    Text(themeMode.coachName, color = c.textPrimary, style = MaterialTheme.typography.titleMedium)
                    CoachBadge(text = state.emotion.label, highlighted = true)
                }
            }
        },
        text = {
            Text(
                text = state.message,
                color = c.textPrimary,
                style = MaterialTheme.typography.bodyMedium,
            )
        },
        confirmButton = {
            TextButton(onClick = {
                onDismiss()
                onOpenPhotoCheckIn()
            }) {
                Text("Фотоотчёт", color = c.accent)
            }
        },
        dismissButton = {
            TextButton(onClick = onDismiss) {
                Text("Понятно", color = c.textSecondary)
            }
        },
    )
}
