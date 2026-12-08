package com.merakharch.app.data

import android.content.Context
import androidx.datastore.core.DataStore
import androidx.datastore.preferences.core.Preferences
import androidx.datastore.preferences.core.booleanPreferencesKey
import androidx.datastore.preferences.core.doublePreferencesKey
import androidx.datastore.preferences.core.edit
import androidx.datastore.preferences.core.longPreferencesKey
import androidx.datastore.preferences.core.stringPreferencesKey
import androidx.datastore.preferences.preferencesDataStore
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.flow.map

private val Context.dataStore: DataStore<Preferences> by preferencesDataStore(name = "mera_kharch_settings")

enum class ThemeMode {
    SYSTEM, LIGHT, DARK
}

data class UserSettings(
    val themeMode: ThemeMode = ThemeMode.SYSTEM,
    val monthlyBudget: Double = 0.0,
    val appLockEnabled: Boolean = false,
    val appPin: String = "",
    val biometricEnabled: Boolean = false,
    val smsAutoReadEnabled: Boolean = false,
    val backupTreeUri: String = "",
    val lastBackupTime: Long = 0L
)

class SettingsStore(private val context: Context) {

    private object Keys {
        val THEME_MODE = stringPreferencesKey("theme_mode")
        val MONTHLY_BUDGET = doublePreferencesKey("monthly_budget")
        val APP_LOCK_ENABLED = booleanPreferencesKey("app_lock_enabled")
        val APP_PIN = stringPreferencesKey("app_pin")
        val BIOMETRIC_ENABLED = booleanPreferencesKey("biometric_enabled")
        val SMS_AUTO_READ = booleanPreferencesKey("sms_auto_read")
        val BACKUP_TREE_URI = stringPreferencesKey("backup_tree_uri")
        val LAST_BACKUP_TIME = longPreferencesKey("last_backup_time")
    }

    val settingsFlow: Flow<UserSettings> = context.dataStore.data.map { prefs ->
        val mode = when (prefs[Keys.THEME_MODE]) {
            ThemeMode.LIGHT.name -> ThemeMode.LIGHT
            ThemeMode.DARK.name -> ThemeMode.DARK
            else -> ThemeMode.SYSTEM
        }
        UserSettings(
            themeMode = mode,
            monthlyBudget = prefs[Keys.MONTHLY_BUDGET] ?: 0.0,
            appLockEnabled = prefs[Keys.APP_LOCK_ENABLED] ?: false,
            appPin = prefs[Keys.APP_PIN] ?: "",
            biometricEnabled = prefs[Keys.BIOMETRIC_ENABLED] ?: false,
            smsAutoReadEnabled = prefs[Keys.SMS_AUTO_READ] ?: false,
            backupTreeUri = prefs[Keys.BACKUP_TREE_URI] ?: "",
            lastBackupTime = prefs[Keys.LAST_BACKUP_TIME] ?: 0L
        )
    }

    suspend fun getSettingsOnce(): UserSettings = settingsFlow.first()

    suspend fun setThemeMode(mode: ThemeMode) {
        context.dataStore.edit { it[Keys.THEME_MODE] = mode.name }
    }

    suspend fun setMonthlyBudget(amount: Double) {
        context.dataStore.edit { it[Keys.MONTHLY_BUDGET] = amount.coerceAtLeast(0.0) }
    }

    suspend fun setAppLock(enabled: Boolean, pin: String? = null) {
        context.dataStore.edit { prefs ->
            prefs[Keys.APP_LOCK_ENABLED] = enabled
            if (pin != null) {
                prefs[Keys.APP_PIN] = pin
            }
        }
    }

    suspend fun setBiometricEnabled(enabled: Boolean) {
        context.dataStore.edit { it[Keys.BIOMETRIC_ENABLED] = enabled }
    }

    suspend fun setSmsAutoReadEnabled(enabled: Boolean) {
        context.dataStore.edit { it[Keys.SMS_AUTO_READ] = enabled }
    }

    suspend fun setBackupTreeUri(uriString: String) {
        context.dataStore.edit { it[Keys.BACKUP_TREE_URI] = uriString }
    }

    suspend fun setLastBackupTime(timeMillis: Long) {
        context.dataStore.edit { it[Keys.LAST_BACKUP_TIME] = timeMillis }
    }
}
