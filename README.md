# Habit Tracker (Android) - v2.2.0

**Creator:** Vamsi  
**Email:** mvamsianil@gmail.com  

Habit Tracker is a lightweight, privacy-focused screen-time management and **history tracking** app designed for Android 10+. 

Shows how you use your phone: screen time, unlocks, app opens, hourly or 7/30-day charts, advanced insights (busiest hour, average session, late-night use, longest session), and a per-app usage breakdown. Everything stays strictly on your device. The app has no internet permission.

---

## Version History & Release Notes

### v2.2.0 (Current)
- **Refined Settings Menu:** 
  - Cleaned up option buttons (removed A-E prefixes for a polished look).
  - Replaced bottom "Close" button with a top-right **"✕"** close button on the same level as the "Settings" title.
  - Renamed "Settings Menu" title to **"Settings"**.
- **Contact Email Update:** Updated developer contact email to `mvamsianil@gmail.com`.
- **Clean Versioned APK Build:** Every APK build automatically outputs as `HabitTracker-v2.2.0.apk`.

### v2.1.0
- **Settings Gear Icon:** Clean settings gear icon (⚙) on the right side of the main header.
- **App Creator Details:** Creator name and contact email added to the version & settings menu.
- **Custom App Icon:** Premium app icon featuring vibrant **Red**, **Green**, **Blue**, and **Violet** tracker rings with a clock hand on a deep black background.
- **Header Update:** Main screen header updated to **HABIT TRACKER**.

### v2.0.0
- **Home-Screen Widget:** Track your daily screen time and unlocks instantly right from your home screen.
- **App Exclusions:** Easily exclude non-distracting apps (such as Maps, Music/Spotify, and Phone) from your total screen time and rankings.
- **History Tracker & Weekly/Monthly Trends:** Persistent local history storage that bypasses Android's default 10-day usage stats limitation, calculating percentage trends vs the previous week (e.g. `↓ 18% vs previous week`).
- **Weekly Report Notifications:** Automated Sunday summary notifications and in-app weekly summary cards.
- **Light & Dark Theme:** Switch seamlessly between light and dark themes in settings.
- **Settings PIN Lock:** Protect your settings and usage rules with a 4-digit PIN lock.

---

## Build the APK

1. Install Android Studio (any 2024.2+ version).
2. File → Open → pick this `HabitTracker` folder. Let Gradle sync.
3. Build → Build App Bundle(s) / APK(s) → **Build APK(s)**.
4. The generated APK will be output cleanly as `app/build/outputs/apk/debug/HabitTracker-v2.2.0.apk`.

Command line instead: `./gradlew assembleDebug` (needs `ANDROID_HOME` set to your SDK path).

## Install and use

1. Copy the APK to your phone and open it (allow "Install unknown apps" when asked).
2. Open **Habit Tracker** → tap **Open Usage Access settings** → turn it on for Habit Tracker.
3. Go back to the app. Switch between **Today**, **Last 7 days**, and **Last 30 days**.

Requires Android 10 or newer.

## How it works

`UsageAnalyzer.kt` reads raw `UsageEvents` (activity resumed/paused, screen off, keyguard hidden)
and rebuilds foreground sessions itself, which is more accurate than pre-summed
`UsageStats` buckets. The home-screen launcher and System UI are excluded.
Moving between screens of the same app within 3 seconds isn't counted as a new open.
