# Haven for Android

Haven is a native Android smart-home companion, designed first for the Nothing Phone 3a. It uses Kotlin and Jetpack Compose and connects to the existing Haven Supabase project.

## Android-only direction

The Android app is the product. The previous browser dashboard is not part of this Android branch. The existing Supabase schema is preserved so household data and access rules remain compatible.

## Features in this native build

- Native dark interface with a soft lime accent, designed for one-handed phone use.
- Supabase email/password sign-up, sign-in and persistent sessions.
- Household creation and one-time invitation-code joining.
- Household roles: owner, admin, family and guest.
- Room creation and deletion, with devices grouped by room.
- Device inventory with category, manufacturer, room assignment and explicit connection status.
- Automation rules saved as drafts (not falsely reported as running).
- Manual household presence (home/away), with no GPS tracking.
- Activity history and actual energy readings, when a real source has populated them.
- Current weather from Open-Meteo for the configured Heino area.
- Profile display-name editing and sign-out.
- Clear loading, error and empty states.

## Device integration status

This first native build does not claim to control devices that have not been paired through a real integration. The known Samsung QE43Q67DAUXXN TV remains an inventory item until a supported local controller is connected. No device status, energy value or automation execution is fabricated.

The app keeps the existing free Supabase backend. It does not embed a service-role key. Only the project's public publishable key is used by the Android client.

## Build

Requirements:
- Android Studio with Android 17 SDK preview (API 37).
- JDK 21 (JDK 17+ is required by the Android toolchain).
- Gradle 9.8.2.

Open this repository as an Android project in Android Studio and allow Gradle sync. The GitHub Actions workflow builds a debug APK on pushes and pull requests and publishes it as an artifact.

For local builds, run the assembleDebug task from Android Studio or with Gradle 9.8.2 installed:

    gradle --no-daemon assembleDebug

The APK is written to app/build/outputs/apk/debug/app-debug.apk.

## Supabase configuration

The project URL and publishable key can be overridden with Gradle properties, environment variables, or local.properties. Defaults point to the existing Haven project and its public publishable key.

For local overrides, create local.properties (never commit it):

    SUPABASE_URL=https://YOUR_PROJECT_REF.supabase.co
    SUPABASE_PUBLISHABLE_KEY=sb_publishable_...

The existing supabase/schema.sql remains the source of truth for the database. This native app does not require a schema migration for the features above.

## CI

GitHub Actions builds a debug APK and publishes it as a workflow artifact. CI uses only the public publishable key and does not need a privileged Supabase secret.
