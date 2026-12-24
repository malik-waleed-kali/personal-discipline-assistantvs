# Personal Discipline Assistant

Native Android app foundation using Kotlin, Jetpack Compose, Room, DataStore, and Material 3. App data stays on-device; the manifest disables Android cloud backup.

## Implemented

- Five-tab navigation: Today, Prayers, Gym, Insights, Calendar.
- Offline Room storage with first-launch seeding of the exact 26 supplied routine tasks.
- Daily task occurrences use a unique task/date key and retain task-detail snapshots for historical display.
- Task status actions, due/upcoming/overdue display rules, missed-task cutoff handling, undo for status changes, recurring weekday selection, task editing, and preserving past occurrences when a task is disabled.
- Daily prayer status synchronized transactionally with its routine occurrence. Prayer times remain unset until manually configured.
- Theme preference (system/light/dark), local profile name, daily reflections, and date navigation.
- Seven-day training-cycle outline. The source prompt does not contain its referenced exercise, set, repetition, rest-interval, or recovery details, so the app does not invent them or present workout logging as functional.
- Focused unit tests for the task status engine, routine seed data, recurrence rules, and training-cycle outline.

## Not yet implemented

Notifications and background scheduling, workout exercise logging, water/protein/body-weight tracking, habits and streaks, JSON backup/restore, data-driven weekly analytics, home-screen widget, app lock, location-based prayer calculation, guided onboarding, and UI/instrumentation tests. The Calendar reports saved occurrence history only; it does not fabricate earlier performance.

## Build

Open this directory in Android Studio with JDK 17 and Android SDK Platform 35 installed, then sync Gradle and run the `app` configuration. The project uses Android Gradle Plugin 8.7.3 (Gradle 8.9). Alternatively, with Gradle 8.9 and JDK 17 available:

```powershell
gradle testDebugUnitTest
gradle assembleDebug
```

No signed release APK is included. This environment did not have Java, Gradle, Android Studio, or the Android SDK available, so builds and emulator tests could not be run here.

## Build on GitHub

The `Android build` GitHub Actions workflow runs the unit tests and assembles a debug APK on every push, pull request, or manual run. Once the project is in a GitHub repository:

1. Open the repository's **Actions** tab and select **Android build**.
2. Open a successful workflow run.
3. Download the `personal-discipline-assistant-debug` artifact.
4. Extract it and install `app-debug.apk` on an Android device. Android may ask you to allow installation from the browser or file manager.

The workflow artifact is temporary (retained for 14 days) and is an unsigned debug build, not a Play Store release. GitHub Actions builds the APK; it does not host or run the Android app as a website or remote emulator.
