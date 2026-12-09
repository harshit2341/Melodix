# Melodix — Android music player

**Tagline:** Feel Every Beat  
**Application ID:** `com.melodix.app`  
**Source baseline:** recovered 3.9.0 Android implementation

Melodix is a native Android music-player project using Kotlin, Jetpack Compose, AndroidX Media3 and Room.

## Development branch

The active recovery and integration work is on `development/android-foundation`. The repository's `main` branch has not been overwritten.

This branch now contains:
- Recovered 3.9.0 Compose MainActivity.
- Android Gradle project configuration (AGP 8.7.3, Kotlin 2.0.21, Java 17).
- Media3 MediaSessionService for background playback.
- DataStore-backed playback preferences, queue snapshot, theme selection and guest distinct-track counter.
- Room entities, DAO, database graph and local library repository.
- Firebase email/password adapter (requires a Firebase project and private `app/google-services.json`).
- GitHub Actions workflow intended to build a debug APK.

## Current verification status

**Not yet build-verified.** This source recovery is in progress; a successful CI build and device test have not yet been confirmed. Do not treat this branch as a release APK.

## Important limitations

- No licensed online music catalogue or streaming provider is connected.
- Firebase authentication requires private Firebase configuration and Email/Password enabled in Firebase Console.
- Guest listening enforcement currently exists as a local device counter. It is not server-authoritative and must not be treated as a secure subscription or entitlement control.
- The requested opening video has not yet been added to Android resources or integrated into app launch.
- No APK/AAB has yet been confirmed as built or device-tested.
- Do not commit `google-services.json`, signing keys, passwords or other private credentials.

## Build prerequisites

- Android Studio with Android Gradle Plugin 8.7.3 support
- JDK 17
- Android SDK Platform 35
- Gradle 8.9

## Music rights

Only use audio that you own or are licensed to use. No copyrighted music catalogue is bundled.


## Build verification

The development branch runs the Android debug APK build through GitHub Actions on each push. The debug APK is published as a workflow artifact after a successful build.
