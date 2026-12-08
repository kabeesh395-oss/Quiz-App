package com.example.data

import android.content.Context
import android.content.SharedPreferences
import com.example.model.AppPreferences
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update

class PreferencesRepository(context: Context) {

    private val prefs: SharedPreferences = context.applicationContext.getSharedPreferences(
        PREFS_NAME,
        Context.MODE_PRIVATE,
    )

    private val _preferences = MutableStateFlow(loadPreferences())
    val preferences: StateFlow<AppPreferences> = _preferences.asStateFlow()

    private fun loadPreferences(): AppPreferences = AppPreferences(
        isDarkMode = prefs.getBoolean(KEY_DARK_MODE, true),
        timedModeEnabled = prefs.getBoolean(KEY_TIMED_MODE, true),
        osNotificationsEnabled = prefs.getBoolean(KEY_OS_NOTIFICATIONS, true),
        streakAlertsEnabled = prefs.getBoolean(KEY_STREAK_ALERTS, true),
        timerAlertsEnabled = prefs.getBoolean(KEY_TIMER_ALERTS, true),
    )

    fun setDarkMode(enabled: Boolean) {
        prefs.edit().putBoolean(KEY_DARK_MODE, enabled).apply()
        _preferences.update { it.copy(isDarkMode = enabled) }
    }

    fun setTimedMode(enabled: Boolean) {
        prefs.edit().putBoolean(KEY_TIMED_MODE, enabled).apply()
        _preferences.update { it.copy(timedModeEnabled = enabled) }
    }

    fun setOsNotificationsEnabled(enabled: Boolean) {
        prefs.edit().putBoolean(KEY_OS_NOTIFICATIONS, enabled).apply()
        _preferences.update { it.copy(osNotificationsEnabled = enabled) }
    }

    fun setStreakAlertsEnabled(enabled: Boolean) {
        prefs.edit().putBoolean(KEY_STREAK_ALERTS, enabled).apply()
        _preferences.update { it.copy(streakAlertsEnabled = enabled) }
    }

    fun setTimerAlertsEnabled(enabled: Boolean) {
        prefs.edit().putBoolean(KEY_TIMER_ALERTS, enabled).apply()
        _preferences.update { it.copy(timerAlertsEnabled = enabled) }
    }

    companion object {
        private const val PREFS_NAME = "quizpulse_prefs"
        private const val KEY_DARK_MODE = "dark_mode"
        private const val KEY_TIMED_MODE = "timed_mode"
        private const val KEY_OS_NOTIFICATIONS = "os_notifications"
        private const val KEY_STREAK_ALERTS = "streak_alerts"
        private const val KEY_TIMER_ALERTS = "timer_alerts"
    }
}
