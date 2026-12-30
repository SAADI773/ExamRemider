# Exam Reminder

An Android app built with Kotlin and Jetpack Compose that keeps students calm and on schedule with automatic **4-stage exam reminders** — **3 days**, **2 days**, **1 day**, and **1 hour** before every exam.

> **Current release:** Phase 1 (Local-First + Optional Supabase Backend). The app works offline out of the box, and connects automatically to **Supabase Auth & Postgres** (with Row Level Security) when `SUPABASE_URL` and `SUPABASE_ANON_KEY` are configured in Secrets.

---

## Key Features

- **4-Stage Smart Reminders (`3d · 2d · 1d · 1h`)**
  - Schedules real local notifications using `AlarmManager` and `NotificationCompat`.
  - Automatically re-arms alarms after device reboot, app update, or clock/timezone changes via `BootReceiver`.
  - Dedicated notification channels for urgent (`1h`) and advance (`3d / 2d / 1d`) reminders.
  - Per-exam and per-stage reminder toggles plus a **Test Alert** button to preview notifications.
- **3D Starter Animation & Smooth Transitions**
  - Animated 3D-perspective launch splash screen with orbiting rings, pulsing emblem, staggered `3d / 2d / 1d / 1h` beacons, and tap-to-skip.
  - Directional spring/scale/fade transitions across bottom tabs and pushed screens (`ExamDetail`, `AddEditExam`).
- **Welcome & Local Account Flows**
  - **Create New Account**: Create a local profile saved on your device so exams and alarms persist.
  - **Explore Demo Account**: Instantly preview the UI with sample exams (demo changes aren't persisted or scheduled as device alarms).
  - **Already have an account? Sign in**: Bottom link bar to switch back to any saved local profile by tapping it or entering your name/email.
- **First-Time Page Guides (Story Mode)**
  - Each screen introduces its story and key actions on first visit (`Home`, `Alerts`, `Exam Detail`, `Add/Edit`, and `Settings`).
  - Tap **Got it** to continue, **Skip guides** to dismiss all, or **Replay Page Guides** in Settings anytime.
- **Day / Night Theme & 6 Color Palettes**
  - Quick **Day / Night** toggle directly in the Home header.
  - Full **Day / Night / Auto** selector and **6 animated accent palettes** (*Cobalt*, *Emerald*, *Indigo*, *Amber*, *Rose*, *Teal*) in Settings.
- **Exam Dashboard & Timeline**
  - Live countdown hero card, search bar, filters (`All`, `Upcoming`, `7 Days`, `Done`), and metrics strip (`Upcoming`, `Within 72h`, `Armed Alerts`).
  - Chronological Alerts timeline grouped by urgency, plus rich exam details (course code, room, seat, duration, study notes).
- **Adaptive Layout & Accessibility**
  - Switches from a bottom `NavigationBar` on phones to a side `NavigationRail` on wide screens/tablets.
  - Edge-to-edge layout (`WindowInsets.safeDrawing`), 48dp minimum touch targets, semantic content descriptions, and `BackHandler` support on secondary screens.

---

## Tech Stack & Requirements

| Component | Details |
| :--- | :--- |
| Language | Kotlin (`2.4.21`) |
| UI | Jetpack Compose + Material 3 (Compose BOM `2026.06.01`) |
| Build System | Gradle Kotlin DSL, AGP `9.1.1`, Java 17 (CI) / Java 11 bytecode |
| Min Android | **Android 7.0** (`minSdk = 24`) |
| Compile / Target SDK | `37` |
| Application ID | `com.aistudio.examreminder.kqvrmt` |
| Image Loading | Coil (`2.7.0`) |
| Local Storage | `SharedPreferences` + JSON (`LocalExamRepository`) |
| Reminders | `AlarmManager`, `NotificationCompat`, `BroadcastReceiver` |

---

## Project Structure

```text
.
├── .github/workflows/build-apk.yml       # GitHub Actions CI workflow to build Debug APK
├── app/
│   ├── build.gradle.kts                  # App config, signingConfigs, dependencies
│   └── src/main/
│       ├── AndroidManifest.xml           # Permissions, MainActivity, receivers
│       ├── java/com/example/
│       │   ├── MainActivity.kt           # Root flow (Splash -> Welcome -> Shell) & transitions
│       │   ├── data/
│       │   │   ├── ExamModels.kt         # Exam, ReminderStage, LocalAccount, PageIntroId
│       │   │   └── LocalExamRepository.kt# Local accounts, exams, theme & intro persistence
│       │   ├── reminders/
│       │   │   ├── ExamAlarmScheduler.kt # Notification channels, permission checks, AlarmManager
│       │   │   ├── ExamAlarmReceiver.kt  # Delivers scheduled exam reminder notifications
│       │   │   ├── BootReceiver.kt       # Re-arms alarms on reboot/time/package change
│       │   │   └── LocalAlarmStore.kt    # Persists scheduled alarm metadata for reboot recovery
│       │   └── ui/
│       │       ├── ExamViewModel.kt      # State management, search/filter, alert grouping
│       │       ├── components/
│       │       │   ├── ExamComponents.kt
│       │       │   ├── PageIntroOverlay.kt
│       │       │   └── StarterSplashScreen.kt
│       │       ├── screens/
│       │       │   ├── WelcomeScreen.kt
│       │       │   ├── HomeScreen.kt
│       │       │   ├── AlertsScreen.kt
│       │       │   ├── ExamDetailScreen.kt
│       │       │   ├── AddEditExamScreen.kt
│       │       │   └── SettingsScreen.kt
│       │       └── theme/
│       │           ├── Color.kt          # ThemeMode & 6 AppAccentPalette definitions
│       │           └── Theme.kt          # Animated ExamReminderTheme & tokens
│       └── res/                          # Fonts, custom launcher icon, drawables, strings
├── supabase/
│   └── schema.sql                        # Postgres tables, triggers, and RLS policies
├── .env.example                          # Placeholder keys for SUPABASE_URL & SUPABASE_ANON_KEY
├── firebase-blueprint.json               # Preserved for Phase 2 cloud sync
├── firestore.rules                       # Preserved for Phase 2 cloud sync
└── settings.gradle.kts
```

---

## Getting Started (Using the App)

1. **Launch:** Watch the 3D starter animation (or tap anywhere to skip it).
2. **Choose how to enter:**
   - Tap **Explore Demo Account** to test the UI immediately with sample exams.
   - Tap **Create New Account** to create a local profile that saves your exams and schedules real phone alarms.
   - Tap **Already have an account? Sign in** at the bottom to return to a saved local profile.
3. **Allow Notifications & Exact Alarms:**
   - On Android 13+, grant the **Notifications** permission when prompted (or in **Settings → Alert Delivery Health**).
   - Enable **Exact Alarm Timing** in **Settings** so reminders fire right on the minute.
4. **Add an Exam:**
   - Tap **Add exam**, enter the title, subject, date/time, duration, room, seat, and notes, and review the live preview of all four alert timestamps (`3d`, `2d`, `1d`, `1h`).
5. **Personalize:**
   - Use the **sun/moon** button on Home for instant Day/Night switching.
   - Open **Settings → Appearance & Theme** to choose **Day / Night / Auto** and any of the 6 color palettes.
   - Tap **Replay Page Guides** anytime to view the first-time page stories again.

---

## Supabase Backend Setup (Optional)

Exam Reminder supports optional cloud accounts, exam backup, and preference sync using **Supabase Auth** and **Postgres**.

1. Create a project at [supabase.com](https://supabase.com).
2. Open **SQL Editor** in your Supabase dashboard, paste the contents of **`supabase/schema.sql`**, and click **Run**. This creates `profiles`, `exams`, and `user_preferences` tables with per-user **Row Level Security (RLS)** policies.
3. In **Project Settings → API**, copy your **Project URL** and **anon public key** (never use your `service_role` key in the Android app).
4. Add both keys to your environment:
   - **AI Studio:** Open the **Secrets panel** and add `SUPABASE_URL` and `SUPABASE_ANON_KEY`.
   - **GitHub Actions CI:** Go to **Repository Settings → Secrets and variables → Actions** and add `SUPABASE_URL` and `SUPABASE_ANON_KEY`.
5. Rebuild the app. Once configured, **Create New Account** and **Sign in** default to Supabase cloud mode (with an offline local toggle still available), and **Settings → Supabase Cloud Sync** displays sync status, **Sync Now**, and **Test Link**.

---

## How to Build the APK

### Option 1: GitHub Actions (No PC Setup Required)

This repository includes `.github/workflows/build-apk.yml`, which automatically builds a debug APK on every push to `main`/`master` or via manual trigger.

1. Push your code to **GitHub**.
2. Open the repository on GitHub and go to the **Actions** tab.
3. Click the latest green **Build Debug APK** run (or run it manually via **Run workflow**).
4. Scroll to the **Artifacts** section and click **`ExamReminder-debug-apk`** to download the `.zip` archive.
   > **Note:** You must be signed in to GitHub to download workflow artifacts. Artifacts are kept for **30 days**.
5. Extract (unzip) the downloaded `.zip` file to get **`app-debug.apk`**.

### Option 2: Build Locally (Android Studio / Command Line)

**Prerequisites:** JDK 17+, Android SDK with API 37 platform and `platform-tools` installed.

```bash
# Make gradlew executable (macOS / Linux)
chmod +x gradlew

# Build the debug APK
./gradlew :app:assembleDebug

# Run local unit tests
./gradlew :app:testDebugUnitTest
```

The built APK will be located at:

```text
app/build/outputs/apk/debug/app-debug.apk
```

---

## Installing & Verifying the APK on Android

### Install Steps

1. Make sure you extracted the `.zip` so the file ends in **`.apk`** (`app-debug.apk`), saved in your phone's local **Downloads** folder (not inside Google Drive or a zip previewer).
2. Open your phone's built-in **Files** app → **Downloads** and tap `app-debug.apk`.
3. If prompted, tap **Settings** and turn on **Allow from this source** for your Files app, then go back and tap **Install**.

### How to Check if the `.apk` File Is Valid

- **Filename & size:** Confirm it is named **`app-debug.apk`** (not `.zip` or `.apk.zip`) and is several MB (not `0 KB`).
- **Installer prompt:** Tapping it should open Android's install dialog showing the **Exam Reminder** icon, name, and an **Install** button. If that dialog appears, the APK itself is intact.
- **Archive check:** Make a copy, rename the copy to `.zip`, and open it. A healthy APK opens cleanly and contains `AndroidManifest.xml`, `classes.dex`, and `res/`.
- **PC verification (optional):** Open Android Studio → **Build → Analyze APK…**, or run:
  ```bash
  apksigner verify --verbose app-debug.apk
  ```

---

## Troubleshooting

| Problem | Cause & Fix |
| :--- | :--- |
| **"App not installed" / package conflict** | An older version of **Exam Reminder** was installed with a different signing key (for example, when CI generated a temporary `debug.keystore`). **Uninstall the old app first**, then install the new `app-debug.apk`. |
| **Samsung blocks installation** | Samsung **Auto Blocker** blocks sideloaded APKs by default. Go to **Settings → Security and privacy → Auto Blocker** and turn it off temporarily to install. |
| **Google Play Protect warning** | For debug APKs not downloaded from the Play Store, tap **More details → Install anyway**. |
| **"Problem parsing the package"** | The file may be corrupted, still zipped, or the device is below **Android 7.0** (`minSdk = 24`). Re-extract the `.zip` and verify the file size. |
| **Alerts don't ring on time** | Confirm **Notifications** are allowed and **Exact Alarm Timing** is enabled under **Settings → Alert Delivery Health**. Some phones also aggressively pause background apps — set battery usage for Exam Reminder to **Unrestricted**. |
| **Testing alerts in Demo Mode** | Demo Mode only previews alert counts in memory. Create a local account on the Welcome screen to schedule real `AlarmManager` notifications. |

---

## Permissions Used

| Permission | Purpose |
| :--- | :--- |
| `POST_NOTIFICATIONS` | Show exam reminder notifications on Android 13+. |
| `SCHEDULE_EXACT_ALARM` | Fire `3d`, `2d`, `1d`, and `1h` reminders accurately. |
| `RECEIVE_BOOT_COMPLETED` | Re-arm scheduled alarms after device restart. |
| `VIBRATE` | Haptic alert vibration with exam reminders. |
| `INTERNET` | Reserved for Phase 2 cloud sync and remote resources. |

---

## Phase 2 Roadmap

- Re-enable **Google Sign-In** (Jetpack Credential Manager) and **Firebase Firestore** real-time cloud sync (configuration schemas and `firestore.rules` are already preserved in the repository).
- Sync exams, reminder preferences, and theme settings across multiple devices.
- Optional per-exam custom reminder intervals.
