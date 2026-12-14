# Wetin Dey for Android: build the APK on GitHub

This repo builds the Wetin Dey Android app on GitHub's free cloud computers. **You don't install anything on your PC.**

- `wetindey.patch`: every Wetin Dey change to Telegram's open-source app (name, logo, brand colour #3D8D19, Hub tab, light mode, in-app browser, offline pop-up, push notifications).
- `.github/workflows/build-wetindey.yml`: the build recipe. It downloads Telegram's code (version 13.4.6), applies the patch and builds the app.

> **Why not expo.dev?** Expo (EAS Build) builds React Native / Expo apps. Wetin Dey is a native Java/C++ Android app (Telegram's code), which Expo cannot build. GitHub Actions can, for free.

---

## Step 1: Create the GitHub repo (5 minutes)

1. Sign in at **github.com**. Create a free account if you don't have one.
2. Click **+** (top right) → **New repository**.
   - Name: `wetindey-android`
   - Choose **Public**. Public repos get faster free build machines and unlimited build minutes, and Telegram's licence (GPL) requires the source to be public anyway. Your keys stay private as *secrets*; they are never in the code.
   - Tick **Add a README file**, then click **Create repository**.
3. In the new repo, click **Add file → Upload files**. Drag in **everything from this folder**: `wetindey.patch`, `README.md`, `play-store-icon-512.png` and the **`.github` folder**. Then click **Commit changes**.
   - Windows hides folders that start with a dot. If `.github` doesn't upload, create the file by hand instead: **Add file → Create new file**, type the name `.github/workflows/build-wetindey.yml` (the slashes make the folders), paste the contents of `build-wetindey.yml` (a copy sits next to this README), then click **Commit changes**.

## Step 2: Add your secret keys (3 minutes)

In the repo: **Settings → Secrets and variables → Actions → New repository secret**. Add:

| Name | Value |
|---|---|
| `WD_APP_ID` | your Telegram api_id (e.g. `14866`) |
| `WD_APP_HASH` | your Telegram api_hash |

Optional, and can be added later:

| Name | Value | Needed for |
|---|---|---|
| `GOOGLE_SERVICES_JSON` | open `google-services.json` from Firebase in Notepad, copy **all** of it and paste | push notifications from your admin dashboard |
| `KEYSTORE_BASE64`, `KEYSTORE_PASSWORD`, `KEY_ALIAS`, `KEY_PASSWORD` | your own signing key (see Step 5) | uploading to Google Play |

Secrets can't be read back by anyone, not even you. GitHub only hands them to the build.

## Step 3: Build the test APK

1. Open the **Actions** tab. If GitHub asks, click **I understand my workflows, go ahead and enable them**.
2. Click **Build Wetin Dey** on the left, then **Run workflow** (right side):
   - **What to build:** `Test APK (debug)`
   - **Phone types:** `Modern phones only (arm64)`. This is the fastest build and works on almost every phone from 2017 on.
3. Click the green **Run workflow** button. A yellow dot means it's building.
4. **The first build takes about 1½–4 hours.** It compiles all the video, call and encryption code. Later builds are faster.
5. When the dot turns into a green ✓, open the run, scroll to **Artifacts** and download **WetinDey-…**. It's a zip with the APK inside.

A red ✗ means the build stopped. Open the failed step, copy the last ~100 lines and send them to me for a fix.

## Step 4: Install it on your phone

1. Unzip the download and copy `WetinDey-…-debug.apk` to your phone (WhatsApp it to yourself, use Google Drive, or a USB cable).
2. Tap the APK. Android asks to **allow installing from this source**: allow it, then tap **Install**.
3. It installs as **"Wetin Dey Beta"** next to any other version.
4. Sign in with your phone number and test. The guide's checklist (`WETINDEY-BUILD.md`) lists what to try.

For a smaller, faster APK to share with testers, run the workflow again with **Release APK (smaller, faster)**.

## Step 5: Google Play (when testing is done)

1. **Make your own upload key once.** You need Java's `keytool`, which comes with Android Studio, or install Temurin JDK 17 from adoptium.net. Then run in PowerShell:
   ```powershell
   keytool -genkeypair -v -keystore wetindey.keystore -alias wetindey -keyalg RSA -keysize 4096 -validity 10000
   [Convert]::ToBase64String([IO.File]::ReadAllBytes("wetindey.keystore")) | Set-Clipboard
   ```
   The second line copies the key as text. Paste it as the `KEYSTORE_BASE64` secret, then add `KEYSTORE_PASSWORD`, `KEY_ALIAS` (`wetindey`) and `KEY_PASSWORD`.
   **Back up `wetindey.keystore` and its passwords somewhere safe. If you lose them, you can never update the app.**
2. Run the workflow with **What to build: Play Store bundle (.aab)** and **Phone types: All Android phones**.
3. In Play Console → your app, check **App integrity** first, as `WETINDEY-BUILD.md` explains. You need Play App Signing to keep the old listing.
4. The store description must say the app uses the Telegram API and is part of the Telegram ecosystem.

## Updating later

When you get a new `wetindey.patch` from me, open the file in the repo, click ✏ (edit) or **Add file → Upload files**, replace it, commit, and run the workflow again.

---
Proudly powered by Wetin Dey · https://wetindey.space
