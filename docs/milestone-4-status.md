# Milestone 4: laptop to physical Android transport

Current acceptance gate is transport only. Received state must never dispatch Netflix commands.

## Implemented
- Development WebSocket relay, laptop manual snapshot sender, Android receiver.
- Android validates PLAYBACK_STATE, expected party/Host, sequence and playback values.
- Duplicate and older messages are rejected within the current connection.
- Android displays party, Host, sequence, state and position.
- Connection handshake timeout and persistent error diagnostics.
- Automated relay delivery test and CI syntax checks.

## Evidence limits
Local two-client relay test passes. This does not prove the Netflix browser or physical Android network path. APK build requires CI or a configured Android development environment. No physical transport acceptance is recorded.

## Physical gate
1. Build/install this branch APK and reload the unpacked extension (panel 0.6).
2. Start node tools/lan-relay/server.js on the laptop.
3. Same Wi-Fi: CONNECT LAN in Netflix; Android connects to laptop IPv4, TCP 8765.
4. SEND SNAPSHOT; compare matching party, Host, sequence, state and position on Android.
5. Repeat after manually pausing/playing the laptop; Android Netflix must remain unchanged.
6. Record commit, browser/device versions, relay connections and matching snapshots.

## Remaining MVP work
- Connection/session identity and replay handling across reconnects.
- Typed protocol, capabilities, Host negotiation and party membership.
- Network timing projection and snapshot freshness.
- Decision-only diagnostics, then opt-in verified play/pause after physical transport acceptance.
- Measured drift correction, cooldown and session-loss recovery.
- Authenticated hosted relay and installation/release flow.

The LAN relay remains unauthenticated development infrastructure. Do not expose it publicly.
