# Specification v0.1

## Party lifecycle
`CREATED → WAITING_FOR_GUEST → CONNECTED → SYNCING → IN_SYNC`

Temporary states: `PLAYBACK_UNAVAILABLE`, `CONNECTION_LOST`, `RESYNCING`.

## Playback model
Status: `PLAYING`, `PAUSED`, `BUFFERING`, `STOPPED`, `UNKNOWN`. Snapshot contains position, optional duration, speed, capture time, session availability and capabilities.

Host messages carry party id, sequence number, state, position, speed, capture time and send time. Guest predicts expected Host position and computes `drift = guestPosition - expectedHostPosition`.

## Correction
Host paused + Guest playing → Pause. Host playing + Guest paused → Play. Insignificant drift → none. Large drift → Seek. Fine speed control is not assumed. Drift thresholds and command cooldown are tuned from measurement.

## Command semantics
`REQUESTED → DISPATCHED → OBSERVE → VERIFIED`, or `UNSUPPORTED`, or `DISPATCHED → NO_OBSERVED_CHANGE`. **Request sent does not mean playback changed.**

## Failure behaviour
Connection loss does not repeatedly pause playback. Reconnect receives latest Host state and resynchronises. Session loss becomes `PLAYBACK_UNAVAILABLE`; a recovered session triggers a fresh snapshot and resync. During Host buffering, position correction is suspended until stable playback resumes.
