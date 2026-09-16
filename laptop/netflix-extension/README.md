# Together — Laptop Netflix Adapter Feasibility Spike

This is a local feasibility probe, not a production extension. It tests whether a Together laptop adapter can map Netflix browser playback into the same conceptual playback contract already proven on Android.

It does not read credentials, bypass DRM, inspect/decrypt media, or transmit video/audio.

## Result

**Milestone 3B feasibility: PASS (real-browser evidence).**

Verified on Netflix Web:

- playback video discovery: PASS
- state, position, duration and playback speed reads: PASS
- play: PASS
- pause: PASS
- manual seek observation (`seeking` / `seeked` and position jump): PASS
- Together-triggered seek back 10 seconds through Netflix's existing `data-uia="control-back10"` UI control: PASS
- Together-triggered seek forward 10 seconds through Netflix's existing `data-uia="control-forward10"` UI control: PASS
- playback/session loss handled without crashing the probe: PASS
- normal Netflix playback recovery: PASS

## Important finding

Directly assigning the HTML video element's `currentTime` was not safe in the tested Netflix environment and was followed by Netflix error M7375. That approach is abandoned.

The successful seek path uses Netflix's existing on-page seek controls and then independently verifies the resulting playback movement. The provider-specific DOM selectors must remain inside the Netflix laptop adapter; SyncEngine must not depend on Netflix DOM details.

Current Netflix Web seek capability is **relative ±10 seconds**, not a proven arbitrary `seekTo(positionMs)` operation. A production adapter must represent this capability honestly and the synchronization policy must account for it rather than pretending arbitrary seek has been proven.

## Load in Chrome / Edge

1. Download or clone this branch/repository to the laptop.
2. Open the browser extensions page.
3. Enable Developer mode.
4. Choose **Load unpacked** and select `laptop/netflix-extension`.
5. Open Netflix, start a title, and refresh the Netflix tab if the extension was loaded afterward.

The current diagnostic panel is **Together · Laptop Netflix Adapter 0.5**.

## Architecture rule

The production laptop adapter must emit canonical Together playback snapshots and command results. Netflix/DOM details stay inside the provider adapter; SyncEngine remains provider-independent.

The spike establishes feasibility only. It does not establish long-term stability of Netflix's DOM identifiers, which must be treated as a provider compatibility risk and covered by diagnostics/failure handling.
