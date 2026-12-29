package com.aigymcoach.app.data.local

import android.content.Context
import androidx.datastore.preferences.core.edit
import androidx.datastore.preferences.core.stringPreferencesKey
import androidx.datastore.preferences.preferencesDataStore
import kotlinx.coroutines.flow.first

private val Context.activeWorkoutDataStore by preferencesDataStore(name = "ai_gym_coach_active_workout")

/**
 * Persists the in-progress workout as a JSON string so it survives process death.
 * Null removes the saved workout.
 */
class ActiveWorkoutStore(private val context: Context) {

    private object Keys {
        val JSON = stringPreferencesKey("active_workout_json")
    }

    suspend fun save(json: String?) {
        context.activeWorkoutDataStore.edit { prefs ->
            if (json == null) prefs.remove(Keys.JSON) else prefs[Keys.JSON] = json
        }
    }

    suspend fun load(): String? = context.activeWorkoutDataStore.data.first()[Keys.JSON]
}
