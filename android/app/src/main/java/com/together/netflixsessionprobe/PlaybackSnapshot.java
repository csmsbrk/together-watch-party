package com.together.netflixsessionprobe;
public final class PlaybackSnapshot {
    public final PlaybackStatus state;
    public final long positionMs;
    public final Long durationMs;
    public final float playbackSpeed;
    public final long capturedAtElapsedRealtimeMs;
    public final PlaybackCapabilities capabilities;
    public PlaybackSnapshot(PlaybackStatus state,long positionMs,Long durationMs,float playbackSpeed,long capturedAtElapsedRealtimeMs,PlaybackCapabilities capabilities){
        this.state=state;this.positionMs=positionMs;this.durationMs=durationMs;this.playbackSpeed=playbackSpeed;this.capturedAtElapsedRealtimeMs=capturedAtElapsedRealtimeMs;this.capabilities=capabilities;
    }
}
