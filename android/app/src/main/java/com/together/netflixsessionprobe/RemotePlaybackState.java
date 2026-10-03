package com.together.netflixsessionprobe;

import org.json.JSONObject;

/** Validated diagnostic state. Wall-clock capture time is never compared with Android monotonic time. */
public final class RemotePlaybackState {
    public final String partyId, participantId;
    public final long sequenceNumber, positionMs, capturedAt;
    public final PlaybackStatus state;
    private RemotePlaybackState(String party,String participant,long sequence,PlaybackStatus status,long position,long capture){partyId=party;participantId=participant;sequenceNumber=sequence;state=status;positionMs=position;capturedAt=capture;}
    public static RemotePlaybackState parse(String text,String expectedParty) throws Exception {
        if(text.length()>16384)throw new IllegalArgumentException("Message too large");
        JSONObject envelope=new JSONObject(text);
        if(!"PLAYBACK_STATE".equals(envelope.getString("type")))throw new IllegalArgumentException("Not PLAYBACK_STATE");
        String party=envelope.getString("partyId"),participant=envelope.getString("participantId");
        if(!expectedParty.equals(party)||!"laptop-host".equals(participant))throw new IllegalArgumentException("Unexpected party or host");
        long sequence=envelope.getLong("sequenceNumber");if(sequence<1)throw new IllegalArgumentException("Invalid sequence");
        JSONObject payload=envelope.getJSONObject("payload");
        PlaybackStatus state=PlaybackStatus.valueOf(payload.getString("state"));
        long position=payload.getLong("positionMs"),capture=payload.getLong("capturedAt");
        double speed=payload.getDouble("playbackSpeed");
        if(position<0||capture<0||!Double.isFinite(speed)||speed<0||speed>16)throw new IllegalArgumentException("Invalid playback values");
        return new RemotePlaybackState(party,participant,sequence,state,position,capture);
    }
    public String diagnostic(){return "Party: "+partyId+"\nHost: "+participantId+"\nSequence: "+sequenceNumber+"\nState: "+state+"\nPosition: "+positionMs+" ms\nTransport only: Netflix control disabled";}
}
