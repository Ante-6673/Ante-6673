package com.example.security

import android.content.Context
import androidx.datastore.preferences.core.booleanPreferencesKey
import androidx.datastore.preferences.core.edit
import androidx.datastore.preferences.core.stringPreferencesKey
import androidx.datastore.preferences.preferencesDataStore
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.map

private val Context.dataStore by preferencesDataStore(name = "ethipay_settings")

data class UserSettings(
    val biometricLockEnabled: Boolean = false,
    val languageCode: String = "en",
    val demoSeeded: Boolean = false
)

class SecurePreferences(private val context: Context) {
    private object Keys {
        val BIOMETRIC_LOCK = booleanPreferencesKey("biometric_lock_enabled")
        val LANGUAGE_CODE = stringPreferencesKey("language_code")
        val DEMO_SEEDED = booleanPreferencesKey("demo_seeded")
    }

    val settingsFlow: Flow<UserSettings> = context.dataStore.data.map { prefs ->
        UserSettings(
            biometricLockEnabled = prefs[Keys.BIOMETRIC_LOCK] ?: false,
            languageCode = prefs[Keys.LANGUAGE_CODE] ?: "en",
            demoSeeded = prefs[Keys.DEMO_SEEDED] ?: false
        )
    }

    suspend fun setBiometricLock(enabled: Boolean) {
        context.dataStore.edit { it[Keys.BIOMETRIC_LOCK] = enabled }
    }

    suspend fun setLanguageCode(code: String) {
        context.dataStore.edit { it[Keys.LANGUAGE_CODE] = code }
    }

    suspend fun markDemoSeeded() {
        context.dataStore.edit { it[Keys.DEMO_SEEDED] = true }
    }
}
