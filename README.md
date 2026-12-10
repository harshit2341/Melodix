# Melodix — Android music player

**Tagline:** Feel Every Beat  
**Application ID:** `com.melodix.app`  
**Source baseline:** recovered 3.9.0 Android implementation

Melodix is a native Android music-player project using Kotlin, Jetpack Compose, AndroidX Media3 and Room.

## Development branch

The active recovery and integration work is on `development/android-foundation`. The repository's `main` branch has not been overwritten. Draft PR #1 tracks the development branch against `main`.

## Included in the current source

- Recovered 3.9.0 Compose MainActivity with Home, Discover, Library, playlists, queue, history, themes and account screens.
- Android Gradle project configuration (AGP 8.7.3, Kotlin 2.0.21, Java 17).
- Media3 MediaSessionService for background playback.
- DataStore-backed playback preferences, queue snapshot, theme selection and guest distinct-track counter.
- Room entities, DAO, database graph and local library repository.
- Firebase email/password adapter (requires a Firebase project and private `app/google-services.json`).
- GitHub Actions workflow that runs unit tests, compiles the debug APK and publishes it as an artifact.
- Unit-tested policies for library search and metadata filters, playback seeking, sleep timer choices, library scan errors, playlist naming and ordering, history search/order/statistics, playback queue sanitization, equalizer presets and guest track limits.

## Latest verified CI build

GitHub Actions run [#96](https://github.com/harshit2341/Melodix/actions/runs/48510008669) completed successfully for commit `b10ed129595bbf5f4452139eee0e01d90a8b3bd5`, including `:app:testDebugUnitTest` and `:app:assembleDebug`. The `melodix-debug-apk` artifact was uploaded.

This is a **debug APK**, not a signed release APK. A successful CI build does not replace installation and playback testing on physical Android devices.

## Remaining integration and limitations

- The opening-video launch gate is implemented and the repository currently contains `app/src/main/res/raw/melodix_intro.mp4`. The launch gate plays the bundled resource before Home and falls through to Home if playback fails. The binary is present, but its equivalence to the originally uploaded `1000051610.mp4` and real-device playback still need verification.
- The supplied original Melodix icon is integrated as a compact WebP asset for the launcher and in-app logo (256×256).
- No licensed online music catalogue or streaming provider is connected.
- Firebase authentication requires private Firebase configuration and Email/Password enabled in Firebase Console.
- Guest listening enforcement currently exists as a local device counter. It is not server-authoritative and must not be treated as a secure subscription or entitlement control.
- Cloud playlist sync is not connected.
- No physical-device test has yet been confirmed.
- Do not commit `google-services.json`, signing keys, passwords or other private credentials.

## Build prerequisites

- Android Studio with Android Gradle Plugin 8.7.3 support
- JDK 17
- Android SDK Platform 35
- Gradle 8.9

## Music rights

Only use audio that you own or are licensed to use. No copyrighted music catalogue is bundled.
