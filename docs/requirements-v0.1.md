# Requirements v0.1

## Goal
Two or more people watch the same content using their own streaming sessions while Together synchronises playback state. v0.1 starts with one Host and one Guest on Netflix for Android. No video is transmitted by Together.

## Functional requirements
1. Detect an active supported playback session and read state, position, timestamp, duration/speed when available.
2. Request Play, Pause and Seek, while distinguishing command dispatch from observed playback change.
3. Create/join a party with one authoritative Host and one Guest in v0.1.
4. Host actions drive Guest convergence; Guest manual divergence is corrected toward Host.
5. Compare positions periodically; ignore small drift and correct sufficiently large drift. Thresholds are measured, not guessed.
6. Account for network delay so Guest can estimate Host position at receipt time.
7. Reconnect safely and resynchronise from latest Host state.
8. Handle Netflix session loss without crash or stale repeated commands.
9. Participants independently open content; do not assume reliable Netflix title identification until proven.
10. Diagnostics expose local/remote position, drift, state, last sync, command results and connection state.

## Non-goals v0.1
Chat, calls, profiles/friends, recommendations, cross-platform support, automatic Netflix title launch, multi-host conflict resolution and production-polished UI.
