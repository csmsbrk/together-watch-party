package com.together.netflixsessionprobe;

/** Transport boundary shared by simulated and future real network transports. */
public interface PartyTransport {
    void send(PartyEnvelope<?> message);
}
