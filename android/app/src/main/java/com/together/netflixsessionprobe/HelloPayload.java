package com.together.netflixsessionprobe;

/** Initial participant metadata exchanged when joining a party. */
public final class HelloPayload {
    public final int protocolVersion;
    public final DeviceKind deviceKind;
    public final PlaybackCapabilities capabilities;

    public HelloPayload(int protocolVersion, DeviceKind deviceKind, PlaybackCapabilities capabilities) {
        if (protocolVersion < 1) throw new IllegalArgumentException("protocolVersion must be >= 1");
        if (deviceKind == null) throw new IllegalArgumentException("deviceKind required");
        if (capabilities == null) throw new IllegalArgumentException("capabilities required");
        this.protocolVersion = protocolVersion;
        this.deviceKind = deviceKind;
        this.capabilities = capabilities;
    }
}
