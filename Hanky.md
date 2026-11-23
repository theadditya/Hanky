# Hanky - Product Specification & Mechanics

## Core Philosophy
Hanky is a zero-excuses, ruthless focus and productivity accountability application. It eliminates procrastination by removing escape routes: daily commitments cannot be canceled, sessions cannot be marked complete early, and digital distractions are met with severe time penalties.

---

## System Mechanics

### 1. Daily Commitment & Task Customization
* **Daily Target Duration**: The user specifies target duration for each planned task of the day.
* **No Way Out (Lock-in)**: Once a task is added for the day, **it cannot be removed or deleted**. The user is locked into their commitment until the work is accomplished.
* **Add Task Access**: On the primary *Tasks* screen, a dedicated "Add Task" button is positioned at the bottom-left (above the navigation bar).
* **Task Customization Parameters (at creation)**:
  * **Title & Duration Presets**: Quick-select chips (15m, 25m, 45m, 60m, 90m, 120m) or custom minute input.
  * **Category Tagging**: Categorize tasks into distinct domains (*Work*, *Study*, *Coding*, *Reading*, *Fitness*, *Creative*, *Personal*) for clear identification and tracking.
  * **Data & Connectivity Policy**:
    * **Strict Offline Mode (Hard Gate)**: Designed for deep work tasks that require zero digital noise (reading, writing, studying, offline problem-solving). Requires Mobile Data and Wi-Fi to be completely disabled before the session can begin.
    * **Online Allowed (Flexible)**: Designed for tasks that necessitate internet access (online lectures, documentation research, remote meetings, code repo sync). Can be started immediately without disabling connectivity.
  * **Distraction Punishment Intensity**: Choose per-task penalty severity when designated distraction apps are accessed:
    * `+15 min` (Standard Focus)
    * `+30 min` (Ruthless Discipline - Default)
    * `+45 min` (Hardcore Lockdown)

---

### 2. Status Bar & Persistent Accountability Notification
* **Un-dismissible Notification**: The app maintains a sticky, ongoing notification in the Android status bar that cannot be swiped away.
* **Active Day Countdown**: The notification constantly displays how much waking/active time remains in the day:
  $$\text{Remaining Active Hours} = 24\text{h} - \text{Set Sleep Hours} - \text{Elapsed Waking Time Today}$$
* **Live Task Timer**: When a task session is running, the notification switches dynamically to show real-time elapsed and remaining task countdown.
* **Hourly Inactivity Chime & Custom Alarm Tone**: If the user is inactive during their waking hours (not running any goal task) for 60 minutes, Hanky pushes a high-priority, attention-grabbing alarm notification with a **loud alarm ringtone** (`AudioAttributes.USAGE_ALARM`) and a **strong multi-pulse vibration pattern** (`[0, 800, 400, 800, 400, 1200] ms`) to break inertia and force the user back into deep work. Automatically sleeps during configured bedtime hours.
  * **Custom Alarm Tones**: Users can select built-in system ringtones/alarms via `RingtoneManager.ACTION_RINGTONE_PICKER` or pick any custom audio file (MP3/WAV/AAC) from device storage.
  * **Live Preview**: Includes real-time "Test/Stop" preview controls and a 1-tap "Reset to Default" restore option in General Settings.

---

### 3. Dedicated Task Focus Session & Strict Offline Gate
* **Dedicated Screen**: Selecting a task from the *Tasks* screen opens a dedicated, distraction-free focus workspace.
* **Navigation Lockout**: While on this dedicated screen, the bottom navigation bar is hidden to prevent wandering.
* **Strict Offline Gating**:
  * If the task was configured with **Strict Offline Mode**, Hanky monitors real-time connectivity via `ConnectivityManager.NetworkCallback`.
  * If Mobile Data or Wi-Fi is active, the **Start** button is locked and replaced with an alert badge: *"Turn Off Internet to Start (Strict Offline Task)"*.
  * Hanky provides a 1-tap shortcut button to system *Network & Internet Settings*. Once the user turns off data and Wi-Fi, the Start button immediately unlocks in real-time.
* **Live Monotonic Countdown**: The screen displays a live, ticking countdown timer calculated down to the second, backed by an Android Foreground Service using hardware monotonic time (`SystemClock.elapsedRealtime()`).
* **Control States**:
  * **Start**: Begins the focus session and transitions to the live running state.
  * **Pause**: Temporarily halts the timer.
  * **Finish (Locked)**: The "Finish" button is **disabled and unusable** until 100% of the task's required duration (including any accrued distraction penalties) has been fulfilled. Once reached, the user can tap finish, marking the task complete and logging it to *History*.

---

### 4. Distraction App Punishment Engine
* **Distraction App Selection**: In the *General* settings screen, the user chooses which installed apps count as "Distraction Apps" (e.g., Instagram, YouTube, Twitter/X, Reddit, TikTok, games). Includes instant search, system/launcher app discovery, and custom package addition.
* **Real-Time Rolling Usage Detection**:
  * Hanky inspects foreground app events across a rolling 60-second window.
  * If the user switches out of Hanky and opens any designated Distraction App during an active focus session:
    1. Hanky immediately **pauses the task session**.
    2. Hanky automatically tacks on the task's configured penalty (e.g., **+15m**, **+30m**, or **+45m**) to the remaining duration.
    3. Hanky fires a high-priority heads-up warning notification: *"Distraction App Detected! You opened [App] during '[Task]'. Task paused and [X] minutes added."*
    4. The user must now focus for an additional [X] minutes to unlock the "Finish" button.
* **Penalty Infraction Log**: Every distraction violation is permanently recorded in the database with timestamp, app name, and penalty duration.

---

### 5. Smart Interruption Handling (Phone Calls)
* **Auto-Pause on Calls**: If an incoming or outgoing phone call occurs during a focus session (monitored via `TelephonyCallback` and `PhoneCallReceiver` with `READ_PHONE_STATE`), Hanky automatically pauses the session.
* **Legitimate Call Protection**: Legitimate phone calls do not trigger distraction penalties or burn task time.
* **Manual Resume**: Once the call ends (attended or missed), the task remains paused until the user explicitly taps "Resume".

---

### 6. Ruthless Streak Engine & 80% Rule
* **Streak Counter**: Displayed prominently in the top-left corner of the *Tasks* screen with a fire streak icon showing continuous days maintained.
* **The 80% Completion Threshold**:
  * At midnight, Hanky calculates total completed time vs. total target time across all tasks committed for the day:
    $$\text{Completion Rate} = \frac{\sum \text{Completed Time}}{\sum \text{Target Time}}$$
  * **Maintained**: If the user completed $\ge 80\%$ of their total planned daily goal hours.
  * **Broken**:
    * If total completion is $< 80\%$, the streak resets to **0**.
    * If the user **did not add any task** for the day, the streak resets to **0** (no lazy off-days without accountability).

---

### 7. App Screens & Navigation Structure
The app features both **WhatsApp-style finger sliding gesture navigation (`HorizontalPager`)** and a bottom navigation bar across 4 primary destinations (hidden during an active focus session):
* **Fluid Finger Sliding (Swipe Gestures)**: Users can swipe left and right anywhere on the screen to glide between *Tasks*, *History*, *General*, and *Profile*, while the bottom navigation bar smoothly stays in synchronized lockstep.
* **Synchronized Bottom Tap Navigation**: Tapping any destination icon smoothly slides the pager to that screen with physical spring easing.
1. **Tasks (Main)**:
   - Top-left streak badge and counter.
   - List of all committed tasks for today with real-time progress indicators, category badges, and connectivity policy chips.
   - Bottom-left "Add Task" button (commitments are immutable once added).
2. **History (Task History)**:
   - Day-by-day log of all completed tasks, target vs elapsed time, category tags, data policies, and penalty records.
3. **General**:
   - Distraction App selector (searchable list of installed launcher apps with toggle switches and custom package dialog).
   - Sleep schedule setup (Daily sleep hours slider) used to calculate remaining waking hours.
   - System permission status checks (Usage Stats access and Phone State permission).
4. **Profile**:
   - Profile management: Customizable profile picture (support for local device photo picker with persistable URIs and 6 ruthless focus avatar presets), unique username, pronouns, age, purpose bio, primary focus domain, and accountability partner/emergency contact.
   - Secure Authentication & Session: Unique email, unique username, salted cryptographic password hashing, and seamless sign-out session controls.
   - **Focus & Improvement Graph**: Visual bar chart and trajectory analytics tracking daily focus hours over 7-day and 14-day windows, including Total Focus time, Daily Average, percentage improvement trend (+X%), peak focus day highlight, and live real-time synchronization with today's sessions.
   - **Monthly Consistency Calendar**: A clean 1-month calendar grid displaying exact date numbers on each day tile, month navigation controls (previous/next/current), monthly progress summary (Goal days achieved and success rate %), color-coded status tiles (Goal Met $\ge 80\%$, Missed $< 80\%$, No tasks/rest), and a distinctive highlight on today's active date.

---

### 8. Home Screen Widget
* **Android Home Screen AppWidget (`HankyWidgetProvider`)**:
  * **Branding & Streak Header**: Real-time continuous streak counter (`🔥 X Days`) and remaining active waking hours countdown.
  * **Current Task Focus Card**: Displays live running task title, remaining time countdown (`FOCUSING: 34m 12s remaining`), paused state indicators, or pending upcoming tasks.
  * **Daily 80% Streak Progress Bar**: Live horizontal visual progress bar showing today's completed focus hours vs target, with dynamic streak protection status (`80% Streak Maintained!` in green or `X% completed (80% goal)` in orange).
  * **1-Tap Quick Action**: Direct interactive launch button (`Start`, `Resume`, `View`, or `Add`) that transitions straight into the focus session or task list. Automatic synchronization when tasks update or timer ticks.

---

### 9. User Authentication, Security Rules & Settings Management
* **Persistent Authentication Architecture**:
  * Root session gating via Android DataStore preferences (`isLoggedIn: Flow<Boolean>`, `currentUserId: Flow<Long>`).
  * Authentication Screen (`AuthScreen`) with dual-tab interface ("Log In" and "Create Account") and high-contrast dark aesthetic.
  * Includes a "⚡ Quick Start as Focus Master" button for immediate offline evaluation and rapid onboarding.
* **Credential Uniqueness & Strong Password Rules**:
  * **Dual Unique Keys**: Both `email` and `username` have strict `UNIQUE` SQLite indices in Room database table `users`.
  * **Strong Password Rule Enforcement**:
    * Minimum length of 8 characters.
    * At least 1 uppercase letter (`A-Z`).
    * At least 1 lowercase letter (`a-z`).
    * At least 1 numerical digit (`0-9`).
    * At least 1 special character (`!@#$%^&*()_+-=[]{}|;:,.<>?`).
    * Real-time dynamic `PasswordStrengthIndicator` with a 5-segment visual strength bar ("Very Weak" to "Ruthlessly Strong") and a live interactive 5-point checklist.
  * **Cryptographic Salting & Hashing (`SecurityUtils`)**: Passwords are never stored in plain text. Handled using SHA-256 with an 8-byte cryptographic salt (`[salt]:[sha256Hash]`), verified using constant-time character comparisons against timing attacks.
  * **Dual-Identifier Login**: Users can authenticate using either their unique email OR their unique username.
* **Terms of Service & Ruthless Accountability Policy (`TermsAndPolicyDialog`)**:
  * Mandatory agreement checkbox during account registration: users must accept the terms before creating an account.
  * Directly accessible via link on the Log In tab and inside the Settings menu.
  * Outlines Hanky's binding zero-excuses contract, anti-distraction sanctions, the 80% midnight streak threshold, strict offline policy, and local SQLite data privacy guarantees.
* **Forgot Password & Account Recovery (`ForgotPasswordDialog`)**:
  * Accessible on the Log In screen via the "Forgot Password?" action button.
  * Two-factor identity confirmation: requires registered account identifier (email/username) verified against the registered Accountability Partner Email (or exact registered account credentials if no partner was set).
  * Enforces the strong password rules when specifying the new password and updates the salted hash in the local database.
* **Settings & Preferences Hub (`AccountSettingsDialog`)**:
  * Positioned in the Profile screen header right in place of the previous raw sign out button (with a secondary link on the Accountability card).
  * **Account & Security**:
    * Change Password dialog (`ChangePasswordDialog`) with current password verification and strong password rule validator.
    * Emergency recovery partner credential display.
  * **Legal & Policies**:
    * Full access to Terms of Service & Accountability Policy.
    * Transparency card detailing local SQLite storage and zero third-party telemetry.
  * **App Experience & Discipline**:
    * Instant test button for the loud hourly inactivity wake-up chime (`USAGE_ALARM`).
    * Temporary cache cleaner to safely reclaim storage.
  * **Session Management (Danger Zone)**:
    * Centralized Log Out / Sign Out button with a confirmation dialog explaining that all user tasks, streak records, and profile details are safely preserved on-device.

---

### 10. Eye-Friendly Neo-Brutalism Design System & Official Branding

#### 10.1. Official Logo Integration & App Icon
* **Official Android App Launcher Icon**:
  * Generated adaptive icon (`mipmap-anydpi-v26/ic_launcher.xml` and `ic_launcher_round.xml`) sourced from the refined small logo (`Hanky-Logo.png` instead of the large variant) with balanced proportions (~45% canvas width), crisp pure white ceramic background (`#FFFFFF`), subtle ambient contact shadow, and Android 13+ Material You monochrome silhouette support (`ic_launcher_monochrome.png`). Eliminates dark circular cutout artifacts and crowded margins in smartphone app menus.
  * Generated legacy launcher icons for all density buckets (`mipmap-mdpi` through `mipmap-xxxhdpi`).
  * Wired to `AndroidManifest.xml` (`@mipmap/ic_launcher` and `@mipmap/ic_launcher_round`).
* **Startup / Launch Screen (`SplashScreen.kt`)**:
  * Features centered 3D Hanky Logo with dynamic theme-reactive breathing ambient glow ring.
  * Bottom typography: "HANKY" with "FOCUS & ACCOUNTABILITY" in modern, clean, standard typography that looks prestigious on any device.
  * Transitions smoothly with animated crossfade (`AnimatedContent`).
* **Universal Tasks Header**:
  * Removed hardcoded purple logo drawables from the Tasks top bar to maintain visual harmony across every color theme.
  * Replaced with modern clean typography and a theme-reactive animated streak flame pill badge.

#### 10.2. Neo-Brutalism (Neobrutalism) Aesthetic Philosophy
* **Solid Crisp Outlines (`NeoBorder`)**: Every card, progress container, status banner, dialog, and interactive chip is framed by an intentional 1.5dp–2dp high-contrast border (`#1A1824` in Light mode, punchy `#7665A2` in Dark mode).
* **High-Contrast Solid Block Drop Shadows (`neoBrutalShadow`)**: Replaced blurry material Gaussian drop shadows with authentic, unblurred 3dp–4dp offset solid block shadows. In Dark Mode, shadows use palette-harmonized high-contrast solid tones (`#4C3B72` for Hanky Orchid, `#223E6E` for Cyber Indigo, etc.) with optional crisp perimeter definition so the physical 3D cutout box effect pops prominently against the dark canvas without disappearing into blackness.
* **Chunky Squircle Geometry**: Consistent `18.dp` to `20.dp` corner rounding for a friendly yet structured feel.
* **Inset Text Fields & Dedicated Viewport Containers (`neoBrutalBox`)**: Inset containers (`NeoInset`) provide high-contrast depth. Dedicated scrollable viewport boxes (such as the 300dp Blocked Apps Box on the General Screen) contain extensive lists cleanly without dominating vertical screen space.

#### 10.3. Color Theory Overhaul: Champagne Rose Gold Success Tone
* **Harmonious Palette Integration**:
  * Replaced Solar Amber in `HANKY_ORCHID` with **Champagne Rose Gold (`#E8A99B` in Dark, `#B85D4B` in Light)**.
  * Rose Gold naturally unites the warm achievement aura with the purple/magenta/rose hues of the Hanky branding without harsh amber/orange caution vibes or clashing neon greens.
* **Smooth Animated Transitions**:
  * Theme mode (Light/Dark) and color palette switches animate smoothly via `animatedNeoColors` with `animateColorAsState(tween(350))`.

#### 10.4. Light & Dark Mode Engine
* **Default Theme**: Configured to **☀️ Light Mode as Default** upon first app installation, delivering an immediate welcoming, clean, paper-cut aesthetic.
* **Light Mode ("Warm Ecru Paper & Ceramic")**:
  * Inspired directly by `/home/theadditya/Hanky UI/hanky_light-Theme_UI_idea.png`.
  * **Background (`#F5F0E8`)**: Warm natural stone/paper ecru instead of sterile `#FFFFFF`, drastically reducing eye glare during daytime study sessions.
  * **Cards (`#FFFFFF`)**: Pure white cards framed by bold `#1A1824` outlines and solid `#1A1824` block drop shadows.
  * **Typography**: Deep slate `#1A1824` primary text with `#5F5B6E` secondary text for optimal contrast ratio (WCAG AAA compliant).
* **Dark Mode ("Comfortable Midnight Slate & High-Contrast Neo-Brutalism")**:
  * **Background (`#13111E`)**: Eye-friendly Midnight Obsidian / Slate canvas that provides natural visual breathing room and eliminates black-on-black shadow invisibility.
  * **Cards (`#221E36`)**: Distinct elevated dark slate containers with visible graphic separation from the background.
  * **Outlines (`#7665A2`)**: Punchy, crisp 1.5dp–2dp high-contrast lavender-orchid outlines that sharply define every Neo-Brutalist card shape.
  * **Drop Shadows (`shadowDark`)**: Solid unblurred high-contrast theme-harmonized block drop shadows (`#4C3B72` for Hanky Orchid, `#223E6E` for Cyber Indigo, etc.) with 3dp offset for unmistakable physical 3D elevation.
  * **Typography**: Glare-free cloud pearl white `#F9F8FD` and muted lavender slate `#B4ACCE`.
* **System Default Option**: Seamlessly synchronizes with the user's Android OS night mode toggle.

#### 10.5. Multi-Palette Theming (5 Curated Themes)
All color tokens in `Color.kt` delegate dynamically via Jetpack Compose `@Composable get()` to `LocalHankyColors.current`, enabling instant real-time theme swapping without restarting the app:
1. **Hanky Orchid (Official Brand)**:
   * Royal Amethyst Violet (`#8E75E8`), Velvety Orchid Magenta (`#C757B8`), Calming Rose Fuchsia (`#DB6EA8`), Champagne Rose Gold (`#E8A99B` success), Violet Block Shadow (`#4C3B72` dark).
2. **Cyber Indigo (High-Focus & Tech)**:
   * Electric Indigo (`#6366F1`), Cyan Neon (`#06B6D4`), Deep Marine (`#3B82F6`), Vivid Cyan (`#06B6D4` success), Indigo Block Shadow (`#223E6E` dark).
3. **Solar Amber (Fire, Warmth & Determination)**:
   * Terracotta Rust (`#F97316`), Radiant Gold (`#F59E0B`), Deep Amber (`#D97706`), Warm Gold (`#FBBF24` success), Ember Block Shadow (`#5A3314` dark).
4. **Monochrome (Minimalist Raw Brutalism)**:
   * Charcoal Slate (`#18181B`), Crisp Platinum (`#E4E4E7`), Graphite (`#71717A`), Crisp Platinum (`#E4E4E7` success), Platinum Block Shadow (`#454556` dark).
5. **Emerald Sage (Calm Organic Nature)**:
   * Forest Sage (`#10B981`), Mint Eucalyptus (`#34D399`), Deep Teal (`#059669`), Mint Leaf (`#34D399` success), Pine Block Shadow (`#1B473A` dark).
6. **Crimson Ember (Vibrant Intensity & Drive)**:
   * Bold Crimson (`#DC2626`), Soft Coral Rose (`#F87171`), Deep Warm Ember (`#EA580C`), Coral Rose (`#FB7185`), Deep Crimson Block Shadow (`#5A1C24` dark).

#### 10.6. Font Size Customization Engine
* **Dynamic Global Typography Scaling**:
  * Injected at the root `HankyTheme` level via `CompositionLocalProvider(LocalDensity provides customDensity)` where `customDensity = Density(density = currentDensity.density, fontScale = currentDensity.fontScale * fontMultiplier)`.
  * Seamlessly scales every single `.sp` typography token across every screen, dialog, card, badge, and button without layout clipping or hardcoded text overrides.
* **Three Curated Accessibility Levels**:
  * **A- Small (0.88x)**: Compact density for high information density and smaller smartphone displays.
  * **A Default (1.00x)**: Standard balanced Neo-Brutalist proportions.
  * **A+ Large (1.15x)**: High-legibility mode for effortless glanceability and accessibility.
* **Persistent Preference**: Saved in Jetpack DataStore (`KEY_FONT_SCALE`) and reacts instantly upon selection.

#### 10.7. Universal Theme & Appearance Selector Component
* Built into both the **General Screen** and the **Profile Screen Account Settings Dialog** (`ThemeAndPaletteSelectorCard`).
* Features:
  * 3-way mode switch (**Light**, **Dark**, **System**) driven by theme-adaptive vector icons (`Icons.Default.LightMode`, `Icons.Default.DarkMode`, `Icons.Default.SettingsSuggest`) with Light set as default.
  * 3-way font scale selector (**A- Small**, **A Default**, **A+ Large**).
  * **Space-Saving 2-in-One-Row Palette Grid**: Renders the 6 accent color palettes in a balanced 2-column grid (`ColorThemePalette.entries.chunked(2)`), halving vertical card consumption.
  * **Zero Emojis Everywhere**: Strict replacement of emoji glyphs with theme-reactive Material Icons across the whole app (theme selectors, Quick Start button, and widget streak indicators).
  * **Small Avatar Logo**: `UserAvatarView` leverages the dedicated balanced logo (`ic_hanky_logo_small.png`), rendering at a small, proportional scale inside the profile avatar ring.
* Persisted immediately to Jetpack DataStore (`KEY_THEME_MODE`, `KEY_FONT_SCALE`, `KEY_COLOR_THEME`) and emitted via Kotlin `StateFlow`.

#### 10.8. Targeted Dynamic Box Animations (Non-Cluttered "Living UI" Vibe)
To maintain visual elegance without chaotic motion, animations are applied selectively to key hero and interactive components:
* **Ambient 3D Breathing Float (Hero Cards)**:
  * **Daily 80% Goal Card (Activities Screen)**: Uses `rememberInfiniteTransition` with a calming 2.4-second sinusoidal wave (`FastOutSlowInEasing`), dynamically pulsing the solid shadow between `2.5.dp` and `4.5.dp`.
  * **History Summary Hero Card (History Screen)**: Displays Sessions count, Deep Focus time, and Penalties with the ambient breathing shadow float.
  * **Profile Identity Hero Card (Profile Screen)**: Centers the user identity and avatar with the 3D breathing shadow float.
* **Tactile Mechanical Press-Down Springs (`TaskItemCard` & `CompletedTaskItemCard`)**:
  * Interactive task cards in both Activities and History track `isPressed` via `MutableInteractionSource`.
  * When touched, the card physically depresses 2dp down-right while the shadow compresses from 3dp to 1dp. Upon release, it springs back with a snappy physical bounce (`Spring.StiffnessMediumLow`).
* **Complete Neo-Brutalist Cards in History & Profile**:
  * Every card (Accountability, Streak, History stats, Focus Improvement Chart, and Monthly Consistency Calendar) is framed with `BorderStroke(1.5.dp, NeoBorder)` and `.neoBrutalShadow(shadowColor = NeoShadow, offsetX = 3.dp, offsetY = 3.dp)`.
* **Subtle Star Pulse (Total History Card)**:
  * The standard native Material star icon (`Icons.Default.Star`) on the Total History card gently breathes with an organic scale pulse (`0.90x` to `1.15x` via `FastOutSlowInEasing`, 1600ms reverse loop) to celebrate cumulative execution without adding distracting foreign shapes or extra icons.
* **Animated Selection Pills**:
  * Segmented controls in the Appearance Card and 7D/14D range chips in the Profile screen smoothly morph active selection states using `animateColorAsState(tween(200-220))`.

---

## Complementary Ideas & Advanced Task Customizations

1. **Category Whitelist for Online Tasks**:
   * For tasks marked "Online Allowed", allow specifying a per-task whitelist of allowed research apps (e.g. Chrome, GitHub, Slack) while keeping social apps strictly barred.
2. **Pomodoro Sub-Interval Splits**:
   * Option during task creation to divide a 60m or 90m task into Pomodoro cycles (e.g. 25m work + 5m forced breather), where the finish button still unlocks only after the full session duration is served.
3. **15-Second Grace Return Banner (Anti-Accident Buffer)**:
   * When a distraction app is opened, trigger a 15-second vibration/urgent heads-up countdown: *"Distraction detected! Return to Hanky in 15s or penalty will be added!"* Prevents accidental notification taps from unfairly penalizing the user if they immediately bounce back.
4. **Anti-Cheat Monotonic Clock**:
   * Timers rely strictly on hardware boot time (`SystemClock.elapsedRealtime()`) rather than system wall clock (`System.currentTimeMillis()`) to prevent users from bypassing timers by changing phone time.
5. **Emergency "Surrender" with Severe Streak Penalty**:
   * If a genuine real-world emergency prevents finishing a session, allow a hidden/double-confirmation "Give Up" action that terminates the session early, but instantly **forfeits the day's streak** and marks the day as failed.
6. **Bedtime Curfew Warning**:
   * If the user still has remaining uncompleted task hours as their set sleep hour approaches, Hanky sends critical warning chimes urging them to finish before midnight streak evaluation.
7. **Streak Milestone Badges**:
   * Unlock visual badges on the Profile screen for 7, 30, 60, 100, and 365-day streaks.

---

## Future Roadmap (Planned for Next Versions)

### 1. Cloud Authentication & Cross-Device Sync
* **Multi-Device Profile Access**: Transition from purely local SQLite storage to a hybrid local-first cloud architecture (e.g. Firebase Auth + Cloud Firestore or Supabase).
* **Cross-Phone Login**: Allows users to log into their profile from any phone, seamlessly restoring their current streak, daily commitment goals, and historical records.
* **Offline-First Synchronization**: Continues to operate with full zero-excuses offline enforcement, syncing local Room records whenever internet access is detected.

### 2. Ruthless Social Accountability & Peer Pressure
* **Automated Accountability Partner Alerts**: Instant remote push notifications / email reports sent to the registered accountability partner when a user incurs distraction penalties (+15m, +30m, +45m) or misses their 80% midnight streak goal.
* **Silent Co-Working Focus Rooms**: Virtual focus rooms where participants study or code together in strict silence without distracting chat feeds; an audible alert triggers if any participant exits the room early.
* **1v1 Focus Duels**: Compete on daily focus commitments where the loser suffers public forfeits or streak resets.
* **Squad & University Leaderboards**: Real-time rankings ranked by total deep work hours and uninterrupted streaks.
