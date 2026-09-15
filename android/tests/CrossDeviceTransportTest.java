package com.together.netflixsessionprobe;

public final class CrossDeviceTransportTest {
    private static int checks;
    private static void yes(boolean value, String name) {
        checks++;
        if (!value) throw new AssertionError(name);
    }
    private static void action(SyncAction expected, SyncDecision actual, String name) {
        checks++;
        if (actual.action != expected) throw new AssertionError(name + ": expected " + expected + " got " + actual.action);
    }
    private static PlaybackSnapshot snap(PlaybackStatus state, long position) {
        return new PlaybackSnapshot(state, position, 100000L, 1.0f, 0L,
                new PlaybackCapabilities(true, true, true));
    }

    public static void main(String[] args) {
        InMemoryPartyTransport wire = new InMemoryPartyTransport();
        PartyInbox phoneInbox = new PartyInbox("party-1");
        SyncEngine engine = new SyncEngine(new SyncPolicy(2000));

        // Laptop host sends canonical state; phone guest is three seconds behind.
        PartyEnvelope<PlaybackSnapshot> hostState = new PartyEnvelope<>(
                "party-1", "laptop-host", 1, PartyMessageType.PLAYBACK_STATE,
                snap(PlaybackStatus.PLAYING, 10000));
        wire.send(hostState);
        PartyEnvelope<?> delivered = wire.deliverNext();
        yes(phoneInbox.accept(delivered), "first laptop message accepted");
        action(SyncAction.SEEK,
                engine.decide((PlaybackSnapshot) delivered.payload, snap(PlaybackStatus.PLAYING, 7000)),
                "phone behind laptop host");

        // Duplicate is harmless.
        yes(!phoneInbox.accept(hostState), "duplicate rejected");

        // Newer state arrives before an older delayed packet; old packet is rejected.
        PartyEnvelope<PlaybackSnapshot> seq2 = new PartyEnvelope<>(
                "party-1", "laptop-host", 2, PartyMessageType.PLAYBACK_STATE,
                snap(PlaybackStatus.PAUSED, 12000));
        PartyEnvelope<PlaybackSnapshot> seq3 = new PartyEnvelope<>(
                "party-1", "laptop-host", 3, PartyMessageType.PLAYBACK_STATE,
                snap(PlaybackStatus.PLAYING, 13000));
        wire.send(seq2);
        wire.send(seq3);
        PartyEnvelope<?> newestFirst = wire.deliverAt(1);
        yes(phoneInbox.accept(newestFirst), "newest out-of-order packet accepted");
        PartyEnvelope<?> delayedOld = wire.deliverNext();
        yes(!phoneInbox.accept(delayedOld), "delayed older packet rejected");

        // Wrong party cannot contaminate this session.
        PartyEnvelope<PlaybackSnapshot> otherParty = new PartyEnvelope<>(
                "party-2", "laptop-host", 99, PartyMessageType.PLAYBACK_STATE,
                snap(PlaybackStatus.PLAYING, 50000));
        yes(!phoneInbox.accept(otherParty), "wrong party rejected");

        System.out.println(checks + " cross-device transport checks passed");
    }
}
