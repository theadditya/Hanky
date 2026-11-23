package com.theadditya.hanky.data.repository

import android.content.Context
import androidx.datastore.core.DataStore
import androidx.datastore.preferences.core.Preferences
import androidx.datastore.preferences.core.booleanPreferencesKey
import androidx.datastore.preferences.core.edit
import androidx.datastore.preferences.core.intPreferencesKey
import androidx.datastore.preferences.core.longPreferencesKey
import androidx.datastore.preferences.core.stringPreferencesKey
import androidx.datastore.preferences.preferencesDataStore
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.map

val Context.dataStore: DataStore<Preferences> by preferencesDataStore(name = "hanky_preferences")

class PreferencesManager(private val context: Context) {

    companion object {
        val KEY_SLEEP_HOURS = intPreferencesKey("sleep_hours")
        val KEY_WAKE_HOUR = intPreferencesKey("wake_hour")
        val KEY_BEDTIME_HOUR = intPreferencesKey("bedtime_hour")
        val KEY_CURRENT_STREAK = intPreferencesKey("current_streak")
        val KEY_LONGEST_STREAK = intPreferencesKey("longest_streak")
        val KEY_USER_NAME = stringPreferencesKey("user_name")
        val KEY_USER_BIO = stringPreferencesKey("user_bio")

        val KEY_LOGGED_IN_USER_ID = longPreferencesKey("logged_in_user_id")
        val KEY_IS_LOGGED_IN = booleanPreferencesKey("is_logged_in")

        val KEY_THEME_MODE = stringPreferencesKey("theme_mode") // "SYSTEM", "LIGHT", "DARK"
        val KEY_COLOR_THEME = stringPreferencesKey("color_theme") // "HANKY_ORCHID", "CYBER_INDIGO", "SOLAR_AMBER", "MONOCHROME", "EMERALD_SAGE"
        val KEY_FONT_SCALE = stringPreferencesKey("font_scale") // "SMALL", "DEFAULT", "LARGE"

        val KEY_CUSTOM_ALARM_URI = stringPreferencesKey("custom_alarm_uri")
        val KEY_CUSTOM_ALARM_TITLE = stringPreferencesKey("custom_alarm_title")
    }

    val customAlarmUri: Flow<String?> = context.dataStore.data.map { prefs ->
        prefs[KEY_CUSTOM_ALARM_URI]
    }

    val customAlarmTitle: Flow<String> = context.dataStore.data.map { prefs ->
        prefs[KEY_CUSTOM_ALARM_TITLE] ?: "Default System Alarm"
    }

    val sleepHours: Flow<Int> = context.dataStore.data.map { prefs ->
        prefs[KEY_SLEEP_HOURS] ?: 8
    }

    val wakeHour: Flow<Int> = context.dataStore.data.map { prefs ->
        prefs[KEY_WAKE_HOUR] ?: 7
    }

    val bedtimeHour: Flow<Int> = context.dataStore.data.map { prefs ->
        prefs[KEY_BEDTIME_HOUR] ?: 23
    }

    val currentStreak: Flow<Int> = context.dataStore.data.map { prefs ->
        prefs[KEY_CURRENT_STREAK] ?: 0
    }

    val userName: Flow<String> = context.dataStore.data.map { prefs ->
        prefs[KEY_USER_NAME] ?: "Focus Master"
    }

    val userBio: Flow<String> = context.dataStore.data.map { prefs ->
        prefs[KEY_USER_BIO] ?: "Relentless execution. No distractions."
    }

    val currentUserId: Flow<Long> = context.dataStore.data.map { prefs ->
        prefs[KEY_LOGGED_IN_USER_ID] ?: -1L
    }

    val isLoggedIn: Flow<Boolean> = context.dataStore.data.map { prefs ->
        prefs[KEY_IS_LOGGED_IN] ?: false
    }

    val themeMode: Flow<String> = context.dataStore.data.map { prefs ->
        prefs[KEY_THEME_MODE] ?: "LIGHT"
    }

    val colorTheme: Flow<String> = context.dataStore.data.map { prefs ->
        prefs[KEY_COLOR_THEME] ?: "HANKY_ORCHID"
    }

    val fontScale: Flow<String> = context.dataStore.data.map { prefs ->
        prefs[KEY_FONT_SCALE] ?: "DEFAULT"
    }

    suspend fun setThemeMode(mode: String) {
        context.dataStore.edit { prefs ->
            prefs[KEY_THEME_MODE] = mode
        }
    }

    suspend fun setColorTheme(theme: String) {
        context.dataStore.edit { prefs ->
            prefs[KEY_COLOR_THEME] = theme
        }
    }

    suspend fun setFontScale(scale: String) {
        context.dataStore.edit { prefs ->
            prefs[KEY_FONT_SCALE] = scale
        }
    }

    suspend fun setLoggedInUser(userId: Long) {
        context.dataStore.edit { prefs ->
            prefs[KEY_LOGGED_IN_USER_ID] = userId
            prefs[KEY_IS_LOGGED_IN] = true
        }
    }

    suspend fun clearSession() {
        context.dataStore.edit { prefs ->
            prefs[KEY_LOGGED_IN_USER_ID] = -1L
            prefs[KEY_IS_LOGGED_IN] = false
        }
    }

    suspend fun updateSleepHours(hours: Int) {
        context.dataStore.edit { prefs ->
            prefs[KEY_SLEEP_HOURS] = hours
        }
    }

    suspend fun updateSchedule(wake: Int, bed: Int) {
        context.dataStore.edit { prefs ->
            prefs[KEY_WAKE_HOUR] = wake
            prefs[KEY_BEDTIME_HOUR] = bed
        }
    }

    suspend fun updateStreak(newStreak: Int) {
        context.dataStore.edit { prefs ->
            prefs[KEY_CURRENT_STREAK] = newStreak
            val currentLongest = prefs[KEY_LONGEST_STREAK] ?: 0
            if (newStreak > currentLongest) {
                prefs[KEY_LONGEST_STREAK] = newStreak
            }
        }
    }

    suspend fun updateProfile(name: String, bio: String) {
        context.dataStore.edit { prefs ->
            prefs[KEY_USER_NAME] = name
            prefs[KEY_USER_BIO] = bio
        }
    }

    suspend fun setCustomAlarmTone(uri: String?, title: String?) {
        context.dataStore.edit { prefs ->
            if (uri != null) {
                prefs[KEY_CUSTOM_ALARM_URI] = uri
            } else {
                prefs.remove(KEY_CUSTOM_ALARM_URI)
            }
            if (title != null) {
                prefs[KEY_CUSTOM_ALARM_TITLE] = title
            } else {
                prefs.remove(KEY_CUSTOM_ALARM_TITLE)
            }
        }
    }
}
