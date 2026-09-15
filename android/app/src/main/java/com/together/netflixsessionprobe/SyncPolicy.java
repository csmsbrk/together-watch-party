package com.together.netflixsessionprobe;

/** Tunable synchronization policy. Values are provisional until two-device testing. */
public final class SyncPolicy {
    public final long seekThresholdMs;

    public SyncPolicy(long seekThresholdMs) {
        if (seekThresholdMs < 0) throw new IllegalArgumentException("seekThresholdMs must be >= 0");
        this.seekThresholdMs = seekThresholdMs;
    }

    public static SyncPolicy localV01() {
        return new SyncPolicy(2000);
    }
}
