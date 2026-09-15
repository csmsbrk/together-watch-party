package com.together.netflixsessionprobe;

public final class SyncEngineTest {
    private static final PlaybackCapabilities CAPS = new PlaybackCapabilities(true, true, true);
    private static int checks;

    private static PlaybackSnapshot snapshot(PlaybackStatus state, long positionMs) {
        return new PlaybackSnapshot(state, positionMs, 100000L, 1.0f, 0L, CAPS);
    }

    private static void expect(SyncAction expected, SyncDecision actual, String name) {
        checks++;
        if (actual.action != expected) {
            throw new AssertionError(name + ": expected " + expected + " but was " + actual.action);
        }
    }

    private static void expectLong(long expected, long actual, String name) {
        checks++;
        if (expected != actual) throw new AssertionError(name + ": expected " + expected + " but was " + actual);
    }

    public static void main(String[] args) {
        SyncEngine engine = new SyncEngine(new SyncPolicy(2000));

        expect(SyncAction.NONE, engine.decide(snapshot(PlaybackStatus.PLAYING, 10000), snapshot(PlaybackStatus.PLAYING, 11000)), "small positive drift");
        expect(SyncAction.NONE, engine.decide(snapshot(PlaybackStatus.PLAYING, 10000), snapshot(PlaybackStatus.PLAYING, 8000)), "threshold boundary");

        SyncDecision ahead = engine.decide(snapshot(PlaybackStatus.PLAYING, 10000), snapshot(PlaybackStatus.PLAYING, 13000));
        expect(SyncAction.SEEK, ahead, "guest ahead");
        expectLong(10000, ahead.targetPositionMs, "ahead seek target");
        expectLong(3000, ahead.driftMs, "ahead drift sign");

        SyncDecision behind = engine.decide(snapshot(PlaybackStatus.PLAYING, 10000), snapshot(PlaybackStatus.PLAYING, 7000));
        expect(SyncAction.SEEK, behind, "guest behind");
        expectLong(10000, behind.targetPositionMs, "behind seek target");
        expectLong(-3000, behind.driftMs, "behind drift sign");

        expect(SyncAction.PLAY, engine.decide(snapshot(PlaybackStatus.PLAYING, 10000), snapshot(PlaybackStatus.PAUSED, 10000)), "host playing guest paused");
        expect(SyncAction.PAUSE, engine.decide(snapshot(PlaybackStatus.PAUSED, 10000), snapshot(PlaybackStatus.PLAYING, 10000)), "host paused guest playing");
        expect(SyncAction.NONE, engine.decide(snapshot(PlaybackStatus.PAUSED, 10000), snapshot(PlaybackStatus.PAUSED, 15000)), "both paused");
        expect(SyncAction.NONE, engine.decide(snapshot(PlaybackStatus.BUFFERING, 10000), snapshot(PlaybackStatus.PLAYING, 15000)), "host buffering");
        expect(SyncAction.NONE, engine.decide(null, snapshot(PlaybackStatus.PLAYING, 10000)), "host unavailable");
        expect(SyncAction.NONE, engine.decide(snapshot(PlaybackStatus.PLAYING, 10000), null), "guest unavailable");
        expect(SyncAction.NONE, engine.decide(snapshot(PlaybackStatus.PLAYING, -1), snapshot(PlaybackStatus.PLAYING, 10000)), "unknown host position");

        System.out.println(checks + " SyncEngine checks passed");
    }
}
