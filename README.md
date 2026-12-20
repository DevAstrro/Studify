# Studify

A private, local-first Android study timer with persistent study sessions, daily totals, and optional distraction blocking.

## Build

Open the project in Android Studio or run `./gradlew assembleDebug`.

GitHub Actions builds the debug APK on pushes and pull requests to `main`.

## App blocking

Enable Studify's Accessibility Service and Notification Access in Android Settings. Android may restrict background activity launches on some versions; app blocking is best-effort and is not a tamper-proof device lock.
