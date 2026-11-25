# Juke Bar Remote

Kotlin + Jetpack Compose remote for the Zebronics ZEB-JUKE BAR 9400 PRO DOLBY, using only standard
Android Bluetooth audio features. No extra hardware.

## Build the APK

**Android Studio:** open this folder, let Gradle sync, then Build > Build Bundle(s) / APK(s) > Build APK(s).
Output: `app/build/outputs/apk/debug/app-debug.apk`

**Command line** (JDK 17 and Android SDK platform 35 installed):

    ./gradlew assembleDebug

**GitHub Actions:** push this folder to a GitHub repo. The workflow in `.github/workflows/build-apk.yml`
builds the APK and attaches it to the run as `JukeBarRemote-debug-apk`.

Install by copying the APK to your phone and opening it (allow "install unknown apps" when asked).

## What works

| Control | Status |
|---|---|
| Master volume slider, volume +/- (hold to repeat) | Works. Sets phone media volume; the soundbar follows only if it supports Bluetooth absolute volume |
| Mute | Works (mutes what the phone sends) |
| Play/Pause, Previous, Next | Works. Standard media keys sent to the app playing on the phone |
| Bluetooth connection status | Works (A2DP output detection) |
| Bass, Treble, Satellite volume, Sound mode/EQ, Power | **Unavailable.** Disabled in the UI. No Bluetooth control protocol is published for this model |

## Protocol Explorer

The search button on the main screen opens a read-only tool that scans for BLE devices and lists the GATT
services of a chosen device. It never writes to the soundbar. If your unit shows vendor-specific services,
copy the log; a real, verified protocol is needed before any of the disabled controls can be enabled.
