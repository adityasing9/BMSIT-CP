<div align="center">

<img src="docs/assets/icon.svg" width="88" height="88" alt="BMSIT CP Logo" />

# BMSIT CP

**One-tap ContinueO portal automation, live Attendance & Class Schedule Home Screen widgets, privacy-first notification alerts, and local AES-256 security for BMSIT students & parents.**

<p>
  <a href="https://github.com/adityasing9/BMSIT-CP/actions/workflows/build.yml"><img src="https://img.shields.io/github/actions/workflow/status/adityasing9/BMSIT-CP/build.yml?branch=main&label=Build%20%26%20Release&logo=githubactions&logoColor=white" alt="Build & Release APK" /></a>
  <a href="https://github.com/adityasing9/BMSIT-CP/releases/tag/latest"><img src="https://img.shields.io/github/v/release/adityasing9/BMSIT-CP?color=007AFF&label=Latest%20APK&logo=github" alt="Latest Release" /></a>
  <a href="https://bmsit-cp-web.vercel.app"><img src="https://img.shields.io/badge/Website-bmsit--cp--web.vercel.app-2563eb?logo=vercel&logoColor=white" alt="Website" /></a>
  <a href="https://developer.android.com"><img src="https://img.shields.io/badge/Android-8.0%2B%20(API%2026%2B)-3DDC84?logo=android&logoColor=white" alt="Android Min SDK" /></a>
  <a href="https://kotlinlang.org"><img src="https://img.shields.io/badge/Kotlin-1.9.22-7F52FF?logo=kotlin&logoColor=white" alt="Kotlin" /></a>
  <a href="https://developer.android.com/jetpack/compose"><img src="https://img.shields.io/badge/Jetpack%20Compose-Material%203-4285F4?logo=jetpackcompose&logoColor=white" alt="Jetpack Compose" /></a>
  <a href="https://developer.android.com/reference/androidx/security/crypto/EncryptedSharedPreferences"><img src="https://img.shields.io/badge/Vault-AES--256--GCM-16A34A?logo=securityscorecard&logoColor=white" alt="AES-256-GCM" /></a>
  <a href="https://opensource.org/licenses/MIT"><img src="https://img.shields.io/badge/License-MIT-F59E0B" alt="License: MIT" /></a>
</p>

<p>
  <a href="https://github.com/adityasing9/BMSIT-CP/releases/download/latest/BMSIT-CP.apk"><img src="https://img.shields.io/badge/Download_BMSIT_CP-Latest_APK-2563EB?style=for-the-badge&logo=android&logoColor=white" alt="Download Latest BMSIT CP APK" /></a>
  <a href="https://bmsit-cp-web.vercel.app"><img src="https://img.shields.io/badge/Open_Web_Hub-bmsit--cp--web.vercel.app-0F172A?style=for-the-badge&logo=googlechrome&logoColor=white" alt="Open Web Hub" /></a>
</p>

<p>
  <a href="#-direct-download">📥 Download</a> •
  <a href="#-key-features">✨ Features</a> •
  <a href="#-2-visual-home-screen-attendance-widget">📊 Attendance Widget</a> •
  <a href="#-3-weekly-class-schedule--shareable-timetable-widget">📅 Schedule & Sharing</a> •
  <a href="#-4-notification-bar-visual-alerts-serverless-push--reminders">🔔 Alerts & Push</a> •
  <a href="#-how-it-works">🔄 Architecture</a> •
  <a href="#-14-security--privacy-first">🔒 Security</a> •
  <a href="#-building-from-source">🏗️ Build</a> •
  <a href="#-frequently-asked-questions-faq">❓ FAQ</a>
</p>

</div>

---

## ✨ At a Glance

<table>
  <tr>
    <td width="33%" valign="top">
      <h4>⚡ Instant 2-Step Login</h4>
      Automates USN, 3-part Date of Birth selectors (<code>putdate()</code>), and ID Card verification in ~2.5 seconds instead of ~50s of manual typing.
    </td>
    <td width="33%" valign="top">
      <h4>📊 Attendance Ring Widget</h4>
      Resizable 4×2 Home Screen widget with circular progress gauge, up to 8 color-coded subject bars, 1-tap <b>Switch</b>, <b>Sync</b>, and <b>Portal ↗</b>.
    </td>
    <td width="33%" valign="top">
      <h4>📅 Live Class Schedule Widget</h4>
      Mon–Sat timetable editor with <code>LIVE NOW</code> / <code>UP NEXT</code> countdowns, live attendance <code>%</code> badges, and <b>Shareable Section JSON</b> for classmates.
    </td>
  </tr>
  <tr>
    <td width="33%" valign="top">
      <h4>🔔 Privacy-First Notification Shade</h4>
      Dismissible visual mini-dashboard sorted lowest attendance first, redacted on lock screen (<code>VISIBILITY_PRIVATE</code>), plus daily reminders &amp; serverless notices.
    </td>
    <td width="33%" valign="top">
      <h4>🖥️ 1280px Desktop Mode &amp; PDFs</h4>
      Renders Contineo's Billboard.js charts and wide tables unclipped, and saves <code>[NOTES]</code> &amp; circulars via native <code>DownloadManager</code> with cookies intact.
    </td>
    <td width="33%" valign="top">
      <h4>🔐 100% On-Device AES-256 Vault</h4>
      Credentials live solely inside <code>EncryptedSharedPreferences</code> backed by Android Keystore <code>MasterKey</code>—zero cloud servers or credential telemetry.
    </td>
  </tr>
</table>

---

## 📖 Overview

Every manual visit to the **BMSIT&M ContinueO Parent Portal** (`https://student.bmsit.ac.in/parents/index.php`) forces students and parents through five repetitive steps:

1. Typing the **10-character USN**.
2. Selecting **Day**, **Month**, and **Year** across three separate dropdowns.
3. Waiting for the first page postback.
4. Re-entering the **ID Card Number** on the verification screen.
5. Submitting again—often on a squished mobile layout where Billboard.js charts and course tables clip off-screen.

**BMSIT CP** replaces that friction with a fast, offline-capable Android companion:
- **1-Tap Automated Portal Login** while pausing safely for manual completion if CAPTCHA or OTP challenges appear.
- **Sync-on-Login Attendance Dashboard** powering both the Home Screen Widget and Notification Bar mini-dashboard.
- **Built-in Mon–Sat Class Timetable & Schedule Widget** with live countdowns, attendance % integration, and 1-paste classroom sharing.
- **Multi-Profile Support** so parents or students managing multiple accounts can switch effortlessly across Home, Widgets, and Notifications.

---

## 📥 Direct Download

<table>
  <tr>
    <td valign="middle" width="75%">

| Release Asset | Description | Direct Link |
| :--- | :--- | :--- |
| **`BMSIT-CP.apk` (Always Latest)** | Latest signed Android APK (versioned `BMSIT-CP-v*.apk` on Releases) | [⬇️ **Download Latest APK**](https://github.com/adityasing9/BMSIT-CP/releases/download/latest/BMSIT-CP.apk) |
| **GitHub Releases** | Release history, artifacts & checksums | [📦 **View Releases**](https://github.com/adityasing9/BMSIT-CP/releases/tag/latest) |
| **Web Hub** | Overview, Android sideload guide & feedback | [🌐 **bmsit-cp-web.vercel.app**](https://bmsit-cp-web.vercel.app) |
| **Feedback Portal** | Bug reports, suggestions & portal changes | [💬 **Submit Feedback**](https://bmsit-cp-web.vercel.app/feedback) |

</td>
    <td align="center" valign="middle" width="25%">
      <img src="docs/assets/qr_download.png" width="124" height="124" alt="Scan to Download BMSIT CP APK" />
      <br />
      <sub><b>Scan on phone</b> to grab the latest APK</sub>
    </td>
  </tr>
</table>

> [!NOTE]
> Because **BMSIT CP** is open-source and distributed directly outside the Google Play Store, Android prompts *"Allow installation from this source"* on first sideload, and Google Play Protect may display a generic unrecognized-signer warning (*"Harmful app blocked"*). Tap **More details → Install anyway** to continue (see [FAQ #13](#-frequently-asked-questions-faq)).

---

## ⚖️ Why BMSIT CP?

| **Experience** | **Standard Mobile Browser** | **BMSIT CP (Latest)** |
| :--- | :--- | :--- |
| **Login Time** | 45–60s of repetitive typing | **~2–3 seconds (Single Tap)** |
| **Home Screen Glance** | None — must log in every time | **Live Attendance Ring & Class Schedule Widgets** |
| **Timetable & Countdowns** | Static screenshot / PDF | **`LIVE NOW` / `UP NEXT` countdown + synced `%` + Section JSON** |
| **Notification Alerts** | None | **Visual mini-dashboard, shortage alerts & daily reminders** |
| **Remote Notices** | None | **Serverless `version.json` announcements without APK rebuilds** |
| **Multiple Accounts** | Log out, retype USN + DOB + ID | **Instant 1-tap switching (App, Widgets & Notification)** |
| **Credential Storage** | Manual typing / browser autofill | **Hardware-backed Android Keystore (`AES-256-GCM`)** |
| **Portal Layout** | Clipped tables & cramped charts | **Authentic 1280px Desktop mode with pinch-to-zoom** |
| **In-App Downloads** | Frequently drops session cookies | **Native `DownloadManager` with `PHPSESSID` & referer headers** |
| **App Updates** | Manual GitHub checks | **Multi-tier OTA popups + 6h background update alerts** |
| **Cloud Dependency** | N/A | **Zero credential cloud — 100% on-device secrets** |

---

## ✨ Key Features

### 👥 1. Multiple Account Support
- **Multi-Profile Management:** Store credentials for multiple students (siblings, multiple wards, or classmates) with custom friendly labels (e.g., `"Aaditya Singh"`, `"Ward 2"`).
- **1-Tap Switching Everywhere:** Switch active profiles directly on the **Home Screen**, **Settings**, **Home Screen Widgets**, or **Notification Bar**.
- **Privacy-First Fallback Masking:** If an account has no custom display label, widgets and notifications automatically mask the USN (`1T***02`) and never expose DOB or ID Card numbers.

### 📊 2. Visual Home Screen Attendance Widget
- **Overall Circular Progress Ring:** Renders an anti-aliased Canvas arc (`≥85%` green, `75–84%` amber, `<75%` red) displaying your overall attendance snapshot (automatically excluding unstarted `0%` subjects from the average and notification alert counts).
- **Up to 8 Subject Progress Bars:** Clean **4×2 grid** (`widget_attendance.xml`) with individual percentages and color bars; adapts automatically to 4 cells when resized compactly (`OPTION_APPWIDGET_MIN_HEIGHT`).
- **Contineo-Native Extractor (`AttendanceExtractor.kt`):**
  - Parses BMSIT Contineo's **Billboard.js** runtime (`window.bb.instance`, including multi-ring attendance gauges) and SVG `.bb-chart-arc` / `.bb-bars` DOM while cleanly skipping CIE/Marks charts.
  - Supports `.sc-progress` / `.cn-att-stat` widgets, combined Attendance + CIE course tables, Highcharts, Chart.js, and same-origin `iframe` pages.
- **One-Tap Pinning & Controls:** Add from **Settings → Home Screen Widgets & Schedule → Pin**, then tap **Switch**, **Sync**, or **Portal ↗** anytime.

### 📅 3. Weekly Class Schedule & Shareable Timetable Widget
- **Interactive Mon–Sat Editor (`ScheduleScreen.kt`):**
  - Auto-suggests your synced Contineo course codes (`BCS501`, `BAI502`, etc.) from `AttendanceSnapshotStore`.
  - Includes quick **BMSIT period presets** (`9:00–9:55`, `11:05–12:00`, morning/afternoon lab blocks), native `TimePickerDialog` pickers, Room & Faculty tags, and multi-day repeat checkboxes.
- **Live Attendance `%` Integration:** Every class card inside the app and on the widget displays its matched subject's live attendance percentage badge (`SAFE`, `WARNING`, or `DANGER`).
- **Real-Time Countdowns (`ScheduleTimelineHelper`):** Computes **`LIVE NOW` (`Xm left`)**, **`UP NEXT` (`Starts in Xm`)**, **`DONE TODAY`**, or weekend **`NEXT • MON`** preview automatically.
- **One-Student Section JSON Sharing (`ScheduleStore.kt`):** Build your section's timetable once, export clean **`bmsit_cp_schedule_v1`** JSON (`Copy JSON` or native Share Sheet), and let classmates merge or replace in seconds—or copy across saved accounts.
- **Resizable Schedule Widget (`ScheduleWidgetProvider.kt`):** Pin to your home screen for live countdowns, up to 5 upcoming classes with attendance `%`, manual `↻` refresh, `Switch` account, and 1-tap `Edit`.

### 🔔 4. Notification Bar Visual Alerts, Serverless Push & Reminders
- **Dismissible Visual Mini-Dashboard (`NotificationCompat.DecoratedCustomViewStyle`):**
  - **Collapsed:** Circular ring, shortage/on-track summary, safe account label, and status pill (`ON TRACK`, `WATCH`, or `SHORTAGE`).
  - **Expanded:** Circular ring + up to 6 subjects sorted **lowest attendance first**, paired with **Sync Now**, **Switch**, and **Portal ↗** action buttons.
- **Lock-Screen Privacy (`VISIBILITY_PRIVATE`):** Displays a redacted placeholder (`"Attendance updated — unlock device to view"`) on the lock screen so personal details and percentages stay hidden until unlocked.
- **Smart Threshold Controls:** Choose **`85%`** (BMSIT warning threshold) or **`75%`** (mandatory minimum), toggle **Alert Only Below Threshold**, and test live with **Settings → Preview**.
- **Serverless Remote Announcements (`version.json` + `WorkManager`):**
  - `RemoteSyncCheckWorker` runs every **6 hours** with network connectivity (and on startup) to check `version.json` via Fastly CDN.
  - Deliver portal downtime notices, exam alerts, or feature updates cleanly without pushing a new APK.
- **Background Update & Daily Sync Reminders:** Checks every 6h for new APK releases and runs `DailySyncReminderWorker` (`9 AM`, `6 PM`, or `8 PM`) **only if attendance has not been synced yet today**.

### 🔄 5. In-App Update Alerts & 1-Tap Browser Install
- **Multi-Tier Update Engine (`UpdateManager.kt`):** Resolves `version.json` via Fastly CDN (`raw.githubusercontent.com`), HTTP 302 GitHub release redirects, and the GitHub REST API—resilient against mobile network rate limits.
- **Clean Browser Handoff:** Tapping **Update Now** opens the APK download in Chrome/your default browser without requesting intrusive `REQUEST_INSTALL_PACKAGES` permissions.
- **Unified Release Keystore:** Signed consistently so OTA updates upgrade cleanly without signature conflicts.

### 💬 6. Built-In Feedback & Complaint System
- **Powered by Web3Forms (`FeedbackDialog.kt` & `FeedbackManager.kt`):** Send bug reports, portal layout changes, or feature ideas directly from the Home Screen, Settings, Portal Error screen, or [bmsit-cp-web.vercel.app/feedback](https://bmsit-cp-web.vercel.app/feedback).
- **Privacy Safe:** Contact field is optional (`Anonymous` supported), device metadata is opt-in, and student credentials are never attached.

### 🌐 7. Open Portal in External Browser
- Dedicated **Portal ↗** shortcuts on the Home Screen, Attendance Widget, Notification Bar, Login Top App Bar, and Post-Login card launch Contineo directly in Chrome, Brave, or Firefox.

### 📥 8. Direct In-App File Downloads (`[NOTES]`, Syllabus & Circulars)
- Saves PDF notes, syllabus files, and circulars directly to your device **`Downloads`** directory through Android's native `DownloadManager`.
- Injects active **`PHPSESSID`** session cookies and `Referer` headers, resolves `.pdf` extensions cleanly, and bridges `blob:` and base64 `data:` downloads.

### 💾 9. Data Export & Import (Backup & Restore)
- Export saved accounts to formatted JSON (`Copy to Clipboard` or Share Sheet) and restore/merge deduplicated profiles on any device from **Settings → Data Management**, automatically refreshing Home Screen widgets on import.

### ⚡ 10. Intelligent Two-Step Automation
- **Step 1 (USN & DOB):** Populates `#username`, sets Day/Month/Year dropdowns, triggers `putdate()`, populates password, and submits via native `POST`.
- **Step 2 (ID Card Verification):** Polls for the verification prompt, injects the ID Card Number via native DOM setters, and submits.
- **Manual Handoff:** Immediately pauses automation with a **Continue Manually** option if a CAPTCHA or OTP appears.

### 🖥️ 11. Genuine Desktop Mode (Default: `ON`)
- Forces a **1280px** desktop viewport so CIE Bar charts, multi-ring Attendance Gauges, and full registration tables render properly with smooth pinch-to-zoom.
- Toggle anytime between `🖥 Desktop ON` and `📱 Mobile` in the Login bar.

### 🔄 12. Instant One-Tap Page Refresh
- Dedicated **Refresh** action in the Login top bar reloads the active portal session with cookies intact and re-extracts fresh attendance for your Widgets & Notification Shade.

### 🚀 13. Speed, 120–144 Hz Refresh Rate & Performance Optimizations
- **60 / 90 / 120 / 144 Hz Refresh Rate Switcher (`DisplayRefreshRateHelper.kt`):** Detects both primary `Display.Mode`s and seamless `alternativeRefreshRates` with an in-app **Settings → Display Refresh Rate** selector (**Auto**, **60 Hz**, **90 Hz**, **120 Hz**, **144 Hz**), live panel Hz readout, Android 15+ frame-rate/touch-boost controls, and an **Open Android Display Settings ↗** shortcut when OEM display policies override app hints, plus `WebView.RENDERER_PRIORITY_IMPORTANT`.
- **R8 Minified Release + ART Baseline Profiles (`ProfileInstaller`):** Shipped as a non-debuggable R8-shrunk release build (`assembleRelease`) with snappy 180ms navigation transitions, async Keystore warmup, in-memory credential caching, and streamlined DOM polling.

### 🔒 14. Security & Privacy First
- **AES-256 Encrypted Local Vault:** All credentials stay in `EncryptedSharedPreferences` backed by Android Keystore `MasterKey` (`AES256_SIV` keys + `AES256_GCM` values).
- **Isolated Non-Sensitive Caches:** Widgets and notifications read only non-sensitive snapshots (`AttendanceSnapshotStore` & `ScheduleStore`)—never unencrypted USN, DOB, or ID Card secrets.

### 🎨 15. Theme & Appearance Engine
- Supports **System**, **Light**, and **Dark** modes, **AMOLED Pure Black** dark surfaces, **Material You Dynamic Colors** (Android 12+), and **5 Accent Palettes** (Classic Blue, Emerald Green, Royal Purple, Crimson Red, Sunset Amber) with a Home Screen quick-cycle toggle.

---

## 🔄 How It Works

```mermaid
flowchart TD
    A["Launch App"] --> B{"Accounts Saved?"}
    B -- No --> C["SetupScreen: Enter Label, USN, DOB & ID Card"]
    C --> D["Save to AES-256 EncryptedSharedPreferences"]
    D --> E["HomeScreen"]
    B -- Yes --> E["HomeScreen"]

    E --> F["Fetch version.json (Fastly CDN + GitHub Fallback)"]
    F -- "Newer Version" --> G["Show OTA Popup & Browser APK Handoff"]
    F -- "Announcement Active" --> AN["Display Home Banner & Push Notification"]

    E --> H{"User Action"}
    H -- "Class Schedule / Import JSON" --> SC["ScheduleScreen: Mon-Sat Slots + Live Countdown + Attendance %"]
    SC --> SW["Refresh ScheduleWidgetProvider"]
    H -- "Pin Widget" --> WG["Pin Attendance or Schedule Home Screen Widget"]
    H -- "Switch Profile" --> I["Cycle Active Account Across App, Widgets & Shade"]
    H -- "LOGIN NOW / Widget Sync" --> K["Open WebView in 1280px Desktop Mode"]

    K --> L["Fill USN & DD/MM/YYYY + putdate()"]
    L --> M{"Next Step"}
    M -- "ID Card Prompt" --> Q["Inject ID Card Number & Submit"]
    Q --> S["Portal Dashboard Loaded"]
    M -- "Authenticated" --> S["Portal Dashboard Loaded"]
    M -- "CAPTCHA / OTP" --> T["Pause Automation for Manual Completion"]

    S --> EX["AttendanceExtractor Parses Billboard.js & Tables"]
    EX --> ST["Save Snapshot to AttendanceSnapshotStore"]
    ST --> WG2["Refresh Attendance & Schedule Widgets"]
    ST --> NF["Post Visual Notification Shade (VISIBILITY_PRIVATE)"]

    BG["WorkManager: 6h Remote Check & Daily Sync Reminder"] --> F
    BG --> RM["Notify Only If Not Synced Today"]
```

---

## 📣 Pushing Remote Announcements (No App Update Needed)

Once users run **`v1.2.20+`** (`versionCode >= 23`), maintainers can push announcements by editing the `"announcement"` block in [`version.json`](version.json) on `main` (leave `versionCode` and `versionName` unchanged unless releasing a new APK):

```json
"announcement": {
  "id": "unique-notice-id-2026-12-09",
  "enabled": true,
  "title": "Exam Hall Ticket Live",
  "message": "Portal hall tickets are available. Tap below or Sync inside BMSIT CP.",
  "actionUrl": "https://bmsit-cp-web.vercel.app",
  "actionLabel": "Open Hub",
  "minVersionCode": 23,
  "maxVersionCode": 999999
}
```

Notices arrive automatically via `RemoteSyncCheckWorker` (every **6 hours** when connected) and on Home Screen launch, deduplicated per `id`. Set `"enabled": false` when done.

---

## 📱 System Requirements

| Specification | Requirement |
| :--- | :--- |
| **Operating System** | Android 8.0 Oreo (API level 26) or newer |
| **Target / Compile SDK** | Android 14 (API level 34) |
| **ABIs Supported** | `arm64-v8a`, `armeabi-v7a`, `x86`, `x86_64` |
| **Connectivity** | Active Internet connection (Wi-Fi / Mobile Data) |
| **Declared Permissions** | `INTERNET`, `ACCESS_NETWORK_STATE`, `POST_NOTIFICATIONS` (Android 13+, runtime), `WRITE_EXTERNAL_STORAGE` (`maxSdkVersion="28"`) |

---

## 🛠️ Technology Stack

| Layer | Technologies Used |
| :--- | :--- |
| **UI & Design** | [Jetpack Compose](https://developer.android.com/jetpack/compose), Material 3 (`compose-bom:2024.02.00`), Navigation Compose |
| **Async & Scheduling** | Kotlin Coroutines, `StateFlow`, `AndroidViewModel`, Jetpack **WorkManager** (`2.9.0`) |
| **Widgets & Notifications** | `AppWidgetProvider`, `RemoteViews`, Canvas Progress Ring, `NotificationCompat.DecoratedCustomViewStyle` (`VISIBILITY_PRIVATE`) |
| **Portal Automation** | Android `WebView`, custom `WebViewClient` / `WebChromeClient`, Billboard.js & Contineo DOM JS extractors |
| **Downloads** | Android `DownloadManager` with `CookieManager` `PHPSESSID`, `Referer` headers & blob/data JS bridge |
| **Security** | AndroidX Security (`security-crypto:1.1.0-alpha06`), Android Keystore `MasterKey` (`AES256_SIV` / `AES256_GCM`) |
| **Feedback & Web Hub** | Web3Forms API + static responsive site (`docs/`) auto-deployed on Vercel (`bmsit-cp-web.vercel.app`) with dynamic latest-release resolution |
| **Build & CI/CD** | Gradle Kotlin DSL (`8.7`), Android Gradle Plugin `8.3.0`, Kotlin `1.9.22`, GitHub Actions |

---

## 🏗️ Building from Source

### Prerequisites
- **Android Studio** Hedgehog (2023.1.1) or newer
- **JDK 17**
- **Android SDK Platform 34**

### Commands

```bash
# 1. Clone the repository
git clone https://github.com/adityasing9/BMSIT-CP.git
cd BMSIT-CP

# 2. Build Debug APK (signed with release.keystore if present)
./gradlew assembleDebug

# 3. Run JVM Unit Tests
./gradlew testDebugUnitTest

# 4. Install to a connected Android device or emulator
./gradlew installDebug
```

Compiled APK output path:
```text
app/build/outputs/apk/debug/app-debug.apk
```

---

## 📂 Codebase Structure

```text
app/src/main/
├── AndroidManifest.xml                             # App permissions, widget receivers & FileProvider
├── java/com/continueo/autologin/
│   ├── ContineoApp.kt                              # Startup channels & WorkManager scheduler
│   ├── MainActivity.kt                             # Compose NavHost & widget/notification deep-link handler
│   │
│   ├── models/
│   │   ├── AttendanceModels.kt                     # AttendanceStatus, SubjectAttendance & AttendanceSnapshot
│   │   ├── Credentials.kt                          # Credentials & multi-account AccountProfile
│   │   └── ScheduleModels.kt                       # ScheduleDay, ScheduleEntry, SectionSchedule & timeline resolver
│   │
│   ├── security/
│   │   ├── AttendanceSnapshotStore.kt              # Non-sensitive per-account attendance display cache
│   │   ├── CredentialManager.kt                    # Multi-account AES-256 vault & backup JSON export/import
│   │   └── ScheduleStore.kt                        # Per-account timetable store & bmsit_cp_schedule_v1 JSON sharing
│   │
│   ├── automation/
│   │   ├── AttendanceExtractor.kt                  # Billboard.js gauges/bars, .sc-progress & Contineo table extractor
│   │   ├── AutomationEngine.kt                     # 2-step automation state machine
│   │   ├── ContineoAdapter.kt                      # Portal field injectors & ID card submission scripts
│   │   ├── ContineoSelectors.kt                    # Portal URL, DOM selectors & timeouts
│   │   └── WebViewManager.kt                       # 1280px desktop viewport, cookies & DownloadManager bridge
│   │
│   ├── widget/
│   │   ├── AttendanceWidgetProvider.kt             # Attendance Ring & 8-subject Home Screen Widget
│   │   └── ScheduleWidgetProvider.kt               # Live Class Schedule Home Screen Widget & countdowns
│   │
│   ├── notifications/
│   │   ├── AttendanceNotificationManager.kt        # Expanded visual shade, shortage alerts & remote announcements
│   │   ├── AttendanceNotificationReceiver.kt       # BroadcastReceiver for inline notification account switching
│   │   ├── BackgroundNotificationWorkers.kt        # RemoteSyncCheckWorker (6h) & DailySyncReminderWorker
│   │   └── NotificationPreferences.kt              # Threshold (85%/75%), reminder hour & announcement dedupe prefs
│   │
│   ├── ui/
│   │   ├── components/FeedbackDialog.kt            # In-app Web3Forms feedback modal
│   │   ├── navigation/NavGraph.kt                  # Navigation routes (Setup, Home, Login, Schedule, Settings)
│   │   ├── screens/
│   │   │   ├── SetupScreen.kt                      # Add / edit student credentials
│   │   │   ├── HomeScreen.kt                       # Switcher, Schedule preview, OTA popup, notices & LOGIN NOW
│   │   │   ├── LoginScreen.kt                      # Automated WebView portal dashboard & desktop toggle
│   │   │   ├── ScheduleScreen.kt                   # Interactive Mon–Sat timetable editor & JSON share/import
│   │   │   └── SettingsScreen.kt                   # Accounts, backups, Widget Pins, alert settings & feedback
│   │   ├── theme/                                  # Color.kt, Theme.kt, Type.kt & ThemeManager (AMOLED/Dynamic)
│   │   └── viewmodels/LoginViewModel.kt            # Automation lifecycle & post-login sync orchestrator
│   │
│   └── utils/
│       ├── AttendanceUiHelper.kt                   # Canvas circular ring drawer, USN masking & alert summaries
│       ├── DisplayRefreshRateHelper.kt             # 60–144 Hz Display.Mode switcher & Android 15+ frame-rate helper
│       ├── FeedbackManager.kt                      # Web3Forms client & payload builder
│       ├── NetworkUtils.kt                         # Connectivity state check
│       ├── ShareUtils.kt                           # WhatsApp & external browser helpers
│       └── UpdateManager.kt                        # version.json parser & browser APK handoff
│
├── res/
│   ├── layout/                                     # Widget & expanded/collapsed notification XML layouts
│   └── xml/                                        # AppWidgetProvider info & FileProvider paths
│
└── test/java/com/continueo/autologin/
    └── UpdateAndAccountTest.kt                     # JVM unit tests (versioning, masking, attendance, schedule, refresh rate, notices)

docs/                                               # Product showcase, Android guide, latest-APK auto-hydrator & feedback hub
version.json                                        # OTA metadata & serverless remote announcement config
```

---

## ❓ Frequently Asked Questions (FAQ)

<details>
<summary><b>1. How does multiple account login work?</b></summary>
Save as many profiles as you need with each student's USN, Date of Birth, ID Card Number, and an optional display label. Switch profiles anytime on the Home Screen, inside Settings, directly on both Home Screen Widgets (<b>Switch</b>), or right from the expanded Notification card.
</details>

<details>
<summary><b>2. How does the Home Screen Attendance Widget work and stay updated?</b></summary>
Because BMSIT's Contineo portal uses verification/reCAPTCHA, BMSIT CP uses a <b>Sync-on-Login Snapshot</b>: whenever you log in or refresh the dashboard inside the app, <code>AttendanceExtractor</code> reads Contineo's Billboard.js attendance gauge/charts and saves non-sensitive subject percentages locally. Pin it via <b>Settings → Home Screen Widgets &amp; Schedule → Pin</b> and tap <b>Sync</b> / <b>Login &amp; Sync</b> anytime.
</details>

<details>
<summary><b>3. How do Class Schedule &amp; Section JSON Sharing work?</b></summary>
Open the <b>Class Schedule</b> card on the Home Screen (or in <b>Settings → Class Schedule &amp; Timetable</b>) to add Mon–Sat classes with 1-tap synced course code chips, BMSIT slot presets, and live attendance <code>%</code> badges. Once one classmate sets up a section timetable, tap <b>Share JSON</b> to send the <code>bmsit_cp_schedule_v1</code> JSON in your class group so classmates can paste and import the full week instantly, then pin the <b>Class Schedule</b> widget for <code>LIVE NOW</code> / <code>UP NEXT</code> countdowns.
</details>

<details>
<summary><b>4. How do Notification Bar Alerts &amp; Lock-Screen Privacy work?</b></summary>
After syncing, BMSIT CP posts a dismissible mini-dashboard showing your overall circular ring and lowest-attendance subjects sorted first, alongside <b>Sync Now</b>, <b>Switch</b>, and <b>Portal ↗</b> buttons. With <code>VISIBILITY_PRIVATE</code>, Android hides names, USNs, subjects, and exact percentages on the lock screen until unlocked. Configure thresholds (<code>85%</code> or <code>75%</code>), alert-only mode, reminder times (<code>9 AM</code> / <code>6 PM</code> / <code>8 PM</code>), or test with <b>Settings → Preview</b>.
</details>

<details>
<summary><b>5. How can announcements reach my phone without updating the app?</b></summary>
On <code>v1.2.20+</code>, BMSIT CP checks <code>version.json</code> via Fastly CDN on startup and every 6 hours via Jetpack <code>WorkManager</code>. Notices placed in the <code>announcement</code> object appear on the Home Screen and Notification Bar automatically without requiring an APK update.
</details>

<details>
<summary><b>6. How does the in-app update check work?</b></summary>
On startup, via <b>Settings → Check for Updates</b>, or via 6-hour background alerts, BMSIT CP checks for newer releases. Tapping <b>Update Now</b> downloads the signed APK cleanly in your browser.
</details>

<details>
<summary><b>7. Are my college credentials safe?</b></summary>
Yes. Your USN, DOB, and ID Card Number never leave your physical device and are encrypted via <code>EncryptedSharedPreferences</code> backed by Android Keystore (<code>AES256_SIV</code> / <code>AES256_GCM</code>). There is no backend server storing credentials, and optional feedback never includes student credentials.
</details>

<details>
<summary><b>8. Can I download subject notes and circulars inside the app?</b></summary>
Yes. Tapping <b>[NOTES]</b> or any PDF/circular download link routes the download through Android's native <code>DownloadManager</code> to your <b>Downloads</b> folder while preserving active <code>PHPSESSID</code> session cookies and referer headers.
</details>

<details>
<summary><b>9. How do I open the portal in an external browser (Chrome / Brave)?</b></summary>
Tap <b>Portal ↗</b> on the Home Screen, Attendance Widget, or expanded Notification Bar, or use the external browser icon inside the Login top bar.
</details>

<details>
<summary><b>10. What happens if the portal displays a CAPTCHA or OTP?</b></summary>
BMSIT CP respects portal security controls: whenever a CAPTCHA or verification gate appears, automation pauses immediately so you can complete it manually inside the WebView.
</details>

<details>
<summary><b>11. How do I refresh the portal or toggle Desktop/Mobile mode?</b></summary>
Tap the <b>Refresh</b> icon in the Login top bar anytime to reload while preserving session cookies (which also re-syncs your attendance widgets &amp; notification shade), or switch between <b>🖥 Desktop ON</b> and <b>📱 Mobile</b> at the top-right.
</details>

<details>
<summary><b>12. How do I backup or transfer my accounts to another phone?</b></summary>
Go to <b>Settings → Data Management</b>, tap <b>Export Accounts Backup</b> to copy or share JSON, then open <b>Import Accounts Backup</b> on your new device and paste to restore.
</details>

<details>
<summary><b>13. Why does Google Play Protect show "Harmful app blocked"?</b></summary>
Because BMSIT CP is an open-source, self-signed APK distributed outside the Google Play Store, Google Play Protect displays a generic warning for unrecognized signers. Tap <b>More details → Install anyway</b> to proceed, or audit the full Kotlin source code right here in this repository.
</details>

<details>
<summary><b>14. Why does Android show "App not installed as package conflicts with an existing package"?</b></summary>
Android requires upgrades to match the existing APK signing key. Starting from <b>v1.2.0</b>, a permanent unified keystore is used across all releases. If upgrading from a pre-v1.2.0 build:
<ol>
  <li>Open <b>Settings → Data Management → Export Accounts Backup</b> and save your JSON.</li>
  <li>Uninstall the old pre-v1.2.0 build once.</li>
  <li>Install the latest APK from <a href="https://github.com/adityasing9/BMSIT-CP/releases/tag/latest">GitHub Releases</a> or <a href="https://bmsit-cp-web.vercel.app">bmsit-cp-web.vercel.app</a>.</li>
  <li>Restore via <b>Settings → Import Accounts Backup</b>.</li>
</ol>
</details>

---

<div align="center">

## ⭐ Support & Feedback

If **BMSIT CP** saves you time on campus, consider giving this repo a ⭐ **star**, sharing it with your section classmates on WhatsApp, or following **[@adityasing9](https://github.com/adityasing9)**!

[![Star on GitHub](https://img.shields.io/badge/Star_on_GitHub-BMSIT--CP-F59E0B?style=for-the-badge&logo=github&logoColor=white)](https://github.com/adityasing9/BMSIT-CP)
[![Follow @adityasing9](https://img.shields.io/badge/Follow-%40adityasing9-1E293B?style=for-the-badge&logo=github&logoColor=white)](https://github.com/adityasing9)
[![Send Feedback](https://img.shields.io/badge/Send_Feedback-bmsit--cp--web.vercel.app-16A34A?style=for-the-badge&logo=googleforms&logoColor=white)](https://bmsit-cp-web.vercel.app/feedback)

</div>

---

## 📄 License

This project is licensed under the [MIT License](LICENSE).

> **Disclaimer:** BMSIT CP is an independent, client-side productivity utility designed solely for authorized students and parents accessing their own BMSIT&M ContinueO portal accounts. It stores all credentials strictly on-device and does not tamper with or bypass institutional security controls.
