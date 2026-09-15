package com.together.netflixsessionprobe;

/** Provider- and device-independent party protocol message types. */
public enum PartyMessageType {
    HELLO,
    PLAYBACK_STATE,
    SYNC_DECISION,
    COMMAND_RESULT,
    PING,
    PONG
}
