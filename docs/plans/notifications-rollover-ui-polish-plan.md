# Implementation Plan: Notifications Diversification & Persistence, 12 AM Rollover Lock, Collapsible Progress Bar, and Minimal UI Copy

## Goal Description
This plan addresses four coordinated product and engineering improvements in **Hanky**:
1. **Diversified, Auto-Rotated & Saved Notifications (Hidden Personality Controls):** Remove the user-facing notification personality selector and copy browser from `GeneralScreen`, keep all personality pools internally while automatically diversifying across every persona and expanded notification type, and persist every delivered notification in Room for user review.
2. **12:00 AM Day-End Rollover & Day-2 Completion Lock:** Ensure unfinished tasks from a previous day (`date < today`) are immediately finalized as `INCOMPLETE` at midnight (and on catch-up), surfaced directly in `HistoryScreen`, and strictly prevented from being started, resumed, or marked completed on Day 2 via stale notifications, active services, or UI actions.
3. **Scroll-Shrinking Progress Header on Tasks Screen:** Replace the rigid `HalfCircularGoalGauge` header layout in `TasksScreen` with a scroll-linked collapsible container that shrinks into a compact summary strip during task scrolling—retaining percentage, remaining time, tasks done, focus time, and the 80% target without consuming vertical space.
4. **Minimal, Professional Card & Box Naming:** Audit and replace verbose, "spoon-feeding" card/box titles and microcopy across all screens, dialogs, and widgets with concise, professional labels.

---

## User Review Required

- **Saved Notifications Access Point:** To fulfill *"all the notifications should be saved for the users"*, this plan adds a `NotificationEntity` Room table (`notifications`) + `NotificationDao` that logs every pushed alert, plus a minimal **Inbox / Bell** icon button in the `TasksScreen` header (next to the streak pill) opening a clean saved-notifications sheet—without exposing any personality selector or copy-browser controls.
- **Database Schema Upgrade (v4 → v5):** Adding `status` / `closedAt` to `ActivityEntity` (`activities`) and adding the `notifications` table bumps `HankyDatabase` from `version = 4` to `version = 5` with an explicit `MIGRATION_4_5` SQL migration so existing user data is preserved.

---

## Open Questions

1. **In-App Saved Notifications UI:** Should the saved notification history be accessible via a minimal Bell icon in `TasksScreen` (with an unread dot and "Clear All"), or as a tab/filter inside `HistoryScreen`?
2. **Midnight Rollover Notification:** When yesterday's unfinished tasks are finalized as `INCOMPLETE` at 12:00 AM (or on first morning catch-up), should Hanky also push & save a `DAY_ROLLOVER_SUMMARY` notification (e.g., *"Yesterday: 72% · 2 tasks marked incomplete"*)?

---

## Proposed Changes

### Component 1: Hidden Notification Personality UI, Forced Diversification, New Types & Saved Notification Store

- **Modify `app/src/main/java/com/theadditya/hanky/ui/screens/general/GeneralScreen.kt`**
  - Remove the `NOTIFICATION PERSONALITY` selector section, `Browse Copy` button, `showMessageListDialog`, and `personaIcon()`.
  - Keep functional notification settings only (enable/disable, interval chips, alert tone picker/test/reset, channel settings).
- **Modify `app/src/main/java/com/theadditya/hanky/service/NotificationCopyRegistry.kt`**
  - Retain all 4 personas (`SHARP_PRO`, `WITTY_COACH`, `DRILL_SERGEANT`, `CALM_MENTOR`) internally without user selection.
  - Persist rotation state (`lastPersonaOrdinal`, `lastTemplateIndex` per category) in `SharedPreferences` (`hanky_notif_rotation`) with in-memory fallback for unit tests so consecutive alerts never repeat the same persona or template even across process restarts.
  - Expand `NotificationCategory` with new types: `STREAK_AT_RISK`, `GOAL_80_REACHED`, `DAY_ROLLOVER_SUMMARY`, `BEDTIME_WIND_DOWN`, `TASK_COMPLETED` (alongside `INACTIVITY`, `ZERO_TASK_PLANNING`, `PENALTY`, `WAKE_UP`).
- **Modify `app/src/main/java/com/theadditya/hanky/data/repository/PreferencesManager.kt`**
  - Remove user-selectable persona reliance; add daily once-per-day guard dates for `GOAL_80_REACHED`, `STREAK_AT_RISK`, `BEDTIME_WIND_DOWN`, and `DAY_ROLLOVER_SUMMARY`.
- **New `NotificationEntity.kt` & `NotificationDao.kt`**
  - Room table `notifications` (`id`, `userId`, `category`, `title`, `body`, `relatedActivityId`, `createdAt`, `isRead`) with reactive Flow, unread count, mark-all-read, and clear-all queries.
- **New `NotificationDispatcher.kt` + Update Receivers/Services**
  - Centralize copy selection + Room persistence + notification posting across `InactivityReceiver`, `DailyPlanningReceiver`, `FocusForegroundService`, `WakeAlarmService`, `BedtimeAlarmReceiver`, and `MidnightStreakWorker`.

---

### Component 2: 12:00 AM Day-End Rollover, Incomplete History & Closing Day-2 Loopholes

- **Modify `app/src/main/java/com/theadditya/hanky/data/model/ActivityEntity.kt`**
  - Add `status: String = STATUS_PENDING` (`PENDING`, `COMPLETED`, `INCOMPLETE`) and `closedAt: Long? = null`.
  - Add `isExpiredForDate(todayDate: String)`.
- **Modify `app/src/main/java/com/theadditya/hanky/data/HankyDatabase.kt`**
  - Bump to `version = 5`, register `NotificationEntity`, and provide `MIGRATION_4_5`.
- **Modify `app/src/main/java/com/theadditya/hanky/data/dao/ActivityDao.kt`**
  - Add `markIncompleteForPastDates(todayDate, userId, closedAt)`, `markCompleted(id, expectedDate, closedAt)`, and `getHistoryActivities(todayDate, userId)`.
- **Modify `app/src/main/java/com/theadditya/hanky/data/repository/HankyRepository.kt`**
  - Add `Mutex`-guarded `finalizePastDaysIfNeeded()` to mark all `date < today` unfinished tasks as `INCOMPLETE`, compute missing `DailyRecordEntity` summaries/streak updates without double-counting, cancel stale yesterday notifications, and refresh widgets.
  - Harden `markCompleted(activityId)` to refuse completion if `activity.date != getTodayDateString()` or `status == INCOMPLETE`.
- **Modify `MidnightStreakWorker.kt`, `MainActivity.kt`, `BootReceiver.kt`**
  - Schedule exact/idle-aware `00:00:05` rollover alarm (`MidnightRolloverReceiver`) + `ACTION_DATE_CHANGED` handling + `onResume` catch-up; fix `MidnightStreakWorker` so post-midnight execution evaluates yesterday instead of today.
- **Modify `FocusForegroundService.kt` & `DedicatedFocusScreen.kt`**
  - Reject `startTracking` / `resumeTracking` for past-date or `INCOMPLETE` tasks.
  - Detect midnight date change inside `startTicker()` and immediately persist, stop tracking, and lock the task as `INCOMPLETE`.
  - Disable all active controls (`Start`, `Pause/Resume`, `Finish`, `Surrender`) in `DedicatedFocusScreen` when `activity.isExpiredForDate(today)` is true, displaying a read-only `Day ended · Incomplete` banner (closing the stale notification deep-link loophole).
- **Modify `app/src/main/java/com/theadditya/hanky/ui/screens/history/HistoryScreen.kt`**
  - Display both `COMPLETED` and `INCOMPLETE` tasks with `All | Completed | Incomplete` filters, updated summary metrics (`Done`, `Missed`, `Focused`, `Penalties`), and clear status chips.

---

### Component 3: Scroll-Driven Collapsible Progress Card on `TasksScreen`

- **Modify `HalfCircularGoalGauge.kt` & `ActivitiesScreen.kt`**
  - Add a `NestedScrollConnection` + `LazyListState` driven `collapseFraction: Float` (`0f` expanded ↔ `1f` compact) on `TasksScreen`.
  - When collapsed during scrolling, morph the ~240dp speedometer into a compact ~64dp horizontal summary card preserving **percentage (`%`)**, **remaining task time (`Xm left`)**, **tasks done (`X/Y`)**, **focus time (`Xm/Ym`)**, and the **80% goal** indicator.
  - Expand back smoothly when scrolled to the top.

---

### Component 4: Minimal, Small & Professional Box / Card Names Across the App

| Screen / File | Before | After |
| :--- | :--- | :--- |
| `HalfCircularGoalGauge.kt` | `Daily 80% Rule Progress` | `Progress Report` |
| `HalfCircularGoalGauge.kt` | `80% Needed` / `Streak Safe` | `80% Goal` / `On Track` |
| `HalfCircularGoalGauge.kt` | `THRESHOLD` / `TASKS DONE` / `FOCUS TIME` | `GOAL` / `TASKS` / `FOCUSED` + `LEFT` |
| `ActivitiesScreen.kt` | `Daily Commitments` | `Today` (or date label) |
| `AddTaskDialog.kt` | `New Daily Task` / `Data & Connectivity Policy` / `Distraction Punishment Intensity` | `New Task` / `Network` / `Penalty` |
| `HistoryScreen.kt` | `Task History` / `LOGGED SESSIONS` / `Deep Focus` | `History` / `SESSIONS` / `Focused` |
| `GeneralScreen.kt` | `Bedtime & Sleep Alarm` / `Notifications & Focus Nudges` | `Sleep & Alarm` / `Notifications` |
| `GeneralScreen.kt` | `BEDTIME (START)` / `WAKE UP (ALARM)` / `NOTIFICATION PERSONALITY` | `BEDTIME` / `WAKE UP` / *(Removed)* |
| `ProfileScreen.kt` | `Profile & Identity` / `Accountability Credentials & Focus Purpose` | `Profile` / `Account Details` |
| `ProfileScreen.kt` | `Focus & Improvement` / `Monthly Consistency` / `Total History` | `Focus Trend` / `Consistency` / `Logged Days` |
| `DedicatedFocusScreen.kt` | `Distraction Punishment` / `Surrender Focus Session?` | `Penalty` / `End Session?` |
| `SecurityAndPolicyComponents.kt` | `Terms & Accountability Policy` / `Settings & Preferences` | `Terms & Policy` / `Settings` |
| `HankyWidgetProvider.kt` | `Hanky • X Days Streak` / `X% (Streak Maintained!)` | `Hanky · Xd` / `X% · Goal met` |

---

## Verification Plan

- **Unit Tests (`./gradlew testDebugUnitTest`):** Cross-persona non-repeating rotation tests across all notification categories; midnight rollover and Day-2 completion guard tests.
- **Build (`./gradlew assembleDebug`):** Verify Room v5 KSP generation and clean APK compilation.
- **Manual:** Verify personality UI removal, diversified & saved notifications, 12 AM rollover to History + locked Day-2 deep-link behavior, scroll-shrinking header on `TasksScreen`, and updated minimal card titles across all tabs.
