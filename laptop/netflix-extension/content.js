(() => {
  const ID = "together-netflix-adapter-spike";
  if (document.getElementById(ID)) return;

  const findVideo = () => document.querySelector("video");
  const seconds = value => Number.isFinite(value) ? value.toFixed(3) : "n/a";
  const MAX_EVENTS = 24;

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

  let events = [];
  let commandResult = "No command yet.";
  let commandInFlight = false;

  const log = line => {
    events.push(line);
    if (events.length > MAX_EVENTS) events.shift();
    render();
  };

  const waitForSeek = (video, before, expectedDirection) => new Promise(resolve => {
    let finished = false;
    const started = performance.now();
    const finish = result => {
      if (finished) return;
      finished = true;
      clearInterval(timer);
      video.removeEventListener("seeking", onSeeking);
      video.removeEventListener("seeked", onSeeked);
      resolve(result);
    };
    const onSeeking = () => log(`seeking @ ${seconds(video.currentTime)} s`);
    const onSeeked = () => {
      const delta = video.currentTime - before;
      log(`seeked @ ${seconds(video.currentTime)} s · delta ${delta.toFixed(3)} s`);
      const correctDirection = expectedDirection < 0 ? delta <= -5 : delta >= 5;
      if (correctDirection) finish({ ok: true, delta });
    };
    video.addEventListener("seeking", onSeeking);
    video.addEventListener("seeked", onSeeked);
    const timer = setInterval(() => {
      const delta = video.currentTime - before;
      log(`sample @ ${seconds(video.currentTime)} s · delta ${delta.toFixed(3)} s`);
      const correctDirection = expectedDirection < 0 ? delta <= -5 : delta >= 5;
      if (correctDirection) finish({ ok: true, delta });
      else if (performance.now() - started >= 3000) finish({ ok: false, delta });
    }, 500);
  });

  const nativeSeek = async direction => {
    if (commandInFlight) return;
    const video = findVideo();
    if (!video) {
      commandResult = "NO_VIDEO";
      return render();
    }

    const selector = direction < 0
      ? '[data-uia="control-back10"]'
      : '[data-uia="control-forward10"]';
    const control = document.querySelector(selector);
    if (!control || control.closest(`#${ID}`)) {
      commandResult = `${direction < 0 ? "SEEK -10" : "SEEK +10"}: UNSUPPORTED\n${selector} not found`;
      return render();
    }

    const before = video.currentTime;
    events = [];
    commandInFlight = true;
    commandResult = `${direction < 0 ? "SEEK -10" : "SEEK +10"}\nBefore: ${seconds(before)} s\nDispatch: exact Netflix control click`;
    render();

    try {
      const observation = waitForSeek(video, before, direction);
      control.click();
      const result = await observation;
      commandResult = `${direction < 0 ? "SEEK -10" : "SEEK +10"}\nBefore: ${seconds(before)} s\nAfter: ${seconds(video.currentTime)} s\nDelta: ${result.delta.toFixed(3)} s\nObserved: ${result.ok ? "OBSERVED_SUCCESS" : "OBSERVED_NO_CHANGE"}`;
    } catch (error) {
      commandResult = `${direction < 0 ? "SEEK -10" : "SEEK +10"}\nFAILED: ${String(error)}`;
    } finally {
      commandInFlight = false;
      render();
    }
  };

  const addButton = (label, fn) => {
    const button = document.createElement("button");
    button.textContent = label;
    button.style.margin = "2px";
    button.addEventListener("click", fn);
    controls.appendChild(button);
  };

  addButton("TEST SEEK -10", () => nativeSeek(-1));
  addButton("TEST SEEK +10", () => nativeSeek(1));
  addButton("CLEAR", () => { events = []; commandResult = "No command yet."; render(); });

  const render = () => {
    const video = findVideo();
    const back = document.querySelector('[data-uia="control-back10"]');
    const forward = document.querySelector('[data-uia="control-forward10"]');
    const snapshot = [
      "Together · Laptop Netflix Adapter 0.5",
      "Mode: exact Netflix native seek-control test",
      `Video: ${video ? "Connected" : "Not connected"}`,
      ...(video ? [
        `State: ${video.paused ? "PAUSED" : "PLAYING"}`,
        `Position: ${seconds(video.currentTime)} s`,
        `Duration: ${seconds(video.duration)} s`,
        `Speed: ${video.playbackRate.toFixed(2)}`
      ] : []),
      `Back control: ${back ? "FOUND" : "NOT FOUND"}`,
      `Forward control: ${forward ? "FOUND" : "NOT FOUND"}`,
      "",
      "Command:",
      commandResult,
      "",
      "Observation:",
      events.length ? events.join("\n") : "No samples yet."
    ];
    status.textContent = snapshot.join("\n");
  };

  document.documentElement.appendChild(panel);
  render();
  setInterval(render, 500);
})();
