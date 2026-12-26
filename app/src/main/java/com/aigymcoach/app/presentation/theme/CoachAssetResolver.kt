package com.aigymcoach.app.presentation.theme

import android.content.Context
import com.aigymcoach.app.R
import com.aigymcoach.app.domain.model.AppThemeMode
import com.aigymcoach.app.domain.model.CoachEmotion

/**
 * Modular emotion asset resolver.
 * Drop replacement files into res/drawable-nodpi named:
 * - coach_vasilis_idle, coach_vasilis_motivate, coach_vasilis_proud, coach_vasilis_strict, coach_vasilis_thinking
 * - coach_yuki_idle, coach_yuki_motivate, coach_yuki_proud, coach_yuki_worried, coach_yuki_thinking
 */
object CoachAssetResolver {

    fun resolveDrawableRes(
        context: Context,
        mode: AppThemeMode,
        emotion: CoachEmotion,
    ): Int {
        val prefix = when (mode) {
            AppThemeMode.BRUTAL_GYM -> "coach_vasilis"
            AppThemeMode.ANIME_KAWAII -> "coach_yuki"
        }
        val suffix = when (emotion) {
            CoachEmotion.IDLE -> "idle"
            CoachEmotion.MOTIVATE -> "motivate"
            CoachEmotion.PROUD -> "proud"
            CoachEmotion.STRICT_OR_WORRIED -> if (mode == AppThemeMode.BRUTAL_GYM) "strict" else "worried"
            CoachEmotion.THINKING -> "thinking"
        }
        val dynamicId = context.resources.getIdentifier(
            "${prefix}_$suffix",
            "drawable",
            context.packageName,
        )
        if (dynamicId != 0) return dynamicId

        return when (mode) {
            AppThemeMode.BRUTAL_GYM -> R.drawable.coach_vasilis_idle
            AppThemeMode.ANIME_KAWAII -> R.drawable.coach_yuki_idle
        }
    }
}
