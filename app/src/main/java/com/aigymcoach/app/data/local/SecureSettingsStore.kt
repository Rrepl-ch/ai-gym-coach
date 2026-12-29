package com.aigymcoach.app.data.local

import android.content.Context
import android.security.keystore.KeyGenParameterSpec
import android.security.keystore.KeyProperties
import android.util.Base64
import android.util.Log
import androidx.datastore.preferences.core.edit
import androidx.datastore.preferences.core.stringPreferencesKey
import androidx.datastore.preferences.preferencesDataStore
import com.aigymcoach.app.domain.model.AppThemeMode
import com.aigymcoach.app.domain.model.LlmSettings
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.flow.map
import java.security.KeyStore
import javax.crypto.Cipher
import javax.crypto.KeyGenerator
import javax.crypto.SecretKey
import javax.crypto.spec.GCMParameterSpec

private val Context.settingsDataStore by preferencesDataStore(name = "ai_gym_coach_settings")

/**
 * Encrypts sensitive API keys using Android Keystore AES-256-GCM before storing in DataStore.
 */
class SecureSettingsStore(private val context: Context) {

    private object Keys {
        val BASE_URL = stringPreferencesKey("llm_base_url")
        val API_KEY_ENC = stringPreferencesKey("llm_api_key_enc")
        val MODEL_ID = stringPreferencesKey("llm_model_id")
        val VISION_MODEL_ID = stringPreferencesKey("llm_vision_model_id")
        val THEME_MODE = stringPreferencesKey("app_theme_mode")
        val CUSTOM_EXERCISE_URL = stringPreferencesKey("custom_exercise_url")
        val CUSTOM_EXERCISE_KEY_ENC = stringPreferencesKey("custom_exercise_key_enc")
    }

    val themeModeFlow: Flow<AppThemeMode> = context.settingsDataStore.data.map { prefs ->
        val raw = prefs[Keys.THEME_MODE] ?: AppThemeMode.BRUTAL_GYM.name
        runCatching { AppThemeMode.valueOf(raw) }.getOrDefault(AppThemeMode.BRUTAL_GYM)
    }

    val llmSettingsFlow: Flow<LlmSettings> = context.settingsDataStore.data.map { prefs ->
        LlmSettings(
            baseUrl = prefs[Keys.BASE_URL]?.ifBlank { LlmSettings.DEFAULT_OPENROUTER_BASE_URL }
                ?: LlmSettings.DEFAULT_OPENROUTER_BASE_URL,
            apiKey = decrypt(prefs[Keys.API_KEY_ENC].orEmpty()),
            modelId = prefs[Keys.MODEL_ID]?.ifBlank { LlmSettings.DEFAULT_MODEL_ID }
                ?: LlmSettings.DEFAULT_MODEL_ID,
            visionModelId = prefs[Keys.VISION_MODEL_ID].orEmpty(),
            customExerciseApiUrl = prefs[Keys.CUSTOM_EXERCISE_URL].orEmpty(),
            customExerciseApiKey = decrypt(prefs[Keys.CUSTOM_EXERCISE_KEY_ENC].orEmpty()),
        )
    }

    suspend fun getLlmSettings(): LlmSettings = llmSettingsFlow.first()

    suspend fun saveThemeMode(mode: AppThemeMode) {
        context.settingsDataStore.edit { prefs ->
            prefs[Keys.THEME_MODE] = mode.name
        }
    }

    suspend fun saveLlmSettings(settings: LlmSettings) {
        context.settingsDataStore.edit { prefs ->
            prefs[Keys.BASE_URL] = settings.baseUrl.trim().ifBlank { LlmSettings.DEFAULT_OPENROUTER_BASE_URL }
            prefs[Keys.API_KEY_ENC] = encrypt(settings.apiKey.trim()) ?: prefs[Keys.API_KEY_ENC].orEmpty()
            prefs[Keys.MODEL_ID] = settings.modelId.trim().ifBlank { LlmSettings.DEFAULT_MODEL_ID }
            prefs[Keys.VISION_MODEL_ID] = settings.visionModelId.trim()
            prefs[Keys.CUSTOM_EXERCISE_URL] = settings.customExerciseApiUrl.trim()
            prefs[Keys.CUSTOM_EXERCISE_KEY_ENC] = encrypt(settings.customExerciseApiKey.trim()) ?: prefs[Keys.CUSTOM_EXERCISE_KEY_ENC].orEmpty()
        }
    }

    private fun getOrCreateKey(): SecretKey {
        val keyStore = KeyStore.getInstance("AndroidKeyStore").apply { load(null) }
        val existing = keyStore.getKey(KEY_ALIAS, null) as? SecretKey
        if (existing != null) return existing

        val generator = KeyGenerator.getInstance(KeyProperties.KEY_ALGORITHM_AES, "AndroidKeyStore")
        val spec = KeyGenParameterSpec.Builder(
            KEY_ALIAS,
            KeyProperties.PURPOSE_ENCRYPT or KeyProperties.PURPOSE_DECRYPT,
        )
            .setBlockModes(KeyProperties.BLOCK_MODE_GCM)
            .setEncryptionPaddings(KeyProperties.ENCRYPTION_PADDING_NONE)
            .setKeySize(256)
            .build()
        generator.init(spec)
        return generator.generateKey()
    }

    private fun encrypt(plainText: String): String? {
        if (plainText.isEmpty()) return ""
        return runCatching {
            val cipher = Cipher.getInstance("AES/GCM/NoPadding")
            cipher.init(Cipher.ENCRYPT_MODE, getOrCreateKey())
            val iv = cipher.iv
            val ciphertext = cipher.doFinal(plainText.toByteArray(Charsets.UTF_8))
            val combined = ByteArray(iv.size + ciphertext.size)
            System.arraycopy(iv, 0, combined, 0, iv.size)
            System.arraycopy(ciphertext, 0, combined, iv.size, ciphertext.size)
            Base64.encodeToString(combined, Base64.NO_WRAP)
        }.getOrNull()
    }

    private fun decrypt(encoded: String): String {
        if (encoded.isEmpty()) return ""
        return runCatching {
            val combined = Base64.decode(encoded, Base64.NO_WRAP)
            if (combined.size <= IV_LENGTH) {
                Log.w(TAG, "Failed to decrypt settings: invalid encrypted payload")
                return ""
            }
            val iv = combined.copyOfRange(0, IV_LENGTH)
            val ciphertext = combined.copyOfRange(IV_LENGTH, combined.size)
            val cipher = Cipher.getInstance("AES/GCM/NoPadding")
            cipher.init(Cipher.DECRYPT_MODE, getOrCreateKey(), GCMParameterSpec(128, iv))
            String(cipher.doFinal(ciphertext), Charsets.UTF_8)
        }.getOrElse { error ->
            Log.w(TAG, "Failed to decrypt settings", error)
            ""
        }
    }

    private companion object {
        const val TAG = "SecureSettingsStore"
        const val KEY_ALIAS = "ai_gym_coach_api_key_aes"
        const val IV_LENGTH = 12
    }
}
