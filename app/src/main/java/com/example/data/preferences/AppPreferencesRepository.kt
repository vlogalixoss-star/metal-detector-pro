package com.example.data.preferences

import android.content.Context
import androidx.datastore.core.DataStore
import androidx.datastore.preferences.core.Preferences
import androidx.datastore.preferences.core.booleanPreferencesKey
import androidx.datastore.preferences.core.edit
import androidx.datastore.preferences.core.floatPreferencesKey
import androidx.datastore.preferences.core.stringPreferencesKey
import androidx.datastore.preferences.preferencesDataStore
import com.example.core.detection.AlertPattern
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.map

private val Context.dataStore: DataStore<Preferences> by preferencesDataStore(name = "metal_detector_prefs")

data class UserPreferences(
    val onboardingCompleted: Boolean = false,
    val languageCode: String = "en",
    val soundEnabled: Boolean = true,
    val vibrationEnabled: Boolean = true,
    val alertVolume: Float = 0.8f,
    val alertPattern: AlertPattern = AlertPattern.SONAR_PING,
    val activeUsername: String? = null,
    val extendedSpectrumUnlocked: Boolean = false
)

class AppPreferencesRepository(private val context: Context) {

    private object Keys {
        val ONBOARDING_COMPLETED = booleanPreferencesKey("onboarding_completed")
        val LANGUAGE_CODE = stringPreferencesKey("language_code")
        val SOUND_ENABLED = booleanPreferencesKey("sound_enabled")
        val VIBRATION_ENABLED = booleanPreferencesKey("vibration_enabled")
        val ALERT_VOLUME = floatPreferencesKey("alert_volume")
        val ALERT_PATTERN = stringPreferencesKey("alert_pattern")
        val ACTIVE_USERNAME = stringPreferencesKey("active_username")
        val EXTENDED_SPECTRUM_UNLOCKED = booleanPreferencesKey("extended_spectrum_unlocked")
    }

    val preferencesFlow: Flow<UserPreferences> = context.dataStore.data.map { prefs ->
        val patternName = prefs[Keys.ALERT_PATTERN] ?: AlertPattern.SONAR_PING.name
        val pattern = runCatching { AlertPattern.valueOf(patternName) }.getOrDefault(AlertPattern.SONAR_PING)
        UserPreferences(
            onboardingCompleted = prefs[Keys.ONBOARDING_COMPLETED] ?: false,
            languageCode = prefs[Keys.LANGUAGE_CODE] ?: "en",
            soundEnabled = prefs[Keys.SOUND_ENABLED] ?: true,
            vibrationEnabled = prefs[Keys.VIBRATION_ENABLED] ?: true,
            alertVolume = prefs[Keys.ALERT_VOLUME] ?: 0.8f,
            alertPattern = pattern,
            activeUsername = prefs[Keys.ACTIVE_USERNAME]?.takeIf { it.isNotBlank() },
            extendedSpectrumUnlocked = prefs[Keys.EXTENDED_SPECTRUM_UNLOCKED] ?: false
        )
    }

    suspend fun setOnboardingCompleted(completed: Boolean) {
        context.dataStore.edit { it[Keys.ONBOARDING_COMPLETED] = completed }
    }

    suspend fun setLanguageCode(code: String) {
        context.dataStore.edit { it[Keys.LANGUAGE_CODE] = code }
    }

    suspend fun setSoundEnabled(enabled: Boolean) {
        context.dataStore.edit { it[Keys.SOUND_ENABLED] = enabled }
    }

    suspend fun setVibrationEnabled(enabled: Boolean) {
        context.dataStore.edit { it[Keys.VIBRATION_ENABLED] = enabled }
    }

    suspend fun setAlertVolume(volume: Float) {
        context.dataStore.edit { it[Keys.ALERT_VOLUME] = volume.coerceIn(0f, 1f) }
    }

    suspend fun setAlertPattern(pattern: AlertPattern) {
        context.dataStore.edit { it[Keys.ALERT_PATTERN] = pattern.name }
    }

    suspend fun setActiveUsername(username: String?) {
        context.dataStore.edit {
            if (username.isNullOrBlank()) {
                it.remove(Keys.ACTIVE_USERNAME)
            } else {
                it[Keys.ACTIVE_USERNAME] = username
            }
        }
    }

    suspend fun setExtendedSpectrumUnlocked(unlocked: Boolean) {
        context.dataStore.edit { it[Keys.EXTENDED_SPECTRUM_UNLOCKED] = unlocked }
    }
}
