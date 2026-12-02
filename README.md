# Mila Universal WebView

A lightweight Android TV-oriented browser APK using Mozilla GeckoView.

## Current target

- Application ID: `com.mila.universalwebview`
- Android minimum: API 26 (Android 8.0)
- Target SDK: 32
- Build JDK: 17
- GeckoView: `161.0.20261118180411`
- Initial ABI: `armeabi-v7a` (32-bit ARM)

The 32-bit ARM target is provisional. Confirm the Cultraview TV's actual ABI before treating this APK as device-compatible. If the TV is 64-bit-only, the ABI configuration and GeckoView dependency must be changed to arm64-v8a.

## Build

GitHub Actions builds a debug APK and a release APK on pushes to the default branch and on manual dispatch. The APKs are uploaded as workflow artifacts.

The release APK produced by this workflow is an unsigned installable build for testing. It is not a Play Store-signed release.

## Important device limitation

The target television was reported to have 1 GB RAM. GeckoView is a large browser engine and may be memory-intensive on this hardware. A successful CI build does not establish acceptable speed, stability, video playback, or compatibility on the television. Test the APK on the actual Cultraview device before relying on it.

## Not a system WebView replacement

This is a standalone browser application. Installing it does **not** replace Android System WebView for other apps. Replacing the system WebView provider requires firmware-level integration and platform signing/configuration, which this project does not perform.

## Browser behavior

The first build provides a basic address/search field and back, forward, and reload controls. It permits HTTP and HTTPS website navigation. Remote-control focus and keyboard behavior must be validated on the target TV.

## Build workflow

Open the repository's **Actions** tab, select **Build Mila Universal WebView**, and inspect the latest run. Download the APK artifacts from a successful run.
