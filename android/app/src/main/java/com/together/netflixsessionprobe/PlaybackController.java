package com.together.netflixsessionprobe;
public interface PlaybackController {
    PlaybackSnapshot getSnapshot();
    CommandResult play();
    CommandResult pause();
    CommandResult seekTo(long positionMs);
}
