# Together Watch Party

Together synchronises playback state between participants’ own streaming sessions. It does **not** retransmit video.

## Current target
Netflix on Android. Current implementation milestone: **PlaybackController v0.1**.

## Structure
- `android/` — native Android playback integration and diagnostic harness
- `web/` — Next.js/TypeScript backend/web surface (planned; not implemented yet)
- `packages/protocol/` — language-neutral party protocol contracts (planned)
- `docs/` — requirements, specification, design and milestone gates

## Stack direction
Backend/web follows useful conventions from `pi-ai-assistant`: Next.js, TypeScript, Zod, Neon Postgres, Drizzle and Vercel. Playback remains native Android because it requires Android MediaSession integration. Realtime transport will sit behind a `PartyTransport` abstraction and will be selected after local playback/sync behaviour is proven.

## Current gate
PlaybackController v0.1 is implemented. Pure Java playback calculation tests pass (19 checks). A full Android build was not verified in the previous isolated environment because Gradle could not be downloaded. Next gate: local Android build, then real-device Netflix testing.

**Do not start network SyncEngine integration until the PlaybackController device gate is accepted.**
