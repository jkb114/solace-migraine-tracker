# Solace v3.3.1 — Google Play Console Submission Pack & Audit

**Package ID:** `uk.solace.tracker`  
**Version:** `0.1` (`versionCode: 332`)  
**SDK Targets:** `minSdk = 26`, `compileSdk = 36`, `targetSdk = 36`  

---

## 1. `AndroidManifest.xml` & Play Console Pre-Flight Audit

| Item | Status | Notes & Actions Taken |
| :--- | :--- | :--- |
| **`targetSdk = 36`** | **PASS** | Updated `compileSdk = 36` and `targetSdk = 36` in `app/build.gradle.kts`, and added `WindowInsetsCompat` system-bar padding in `MainActivity.kt`. |
| **`SCHEDULE_EXACT_ALARM`** | **FIXED (Removed)** | Play Console restricts `SCHEDULE_EXACT_ALARM` on `targetSdk 33+` to alarm-clock/timer/calendar apps. Removed from `AndroidManifest.xml`; `ReminderScheduler.kt` cleanly uses `AlarmManager.setAndAllowWhileIdle()`, which requires no special Play policy declaration. |
| **`POST_NOTIFICATIONS`** | **PASS** | Runtime-requested only when the user taps **Allow** in Settings (`MainActivity.kt`). |
| **`RECEIVE_BOOT_COMPLETED`** | **PASS** | Re-schedules user-enabled daily check-in reminders after device reboot (`BootReceiver.kt`). |
| **`health.READ_SLEEP`** | **PASS** | Minimal read-only Health Connect permission. Requires Health Connect declaration in Play Console App Content. |
| **Health Connect Rationale Activities** | **PASS** | Both `androidx.health.ACTION_SHOW_PERMISSIONS_RATIONALE` (Android 9–13) and `ViewPermissionUsageActivity` (`START_VIEW_PERMISSION_USAGE`, Android 14–15) are declared and exported. |
| **`<queries>` for Health Connect** | **PASS** | Declares `com.google.android.apps.healthdata`. |
| **`android:allowBackup`** | **FIXED (`false`)** | Changed from `true` to `false` so unencrypted app data is not auto-uploaded to Google Drive Backup; users control encrypted `.solace` / SAF folder backups directly. |
| **`android:usesCleartextTraffic`** | **PASS (`false`)** | Enforces HTTPS for Open-Meteo weather queries. |
| **Location Permissions** | **PASS (None)** | No `ACCESS_COARSE_LOCATION` / `ACCESS_FINE_LOCATION` in manifest. Users set city/postcode or lat-lon in Settings. |
| **In-App Medical Disclaimer** | **PASS** | Added in Onboarding, Settings, and Doctor PDF/summary footer. |

---

## 2. Hosting Your Privacy Policy for Free (GitHub Pages)

1. Make your Privacy Policy accessible (note: GitHub Pages on a **free** GitHub account requires a **public** repository; alternatively, you can create a tiny public repo e.g. `solace-privacy` containing just `docs/privacy.html` as `index.html`).
2. In GitHub: **Settings → Pages → Source: Deploy from a branch → `main` / `/docs`**.
3. Your live Privacy Policy URL will be:  
   `https://<your-github-username>.github.io/<repo-name>/privacy.html`
4. Paste that URL into **Play Console → App content → Privacy policy**.

---

## 3. Play Store Listing Copy

### App Name (≤30 chars)
`Solace: Migraine & Sleep Log`

### Short Description (≤80 chars)
`Photosensitivity-safe migraine, Health Connect sleep, work & neuro diary.` *(73 chars)*

### Full Description (≤4000 chars)
```text
Solace is a calm, photosensitivity-safe migraine, sleep, and neurological symptom diary built for low-sensory comfort and complete on-device privacy.

DESIGNED FOR MIGRAINE & PHOTOPHOBIA
• Three low-glare themes: Nocturne (deep slate), Linen (soft warm paper), and Red-Shift (acute flare mode) — no harsh pure-white or pure-black contrast.
• Sensory Warmth filter, Reduce Motion mode, Large Text (115%) option, and 1-tap Quiet Blackout breathing screen.
• Choose Simple Home (6-button Quick Add + dedicated Full Check-in) or All-in-One Inline layout.

TIMESTAMPED EPISODES & SYMPTOMS
• Log multiple migraine episodes per day with start/end times, 0–10 intensity, interactive head pain-zone map, nausea, dizziness, visual aura, and custom symptoms.
• Track additional neurological & autonomic events: bladder/bowel urgency, falls, panic attacks (PAs), and epistaxis with timestamped incident notes.
• Optional menstrual / hormonal cycle tagging for cycle-related migraine patterns.

SMARTWATCH SLEEP VIA HEALTH CONNECT
• Optionally connect Google Health Connect (read-only Sleep) to import bedtime, wake-up time, Deep/REM/Light/Awake stages, and night wakings from Pixel Watch, Fitbit, Samsung Health, Garmin, or Wear OS.
• Or log bedtime/wake-up times manually with work sleep-quality prompts.

MEDICATIONS, NICE CG150 & NHS CLINICAL REPORTS
• Track acute relief doses and onset times with a NICE CG150 medication-overuse guardrail (triptan & acute day counter).
• Track daily preventative medications and adherence streaks separately from acute limits.
• Complete guided MIDAS (3-month) and HIT-6 (4-week) disability assessments.
• Track sick days and work adjustments (including whether absence was migraine-related) and export clean GP / Neurologist / Occupational Health PDFs, plain-text summaries, or 38-column CSVs.

100% ON-DEVICE PRIVACY
• Zero accounts, zero cloud servers, zero ads, and zero analytics.
• Optional Biometric / Device PIN App Lock.
• Portable AES-256-GCM encrypted (.solace) backups, JSON exports, and automatic rolling device backups.

Medical Disclaimer: Solace is a personal symptom diary for informational purposes only. It is not a medical device and does not diagnose, treat, or replace professional medical advice.
```

---

## 4. Play Console — Data Safety Form Answers

* **Does your app collect or share any of the required user data types?**  
  **No.** *(All health logs, Health Connect sleep data, and profile names stay 100% locally on the user's device. Nothing is transmitted to developer servers or third parties. The optional Open-Meteo weather lookup sends only rounded city/area coordinates with no user or device identifiers.)*
* **Is all of the user data collected by your app encrypted in transit?**  
  N/A (or **Yes** if Play Console asks about HTTPS for the optional Open-Meteo weather call, as `usesCleartextTraffic="false"` enforces HTTPS).
* **Do you provide a way for users to request that their data is deleted?**  
  **Yes / In-app:** Users can delete all data locally via **Settings → Vault Maintenance → Reset All Logs** or by uninstalling the app.

---

## 5. Play Console — Health Connect Declaration & Justification

### Requested Data Type
* **Sleep** (`android.permission.health.READ_SLEEP`) — **Read only**

### Justification Text (for Play Console Health Connect Form)
> Solace is a migraine and neurological symptom diary. Many users with migraines struggle to recall how many hours they slept or how fragmented their sleep was during a flare. Solace requests read-only access to Sleep data in Health Connect (`READ_SLEEP`) solely to populate the user's daily bedtime, wake-up time, sleep stages (Deep, REM, Light, Awake), and night-waking count from their smartwatch, and to display local sleep-vs-migraine trends on their device. Solace operates 100% on-device with no backend servers; Health Connect data is never uploaded, shared, sold, or used for advertising.

### Screencast Checklist (if Google Play requests a verification video)
1. Open Solace → **Settings → Smartwatch & Google Health Connect → Allow Health Connect**.
2. Show the Android Health Connect permission sheet (including tapping *"Privacy policy"* / *"How Solace uses your data"* to show `PermissionsRationaleActivity`).
3. Grant **Sleep (Read)** permission.
4. Tap **Sync Last Night Now** and show the imported watch bedtime, wake-up time, and sleep stages appearing in Today / Sleep Check-in.
