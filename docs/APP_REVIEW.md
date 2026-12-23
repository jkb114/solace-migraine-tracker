# Solace v3.2 — Comprehensive App Review & Competitive Benchmark

**Reviewed build:** Solace v3.2 (`uk.solace.tracker`, `versionCode 320`)  
**Primary files reviewed:** [index.html](file:///home/antigravity/solace/web/index.html), [AndroidManifest.xml](file:///home/antigravity/solace/android/app/src/main/AndroidManifest.xml)

---

## Executive Summary

Solace v3.2 has evolved from a single-person HTML tracker into a genuinely thoughtful, **photosensitivity-safe clinical companion**. Its greatest strengths are its **zero-cloud privacy model**, **low-glare visual design** (Nocturne / Linen / Ember themes + warmth overlay + Quiet blackout mode), **UK NHS clinical framing** (DD/MM/YYYY dates, UK meds, NICE CG150 medication-overuse thresholds, Occupational Health absence tracking), and **multi-domain neuro-symptom coverage** (sleep prompts, migraine symptoms, bladder/bowel/falls, panic attacks, and work impact).

At the same time, Solace currently sits between a **daily diary** and a **clinical-grade migraine app**. Several architectural shortcuts from its single-page HTML origins—daily-only attack granularity, default sleep values in blank entries, sample data pre-loaded on first launch, fixed UK coordinates for barometric pressure, and manual-only backups—limit its clinical precision and everyday reliability compared to mature apps like **Migraine Buddy**, **Bearable**, **Claru**, **N1-Headache**, and **Migraine Insight**.

---

## 1. User Flow Review

### 1.1 First-Run & Onboarding
* **What works:** Returning users can import an existing `SOLACE_BACKUP:` string, `.json`, or encrypted `.solace` file without losing data, and legacy `solace_emily_uk_clinical_v2` storage is migrated automatically.
* **Friction & Risk:**
  * **Sample data loads by default (`isSampleData: true`):** On a fresh install, Solace seeds demo entries immediately. Although a banner offers *"Import Existing Data"* or *"Start Fresh"*, a tired user who dismisses or ignores the banner can accidentally log real attacks alongside synthetic sample data.
  * **No guided setup:** There is no lightweight 2-step onboarding to set the user's name, connect Health Connect, enable notification permissions, or choose Simple vs. Inline layout.
  * **Package ID continuity:** Moving from the online APK converter → `uk.solace.emily.tracker` (v3.1) → `uk.solace.tracker` (v3.2) forces a side-by-side install and manual backup transfer. Keeping `uk.solace.tracker` and the release keystore stable from here on is critical.

### 1.2 Simple Home & Quick Add (`Today` Tab)
* **What works:** The v3.2 **Simple Home** (`#simple-home-shell`) dramatically reduces cognitive load during a migraine: a clean date bar, 6 large Quick Add buttons (*Migraine, Medication, Bladder/Falls, Panic (PA), Off Work, Nap/Rest*), a clear *"Start Full Daily Check-in"* CTA, and a *"Logged Today"* summary.
* **Friction & Gaps:**
  * **Quick Add Migraine overwrites rather than appends:** Opening `openPainSheet()` edits the single daily `migraine` score/symptoms/pain zones. If a user has a morning headache (3/10) and a severe evening attack (8/10), or two distinct flares in one day, the second log overwrites the first.
  * **No attack start/end timestamps:** Duration is only a rough bucket (`flareDuration`), making it impossible to measure attack onset speed, medication-to-relief latency, or time-of-day patterns.
  * **No 1-tap "Active Attack" mode:** Apps like Claru and Migraine Buddy let a user tap once when pain starts and close the screen; Solace still requires interacting with a bottom sheet.

### 1.3 Full Daily Check-in View
* **What works:** Moving the 5 accordions (*Sleep, Migraine, Meds, Neuro, Work & Triggers*) into a dedicated `inCheckinView` with a sticky `#checkin-nav-bar` (*"← Back to Today"* + *Done*) keeps the home screen calm while preserving deep logging for good-energy days. Android back-button handling cleanly closes sheets and exits check-in view.
* **Friction:** Five nested accordions inside one long scrollable view still feel dense on smaller phones. A step indicator or "Jump to section" pill strip inside the check-in header would make editing a single section (e.g., Work & Triggers) faster.

### 1.4 Search, Trends, Doctor & Settings
* **Search:** Strongest differentiator vs. competitors. The monthly calendar heatmap, period presets (`7/30/90/180/365/all/custom`), tappable neuro total tiles (*migraine, sick, falls, bladder, bowel, PAs*), and keyword search directly answer *"how many times and when?"*
* **Trends:** Clear KPI cards, sleep-vs-pain SVG waveform, symptom/pain-zone breakdowns, and NICE CG150 counter. However, trigger analysis is limited to simple counts/percentages rather than statistical lift/lag correlations.
* **Doctor:** Excellent NHS-ready summary with Occupational Health framing, native Android `PrintManager` PDF export, plain-text share, and 38-column CSV export. Missing standardised disability scores (**MIDAS** / **HIT-6**) that UK neurologists routinely ask for.
* **Settings:** The new *"Interface & Home Screen Layout"* section cleanly exposes Simple vs. Inline mode and optional home bars as toggles. However, Settings is now very long and mixes personalisation, layout toggles, reminders, Health Connect, and vault backups in one vertical list.

---

## 2. Design & Accessibility Review

### 2.1 Visual Identity & Photosensitivity Safety
* **Strengths:**
  * Three well-calibrated palettes—**Nocturne** (`#0D1216`), **Linen** (`#F0EAE0`), and **Ember** (`#090707`)—specifically avoid harsh `#000000`/`#FFFFFF` contrast glare.
  * The **Sensory Warmth overlay**, **Reduce Motion** toggle, and **Quiet blackout mode** are genuinely best-in-class for photophobic users.
  * Bottom navigation (5 clear tabs) and bottom-sheet Quick Add flows are thumb-friendly for one-handed use in bed.

### 2.2 Typography, Density & Accessibility Gaps
* **Small text sizes:** The CSS contains multiple `10px`–`11px` labels (e.g., `8` declarations of `9px`–`11px` in [index.html](file:///home/antigravity/solace/web/index.html) plus `.text-2xs` micro labels). During visual aura or blurred vision, text under `12px` is hard to read.
* **Missing ARIA semantics on custom controls:** Custom toggle switches (`.switch-btn`) lack `role="switch"` and `aria-checked="true|false"` attributes, reducing screen-reader clarity (TalkBack on Android).
* **Online font dependency:** [index.html](file:///home/antigravity/solace/web/index.html#L13-L15) loads `Inter` and `Literata` from `fonts.googleapis.com`. In offline/aeroplane mode (common during travel or in hospital clinics), the UI silently falls back to system fonts, causing slight layout shifts.
* **WebView vs. Native feel:** Because the UI is rendered inside Android `WebView`, system font-scaling preferences (`Settings > Display > Font size`) are not automatically respected unless explicitly bridged or styled with `rem` units relative to user preference.

---

## 3. Functionality, Clinical Depth & Data Integrity Review

### 3.1 Data Integrity & Statistical Accuracy Issues
1. **`blankEntry` default sleep values skew averages:**  
   In [`blankEntry`](file:///home/antigravity/solace/web/index.html#L2951-L2990), every new day initializes `bedTime: '22:45'`, `wakeTime: '07:00'`, `sleepTimesKnown: true`, and `sleepMins: 495` (8h 15m). If a user logs *only* a fall or medication via Quick Add without touching sleep, `e.checkedIn` becomes `true` and `sleepMins: 495` is counted as real sleep data in Trends and Doctor reports—artificially pulling averages toward 8h 15m.
2. **Daily-only migraine model & `isMigraineDay` heuristic:**  
   [`isMigraineDay`](file:///home/antigravity/solace/web/index.html#L3375-L3377) classifies a day as a migraine day if `migraine >= 3`, or `migraine > 0 && symptoms.length > 0`, or `Visual Aura` is selected. While pragmatic, silent migraines (aura + nausea with `migraine === 0`) are only caught if `Visual Aura` is specifically ticked, and multiple attacks on the same day cannot be separated.
3. **Fixed geolocation for barometric pressure:**  
   Open-Meteo requests in [index.html](file:///home/antigravity/solace/web/index.html#L3589-L3590) use hardcoded Birmingham coordinates (`52.48, -1.89`). Users elsewhere in the UK or abroad see inaccurate pressure readings without knowing it.
4. **Health Connect 30-day history limit:**  
   `HealthConnectHelper.kt` uses `android.permission.health.READ_SLEEP` without `PERMISSION_READ_HEALTH_DATA_HISTORY`, which caps smartwatch sleep backfill to 30 days on Android Health Connect.
5. **`localStorage` ceiling & single-profile design:**  
   All history is stored in a single `localStorage` JSON blob (typically ~5–10 MB limit in WebView) alongside a native file mirror (`solace_vault_mirror.json`). Multi-year logs with rich incident notes could eventually hit `localStorage` limits, even though the native mirror has no such cap.

### 3.2 Clinical & Security Feature Gaps
* **No MIDAS or HIT-6 disability questionnaires:** Standardised 3-month (MIDAS) or 4-week (HIT-6) scores are the universal currency for neurology referrals and CGRP/preventative treatment eligibility on the NHS.
* **No menstrual / hormonal cycle tracking:** Hormonal shifts are one of the top migraine triggers; without a simple cycle-day / period toggle, a major trigger pattern is invisible.
* **No preventative medication adherence:** Acute meds and NICE CG150 overuse warnings are tracked well, but daily preventatives (e.g., propranolol, topiramate, amitriptyline, CGRP injections) have no scheduled adherence log or efficacy timeline.
* **No app lock (PIN / Biometric):** Health, bladder/bowel, panic attack, and work-absence notes are sensitive; anyone picking up an unlocked phone can open Solace directly.
* **No automatic scheduled backups:** Backups are manual (export `.solace` / `.json` / code). If a phone is lost or reset, unsaved weeks are lost.

---

## 4. Competitive Benchmark

| Feature / Dimension | **Solace v3.2** | **Migraine Buddy** | **Bearable** | **Claru** | **N1-Headache** | **Migraine Insight** |
| :--- | :--- | :--- | :--- | :--- | :--- | :--- |
| **Logging Speed** | Fast 6-button Quick Add + separate full check-in | Guided multi-step attack wizard (slower during flare) | Very fast tap grid + custom factors | **Best-in-class:** voice-first + 1-tap attack mode | Structured daily 2-min diary | Quick pain + trigger tap |
| **Attack-Mode / Low-Glare UI** | **Excellent:** Nocturne, Ember, Warmth overlay, Quiet mode | Dark mode (standard contrast) | Dark mode | Minimal attack-mode UI | Dark mode | Basic dark mode |
| **Attack Granularity** | 1 entry per day (bucketed duration) | **Episode-based** (start/end time, pain curve) | Timestamped symptom ratings | **Episode-based** + voice notes | Daily + attack start/end | Episode-based |
| **Smartwatch Sleep Sync** | **Yes** (Health Connect stages, wakings, naps) | Automatic sleep detection (phone/wearable) | Health Connect / Apple Health | Apple Health / Health Connect | Manual / wearable sync | Manual |
| **Weather / Pressure** | Manual check, **fixed UK coords** | Auto local pressure + 48h forecast | Auto weather integration | Auto weather | Auto weather | **Core focus:** pressure shift alerts |
| **Clinical Reports** | NHS summary, PDF, 38-col CSV, **NICE CG150**, OH work log | **MIR & MIDAS** PDF reports | Doctor PDF & CSV | Summary export | **Clinician-grade** trigger/protector map | Trigger summary |
| **Trigger Correlations** | Simple % co-occurrence | Basic trigger counts | **Strong:** multi-factor correlation & lag | Emerging AI insights | **Best-in-class:** statistical risk/protector model | Pattern matching |
| **Neuro / Multi-Condition** | **Strong:** bladder, bowel, falls, PAs, epistaxis, work | Migraine-only | **Best-in-class:** arbitrary symptoms/mood/energy | Migraine-focused | Migraine-focused | Migraine-focused |
| **Privacy & Pricing** | **100% local, zero cloud, free** | Cloud account, freemium (\$8–15/mo+) | Cloud/optional local, freemium | Freemium subscription | Paid / clinician-linked | Freemium |

### Key Takeaway from Comparison
Solace **already outperforms** commercial competitors on **privacy (zero-cloud)**, **photosensitivity ergonomics**, **UK NHS/Occupational Health relevance**, and **co-occurring neurological tracking** (bladder, bowel, falls, PAs). Its main deficits are **episode-level attack timestamps**, **statistical trigger/lag correlations**, **MIDAS/HIT-6 scoring**, **localised weather alerts**, and **hands-free/widget logging**.

---

## 5. Prioritised Improvement Roadmap

### P0 — Critical Data Integrity & Onboarding Fixes (High Impact, Low–Medium Effort)
1. **Stop `blankEntry` from fabricating default sleep (`495` mins):**  
   Initialize `bedTime: null`, `wakeTime: null`, `sleepMins: null`, `sleepTimesKnown: false` until the user or Health Connect actually supplies sleep data. Only include days with recorded sleep in `avgSleepHrs` and correlation stats. *(Effort: S — 2–3 hrs)*
2. **Clean First-Run Onboarding (No Default Sample Data):**  
   Replace auto-loaded sample data with a calm 2-step welcome card (*"Your name (optional)"*, *"Start Empty"* / *"Load Demo Data"* / *"Import Backup"*). Eliminates risk of mixing demo and real medical records. *(Effort: M — 4–6 hrs)*
3. **Fix Geolocation for Barometric Pressure:**  
   Use optional browser/Android location (coarse city-level or user-entered UK postcode/lat-lon in Settings) instead of fixed `52.48, -1.89`, while keeping zero-tracking privacy. *(Effort: S — 2–3 hrs)*
4. **Add App Lock (Biometric / PIN):**  
   Use Android `BiometricPrompt` in `MainActivity.kt` (toggleable in Settings) to protect sensitive neurological, bladder/bowel, and work records. *(Effort: M — 4–6 hrs)*

### P1 — Clinical & UX Upgrades (High Impact, Medium Effort)
5. **Episode-Based Migraine Logging (`episodes[]` per day):**  
   Keep `normalizeEntry` backward-compatible, but allow multiple timestamped attacks per day (`startTime`, `endTime`, `peakSeverity`, `painZones`, `symptoms`, `medsTaken`) so Quick Add appends an episode instead of overwriting the day. *(Effort: L — 1–2 days)*
6. **MIDAS & HIT-6 Disability Questionnaires:**  
   Add a guided 5-question MIDAS / 6-question HIT-6 flow in the **Doctor** tab, auto-calculating scores and embedding them into the NHS PDF & text summary. *(Effort: M — 4–6 hrs)*
7. **Menstrual / Hormonal Cycle Toggle:**  
   Add an optional toggle in Settings (*"Track menstrual cycle"*) with a simple 1-tap period/cycle-day chip in Check-in & Quick Add, plus cycle-phase overlay in Trends. *(Effort: M — 4–6 hrs)*
8. **Preventative Medication Adherence & Streaks:**  
   Separate **Preventatives** (daily/monthly schedule + adherence %) from **Acute Relief** (NICE CG150 counter), with optional reminder support. *(Effort: M — 6–8 hrs)*
9. **Accessibility & Offline Polish:**  
   Bundle `Inter` and `Literata` `.woff2` files locally in `assets/www/fonts/`, raise minimum body/label font sizes to `>= 12px` (with a *"Large Text"* toggle), and add `role="switch"` + `aria-checked` to all custom toggles. *(Effort: S–M — 3–5 hrs)*
10. **Auto-Backup to Android Documents / Downloads:**  
    Automatically write a rolling encrypted `.solace` or JSON backup via Android `Storage Access Framework` (or app-external backups) on weekly/daily intervals. *(Effort: M — 4–6 hrs)*

### P2 — Competitive Differentiation & Polish (Medium–High Impact, Medium–Large Effort)
11. **Local Statistical Trigger & Lag Correlations:**  
    Compute relative risk / odds-ratio badges locally (e.g., *"Migraines are 2.4× more likely within 24h of <6h sleep or >6 hPa pressure drop"*), inspired by N1-Headache and Bearable—with zero cloud AI. *(Effort: M — 6–8 hrs)*
12. **Android Home-Screen Widget (1-Tap Quick Log):**  
    Add a dark-themed Android `AppWidgetProvider` with 3 buttons (*Log Migraine*, *Log Med*, *Log PA/Incident*) that deep-link straight into the corresponding Quick Add sheet. *(Effort: M–L — 1 day)*
13. **Health Connect History & HRV/Heart Rate:**  
    Request `PERMISSION_READ_HEALTH_DATA_HISTORY` for >30-day sleep backfill and optionally read resting heart rate / HRV if supported by the user's watch. *(Effort: M — 4–6 hrs)*
14. **Move Primary Persistence from `localStorage` to IndexedDB + Native Mirror:**  
    Prevents hitting the ~5–10 MB `localStorage` cap over multi-year usage while keeping `localStorage` fallback for standalone browser use. *(Effort: M — 6–8 hrs)*

---

## Summary Recommendation

If you tackle just **three items next**, the highest-value sequence is:
1. **Fix `blankEntry` default sleep values & first-run onboarding** (protects data accuracy immediately).
2. **Add episode-based attack timestamps + MIDAS/HIT-6 scoring** (elevates Solace to clinical parity with Migraine Buddy for UK neurology appointments).
3. **Add Biometric App Lock + offline-bundled fonts + ARIA/12px accessibility** (hardens privacy and flare-day usability).
