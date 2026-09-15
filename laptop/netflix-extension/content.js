(() => {
  const ID = "together-netflix-adapter-spike";
  if (document.getElementById(ID)) return;

  const findVideo = () => document.querySelector("video");
  const seconds = value => Number.isFinite(value) ? value.toFixed(3) : "n/a";

  const panel = document.createElement("div");
  panel.id = ID;
  Object.assign(panel.style, {
    position: "fixed", right: "16px", top: "16px", zIndex: "2147483647",
    width: "340px", padding: "12px", background: "rgba(0,0,0,.88)",
    color: "white", font: "13px/1.4 monospace", border: "1px solid #777",
    borderRadius: "8px", whiteSpace: "pre-wrap"
  });

  const status = document.createElement("div");
  const controls = document.createElement("div");
  controls.style.marginTop = "8px";
  panel.append(status, controls);

  const observe = (label, before, target = null) => {
    const samples = [];
    let count = 0;
    const timer = setInterval(() => {
      const video = findVideo();
      count++;
      if (!video) {
        samples.push(`${count}: video unavailable`);
      } else {
        const error = target == null ? "" : ` · target error ${Math.abs(video.currentTime - target).toFixed(3)} s`;
        samples.push(`${count}: ${video.paused ? "PAUSED" : "PLAYING"} @ ${seconds(video.currentTime)} s${error}`);
      }
      status.dataset.lastCommand = `${label}\nBefore: ${before}\nSamples:\n${samples.join("\n")}`;
      render();
      if (count >= 6 || (target != null && video && Math.abs(video.currentTime - target) <= 2.5)) clearInterval(timer);
    }, 500);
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
      let target = null;
      if (kind === "SEEK -10") target = Math.max(0, video.currentTime - 10);
      if (kind === "SEEK +10") target = Math.min(Number.isFinite(video.duration) ? video.duration : Infinity, video.currentTime + 10);
      if (target != null) video.currentTime = target;
      status.dataset.lastCommand = `${kind}\nDispatch: DISPATCHED`;
      observe(kind, before, target);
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
      "Together · Laptop Netflix Adapter 0.1",
      "Video: Connected",
      `State: ${video.paused ? "PAUSED" : "PLAYING"}`,
      `Position: ${seconds(video.currentTime)} s`,
      `Duration: ${seconds(video.duration)} s`,
      `Speed: ${video.playbackRate.toFixed(2)}`,
      "",
      status.dataset.lastCommand || "Last command: none"
    ] : [
      "Together · Laptop Netflix Adapter 0.1",
      "Video: Not connected",
      "Open a Netflix title and start playback."
    ];
    status.textContent = snapshot.join("\n");
  };

  document.documentElement.appendChild(panel);
  render();
  setInterval(render, 500);
})();
