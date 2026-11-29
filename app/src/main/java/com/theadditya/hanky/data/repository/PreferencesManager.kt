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
import kotlinx.coroutines.CompletableDeferred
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
    private val initialBackfillDeferred = CompletableDeferred<Unit>()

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
        val KEY_COLOR_THEME = stringPreferencesKey("color_theme") // "CRIMSON_EMBER", "HANKY_ORCHID", "CYBER_INDIGO", "SOLAR_AMBER", "MONOCHROME", "EMERALD_SAGE"
        val KEY_FONT_SCALE = stringPreferencesKey("font_scale") // "STEP_0".."STEP_4" (or legacy SMALL/DEFAULT/LARGE)
        val KEY_DISPLAY_SCALE = stringPreferencesKey("display_scale") // "STEP_0".."STEP_4"
        val KEY_PROFILE_PICTURE_URI = stringPreferencesKey("profile_picture_uri")

        val KEY_CUSTOM_ALARM_URI = stringPreferencesKey("custom_alarm_uri")
        val KEY_CUSTOM_ALARM_TITLE = stringPreferencesKey("custom_alarm_title")
        val KEY_CUSTOM_NOTIFICATION_URI = stringPreferencesKey("custom_notification_uri")
        val KEY_CUSTOM_NOTIFICATION_TITLE = stringPreferencesKey("custom_notification_title")

        val KEY_INACTIVITY_REMINDER_ENABLED = booleanPreferencesKey("inactivity_reminder_enabled")
        val KEY_INACTIVITY_INTERVAL_MINUTES = intPreferencesKey("inactivity_interval_minutes")
        val KEY_NOTIFICATION_PERSONA = stringPreferencesKey("notification_persona")

        // Morning Alarm Behavior & Scheduling
        val KEY_ALARM_SNOOZE_MINUTES = intPreferencesKey("alarm_snooze_minutes")
        val KEY_ALARM_MAX_SNOOZES = intPreferencesKey("alarm_max_snoozes")
        val KEY_ALARM_AUTO_SNOOZE = booleanPreferencesKey("alarm_auto_snooze")
        val KEY_ALARM_RING_DURATION_MINUTES = intPreferencesKey("alarm_ring_duration_minutes")
        val KEY_ALARM_GRADUAL_VOLUME = booleanPreferencesKey("alarm_gradual_volume")
        val KEY_ALARM_VIBRATION_ENABLED = booleanPreferencesKey("alarm_vibration_enabled")
        val KEY_ALARM_VOLUME_BUTTON_BEHAVIOR = stringPreferencesKey("alarm_volume_button_behavior")
        val KEY_ALARM_DISMISS_CHALLENGE = stringPreferencesKey("alarm_dismiss_challenge")
        val KEY_ALARM_LABEL = stringPreferencesKey("alarm_label")
        val KEY_ALARM_ACTIVE_DAYS_MASK = intPreferencesKey("alarm_active_days_mask")

        private const val KEY_TRANSIENT_SNOOZE_AT_MILLIS = "transient_alarm_snooze_at_millis"
        private const val KEY_TRANSIENT_SNOOZE_COUNT = "transient_alarm_snooze_count"
        private const val KEY_TRANSIENT_SKIP_WAKE_DATE = "transient_alarm_skip_wake_date"
        private const val KEY_PENDING_LAUNCHER_ICON_SYNC = "pending_launcher_icon_sync"
        const val ALL_DAYS_MASK = 0b1111111
    }

    // Initial synchronous disk values available at Frame 0 (zero UI jump / layout shift)
    private val initialThemeMode: String = fastPrefs.getString(KEY_THEME_MODE.name, "LIGHT") ?: "LIGHT"
    private val initialColorTheme: String = fastPrefs.getString(KEY_COLOR_THEME.name, "CRIMSON_EMBER") ?: "CRIMSON_EMBER"
    private val initialFontScale: String = fastPrefs.getString(KEY_FONT_SCALE.name, "STEP_2") ?: "STEP_2"
    private val initialDisplayScale: String = fastPrefs.getString(KEY_DISPLAY_SCALE.name, "STEP_2") ?: "STEP_2"
    private val initialProfilePictureUri: String? = fastPrefs.getString(KEY_PROFILE_PICTURE_URI.name, null)
    private val initialUserId: Long = fastPrefs.getLong(KEY_LOGGED_IN_USER_ID.name, -1L)
    private val initialIsLoggedIn: Boolean = fastPrefs.getBoolean(KEY_IS_LOGGED_IN.name, false)
    private val initialUserName: String = fastPrefs.getString(KEY_USER_NAME.name, "Focus Master") ?: "Focus Master"
    private val initialUserBio: String = fastPrefs.getString(KEY_USER_BIO.name, "Relentless execution. No distractions.") ?: "Relentless execution. No distractions."
    private val initialCurrentStreak: Int = fastPrefs.getInt(KEY_CURRENT_STREAK.name, 0)

    // Sleep Schedule & Bedtime Tracking (Default: 12:00 AM Bedtime -> 6:00 AM Wake Alarm = 6 hours)
    private val initialWakeHour: Int = fastPrefs.getInt(KEY_WAKE_HOUR.name, 6)
    private val initialWakeMinute: Int = fastPrefs.getInt(KEY_WAKE_MINUTE.name, 0)
    private val initialBedtimeHour: Int = fastPrefs.getInt(KEY_BEDTIME_HOUR.name, 0)
    private val initialBedtimeMinute: Int = fastPrefs.getInt(KEY_BEDTIME_MINUTE.name, 0)
    private val initialBedtimeAlarmEnabled: Boolean = fastPrefs.getBoolean(KEY_BEDTIME_ALARM_ENABLED.name, true)
    private val initialSleepHours: Int = fastPrefs.getInt(KEY_SLEEP_HOURS.name, 6)
    private val initialInactivityReminderEnabled: Boolean = fastPrefs.getBoolean(KEY_INACTIVITY_REMINDER_ENABLED.name, true)
    private val initialInactivityIntervalMinutes: Int = fastPrefs.getInt(KEY_INACTIVITY_INTERVAL_MINUTES.name, 60)
    private val initialNotificationPersona: String = fastPrefs.getString(KEY_NOTIFICATION_PERSONA.name, "SHARP_PRO") ?: "SHARP_PRO"
    private val initialCustomAlarmUri: String? = fastPrefs.getString(KEY_CUSTOM_ALARM_URI.name, null)
    private val initialCustomAlarmTitle: String = fastPrefs.getString(KEY_CUSTOM_ALARM_TITLE.name, "Default System Alarm") ?: "Default System Alarm"
    private val initialCustomNotificationUri: String? = fastPrefs.getString(KEY_CUSTOM_NOTIFICATION_URI.name, null)
    private val initialCustomNotificationTitle: String = fastPrefs.getString(KEY_CUSTOM_NOTIFICATION_TITLE.name, "Default System Notification") ?: "Default System Notification"

    // Reactive StateFlows initialized with instant synchronous disk cache
    private val _themeModeState = MutableStateFlow(initialThemeMode)
    val themeModeState: StateFlow<String> = _themeModeState.asStateFlow()

    private val _colorThemeState = MutableStateFlow(initialColorTheme)
    val colorThemeState: StateFlow<String> = _colorThemeState.asStateFlow()

    private val _fontScaleState = MutableStateFlow(initialFontScale)
    val fontScaleState: StateFlow<String> = _fontScaleState.asStateFlow()

    private val _displayScaleState = MutableStateFlow(initialDisplayScale)
    val displayScaleState: StateFlow<String> = _displayScaleState.asStateFlow()

    @Volatile
    private var locallyUpdatedPrefKeys: Set<String> = emptySet()

    private val _profilePictureUriState = MutableStateFlow(initialProfilePictureUri)
    val profilePictureUriState: StateFlow<String?> = _profilePictureUriState.asStateFlow()

    private val _userNameState = MutableStateFlow(initialUserName)
    val userNameState: StateFlow<String> = _userNameState.asStateFlow()

    private val _userBioState = MutableStateFlow(initialUserBio)
    private val _currentUserIdState = MutableStateFlow(initialUserId)
    private val _isLoggedInState = MutableStateFlow(initialIsLoggedIn)
    private val _currentStreakState = MutableStateFlow(initialCurrentStreak)
    val currentStreakState: StateFlow<Int> = _currentStreakState.asStateFlow()

    val cachedThemeMode: String get() = _themeModeState.value
    val cachedColorTheme: String get() = _colorThemeState.value
    val cachedFontScale: String get() = _fontScaleState.value
    val cachedDisplayScale: String get() = _displayScaleState.value
    val cachedProfilePictureUri: String? get() = _profilePictureUriState.value
    val cachedUserName: String get() = _userNameState.value
    val cachedUserBio: String get() = _userBioState.value
    val cachedCurrentStreak: Int get() = _currentStreakState.value
    val cachedUserId: Long get() = _currentUserIdState.value
    val cachedIsLoggedIn: Boolean get() = _isLoggedInState.value

    private val _wakeHourState = MutableStateFlow(initialWakeHour)
    val wakeHourState: StateFlow<Int> = _wakeHourState.asStateFlow()

    private val _wakeMinuteState = MutableStateFlow(initialWakeMinute)
    val wakeMinuteState: StateFlow<Int> = _wakeMinuteState.asStateFlow()

    private val _bedtimeHourState = MutableStateFlow(initialBedtimeHour)
    val bedtimeHourState: StateFlow<Int> = _bedtimeHourState.asStateFlow()

    private val _bedtimeMinuteState = MutableStateFlow(initialBedtimeMinute)
    val bedtimeMinuteState: StateFlow<Int> = _bedtimeMinuteState.asStateFlow()

    private val _bedtimeAlarmEnabledState = MutableStateFlow(initialBedtimeAlarmEnabled)
    val bedtimeAlarmEnabledState: StateFlow<Boolean> = _bedtimeAlarmEnabledState.asStateFlow()

    private val _sleepHoursState = MutableStateFlow(initialSleepHours)
    val sleepHoursState: StateFlow<Int> = _sleepHoursState.asStateFlow()

    private val _inactivityReminderEnabledState = MutableStateFlow(initialInactivityReminderEnabled)
    val inactivityReminderEnabledState: StateFlow<Boolean> = _inactivityReminderEnabledState.asStateFlow()

    private val _inactivityIntervalMinutesState = MutableStateFlow(initialInactivityIntervalMinutes)
    val inactivityIntervalMinutesState: StateFlow<Int> = _inactivityIntervalMinutesState.asStateFlow()

    private val _notificationPersonaState = MutableStateFlow(initialNotificationPersona)
    val notificationPersonaState: StateFlow<String> = _notificationPersonaState.asStateFlow()

    private val _customAlarmUriState = MutableStateFlow(initialCustomAlarmUri)
    val customAlarmUriState: StateFlow<String?> = _customAlarmUriState.asStateFlow()

    private val _customAlarmTitleState = MutableStateFlow(initialCustomAlarmTitle)
    val customAlarmTitleState: StateFlow<String> = _customAlarmTitleState.asStateFlow()

    private val _customNotificationUriState = MutableStateFlow(initialCustomNotificationUri)
    val customNotificationUriState: StateFlow<String?> = _customNotificationUriState.asStateFlow()

    private val _customNotificationTitleState = MutableStateFlow(initialCustomNotificationTitle)
    val customNotificationTitleState: StateFlow<String> = _customNotificationTitleState.asStateFlow()

    val cachedWakeHour: Int get() = _wakeHourState.value
    val cachedWakeMinute: Int get() = _wakeMinuteState.value
    val cachedBedtimeHour: Int get() = _bedtimeHourState.value
    val cachedBedtimeMinute: Int get() = _bedtimeMinuteState.value
    val cachedBedtimeAlarmEnabled: Boolean get() = _bedtimeAlarmEnabledState.value
    val cachedSleepHours: Int get() = _sleepHoursState.value
    val cachedInactivityReminderEnabled: Boolean get() = _inactivityReminderEnabledState.value
    val cachedInactivityIntervalMinutes: Int get() = _inactivityIntervalMinutesState.value
    val cachedNotificationPersona: String get() = _notificationPersonaState.value
    val cachedCustomAlarmUri: String? get() = _customAlarmUriState.value
    val cachedCustomAlarmTitle: String get() = _customAlarmTitleState.value
    val cachedCustomNotificationUri: String? get() = _customNotificationUriState.value
    val cachedCustomNotificationTitle: String get() = _customNotificationTitleState.value

    private val _alarmSnoozeMinutesState = MutableStateFlow(fastPrefs.getInt(KEY_ALARM_SNOOZE_MINUTES.name, 10))
    val alarmSnoozeMinutes: Flow<Int> = _alarmSnoozeMinutesState.asStateFlow()

    private val _alarmMaxSnoozesState = MutableStateFlow(fastPrefs.getInt(KEY_ALARM_MAX_SNOOZES.name, 3))
    val alarmMaxSnoozes: Flow<Int> = _alarmMaxSnoozesState.asStateFlow()

    private val _alarmAutoSnoozeState = MutableStateFlow(fastPrefs.getBoolean(KEY_ALARM_AUTO_SNOOZE.name, true))
    val alarmAutoSnooze: Flow<Boolean> = _alarmAutoSnoozeState.asStateFlow()

    private val _alarmRingDurationMinutesState = MutableStateFlow(fastPrefs.getInt(KEY_ALARM_RING_DURATION_MINUTES.name, 5))
    val alarmRingDurationMinutes: Flow<Int> = _alarmRingDurationMinutesState.asStateFlow()

    private val _alarmGradualVolumeState = MutableStateFlow(fastPrefs.getBoolean(KEY_ALARM_GRADUAL_VOLUME.name, true))
    val alarmGradualVolume: Flow<Boolean> = _alarmGradualVolumeState.asStateFlow()

    private val _alarmVibrationEnabledState = MutableStateFlow(fastPrefs.getBoolean(KEY_ALARM_VIBRATION_ENABLED.name, true))
    val alarmVibrationEnabled: Flow<Boolean> = _alarmVibrationEnabledState.asStateFlow()

    private val _alarmVolumeButtonBehaviorState = MutableStateFlow(
        fastPrefs.getString(KEY_ALARM_VOLUME_BUTTON_BEHAVIOR.name, "SNOOZE") ?: "SNOOZE"
    )
    val alarmVolumeButtonBehavior: Flow<String> = _alarmVolumeButtonBehaviorState.asStateFlow()

    private val _alarmDismissChallengeState = MutableStateFlow(
        fastPrefs.getString(KEY_ALARM_DISMISS_CHALLENGE.name, "SLIDE") ?: "SLIDE"
    )
    val alarmDismissChallenge: Flow<String> = _alarmDismissChallengeState.asStateFlow()

    private val _alarmLabelState = MutableStateFlow(fastPrefs.getString(KEY_ALARM_LABEL.name, "") ?: "")
    val alarmLabel: Flow<String> = _alarmLabelState.asStateFlow()

    private val _alarmActiveDaysMaskState = MutableStateFlow(fastPrefs.getInt(KEY_ALARM_ACTIVE_DAYS_MASK.name, ALL_DAYS_MASK))
    val alarmActiveDaysMask: Flow<Int> = _alarmActiveDaysMaskState.asStateFlow()

    private val _snoozeTriggerAtMillisState = MutableStateFlow(fastPrefs.getLong(KEY_TRANSIENT_SNOOZE_AT_MILLIS, 0L))
    val snoozeTriggerAtMillis: StateFlow<Long> = _snoozeTriggerAtMillisState.asStateFlow()

    private val _snoozeCountState = MutableStateFlow(fastPrefs.getInt(KEY_TRANSIENT_SNOOZE_COUNT, 0))
    val snoozeCountState: StateFlow<Int> = _snoozeCountState.asStateFlow()

    private val _skippedWakeDateState = MutableStateFlow(fastPrefs.getString(KEY_TRANSIENT_SKIP_WAKE_DATE, null))
    val skippedWakeDateState: StateFlow<String?> = _skippedWakeDateState.asStateFlow()

    val cachedAlarmSnoozeMinutes: Int get() = _alarmSnoozeMinutesState.value
    val cachedAlarmMaxSnoozes: Int get() = _alarmMaxSnoozesState.value
    val cachedAlarmAutoSnooze: Boolean get() = _alarmAutoSnoozeState.value
    val cachedAlarmRingDurationMinutes: Int get() = _alarmRingDurationMinutesState.value
    val cachedAlarmGradualVolume: Boolean get() = _alarmGradualVolumeState.value
    val cachedAlarmVibrationEnabled: Boolean get() = _alarmVibrationEnabledState.value
    val cachedAlarmVolumeButtonBehavior: String get() = _alarmVolumeButtonBehaviorState.value
    val cachedAlarmDismissChallenge: String get() = _alarmDismissChallengeState.value
    val cachedAlarmLabel: String get() = _alarmLabelState.value
    val cachedAlarmActiveDaysMask: Int get() = _alarmActiveDaysMaskState.value
    val cachedSnoozeTriggerAtMillis: Long get() = _snoozeTriggerAtMillisState.value
    val cachedSnoozeCount: Int get() = _snoozeCountState.value
    val cachedSkippedWakeDate: String? get() = _skippedWakeDateState.value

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
                    if (v != null && !fastPrefs.contains(key.name) && key.name !in locallyUpdatedPrefKeys) {
                        editor.putString(key.name, v)
                        state.value = v
                        changed = true
                    }
                }
                fun syncIntIfAbsent(key: Preferences.Key<Int>, state: MutableStateFlow<Int>) {
                    val v = prefs[key]
                    if (v != null && !fastPrefs.contains(key.name) && key.name !in locallyUpdatedPrefKeys) {
                        editor.putInt(key.name, v)
                        state.value = v
                        changed = true
                    }
                }
                fun syncBoolIfAbsent(key: Preferences.Key<Boolean>, state: MutableStateFlow<Boolean>) {
                    val v = prefs[key]
                    if (v != null && !fastPrefs.contains(key.name) && key.name !in locallyUpdatedPrefKeys) {
                        editor.putBoolean(key.name, v)
                        state.value = v
                        changed = true
                    }
                }

                fun syncLongIfAbsent(key: Preferences.Key<Long>, state: MutableStateFlow<Long>) {
                    val v = prefs[key]
                    if (v != null && !fastPrefs.contains(key.name) && key.name !in locallyUpdatedPrefKeys) {
                        editor.putLong(key.name, v)
                        state.value = v
                        changed = true
                    }
                }

                syncStringIfAbsent(KEY_THEME_MODE, _themeModeState)
                syncStringIfAbsent(KEY_COLOR_THEME, _colorThemeState)
                syncStringIfAbsent(KEY_FONT_SCALE, _fontScaleState)
                syncStringIfAbsent(KEY_DISPLAY_SCALE, _displayScaleState)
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
                syncIntIfAbsent(KEY_ALARM_SNOOZE_MINUTES, _alarmSnoozeMinutesState)
                syncIntIfAbsent(KEY_ALARM_MAX_SNOOZES, _alarmMaxSnoozesState)
                syncBoolIfAbsent(KEY_ALARM_AUTO_SNOOZE, _alarmAutoSnoozeState)
                syncIntIfAbsent(KEY_ALARM_RING_DURATION_MINUTES, _alarmRingDurationMinutesState)
                syncBoolIfAbsent(KEY_ALARM_GRADUAL_VOLUME, _alarmGradualVolumeState)
                syncBoolIfAbsent(KEY_ALARM_VIBRATION_ENABLED, _alarmVibrationEnabledState)
                syncStringIfAbsent(KEY_ALARM_VOLUME_BUTTON_BEHAVIOR, _alarmVolumeButtonBehaviorState)
                syncStringIfAbsent(KEY_ALARM_DISMISS_CHALLENGE, _alarmDismissChallengeState)
                syncStringIfAbsent(KEY_ALARM_LABEL, _alarmLabelState)
                syncIntIfAbsent(KEY_ALARM_ACTIVE_DAYS_MASK, _alarmActiveDaysMaskState)

                if (changed) {
                    if (!fastPrefs.contains(KEY_COLOR_THEME.name) &&
                        !_colorThemeState.value.equals("CRIMSON_EMBER", ignoreCase = true)
                    ) {
                        editor.putBoolean(KEY_PENDING_LAUNCHER_ICON_SYNC, true)
                    }
                    editor.commit()
                }
            }
            initialBackfillDeferred.complete(Unit)
        }
    }

    suspend fun awaitInitialBackfill() {
        initialBackfillDeferred.await()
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

    fun tryClaimIntervalNotificationSlot(
        slotKey: String,
        intervalMillis: Long,
        nowMillis: Long = System.currentTimeMillis()
    ): Boolean {
        val prefKey = "notif_interval_$slotKey"
        synchronized(fastPrefs) {
            val lastSent = fastPrefs.getLong(prefKey, 0L)
            if (lastSent > 0L && (nowMillis - lastSent) < intervalMillis) {
                return false
            }
            fastPrefs.edit().putLong(prefKey, nowMillis).apply()
            return true
        }
    }

    fun isRetroactiveBadgeBackfillDone(userId: Long): Boolean {
        return fastPrefs.getBoolean("badge_backfill_done_$userId", false)
    }

    fun markRetroactiveBadgeBackfillDone(userId: Long) {
        fastPrefs.edit().putBoolean("badge_backfill_done_$userId", true).apply()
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

    val displayScale: Flow<String> = _displayScaleState

    val profilePictureUri: Flow<String?> = _profilePictureUriState

    fun setThemeMode(mode: String) {
        val normalized = mode.trim().uppercase()
        locallyUpdatedPrefKeys = locallyUpdatedPrefKeys + KEY_THEME_MODE.name
        _themeModeState.value = normalized
        fastPrefs.edit().putString(KEY_THEME_MODE.name, normalized).commit()
        com.theadditya.hanky.widget.HankyWidgetRenderer.updateAllWidgets(context)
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
        fastPrefs.edit()
            .putString(KEY_COLOR_THEME.name, normalized)
            .putBoolean(KEY_PENDING_LAUNCHER_ICON_SYNC, true)
            .commit()
        com.theadditya.hanky.widget.HankyWidgetRenderer.updateAllWidgets(context)
        scope.launch {
            context.dataStore.edit { prefs ->
                prefs[KEY_COLOR_THEME] = normalized
            }
        }
    }

    fun hasPendingLauncherIconSync(): Boolean =
        fastPrefs.getBoolean(KEY_PENDING_LAUNCHER_ICON_SYNC, false)

    fun clearPendingLauncherIconSync() {
        fastPrefs.edit().putBoolean(KEY_PENDING_LAUNCHER_ICON_SYNC, false).commit()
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

    fun setDisplayScale(scale: String) {
        val normalized = scale.trim().uppercase()
        locallyUpdatedPrefKeys = locallyUpdatedPrefKeys + KEY_DISPLAY_SCALE.name
        _displayScaleState.value = normalized
        fastPrefs.edit().putString(KEY_DISPLAY_SCALE.name, normalized).apply()
        scope.launch {
            context.dataStore.edit { prefs ->
                prefs[KEY_DISPLAY_SCALE] = normalized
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

        locallyUpdatedPrefKeys = locallyUpdatedPrefKeys +
            KEY_BEDTIME_HOUR.name + KEY_BEDTIME_MINUTE.name +
            KEY_WAKE_HOUR.name + KEY_WAKE_MINUTE.name + KEY_SLEEP_HOURS.name
        val editor = fastPrefs.edit()
            .putInt(KEY_BEDTIME_HOUR.name, bedHour)
            .putInt(KEY_BEDTIME_MINUTE.name, bedMinute)
            .putInt(KEY_WAKE_HOUR.name, wakeHour)
            .putInt(KEY_WAKE_MINUTE.name, wakeMinute)
            .putInt(KEY_SLEEP_HOURS.name, calcHours)
        if (alarmEnabled != null) {
            locallyUpdatedPrefKeys = locallyUpdatedPrefKeys + KEY_BEDTIME_ALARM_ENABLED.name
            editor.putBoolean(KEY_BEDTIME_ALARM_ENABLED.name, alarmEnabled)
            _bedtimeAlarmEnabledState.value = alarmEnabled
        }
        editor.commit()

        _bedtimeHourState.value = bedHour
        _bedtimeMinuteState.value = bedMinute
        _wakeHourState.value = wakeHour
        _wakeMinuteState.value = wakeMinute
        _sleepHoursState.value = calcHours
        com.theadditya.hanky.widget.HankyWidgetRenderer.updateAllWidgets(context)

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
        locallyUpdatedPrefKeys = locallyUpdatedPrefKeys + KEY_BEDTIME_ALARM_ENABLED.name
        fastPrefs.edit().putBoolean(KEY_BEDTIME_ALARM_ENABLED.name, enabled).commit()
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
        locallyUpdatedPrefKeys = locallyUpdatedPrefKeys + KEY_CUSTOM_ALARM_URI.name + KEY_CUSTOM_ALARM_TITLE.name
        _customAlarmUriState.value = uri
        _customAlarmTitleState.value = resolvedTitle
        fastPrefs.edit()
            .putString(KEY_CUSTOM_ALARM_URI.name, uri)
            .putString(KEY_CUSTOM_ALARM_TITLE.name, resolvedTitle)
            .commit()
        scope.launch {
            context.dataStore.edit { prefs ->
                if (uri != null) prefs[KEY_CUSTOM_ALARM_URI] = uri else prefs.remove(KEY_CUSTOM_ALARM_URI)
                if (title != null) prefs[KEY_CUSTOM_ALARM_TITLE] = title else prefs.remove(KEY_CUSTOM_ALARM_TITLE)
            }
        }
    }

    fun setCustomNotificationTone(uri: String?, title: String?) {
        val resolvedTitle = title ?: "Default System Notification"
        locallyUpdatedPrefKeys = locallyUpdatedPrefKeys + KEY_CUSTOM_NOTIFICATION_URI.name + KEY_CUSTOM_NOTIFICATION_TITLE.name
        _customNotificationUriState.value = uri
        _customNotificationTitleState.value = resolvedTitle
        fastPrefs.edit()
            .putString(KEY_CUSTOM_NOTIFICATION_URI.name, uri)
            .putString(KEY_CUSTOM_NOTIFICATION_TITLE.name, resolvedTitle)
            .commit()
        scope.launch {
            context.dataStore.edit { prefs ->
                if (uri != null) prefs[KEY_CUSTOM_NOTIFICATION_URI] = uri else prefs.remove(KEY_CUSTOM_NOTIFICATION_URI)
                if (title != null) prefs[KEY_CUSTOM_NOTIFICATION_TITLE] = title else prefs.remove(KEY_CUSTOM_NOTIFICATION_TITLE)
            }
        }
    }

    fun setInactivityReminderEnabled(enabled: Boolean) {
        locallyUpdatedPrefKeys = locallyUpdatedPrefKeys + KEY_INACTIVITY_REMINDER_ENABLED.name
        fastPrefs.edit().putBoolean(KEY_INACTIVITY_REMINDER_ENABLED.name, enabled).commit()
        _inactivityReminderEnabledState.value = enabled
        scope.launch {
            context.dataStore.edit { prefs ->
                prefs[KEY_INACTIVITY_REMINDER_ENABLED] = enabled
            }
        }
    }

    fun setInactivityIntervalMinutes(minutes: Int) {
        val clamped = minutes.coerceIn(15, 240)
        locallyUpdatedPrefKeys = locallyUpdatedPrefKeys + KEY_INACTIVITY_INTERVAL_MINUTES.name
        fastPrefs.edit().putInt(KEY_INACTIVITY_INTERVAL_MINUTES.name, clamped).commit()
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

    fun setAlarmSnoozeMinutes(minutes: Int) {
        val clamped = minutes.coerceIn(1, 30)
        locallyUpdatedPrefKeys = locallyUpdatedPrefKeys + KEY_ALARM_SNOOZE_MINUTES.name
        fastPrefs.edit().putInt(KEY_ALARM_SNOOZE_MINUTES.name, clamped).apply()
        _alarmSnoozeMinutesState.value = clamped
        scope.launch { context.dataStore.edit { it[KEY_ALARM_SNOOZE_MINUTES] = clamped } }
    }

    fun setAlarmMaxSnoozes(maxSnoozes: Int) {
        val normalized = if (maxSnoozes < 0) -1 else maxSnoozes.coerceIn(0, 10)
        locallyUpdatedPrefKeys = locallyUpdatedPrefKeys + KEY_ALARM_MAX_SNOOZES.name
        fastPrefs.edit().putInt(KEY_ALARM_MAX_SNOOZES.name, normalized).apply()
        _alarmMaxSnoozesState.value = normalized
        scope.launch { context.dataStore.edit { it[KEY_ALARM_MAX_SNOOZES] = normalized } }
    }

    fun setAlarmAutoSnooze(enabled: Boolean) {
        locallyUpdatedPrefKeys = locallyUpdatedPrefKeys + KEY_ALARM_AUTO_SNOOZE.name
        fastPrefs.edit().putBoolean(KEY_ALARM_AUTO_SNOOZE.name, enabled).apply()
        _alarmAutoSnoozeState.value = enabled
        scope.launch { context.dataStore.edit { it[KEY_ALARM_AUTO_SNOOZE] = enabled } }
    }

    fun setAlarmRingDurationMinutes(minutes: Int) {
        val clamped = minutes.coerceIn(1, 15)
        locallyUpdatedPrefKeys = locallyUpdatedPrefKeys + KEY_ALARM_RING_DURATION_MINUTES.name
        fastPrefs.edit().putInt(KEY_ALARM_RING_DURATION_MINUTES.name, clamped).apply()
        _alarmRingDurationMinutesState.value = clamped
        scope.launch { context.dataStore.edit { it[KEY_ALARM_RING_DURATION_MINUTES] = clamped } }
    }

    fun setAlarmGradualVolume(enabled: Boolean) {
        locallyUpdatedPrefKeys = locallyUpdatedPrefKeys + KEY_ALARM_GRADUAL_VOLUME.name
        fastPrefs.edit().putBoolean(KEY_ALARM_GRADUAL_VOLUME.name, enabled).apply()
        _alarmGradualVolumeState.value = enabled
        scope.launch { context.dataStore.edit { it[KEY_ALARM_GRADUAL_VOLUME] = enabled } }
    }

    fun setAlarmVibrationEnabled(enabled: Boolean) {
        locallyUpdatedPrefKeys = locallyUpdatedPrefKeys + KEY_ALARM_VIBRATION_ENABLED.name
        fastPrefs.edit().putBoolean(KEY_ALARM_VIBRATION_ENABLED.name, enabled).apply()
        _alarmVibrationEnabledState.value = enabled
        scope.launch { context.dataStore.edit { it[KEY_ALARM_VIBRATION_ENABLED] = enabled } }
    }

    fun setAlarmVolumeButtonBehavior(behavior: String) {
        val norm = behavior.trim().uppercase().takeIf { it in setOf("SNOOZE", "SILENCE", "NONE") } ?: "SNOOZE"
        locallyUpdatedPrefKeys = locallyUpdatedPrefKeys + KEY_ALARM_VOLUME_BUTTON_BEHAVIOR.name
        fastPrefs.edit().putString(KEY_ALARM_VOLUME_BUTTON_BEHAVIOR.name, norm).apply()
        _alarmVolumeButtonBehaviorState.value = norm
        scope.launch { context.dataStore.edit { it[KEY_ALARM_VOLUME_BUTTON_BEHAVIOR] = norm } }
    }

    fun setAlarmDismissChallenge(challenge: String) {
        val norm = challenge.trim().uppercase().takeIf { it in setOf("SLIDE", "HOLD", "MATH") } ?: "SLIDE"
        locallyUpdatedPrefKeys = locallyUpdatedPrefKeys + KEY_ALARM_DISMISS_CHALLENGE.name
        fastPrefs.edit().putString(KEY_ALARM_DISMISS_CHALLENGE.name, norm).apply()
        _alarmDismissChallengeState.value = norm
        scope.launch { context.dataStore.edit { it[KEY_ALARM_DISMISS_CHALLENGE] = norm } }
    }

    fun setAlarmLabel(label: String) {
        val cleaned = label.take(60)
        locallyUpdatedPrefKeys = locallyUpdatedPrefKeys + KEY_ALARM_LABEL.name
        fastPrefs.edit().putString(KEY_ALARM_LABEL.name, cleaned).apply()
        _alarmLabelState.value = cleaned
        scope.launch { context.dataStore.edit { it[KEY_ALARM_LABEL] = cleaned } }
    }

    fun setAlarmActiveDaysMask(mask: Int) {
        val masked = mask and ALL_DAYS_MASK
        locallyUpdatedPrefKeys = locallyUpdatedPrefKeys + KEY_ALARM_ACTIVE_DAYS_MASK.name
        fastPrefs.edit().putInt(KEY_ALARM_ACTIVE_DAYS_MASK.name, masked).commit()
        _alarmActiveDaysMaskState.value = masked
        scope.launch { context.dataStore.edit { it[KEY_ALARM_ACTIVE_DAYS_MASK] = masked } }
    }

    fun setSnoozeState(triggerAtMillis: Long, snoozeCount: Int) {
        fastPrefs.edit()
            .putLong(KEY_TRANSIENT_SNOOZE_AT_MILLIS, triggerAtMillis)
            .putInt(KEY_TRANSIENT_SNOOZE_COUNT, snoozeCount)
            .apply()
        _snoozeTriggerAtMillisState.value = triggerAtMillis
        _snoozeCountState.value = snoozeCount
    }

    fun clearSnoozeState() {
        fastPrefs.edit()
            .remove(KEY_TRANSIENT_SNOOZE_AT_MILLIS)
            .remove(KEY_TRANSIENT_SNOOZE_COUNT)
            .apply()
        _snoozeTriggerAtMillisState.value = 0L
        _snoozeCountState.value = 0
    }

    fun setSkippedWakeDate(dateStr: String?) {
        val editor = fastPrefs.edit()
        if (dateStr.isNullOrBlank()) {
            editor.remove(KEY_TRANSIENT_SKIP_WAKE_DATE)
        } else {
            editor.putString(KEY_TRANSIENT_SKIP_WAKE_DATE, dateStr)
        }
        editor.apply()
        _skippedWakeDateState.value = dateStr?.takeIf { it.isNotBlank() }
    }
}
