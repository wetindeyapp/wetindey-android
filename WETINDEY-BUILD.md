# Wetin Dey 5 — Android build guide

Wetin Dey 5 is built from the official Telegram for Android source (version 13.4.6, commit `4a0740dc2a41e53bbb563eee9dafdcf3999bb8d7`).
This folder holds **only the files that changed**, plus `wetindey.patch` with the same changes.

## What the changes do

| Change | Files |
|---|---|
| Your own Telegram API ID, read from `local.properties` (never in the code) | `TMessagesProj/build.gradle`, `BuildVars.java` |
| Package `com.wWetinDey`, version 5.0.0 (version code above the old Play build) | `gradle.properties` |
| Name "Wetin Dey" everywhere the app shows its name | `res/values/strings.xml`, `LocaleController.java` |
| New **Hub** tab in the glass tab bar (Chats · Calls/Settings · Hub · Profile) | `MainTabsActivity.java`, new `HubActivity.java` |
| Hub shows your wetindey.space/wetindeyapp page: banners, news & blog, Discover, Meet, Code Academy, data meter | `HubActivity.java` |
| Push notifications from your admin dashboard (topic `wetindey_all`) | new `WetinDey.java`, `GcmPushListenerService.java`, `PushListenerController.java` |
| Brand green #3D8D19 default theme (light), lighter green accent (dark) | `assets/bluebubbles.attheme`, `Theme.java` |
| Fork settings required by Telegram: no Play billing, no passkeys, no SafetyNet key | `BuildVars.java` |
| **Light mode by default** (Dark mode in Settings → Appearance); the Hub follows the app's mode | `Theme.java`, `HubActivity.java` |
| **Links open in the built-in browser** instead of Chrome (users can change it in Settings → Chat settings → Web browser) | `MessagesController.java` |
| **"Proudly powered by Wetin Dey"** at the bottom of Settings, opening wetindey.space (long-press for the debug menu) | `SettingsActivity.java` |
| **"You're offline" pop-up** when there's no network for 4 s; it closes itself when the network is back | new `WetinDeyNetworkDialog.java`, `LaunchActivity.java` |
| App icon made from the company logo mark (striped W and eye) inside a chat bubble | `res/mipmap-*`, `res/drawable-*/notification.webp` |
| GitHub build of the APK / Play bundle | separate folder `github-build-repo/` (see its README) |

There are **no ad SDKs**: Telegram's source has none, and the old AppsGeyser ads, trackers and extra permissions are gone.

## 1. Get the source

```bash
git clone --recursive --shallow-submodules https://github.com/DrKLO/Telegram.git WetinDey
cd WetinDey
git checkout 4a0740dc2a41e53bbb563eee9dafdcf3999bb8d7
```

If Telegram has released a newer version since, `git checkout` may need `git fetch --depth 1 origin 4a0740dc2a41e53bbb563eee9dafdcf3999bb8d7` first.

## 2. Apply the Wetin Dey changes

Either:

```bash
git apply wetindey.patch
```

or copy every file from this folder into the same place in `WetinDey/`, replacing the originals.

## 3. Your secrets (never commit these)

Create `WetinDey/local.properties` (Git already ignores it):

```properties
sdk.dir=C\:\\Users\\YOU\\AppData\\Local\\Android\\Sdk
WD_APP_ID=14866
WD_APP_HASH=your_api_hash_from_my.telegram.org
```

Treat the api_hash like a password: keep it out of GitHub, screenshots and shared chats.

## 4. Firebase (free: chat pushes and dashboard notifications)

1. Go to https://console.firebase.google.com → **Add project** → "Wetin Dey".
2. Add an **Android app** with package `com.wWetinDey`, and a second one with `com.wWetinDey.beta` (used by debug builds).
3. Download `google-services.json` and replace `WetinDey/TMessagesProj_App/google-services.json`.
4. Under **Project settings → Service accounts → Generate new private key**, download the JSON. It goes on your server for the admin dashboard (see the Hub README), **not** into the app.

## 5. Signing key

Create your own upload key once and keep it safe. If you lose it, you can't publish updates.

```bash
keytool -genkeypair -v -keystore release.keystore -alias wetindey -keyalg RSA -keysize 4096 -validity 10000
```

Put `release.keystore` in `WetinDey/TMessagesProj/config/` and, **on your machine only**, set in `gradle.properties`:

```properties
RELEASE_KEY_ALIAS=wetindey
RELEASE_KEY_PASSWORD=your_key_password
RELEASE_STORE_PASSWORD=your_store_password
```

## 6. Build

The native code (FFmpeg, video and voice codecs) is heavy. The most reliable route on Windows is **Docker Desktop**, using the Dockerfile that ships with the source.

```powershell
cd WetinDey
docker build -t wetindey-build .

# Play Store bundle (.aab), ~30–60 min on the first run
docker run --rm -v "${PWD}:/home/source" wetindey-build bash -c "cp -R /home/source/. /home/gradle && cd /home/gradle && gradle :TMessagesProj_App:bundleBundleAfatRelease && mkdir -p /home/source/out && cp -R TMessagesProj_App/build/outputs/bundle/. /home/source/out/"

# Test APK for your own phone
docker run --rm -v "${PWD}:/home/source" wetindey-build bash -c "cp -R /home/source/. /home/gradle && cd /home/gradle && gradle :TMessagesProj_App:assembleAfatDebug && mkdir -p /home/source/out && cp -R TMessagesProj_App/build/outputs/apk/. /home/source/out/"
```

Alternatively, open the folder in **Android Studio** (open, don't import) with SDK 36 and NDK 27.2.12479018 installed, and build `TMessagesProj_App`.

**Size:** upload the `.aab`, not an APK. Google Play then sends each phone only its own processor's code and screen-density images. The test APK holds every processor type, so it is much bigger than what users download.

## 6b. Easiest: build on GitHub (nothing to install)

Use the **`github-build-repo/`** folder from this delivery and follow its `README.md`, step by step. GitHub downloads Telegram's code, applies `wetindey.patch` and builds the test APK or the Play Store bundle for you.

## 7. Google Play

- **Keep the same listing:** Play Console → your app → **Test and release → App integrity**.
  - If *Play App Signing* is on: use **Request upload key reset**, giving the certificate from `keytool -export -rfc -keystore release.keystore -alias wetindey -file upload_cert.pem`. After Google approves, upload the `.aab` as an update.
  - If it is off: Google can't accept your key for the old AppsGeyser-signed app. Publish as a new app: change `APP_PACKAGE` (e.g. `com.wetindey.messenger`), add that package in Firebase, and tell old users in the old app's description.
- **Store description must say** the app uses the Telegram API and is part of the Telegram ecosystem (Telegram's API terms).
- **Data safety form:** the app no longer contains ad or tracking SDKs. Declare Firebase Cloud Messaging.
- **Publish your source** (Telegram's code is GPL v2): push the patched project to a public GitHub repo **without** `local.properties`, your keystore, `google-services.json` or the gradle.properties passwords.

## 8. Test before release

- [ ] Sign in with a phone number; chats, voice and video calls, groups and channels work
- [ ] Hub tab loads, banners rotate, a banner tap opens the advertiser's link
- [ ] Meet opens Google Meet; Code Academy opens wetindey.space
- [ ] A Discover entry such as `https://t.me/wetindeyapp` opens inside Wetin Dey
- [ ] "Data wey I don use" shows MB and Naira after you set your price per GB
- [ ] Send a test notification from the admin dashboard → it arrives with the app open and with it closed
- [ ] **Chat message notifications arrive with the app closed.** Telegram's own push for third-party apps can behave differently from the official app. If messages only arrive when the app is open, turn on **Settings → Notifications and Sounds → Keep-Alive Service** and **Background Connection**, and tell me so we can make that the default.

## Known leftovers (cosmetic)

- **Settings → Appearance → App icon** still offers Telegram's alternative icons (Vintage, Aqua, …). Telegram asks forks not to use its logo, so hide that picker or replace those icons before release.
- Some help texts still mention "Telegram" (for example "Telegram needs access to your camera"). That is acceptable, since users must know the app is part of the Telegram ecosystem.

## Changing the Hub address or push topic

Edit `TMessagesProj/src/main/java/org/telegram/messenger/WetinDey.java`:
`HUB_URL`, `HUB_HOST`, `HUB_PATH` and `PUSH_TOPIC`. The topic must match **Push topic** in the dashboard's Settings.
