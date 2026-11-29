package com.theadditya.hanky.data.repository

import com.theadditya.hanky.HankyApplication
import com.theadditya.hanky.data.HankyDatabase
import com.theadditya.hanky.data.model.ActivityEntity
import com.theadditya.hanky.data.model.BadgeEntity
import com.theadditya.hanky.data.model.DailyRecordEntity
import com.theadditya.hanky.data.model.DistractionAppEntity
import com.theadditya.hanky.data.model.InfractionEntity
import com.theadditya.hanky.data.model.NotificationEntity
import com.theadditya.hanky.data.model.UserEntity
import com.theadditya.hanky.data.security.SecurityUtils
import com.theadditya.hanky.domain.badges.BadgeEvaluationInput
import com.theadditya.hanky.domain.badges.BadgeEvaluator
import com.theadditya.hanky.domain.badges.BadgeStatus
import com.theadditya.hanky.domain.badges.WeeklyImprovementSummary
import kotlinx.coroutines.CompletableDeferred
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.distinctUntilChanged
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.flow.flatMapLatest
import kotlinx.coroutines.flow.flowOf
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.launch
import kotlinx.coroutines.sync.Mutex
import kotlinx.coroutines.sync.withLock
import kotlinx.coroutines.withContext
import java.time.Instant
import java.time.LocalDate
import java.time.ZoneId
import java.time.format.DateTimeFormatter

@OptIn(ExperimentalCoroutinesApi::class)
class HankyRepository(
    private val database: HankyDatabase,
    val preferences: PreferencesManager
) {
    private val activityDao = database.activityDao()
    private val dailyRecordDao = database.dailyRecordDao()
    private val distractionAppDao = database.distractionAppDao()
    private val infractionDao = database.infractionDao()
    private val userDao = database.userDao()
    private val notificationDao = database.notificationDao()
    private val badgeDao = database.badgeDao()
    private val rolloverMutex = Mutex()
    private val badgeEvaluationMutex = Mutex()

    @Volatile
    private var lastRolloverCheckedDate: String? = null

    @Volatile
    private var lastRolloverCheckedUserId: Long = -1L

    data class RolloverResult(
        val finalizedDate: String,
        val incompleteCount: Int,
        val completionPct: Int,
        val isStreakMaintained: Boolean,
        val newStreak: Int
    )

    private val repoScope = CoroutineScope(SupervisorJob() + Dispatchers.IO)
    private val _activeUserFlow = MutableStateFlow<UserEntity?>(null)
    val activeUserFlow: StateFlow<UserEntity?> = _activeUserFlow.asStateFlow()

    private val _currentTodayDate = MutableStateFlow(getTodayDateString())
    val currentTodayDate: StateFlow<String> = _currentTodayDate.asStateFlow()

    private val _todayActivitiesState = MutableStateFlow<List<ActivityEntity>>(emptyList())
    val todayActivitiesState: StateFlow<List<ActivityEntity>> = _todayActivitiesState.asStateFlow()

    private val _historyActivitiesState = MutableStateFlow<List<ActivityEntity>>(emptyList())
    val historyActivitiesState: StateFlow<List<ActivityEntity>> = _historyActivitiesState.asStateFlow()

    private val _distractionAppsState = MutableStateFlow<List<DistractionAppEntity>>(emptyList())
    val distractionAppsState: StateFlow<List<DistractionAppEntity>> = _distractionAppsState.asStateFlow()

    private val _dailyRecordsState = MutableStateFlow<List<DailyRecordEntity>>(emptyList())
    val dailyRecordsState: StateFlow<List<DailyRecordEntity>> = _dailyRecordsState.asStateFlow()

    private val _unreadNotificationCountState = MutableStateFlow(0)
    val unreadNotificationCountState: StateFlow<Int> = _unreadNotificationCountState.asStateFlow()

    private val _allActivitiesState = MutableStateFlow<List<ActivityEntity>>(emptyList())
    private val _userBadgeEntitiesState = MutableStateFlow<List<BadgeEntity>>(emptyList())

    private val _badgesState = MutableStateFlow<List<BadgeStatus>>(emptyList())
    val badgesState: StateFlow<List<BadgeStatus>> = _badgesState.asStateFlow()

    private val _weeklyImprovementState = MutableStateFlow(WeeklyImprovementSummary(0L, 0L, null))
    val weeklyImprovementState: StateFlow<WeeklyImprovementSummary> = _weeklyImprovementState.asStateFlow()

    private val _unseenBadgeCountState = MutableStateFlow(0)
    val unseenBadgeCountState: StateFlow<Int> = _unseenBadgeCountState.asStateFlow()

    private val initialHydrationDeferred = CompletableDeferred<Unit>()

    @Volatile
    var cachedUser: UserEntity? = null
        private set

    init {
        repoScope.launch {
            try {
                // Immediate synchronous pre-fill before splash finishes so tabs never flash empty/zero states
                val initialUserId = preferences.cachedUserId
                val initialDate = _currentTodayDate.value
                if (initialUserId > 0) {
                    val preloadedUser = userDao.getUserByIdSync(initialUserId)
                    if (preloadedUser != null) {
                        cachedUser = preloadedUser
                        _activeUserFlow.value = preloadedUser
                        if (preloadedUser.profilePictureUri != null) {
                            preferences.setProfilePictureUri(preloadedUser.profilePictureUri)
                        }
                    }
                    _todayActivitiesState.value = activityDao.getActivitiesForDate(initialDate, initialUserId).first()
                    _historyActivitiesState.value = activityDao.getHistoryActivities(initialDate, initialUserId).first()
                    _allActivitiesState.value = activityDao.getAllActivitiesForUser(initialUserId).first()
                    _dailyRecordsState.value = dailyRecordDao.getAllRecords(initialUserId).first()
                    _userBadgeEntitiesState.value = badgeDao.getBadgesForUser(initialUserId).first()
                    _unreadNotificationCountState.value = notificationDao.getUnreadCount(initialUserId).first()
                    recomputeInMemoryBadges(initialDate)
                    repoScope.launch { evaluateAndPersistBadges(suppressNotifications = true) }
                }
                _distractionAppsState.value = distractionAppDao.getAllApps().first()
            } catch (_: Throwable) {
                // Ensure startup hydration failure cannot block splash completion
            } finally {
                initialHydrationDeferred.complete(Unit)
            }
        }

        repoScope.launch {
            preferences.currentUserId.flatMapLatest { userId ->
                if (userId > 0) {
                    userDao.getUserById(userId)
                } else {
                    flowOf(null)
                }
            }.collect { user ->
                cachedUser = user
                _activeUserFlow.value = user
                if (user?.profilePictureUri != null) {
                    preferences.setProfilePictureUri(user.profilePictureUri)
                }
            }
        }

        repoScope.launch {
            combine(preferences.currentUserId, _currentTodayDate) { userId, date ->
                userId to date
            }.flatMapLatest { (userId, date) ->
                if (userId > 0) activityDao.getActivitiesForDate(date, userId)
                else flowOf(emptyList())
            }.collect { _todayActivitiesState.value = it }
        }

        repoScope.launch {
            combine(preferences.currentUserId, _currentTodayDate) { userId, date ->
                userId to date
            }.flatMapLatest { (userId, date) ->
                if (userId > 0) activityDao.getHistoryActivities(date, userId)
                else flowOf(emptyList())
            }.collect { _historyActivitiesState.value = it }
        }

        repoScope.launch {
            preferences.currentUserId.flatMapLatest { userId ->
                if (userId > 0) dailyRecordDao.getAllRecords(userId)
                else flowOf(emptyList())
            }.collect { _dailyRecordsState.value = it }
        }

        repoScope.launch {
            preferences.currentUserId.flatMapLatest { userId ->
                if (userId > 0) activityDao.getAllActivitiesForUser(userId)
                else flowOf(emptyList())
            }.collect { _allActivitiesState.value = it }
        }

        repoScope.launch {
            preferences.currentUserId.flatMapLatest { userId ->
                if (userId > 0) badgeDao.getBadgesForUser(userId)
                else flowOf(emptyList())
            }.collect { _userBadgeEntitiesState.value = it }
        }

        repoScope.launch {
            combine(
                _userBadgeEntitiesState,
                _dailyRecordsState,
                _allActivitiesState,
                preferences.currentStreak,
                _activeUserFlow
            ) { entities, records, activities, streak, user ->
                val date = _currentTodayDate.value
                BadgeEvaluationInput(
                    todayDate = date,
                    dailyRecords = records,
                    activities = activities,
                    currentStreak = streak,
                    longestStreak = user?.longestStreak ?: 0,
                    existingUnlocked = entities.associateBy { it.badgeId }
                )
            }.collect { input ->
                val eval = BadgeEvaluator.evaluate(input)
                _badgesState.value = eval.statuses
                _weeklyImprovementState.value = eval.weeklySummary
                _unseenBadgeCountState.value = eval.statuses.count { it.isUnlocked && !it.isSeen }
            }
        }

        repoScope.launch {
            preferences.currentUserId.flatMapLatest { userId ->
                if (userId > 0) notificationDao.getUnreadCount(userId)
                else flowOf(0)
            }.collect { _unreadNotificationCountState.value = it }
        }

        repoScope.launch {
            distractionAppDao.getAllApps().collect { _distractionAppsState.value = it }
        }
    }

    private fun recomputeInMemoryBadges(todayDate: String) {
        val eval = BadgeEvaluator.evaluate(
            BadgeEvaluationInput(
                todayDate = todayDate,
                dailyRecords = _dailyRecordsState.value,
                activities = _allActivitiesState.value,
                currentStreak = preferences.cachedCurrentStreak,
                longestStreak = cachedUser?.longestStreak ?: 0,
                existingUnlocked = _userBadgeEntitiesState.value.associateBy { it.badgeId }
            )
        )
        _badgesState.value = eval.statuses
        _weeklyImprovementState.value = eval.weeklySummary
        _unseenBadgeCountState.value = eval.statuses.count { it.isUnlocked && !it.isSeen }
    }

    suspend fun awaitInitialHydration() {
        initialHydrationDeferred.await()
    }

    fun refreshTodayDate(date: String = getTodayDateString()) {
        if (_currentTodayDate.value != date) {
            _currentTodayDate.value = date
        }
    }

    @OptIn(ExperimentalCoroutinesApi::class)
    fun getActiveUser(): Flow<UserEntity?> = activeUserFlow

    suspend fun getActiveUserSync(): UserEntity? {
        val inMemory = cachedUser
        if (inMemory != null) return inMemory
        val userId = preferences.currentUserId.first()
        val user = if (userId > 0) userDao.getUserByIdSync(userId) else userDao.getFirstUserSync()
        if (user != null) {
            cachedUser = user
            _activeUserFlow.value = user
        }
        return user
    }

    suspend fun signUp(
        email: String,
        username: String,
        password: String,
        pronouns: String = "They/Them",
        age: Int = 21,
        primaryGoal: String = "Deep Work & Coding",
        dailyTargetHours: Float = 6.0f,
        accountabilityPartnerEmail: String = ""
    ): Result<UserEntity> {
        val cleanEmail = email.trim().lowercase()
        val cleanUsername = username.trim()

        if (cleanEmail.isBlank() || !android.util.Patterns.EMAIL_ADDRESS.matcher(cleanEmail).matches()) {
            return Result.failure(IllegalArgumentException("Please enter a valid email address"))
        }
        if (cleanUsername.length < 3) {
            return Result.failure(IllegalArgumentException("Username must be at least 3 characters"))
        }
        val passValidation = SecurityUtils.validatePassword(password)
        if (!passValidation.isValid) {
            return Result.failure(IllegalArgumentException("Password does not meet strong security requirements (8+ chars, uppercase, lowercase, number, special character)."))
        }

        val existingEmail = userDao.getUserByEmail(cleanEmail)
        if (existingEmail != null) {
            return Result.failure(IllegalStateException("An account with this email already exists"))
        }

        val existingUsername = userDao.getUserByUsername(cleanUsername)
        if (existingUsername != null) {
            return Result.failure(IllegalStateException("Username '@$cleanUsername' is already taken"))
        }

        val passwordHash = withContext(Dispatchers.Default) { SecurityUtils.hashPassword(password) }
        val newUser = UserEntity(
            email = cleanEmail,
            username = cleanUsername,
            passwordHash = passwordHash,
            pronouns = pronouns,
            age = age.coerceIn(10, 100),
            primaryGoal = primaryGoal,
            dailyTargetHours = dailyTargetHours,
            accountabilityPartnerEmail = accountabilityPartnerEmail.trim()
        )

        val userId = userDao.insert(newUser)
        val createdUser = newUser.copy(id = userId)
        cachedUser = createdUser
        _activeUserFlow.value = createdUser
        lastRolloverCheckedDate = null
        lastRolloverCheckedUserId = -1L
        preferences.setLoggedInUser(userId)
        preferences.updateProfile(cleanUsername, createdUser.bio)
        preferences.updateStreak(0)

        return Result.success(createdUser)
    }

    suspend fun login(emailOrUsername: String, password: String): Result<UserEntity> {
        val identifier = emailOrUsername.trim()
        if (identifier.isBlank()) {
            return Result.failure(IllegalArgumentException("Please enter your email or username"))
        }
        if (password.isBlank()) {
            return Result.failure(IllegalArgumentException("Please enter your password"))
        }

        val user = userDao.getUserByIdentifier(identifier)
            ?: return Result.failure(IllegalArgumentException("No account found matching '$identifier'"))

        val isPasswordCorrect = withContext(Dispatchers.Default) {
            SecurityUtils.verifyPassword(password, user.passwordHash)
        }
        if (!isPasswordCorrect) {
            return Result.failure(IllegalArgumentException("Incorrect password. Access denied."))
        }

        cachedUser = user
        _activeUserFlow.value = user
        lastRolloverCheckedDate = null
        lastRolloverCheckedUserId = -1L
        preferences.setLoggedInUser(user.id)
        preferences.updateProfile(user.username, user.bio)
        preferences.updateStreak(user.currentStreak)
        com.theadditya.hanky.widget.HankyWidgetRenderer.updateAllWidgets(HankyApplication.instance)
        repoScope.launch { evaluateAndPersistBadges(suppressNotifications = true) }
        return Result.success(user)
    }

    suspend fun changePassword(
        userId: Long,
        currentPassword: String,
        newPassword: String
    ): Result<Unit> {
        val user = userDao.getUserByIdSync(userId)
            ?: return Result.failure(IllegalArgumentException("User session not found"))

        if (!SecurityUtils.verifyPassword(currentPassword, user.passwordHash)) {
            return Result.failure(IllegalArgumentException("Current password is incorrect"))
        }

        val passValidation = SecurityUtils.validatePassword(newPassword)
        if (!passValidation.isValid) {
            return Result.failure(IllegalArgumentException("New password does not meet strong security requirements"))
        }

        val newHash = SecurityUtils.hashPassword(newPassword)
        userDao.update(user.copy(passwordHash = newHash))
        return Result.success(Unit)
    }

    suspend fun getAccountRecoveryRequirement(identifier: String): Result<Pair<Boolean, String>> {
        val cleanIdentifier = identifier.trim()
        if (cleanIdentifier.isBlank()) {
            return Result.failure(IllegalArgumentException("Please enter your email or username"))
        }
        val user = userDao.getUserByIdentifier(cleanIdentifier)
            ?: return Result.failure(IllegalArgumentException("No account found matching '$cleanIdentifier'"))

        val hasPartner = user.accountabilityPartnerEmail.isNotBlank()
        val maskedIdentifier = if (hasPartner) {
            val parts = user.accountabilityPartnerEmail.split("@")
            if (parts.size == 2 && parts[0].length > 2) {
                "${parts[0].take(2)}***@${parts[1]}"
            } else {
                "Registered Partner"
            }
        } else {
            user.username
        }
        return Result.success(Pair(hasPartner, maskedIdentifier))
    }

    suspend fun resetPassword(
        identifier: String,
        recoveryVerification: String,
        newPassword: String
    ): Result<Unit> {
        val cleanIdentifier = identifier.trim()
        if (cleanIdentifier.isBlank()) {
            return Result.failure(IllegalArgumentException("Please enter your email or username"))
        }
        val user = userDao.getUserByIdentifier(cleanIdentifier)
            ?: return Result.failure(IllegalArgumentException("No account found matching '$cleanIdentifier'"))

        val cleanVerification = recoveryVerification.trim()
        val hasPartner = user.accountabilityPartnerEmail.isNotBlank()

        if (hasPartner) {
            if (!cleanVerification.equals(user.accountabilityPartnerEmail.trim(), ignoreCase = true)) {
                return Result.failure(IllegalArgumentException("Accountability partner email verification failed. Please check the email address."))
            }
        } else {
            val matchesEmail = cleanVerification.equals(user.email.trim(), ignoreCase = true)
            val matchesUsername = cleanVerification.equals(user.username.trim(), ignoreCase = true)
            if (!matchesEmail && !matchesUsername) {
                return Result.failure(IllegalArgumentException("Identity confirmation failed. Please enter your registered email or username correctly."))
            }
        }

        val passValidation = SecurityUtils.validatePassword(newPassword)
        if (!passValidation.isValid) {
            return Result.failure(IllegalArgumentException("New password does not meet strong security requirements"))
        }

        val newHash = SecurityUtils.hashPassword(newPassword)
        userDao.update(user.copy(passwordHash = newHash))
        return Result.success(Unit)
    }

    suspend fun logout() {
        cachedUser = null
        _activeUserFlow.value = null
        lastRolloverCheckedDate = null
        lastRolloverCheckedUserId = -1L
        preferences.clearSession()
        preferences.updateStreak(0)
        val app = HankyApplication.instance
        if (com.theadditya.hanky.service.FocusForegroundService.serviceState.value is com.theadditya.hanky.service.FocusForegroundService.FocusState.Running) {
            com.theadditya.hanky.service.FocusForegroundService.stopFocus(app)
        }
        com.theadditya.hanky.service.InactivityReminderManager.cancelInactivityAlarm(app)
        com.theadditya.hanky.service.DailyPlanningReminderManager.cancelPlanningReminders(app)
        com.theadditya.hanky.service.WakeAlarmService.stop(app)
        com.theadditya.hanky.service.BedtimeAlarmManager.cancelSnoozeAlarm(app)
        com.theadditya.hanky.service.AlarmSoundController.stop(app)
        com.theadditya.hanky.widget.HankyWidgetRenderer.updateAllWidgets(app)
    }

    suspend fun updateUserProfile(user: UserEntity): Result<Unit> {
        val existingWithUsername = userDao.getUserByUsername(user.username)
        if (existingWithUsername != null && existingWithUsername.id != user.id) {
            return Result.failure(IllegalStateException("Username '@${user.username}' is already taken"))
        }

        userDao.update(user)
        cachedUser = user
        _activeUserFlow.value = user
        preferences.updateProfile(user.username, user.bio, user.profilePictureUri)
        preferences.setProfilePictureUri(user.profilePictureUri)
        return Result.success(Unit)
    }

    companion object {
        fun getTodayDateString(): String {
            return LocalDate.now().format(DateTimeFormatter.ISO_LOCAL_DATE)
        }
    }

    @OptIn(ExperimentalCoroutinesApi::class)
    fun getTodayActivities(date: String = getTodayDateString()): Flow<List<ActivityEntity>> {
        return preferences.currentUserId.flatMapLatest { userId ->
            if (userId > 0) {
                activityDao.getActivitiesForDate(date, userId)
            } else {
                flowOf(emptyList())
            }
        }
    }

    fun getActivityById(id: Long): Flow<ActivityEntity?> {
        return activityDao.getActivityById(id)
    }

    suspend fun getActivityByIdSync(id: Long): ActivityEntity? {
        return activityDao.getActivityByIdSync(id)
    }

    suspend fun getActivitiesForDateSync(date: String): List<ActivityEntity> {
        val userId = preferences.currentUserId.first()
        return if (userId > 0) activityDao.getActivitiesForDateSync(date, userId) else emptyList()
    }

    suspend fun addActivity(
        title: String,
        targetMinutes: Int,
        requiresOffline: Boolean = false,
        category: String = "General",
        penaltyMinutesPerInfraction: Int = 30
    ): Long {
        val userId = preferences.currentUserId.first().coerceAtLeast(1L)
        val today = getTodayDateString()
        val activity = ActivityEntity(
            userId = userId,
            title = title.trim(),
            targetSeconds = targetMinutes.toLong() * 60L,
            date = today,
            requiresOffline = requiresOffline,
            category = category,
            penaltyMinutesPerInfraction = penaltyMinutesPerInfraction
        )
        val id = activityDao.insert(activity)
        com.theadditya.hanky.service.InactivityReminderManager.recordActivity(HankyApplication.instance)
        com.theadditya.hanky.widget.HankyWidgetProvider.updateAllWidgets(HankyApplication.instance)
        return id
    }

    suspend fun addTask(
        title: String,
        targetMinutes: Int,
        requiresOffline: Boolean = false,
        category: String = "General",
        penaltyMinutesPerInfraction: Int = 30
    ): Long = addActivity(title, targetMinutes, requiresOffline, category, penaltyMinutesPerInfraction)

    suspend fun updateProgress(activityId: Long, elapsedSeconds: Long, penaltySeconds: Long) {
        activityDao.updateProgress(activityId, elapsedSeconds, penaltySeconds)
    }

    suspend fun addPenalty(activityId: Long, penaltySeconds: Long) {
        activityDao.addPenalty(activityId, penaltySeconds)
    }

    suspend fun markCompleted(activityId: Long): Boolean {
        val activity = activityDao.getActivityByIdSync(activityId) ?: return false
        val today = getTodayDateString()
        if (activity.date != today || activity.status == ActivityEntity.STATUS_INCOMPLETE) {
            if (activity.date < today && !activity.isCompleted) {
                finalizePastDaysIfNeeded()
            }
            return false
        }
        if (activity.isCompleted) return true

        val updated = activityDao.markCompleted(activityId, today, System.currentTimeMillis())
        if (updated <= 0) return false

        com.theadditya.hanky.service.InactivityReminderManager.recordActivity(HankyApplication.instance)
        com.theadditya.hanky.widget.HankyWidgetProvider.updateAllWidgets(HankyApplication.instance)

        val elapsedMins = activity.elapsedSeconds / 60L
        com.theadditya.hanky.service.NotificationDispatcher.recordTaskCompleted(
            title = activity.title,
            elapsedMinutes = elapsedMins,
            activityId = activity.id
        )
        checkAndNotifyGoal80IfCrossed()
        evaluateAndPersistBadges(suppressNotifications = false)
        return true
    }

    suspend fun checkAndNotifyGoal80IfCrossed() {
        val today = getTodayDateString()
        val tasks = getActivitiesForDateSync(today)
        if (tasks.isEmpty()) return
        val totalTarget = tasks.sumOf { it.totalRequiredSeconds }
        val totalElapsed = tasks.sumOf { it.elapsedSeconds }
        if (totalTarget <= 0L) return
        val pct = ((totalElapsed.toDouble() / totalTarget.toDouble()) * 100.0).toInt()
        if (pct >= 80) {
            val streak = preferences.currentStreak.first()
            com.theadditya.hanky.service.NotificationDispatcher.postGoal80Reached(
                context = HankyApplication.instance,
                completedPct = pct.coerceAtMost(100),
                streakDays = streak
            )
        }
    }

    suspend fun recordInfraction(
        activityId: Long,
        activityTitle: String,
        packageName: String,
        penaltyMinutes: Int = 30
    ) {
        val userId = preferences.currentUserId.first().coerceAtLeast(1L)
        activityDao.addPenalty(activityId, penaltyMinutes.toLong() * 60L)
        infractionDao.insert(
            InfractionEntity(
                userId = userId,
                activityId = activityId,
                activityTitle = activityTitle,
                packageName = packageName,
                penaltyMinutesAdded = penaltyMinutes
            )
        )
    }

    @OptIn(ExperimentalCoroutinesApi::class)
    fun getAllCompletedActivities(): Flow<List<ActivityEntity>> {
        return preferences.currentUserId.flatMapLatest { userId ->
            if (userId > 0) {
                activityDao.getAllCompletedActivities(userId)
            } else {
                flowOf(emptyList())
            }
        }
    }

    @OptIn(ExperimentalCoroutinesApi::class)
    fun getAllHistoryActivities(todayDate: String = getTodayDateString()): Flow<List<ActivityEntity>> {
        return preferences.currentUserId.flatMapLatest { userId ->
            if (userId > 0) {
                activityDao.getHistoryActivities(todayDate, userId)
            } else {
                flowOf(emptyList())
            }
        }
    }

    suspend fun saveNotification(
        category: String,
        title: String,
        body: String,
        relatedActivityId: Long? = null
    ) {
        val userId = preferences.currentUserId.first()
        if (userId <= 0L) return
        notificationDao.insert(
            NotificationEntity(
                userId = userId,
                category = category,
                title = title,
                body = body,
                relatedActivityId = relatedActivityId,
                createdAt = System.currentTimeMillis(),
                isRead = false
            )
        )
    }

    @OptIn(ExperimentalCoroutinesApi::class)
    fun getAllNotifications(): Flow<List<NotificationEntity>> {
        return preferences.currentUserId.flatMapLatest { userId ->
            if (userId > 0) {
                notificationDao.getAllForUser(userId)
            } else {
                flowOf(emptyList())
            }
        }
    }

    @OptIn(ExperimentalCoroutinesApi::class)
    fun getUnreadNotificationCount(): Flow<Int> {
        return preferences.currentUserId.flatMapLatest { userId ->
            if (userId > 0) {
                notificationDao.getUnreadCount(userId)
            } else {
                flowOf(0)
            }
        }
    }

    suspend fun markAllNotificationsRead() {
        val userId = preferences.currentUserId.first()
        if (userId > 0L) {
            notificationDao.markAllRead(userId)
        }
    }

    suspend fun clearAllNotifications() {
        val userId = preferences.currentUserId.first()
        if (userId > 0L) {
            notificationDao.clearAll(userId)
        }
    }

    @OptIn(ExperimentalCoroutinesApi::class)
    fun getAllDailyRecords(): Flow<List<DailyRecordEntity>> {
        return preferences.currentUserId.flatMapLatest { userId ->
            if (userId > 0) {
                dailyRecordDao.getAllRecords(userId)
            } else {
                flowOf(emptyList())
            }
        }
    }

    fun getAllDistractionApps(): Flow<List<DistractionAppEntity>> =
        distractionAppDao.getAllApps()

    suspend fun updateDistractionApp(packageName: String, isBlocked: Boolean) {
        distractionAppDao.updateAppBlockedStatus(packageName, isBlocked)
    }

    suspend fun populateInstalledAppsIfEmpty(apps: List<DistractionAppEntity>) {
        distractionAppDao.insertApps(apps)
    }

    suspend fun addCustomDistractionApp(packageName: String, appName: String) {
        val cleanPkg = packageName.trim()
        val cleanName = appName.trim().ifEmpty { cleanPkg }
        distractionAppDao.insertOrUpdateApp(
            DistractionAppEntity(
                packageName = cleanPkg,
                appName = cleanName,
                isBlocked = true
            )
        )
    }

    suspend fun deleteDistractionApp(packageName: String) {
        distractionAppDao.deleteApp(packageName)
    }

    suspend fun getBlockedPackageNames(): List<String> =
        distractionAppDao.getBlockedPackageNames()

    fun getBlockedPackageNamesFlow(): Flow<Set<String>> =
        distractionAppDao.getBlockedPackageNamesFlow()
            .map { it.toSet() }
            .distinctUntilChanged()

    suspend fun getAppCount(): Int =
        distractionAppDao.getAppCount()

    @OptIn(ExperimentalCoroutinesApi::class)
    fun getAllInfractions(): Flow<List<InfractionEntity>> {
        return preferences.currentUserId.flatMapLatest { userId ->
            if (userId > 0) {
                infractionDao.getAllInfractions(userId)
            } else {
                flowOf(emptyList())
            }
        }
    }

    suspend fun evaluateStreakForDay(date: String): Boolean {
        val userId = preferences.currentUserId.first()
        if (userId <= 0L) return false
        val existingRecord = dailyRecordDao.getRecordForDate(date, userId)
        val activities = activityDao.getActivitiesForDateSync(date, userId)
        if (activities.isEmpty()) {
            dailyRecordDao.insertOrUpdate(
                DailyRecordEntity(
                    date = date,
                    userId = userId,
                    totalTargetSeconds = 0,
                    totalElapsedSeconds = 0,
                    isStreakMaintained = false,
                    activityCount = 0
                )
            )
            if (existingRecord == null) {
                updateStreak(0)
            }
            return false
        }

        val totalTarget = activities.sumOf { it.totalRequiredSeconds }
        val totalElapsed = activities.sumOf { it.elapsedSeconds }
        val completionRatio = if (totalTarget > 0) totalElapsed.toDouble() / totalTarget.toDouble() else 0.0
        val isMaintained = completionRatio >= 0.80

        dailyRecordDao.insertOrUpdate(
            DailyRecordEntity(
                date = date,
                userId = userId,
                totalTargetSeconds = totalTarget,
                totalElapsedSeconds = totalElapsed,
                isStreakMaintained = isMaintained,
                activityCount = activities.size
            )
        )

        if (existingRecord == null) {
            val currentStreak = preferences.currentStreak.first()
            if (isMaintained) {
                updateStreak(currentStreak + 1)
            } else {
                updateStreak(0)
            }
        }

        evaluateAndPersistBadges(suppressNotifications = false)
        return isMaintained
    }

    /**
     * Atomically closes all unfinished tasks from dates prior to today as INCOMPLETE,
     * evaluates any unrecorded past days, cancels stale yesterday notifications,
     * and returns a summary for the most recent rolled-over date if tasks were finalized.
     */
    suspend fun finalizePastDaysIfNeeded(force: Boolean = false): RolloverResult? = withContext(Dispatchers.IO) {
        val userId = preferences.currentUserId.first()
        if (userId <= 0L) return@withContext null

        val fastToday = getTodayDateString()
        if (!force && lastRolloverCheckedDate == fastToday && lastRolloverCheckedUserId == userId) {
            return@withContext null
        }

        rolloverMutex.withLock {
            val today = getTodayDateString()
            if (!force && lastRolloverCheckedDate == today && lastRolloverCheckedUserId == userId) {
                return@withLock null
            }

            val unclosed = activityDao.getUnclosedPastActivities(today, userId)
            val pastDates = activityDao.getPastActivityDates(today, userId)
            val now = System.currentTimeMillis()

            val closedCount = if (unclosed.isNotEmpty()) {
                activityDao.markIncompleteForPastDates(today, userId, now)
            } else 0

            for (pastDate in pastDates) {
                if (dailyRecordDao.getRecordForDate(pastDate, userId) == null) {
                    evaluateStreakForDay(pastDate)
                }
            }

            // Also check yesterday in case user had 0 tasks yesterday (after account creation)
            val yesterday = LocalDate.now().minusDays(1).format(DateTimeFormatter.ISO_LOCAL_DATE)
            val user = getActiveUserSync()
            val createdDate = user?.let {
                Instant.ofEpochMilli(it.createdAt).atZone(ZoneId.systemDefault()).toLocalDate()
            }
            val yesterdayDate = LocalDate.now().minusDays(1)
            if (createdDate != null && !yesterdayDate.isBefore(createdDate) &&
                dailyRecordDao.getRecordForDate(yesterday, userId) == null
            ) {
                evaluateStreakForDay(yesterday)
            }

            lastRolloverCheckedDate = today
            lastRolloverCheckedUserId = userId

            if (closedCount > 0) {
                com.theadditya.hanky.service.InactivityReceiver.stopActiveRingtone(HankyApplication.instance)
                com.theadditya.hanky.widget.HankyWidgetProvider.updateAllWidgets(HankyApplication.instance)

                val summaryDate = unclosed.maxOf { it.date }
                val summaryTasks = activityDao.getActivitiesForDateSync(summaryDate, userId)
                val totalTarget = summaryTasks.sumOf { it.totalRequiredSeconds }
                val totalElapsed = summaryTasks.sumOf { it.elapsedSeconds }
                val pct = if (totalTarget > 0L) {
                    ((totalElapsed.toDouble() / totalTarget.toDouble()) * 100.0).toInt().coerceIn(0, 100)
                } else 0
                val maintained = pct >= 80
                val incompleteForDate = unclosed.count { it.date == summaryDate }
                val streak = preferences.currentStreak.first()

                return@withLock RolloverResult(
                    finalizedDate = summaryDate,
                    incompleteCount = incompleteForDate,
                    completionPct = pct,
                    isStreakMaintained = maintained,
                    newStreak = streak
                )
            }

            null
        }
    }

    suspend fun updateStreak(newStreak: Int) {
        val userId = preferences.currentUserId.first()
        if (userId > 0) {
            userDao.updateStreak(userId, newStreak)
        }
        preferences.updateStreak(newStreak)
    }

    /**
     * Evaluates both milestone and improvement badges against the full user database
     * (including retroactive pre-existing history) and persists newly unlocked badges.
     */
    suspend fun evaluateAndPersistBadges(suppressNotifications: Boolean = false) = withContext(Dispatchers.IO) {
        val userId = preferences.currentUserId.first()
        if (userId <= 0L) return@withContext

        badgeEvaluationMutex.withLock {
            val today = getTodayDateString()
            val nowMillis = System.currentTimeMillis()
            val records = dailyRecordDao.getAllRecords(userId).first()
            val activities = activityDao.getAllActivitiesForUserSync(userId)
            val existing = badgeDao.getBadgesForUserSync(userId).associateBy { it.badgeId }
            val user = userDao.getUserByIdSync(userId)
            val streak = preferences.currentStreak.first()

            val eval = BadgeEvaluator.evaluate(
                BadgeEvaluationInput(
                    todayDate = today,
                    nowMillis = nowMillis,
                    dailyRecords = records,
                    activities = activities,
                    currentStreak = streak,
                    longestStreak = user?.longestStreak ?: 0,
                    existingUnlocked = existing
                )
            )

            _badgesState.value = eval.statuses
            _weeklyImprovementState.value = eval.weeklySummary
            _unseenBadgeCountState.value = eval.statuses.count { it.isUnlocked && !it.isSeen }

            val isInitialBackfill = !preferences.isRetroactiveBadgeBackfillDone(userId)
            val shouldSuppressAlerts = suppressNotifications || isInitialBackfill

            if (eval.newlyUnlocked.isNotEmpty()) {
                val entitiesToInsert = eval.newlyUnlocked.map { badge ->
                    BadgeEntity(
                        userId = userId,
                        badgeId = badge.definition.id,
                        unlockedAt = badge.unlockedAt ?: nowMillis,
                        snapshotText = badge.snapshotText,
                        isSeen = false,
                        isNotified = !shouldSuppressAlerts
                    )
                }
                badgeDao.insertOrIgnore(entitiesToInsert)
                _userBadgeEntitiesState.value = badgeDao.getBadgesForUserSync(userId)

                if (!shouldSuppressAlerts && preferences.isInactivityReminderEnabledNow()) {
                    val appContext = HankyApplication.instance
                    for (badge in eval.newlyUnlocked) {
                        com.theadditya.hanky.service.NotificationDispatcher.postBadgeUnlocked(
                            context = appContext,
                            badgeId = badge.definition.id,
                            badgeTitle = badge.definition.title,
                            snapshotText = badge.snapshotText
                        )
                    }
                }
            }

            if (isInitialBackfill) {
                preferences.markRetroactiveBadgeBackfillDone(userId)
            }
        }
    }

    suspend fun markBadgesSeen() = withContext(Dispatchers.IO) {
        val userId = preferences.currentUserId.first()
        if (userId <= 0L) return@withContext
        badgeDao.markAllSeen(userId)
    }

    suspend fun checkAndPostPeriodicBadgeTarget(context: android.content.Context) = withContext(Dispatchers.IO) {
        val userId = preferences.currentUserId.first()
        if (userId <= 0L) return@withContext

        if (badgeDao.getBadgesForUserSync(userId).isEmpty() && !preferences.isRetroactiveBadgeBackfillDone(userId)) {
            evaluateAndPersistBadges(suppressNotifications = true)
        }

        val currentStatuses = _badgesState.value
        val nextTarget = BadgeEvaluator.sortForRecentRow(currentStatuses)
            .firstOrNull { !it.isUnlocked }
            ?: return@withContext

        com.theadditya.hanky.service.NotificationDispatcher.postBadgeTarget(
            context = context,
            badgeTitle = nextTarget.definition.title,
            progressLabel = nextTarget.progressLabel,
            criteriaHint = nextTarget.definition.criteriaText
        )
    }
}
