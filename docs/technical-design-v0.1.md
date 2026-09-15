# Technical Design v0.1

## Boundaries
`Together UI → Party Manager → Sync Engine / Network Client → PlaybackController → NetflixPlaybackController → Android MediaSession → Netflix`

The **Sync Engine knows about playback, but it does not know about Netflix**.

## Playback abstraction
```java
interface PlaybackController {
    PlaybackSnapshot getSnapshot();
    CommandResult play();
    CommandResult pause();
    CommandResult seekTo(long positionMs);
}
```

`NetflixPlaybackController` owns Android/Netflix-specific behaviour. `SyncEngine` will be pure decision logic producing None/Play/Pause/Seek and will not execute commands itself. Networking will be hidden behind `PartyTransport`.

The server remains thin: party creation/join, roles, relay and disconnect handling. It does not control Netflix, calculate drift, perform corrections or stream video.

Monotonic timestamps from different devices are not directly comparable; the protocol must handle timing/clock estimation explicitly.

## Build sequence
1. PlaybackController
2. Local SyncEngine
3. Simulator/tests
4. Transport
5. Host/Guest protocol
6. Two-device sync
7. Drift tuning
8. Reconnect/failure handling
9. E2E
10. Release readiness
