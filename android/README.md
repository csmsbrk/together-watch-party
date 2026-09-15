# Together · Netflix Session Probe 0.1

This Android project contains the Netflix MediaSession feasibility probe and the PlaybackController v0.1 boundary used by Together.

## PlaybackController v0.1

- canonical playback status/snapshot/capabilities
- Netflix-specific Android MediaSession adapter
- play, pause and seek command dispatch
- diagnostic observation after dispatch
- pure Java playback calculation tests

`DISPATCHED` means Android accepted the command request. It is not proof that Netflix visibly changed playback.

## Build

Use Android SDK 35 and Java 17. The Gradle wrapper targets Gradle 8.11.1.

## Current verification

Pure Java playback calculation tests: 19 checks passed. Full Android build still requires verification in an environment with the Gradle distribution/Android dependencies available.
