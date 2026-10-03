# Together LAN Relay v0.1

Development-only transport for Milestone 4. It proves real laptop ↔ Android message delivery before cloud infrastructure or synchronization behaviour is added.

## Run

Requires Node.js only; there are no npm dependencies.

```bash
node tools/lan-relay/server.js
```

Default endpoint: `ws://<laptop-LAN-IP>:8765/party`.

Laptop and Android should be on the same local network. The laptop firewall must allow inbound TCP 8765 for the test.

## First acceptance gate

1. Start this relay on the laptop.
2. Connect the laptop Together endpoint to `ws://localhost:8765/party`.
3. Connect Android Together to `ws://<laptop-LAN-IP>:8765/party`.
4. Send a canonical `PLAYBACK_STATE` envelope from the laptop.
5. Android displays the received party/participant/sequence and playback state/position.

This first gate proves transport only. It must not automatically control Netflix yet.

## Security / scope

This relay has no authentication, TLS, persistence, room isolation, rate limiting, or Internet exposure protections. It is intentionally LAN-only development infrastructure and must not be deployed publicly.
