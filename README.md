# Melodix — Android music player

**Tagline:** Feel Every Beat  
**Application ID:** `com.melodix.app`  
**Current source baseline:** 1.5.0

Melodix is a native Android music-player project built with Kotlin, Jetpack Compose, Room, DataStore and AndroidX Media3.

## Current project baseline

The latest prepared source archive is **Melodix-Development-1.5.0.zip**. It contains the Android source project, including the app module, Kotlin sources, manifest, resources and project Gradle configuration.

The repository has just been initialized. The source archive has not yet been imported into this Git repository; this README is the initial repository commit only.

## Features in the 1.5.0 source baseline

- Import and play user-selected local audio files.
- Background playback and Android media-session controls through Media3.
- Room-backed local library, playlists, favourites and listening history.
- Guest listening limit of 15 distinct tracks.
- Firebase email/password authentication UI (requires private Firebase configuration).
- Six built-in themes and a sleep timer.
- Queue management, Play Next, shuffle, repeat-one and Vibe Match Autoplay.
- Persistent playback preferences and signed-in playback queue snapshot.

## Known limitations

- No licensed online music catalogue or streaming provider is connected.
- Vibe Match is a local metadata heuristic, not acoustic AI.
- Playlist cloud sync, playlist reorder/cover editing, catalogue search, custom themes, visualizers, equalizer and licensed downloads remain unfinished.
- No APK/AAB has been built or device-tested. Android build and release verification are still required.
- Do not commit `google-services.json`, signing keys, passwords or other private credentials.

## Build prerequisites

- Android Studio with Android Gradle Plugin 8.7.3 support
- JDK 17
- Android SDK Platform 35
- Gradle 8.9 or compatible Gradle 8.x distribution

The source archive does not include a Gradle wrapper. See the source archive's README for the current setup notes.

## Music rights

Only use audio that you own or are licensed to use. No copyrighted music catalogue is bundled.
