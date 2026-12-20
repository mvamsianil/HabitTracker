# Habit Tracker (Android) - v2.3.0

**Creator:** Vamsi  
**Email:** mvamsianil@gmail.com  

Habit Tracker is a lightweight, privacy-focused screen-time management and **history tracking** app designed for Android 10+. 

Shows how you use your phone: screen time, unlocks, app opens, hourly or 7/30-day charts, advanced insights (busiest hour, average session, late-night use, longest session), and a per-app usage breakdown. Everything stays strictly on your device. The app has no internet permission.

---

## Version History & Release Notes

### v2.3.0 (Current)
- **INSIGHTS & APPS Tabs:** Added dedicated tabs for Insights and Apps breakdown. Only one view loads at a time, with **INSIGHTS** set as the default view.
- **Dedicated Settings Page:** Settings now opens in a brand new activity page with a clear **Back button** (`← Back`) returning home, housing all preferences, creator info, and tools.
- **Header Divider Line:** Added a clean horizontal divider line right below the main header (`HABIT TRACKER` + ⚙ Settings icon).
- **Report Download/Export:** Added a feature to download and export your weekly usage report as a text file (`HabitTracker_Report.txt`).
- **Professional 3D App Icon:** Upgraded to a gorgeous 3D-effect app icon featuring multi-colored Red, Green, Blue, and Violet segments with a clock emblem on a glossy black background.
- **Clean Versioned APK Build:** Every APK build automatically outputs as `HabitTracker-v2.3.0.apk`.

### v2.2.0
- **Refined Settings Menu:** Removed A-E prefixes from options and added a top-right **"✕"** close button on the settings popup.
- **Contact Email:** Updated developer contact to `mvamsianil@gmail.com`.

### v2.1.0
- **Settings Gear Icon:** Clean settings gear icon (⚙) on the right side of the main header.
- **App Creator Details:** Creator name and contact email added.
- **Header Update:** Main screen header updated to **HABIT TRACKER**.

### v2.0.0
- **Home-Screen Widget:** Track your daily screen time and unlocks instantly right from your home screen.
- **App Exclusions:** Easily exclude non-distracting apps (such as Maps, Music/Spotify, and Phone) from your total screen time and rankings.
- **History Tracker & Weekly/Monthly Trends:** Persistent local history storage that bypasses Android's default 10-day usage stats limitation, calculating percentage trends vs the previous week.
- **Weekly Report Notifications:** Automated Sunday summary notifications and in-app weekly summary cards.
- **Light & Dark Theme:** Switch seamlessly between light and dark themes.
- **Settings PIN Lock:** Protect your settings and usage rules with a 4-digit PIN.

---

## Build the APK

1. Install Android Studio (any 2024.2+ version).
2. File → Open → pick this `HabitTracker` folder. Let Gradle sync.
3. Build → Build App Bundle(s) / APK(s) → **Build APK(s)**.
4. The generated APK will be output cleanly as `app/build/outputs/apk/debug/HabitTracker-v2.3.0.apk`.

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
