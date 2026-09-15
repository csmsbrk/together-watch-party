package com.together.netflixsessionprobe;

import java.util.ArrayList;
import java.util.List;

/**
 * Deterministic transport used before real networking. Messages are queued
 * explicitly so tests can deliver them normally, late, duplicated, or out of order.
 */
public final class InMemoryPartyTransport implements PartyTransport {
    private final List<PartyEnvelope<?>> queue = new ArrayList<>();

    @Override
    public void send(PartyEnvelope<?> message) {
        if (message == null) throw new IllegalArgumentException("message required");
        queue.add(message);
    }

    public int pendingCount() {
        return queue.size();
    }

    public PartyEnvelope<?> deliverNext() {
        return queue.isEmpty() ? null : queue.remove(0);
    }

    public PartyEnvelope<?> deliverAt(int index) {
        return queue.remove(index);
    }

    public void duplicate(int index) {
        queue.add(queue.get(index));
    }
}
