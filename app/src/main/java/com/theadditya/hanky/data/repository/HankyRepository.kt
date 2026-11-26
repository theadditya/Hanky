package com.theadditya.hanky.data.repository

import com.theadditya.hanky.HankyApplication
import com.theadditya.hanky.data.HankyDatabase
import com.theadditya.hanky.data.model.ActivityEntity
import com.theadditya.hanky.data.model.DailyRecordEntity
import com.theadditya.hanky.data.model.DistractionAppEntity
import com.theadditya.hanky.data.model.InfractionEntity
import com.theadditya.hanky.data.model.UserEntity
import com.theadditya.hanky.data.security.SecurityUtils
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.flow.flatMapLatest
import kotlinx.coroutines.flow.flowOf
import kotlinx.coroutines.launch
import java.time.LocalDate
import java.time.format.DateTimeFormatter
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale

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

    private val repoScope = CoroutineScope(SupervisorJob() + Dispatchers.IO)
    private val _activeUserFlow = MutableStateFlow<UserEntity?>(null)
    val activeUserFlow: StateFlow<UserEntity?> = _activeUserFlow.asStateFlow()

    @Volatile
    var cachedUser: UserEntity? = null
        private set

    init {
        repoScope.launch {
            // Immediate synchronous pre-fill if user ID is known
            val initialUserId = preferences.cachedUserId
            if (initialUserId > 0) {
                val preloadedUser = userDao.getUserByIdSync(initialUserId)
                if (preloadedUser != null) {
                    cachedUser = preloadedUser
                    _activeUserFlow.value = preloadedUser
                    if (preloadedUser.profilePictureUri != null) {
                        preferences.setProfilePictureUri(preloadedUser.profilePictureUri)
                    }
                }
            }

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

        val passwordHash = SecurityUtils.hashPassword(password)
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

        val isPasswordCorrect = SecurityUtils.verifyPassword(password, user.passwordHash)
        if (!isPasswordCorrect) {
            return Result.failure(IllegalArgumentException("Incorrect password. Access denied."))
        }

        cachedUser = user
        _activeUserFlow.value = user
        preferences.setLoggedInUser(user.id)
        preferences.updateProfile(user.username, user.bio)
        preferences.updateStreak(user.currentStreak)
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
        preferences.clearSession()
        preferences.updateStreak(0)
        val app = HankyApplication.instance
        if (com.theadditya.hanky.service.FocusForegroundService.serviceState.value is com.theadditya.hanky.service.FocusForegroundService.FocusState.Running) {
            com.theadditya.hanky.service.FocusForegroundService.stopFocus(app)
        }
        com.theadditya.hanky.service.InactivityReminderManager.cancelInactivityAlarm(app)
        com.theadditya.hanky.service.DailyPlanningReminderManager.cancelPlanningReminders(app)
        com.theadditya.hanky.service.AlarmSoundController.stop(app)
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
    fun getTodayActivities(): Flow<List<ActivityEntity>> {
        return preferences.currentUserId.flatMapLatest { userId ->
            if (userId > 0) {
                activityDao.getActivitiesForDate(getTodayDateString(), userId)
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

    suspend fun markCompleted(activityId: Long) {
        activityDao.markCompleted(activityId)
        com.theadditya.hanky.service.InactivityReminderManager.recordActivity(HankyApplication.instance)
        com.theadditya.hanky.widget.HankyWidgetProvider.updateAllWidgets(HankyApplication.instance)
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
        val userId = preferences.currentUserId.first().coerceAtLeast(1L)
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
            updateStreak(0)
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

        val currentStreak = preferences.currentStreak.first()
        if (isMaintained) {
            updateStreak(currentStreak + 1)
        } else {
            updateStreak(0)
        }

        return isMaintained
    }

    suspend fun updateStreak(newStreak: Int) {
        val userId = preferences.currentUserId.first()
        if (userId > 0) {
            userDao.updateStreak(userId, newStreak)
        }
        preferences.updateStreak(newStreak)
    }
}
