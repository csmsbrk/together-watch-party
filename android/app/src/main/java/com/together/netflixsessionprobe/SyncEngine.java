package com.together.netflixsessionprobe;

/**
 * Provider-independent synchronization decision engine.
 *
 * v0.1 deliberately compares positions already projected to the same logical
 * observation instant by the caller. Cross-device clock/network compensation
 * belongs to the later transport/timing milestone; monotonic timestamps from
 * different devices must never be compared directly.
 */
public final class SyncEngine {
    private final SyncPolicy policy;

    public SyncEngine(SyncPolicy policy) {
        if (policy == null) throw new IllegalArgumentException("policy required");
        this.policy = policy;
    }

    public SyncDecision decide(PlaybackSnapshot host, PlaybackSnapshot guest) {
        if (host == null || guest == null) return SyncDecision.none(0);

        long driftMs = guest.positionMs >= 0 && host.positionMs >= 0
                ? guest.positionMs - host.positionMs
                : 0;

        if (host.state == PlaybackStatus.PAUSED && guest.state == PlaybackStatus.PLAYING) {
            return SyncDecision.pause(driftMs);
        }

        if (host.state == PlaybackStatus.PLAYING && guest.state == PlaybackStatus.PAUSED) {
            return SyncDecision.play(driftMs);
        }

        if (host.state != PlaybackStatus.PLAYING || guest.state != PlaybackStatus.PLAYING) {
            return SyncDecision.none(driftMs);
        }

        if (host.positionMs < 0 || guest.positionMs < 0) {
            return SyncDecision.none(driftMs);
        }

        if (Math.abs(driftMs) > policy.seekThresholdMs) {
            return SyncDecision.seek(host.positionMs, driftMs);
        }

        return SyncDecision.none(driftMs);
    }
}
