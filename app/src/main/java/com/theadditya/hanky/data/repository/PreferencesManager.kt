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
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.launch

val Context.dataStore: DataStore<Preferences> by preferencesDataStore(name = "hanky_preferences")

class PreferencesManager(private val context: Context) {

    private val fastPrefs = context.getSharedPreferences("hanky_fast_prefs", Context.MODE_PRIVATE)
    private val scope = CoroutineScope(SupervisorJob() + Dispatchers.IO)

    companion object {
        val KEY_SLEEP_HOURS = intPreferencesKey("sleep_hours")
        val KEY_WAKE_HOUR = intPreferencesKey("wake_hour")
        val KEY_WAKE_MINUTE = intPreferencesKey("wake_minute")
        val KEY_BEDTIME_HOUR = intPreferencesKey("bedtime_hour")
        val KEY_BEDTIME_MINUTE = intPreferencesKey("bedtime_minute")
        val KEY_BEDTIME_ALARM_ENABLED = booleanPreferencesKey("bedtime_alarm_enabled")

        val KEY_CURRENT_STREAK = intPreferencesKey("current_streak")
        val KEY_LONGEST_STREAK = intPreferencesKey("longest_streak")
        val KEY_USER_NAME = stringPreferencesKey("user_name")
        val KEY_USER_BIO = stringPreferencesKey("user_bio")

        val KEY_LOGGED_IN_USER_ID = longPreferencesKey("logged_in_user_id")
        val KEY_IS_LOGGED_IN = booleanPreferencesKey("is_logged_in")

        val KEY_THEME_MODE = stringPreferencesKey("theme_mode") // "SYSTEM", "LIGHT", "DARK"
        val KEY_COLOR_THEME = stringPreferencesKey("color_theme") // "HANKY_ORCHID", "CYBER_INDIGO", "SOLAR_AMBER", "MONOCHROME", "EMERALD_SAGE"
        val KEY_FONT_SCALE = stringPreferencesKey("font_scale") // "SMALL", "DEFAULT", "LARGE"
        val KEY_PROFILE_PICTURE_URI = stringPreferencesKey("profile_picture_uri")

        val KEY_CUSTOM_ALARM_URI = stringPreferencesKey("custom_alarm_uri")
        val KEY_CUSTOM_ALARM_TITLE = stringPreferencesKey("custom_alarm_title")
        val KEY_CUSTOM_NOTIFICATION_URI = stringPreferencesKey("custom_notification_uri")
        val KEY_CUSTOM_NOTIFICATION_TITLE = stringPreferencesKey("custom_notification_title")

        val KEY_INACTIVITY_REMINDER_ENABLED = booleanPreferencesKey("inactivity_reminder_enabled")
        val KEY_INACTIVITY_INTERVAL_MINUTES = intPreferencesKey("inactivity_interval_minutes")
        val KEY_NOTIFICATION_PERSONA = stringPreferencesKey("notification_persona")
    }

    // Synchronously cached values available at Frame 0 (zero UI jump / layout shift)
    val cachedThemeMode: String = fastPrefs.getString(KEY_THEME_MODE.name, "LIGHT") ?: "LIGHT"
    val cachedColorTheme: String = fastPrefs.getString(KEY_COLOR_THEME.name, "HANKY_ORCHID") ?: "HANKY_ORCHID"
    val cachedFontScale: String = fastPrefs.getString(KEY_FONT_SCALE.name, "DEFAULT") ?: "DEFAULT"
    val cachedProfilePictureUri: String? = fastPrefs.getString(KEY_PROFILE_PICTURE_URI.name, null)
    private val initialUserId: Long = fastPrefs.getLong(KEY_LOGGED_IN_USER_ID.name, -1L)
    private val initialIsLoggedIn: Boolean = fastPrefs.getBoolean(KEY_IS_LOGGED_IN.name, false)
    val cachedUserName: String = fastPrefs.getString(KEY_USER_NAME.name, "Focus Master") ?: "Focus Master"
    val cachedUserBio: String = fastPrefs.getString(KEY_USER_BIO.name, "Relentless execution. No distractions.") ?: "Relentless execution. No distractions."
    val cachedCurrentStreak: Int = fastPrefs.getInt(KEY_CURRENT_STREAK.name, 0)

    // Sleep Schedule & Bedtime Tracking (Default: 12:00 AM Bedtime -> 6:00 AM Wake Alarm = 6 hours)
    val cachedWakeHour: Int = fastPrefs.getInt(KEY_WAKE_HOUR.name, 6)
    val cachedWakeMinute: Int = fastPrefs.getInt(KEY_WAKE_MINUTE.name, 0)
    val cachedBedtimeHour: Int = fastPrefs.getInt(KEY_BEDTIME_HOUR.name, 0) // 12 AM (midnight)
    val cachedBedtimeMinute: Int = fastPrefs.getInt(KEY_BEDTIME_MINUTE.name, 0)
    val cachedBedtimeAlarmEnabled: Boolean = fastPrefs.getBoolean(KEY_BEDTIME_ALARM_ENABLED.name, true)
    val cachedSleepHours: Int = fastPrefs.getInt(KEY_SLEEP_HOURS.name, 6)
    val cachedInactivityReminderEnabled: Boolean = fastPrefs.getBoolean(KEY_INACTIVITY_REMINDER_ENABLED.name, true)
    val cachedInactivityIntervalMinutes: Int = fastPrefs.getInt(KEY_INACTIVITY_INTERVAL_MINUTES.name, 60)
    val cachedNotificationPersona: String = fastPrefs.getString(KEY_NOTIFICATION_PERSONA.name, "SHARP_PRO") ?: "SHARP_PRO"
    val cachedCustomAlarmUri: String? = fastPrefs.getString(KEY_CUSTOM_ALARM_URI.name, null)
    val cachedCustomAlarmTitle: String = fastPrefs.getString(KEY_CUSTOM_ALARM_TITLE.name, "Default System Alarm") ?: "Default System Alarm"
    val cachedCustomNotificationUri: String? = fastPrefs.getString(KEY_CUSTOM_NOTIFICATION_URI.name, null)
    val cachedCustomNotificationTitle: String = fastPrefs.getString(KEY_CUSTOM_NOTIFICATION_TITLE.name, "Default System Notification") ?: "Default System Notification"

    // Reactive StateFlows initialized with instant synchronous disk cache
    private val _themeModeState = MutableStateFlow(cachedThemeMode)
    val themeModeState: StateFlow<String> = _themeModeState.asStateFlow()

    private val _colorThemeState = MutableStateFlow(cachedColorTheme)
    val colorThemeState: StateFlow<String> = _colorThemeState.asStateFlow()

    private val _fontScaleState = MutableStateFlow(cachedFontScale)
    val fontScaleState: StateFlow<String> = _fontScaleState.asStateFlow()

    @Volatile
    private var locallyUpdatedPrefKeys: Set<String> = emptySet()

    private val _profilePictureUriState = MutableStateFlow(cachedProfilePictureUri)
    val profilePictureUriState: StateFlow<String?> = _profilePictureUriState.asStateFlow()

    private val _userNameState = MutableStateFlow(cachedUserName)
    val userNameState: StateFlow<String> = _userNameState.asStateFlow()

    private val _userBioState = MutableStateFlow(cachedUserBio)
    private val _currentUserIdState = MutableStateFlow(initialUserId)
    private val _isLoggedInState = MutableStateFlow(initialIsLoggedIn)
    private val _currentStreakState = MutableStateFlow(cachedCurrentStreak)
    val currentStreakState: StateFlow<Int> = _currentStreakState.asStateFlow()

    val cachedUserId: Long
        get() = _currentUserIdState.value

    val cachedIsLoggedIn: Boolean
        get() = _isLoggedInState.value

    private val _wakeHourState = MutableStateFlow(cachedWakeHour)
    val wakeHourState: StateFlow<Int> = _wakeHourState.asStateFlow()

    private val _wakeMinuteState = MutableStateFlow(cachedWakeMinute)
    val wakeMinuteState: StateFlow<Int> = _wakeMinuteState.asStateFlow()

    private val _bedtimeHourState = MutableStateFlow(cachedBedtimeHour)
    val bedtimeHourState: StateFlow<Int> = _bedtimeHourState.asStateFlow()

    private val _bedtimeMinuteState = MutableStateFlow(cachedBedtimeMinute)
    val bedtimeMinuteState: StateFlow<Int> = _bedtimeMinuteState.asStateFlow()

    private val _bedtimeAlarmEnabledState = MutableStateFlow(cachedBedtimeAlarmEnabled)
    val bedtimeAlarmEnabledState: StateFlow<Boolean> = _bedtimeAlarmEnabledState.asStateFlow()

    private val _sleepHoursState = MutableStateFlow(cachedSleepHours)
    val sleepHoursState: StateFlow<Int> = _sleepHoursState.asStateFlow()

    private val _inactivityReminderEnabledState = MutableStateFlow(cachedInactivityReminderEnabled)
    val inactivityReminderEnabledState: StateFlow<Boolean> = _inactivityReminderEnabledState.asStateFlow()

    private val _inactivityIntervalMinutesState = MutableStateFlow(cachedInactivityIntervalMinutes)
    val inactivityIntervalMinutesState: StateFlow<Int> = _inactivityIntervalMinutesState.asStateFlow()

    private val _notificationPersonaState = MutableStateFlow(cachedNotificationPersona)
    val notificationPersonaState: StateFlow<String> = _notificationPersonaState.asStateFlow()

    private val _customAlarmUriState = MutableStateFlow(cachedCustomAlarmUri)
    val customAlarmUriState: StateFlow<String?> = _customAlarmUriState.asStateFlow()

    private val _customAlarmTitleState = MutableStateFlow(cachedCustomAlarmTitle)
    val customAlarmTitleState: StateFlow<String> = _customAlarmTitleState.asStateFlow()

    private val _customNotificationUriState = MutableStateFlow(cachedCustomNotificationUri)
    val customNotificationUriState: StateFlow<String?> = _customNotificationUriState.asStateFlow()

    private val _customNotificationTitleState = MutableStateFlow(cachedCustomNotificationTitle)
    val customNotificationTitleState: StateFlow<String> = _customNotificationTitleState.asStateFlow()

    init {
        // One-time startup backfill from DataStore only for keys not already cached in fastPrefs,
        // preventing async DataStore snapshots from overwriting live in-memory updates.
        scope.launch {
            runCatching {
                val prefs = context.dataStore.data.first()
                val editor = fastPrefs.edit()
                var changed = false

                fun syncStringIfAbsent(key: Preferences.Key<String>, state: MutableStateFlow<String>) {
                    val v = prefs[key]
                    if (v != null && !fastPrefs.contains(key.name) && key.name !in locallyUpdatedPrefKeys) {
                        editor.putString(key.name, v)
                        state.value = v
                        changed = true
                    }
                }
                fun syncNullableStringIfAbsent(key: Preferences.Key<String>, state: MutableStateFlow<String?>) {
                    val v = prefs[key]
                    if (v != null && !fastPrefs.contains(key.name)) {
                        editor.putString(key.name, v)
                        state.value = v
                        changed = true
                    }
                }
                fun syncIntIfAbsent(key: Preferences.Key<Int>, state: MutableStateFlow<Int>) {
                    val v = prefs[key]
                    if (v != null && !fastPrefs.contains(key.name)) {
                        editor.putInt(key.name, v)
                        state.value = v
                        changed = true
                    }
                }
                fun syncBoolIfAbsent(key: Preferences.Key<Boolean>, state: MutableStateFlow<Boolean>) {
                    val v = prefs[key]
                    if (v != null && !fastPrefs.contains(key.name)) {
                        editor.putBoolean(key.name, v)
                        state.value = v
                        changed = true
                    }
                }

                fun syncLongIfAbsent(key: Preferences.Key<Long>, state: MutableStateFlow<Long>) {
                    val v = prefs[key]
                    if (v != null && !fastPrefs.contains(key.name)) {
                        editor.putLong(key.name, v)
                        state.value = v
                        changed = true
                    }
                }

                syncStringIfAbsent(KEY_THEME_MODE, _themeModeState)
                syncStringIfAbsent(KEY_COLOR_THEME, _colorThemeState)
                syncStringIfAbsent(KEY_FONT_SCALE, _fontScaleState)
                syncNullableStringIfAbsent(KEY_PROFILE_PICTURE_URI, _profilePictureUriState)
                syncStringIfAbsent(KEY_USER_NAME, _userNameState)
                syncStringIfAbsent(KEY_USER_BIO, _userBioState)
                syncLongIfAbsent(KEY_LOGGED_IN_USER_ID, _currentUserIdState)
                syncBoolIfAbsent(KEY_IS_LOGGED_IN, _isLoggedInState)
                syncIntIfAbsent(KEY_CURRENT_STREAK, _currentStreakState)
                syncIntIfAbsent(KEY_WAKE_HOUR, _wakeHourState)
                syncIntIfAbsent(KEY_WAKE_MINUTE, _wakeMinuteState)
                syncIntIfAbsent(KEY_BEDTIME_HOUR, _bedtimeHourState)
                syncIntIfAbsent(KEY_BEDTIME_MINUTE, _bedtimeMinuteState)
                syncBoolIfAbsent(KEY_BEDTIME_ALARM_ENABLED, _bedtimeAlarmEnabledState)
                syncIntIfAbsent(KEY_SLEEP_HOURS, _sleepHoursState)
                syncBoolIfAbsent(KEY_INACTIVITY_REMINDER_ENABLED, _inactivityReminderEnabledState)
                syncIntIfAbsent(KEY_INACTIVITY_INTERVAL_MINUTES, _inactivityIntervalMinutesState)
                syncStringIfAbsent(KEY_NOTIFICATION_PERSONA, _notificationPersonaState)
                syncNullableStringIfAbsent(KEY_CUSTOM_ALARM_URI, _customAlarmUriState)
                syncStringIfAbsent(KEY_CUSTOM_ALARM_TITLE, _customAlarmTitleState)
                syncNullableStringIfAbsent(KEY_CUSTOM_NOTIFICATION_URI, _customNotificationUriState)
                syncStringIfAbsent(KEY_CUSTOM_NOTIFICATION_TITLE, _customNotificationTitleState)

                if (changed) editor.apply()
            }
        }
    }

    val customAlarmUri: Flow<String?> = _customAlarmUriState

    val customAlarmTitle: Flow<String> = _customAlarmTitleState

    val customNotificationUri: Flow<String?> = _customNotificationUriState

    val customNotificationTitle: Flow<String> = _customNotificationTitleState

    fun getCustomAlarmUriNow(): String? = _customAlarmUriState.value

    fun getCustomNotificationUriNow(): String? = _customNotificationUriState.value

    val sleepHours: Flow<Int> = _sleepHoursState

    val wakeHour: Flow<Int> = _wakeHourState

    val wakeMinute: Flow<Int> = _wakeMinuteState

    val bedtimeHour: Flow<Int> = _bedtimeHourState

    val bedtimeMinute: Flow<Int> = _bedtimeMinuteState

    val bedtimeAlarmEnabled: Flow<Boolean> = _bedtimeAlarmEnabledState

    val inactivityReminderEnabled: Flow<Boolean> = _inactivityReminderEnabledState

    val inactivityIntervalMinutes: Flow<Int> = _inactivityIntervalMinutesState

    val notificationPersona: Flow<String> = _notificationPersonaState

    fun getCurrentNotificationPersona(): com.theadditya.hanky.service.NotificationPersona {
        // Always diversify across all internal styles; never lock users to a single persona.
        return com.theadditya.hanky.service.NotificationPersona.DYNAMIC_SHUFFLE
    }

    fun tryClaimDailyNotificationSlot(slotKey: String, dateStr: String): Boolean {
        val prefKey = "notif_guard_$slotKey"
        synchronized(fastPrefs) {
            if (fastPrefs.getString(prefKey, null) == dateStr) return false
            fastPrefs.edit().putString(prefKey, dateStr).apply()
            return true
        }
    }

    fun isInactivityReminderEnabledNow(): Boolean = _inactivityReminderEnabledState.value

    fun getInactivityIntervalMinutesNow(): Int = _inactivityIntervalMinutesState.value

    val currentStreak: Flow<Int> = _currentStreakState.asStateFlow()

    val userName: Flow<String> = _userNameState

    val userBio: Flow<String> = _userBioState.asStateFlow()

    val currentUserId: Flow<Long> = _currentUserIdState.asStateFlow()

    val isLoggedIn: Flow<Boolean> = _isLoggedInState.asStateFlow()

    val themeMode: Flow<String> = _themeModeState

    val colorTheme: Flow<String> = _colorThemeState

    val fontScale: Flow<String> = _fontScaleState

    val profilePictureUri: Flow<String?> = _profilePictureUriState

    fun setThemeMode(mode: String) {
        val normalized = mode.trim().uppercase()
        locallyUpdatedPrefKeys = locallyUpdatedPrefKeys + KEY_THEME_MODE.name
        _themeModeState.value = normalized
        fastPrefs.edit().putString(KEY_THEME_MODE.name, normalized).apply()
        scope.launch {
            context.dataStore.edit { prefs ->
                prefs[KEY_THEME_MODE] = normalized
            }
        }
    }

    fun setColorTheme(theme: String) {
        val normalized = theme.trim().uppercase()
        locallyUpdatedPrefKeys = locallyUpdatedPrefKeys + KEY_COLOR_THEME.name
        _colorThemeState.value = normalized
        fastPrefs.edit().putString(KEY_COLOR_THEME.name, normalized).apply()
        scope.launch {
            context.dataStore.edit { prefs ->
                prefs[KEY_COLOR_THEME] = normalized
            }
        }
    }

    fun setFontScale(scale: String) {
        val normalized = scale.trim().uppercase()
        locallyUpdatedPrefKeys = locallyUpdatedPrefKeys + KEY_FONT_SCALE.name
        _fontScaleState.value = normalized
        fastPrefs.edit().putString(KEY_FONT_SCALE.name, normalized).apply()
        scope.launch {
            context.dataStore.edit { prefs ->
                prefs[KEY_FONT_SCALE] = normalized
            }
        }
    }

    suspend fun setProfilePictureUri(uri: String?) {
        fastPrefs.edit().putString(KEY_PROFILE_PICTURE_URI.name, uri).apply()
        _profilePictureUriState.value = uri
        context.dataStore.edit { prefs ->
            if (uri != null) {
                prefs[KEY_PROFILE_PICTURE_URI] = uri
            } else {
                prefs.remove(KEY_PROFILE_PICTURE_URI)
            }
        }
    }

    suspend fun setLoggedInUser(userId: Long) {
        _currentUserIdState.value = userId
        _isLoggedInState.value = true
        fastPrefs.edit()
            .putLong(KEY_LOGGED_IN_USER_ID.name, userId)
            .putBoolean(KEY_IS_LOGGED_IN.name, true)
            .apply()
        context.dataStore.edit { prefs ->
            prefs[KEY_LOGGED_IN_USER_ID] = userId
            prefs[KEY_IS_LOGGED_IN] = true
        }
    }

    suspend fun clearSession() {
        _currentUserIdState.value = -1L
        _isLoggedInState.value = false
        _profilePictureUriState.value = null
        fastPrefs.edit()
            .putLong(KEY_LOGGED_IN_USER_ID.name, -1L)
            .putBoolean(KEY_IS_LOGGED_IN.name, false)
            .remove(KEY_PROFILE_PICTURE_URI.name)
            .apply()
        context.dataStore.edit { prefs ->
            prefs[KEY_LOGGED_IN_USER_ID] = -1L
            prefs[KEY_IS_LOGGED_IN] = false
            prefs.remove(KEY_PROFILE_PICTURE_URI)
        }
    }

    suspend fun updateSleepHours(hours: Int) {
        fastPrefs.edit().putInt(KEY_SLEEP_HOURS.name, hours).apply()
        _sleepHoursState.value = hours
        context.dataStore.edit { prefs ->
            prefs[KEY_SLEEP_HOURS] = hours
        }
    }

    fun updateSchedule(
        bedHour: Int,
        bedMinute: Int,
        wakeHour: Int,
        wakeMinute: Int,
        alarmEnabled: Boolean? = null
    ) {
        val bedMin = bedHour * 60 + bedMinute
        val wakeMin = wakeHour * 60 + wakeMinute
        val diffMin = if (wakeMin >= bedMin) wakeMin - bedMin else (1440 - bedMin) + wakeMin
        val calcHours = (diffMin / 60).coerceIn(1, 16)

        val editor = fastPrefs.edit()
            .putInt(KEY_BEDTIME_HOUR.name, bedHour)
            .putInt(KEY_BEDTIME_MINUTE.name, bedMinute)
            .putInt(KEY_WAKE_HOUR.name, wakeHour)
            .putInt(KEY_WAKE_MINUTE.name, wakeMinute)
            .putInt(KEY_SLEEP_HOURS.name, calcHours)
        if (alarmEnabled != null) {
            editor.putBoolean(KEY_BEDTIME_ALARM_ENABLED.name, alarmEnabled)
            _bedtimeAlarmEnabledState.value = alarmEnabled
        }
        editor.apply()

        _bedtimeHourState.value = bedHour
        _bedtimeMinuteState.value = bedMinute
        _wakeHourState.value = wakeHour
        _wakeMinuteState.value = wakeMinute
        _sleepHoursState.value = calcHours

        scope.launch {
            context.dataStore.edit { prefs ->
                prefs[KEY_BEDTIME_HOUR] = bedHour
                prefs[KEY_BEDTIME_MINUTE] = bedMinute
                prefs[KEY_WAKE_HOUR] = wakeHour
                prefs[KEY_WAKE_MINUTE] = wakeMinute
                prefs[KEY_SLEEP_HOURS] = calcHours
                if (alarmEnabled != null) {
                    prefs[KEY_BEDTIME_ALARM_ENABLED] = alarmEnabled
                }
            }
        }
    }

    suspend fun updateSchedule(wake: Int, bed: Int) {
        updateSchedule(
            bedHour = bed,
            bedMinute = 0,
            wakeHour = wake,
            wakeMinute = 0
        )
    }

    fun setBedtimeAlarmEnabled(enabled: Boolean) {
        fastPrefs.edit().putBoolean(KEY_BEDTIME_ALARM_ENABLED.name, enabled).apply()
        _bedtimeAlarmEnabledState.value = enabled
        scope.launch {
            context.dataStore.edit { prefs ->
                prefs[KEY_BEDTIME_ALARM_ENABLED] = enabled
            }
        }
    }

    suspend fun updateStreak(newStreak: Int) {
        _currentStreakState.value = newStreak
        fastPrefs.edit().putInt(KEY_CURRENT_STREAK.name, newStreak).apply()
        context.dataStore.edit { prefs ->
            prefs[KEY_CURRENT_STREAK] = newStreak
            val currentLongest = prefs[KEY_LONGEST_STREAK] ?: 0
            if (newStreak > currentLongest) {
                prefs[KEY_LONGEST_STREAK] = newStreak
            }
        }
    }

    suspend fun updateProfile(name: String, bio: String, avatarUri: String? = null) {
        val editor = fastPrefs.edit()
            .putString(KEY_USER_NAME.name, name)
            .putString(KEY_USER_BIO.name, bio)
        if (avatarUri != null) {
            editor.putString(KEY_PROFILE_PICTURE_URI.name, avatarUri)
            _profilePictureUriState.value = avatarUri
        }
        editor.apply()
        _userNameState.value = name
        _userBioState.value = bio

        context.dataStore.edit { prefs ->
            prefs[KEY_USER_NAME] = name
            prefs[KEY_USER_BIO] = bio
            if (avatarUri != null) {
                prefs[KEY_PROFILE_PICTURE_URI] = avatarUri
            }
        }
    }

    fun setCustomAlarmTone(uri: String?, title: String?) {
        val resolvedTitle = title ?: "Default System Alarm"
        _customAlarmUriState.value = uri
        _customAlarmTitleState.value = resolvedTitle
        fastPrefs.edit()
            .putString(KEY_CUSTOM_ALARM_URI.name, uri)
            .putString(KEY_CUSTOM_ALARM_TITLE.name, resolvedTitle)
            .apply()
        scope.launch {
            context.dataStore.edit { prefs ->
                if (uri != null) prefs[KEY_CUSTOM_ALARM_URI] = uri else prefs.remove(KEY_CUSTOM_ALARM_URI)
                if (title != null) prefs[KEY_CUSTOM_ALARM_TITLE] = title else prefs.remove(KEY_CUSTOM_ALARM_TITLE)
            }
        }
    }

    fun setCustomNotificationTone(uri: String?, title: String?) {
        val resolvedTitle = title ?: "Default System Notification"
        _customNotificationUriState.value = uri
        _customNotificationTitleState.value = resolvedTitle
        fastPrefs.edit()
            .putString(KEY_CUSTOM_NOTIFICATION_URI.name, uri)
            .putString(KEY_CUSTOM_NOTIFICATION_TITLE.name, resolvedTitle)
            .apply()
        scope.launch {
            context.dataStore.edit { prefs ->
                if (uri != null) prefs[KEY_CUSTOM_NOTIFICATION_URI] = uri else prefs.remove(KEY_CUSTOM_NOTIFICATION_URI)
                if (title != null) prefs[KEY_CUSTOM_NOTIFICATION_TITLE] = title else prefs.remove(KEY_CUSTOM_NOTIFICATION_TITLE)
            }
        }
    }

    fun setInactivityReminderEnabled(enabled: Boolean) {
        fastPrefs.edit().putBoolean(KEY_INACTIVITY_REMINDER_ENABLED.name, enabled).apply()
        _inactivityReminderEnabledState.value = enabled
        scope.launch {
            context.dataStore.edit { prefs ->
                prefs[KEY_INACTIVITY_REMINDER_ENABLED] = enabled
            }
        }
    }

    fun setInactivityIntervalMinutes(minutes: Int) {
        val clamped = minutes.coerceIn(15, 240)
        fastPrefs.edit().putInt(KEY_INACTIVITY_INTERVAL_MINUTES.name, clamped).apply()
        _inactivityIntervalMinutesState.value = clamped
        scope.launch {
            context.dataStore.edit { prefs ->
                prefs[KEY_INACTIVITY_INTERVAL_MINUTES] = clamped
            }
        }
    }

    fun setNotificationPersona(personaId: String) {
        fastPrefs.edit().putString(KEY_NOTIFICATION_PERSONA.name, personaId).apply()
        _notificationPersonaState.value = personaId
        scope.launch {
            context.dataStore.edit { prefs ->
                prefs[KEY_NOTIFICATION_PERSONA] = personaId
            }
        }
    }
}
