package com.aigymcoach.app.presentation.components

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ColumnScope
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.AutoAwesome
import androidx.compose.material.icons.filled.Bolt
import androidx.compose.material.icons.filled.Favorite
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.aigymcoach.app.domain.model.AppThemeMode
import com.aigymcoach.app.domain.model.KbjuTargets
import com.aigymcoach.app.domain.model.RankProgress
import com.aigymcoach.app.domain.model.RankTier
import com.aigymcoach.app.presentation.theme.CoachTheme

val ScreenBottomPadding = 110.dp

@Composable
fun CoachCard(
    modifier: Modifier = Modifier,
    elevated: Boolean = false,
    accentBorder: Boolean = false,
    contentPadding: PaddingValues = PaddingValues(16.dp),
    onClick: (() -> Unit)? = null,
    content: @Composable ColumnScope.() -> Unit,
) {
    val c = CoachTheme.colors
    val bg = if (elevated) c.surfaceElevated else c.surface
    val borderColor = if (accentBorder) c.accent else c.border
    val clickMod = if (onClick != null) Modifier.clickable(onClick = onClick) else Modifier

    Surface(
        modifier = modifier
            .fillMaxWidth()
            .then(clickMod),
        shape = c.cardShape,
        color = bg,
        border = BorderStroke(c.borderWidth, borderColor),
        shadowElevation = if (c.mode == AppThemeMode.ANIME_KAWAII) 2.dp else 0.dp,
    ) {
        Column(
            modifier = Modifier.padding(contentPadding),
            content = content,
        )
    }
}

@Composable
fun CoachBadge(
    text: String,
    modifier: Modifier = Modifier,
    highlighted: Boolean = false,
    colorOverride: Color? = null,
) {
    val c = CoachTheme.colors
    val bg = when {
        colorOverride != null -> colorOverride.copy(alpha = 0.16f)
        highlighted -> c.accentSoft
        else -> c.surfaceHighlight
    }
    val fg = when {
        colorOverride != null -> colorOverride
        highlighted -> c.accent
        else -> c.textSecondary
    }
    val borderColor = if (highlighted || colorOverride != null) fg.copy(alpha = 0.45f) else c.border

    Box(
        modifier = modifier
            .clip(c.chipShape)
            .background(bg)
            .border(1.dp, borderColor, c.chipShape)
            .padding(horizontal = 10.dp, vertical = 4.dp),
        contentAlignment = Alignment.Center,
    ) {
        Text(
            text = text,
            style = MaterialTheme.typography.labelSmall,
            color = fg,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis,
        )
    }
}

@Composable
fun CoachPrimaryButton(
    text: String,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
    enabled: Boolean = true,
) {
    val c = CoachTheme.colors
    Button(
        onClick = onClick,
        enabled = enabled,
        modifier = modifier.height(50.dp),
        shape = c.buttonShape,
        colors = ButtonDefaults.buttonColors(
            containerColor = c.accent,
            contentColor = if (c.isDark) Color(0xFF141414) else Color.White,
            disabledContainerColor = c.surfaceHighlight,
            disabledContentColor = c.textMuted,
        ),
    ) {
        Text(
            text = if (c.mode == AppThemeMode.BRUTAL_GYM) text.uppercase() else text,
            style = MaterialTheme.typography.labelMedium,
            fontSize = 14.sp,
            fontWeight = FontWeight.Bold,
        )
    }
}

@Composable
fun CoachSecondaryButton(
    text: String,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
    enabled: Boolean = true,
) {
    val c = CoachTheme.colors
    OutlinedButton(
        onClick = onClick,
        enabled = enabled,
        modifier = modifier.height(48.dp),
        shape = c.buttonShape,
        border = BorderStroke(1.5.dp, c.border),
        colors = ButtonDefaults.outlinedButtonColors(contentColor = c.textPrimary),
    ) {
        Text(
            text = if (c.mode == AppThemeMode.BRUTAL_GYM) text.uppercase() else text,
            style = MaterialTheme.typography.labelMedium,
            fontSize = 13.sp,
        )
    }
}

@Composable
fun CompactRankBar(
    rankProgress: RankProgress,
    modifier: Modifier = Modifier,
) {
    val c = CoachTheme.colors
    val tier = rankProgress.currentTier
    val next = rankProgress.nextTier

    CoachCard(
        modifier = modifier,
        contentPadding = PaddingValues(horizontal = 14.dp, vertical = 10.dp),
    ) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.SpaceBetween,
        ) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                Box(
                    modifier = Modifier
                        .size(28.dp)
                        .clip(if (c.mode == AppThemeMode.BRUTAL_GYM) c.chipShape else CircleShape)
                        .background(c.accentSoft)
                        .border(1.dp, c.accent, if (c.mode == AppThemeMode.BRUTAL_GYM) c.chipShape else CircleShape),
                    contentAlignment = Alignment.Center,
                ) {
                    Icon(
                        imageVector = if (c.mode == AppThemeMode.BRUTAL_GYM) Icons.Default.Bolt else Icons.Default.Favorite,
                        contentDescription = null,
                        tint = c.accent,
                        modifier = Modifier.size(16.dp),
                    )
                }
                Spacer(Modifier.width(10.dp))
                Column {
                    Text(
                        text = tier.title,
                        style = MaterialTheme.typography.titleMedium,
                        color = c.textPrimary,
                    )
                    Text(
                        text = "Ранг ${tier.level} из ${RankTier.entries.size}",
                        style = MaterialTheme.typography.labelSmall,
                        color = c.textMuted,
                    )
                }
            }
            Column(horizontalAlignment = Alignment.End) {
                Text(
                    text = "${rankProgress.totalXp} XP",
                    style = MaterialTheme.typography.labelMedium,
                    color = c.accent,
                )
                Text(
                    text = if (next != null) "До ${next.title}: ${rankProgress.xpRemaining}" else "Максимум",
                    style = MaterialTheme.typography.labelSmall,
                    color = c.textMuted,
                )
            }
        }
        Spacer(Modifier.height(8.dp))
        LinearProgressIndicator(
            progress = { rankProgress.progressToNext },
            modifier = Modifier
                .fillMaxWidth()
                .height(6.dp)
                .clip(c.chipShape),
            color = c.accent,
            trackColor = c.surfaceHighlight,
            strokeCap = if (c.mode == AppThemeMode.BRUTAL_GYM) StrokeCap.Square else StrokeCap.Round,
        )
    }
}

@Composable
fun KbjuSummaryCard(
    dayLabel: String,
    kbju: KbjuTargets,
    modifier: Modifier = Modifier,
) {
    val c = CoachTheme.colors
    CoachCard(
        modifier = modifier,
        contentPadding = PaddingValues(14.dp),
    ) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically,
        ) {
            Text(
                text = "КБЖУ на сегодня",
                style = MaterialTheme.typography.titleMedium,
                color = c.textPrimary,
            )
            CoachBadge(text = dayLabel, highlighted = true)
        }
        Spacer(Modifier.height(12.dp))
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(8.dp),
        ) {
            KbjuMetricBlock("Ккал", "${kbju.calories}", Modifier.weight(1.2f), emphasize = true)
            KbjuMetricBlock("Белки", "${kbju.proteinG} г", Modifier.weight(1f))
            KbjuMetricBlock("Жиры", "${kbju.fatG} г", Modifier.weight(1f))
            KbjuMetricBlock("Угли", "${kbju.carbsG} г", Modifier.weight(1f))
        }
    }
}

@Composable
private fun KbjuMetricBlock(
    label: String,
    value: String,
    modifier: Modifier = Modifier,
    emphasize: Boolean = false,
) {
    val c = CoachTheme.colors
    Column(
        modifier = modifier
            .clip(c.chipShape)
            .background(if (emphasize) c.accentSoft else c.surfaceElevated)
            .border(1.dp, if (emphasize) c.accent.copy(alpha = 0.5f) else c.border, c.chipShape)
            .padding(vertical = 8.dp, horizontal = 6.dp),
        horizontalAlignment = Alignment.CenterHorizontally,
    ) {
        Text(
            text = value,
            style = MaterialTheme.typography.titleMedium,
            fontSize = if (emphasize) 16.sp else 14.sp,
            color = if (emphasize) c.accent else c.textPrimary,
            maxLines = 1,
        )
        Text(
            text = label,
            style = MaterialTheme.typography.labelSmall,
            color = c.textMuted,
        )
    }
}

@Composable
fun ThemeDecorativeTag(text: String) {
    val c = CoachTheme.colors
    Row(verticalAlignment = Alignment.CenterVertically) {
        if (c.mode == AppThemeMode.ANIME_KAWAII) {
            Icon(
                imageVector = Icons.Default.AutoAwesome,
                contentDescription = null,
                tint = c.accentSecondary,
                modifier = Modifier.size(14.dp),
            )
            Spacer(Modifier.width(4.dp))
        }
        Text(
            text = if (c.mode == AppThemeMode.BRUTAL_GYM) text.uppercase() else text,
            style = MaterialTheme.typography.labelSmall,
            color = c.textMuted,
        )
    }
}
