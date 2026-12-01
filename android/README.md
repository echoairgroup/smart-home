# Haven Android

Haven is a native Android smart-home app for phones, including the Nothing Phone 3a. The Android app is the product; the old root-level web/PWA files are preserved as legacy and are not used by this build.

## Stack
- Kotlin 2.2.21 and Jetpack Compose
- Android Gradle Plugin 8.11.1, Gradle 8.13, compile/target SDK 36
- Supabase Auth and Postgres, reusing the existing RLS-protected household tables
- Home Assistant REST API for real local/cloud device control
- Android Keystore AES-GCM encryption for the Home Assistant access token

## Build
Open android/ in Android Studio with JDK 17 or newer. To build on Windows PowerShell, run:

    .\gradlew.bat :app:assembleDebug

The debug APK is written to app/build/outputs/apk/debug/app-debug.apk. GitHub Actions also builds and publishes the APK as an artifact.

## First launch
1. Sign in with an existing Haven account or create one.
2. Create a household, or join with an invitation code.
3. Add rooms and an inventory of devices.
4. To control live devices, add a Home Assistant server address and a long-lived access token in More > Home Assistant.

The Home Assistant token is stored only on the phone and encrypted with Android Keystore. It is not written to Supabase.

## Integration behaviour
- Devices added to inventory are not represented as connected or controllable.
- Live Home Assistant lights, switches, fans and input booleans can be switched on/off.
- Media players expose play/pause and volume controls; covers expose open/stop/close; climate entities expose target temperature controls.
- Home Assistant scenes and automations can be activated from Routines.
- Saved routine ideas are explicitly drafts. They do not run on their own.
- The Samsung TV can be controlled when it is exposed through a configured Home Assistant integration. Direct TV pairing is not claimed in this release.

## Privacy and security
- Supabase requests use the project's public publishable key and authenticated sessions; existing Row Level Security policies protect household data.
- No service-role key or database password is included.
- Home Assistant credentials are encrypted locally with an Android Keystore AES-GCM key.
- The app targets API 36 so it can build with the currently published Android SDK platform while remaining compatible with Android 17 phones.
