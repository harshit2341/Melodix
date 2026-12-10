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
- Firebase email/password adapter with a conditional Google Services Gradle plugin (requires a Firebase project and private `app/google-services.json`).
- GitHub Actions workflow for unit tests, debug APK compilation, release-variant compilation and artifact publishing.
- Unit-tested policies for authentication input validation, library search and metadata filters, playback seeking, sleep timer choices, library scan errors, playlist naming and ordering, history search/order/statistics, playback queue sanitization, equalizer presets and guest track limits.

## Latest verified CI build

GitHub Actions run [#109](https://github.com/harshit2341/Melodix/actions/runs/48559029048) completed successfully for commit `070ca578e39661d828b7068b46fc34a084736f27`, including `:app:testDebugUnitTest` and `:app:assembleDebug`. The `melodix-debug-apk` artifact was uploaded.

The workflow is being extended to compile an unsigned release variant as an additional validation target. An unsigned release APK is **not** a signed release deliverable and cannot be treated as Play Store-ready. A successful CI build does not replace installation and playback testing on physical Android devices.

## Remaining integration and limitations

- The opening-video launch gate is implemented and the repository contains `app/src/main/res/raw/melodix_intro.mp4`. The launch gate is intended to play the bundled resource before Home and fall through to Home if playback fails. Its equivalence to the originally uploaded `1000051610.mp4` and real-device playback are not verified.
- The supplied Melodix icon is integrated as a compact WebP asset.
- No licensed online music catalogue or streaming provider is connected.
- Firebase authentication requires private Firebase configuration and Email/Password enabled in Firebase Console.
- Guest listening enforcement currently exists as a local device counter. It is not server-authoritative and is not secure subscription enforcement.
- Cloud playlist sync is not connected.
- No physical-device test has been confirmed.
- A signed release requires a privately managed signing key and credentials; do not commit them to GitHub.
- Do not commit `google-services.json`, signing keys, passwords or other private credentials.

## Build prerequisites

- Android Studio with Android Gradle Plugin 8.7.3 support
- JDK 17
- Android SDK Platform 35
- Gradle 8.9

## Music rights

Only use audio that you own or are licensed to use. No copyrighted music catalogue is bundled.
