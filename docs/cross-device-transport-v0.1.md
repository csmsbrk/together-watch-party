# Milestone 3 — Cross-device Host/Guest Transport v0.1

## Product target

Together must synchronize playback across device types. The first real target topology is:

```text
Laptop (Netflix browser)                 Android phone (Netflix app)
        |                                         |
Laptop Playback Adapter                 NetflixPlaybackController
        |                                         |
Canonical PlaybackSnapshot              Canonical PlaybackSnapshot
        |                                         |
Together Party Client <---- transport ----> Together Party Client
                         |
                    Host authority
                         |
                     SyncEngine
```

The SyncEngine must not know whether a participant is a laptop, Android phone, Netflix, or another future provider.

## Milestone 3A — Transport contract + deterministic simulation

Before opening sockets, define and test the protocol boundary used by both laptop and phone.

Minimum message types:

- `HELLO` — identifies participant/device capabilities and protocol version.
- `PLAYBACK_STATE` — host authoritative playback state and position.
- `SYNC_DECISION` — correction requested for the guest (`PLAY`, `PAUSE`, `SEEK`, `NONE`).
- `COMMAND_RESULT` — guest reports dispatch/observation result.
- `PING` / `PONG` — later used for latency estimation.

Every ordered party message must carry `partyId`, `participantId`, and `sequenceNumber`. Playback state must carry a capture/send timing model that does not compare monotonic clocks from different devices directly.

Simulation gate:

1. Simulated laptop Host publishes canonical playback state.
2. Simulated Android Guest publishes canonical playback state.
3. Transport boundary delivers messages without provider knowledge.
4. SyncEngine chooses the expected correction.
5. Guest reports command result.
6. Tests cover delayed, duplicate, and out-of-order messages before real networking.

## Milestone 3B — Laptop Netflix adapter spike

Prove we can observe and control Netflix playback on a supported laptop browser without transmitting video or bypassing DRM. Candidate integration is a browser extension/content-script boundary, but implementation choice remains a spike result rather than an architectural assumption.

Required proof:

- detect playback state
- read current position/duration where available
- play
- pause
- seek
- observe command effect separately from command dispatch
- map results into the same canonical playback contract used by Android

## Milestone 3C — Real transport

Once 3A and the laptop adapter feasibility spike pass, implement the PartyTransport behind an abstraction. Transport choice (for example WebSocket) is made here based on latency/reconnect/deployment evidence rather than embedded into SyncEngine.

## Milestone 3D — Laptop ↔ Android Netflix gate

Real acceptance test:

- one laptop and one Android phone
- each device uses its own Netflix session/account/content access
- Host play causes Guest to play
- Host pause causes Guest to pause
- deliberate position drift is corrected
- reconnect obtains latest Host state and resynchronizes
- diagnostics expose host position, guest position, drift, last decision, command dispatch, observed result, and connection state

No video/audio is sent through Together.

## Explicit non-goals for this milestone

- chat, reactions, voice
- public rooms
- title/content discovery
- retransmitting streaming media
- provider-specific behaviour inside SyncEngine
- production drift thresholds before measurements
- assuming seek preserves paused/playing state
