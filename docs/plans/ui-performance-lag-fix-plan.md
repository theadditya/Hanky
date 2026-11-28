# Implementation Plan: Fixing UI Lag, Slow Screen Transitions, and Frame Drops in Hanky

## Goal Description
The Hanky Android application currently experiences noticeable UI lag, delayed interactions, and sluggish screen/tab transitions. A full audit of the codebase identified **7 concrete, compounding root causes** across Compose UI rendering, `HorizontalPager` navigation, `GeneralScreen` app-scanning race conditions, un-deduplicated DataStore flows triggering Room re-queries, missing SQLite indexes, 1-second background widget broadcasts, and unoptimized build configuration.

This plan documents the exact root causes and specifies a coordinated, zero-regression optimization plan to make screen switches, scrolling, and interactions instantaneous and smooth.

---

## Exact Root Causes of Slow & Laggy UI

```mermaid
flowchart TD
    A["User taps tab / changes setting / focuses"] --> B["MainActivity: HorizontalPager(beyondViewportPageCount = 1)<br/>+ animateScrollToPage across intermediate pages"]
    A --> C["PreferencesManager: DataStore Flows lack distinctUntilChanged()"]
    A --> D["FocusForegroundService: 1s updateNotification()"]

    B --> E["GeneralScreen composed eagerly even when tapping Profile"]
    B --> F["ProfileScreen builds 42-cell calendar + 3x associateBy + 42x DateTimeFormatter"]
    B --> G["graphicsLayer(alpha < 1f) forces full-screen HWUI saveLayer"]

    E --> H["Race condition: blockedApps initial=emptyList()<br/>triggers full PackageManager scan + Room INSERT on every visit"]
    E --> I["5 synchronous Binder IPC checks on Main Thread"]

    C --> J["ANY DataStore write re-emits currentUserId & isLoggedIn"]
    J --> K["HankyRepository flatMapLatest cancels & re-queries 7 Room Flows"]

    D --> L["HankyWidgetProvider.updateAllWidgets() broadcast EVERY 1 second"]
    D --> M["SQLite SELECT blockedPackages EVERY 1 second"]

    N["Release/Debug APK: isMinifyEnabled = false & no profileinstaller"] --> O["Unoptimized Compose & ART JIT compilation on UI thread"]
```

### 1. `HorizontalPager` Sequential Multi-Page Animation & Full-Screen Hardware Layers (`MainActivity.kt`)
- **Sequential Page Instantiation:** `MainTabsPagerScreen` uses `HorizontalPager(beyondViewportPageCount = 1)` (`MainActivity.kt#L381-L384`) and `HankyBottomNavigationBar` calls `pagerState.animateScrollToPage(page = index)` (`MainActivity.kt#L448-L451`). Tapping from **Tasks** (page 0) to **Profile** (page 3) physically animates across pages `0 -> 1 -> 2 -> 3`, forcing the Main Thread to instantiate, compose, measure, and lay out **History**, **General**, and **Profile** sequentially inside a 240ms animation.
- **Full-Screen Offscreen Layer Allocation:** Each page `Box` applies `alpha = (1f - (pageOffset * 0.25f))` in `graphicsLayer` (`MainActivity.kt#L391-L398`). Setting `alpha < 1f` on an entire screen forces Android's HWUI to allocate a full-screen offscreen hardware buffer (`saveLayer`) on every swipe frame.

### 2. `GeneralScreen` App-Scan Race Condition & Main-Thread Binder IPC (`GeneralScreen.kt`)
- **Full-Device `PackageManager` Scan on Every Visit:** `blockedApps` is collected with `initial = emptyList()` (`GeneralScreen.kt#L91`). Immediately afterward, `LaunchedEffect(rescanTrigger)` checks `if (rescanTrigger == 0 && blockedApps.isNotEmpty()) return@LaunchedEffect` (`GeneralScreen.kt#L258-L259`). Because Room loads asynchronously, `blockedApps` is **always empty** on Frame 0, so **every time `GeneralScreen` enters composition** (including when prefetched while viewing **History** or **Profile**), it runs `queryIntentActivities` + `getInstalledApplications(GET_META_DATA)` + `getApplicationInfo` + `getApplicationLabel` for every app on the device and executes `repo.populateInstalledAppsIfEmpty(...)`, which invalidates `distraction_apps` and triggers list re-sorting and recomposition.
- **5 Synchronous Binder IPC Calls on Main Thread:** Initial composition (`GeneralScreen.kt#L217-L223`) and `ON_RESUME` (`GeneralScreen.kt#L243-L249`) synchronously query `AppOpsManager`, `PackageManager`, `NotificationManagerCompat`, `AlarmManager`, and `AudioManager` on the UI thread.
- **Nested `LazyColumn` & Un-debounced Search/Sort:** A `300.dp` `LazyColumn` is nested inside the outer `LazyColumn` (`GeneralScreen.kt#L1381`). Toggling a switch updates Room and re-runs `ORDER BY isBlocked DESC, appName COLLATE NOCASE ASC`, re-sorting and recomposing the visible list immediately.

### 3. DataStore Flows Without `distinctUntilChanged()` Causing Global Room Re-Queries (`PreferencesManager.kt`, `HankyRepository.kt`, `MainActivity.kt`)
- In `PreferencesManager.kt#L255-L271`, `currentStreak`, `userBio`, `currentUserId`, and `isLoggedIn` map directly from `context.dataStore.data` **without `.distinctUntilChanged()`** or `StateFlow` backing.
- Consequently, **any edit to any DataStore key** (theme, font scale, alarm tone, schedule, streak, profile, reminder settings) causes `dataStore.data` to re-emit:
  - `MainActivity` re-evaluates `isLoggedIn` at the root of the UI tree (`MainActivity.kt#L165`).
  - `HankyRepository` uses `preferences.currentUserId.flatMapLatest { ... }` in 7 places (`init`, `getTodayActivities`, `getAllCompletedActivities`, `getAllHistoryActivities`, `getAllNotifications`, `getUnreadNotificationCount`, `getAllDailyRecords`, `getAllInfractions`), **cancelling and re-executing all active Room SQLite queries simultaneously** whenever any preference changes.

### 4. Redundant `finalizePastDaysIfNeeded()` & Synchronous Startup Work (`MainActivity.kt`, `ActivitiesScreen.kt`, `HistoryScreen.kt`)
- `finalizePastDaysIfNeeded()` is triggered simultaneously on cold start / resume / tab entry from 4 places: `MainActivity.onCreate()`, `MainActivity.onResume()`, `TasksScreen` `ON_RESUME` (on Main scope), and `HistoryScreen` `LaunchedEffect` + `ON_RESUME` (on Main scope), queuing behind `rolloverMutex` and repeating DB queries.
- `MainActivity.onCreate()` (`MainActivity.kt#L154-L159`) runs `WorkManager.getInstance(this).enqueueUniquePeriodicWork(...)` and 4 `AlarmManager` schedulers synchronously on the UI thread before first frame.

### 5. Compose Recomposition Traps, Continuous Animations & Heavy Drawing (`ActivitiesScreen.kt`, `HalfCircularGoalGauge.kt`, `DedicatedFocusScreen.kt`, `ProfileScreen.kt`, `NeoBrutalism.kt`)
- **Animation State Read During Composition:** `HalfCircularGoalGauge` (`HalfCircularGoalGauge.kt#L68-L72`, `#L164`, `#L261`) and `DedicatedFocusScreen` (`DedicatedFocusScreen.kt#L457-L497`) read `animatedProgress` / `animatedSweep` outside the `Canvas` draw block, forcing full composable recomposition on every animation frame instead of isolating reads to the draw phase.
- **Unbounded Infinite Animations:** `StreakPillBadge` (`ActivitiesScreen.kt#L540-L585`) and `TotalLoggedDaysStatCard` (`ProfileScreen.kt#L520-L565`) run `rememberInfiniteTransition` continuously at 60/120Hz even when idle or kept alive off-screen.
- **`TasksScreen` Overhead:** Unconditionally collects `repo.getAllNotifications()` (up to 200 rows) even when the sheet is closed (`ActivitiesScreen.kt#L105`); computes totals inline without `remember(todayTasks)`; and uses `Modifier.composed` inside `neoBrutalInteractive` (`NeoBrutalism.kt#L65-L100`) on every task card.
- **`ProfileScreen` Synchronous Grid Build & Repeated Work:** `MonthlyConsistencyCalendar` creates `DateTimeFormatter.ofPattern("yyyy-MM-dd")` **up to 42 times inside the render loop** (`ProfileScreen.kt#L1529`), `FocusImprovementChart` creates it 7–14 times (`ProfileScreen.kt#L1009`), `dailyRecords.associateBy { it.date }` is rebuilt 3 separate times, and `UserAvatarView` discards/re-decodes the bitmap whenever `ProfileScreen` leaves composition.

### 6. 1-Second Broadcast & SQLite Polling Storm in `FocusForegroundService` (`FocusForegroundService.kt`, `HankyWidgetProvider.kt`)
- `FocusForegroundService.updateNotification()` calls `HankyWidgetProvider.updateAllWidgets(this)` **every 1 second** (`FocusForegroundService.kt#L584-L588`), firing an app-wide broadcast and triggering Room/DataStore/Launcher `RemoteViews` updates every second.
- `startDistractionWatcher()` runs `repo.getBlockedPackageNames()` against SQLite **every 1 second** (`FocusForegroundService.kt#L460`) instead of observing a cached `StateFlow`.

### 7. Missing Room Indexes & Unoptimized Build Config (`ActivityEntity.kt`, `InfractionEntity.kt`, `app/build.gradle.kts`)
- `activities` and `infractions` have **no SQLite indexes** on `(userId, date)` / `(userId, activityId)`, causing full table scans as history grows.
- `app/build.gradle.kts` sets `isMinifyEnabled = false` even on `release` (`app/build.gradle.kts#L26-L33`), and `Hanky.apk` (`17,864,987` bytes) is identical to `Hanky-debug.apk`. Without R8 minification or `androidx.profileinstaller` Baseline Profiles, Jetpack Compose runs unoptimized debug/JIT code that is typically **3–5× slower per frame**.

---

## User Review Required

- **Database Schema Bump (`v5 -> v6`):** Adding Room indexes on `activities` (`userId`, `date`, `status`) and `infractions` (`userId`, `activityId`) requires bumping `HankyDatabase` from `version = 5` to `version = 6` with an explicit `MIGRATION_5_6` (`CREATE INDEX IF NOT EXISTS ...`). Existing user data will be preserved cleanly.
- **Release APK Benchmarking:** After code changes, testing with `./gradlew assembleRelease` (with R8 enabled + Baseline Profiles) instead of the debug APK will eliminate debug Compose overhead and ART JIT stalls on screen transitions.

---

## Open Questions

1. **Non-Adjacent Tab Switching (`MainActivity.kt`):** When tapping a distant bottom-nav tab (e.g., `Tasks` → `Profile`), do you prefer an instant snap (`pagerState.scrollToPage(index)`) so intermediate tabs (`History`, `General`) are never built mid-transition, while keeping finger-swipe sliding intact? *(Recommended)*
2. **Idle Pulse Animations:** Should we remove the continuous infinite pulsing animations on `StreakPillBadge` (`TasksScreen`) and `TotalLoggedDaysStatCard` (`ProfileScreen`)—or replace them with a one-shot animation when the count changes—so idle GPU/Choreographer frame work drops to 0%?
3. **General Screen Blocked Apps List:** Do you want to keep the inline `300.dp` scrollable Blocked Apps box inside `GeneralScreen` (optimized with debounced search, cached scan check, and stable items), or move the app picker into a dedicated modal sheet/dialog opened from a summary card?

---

## Proposed Changes

### Component 1: Reactive State & Database Optimization (`data/`)

#### [MODIFY] `app/src/main/java/com/theadditya/hanky/data/repository/PreferencesManager.kt`
- Cache `currentUserId`, `isLoggedIn`, `currentStreak`, and `userBio` in `MutableStateFlow`s initialized from `fastPrefs` (matching `themeModeState`, `colorThemeState`, etc.) and expose `.distinctUntilChanged()` on any DataStore-backed flows so unrelated preference writes never re-trigger `MainActivity` or `HankyRepository`'s `flatMapLatest` Room queries.
- Update `setLoggedInUser`, `clearSession`, `updateStreak`, and `updateProfile` to keep `fastPrefs` + `MutableStateFlow`s synchronously updated.

#### [MODIFY] `app/src/main/java/com/theadditya/hanky/data/model/ActivityEntity.kt`
- Add composite SQLite indexes on `(userId, date)` and `(userId, status, date)`.

#### [MODIFY] `app/src/main/java/com/theadditya/hanky/data/model/InfractionEntity.kt`
- Add index on `(userId, activityId)`.

#### [MODIFY] `app/src/main/java/com/theadditya/hanky/data/dao/DistractionAppDao.kt`
- Add `suspend fun getAppCount(): Int` (`SELECT COUNT(*) FROM distraction_apps`) and `fun getBlockedPackageNamesFlow(): Flow<List<String>>` (`SELECT packageName FROM distraction_apps WHERE isBlocked = 1`).

#### [MODIFY] `app/src/main/java/com/theadditya/hanky/data/HankyDatabase.kt`
- Bump `version = 6` and add `MIGRATION_5_6` creating the 3 new indexes with `CREATE INDEX IF NOT EXISTS`.

#### [MODIFY] `app/src/main/java/com/theadditya/hanky/data/repository/HankyRepository.kt`
- Add `@Volatile private var lastRolloverCheckedDate: String? = null` inside `finalizePastDaysIfNeeded()` wrapped in `withContext(Dispatchers.IO)` so repeated calls on the same day return `null` immediately without acquiring the mutex or hitting Room. Clear `lastRolloverCheckedDate` on `logout()` / `login()` / `signUp()`.
- Expose `getAppCount(): Int` and `getBlockedPackageNamesFlow(): Flow<Set<String>>` (mapped with `.map { it.toSet() }.distinctUntilChanged()`).
- Ensure `SecurityUtils.hashPassword` / `verifyPassword` in `signUp`, `login`, `changePassword`, and `resetPassword` run inside `withContext(Dispatchers.Default)`.

---

### Component 2: Navigation, Pager & Startup Path (`MainActivity.kt`)

#### [MODIFY] `app/src/main/java/com/theadditya/hanky/MainActivity.kt`
- **Defer Non-Critical Startup Work:** Move `scheduleMidnightStreakWorker()`, `MidnightRolloverReceiver.scheduleAll(this)`, `InactivityReminderManager.ensureInactivityAlarmScheduled(this)`, `DailyPlanningReminderManager.scheduleNextPlanningReminder(this)`, and `BedtimeAlarmManager.scheduleWakeAlarm(this)` out of synchronous `onCreate` into `lifecycleScope.launch(Dispatchers.Default)` so cold start / first frame isn't blocked by WorkManager initialization and AlarmManager IPC.
- **Avoid Duplicate Catch-Up:** Remove the redundant `triggerMidnightCatchUp()` call in `onCreate()` since `onResume()` already triggers it immediately after `onCreate()`, and rely on `HankyRepository`'s fast `lastRolloverCheckedDate` guard.
- **Eliminate Sequential Multi-Page Compose & HWUI Offscreen Layers:**
  - Set `beyondViewportPageCount = 0` on `HorizontalPager` so off-screen heavy tabs (`General`, `Profile`) are not composed while the user is on `Tasks`.
  - Remove the `alpha` and `scale` `graphicsLayer` modifier on the full-screen `Box` inside `HorizontalPager` so HWUI does not allocate full-screen offscreen hardware layers during swipes.
  - In `HankyBottomNavigationBar`: when `kotlin.math.abs(selectedPage - index) > 1`, call `pagerState.scrollToPage(index)` (direct jump, zero intermediate page composition); when `== 1`, keep `pagerState.animateScrollToPage(index, tween(200, easing = FastOutSlowInEasing))`.

---

### Component 3: Fixing `GeneralScreen` Scan Race, IPC Overhead & List Lag (`GeneralScreen.kt`)

#### [MODIFY] `app/src/main/java/com/theadditya/hanky/ui/screens/general/GeneralScreen.kt`
- **Fix the App-Scan Race Condition:** Inside `LaunchedEffect(rescanTrigger)`, check `val existingCount = withContext(Dispatchers.IO) { repo.getAppCount() }` instead of `blockedApps.isNotEmpty()`. Only scan `PackageManager` when `rescanTrigger > 0 || existingCount == 0`. Mutate `isLoadingApps` on the Main dispatcher before/after `withContext(Dispatchers.IO)`.
- **Offload Permission & Audio Binder IPC:** Initialize permission states (`hasUsageAccess`, `hasPhonePermission`, `hasNotificationPermission`, `canScheduleExactAlarms`, `isNotificationMuted`) asynchronously in `LaunchedEffect(Unit)` and inside `scope.launch(Dispatchers.IO)` on `ON_RESUME` instead of blocking the Main Thread during initial composition.
- **Optimize Search & App List Rendering:** Add a 150ms debounce (`snapshotFlow { searchQuery }.debounce(150)`) or `derivedStateOf` for `filteredApps`, add `contentType = "blocked_app_row"` in `items(...)`, and extract `BlockedAppRow` as a clean `@Composable` taking primitive fields (`packageName`, `appName`, `isBlocked`, `onToggle`) so Compose skips unchanged rows.

---

### Component 4: Compose Recomposition & Drawing Optimization (`ui/`)

#### [MODIFY] `app/src/main/java/com/theadditya/hanky/ui/components/HalfCircularGoalGauge.kt`
- Defer reading `animatedProgress` (`State<Float>`) into the `Canvas` draw lambda (`val progress = animatedProgressState.value`) instead of reading `val animatedProgress by animateFloatAsState(...)` in the composable body. This drops per-frame recompositions during the 700ms progress animation from the entire card down to **0 recompositions** (draw-phase only).

#### [MODIFY] `app/src/main/java/com/theadditya/hanky/ui/screens/focus/DedicatedFocusScreen.kt`
- Defer reading `animatedSweep` into `Canvas { ... }` so ring animations execute strictly in the draw phase without recomposing the countdown screen.
- Isolate the 1-second countdown text + ring into a dedicated child `@Composable FocusTimerDisplay(...)` so `FocusForegroundService.serviceState` ticks do not recompose the top bar, banners, or bottom action buttons every second.

#### [MODIFY] `app/src/main/java/com/theadditya/hanky/ui/components/NeoBrutalism.kt`
- Replace `Modifier.composed { ... }` in `neoBrutalInteractive` with a lightweight non-`composed` / `Modifier.Node` helper to eliminate per-card `composed` overhead in `LazyColumn`.

#### [MODIFY] `app/src/main/java/com/theadditya/hanky/ui/screens/activities/ActivitiesScreen.kt`
- **Lazy Notification Subscription:** Only collect `repo.getAllNotifications()` inside `if (showNotificationsSheet) { ... }` instead of collecting up to 200 `NotificationEntity` rows unconditionally at the top of `TasksScreen`.
- **Memoize Derived Metrics:** Wrap `totalTargetSec`, `totalElapsedSec`, `overallPercentage`, and `completedTasksCount` in `remember(todayTasks) { ... }`.
- **Remove Redundant `ON_RESUME` Rollover Call** (or keep it safe via `Dispatchers.IO` + fast repository date check) and remove the idle infinite `rememberInfiniteTransition` in `StreakPillBadge`.
- Add `contentType = "task_card"` to `LazyColumn` `items(...)`.

#### [MODIFY] `app/src/main/java/com/theadditya/hanky/ui/screens/profile/ProfileScreen.kt`
- Hoist `private val ISO_DATE_FORMATTER = DateTimeFormatter.ISO_LOCAL_DATE` to file level—eliminating 42+ `DateTimeFormatter.ofPattern` allocations per render in `MonthlyConsistencyCalendar` and 7–14 in `FocusImprovementChart`.
- Compute `recordMap` once in `ProfileScreen` (`remember(dailyRecords) { dailyRecords.associateBy { it.date } }`) and pass `recordMap` + primitive `todayElapsedSec` / `todayTargetSec` / `todayHasTasks` to `FocusImprovementChart` and `MonthlyConsistencyCalendar`.
- Add an in-memory `LruCache<String, Bitmap>` + pre-API-28 `inSampleSize` decoding in `UserAvatarView` so switching tabs never re-decodes the avatar image from storage.
- Replace the idle infinite `rememberInfiniteTransition` in `TotalLoggedDaysStatCard` with a static or one-shot pulse on `totalDays` change.

#### [MODIFY] `app/src/main/java/com/theadditya/hanky/ui/screens/history/HistoryScreen.kt`
- Add `contentType = "history_card"` to `items(...)`, ensure `ON_RESUME` rollover runs on `Dispatchers.IO`, and add a clean limit/windowing option (e.g., recent 150 sessions with "Show All" toggle) so long-term history never stalls list rendering.

---

### Component 5: Service & Widget Throttling (`service/`)

#### [MODIFY] `app/src/main/java/com/theadditya/hanky/service/FocusForegroundService.kt`
- **Throttle Widget Broadcasts:** Remove `HankyWidgetProvider.updateAllWidgets(this)` from the 1-second `updateNotification()` path. Only update home-screen widgets on session start, pause, resume, stop, penalty, or once every 60 seconds (`newElapsed % 60L == 0L`).
- **Observe Blocked Packages Reactively:** Collect `repo.getBlockedPackageNamesFlow()` into an in-memory `@Volatile var cachedBlockedPackages: Set<String>` inside `serviceScope` instead of executing a Room SQLite query every 1 second inside `startDistractionWatcher()`.

---

### Component 6: Build & Runtime Optimization (`app/build.gradle.kts`, `proguard-rules.pro`)

#### [MODIFY] `app/build.gradle.kts`
- Enable `isMinifyEnabled = true` and `isShrinkResources = true` in `buildTypes.release`.
- Add `implementation("androidx.profileinstaller:profileinstaller:1.4.1")` so ART pre-compiles Compose/Material3/Navigation hot paths.

#### [MODIFY] `app/proguard-rules.pro`
- Ensure Room entities/DAOs and any reflection-used classes have standard keep rules.

---

## Verification Plan

### Automated Tests
1. **Unit & Migration Tests:**
   ```bash
   ./gradlew testDebugUnitTest
   ```
   - Verify existing tests (`ActivityRolloverTest`, `DailyPlanningReminderLogicTest`, `NotificationCopyRegistryTest`, `ToneStorageHelperTest`) pass.
   - Add unit tests for `HankyRepository.finalizePastDaysIfNeeded()` fast-path idempotency and `PreferencesManager` flow emission deduplication.
2. **Debug & Minified Release Builds:**
   ```bash
   ./gradlew assembleDebug assembleRelease
   ```
   - Confirm R8 minification + resource shrinking compiles cleanly with zero missing-class warnings.

### Manual Verification
1. **Install Release APK (`app/build/outputs/apk/release/app-release.apk`)** on device/emulator (avoiding debug-mode Compose overhead).
2. **Tab Switching Responsiveness:** Tap directly between `Tasks -> Profile`, `Profile -> Tasks`, `Tasks -> General`, and swipe across tabs; verify zero multi-page stutter and instant response.
3. **General Screen Entry:** Open `General` tab multiple times and verify "Scanning installed apps..." does **not** re-run after initial population unless Refresh is tapped, and toggling blocked apps does not lag.
4. **Active Focus Session:** Start a focus task, verify the 1-second timer counts smoothly with zero lag while navigating back/forth, and verify widget updates and Room blocked-app queries no longer fire every second.
5. **Preferences & Theme Switch:** Toggle Light/Dark mode or Accent Color in `General` and verify instant theme update without re-triggering Room history/tasks queries.
