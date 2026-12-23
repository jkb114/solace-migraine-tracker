# Auto-Publish to Google Play via GitHub Actions

The workflow at [`.github/workflows/play-store-release.yml`](../.github/workflows/play-store-release.yml) automatically verifies `web/index.html`, builds a signed `.aab` (`gradle bundleRelease`), and uploads it to your **Google Play Console**.

---

## 1. One-Time Google Play Console & Service Account Setup

1. Open **Google Cloud Console** (linked to your Play Console account) and create a project (or select an existing one).
2. Enable the **Google Play Android Developer API** (`androidpublisher.googleapis.com`).
3. Go to **IAM & Admin → Service Accounts → Create Service Account** (e.g. `solace-play-deployer`), create a **JSON key**, and download the `.json` file.
4. In **Google Play Console → Users and permissions → Invite new users**:
   * Paste the Service Account's `client_email` (looks like `solace-play-deployer@....iam.gserviceaccount.com`).
   * Grant **App access** for `Solace` (`uk.solace.tracker`) with **Releases** permissions (*Release to production, exclude devices, and use Play App Signing* + *Release apps to testing tracks*).

---

## 2. Add 5 Secrets to GitHub

In your GitHub repository, go to **Settings → Secrets and variables → Actions → New repository secret** and add:

| Secret Name | Value |
| :--- | :--- |
| `PLAY_STORE_SERVICE_ACCOUNT_JSON` | Full contents of the Service Account `.json` key file |
| `ANDROID_KEYSTORE_BASE64` | Base64 string of your `.jks` release keystore (see below) |
| `SOLACE_KEYSTORE_PASS` | Your keystore store password |
| `SOLACE_KEY_ALIAS` | Your keystore key alias |
| `SOLACE_KEY_PASS` | Your keystore key password |

To get `ANDROID_KEYSTORE_BASE64` on Linux/macOS:
```bash
base64 -w 0 android/keystore/solace-release.jks
```

---

## 3. Triggering a Release

> **Important:** Always increment `versionCode` in `android/app/build.gradle.kts` before publishing—Google Play rejects duplicate `versionCode` uploads.

* **Manual trigger (recommended for testing tracks):**  
  Go to **GitHub → Actions → Build & Publish to Google Play → Run workflow**, choose the track (`internal`, `alpha`, `beta`, or `production`) and status (`completed` or `draft`), and click **Run workflow**.
* **Tag trigger:**  
  Push a tag like `v0.1.3` (`git tag v0.1.3 && git push origin v0.1.3`) to automatically build and upload to `alpha` (Closed Testing).
