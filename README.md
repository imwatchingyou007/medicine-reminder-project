# Medicine Reminder Project

A native Android medicine schedule and daily dose tracker for elders and caregivers, built with **Kotlin and XML layouts**. The app uses a purple Material interface, local SQLite storage, and large, readable controls. It does not use Jetpack Compose.

## Features

- Splash screen with a bundled vector illustration and loading indicator.
- Home dashboard with today's medicines, chronological dose times, and daily completion progress.
- Add and edit medicine names, dosages, times, food instructions, and weekly repeat days.
- Mark doses as taken, with a green card and a short scale animation.
- Pause or resume medicines and exclude paused entries from daily progress.
- Edit, pause, resume, and delete through medicine popup menus, with deletion confirmation.
- View active and paused schedules in Reminders.
- Save doctor contact details and open the phone dialer using `ACTION_DIAL`.
- Persist schedules in SQLite and doctor details in SharedPreferences.
- Store daily completion records separately from medicine schedules.

## Technology

| Setting | Value |
| --- | --- |
| Language | Kotlin |
| UI | XML Views, Material Components, AndroidX |
| Minimum Android version | Android 7.0 / API 24 |
| Compile and target SDK | API 35 |
| Android Gradle Plugin | 8.7.3 |
| Gradle wrapper | 8.9 |
| Kotlin plugin | 2.0.21 |
| JVM target | 17 |
| Persistence | SQLiteOpenHelper and SharedPreferences |

## Open and run

1. Clone this repository or download and extract its ZIP.
2. In Android Studio, choose **Open** and select the repository folder containing `settings.gradle.kts`.
3. Use **Tools > SDK Manager** to install Android SDK Platform 35 and Build-Tools 34.0.0.
4. Set the Gradle JDK to Android Studio's bundled JDK, version 17 or 21.
5. Allow Gradle Sync to finish. Initial dependency downloads require internet; the application runs offline.
6. Start an emulator with API 24 or higher, or connect an Android phone with USB debugging enabled.
7. Select the `app` configuration and click **Run**.

Android Studio creates `local.properties` for your SDK location. This machine-specific file is intentionally excluded from Git.

## Project structure

```text
app/src/main/
  AndroidManifest.xml
  java/com/example/medicinereminder/
    BaseActivity.kt
    MainActivity.kt
    Medicine.kt
    MedicineAdapter.kt
    MedicineDatabase.kt
    MedicineEditorActivity.kt
    ReminderAdapter.kt
    ScheduleRules.kt
    SplashActivity.kt
  res/
    anim/          Dose completion animation
    color/         Navigation state colours
    drawable/      Local icons, illustration, backgrounds
    layout/        Screen and list-item XML layouts
    menu/          Navigation and medicine actions
    values/        Colours, strings, themes
app/src/test/      Schedule unit tests
gradle/wrapper/    Gradle wrapper files
```

Kotlin source files live under the conventional `java/` source directory; no Java source is required.

## Build and check

On Windows, from the project folder:

```powershell
.\gradlew.bat assembleDebug testDebugUnitTest lintDebug
```

On macOS or Linux:

```sh
./gradlew assembleDebug testDebugUnitTest lintDebug
```

The debug APK is generated at `app/build/outputs/apk/debug/app-debug.apk`.

Six unit tests cover weekday mapping, paused and other-day exclusions, overdue doses, daily and weekly next occurrences, and local midnight. Android Lint may report advisory warnings even when the task succeeds.

## Implementation guide

Open [IMPLEMENTATION_GUIDE.html](IMPLEMENTATION_GUIDE.html) locally in a browser for six implementation phases, individual source files, and a manual demonstration checklist. See [START_HERE.txt](START_HERE.txt) for quick setup and troubleshooting.

## Behaviour and scope

- One medicine entry represents one recurring dose time. Add separate entries for additional daily times.
- Home displays medicines scheduled for the current weekday; Reminders allows management of all entries.
- Completion records use the device's local date. A new date starts a fresh progress count without deleting earlier records.
- Pausing a medicine preserves its schedule and history. Editing an entry preserves its completion record for today.
- Reminders displays schedules; background notifications and audible alarms are not implemented.
- Database operations are synchronous in this assignment version.
- No Firebase, external API, internet permission, or direct-call permission is required.

## Assignment components

TimePicker, CheckBox, ToggleButton, PopupMenu, XML animation, RecyclerView, MaterialCardView, RadioGroup, AlertDialog, ProgressBar, FloatingActionButton, BottomNavigationView, SharedPreferences, SQLite, and Intent.

..
