package com.together.netflixsessionprobe;

import java.util.HashMap;
import java.util.Map;

/** Accepts only newer messages from each participant within one party. */
public final class PartyInbox {
    private final String partyId;
    private final Map<String, Long> lastSequenceByParticipant = new HashMap<>();

    public PartyInbox(String partyId) {
        if (partyId == null || partyId.isEmpty()) throw new IllegalArgumentException("partyId required");
        this.partyId = partyId;
    }

    public boolean accept(PartyEnvelope<?> message) {
        if (message == null || !partyId.equals(message.partyId)) return false;
        Long previous = lastSequenceByParticipant.get(message.participantId);
        if (previous != null && message.sequenceNumber <= previous) return false;
        lastSequenceByParticipant.put(message.participantId, message.sequenceNumber);
        return true;
    }
}
