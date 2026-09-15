package com.together.netflixsessionprobe;

/** Pure SyncEngine output. targetPositionMs is only populated for SEEK. */
public final class SyncDecision {
    public final SyncAction action;
    public final Long targetPositionMs;
    public final long driftMs;

    private SyncDecision(SyncAction action, Long targetPositionMs, long driftMs) {
        this.action = action;
        this.targetPositionMs = targetPositionMs;
        this.driftMs = driftMs;
    }

    public static SyncDecision none(long driftMs) {
        return new SyncDecision(SyncAction.NONE, null, driftMs);
    }

    public static SyncDecision play(long driftMs) {
        return new SyncDecision(SyncAction.PLAY, null, driftMs);
    }

    public static SyncDecision pause(long driftMs) {
        return new SyncDecision(SyncAction.PAUSE, null, driftMs);
    }

    public static SyncDecision seek(long targetPositionMs, long driftMs) {
        return new SyncDecision(SyncAction.SEEK, targetPositionMs, driftMs);
    }
}
