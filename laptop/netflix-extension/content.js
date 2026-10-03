(() => {
  const ID = "together-netflix-adapter-spike";
  if (document.getElementById(ID)) return;

  const RELAY_URL = "ws://127.0.0.1:8765/party";
  const PARTY_ID = "local-party-v0.1";
  const PARTICIPANT_ID = "laptop-host";
  const findVideo = () => document.querySelector("video");
  const seconds = value => Number.isFinite(value) ? value.toFixed(3) : "n/a";
  const MAX_EVENTS = 18;

  const panel = document.createElement("div");
  panel.id = ID;
  Object.assign(panel.style, {
    position: "fixed", right: "16px", top: "16px", zIndex: "2147483647",
    width: "430px", padding: "12px", background: "rgba(0,0,0,.88)", color: "white",
    font: "13px/1.4 monospace", border: "1px solid #777", borderRadius: "8px",
    whiteSpace: "pre-wrap", maxHeight: "80vh", overflow: "auto"
  });
  const status = document.createElement("div");
  const controls = document.createElement("div");
  controls.style.marginTop = "8px";
  panel.append(status, controls);

  let events = [];
  let commandResult = "No command yet.";
  let commandInFlight = false;
  let socket = null;
  let networkState = "DISCONNECTED";
  let sequenceNumber = 0;
  let lastSent = "none";

  const log = line => { events.push(line); if (events.length > MAX_EVENTS) events.shift(); render(); };

  const connectRelay = () => {
    if (socket && (socket.readyState === WebSocket.OPEN || socket.readyState === WebSocket.CONNECTING)) return;
    networkState = "CONNECTING"; render();
    try { socket = new WebSocket(RELAY_URL); }
    catch (error) { networkState = `ERROR ${String(error)}`; return render(); }
    socket.addEventListener("open", () => { networkState = "CONNECTED"; log("LAN relay connected"); });
    socket.addEventListener("close", () => { networkState = "DISCONNECTED"; socket = null; render(); });
    socket.addEventListener("error", () => { networkState = "ERROR"; render(); });
  };

  const sendSnapshot = () => {
    const video = findVideo();
    if (!video) { lastSent = "NO_VIDEO"; return render(); }
    if (!socket || socket.readyState !== WebSocket.OPEN) { lastSent = "NOT_CONNECTED"; return render(); }
    const envelope = {
      partyId: PARTY_ID,
      participantId: PARTICIPANT_ID,
      sequenceNumber: ++sequenceNumber,
      type: "PLAYBACK_STATE",
      payload: {
        state: video.paused ? "PAUSED" : "PLAYING",
        positionMs: Math.round(video.currentTime * 1000),
        durationMs: Number.isFinite(video.duration) ? Math.round(video.duration * 1000) : null,
        playbackSpeed: video.playbackRate,
        capturedAt: Date.now()
      }
    };
    socket.send(JSON.stringify(envelope));
    lastSent = `#${sequenceNumber} ${envelope.payload.state} @ ${seconds(video.currentTime)} s`;
    log(`sent ${lastSent}`);
  };

  const waitForSeek = (video, before, expectedDirection) => new Promise(resolve => {
    let finished = false; const started = performance.now();
    const finish = result => { if (finished) return; finished = true; clearInterval(timer); video.removeEventListener("seeking", onSeeking); video.removeEventListener("seeked", onSeeked); resolve(result); };
    const onSeeking = () => log(`seeking @ ${seconds(video.currentTime)} s`);
    const onSeeked = () => { const delta = video.currentTime - before; log(`seeked @ ${seconds(video.currentTime)} s · delta ${delta.toFixed(3)} s`); const ok = expectedDirection < 0 ? delta <= -5 : delta >= 5; if (ok) finish({ok:true,delta}); };
    video.addEventListener("seeking", onSeeking); video.addEventListener("seeked", onSeeked);
    const timer = setInterval(() => { const delta = video.currentTime-before; const ok=expectedDirection<0?delta<=-5:delta>=5; if(ok)finish({ok:true,delta}); else if(performance.now()-started>=3000)finish({ok:false,delta}); },500);
  });

  const nativeSeek = async direction => {
    if (commandInFlight) return; const video=findVideo(); if(!video){commandResult="NO_VIDEO";return render();}
    const selector=direction<0?'[data-uia="control-back10"]':'[data-uia="control-forward10"]'; const control=document.querySelector(selector);
    if(!control||control.closest(`#${ID}`)){commandResult=`${direction<0?"SEEK -10":"SEEK +10"}: UNSUPPORTED`;return render();}
    const before=video.currentTime; events=[]; commandInFlight=true; commandResult=`${direction<0?"SEEK -10":"SEEK +10"}\nBefore: ${seconds(before)} s`;
    try { const observation=waitForSeek(video,before,direction); control.click(); const result=await observation; commandResult=`${direction<0?"SEEK -10":"SEEK +10"}\nBefore: ${seconds(before)} s\nAfter: ${seconds(video.currentTime)} s\nDelta: ${result.delta.toFixed(3)} s\nObserved: ${result.ok?"OBSERVED_SUCCESS":"OBSERVED_NO_CHANGE"}`; }
    finally { commandInFlight=false; render(); }
  };

  const addButton=(label,fn)=>{const b=document.createElement("button");b.textContent=label;b.style.margin="2px";b.addEventListener("click",fn);controls.appendChild(b);};
  addButton("CONNECT LAN",connectRelay);
  addButton("SEND SNAPSHOT",sendSnapshot);
  addButton("TEST SEEK -10",()=>nativeSeek(-1));
  addButton("TEST SEEK +10",()=>nativeSeek(1));

  const render=()=>{
    const video=findVideo();
    status.textContent=[
      "Together · Laptop Netflix Adapter 0.6",
      "Milestone 4 · real LAN transport gate",
      `Video: ${video?"Connected":"Not connected"}`,
      ...(video?[`State: ${video.paused?"PAUSED":"PLAYING"}`,`Position: ${seconds(video.currentTime)} s`,`Duration: ${seconds(video.duration)} s`,`Speed: ${video.playbackRate.toFixed(2)}`]:[]),
      `LAN relay: ${networkState}`,
      `Endpoint: ${RELAY_URL}`,
      `Last sent: ${lastSent}`,
      "",
      "Command:",commandResult,"","Events:",events.length?events.join("\n"):"none"
    ].join("\n");
  };

  document.documentElement.appendChild(panel); render(); setInterval(render,500);
})();
