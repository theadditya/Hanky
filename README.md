# Hanky

Hanky is an Android focus and accountability app. Plan tasks for the day, run timed focus sessions, track progress, and review your history. The app is built with Kotlin, Jetpack Compose, Room, DataStore, Android foreground services, alarms, and home-screen widgets.

> **Test release status:** This repository is configured as version `1.0` (`versionCode` 1). The `release` build type currently signs with Android's shared debug key. Do not describe or distribute that build as a production-ready Play Store release. Before using Google Play, configure a private upload/release key, enable Play App Signing, and keep the key and passwords out of the repository. For a small GitHub test, use a clearly labelled debug APK or configure a proper private test signing key first.

## Features

- Plan daily tasks and track elapsed time, penalties, completed tasks, and unfinished tasks.
- Run focus sessions with a persistent foreground timer. Configure distraction apps and a per-infraction penalty.
- Set tasks to strict offline mode; Hanky pauses those sessions when Android reports an internet-capable network connection.
- View daily progress and streaks, session history, focus trends, a consistency calendar, and achievement badges.
- Use inactivity, planning, bedtime, and wake-up reminders, with custom alarm sounds.
- Add compact or full-size home-screen widgets for task and streak information.
- Create multiple on-device profiles, and adjust themes, text size, and display size.

## Privacy and Android permissions

Hanky has no `INTERNET` permission in its app manifest and does not include a cloud account service. Its app data is stored locally with Room and DataStore. Android device backup settings can affect how app data is backed up, so “local-only” does not mean the app encrypts its database or prevents operating-system backup.

The manifest requests capabilities used by app features. Android may ask for some of these at runtime or require you to enable them in Settings:

- **Usage access** (`PACKAGE_USAGE_STATS`) and **installed-app visibility** (`QUERY_ALL_PACKAGES`) support selecting and detecting distraction apps. Grant usage access only if you want distraction monitoring. Google Play restricts broad app visibility; the developer must verify eligibility, justify this access in Play Console, and use a narrower visibility declaration if possible.
- **Phone state** (`READ_PHONE_STATE`) lets an active focus timer pause for calls. It is not used to read contacts or call history.
- **Notifications** and **vibration** support reminders, alarms, and the focus timer.
- **Exact alarms**, **boot completed**, **wake locks**, and **foreground services** support scheduled reminders, alarms, and reliable active-session timing. Android version and battery settings can affect delivery.
- **Network state** is used to detect whether a strict offline task has an active internet-capable connection. The app does not request network access to send data.

Local profiles are app-level convenience/accountability profiles, not separate Android users or strong security boundaries. Passwords are stored as SHA-256 hashes with a fixed salt in the current implementation; this is not a modern password-storage scheme and the app database is not encrypted by the app. Do not reuse a sensitive password or store sensitive information in Hanky. This should be improved before making strong security claims or distributing a production build.

## Project layout

- `app/src/main/java/com/theadditya/hanky/` — app code:
  - `data/` — Room database, entities, DAOs, repository, preferences, and password utilities.
  - `domain/badges/` — badge catalog and evaluation rules.
  - `service/` — focus foreground service, alarms, reminders, rollover, and notifications.
  - `ui/` — Compose screens, reusable components, navigation, and theme system.
  - `util/` — permission, active-hours, and alarm-tone helpers.
  - `widget/` — widget providers, rendering, and widget state models.
- `app/src/main/res/` — Android layouts, icons, themes, strings, and widget metadata.
- `app/src/test/` — local unit tests for data rollover, badges, notifications, themes, tone storage, and widgets.
- `docs/plans/` — implementation notes and engineering plans; plans may describe proposed work and are not a guarantee that every item is present in the app.
- `Hanky Logo/` — source logo artwork.
- `Payment/` — a payment QR image; it is not part of the Android app source.
- `gradle/`, `gradlew`, and `gradlew.bat` — Gradle wrapper files.
- `Hanky.apk`, `Hanky-debug.apk`, and `app/build/` — APK/build artifacts currently present in the checkout. Treat these as local artifacts, not as verified release downloads; build a fresh artifact from the intended commit before publishing.

## Build locally

Requirements: Android Studio or a compatible Android SDK installation, JDK 17, and an internet connection for Gradle to resolve dependencies. The project uses Gradle 8.13, Android Gradle Plugin 8.13.2, Kotlin 2.0.21, compile/target SDK 35, and minimum SDK 26 (Android 8.0).

Build a development APK:

```bash
./gradlew assembleDebug
```

The APK is written to `app/build/outputs/apk/debug/app-debug.apk`. The debug build uses the standard Android debug key and is intended for development or a clearly labelled test release only.

Build a Play upload bundle only after configuring private release signing in `app/build.gradle.kts` (or a separate, untracked Gradle properties file):

```bash
./gradlew bundleRelease
```

The bundle is written to `app/build/outputs/bundle/release/app-release.aab`. Confirm that the release variant uses your private upload key before uploading. Never commit keystore files, passwords, or signing credentials. Increase `versionCode` for every Play upload; set `versionName` to the human-readable release version.

The repository contains local unit tests under `app/src/test/`; run them with `./gradlew testDebugUnitTest` when you want to check the current code.

## Publish a GitHub test release

1. Choose and test the exact commit you intend to share. Update `versionName` and increment `versionCode` in `app/build.gradle.kts` before building.
2. Build the APK from that commit. For a limited developer test, `assembleDebug` produces a debug-signed APK. Label it as a test/debug build in both its filename and release notes. For external testers, use a dedicated private test key rather than the shared Android debug key when practical.
3. Give the APK a clear name, such as `Hanky-1.0.1-test.apk`, calculate its SHA-256 checksum with `sha256sum Hanky-1.0.1-test.apk`, and include that value in the release notes. Recalculate it after copying or renaming the APK.
4. On GitHub, open the repository's **Releases** page and choose **Draft a new release**. Create a tag such as `v1.0.1-test` at the intended commit, add a clear title and test-only notes, upload the APK under **Attach binaries**, and mark **This is a pre-release**. Publish the release when the notes and asset are correct.
5. Include the supported Android version (API 26+), known limitations, checksum, and a note that this is a test build. Do not attach signing keys, source credentials, or unrelated APKs.

GitHub's generated **Source code** archives contain the project source; testers who want to install the app should download the APK asset from **Assets** on the release page.

## Download and install the GitHub APK (testers)

1. Open the project's official GitHub repository, select **Releases**, and choose the intended pre-release.
2. Under **Assets**, download the specifically named Hanky `.apk` file. Do not download **Source code (zip)** or an APK from a mirror or an unofficial message.
3. Compare the downloaded file's SHA-256 value with the checksum in the release notes. If it differs, delete the APK and contact the release owner.
4. Keep Google Play Protect enabled. If Android blocks installation, allow the browser or file manager to install this one app from that source in Android Settings, install the APK, then turn that source permission off again. The exact menu name differs by Android version and device maker.
5. Review the requested permissions and Play Protect's warning, if any. Cancel installation if the publisher, version, checksum, permissions, or warning does not match the release notes.

Installing a sideloaded test build may require uninstalling a differently signed copy first. Uninstalling can erase Hanky's local data; back up anything important before switching builds. An APK from GitHub is not distributed or reviewed as a Google Play Store listing.

## Android security checks for a downloaded APK

- Download only from the official repository's GitHub Release asset and verify the published SHA-256 checksum.
- Leave **Google Play Protect** on. To manually check: open **Google Play Store → profile icon → Play Protect → Scan**. In Play Protect settings, confirm **Scan apps with Play Protect** is enabled. Play Protect can scan apps installed from outside Play Store; a clean scan is useful but does not prove an app is safe.
- Grant only the permissions needed for features you choose to use. Usage access, app visibility, phone state, notifications, exact alarms, and foreground operation have meaningful privacy or battery implications.
- Treat a test APK as unfinished software. Do not use it for sensitive data, and do not disable Play Protect to install it. If a scan or Android warning identifies a threat, do not proceed; report it to the project maintainer.

## Google Play testing and scan/review procedure (publisher)

Google Play Console's automated **Pre-launch report** and device-side **Google Play Protect** are different checks. The pre-launch report explores an uploaded app on test devices and highlights stability, compatibility, performance, and accessibility issues; it is not a guarantee of security or Play policy approval.

1. Before uploading, configure a private upload key and enroll in Play App Signing. Keep the signing key and credentials private and backed up securely. Build an Android App Bundle (`.aab`) using `bundleRelease`; Google Play testing tracks normally use app bundles.
2. In Play Console, finish the app setup and policy declarations. Explain the purpose of each permission, complete the Data safety and app content sections truthfully, and verify the app's privacy policy and store listing. In particular, review `QUERY_ALL_PACKAGES`, Usage Access, and special-use foreground services against current Play policies; a declared permission may still require an approved use case or removal.
3. Create an **Internal testing** release in **Test and release → Testing → Internal testing**, upload the signed AAB, add trusted testers, and roll it out. Fix issues and increment `versionCode` before uploading a replacement.
4. Check **Test and release → Testing → Pre-launch report → Overview/Details** after upload. Review Stability, Performance, Accessibility, screenshots, device coverage, and any warnings/errors. Supply a dedicated non-sensitive test account only if automated testing needs one. Fix significant findings, upload a new version, and review the new report.
5. Once ready, use a closed or open testing track as appropriate, complete Google Play's review and any account-specific testing requirements, and only then consider production rollout. Review Play Console policy status and app signing details before release.
6. After publishing, install the Play-distributed build on a test device and confirm the listing, permissions, update path, and Play Protect status. Respond to policy or security alerts before widening rollout.

For newer personal Play developer accounts, Google currently requires a qualifying closed test before production access; requirements can change, so check the current Play Console guidance for the account. Google's automated checks and human review should be treated as release gates, not as certification that code is vulnerability-free.

## Release and safety references

- [Create and manage GitHub Releases](https://docs.github.com/en/repositories/releasing-projects-on-github/managing-releases-in-a-repository)
- [Google Play Protect and scanning apps](https://support.google.com/android/answer/2812853)
- [Google Play Console pre-launch reports](https://support.google.com/googleplay/android-developer/answer/9842757)
- [Prepare and roll out a Google Play release](https://support.google.com/googleplay/android-developer/answer/9859348)
- [Testing requirements for newer personal Play developer accounts](https://support.google.com/googleplay/android-developer/answer/14151465)
