# Melodix — Android music player

**Tagline:** Feel Every Beat  
**Application ID:** `com.melodix.app`  
**Source baseline:** recovered 3.9.0 Android implementation

Melodix is a native Android music-player project using Kotlin, Jetpack Compose, AndroidX Media3 and Room.

## Development branch

The active recovery and integration work is on `development/android-foundation`. The repository's `main` branch has not been overwritten. Draft PR #1 tracks the development branch against `main`.

## Included in the current source

- Recovered 3.9.0 Compose MainActivity.
- Android Gradle project configuration (AGP 8.7.3, Kotlin 2.0.21, Java 17).
- Media3 MediaSessionService for background playback.
- DataStore-backed playback preferences, queue snapshot, theme selection and guest distinct-track counter.
- Room entities, DAO, database graph and local library repository.
- Firebase email/password adapter (requires a Firebase project and private `app/google-services.json`).
- GitHub Actions workflow that compiles and publishes a debug APK artifact.

## Build verification

**Latest debug build verified successful on 2026-12-09.** GitHub Actions run [[#48375964832](https://github.com/harshit2341/Melodix/actions/runs/48375964832)](https://github.com/harshit2341/Melodix/actions/runs/48364633515) completed successfully, including `:app:assembleDebug` and the APK artifact upload step.

Artifact: `melodix-debug-apk` (workflow artifact ID `16323531098`, approximately 24.3 MB ZIP). It is a debug build, not a signed release APK. The artifact is scheduled to expire on 2027-03-09.

A successful CI compilation does not replace installation and playback testing on physical Android devices.

## Remaining integration and limitations

- The one-time opening-video launch gate is implemented. The requested MP4 has **not yet** been added at `app/src/main/res/raw/melodix_intro.mp4`; until that asset is committed, the launch gate skips directly to Home.
- The supplied original Melodix icon is now integrated as a compact WebP asset for the launcher and in-app logo (256×256).
- No licensed online music catalogue or streaming provider is connected.
- Firebase authentication requires private Firebase configuration and Email/Password enabled in Firebase Console.
- Guest listening enforcement currently exists as a local device counter. It is not server-authoritative and must not be treated as a secure subscription or entitlement control.
- No physical-device test has yet been confirmed.
- Do not commit `google-services.json`, signing keys, passwords or other private credentials.

## Build prerequisites

- Android Studio with Android Gradle Plugin 8.7.3 support
- JDK 17
- Android SDK Platform 35
- Gradle 8.9

## Music rights

Only use audio that you own or are licensed to use. No copyrighted music catalogue is bundled.
