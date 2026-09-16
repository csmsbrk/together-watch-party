(() => {
  const ID = "together-netflix-adapter-spike";
  if (document.getElementById(ID)) return;

  const findVideo = () => document.querySelector("video");
  const seconds = value => Number.isFinite(value) ? value.toFixed(3) : "n/a";
  const MAX_EVENTS = 24;
  const MAX_CANDIDATES = 12;

  const panel = document.createElement("div");
  panel.id = ID;
  Object.assign(panel.style, {
    position: "fixed", right: "16px", top: "16px", zIndex: "2147483647",
    width: "430px", padding: "12px", background: "rgba(0,0,0,.88)",
    color: "white", font: "13px/1.4 monospace", border: "1px solid #777",
    borderRadius: "8px", whiteSpace: "pre-wrap", maxHeight: "80vh", overflow: "auto"
  });

  const status = document.createElement("div");
  const controls = document.createElement("div");
  controls.style.marginTop = "8px";
  panel.append(status, controls);

  let observing = false;
  let observedVideo = null;
  let baselinePosition = null;
  let events = [];
  let candidates = [];
  let lastTimeUpdatePosition = null;

  const pushEvent = (name, video, extra = "") => {
    if (!observing) return;
    const position = video && Number.isFinite(video.currentTime) ? video.currentTime : NaN;
    const delta = Number.isFinite(baselinePosition) && Number.isFinite(position) ? position - baselinePosition : NaN;
    const line = `${(performance.now() / 1000).toFixed(3)}s ${name} @ ${seconds(position)} s` +
      (Number.isFinite(delta) ? ` · baseline delta ${delta.toFixed(3)} s` : "") +
      (extra ? ` · ${extra}` : "");
    events.push(line);
    if (events.length > MAX_EVENTS) events.shift();
    render();
  };

  const handlers = {
    seeking: e => pushEvent("seeking", e.currentTarget),
    seeked: e => pushEvent("seeked", e.currentTarget),
    play: e => pushEvent("play", e.currentTarget),
    playing: e => pushEvent("playing", e.currentTarget),
    pause: e => pushEvent("pause", e.currentTarget),
    waiting: e => pushEvent("waiting", e.currentTarget),
    stalled: e => pushEvent("stalled", e.currentTarget),
    timeupdate: e => {
      const position = e.currentTarget.currentTime;
      if (lastTimeUpdatePosition == null || Math.abs(position - lastTimeUpdatePosition) >= 2) {
        const jump = lastTimeUpdatePosition == null ? "" : `jump ${(position - lastTimeUpdatePosition).toFixed(3)} s`;
        lastTimeUpdatePosition = position;
        pushEvent("timeupdate", e.currentTarget, jump);
      }
    }
  };

  const detach = () => {
    if (!observedVideo) return;
    Object.entries(handlers).forEach(([name, handler]) => observedVideo.removeEventListener(name, handler));
    observedVideo = null;
  };

  const startObservation = () => {
    detach();
    const video = findVideo();
    events = [];
    lastTimeUpdatePosition = null;
    if (!video) {
      observing = false;
      baselinePosition = null;
      events.push("No Netflix video element found.");
      return render();
    }
    observedVideo = video;
    baselinePosition = video.currentTime;
    observing = true;
    Object.entries(handlers).forEach(([name, handler]) => video.addEventListener(name, handler));
    pushEvent("OBSERVATION_STARTED", video, "Use Netflix controls normally");
  };

  const stopObservation = () => {
    if (observing && observedVideo) pushEvent("OBSERVATION_STOPPED", observedVideo);
    observing = false;
    detach();
    render();
  };

  // Read-only inspection. This does not click, dispatch input, modify currentTime,
  // or call Netflix/private player APIs. It only describes visible/accessibility DOM.
  const inspectControls = () => {
    const rows = [...document.querySelectorAll("button, [role='button'], [role='slider'], [aria-label], [data-uia]")]
      .filter(el => !el.closest(`#${ID}`))
      .map((el, index) => {
        const rect = el.getBoundingClientRect();
        const style = getComputedStyle(el);
        const visible = rect.width > 0 && rect.height > 0 && style.visibility !== "hidden" && style.display !== "none";
        const role = el.getAttribute("role") || "";
        const aria = el.getAttribute("aria-label") || "";
        const title = el.getAttribute("title") || "";
        const uia = el.getAttribute("data-uia") || "";
        const text = (el.textContent || "").replace(/\s+/g, " ").trim().slice(0, 60);
        const descriptor = [role, aria, title, uia, text].filter(Boolean).join(" | ");
        return { index, tag: el.tagName.toLowerCase(), visible, descriptor };
      })
      .filter(x => x.visible && /seek|rewind|forward|back|skip|progress|scrub|time|10|slider/i.test(x.descriptor))
      .slice(0, MAX_CANDIDATES);

    candidates = rows.map((x, i) => `${i + 1}. <${x.tag}> ${x.descriptor || "(no accessible descriptor)"}`);
    if (!candidates.length) candidates = ["No matching visible control candidates found."];
    render();
  };

  const addButton = (label, fn) => {
    const button = document.createElement("button");
    button.textContent = label;
    button.style.margin = "2px";
    button.addEventListener("click", fn);
    controls.appendChild(button);
  };

  addButton("START OBSERVATION", startObservation);
  addButton("INSPECT CONTROLS", inspectControls);
  addButton("STOP", stopObservation);
  addButton("CLEAR", () => { events = []; candidates = []; render(); });

  const render = () => {
    const video = findVideo();
    const snapshot = [
      "Together · Laptop Netflix Adapter 0.4",
      "Mode: read-only seek control inspector",
      `Video: ${video ? "Connected" : "Not connected"}`,
      ...(video ? [
        `State: ${video.paused ? "PAUSED" : "PLAYING"}`,
        `Position: ${seconds(video.currentTime)} s`,
        `Duration: ${seconds(video.duration)} s`,
        `Speed: ${video.playbackRate.toFixed(2)}`
      ] : []),
      `Observing: ${observing ? "YES" : "NO"}`,
      "",
      "Control candidates:",
      candidates.length ? candidates.join("\n") : "Not inspected yet.",
      "",
      "Trace:",
      events.length ? events.join("\n") : "No events yet."
    ];
    status.textContent = snapshot.join("\n");
  };

  document.documentElement.appendChild(panel);
  render();
  setInterval(() => {
    if (observing && observedVideo && !document.contains(observedVideo)) {
      pushEvent("VIDEO_REMOVED", observedVideo);
      observing = false;
      detach();
    }
    render();
  }, 500);
})();
