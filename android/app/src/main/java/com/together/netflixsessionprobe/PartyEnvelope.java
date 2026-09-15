package com.together.netflixsessionprobe;

/** Metadata shared by every ordered Together party message. */
public final class PartyEnvelope<T> {
    public final String partyId;
    public final String participantId;
    public final long sequenceNumber;
    public final PartyMessageType type;
    public final T payload;

    public PartyEnvelope(String partyId, String participantId, long sequenceNumber,
                         PartyMessageType type, T payload) {
        if (partyId == null || partyId.isEmpty()) throw new IllegalArgumentException("partyId required");
        if (participantId == null || participantId.isEmpty()) throw new IllegalArgumentException("participantId required");
        if (sequenceNumber < 0) throw new IllegalArgumentException("sequenceNumber must be >= 0");
        if (type == null) throw new IllegalArgumentException("type required");
        this.partyId = partyId;
        this.participantId = participantId;
        this.sequenceNumber = sequenceNumber;
        this.type = type;
        this.payload = payload;
    }
}
