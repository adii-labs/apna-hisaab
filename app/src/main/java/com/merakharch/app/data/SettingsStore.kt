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

enum class AppLang {
    EN, HI
}

data class UserSettings(
    val themeMode: ThemeMode = ThemeMode.SYSTEM,
    val appLang: AppLang = AppLang.HI,
    val languageSelected: Boolean = false,
    val monthlyBudget: Double = 0.0,
    val appLockEnabled: Boolean = false,
    val appPasscode: String = "",
    val biometricEnabled: Boolean = false,
    val smsAutoReadEnabled: Boolean = false,
    val autoBackupEnabled: Boolean = true,
    val lastBackupTime: Long = 0L
)

class SettingsStore(private val context: Context) {

    private object Keys {
        val THEME_MODE = stringPreferencesKey("theme_mode")
        val APP_LANG = stringPreferencesKey("app_lang")
        val LANG_SELECTED = booleanPreferencesKey("lang_selected")
        val MONTHLY_BUDGET = doublePreferencesKey("monthly_budget")
        val APP_LOCK_ENABLED = booleanPreferencesKey("app_lock_enabled")
        val APP_PASSCODE = stringPreferencesKey("app_passcode")
        val BIOMETRIC_ENABLED = booleanPreferencesKey("biometric_enabled")
        val SMS_AUTO_READ = booleanPreferencesKey("sms_auto_read")
        val AUTO_BACKUP_ENABLED = booleanPreferencesKey("auto_backup_enabled")
        val LAST_BACKUP_TIME = longPreferencesKey("last_backup_time")
    }

    val settingsFlow: Flow<UserSettings> = context.dataStore.data.map { prefs ->
        val mode = when (prefs[Keys.THEME_MODE]) {
            ThemeMode.LIGHT.name -> ThemeMode.LIGHT
            ThemeMode.DARK.name -> ThemeMode.DARK
            else -> ThemeMode.SYSTEM
        }
        val lang = when (prefs[Keys.APP_LANG]) {
            AppLang.EN.name -> AppLang.EN
            else -> AppLang.HI
        }
        UserSettings(
            themeMode = mode,
            appLang = lang,
            languageSelected = prefs[Keys.LANG_SELECTED] ?: false,
            monthlyBudget = prefs[Keys.MONTHLY_BUDGET] ?: 0.0,
            appLockEnabled = prefs[Keys.APP_LOCK_ENABLED] ?: false,
            appPasscode = prefs[Keys.APP_PASSCODE] ?: "",
            biometricEnabled = prefs[Keys.BIOMETRIC_ENABLED] ?: false,
            smsAutoReadEnabled = prefs[Keys.SMS_AUTO_READ] ?: false,
            autoBackupEnabled = prefs[Keys.AUTO_BACKUP_ENABLED] ?: true,
            lastBackupTime = prefs[Keys.LAST_BACKUP_TIME] ?: 0L
        )
    }

    suspend fun getSettingsOnce(): UserSettings = settingsFlow.first()

    suspend fun setThemeMode(mode: ThemeMode) {
        context.dataStore.edit { it[Keys.THEME_MODE] = mode.name }
    }

    suspend fun setLanguage(lang: AppLang) {
        context.dataStore.edit {
            it[Keys.APP_LANG] = lang.name
            it[Keys.LANG_SELECTED] = true
        }
    }

    suspend fun setMonthlyBudget(amount: Double) {
        context.dataStore.edit { it[Keys.MONTHLY_BUDGET] = amount.coerceAtLeast(0.0) }
    }

    suspend fun setAppLock(enabled: Boolean, passcode: String? = null) {
        context.dataStore.edit { prefs ->
            prefs[Keys.APP_LOCK_ENABLED] = enabled
            if (passcode != null) {
                prefs[Keys.APP_PASSCODE] = passcode
            }
        }
    }

    suspend fun setBiometricEnabled(enabled: Boolean) {
        context.dataStore.edit { it[Keys.BIOMETRIC_ENABLED] = enabled }
    }

    suspend fun setSmsAutoReadEnabled(enabled: Boolean) {
        context.dataStore.edit { it[Keys.SMS_AUTO_READ] = enabled }
    }

    suspend fun setAutoBackupEnabled(enabled: Boolean) {
        context.dataStore.edit { it[Keys.AUTO_BACKUP_ENABLED] = enabled }
    }

    suspend fun setLastBackupTime(timeMillis: Long) {
        context.dataStore.edit { it[Keys.LAST_BACKUP_TIME] = timeMillis }
    }
}
