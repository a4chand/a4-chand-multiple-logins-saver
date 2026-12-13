# A4 Chand Multiple Logins Saver

Android app by **A4CHAND** that saves multiple separate logins for the same
website. Add the same website URL 4 times with 4 different names, log in once
in each entry (e.g. 4 different Gmails + OTP), and afterwards tapping an entry
opens that account already logged in. No repeated login.

## How session isolation works

A normal web page / iframe cannot isolate cookies per entry for the same
site, so this is a native Android app. Each entry owns a named Android
WebView profile via AndroidX WebKit multi-profile support:

- `WebViewFeature.MULTI_PROFILE` is checked at runtime.
- `ProfileStore.getInstance().getOrCreateProfile("entry_<id>")` creates one
  persistent profile per entry (own cookies, localStorage, cache, service
  workers).
- `WebViewCompat.setProfile(webView, profileName)` binds a freshly created
  WebView to that profile **before** any page loads.
- Deleting an entry deletes its profile; "Clear login session" clears only
  that entry's cookies + web storage.
- If the phone's Android System WebView is too old to support multi-profile,
  the app shows a clear warning instead of silently sharing one session, and
  tells the user to update Android System WebView / Chrome from Play Store.

The app itself stores only entry names + URLs locally (SharedPreferences).
No passwords are stored by the app; sessions live in each WebView profile.
Nothing is sent to any server.

## Features

- Home list with A4CHAND horror-skull logo, big **＋ Add Login** button.
- Add entry: any name + paste URL from Chrome (`https://` auto-added).
- Tap entry → opens in its own isolated WebView (JavaScript, DOM storage,
  third-party cookies, file upload, downloads, popups in same profile).
- Back button walks WebView history first, then returns home. Reload and
  menu (home URL, copy URL, open in Chrome, clear session) in the top bar.
- Long-press / ⋮ per entry: Open, Edit name/URL, Clear login session
  (that entry only), Delete entry (also deletes its saved login).
- External links (`tel:`, `mailto:`, `intent://`, WhatsApp, etc.) open in
  the matching app.

## Requirements

- Android 8.0 (API 26) or newer.
- Up-to-date Android System WebView / Chrome for multi-profile support.
- Note: some sites' "Sign in with Google" OAuth button may be blocked by
  Google inside WebViews. Logging in with Gmail + OTP on the website itself
  works. If a site forces Google OAuth only, that login may not complete
  inside the app.

## Install

1. Download `A4-Chand-Multiple-Logins-Saver.apk` (from `web/` in this repo,
   or from the live Railway download page).
2. Open the file and tap **Install**.
3. If Android asks, allow **"Install unknown apps"** for your browser/file
   manager, then go back and install.
4. Open the app → ＋ Add Login → name + paste URL → Save & Open → log in once.

## Build

Option A — Gradle (Android Studio / CLI):

```bash
./gradlew assembleDebug   # or open the project in Android Studio
```

Option B — manual script (JDK 17 + Android SDK platform 34 / build-tools 34,
no Gradle):

```bash
JAVA_HOME=/path/to/jdk17 ANDROID_HOME=/path/to/sdk ./scripts/build-apk.sh
```

The signing keystore is **not** in this repo (see `.gitignore`). Keep the
keystore that signed the installed APK safe and private: updates must use
the same key, otherwise Android refuses the update and uninstalling would
erase all saved logins.

## Download page (Railway)

`web/` contains a static download/landing page (`index.html`, `logo.png`,
and the APK) plus a tiny dependency-free Node static server
(`web/server.js`). The root `Dockerfile` + `railway.json` deploy it on
Railway as-is: create a Railway project from this GitHub repo and it serves
the page with the APK download button. The login isolation itself stays in
the Android app — the web page only delivers the APK.
