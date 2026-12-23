# Glass 27 for Android

Java home screen for Android 6.0+ (API 23). One universal APK, including 32-bit ARM devices like the Redmi 10A. No NDK, network permission, or third-party widget access. The clock and battery are built-in panels. Translucent gradient layers show the existing wallpaper without a live blur pass.

## Install

1. Sign in to GitHub. Open [Glass 27 APK runs](https://github.com/zerobore/Glass-launcher/actions/workflows/android.yml), select a successful run and download **Glass27-debug** under Artifacts. Extract the ZIP.
2. Open `Glass27-debug.apk` on the phone and allow the installer for that source if prompted. Debug builds are for testing. Fresh CI runners may generate different debug keys. If Android refuses an update due to mismatched signatures, switch back to the system launcher, uninstall the previous debug build, then install the new one. This resets the dock.
3. Open **Glass 27** to preview it. Tap **Set home** and select **Glass 27**. On MIUI you may need Settings → Apps → Manage apps → ⋮ → Default apps → Launcher. Choose **System launcher** there to switch back. Some MIUI versions require button navigation with third-party launchers.

## Smoke test on Redmi 10A

- Swipe across alphabetical pages, search by part of a label and tap a result. Keyboard Search opens the first match. Back clears search or returns to page one.
- Open four apps and check the floating dock remembers them after a restart. Before first use it fills empty places alphabetically.
- Check 12/24-hour time and the battery percentage while connecting a charger. On short screens the panels and dock hide to leave space for search results.
- Press Home from another app and confirm Glass 27 appears. Check that installed and removed apps are reflected when returning home.

## Build

Use JDK 17, Gradle 8.9, Android SDK platform 35 and Build Tools 34.0.0. Run `gradle :app:assembleDebug` at the repository root. The output is `app/build/outputs/apk/debug/app-debug.apk`. CI installs Gradle directly; no wrapper or binary JAR is committed. Every push triggers a build, and Actions also supports Run workflow. Successful artifacts are retained for 30 days subject to repository policy.
