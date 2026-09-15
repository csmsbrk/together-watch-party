package com.together.netflixsessionprobe;
public final class PlaybackCapabilities {
    public final boolean canPlay, canPause, canSeek;
    public PlaybackCapabilities(boolean canPlay, boolean canPause, boolean canSeek) {
        this.canPlay=canPlay; this.canPause=canPause; this.canSeek=canSeek;
    }
}
