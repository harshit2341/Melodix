# Melodix — Android music player

**Tagline:** Feel Every Beat  
**Application ID:** `com.melodix.app`  
**Source baseline:** recovered 3.9.0 Android implementation

Melodix is a native Android music-player project using Kotlin, Jetpack Compose, AndroidX Media3 and Room.

## Development branch

The active recovery and integration work is on `development/android-foundation`. The repository's `main` branch has not been overwritten. Draft PR #1 tracks the development branch against `main`.

## Included in the current source

- Compose screens for Home, Discover, Library, playlists, queue, history, themes and account.
- Media3 `MediaSessionService` for background playback.
- DataStore-backed shuffle, repeat, Vibe Autoplay, playback speed, equalizer preset, queue snapshot, theme and guest track counter.
- Device-adaptive equalizer curves with safe preset normalization and playback-service integration.
- Room local library database and repository.
- Firebase email/password adapter (requires private Firebase configuration).
- Intro launch gate and bundled intro video resource.
- GitHub Actions for debug/release unit tests, Android lint, APK builds, APK alignment/signature checks and artifact publishing.
- Unit-tested policies for authentication input, library metadata/search/scanning, playlists, history, queue restoration, playback errors/seeking/speed, sleep timer, equalizer presets, intro launch and guest track limits.

## Build verification

The last documented fully successful baseline is [CI run #112](https://github.com/harshit2341/Melodix/actions/runs/48569025447), which passed debug/release unit tests, built both APK variants, checked APK alignment, verified the debug APK signature and uploaded artifacts.

Subsequent commits have added more code and tests. Their CI results must be checked against the exact commit before treating the current branch as verified. The latest workflow also runs Android lint and uploads its report.

A Debug APK is signed with the Android debug key and is for installation/testing. The Release APK produced by CI is unsigned and is not a production-ready or Play Store-ready deliverable. Physical-device installation and playback testing remain necessary.

## Remaining integration and limitations

- The intro launch gate plays the bundled `app/src/main/res/raw/melodix_intro.mp4` before Home and falls through to Home if playback fails. Its equivalence to the originally uploaded `1000051610.mp4` and real-device playback are not verified.
- No licensed online music catalogue or streaming provider is connected.
- Firebase authentication requires a private `app/google-services.json` and Email/Password enabled in Firebase Console.
- Guest listening enforcement is a local device counter, not server-authoritative subscription enforcement.
- Cloud playlist sync is not connected.
- No physical-device test has been confirmed.
- A signed release requires a privately managed signing key and credentials; never commit them to GitHub.
- Runtime notification prompting still needs device validation.
- Do not commit Firebase configuration, signing keys, passwords or other private credentials.

## Build prerequisites

- Android Studio with Android Gradle Plugin 8.7.3 support
- JDK 17
- Android SDK Platform 35
- Gradle 8.9

## Music rights

Only use audio that you own or are licensed to use. No copyrighted music catalogue is bundled.
## v4.3.31 archive verification

The `work/v4.3.31-archive-inspection` branch contains a CI-only verification workflow for the supplied v4.3.31 ZIP. Its Kotlin compatibility patch is applied to the extracted CI workspace; it does not modify the archived ZIP itself. APKs are considered available only after the verification workflow succeeds and uploads them.
