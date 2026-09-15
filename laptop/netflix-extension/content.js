(() => {
  const ID = "together-netflix-adapter-spike";
  if (document.getElementById(ID)) return;

  const findVideo = () => document.querySelector("video");
  const seconds = value => Number.isFinite(value) ? value.toFixed(3) : "n/a";

  const panel = document.createElement("div");
  panel.id = ID;
  Object.assign(panel.style, {
    position: "fixed", right: "16px", top: "16px", zIndex: "2147483647",
    width: "370px", padding: "12px", background: "rgba(0,0,0,.88)",
    color: "white", font: "13px/1.4 monospace", border: "1px solid #777",
    borderRadius: "8px", whiteSpace: "pre-wrap"
  });

  const status = document.createElement("div");
  const controls = document.createElement("div");
  controls.style.marginTop = "8px";
  panel.append(status, controls);

  const observe = (label, before, expectedDelta = null) => {
    const samples = [];
    let count = 0;
    const beforePosition = Number((before.match(/@ ([0-9.]+) s/) || [])[1]);
    const timer = setInterval(() => {
      const video = findVideo();
      count++;
      if (!video) {
        samples.push(`${count}: video unavailable`);
      } else {
        const delta = Number.isFinite(beforePosition) ? video.currentTime - beforePosition : null;
        const deltaText = delta == null ? "" : ` · delta ${delta.toFixed(3)} s`;
        samples.push(`${count}: ${video.paused ? "PAUSED" : "PLAYING"} @ ${seconds(video.currentTime)} s${deltaText}`);
      }
      status.dataset.lastCommand = `${label}\nBefore: ${before}\nSamples:\n${samples.join("\n")}`;
      render();
      const movedEnough = expectedDelta != null && video && Number.isFinite(beforePosition) &&
        (expectedDelta < 0 ? video.currentTime <= beforePosition - 5 : video.currentTime >= beforePosition + 5);
      if (count >= 6 || movedEnough) clearInterval(timer);
    }, 500);
  };

  // Netflix documents seeking through its own on-screen playback controls. For this
  // spike we intentionally avoid writing video.currentTime because real testing
  // showed that direct mutation can break the Netflix playback session.
  const findNetflixSeekButton = direction => {
    const wanted = direction < 0
      ? /back|rewind|previous|10 seconds/i
      : /forward|skip|next|10 seconds/i;
    const candidates = [...document.querySelectorAll("button, [role='button']")];
    return candidates.find(el => {
      if (el.closest(`#${ID}`)) return false;
      const label = [
        el.getAttribute("aria-label"),
        el.getAttribute("data-uia"),
        el.getAttribute("title"),
        el.textContent
      ].filter(Boolean).join(" ");
      return wanted.test(label);
    }) || null;
  };

  const seekViaNetflixUi = direction => {
    const video = findVideo();
    if (!video) return { result: "NO_VIDEO" };

    // Moving the pointer is normally what exposes Netflix's native player controls.
    document.dispatchEvent(new MouseEvent("mousemove", { bubbles: true, clientX: innerWidth / 2, clientY: innerHeight - 80 }));
    const button = findNetflixSeekButton(direction);
    if (!button) return { result: "UNSUPPORTED", detail: "Netflix seek control not found" };
    button.click();
    return { result: "DISPATCHED", detail: "Netflix native control clicked" };
  };

  const command = async kind => {
    const video = findVideo();
    if (!video) {
      status.dataset.lastCommand = `${kind}: NO_VIDEO`;
      return render();
    }
    const before = `${video.paused ? "PAUSED" : "PLAYING"} @ ${seconds(video.currentTime)} s`;
    try {
      if (kind === "PLAY") await video.play();
      if (kind === "PAUSE") video.pause();

      if (kind === "SEEK -10" || kind === "SEEK +10") {
        const direction = kind === "SEEK -10" ? -1 : 1;
        const outcome = seekViaNetflixUi(direction);
        status.dataset.lastCommand = `${kind}\nDispatch: ${outcome.result}\n${outcome.detail || ""}`;
        render();
        if (outcome.result === "DISPATCHED") observe(kind, before, direction * 10);
        return;
      }

      status.dataset.lastCommand = `${kind}\nDispatch: DISPATCHED`;
      observe(kind, before);
    } catch (error) {
      status.dataset.lastCommand = `${kind}\nDispatch: FAILED\n${String(error)}`;
      render();
    }
  };

  ["PLAY", "PAUSE", "SEEK -10", "SEEK +10"].forEach(kind => {
    const button = document.createElement("button");
    button.textContent = kind;
    button.style.margin = "2px";
    button.addEventListener("click", () => command(kind));
    controls.appendChild(button);
  });

  const render = () => {
    const video = findVideo();
    const snapshot = video ? [
      "Together · Laptop Netflix Adapter 0.2",
      "Video: Connected",
      `State: ${video.paused ? "PAUSED" : "PLAYING"}`,
      `Position: ${seconds(video.currentTime)} s`,
      `Duration: ${seconds(video.duration)} s`,
      `Speed: ${video.playbackRate.toFixed(2)}`,
      "Seek mode: Netflix native control",
      "",
      status.dataset.lastCommand || "Last command: none"
    ] : [
      "Together · Laptop Netflix Adapter 0.2",
      "Video: Not connected",
      "Open a Netflix title and start playback."
    ];
    status.textContent = snapshot.join("\n");
  };

  document.documentElement.appendChild(panel);
  render();
  setInterval(render, 500);
})();
