# Privacy Policy for Solace — Migraine & Neurological Tracker

**Effective Date:** 22 December 2026  
**App Package:** `uk.solace.tracker`  
**Contact:** See the Solace repository or developer contact listed on Google Play.

---

## 1. Overview & Zero-Cloud Commitment

Solace is a **100% on-device personal health diary** designed for tracking migraines, sleep, neurological symptoms, medications, and work absences.

* **No User Accounts:** Solace does not require registration, login, email, or phone numbers.
* **No Cloud Servers:** We do not operate any backend servers. Your symptom logs, notes, and clinical summaries never leave your device unless you explicitly export or share them yourself.
* **No Ads or Analytics:** Solace contains zero advertising SDKs, zero third-party analytics, and zero behavioural tracking.

---

## 2. Data Stored Locally on Your Device

All information you enter in Solace is stored locally in your device's private app storage (`localStorage` and an app-private mirror file):

* **Diary & Clinical Entries:** Headache severity, timestamped episodes, pain locations, symptoms, triggers, medications, preventative adherence, MIDAS/HIT-6 scores, neurological incident counts, optional menstrual cycle tags, and work absence notes.
* **Optional Profile Details:** An optional first name and GP/Neurologist name used only to personalise greetings and exported PDF/text summaries.
* **Backups:** If you enable Automatic Rolling Backups, encrypted or JSON snapshots are written only to your device's app Documents directory or a folder you explicitly choose via Android's Storage Access Framework.

---

## 3. Google Health Connect (Sleep Data)

If you choose to connect **Android Health Connect**, Solace requests **read-only** access to:

* `android.permission.health.READ_SLEEP` (Sleep sessions, bedtime/wake-up times, sleep stages, and night wakings).

**How Health Connect data is used:**
* Used strictly to display your sleep duration, sleep stages, and sleep-vs-migraine trends inside Solace on your device.
* **Limited Use Compliance:** Health Connect data is never transmitted to our servers, never shared with third parties, never sold, and never used for advertising or profiling.
* You can revoke Solace's Health Connect permission at any time in **Android Settings → Health Connect → App permissions**.

---

## 4. Optional Weather / Barometric Pressure Check

If you tap the **Barometric Pressure** check or configure a location in Settings:

* Solace queries the public **Open-Meteo** API (`api.open-meteo.com` / `geocoding-api.open-meteo.com`) using only your chosen city/postcode or coarse coordinates (rounded to 2 decimal places).
* No personal identifiers, device IDs, or health logs are ever included in weather requests.

---

## 5. Security & Data Deletion

* **App Lock:** You may enable Biometric / Device PIN Lock in **Settings → Privacy & App Lock** to protect access to the app.
* **Encrypted Exports:** Manual `.solace` backups can be protected with AES-256-GCM passphrase encryption.
* **Deletion:** You can delete all local data at any time via **Settings → Vault Maintenance → Reset All Logs**, or by uninstalling the app.

---

## 6. Medical Disclaimer

Solace is a personal symptom diary for informational purposes only. It is **not a medical device** and does not provide medical advice, diagnosis, or treatment. Always seek the advice of your GP, neurologist, or emergency services (NHS 111 / 999) for medical concerns.

---

## 7. Changes to This Policy

If this policy is updated in a future release, the updated version and effective date will be published at this URL and inside the repository.
