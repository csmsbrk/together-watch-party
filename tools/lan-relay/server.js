// Together Milestone 4 LAN relay v0.1
// Zero-dependency development relay. Not production infrastructure.
// Usage: node server.js [port]

const http = require('http');
const crypto = require('crypto');

const port = Number(process.argv[2] || 8765);
const clients = new Map();

function send(socket, payload) {
  if (socket.destroyed) return;
  const body = Buffer.from(payload);
  const length = body.length;
  let header;
  if (length < 126) {
    header = Buffer.from([0x81, length]);
  } else if (length < 65536) {
    header = Buffer.alloc(4);
    header[0] = 0x81;
    header[1] = 126;
    header.writeUInt16BE(length, 2);
  } else {
    throw new Error('Message too large for Together LAN spike');
  }
  socket.write(Buffer.concat([header, body]));
}

function decodeFrames(buffer) {
  const frames = [];
  let offset = 0;
  while (offset + 2 <= buffer.length) {
    const b1 = buffer[offset];
    const b2 = buffer[offset + 1];
    const opcode = b1 & 0x0f;
    const masked = (b2 & 0x80) !== 0;
    let length = b2 & 0x7f;
    let header = 2;
    if (length === 126) {
      if (offset + 4 > buffer.length) break;
      length = buffer.readUInt16BE(offset + 2);
      header = 4;
    } else if (length === 127) {
      throw new Error('64-bit WebSocket frames not supported in LAN spike');
    }
    const maskBytes = masked ? 4 : 0;
    const total = header + maskBytes + length;
    if (offset + total > buffer.length) break;
    const maskOffset = offset + header;
    const dataOffset = maskOffset + maskBytes;
    const data = Buffer.from(buffer.subarray(dataOffset, dataOffset + length));
    if (masked) {
      const mask = buffer.subarray(maskOffset, maskOffset + 4);
      for (let i = 0; i < data.length; i++) data[i] ^= mask[i % 4];
    }
    frames.push({ opcode, text: data.toString('utf8') });
    offset += total;
  }
  return { frames, remainder: buffer.subarray(offset) };
}

const server = http.createServer((req, res) => {
  res.writeHead(200, { 'content-type': 'text/plain' });
  res.end('Together LAN relay v0.1\n');
});

server.on('upgrade', (req, socket) => {
  if (req.url !== '/party') return socket.destroy();
  const key = req.headers['sec-websocket-key'];
  if (!key) return socket.destroy();
  const accept = crypto.createHash('sha1')
    .update(key + '258EAFA5-E914-47DA-95CA-C5AB0DC85B11')
    .digest('base64');
  socket.write(
    'HTTP/1.1 101 Switching Protocols\r\n' +
    'Upgrade: websocket\r\n' +
    'Connection: Upgrade\r\n' +
    `Sec-WebSocket-Accept: ${accept}\r\n\r\n`
  );

  const id = crypto.randomUUID();
  clients.set(id, { socket, buffer: Buffer.alloc(0) });
  console.log(`[connect] ${id} (${clients.size} clients)`);

  socket.on('data', chunk => {
    const client = clients.get(id);
    if (!client) return;
    client.buffer = Buffer.concat([client.buffer, chunk]);
    let decoded;
    try { decoded = decodeFrames(client.buffer); }
    catch (error) { console.error(error); return socket.destroy(); }
    client.buffer = decoded.remainder;
    for (const frame of decoded.frames) {
      if (frame.opcode === 0x8) return socket.end();
      if (frame.opcode !== 0x1) continue;
      console.log(`[message] ${id}: ${frame.text.slice(0, 300)}`);
      for (const [otherId, other] of clients) {
        if (otherId !== id) send(other.socket, frame.text);
      }
    }
  });

  const cleanup = () => {
    clients.delete(id);
    console.log(`[disconnect] ${id} (${clients.size} clients)`);
  };
  socket.on('close', cleanup);
  socket.on('error', cleanup);
});

server.listen(port, '0.0.0.0', () => {
  console.log(`Together LAN relay listening on ws://0.0.0.0:${port}/party`);
  console.log('Use the laptop LAN IPv4 address from the Android device, e.g. ws://192.168.1.20:' + port + '/party');
});
