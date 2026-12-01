# Haven Android

Native Android smart-home app for phones, including Nothing Phone 3a. The Android project is the supported app; old root-level web files are preserved as legacy and are not used by this build.

## Stack
- Kotlin 2.4.21, Jetpack Compose and Android SDK 37
- Supabase Auth/Postgres using the existing RLS-protected household tables
- Home Assistant REST API for real device control
- Android Keystore AES-GCM encryption for Home Assistant credentials

## Build
Open android/ in Android Studio with JDK 17 or newer. The debug APK output is app/build/outputs/apk/debug/app-debug.apk. GitHub Actions builds and uploads the APK as an artifact.

## First launch
1. Sign in or create a Haven account.
2. Create a household, or join with an invitation code.
3. Add rooms and an inventory of devices.
4. Add a Home Assistant server URL and long-lived access token in More to enable live control.

The Home Assistant token is stored only on the phone and encrypted with Android Keystore, not in Supabase. On Android 17, the app requests local-network access when connecting to a local Home Assistant host.

## Device behaviour
- Inventory records are not shown as connected or controllable.
- Live Home Assistant lights, switches, fans and input booleans can be switched on/off.
- Home Assistant scenes and automations can be activated from Routines.
- Saved routine ideas are drafts and do not run by themselves.
- The Samsung TV can be controlled when it is exposed through Home Assistant; direct pairing is not claimed in this release.
