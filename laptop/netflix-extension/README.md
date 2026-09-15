# Together — Laptop Netflix Adapter Spike 0.1

This is a local feasibility probe, not a production extension. It tests whether a Together laptop adapter can map Netflix browser playback into the same conceptual contract already proven on Android.

It does not read credentials, bypass DRM, inspect/decrypt media, or transmit video/audio. It only attempts to interact with the page's HTML5 video element.

## Load in Chrome / Edge

1. Download or clone this branch/repository to the laptop.
2. Open the browser extensions page.
3. Enable Developer mode.
4. Choose **Load unpacked** and select `laptop/netflix-extension`.
5. Open Netflix in that browser, start a title, and refresh the Netflix tab if the probe was loaded after the page.

A small **Together · Laptop Netflix Adapter 0.1** diagnostic panel should appear in the upper-right.

## Real-browser acceptance gate

Record the result of each check rather than assuming browser APIs behave as expected:

- panel appears on Netflix
- `Video: Connected` while a title is playing/paused
- state is readable
- position is readable and advances while playing
- duration and playback speed are readable
- PAUSE visibly pauses Netflix
- PLAY visibly resumes Netflix
- SEEK -10 visibly seeks backwards
- SEEK +10 visibly seeks forwards
- observation samples show the resulting state/position after dispatch
- closing/leaving playback becomes `Video: Not connected` without breaking the page
- returning to playback reconnects

The spike passes only from real browser evidence. Source code compiling or loading is not sufficient proof.

## Architecture rule

The production laptop adapter must eventually emit canonical Together playback snapshots and command results. Netflix/DOM details must stay inside the provider adapter; SyncEngine remains provider-independent.
