# Exam Reminder

An Android app built with Kotlin and Jetpack Compose that keeps students calm and on schedule with automatic **4-stage exam reminders** — **3 days**, **2 days**, **1 day**, and **1 hour** before every exam.

> **Current release:** Phase 1 (Local-First + Optional Supabase Backend). The app works offline out of the box, and connects automatically to **Supabase Auth & Postgres** (with Row Level Security) when `SUPABASE_URL` and `SUPABASE_ANON_KEY` are configured in Secrets.

---

## Screenshots

| Welcome & Infinity Loop | Dashboard & Vico Chart | To-Do & Study Folders |
| :---: | :---: | :---: |
| <img src="docs/screenshots/welcome.jpg" width="240" alt="Welcome screen preview with infinity backdrop and anime cat" /> | <img src="docs/screenshots/dashboard.jpg" width="240" alt="Dashboard screen preview with hero countdown and Vico 7-day chart" /> | <img src="docs/screenshots/todo_folders.jpg" width="240" alt="To-Do list and Study Folders screen preview" /> |

> *Preview renders illustrating the key flows; replace files inside `docs/screenshots/` with live phone captures anytime.*

---

## Key Features

- **4-Stage Escalating Reminder Engine (`3d · 2d · 1d · 1h`)**
  - Schedules real local notifications using `AlarmManager` and `NotificationCompat`.
  - Automatically re-arms alarms after device reboot, app update, or clock/timezone changes via `BootReceiver`.
  - Dedicated notification channels for urgent (`1h`) and advance (`3d / 2d / 1d`) reminders.
  - Per-exam and per-stage reminder switches, live ring-time previews, and a **Test Alert** button.
- **3D Starter Animation & Smooth Transitions**
  - Animated 3D-perspective launch splash screen with orbiting rings, pulsing emblem, staggered `3d / 2d / 1d / 1h` beacons, and tap-to-skip.
  - Enhanced Welcome screen with drifting aura orbs, 3D floating hero card with sheen sweep, Day/Night toggle, and directional spring/scale/fade navigation transitions across screens.
- **Welcome, Supabase Auth & Account Flows**
  - **Create New Account**: Supports **Supabase Auth** cloud sign-up (when configured in Secrets) with an offline local profile toggle.
  - **Explore Demo Account**: Interactive **Demo Sandbox** with 6 realistic sample exams spanning today through 10 days out plus a completed exam, and a one-tap **Reset Demo** action.
  - **Already have an account? Sign in**: Bottom link bar to switch back to any saved local profile or sign in via Supabase email + password.
  - **Account Menu (`Demo Account ▾`)**: Top-right dropdown menu on Home with profile details, quick **Settings**, and **Log out**.
- **Story-Driven First-Time Page Guides**
  - Each screen opens with a chaptered mini-story and key highlights on first visit (`Home`, `Alerts`, `Exam Detail`, `Add/Edit`, and `Settings`).
  - Tap **Got it** to continue, **Skip guides** to dismiss all, or **Replay Page Guides** in Settings anytime.
- **Adaptive Study-Desk Dashboard & Sidebar**
  - Time-of-day dynamic greeting, pulsing **Live Next Exam Hero** card with exact next-alert timing and duration, and an animated **Term Progress** bar.
  - Interactive **Next 7 Days** calendar strip with subject-colored dots (tap any day to filter), interactive stat cards (`Upcoming`, `Within 72h`, `Armed Alerts`), and grouped sections (`IN PROGRESS`, `TODAY`, `TOMORROW`, `THIS WEEK`, `LATER`, `COMPLETED`).
  - Upgraded **Exam Cards** with left-edge subject accent bars, `Live` in-progress state, duration/room/seat metadata, next-alert countdown, quick **Mark done**, and **`X`** remove with confirmation + **Undo** snackbar.
  - Slide-out **Upcoming Exams Sidebar** (via the top-left menu icon or left-edge swipe) displaying chronological upcoming exams with live countdowns, **Add New Exam**, and quick tab shortcuts — keeping the Dashboard free of floating buttons.
  - **Always-visible Save Flow**: **Schedule / Edit Exam** pins both a top-bar **Save / Update** action and a sticky keyboard-safe bottom bar (`Save Exam & Schedule Alerts`), auto-scrolling on validation errors and returning straight to **Home** after saving.
- **Day / Night Theme & 6 Color Palettes**
  - Quick **Day / Night** toggle right in the Home and Welcome headers.
  - Full **Day / Night / Auto** selector and **6 animated accent palettes** (*Cobalt*, *Emerald*, *Indigo*, *Amber*, *Rose*, *Teal*) in Settings.
- **Adaptive Layout & Accessibility**
  - Switches from a bottom `NavigationBar` on phones to a side `NavigationRail` on wide screens/tablets.
  - Edge-to-edge layout (`WindowInsets.safeDrawing`), 48dp minimum touch targets, semantic content descriptions, stream error handling with **Try again**, and `BackHandler` support on secondary screens.

- **To-Do List, Study Folders & AI Assistant (v2 Soon)**
  - Dedicated **To-Do List** with quick-add bar, detailed task dialog (priority, subject, target date), animated progress bar, filters, and Undo on delete.
  - Subject-colored **Study Folders** for organizing **Notes**, **Formulas**, validated **Links**, and **Checklists** (with `BackHandler` folder navigation).
  - **AI Assistant (`v2 Soon`)** sidebar shortcut opening a polished **Upcoming in v2** roadmap popup.
- **Full-Screen Anime Study Cat (`Mochi`)**
  - Animated kawaii chibi anime cat that roams across the **entire screen** (top to bottom, left to right, and over the navigation bar), pops up encouraging speech bubbles from her mouth (flipping downward near the top edge), announces your live next exam, and can be toggled on/off anytime in **Settings**.

---

## Tech Stack & Libraries

| Category | Library / Details | Where Used |
| :--- | :--- | :--- |
| Language & UI | Kotlin `2.4.21`, Jetpack Compose, Material 3 (BOM `2026.06.01`) | Entire app |
| **Animations** | **Lottie Compose** (`6.7.1`) | `AiAssistantV2Dialog` pulsing study vector animation (`res/raw/anim_study_pulse.json`) |
| **Icons** | **Compose Icons · Feather** (`1.1.1`) | Sidebar drawer navigation & Vico chart card headers |
| **Loading** | **Compose Shimmer** (`1.5.0`) | `ShimmerDashboardSkeleton` matching the Home dashboard during load |
| **Charts** | **Vico Compose M3** (`3.4.0`) | `ExamWorkloadChartCard` 7-day exam density bar chart on Home |
| **Images** | **Coil 3** (`3.7.0` + OkHttp network) | `AsyncImage` across Welcome, Home, and Exam cards |
| **Navigation** | **Navigation Compose** (`2.8.9`) | `NavHost` + `rememberNavController()` for tabs, detail, and add/edit routes |
| **Dynamic Colors** | **Material Kolor** (`6.1.0`) | `DynamicMaterialTheme` generating animated M3 tonal schemes for all 6 palettes |
| **Image Zoom** | **Telephoto** (`0.19.0`, Coil 3) | `ZoomableImageDialog` fullscreen pinch-to-zoom on Hero & Empty artwork |
| Networking / Cloud | OkHttp + **Supabase Auth & PostgREST** (optional, via `BuildConfig`) | Cloud accounts & exam sync |
| Local Storage | `SharedPreferences` + JSON (`LocalExamRepository`, `StudyWorkspaceRepository`) | Offline-first exams, to-dos & study folders |
| Reminders | `AlarmManager`, `NotificationCompat`, `BroadcastReceiver` | Real 4-stage alerts & reboot recovery |
| Build & SDK | Gradle Kotlin DSL, AGP `9.1.1`, `minSdk = 24`, `compileSdk / targetSdk = 37` | `com.aistudio.examreminder.kqvrmt` |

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
│       │   │   ├── LocalExamRepository.kt# Local cache, Demo Sandbox, Supabase sync engine
│       │   │   └── supabase/
│       │   │       ├── SupabaseConfig.kt # Reads & validates BuildConfig Supabase keys (HTTPS-only)
│       │   │       └── SupabaseClient.kt # OkHttp REST client for GoTrue Auth & PostgREST
│       │   ├── reminders/
│       │   │   ├── ExamAlarmScheduler.kt # Notification channels, permission checks, AlarmManager
│       │   │   ├── ExamAlarmReceiver.kt  # Delivers scheduled exam reminder notifications
│       │   │   ├── BootReceiver.kt       # Re-arms alarms on reboot/time/package change
│       │   │   └── LocalAlarmStore.kt    # Persists scheduled alarm metadata for reboot recovery
│       │   └── ui/
│       │       ├── ExamViewModel.kt      # State, search/day filter, retry, undo, alert grouping
│       │       ├── components/
│       │       │   ├── ExamComponents.kt
│       │       │   ├── PageIntroOverlay.kt
│       │       │   ├── StarterSplashScreen.kt
│       │       │   └── UpcomingExamsDrawer.kt # Slide-out Upcoming Exams sidebar drawer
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
├── firebase-blueprint.json               # Preserved for Phase 2 cloud option
├── firestore.rules                       # Preserved for Phase 2 cloud option
└── settings.gradle.kts
```

---

## Getting Started (Using the App)

1. **Launch:** Watch the 3D starter animation (or tap anywhere to skip it).
2. **Choose how to enter:**
   - Tap **Explore Demo Account** to test the full Dashboard with 6 realistic sample exams (use **Reset Demo** anytime to restore them).
   - Tap **Create New Account** to create a local profile or (when configured) a **Supabase cloud account**.
   - Tap **Already have an account? Sign in** at the bottom to return to a saved profile or sign in via Supabase.
3. **Explore the Dashboard & Sidebar:**
   - Tap the **menu icon** on the top-left (or swipe from the left edge) to open the **Upcoming Exams Sidebar** with live countdowns and **Add New Exam**.
   - Tap **Demo Account ▾** (or your profile name) on the top-right to open **Settings** or **Log out**.
   - Tap any day in the **Next 7 Days** strip to filter by day, mark exams done, or tap **`X`** to remove (with instant **Undo** snackbar).
4. **Allow Notifications & Exact Alarms:**
   - On Android 13+, grant the **Notifications** permission when prompted (or in **Settings → Alert Delivery Health**).
   - Enable **Exact Alarm Timing** in **Settings** so reminders fire right on the minute.
5. **Add an Exam:**
   - Open **Add Exam** from the quick actions row or the **Upcoming Exams Sidebar**.
   - Enter the title, subject, date/time, duration, room, seat, and notes, and review the live preview of all four alert timestamps (`3d`, `2d`, `1d`, `1h`).
   - Tap the pinned **Save** button (top bar) or **Save Exam & Schedule Alerts** (sticky bottom bar) to save and return straight to **Home**.
6. **Personalize:**
   - Use the **sun/moon** button on Home or Welcome for instant Day/Night switching.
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
| `INTERNET` | Optional **Supabase** cloud Auth & Postgres sync. |

---

## Phase 2 Roadmap

- Home-screen countdown widget (`GlanceAppWidget`) for glancing at your next exam.
- Interactive exam-day checklist progress directly inside each exam card.
- Optional **Focus-mode study timers** and custom per-exam reminder intervals.
- Optional **Google Sign-In** (Jetpack Credential Manager) and **Firebase Firestore** sync alternative (schemas preserved in the repository).
