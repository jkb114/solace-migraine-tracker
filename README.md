# Solace — Headache, Smartwatch Sleep & Neurological Tracker

**Solace (v3.2)** is a private, 100% on-device UK clinical diary designed for tracking migraines, smartwatch sleep patterns, work absence, and neurological/autonomic symptoms—built from the ground up for **photosensitivity comfort**, **personalisation (set your own name in Settings)**, and **ultra-simple logging during acute flares**.

It runs both as a **native Android app (APK)**—with **Google Health Connect** smartwatch sleep syncing, scheduled low-sensory notifications, and native PDF/file export—and as a **self-contained offline single-page web app**.

---

## Table of Contents

- [Design Philosophy](#design-philosophy)
- [Core Features](#core-features)
  - [1. Clean Simple Home & Dedicated Check-in Flow](#1-clean-simple-home--dedicated-check-in-flow)
  - [2. Sleep, Work Sleep Prompts & Smartwatch Sync](#2-sleep-work-sleep-prompts--smartwatch-sync)
  - [3. Migraine Intensity, Head Pain Map & Associated Symptoms](#3-migraine-intensity-head-pain-map--associated-symptoms)
  - [4. Medication Tracking & NICE CG150 Safety Guardrail](#4-medication-tracking--nice-cg150-safety-guardrail)
  - [5. Falls, Bladder, Bowel, Panic Attacks (PAs) & Extra Symptoms](#5-falls-bladder-bowel-panic-attacks-pas--extra-symptoms)
  - [6. Work & Sick Leave Impact](#6-work--sick-leave-impact)
  - [7. Search, Monthly Calendar Heatmap & Symptom Counts](#7-search-monthly-calendar-heatmap--symptom-counts)
  - [8. Trends & Clinical Analytics](#8-trends--clinical-analytics)
  - [9. GP / Neurologist / Occupational Health Export](#9-gp--neurologist--occupational-health-export)
- [How It Works (Technical Architecture)](#how-it-works-technical-architecture)
  - [Repository Structure](#repository-structure)
  - [Native Android ↔ Web Bridge](#native-android--web-bridge)
  - [Data Persistence & Zero-Loss Vault](#data-persistence--zero-loss-vault)
- [Getting Started on Android](#getting-started-on-android)
  - [Installing the APK](#installing-the-apk)
  - [Transferring Existing Data (Zero Data Loss)](#transferring-existing-data-zero-data-loss)
  - [Connecting a Smartwatch (Google Health Connect)](#connecting-a-smartwatch-google-health-connect)
  - [Setting Up Gentle Notifications](#setting-up-gentle-notifications)
- [Building the APK from Source](#building-the-apk-from-source)
- [Privacy, Security & Clinical Note](#privacy-security--clinical-note)

---

## Design Philosophy

Most general health trackers use stark white backgrounds, high-contrast grids, and crowded dashboards that are painful to navigate during a migraine attack. Solace is engineered around three principles:

1. **Optic & Photosensitivity Comfort**: Three curated themes with zero pure white (`#FFFFFF`):
   - **Nocturne** (default): Deep velvet slate (`#0D1216`) with muted eucalyptus and soft slate-blue accents.
   - **Warm Linen**: Organic parchment sepia (`#F0EAE0`) for daytime anti-glare reading.
   - **Ember Red-Shift**: Ultra-low blue-light dark theme (`#090707`) tailored for acute photophobia flares.
   - Plus an adjustable **Sensory Warmth amber filter (0–60%)**, **Reduce Motion & Flicker** toggle, and a 1-tap **Emergency Quiet Mode** blackout screen with a slow breathing ring.
2. **Uncluttered Simple Home + Customisable Layout Toggles**: By default, the front screen stays calm and minimal—just today's date, **Quick Add** buttons, a **Full Daily Check-in** button that opens a dedicated check-in screen, and a quiet summary of items logged today. In **Settings → Interface & Home Screen Layout**, you can toggle between **Simple Home** and **All-in-One Inline**, and individually toggle the **7-Day Week Strip**, **Watch Sync Bar**, **Sensory Load & Pressure Bar**, and **Header Theme Switcher**.
3. **Zero-Cloud Privacy**: Every record stays on the phone. There are no accounts, no analytics, no cloud databases, and no third-party ad trackers.

---

## Core Features

### 1. Clean Simple Home & Dedicated Check-in Flow
- **Uncluttered Front Screen (Default)**: Shows today's date, 6 **Quick Add** buttons, a prominent **Start Full Daily Check-in** button (which navigates to a separate, focused Check-in screen), and a clean list of what has been logged today.
- **Customisable Layout Toggles (Settings)**: Switch to **All-in-One Inline** mode or enable optional Home widgets (7-day visual week strip, Watch Sync bar, Sensory Load & Barometric Pressure bar, Header Theme button) anytime.
- **6-Button 1-Tap Quick Add Grid**: Instant bottom-sheet loggers right on the Home screen:
  - **+ Migraine** (intensity, pain zones, nausea/dizziness/aura, duration, note)
  - **+ Medication** (UK acute presets, time taken, formulation, relief rating)
  - **+ Bladder/Falls** (instant `+`/`−` counters for Falls, Bladder, Bowel, Panic Attacks, Nosebleeds + timestamped notes)
  - **+ Panic (PA)** (opens directly to Panic Attacks)
  - **+ Off Work** (sick leave status, migraine-related flag, reasons, note)
  - **+ Nap / Rest** (quick duration presets & dark-room rest notes)
- **Dedicated Full Check-in Screen**: Five expandable cards (`1. Sleep`, `2. Migraine & Head Map`, `3. Medication`, `4. Falls/Bladder/Bowel/PAs`, `5. Work & Triggers`) with live summary subtitles, watch sleep sync button, voice dictation, and instant auto-save.

### 2. Sleep, Work Sleep Prompts & Smartwatch Sync
- **Bedtime & Wake-up Time Pickers**: Replaces manual hour-guessing with clear **Time went to bed** and **Time woke up** selectors (`±15m` nudge buttons + automatic time-in-bed calculation) and an **"Unsure of times?"** toggle.
- **Structured Sleep Prompts**:
  - *How easily did you fall asleep?* (6 presets + `+ Custom`)
  - *Times woken up in the night* (`0 · Slept through`, `1×`, `2×`, `3×`, `4+` quick chips + stepper)
  - *Quality of sleep & work prompts* (**multi-select**: Deep & Restful, Light sleep, Restless, Interrupted, Woke in pain/migraine, Vivid dreams/Nightmares, Too hot/Night sweats, Bathroom trips, Early waking, Unrefreshing + `+ Work prompt` to save your own)
  - *How you felt on waking* (multi-select mood/energy chips) & **Morning aura** switch.
- **Google Health Connect Watch Integration**: Pulls sleep sessions directly from wearables (Fitbit, Pixel Watch, Samsung Galaxy Watch, Garmin, Oura, Withings, Wear OS) to auto-fill bedtime, wake-up time, night wakings, daytime naps, and a visual **Deep / REM / Light / Awake** sleep-stage bar.

### 3. Migraine Intensity, Head Pain Map & Associated Symptoms
- **0–10 VAS Intensity Sliders** for both **Migraine** and **Tension Headache** (supports silent/aura-only migraines at `0/10`).
- **Interactive Anatomical Head Pain Map**: Tap directly on the head diagram or chips to record pain zones (*Right Temple, Left Temple, Behind Right Eye, Behind Left Eye, Forehead, Crown/Top, Back of Head, Neck/Base, Both Sides*).
- **Associated Migraine Symptoms** (multi-select + `+ Custom`): *Nausea, Vomiting, Dizziness / Vertigo, Visual Aura, Sensory Aura / Tingling, Light Sensitivity, Sound Sensitivity, Smell Sensitivity, Brain Fog, Blurred Vision, Neck Stiffness, Word-Finding Difficulty, Extreme Fatigue*.

### 4. Medication Tracking & NICE CG150 Safety Guardrail
- **1-Tap UK Quick Doses**: *Sumatriptan 50mg, Naproxen 500mg, Paracetamol 1000mg, Ibuprofen 400mg, Rizatriptan 10mg*, plus custom medication entry with formulation (*Oral tablet, Nasal spray, Melt, Soluble*), time-to-relief, and efficacy (*Complete, Moderate, Mild, None*).
- **NICE CG150 Medication Overuse Check**: Automatically tracks 30-day acute medication days (`<15` threshold) and triptan days (`<10` threshold) to help flag potential medication-overuse headache patterns for GP review.
- **Automatic 1-Hour Relief Follow-Up**: Optionally schedules a gentle Android notification 60 minutes after logging an acute dose to prompt updating how well it worked.

### 5. Falls, Bladder, Bowel, Panic Attacks (PAs) & Extra Symptoms
- Dedicated daily counters for:
  - **Falls & Balance Loss**
  - **Bladder Urgency / Incontinence**
  - **Bowel Distress / Urgency**
  - **Panic Attacks (PAs)**
  - **Nosebleeds (Epistaxis)**
- Supports **timestamped incident notes** (e.g., `14:20 · Dizzy fall on stairs`) and customisable extra symptom tags (*Tinnitus, Scalp Tenderness, Word-Finding Pause*, etc.).

### 6. Work & Sick Leave Impact
- Track attendance status: *No time off*, *Off sick — Full day*, *Partial time off / Left shift early*, *Late start / Adjusted duties*, or *Worked from home due to symptoms*.
- Explicitly flags **Was this migraine-related?** (*Yes*, *Migraine & other symptoms*, or *No*), multi-select **reasons why**, and an optional note for HR, Occupational Health, or GP Fit Note discussions.

### 7. Search, Monthly Calendar Heatmap & Symptom Counts
- **Interactive Monthly Calendar**: Visual overview of any month with colour-coded dots per day. Tap any date to open and edit it.
- **Period Totals Dashboard**: Choose **7 Days, 30 Days, 90 Days, 6 Months, 1 Year, All Time, or Custom Dates** to immediately see exact totals for:
  - Migraine days (and severe `7+` days)
  - Off Sick / Time Off days (and how many were migraine-related)
  - Falls & Balance episodes (and number of days)
  - Bladder events, Bowel events, and Panic Attacks (PAs)
- **Tap-to-Filter & Keyword Search**: Tap any total tile, category chip (*Nausea, Dizziness, Aura, Watch Synced, Migraine Sick Days*, etc.), or type any keyword to view the exact chronological list of matching dates and notes.

### 8. Trends & Clinical Analytics
- **Sleep & Migraine Correlation Waveform**: Smooth SVG dual-curve chart comparing daily pain intensity against watch/night sleep windows with a `6.5h` reference line and flare highlights.
- **Attack Profile**: Ranked bar charts for accompanying migraine symptoms, primary pain zones, and suspected triggers.
- **Medication Efficacy Ledger**: Tracks dose count, percentage effective (*Complete* or *Moderate* relief), and average onset window in minutes.

### 9. GP / Neurologist / Occupational Health Export
- **UK Clinical Executive Summary**: Filterable by 30 / 60 / 90 days or Custom Range, with toggles for Headache, Sleep/Watch Data, Work/Sick Leave, Medications, and Neurological/PA Triage tables.
- **One-Tap Exports**:
  - **Download / Print Clinical PDF** (high-contrast white-paper print stylesheet via native Android `PrintManager`).
  - **Send Plain-Text Summary** (via Android Share Sheet or clipboard for GP surgery email/Accurx).
  - **Export Full Raw CSV** (38 structured columns covering bedtime/wake time, watch sleep stages, pain zones, migraine symptoms, medications, neurological/PA counts, and work absence).

---

## How It Works (Technical Architecture)

Solace uses a lightweight, zero-dependency hybrid architecture so the UI remains fast, offline-first, and easy to maintain while accessing native Android APIs cleanly:

```text
┌─────────────────────────────────────────────────────────────────────────┐
│                    Native Android Shell (Kotlin)                        │
│                                                                         │
│  MainActivity.kt                                                        │
│   ├── WebViewAssetLoader  ──► Serves assets/www/index.html over HTTPS   │
│   │                           (https://appassets.androidplatform.net)   │
│   └── @JavascriptInterface ("window.SolaceAndroid")                     │
│        ├── HealthConnectHelper.kt  ──► Android Health Connect SDK       │
│        │                               (SleepSessionRecord + Stages)    │
│        ├── ReminderScheduler.kt    ──► AlarmManager + NotificationCompat│
│        │   + ReminderReceiver.kt       (Morning/Evening/Midday/Med +60m)│
│        │   + BootReceiver.kt           (Restores alarms after reboot)   │
│        ├── PrintManager            ──► Native A4 PDF generation         │
│        ├── FileProvider            ──► Native Share Sheet (.json/.csv)  │
│        └── Vault Mirror            ──► filesDir/solace_vault_mirror.json│
└─────────────────────────────────────────────────────────────────────────┘
```

### Repository Structure

```text
.
├── web/
│   └── index.html                        # Canonical self-contained Solace v3.2 HTML/CSS/JS app
├── android/
│   ├── build.gradle.kts                  # Root Gradle config (AGP 8.5.2, Kotlin 1.9.24)
│   ├── settings.gradle.kts               # Gradle repositories & :app module
│   ├── gradle.properties                 # AndroidX & JVM build flags
│   └── app/
│       ├── build.gradle.kts              # App ID (uk.solace.tracker), SDK 26–34, signing config
│       └── src/main/
│           ├── AndroidManifest.xml       # Permissions, Health Connect rationale alias, receivers, FileProvider
│           ├── assets/www/index.html     # Bundled copy of web/index.html loaded by WebViewAssetLoader
│           ├── java/uk/solace/tracker/
│           │   ├── MainActivity.kt                   # WebView host & SolaceAndroid JS bridge
│           │   ├── HealthConnectHelper.kt            # SleepSessionRecord reader, stage aggregator & watch mapper
│           │   ├── PermissionsRationaleActivity.kt   # Local-only Health Connect privacy disclosure screen
│           │   ├── ReminderScheduler.kt              # Notification channel & AlarmManager scheduling
│           │   ├── ReminderReceiver.kt               # BroadcastReceiver displaying gentle notifications
│           │   └── BootReceiver.kt                   # Re-schedules alarms after device restart or update
│           └── res/                      # Adaptive launcher icon, status bar icon, dark theme, FileProvider XML
├── .gitignore
└── README.md
```

### Native Android ↔ Web Bridge

Inside Android, `MainActivity` exposes `window.SolaceAndroid`. When opened in a regular browser, `NativeBridge` in `web/index.html` gracefully falls back to Web APIs (`window.print()`, `navigator.share`, `Notification`, `localStorage`).

| Bridge Method | Native Behaviour |
|---|---|
| `saveVaultMirror(json)` / `loadVaultMirror()` | Mirrors the JSON vault to Android internal storage (`filesDir/solace_vault_mirror.json`) on every save so data survives WebView cache clears. |
| `getHealthConnectStatus()` / `requestHealthConnectPermissions()` | Checks Health Connect availability and launches the native Android Health Connect permission sheet for `READ_SLEEP`. |
| `syncSleepForDate(yyyy-MM-dd)` / `syncRecentSleep(days)` | Queries `SleepSessionRecord` via Kotlin coroutines, classifies primary overnight sleep vs. daytime naps, counts mid-sleep waking episodes (`≥ 3 min`), and returns stage totals (`deepMins`, `remMins`, `lightMins`, `awakeMins`) to JS callbacks. |
| `updateReminders(configJson)` / `scheduleMedFollowup(med, mins)` | Persists schedules in `SharedPreferences` and arms `AlarmManager` (`setExactAndAllowWhileIdle` with graceful fallback). Tapping a notification deep-links directly into the relevant section via `window.onSolaceNotificationOpen(action)`. |
| `printClinicalReport(title)` / `shareFile(content, name, mime)` | Opens Android's native A4 Print/Save-as-PDF spooler or `FileProvider` Share Sheet. |

### Data Persistence & Zero-Loss Vault

- **Storage Key**: `solace_clinical_vault_v3` (with automatic migration from legacy v2.2 keys on first load).
- **Automatic Schema Migration**: `normalizeEntry()` safely upgrades earlier v2.2/v3.1 records on load or import:
  - Legacy `sleepMins` durations are preserved without inventing fake bedtimes.
  - Legacy single-string `restQuality` and `wakeMood` automatically convert into multi-select arrays (`restQualities`, `wakeMoods`).
  - Legacy `PA` / `Panic Attack` custom symptom tags migrate into the structured `neuro.panic` counter.
- **Portable Backups**: Export/import via clipboard transfer codes (`SOLACE_BACKUP:...`), plain `.json`, or **AES-256-GCM** password-encrypted `.solace` files (PBKDF2 SHA-256, 100,000 iterations) with a **Merge vs. Replace All** confirmation sheet.

---

## Getting Started on Android

### Installing the APK
1. Download `Solace_v3.2_Tracker.apk` onto the Android phone.
2. Tap the APK file and allow **Install unknown apps** for your browser/file manager if prompted.
3. Open **Solace** and optionally enter your name in **Settings → Your Name**.

### Transferring Existing Data (Zero Data Loss)
If upgrading from an earlier build:
1. Open the **old Solace app** → **Settings** → tap **Copy Backup Code** (or **Export Backup File**).
2. Open **Solace v3.2** → tap **Import Existing Data** on the top banner (or **Settings → Paste Backup Code**).
3. Tap **Paste Clipboard → Continue → Merge with Existing Data**.
4. Verify all past entries appear in **Search** and **Trends**, then uninstall the old app.

> **Future Updates**: Signing subsequent builds with the same release keystore allows Android to install future `v3.2+` APKs **directly in-place** without needing backup/restore transfers.

### Connecting a Smartwatch (Google Health Connect)
1. In your watch's companion app (**Fitbit / Pixel Watch**, **Samsung Health**, **Garmin Connect**, **Oura**, **Withings**, **Zepp**, or **Wear OS**), ensure **Health Connect** sync is switched on.
2. On **Android 14+**, Health Connect is built into the OS. (On **Android 9–13**, install *Health Connect by Android* from the Google Play Store).
3. In **Solace**, tap **Connect Watch** on the Today screen (or **Settings → Connect Watch Sleep**) and grant read-only **Sleep** access.
4. Tap **Sync Past 30 Nights** in Settings to backfill recent watch sleep history immediately.

### Setting Up Gentle Notifications
1. Open **Settings → Notifications & Smart Reminders**.
2. Tap **Allow** to grant Android `POST_NOTIFICATIONS` permission.
3. Toggle on **Morning Sleep Check-in**, **End-of-Day Check-in**, **Midday Rest Prompt**, and **1-Hour Medication Relief Check** at your preferred times, and tap **Send Test Notification** to confirm.

---

## Building the APK from Source

### Prerequisites
- **JDK 17 or 21** (`JAVA_HOME` configured)
- **Android SDK** (`compileSdk 34`, `build-tools 34.0.0`, `ANDROID_HOME` configured or `android/local.properties` containing `sdk.dir=/path/to/android-sdk`)
- **Gradle 8.8**

### 1. Sync Web Changes into Android Assets
Whenever you edit `web/index.html`, copy it into the Android WebView assets folder:
```bash
cp web/index.html android/app/src/main/assets/www/index.html
```

### 2. Configure Signing Keystore
Place your release keystore at `android/keystore/solace-release.jks` (excluded from Git via `.gitignore`) or generate a new one:
```bash
mkdir -p android/keystore
keytool -genkeypair -v \
  -keystore android/keystore/solace-release.jks \
  -alias solace_release \
  -keyalg RSA -keysize 2048 -validity 10000
```
Set your keystore credentials in `android/keystore.properties` (git-ignored) or as environment variables:
```bash
export SOLACE_KEYSTORE_PASS="your-store-password"
export SOLACE_KEY_ALIAS="solace_release"
export SOLACE_KEY_PASS="your-key-password"
```

### 3. Compile Signed Release APK
```bash
cd android
gradle assembleRelease --no-daemon
```
The signed APK will be output to:
```text
android/app/build/outputs/apk/release/app-release.apk
```

---

## Privacy, Security & Clinical Note

- **100% Local Storage**: All health entries, sleep records, work logs, and GP notes live solely on-device in encrypted Android app storage (`localStorage` + `filesDir` mirror). Nothing is transmitted to any server unless you explicitly tap **Export / Send** or **Check local pressure (hPa)**.
- **Clinical Disclaimer**: Solace is a personal symptom diary designed to help organise observations for NHS GP, Neurology, and Occupational Health appointments. It is not a medical device and does not provide medical diagnoses or treatment advice. Always consult a qualified healthcare professional regarding new or worsening neurological symptoms (such as falls, visual changes, or bladder/bowel changes).
