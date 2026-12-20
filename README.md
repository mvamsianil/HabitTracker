# Habit Tracker (Android)

Shows how you use your phone: screen time, unlocks, app opens, an hourly or 7‑day chart,
insights (busiest hour, average session, late‑night use, longest session), and a per‑app list.
Everything stays on the phone. The app has no internet permission.

## Build the APK

1. Install Android Studio (any 2024.2+ version).
2. File → Open → pick this `HabitTracker` folder. Let Gradle sync (it downloads the SDK 34 parts it needs).
3. Build → Build App Bundle(s) / APK(s) → **Build APK(s)**.
4. The file is at `app/build/outputs/apk/debug/app-debug.apk`.

Command line instead: `./gradlew assembleDebug` (needs `ANDROID_HOME` set to your SDK path).

## Install and use

1. Copy the APK to your phone and open it (allow "Install unknown apps" for your file manager when asked).
2. Open **Habit Tracker** → tap **Open Usage Access settings** → turn it on for Habit Tracker.
3. Go back to the app. Switch between **Today** and **Last 7 days**.

Requires Android 10 or newer. Android keeps detailed usage events for about 7–10 days,
so that's the furthest back the app can see.

## How it works

`UsageAnalyzer.kt` reads raw `UsageEvents` (activity resumed/paused, screen off, keyguard hidden)
and rebuilds foreground sessions itself, which is more accurate than the pre‑summed
`UsageStats` buckets. The home‑screen launcher and System UI are excluded.
Moving between screens of the same app within 3 seconds isn't counted as a new open.
