(() => {
  "use strict";

  // ---------- Helpers ----------
  const $ = (id) => document.getElementById(id);
  const uid = () => Math.random().toString(36).slice(2, 10) + Date.now().toString(36).slice(-4);
  const clamp = (v, min, max) => Math.max(min, Math.min(max, v));

  const ASPECTS = {
    "16:9": { w: 1920, h: 1080, previewW: 1280, previewH: 720 },
    "9:16": { w: 1080, h: 1920, previewW: 540, previewH: 960 },
    "1:1":  { w: 1080, h: 1080, previewW: 720, previewH: 720 },
    "4:5":  { w: 1080, h: 1350, previewW: 640, previewH: 800 }
  };

  const HEADBOP_PRESETS = {
    soft:           { label: "Soft",           zoom: 12, rot: 1.5, shake: 4,  rgb: 2,  glow: 22, flash: 0.14, cutsPerBeat: 4, ease: "easeInOut" },
    smooth:         { label: "Smooth",         zoom: 18, rot: 2.5, shake: 6,  rgb: 3,  glow: 32, flash: 0.18, cutsPerBeat: 4, ease: "easeInOut" },
    aggressive:     { label: "Aggressive",     zoom: 34, rot: 7,   shake: 18, rgb: 12, glow: 28, flash: 0.45, cutsPerBeat: 2, ease: "punch" },
    fast:           { label: "Fast",           zoom: 28, rot: 5,   shake: 12, rgb: 8,  glow: 25, flash: 0.32, cutsPerBeat: 1, ease: "easeOut" },
    cinematic:      { label: "Cinematic",      zoom: 14, rot: 1.8, shake: 4,  rgb: 2,  glow: 48, flash: 0.22, cutsPerBeat: 4, ease: "easeInOut" },
    funk:           { label: "Funk",           zoom: 26, rot: 6,   shake: 10, rgb: 7,  glow: 30, flash: 0.3,  cutsPerBeat: 2, ease: "punch" },
    phonk:          { label: "Phonk",          zoom: 36, rot: 8,   shake: 16, rgb: 14, glow: 38, flash: 0.5,  cutsPerBeat: 2, ease: "punch" },
    brazilian_funk: { label: "Brazilian Funk", zoom: 40, rot: 9,   shake: 20, rgb: 16, glow: 42, flash: 0.55, cutsPerBeat: 1, ease: "punch" },
    velocity:       { label: "Velocity",       zoom: 30, rot: 4,   shake: 9,  rgb: 6,  glow: 35, flash: 0.28, cutsPerBeat: 2, ease: "easeOut" },
    glitch:         { label: "Glitch",         zoom: 24, rot: 7,   shake: 22, rgb: 22, glow: 24, flash: 0.48, cutsPerBeat: 1, ease: "linear" },
    experimental:   { label: "Experimental",   zoom: 38, rot: 12,  shake: 18, rgb: 18, glow: 50, flash: 0.42, cutsPerBeat: 2, ease: "punch" }
  };

  const DEFAULT_FX = () => ({
    bright: 100, contrast: 100, sat: 100, hue: 0, blur: 0, rgb: 0, glow: 0, vignette: 0, shake: 0
  });

  // ---------- State ----------
  const mediaElements = new Map(); // mediaId -> HTMLVideoElement | HTMLImageElement
  const mediaFiles = new Map();    // mediaId -> { id, name, type, url, duration }
  let audioEl = null;
  let audioCtx = null;
  let audioMediaSource = null;
  let audioMeta = null; // { name, url, duration, bpm, beats: [], kicks: [], drops: [] }

  let state = createInitialState();
  let selectedId = state.layers[1]?.id || state.layers[0]?.id || null;
  let playhead = 0; // seconds
  let isPlaying = false;
  let lastFrameTs = 0;
  let rafId = null;
  let zoomPxPerSec = 100;
  let undoStack = [];
  let redoStack = [];
  let isExporting = false;
  let hbMovementMult = 1.0;

  function createInitialState(opts = {}) {
    const dur = clamp(Number(opts.duration) || 12, 3, 120);
    return {
      id: opts.id || uid(),
      updatedAt: Date.now(),
      name: opts.name || "VYRA Studio Edit",
      aspect: opts.aspect || "16:9",
      duration: dur,
      bg: "#07090F",
      beats: generateBeatGrid(dur, 132).beats,
      drops: generateBeatGrid(dur, 132).drops,
      kicks: generateBeatGrid(dur, 132).kicks,
      bpm: 132,
      hbFlashTimes: [],
      hbPulseAmp: 0,
      layers: [
        {
          id: uid(), name: "Gradient Backdrop", type: "solid",
          start: 0, duration: 12, x: 0, y: 0, scale: 100, rotation: 0, opacity: 100,
          blend: "source-over", fill: "#11162a", shapeKind: "rect",
          fx: { ...DEFAULT_FX(), vignette: 45 }, keyframes: []
        },
        {
          id: uid(), name: "Neon Ring", type: "shape",
          start: 0, duration: 12, x: 0, y: 0, scale: 85, rotation: 0, opacity: 70,
          blend: "lighter", fill: "#00E5FF", shapeKind: "circle",
          fx: { ...DEFAULT_FX(), glow: 55 },
          keyframes: [
            { id: uid(), prop: "scale", time: 0, value: 65, ease: "easeOut" },
            { id: uid(), prop: "scale", time: 2, value: 115, ease: "easeInOut" },
            { id: uid(), prop: "rotation", time: 0, value: 0, ease: "linear" },
            { id: uid(), prop: "rotation", time: 12, value: 180, ease: "linear" }
          ]
        },
        {
          id: uid(), name: "Hero Title", type: "text",
          start: 0, duration: 12, x: 0, y: 0, scale: 100, rotation: 0, opacity: 100,
          blend: "source-over", text: "VYRA STUDIO", fontSize: 104,
          color: "#F3F5FA", stroke: "#00E5FF",
          fx: { ...DEFAULT_FX(), glow: 42 },
          keyframes: [
            { id: uid(), prop: "scale", time: 0, value: 135, ease: "punch" },
            { id: uid(), prop: "scale", time: 0.6, value: 100, ease: "easeOut" }
          ]
        }
      ]
    };
  }

  function generateBeatGrid(durationSec, bpm) {
    const step = 60 / clamp(bpm, 60, 200);
    const beats = [];
    const kicks = [];
    const drops = [];
    let i = 0;
    for (let t = 0; t < durationSec; t += step) {
      const rounded = Math.round(t * 1000) / 1000;
      beats.push(rounded);
      if (i % 2 === 0) kicks.push(rounded);
      if (i > 0 && i % 8 === 0) drops.push(rounded);
      i++;
    }
    return { beats, kicks, drops };
  }

  function snapshot() {
    undoStack.push(JSON.stringify(state));
    if (undoStack.length > 30) undoStack.shift();
    redoStack = [];
    syncUndoButtons();
    autosave();
  }

  function syncUndoButtons() {
    $("btn-undo").disabled = undoStack.length === 0;
    $("btn-redo").disabled = redoStack.length === 0;
  }

  function undo() {
    if (!undoStack.length) return;
    redoStack.push(JSON.stringify(state));
    state = JSON.parse(undoStack.pop());
    if (!state.layers.some((l) => l.id === selectedId)) selectedId = state.layers[0]?.id || null;
    syncAllUI();
    toast("Undid last change");
  }

  function redo() {
    if (!redoStack.length) return;
    undoStack.push(JSON.stringify(state));
    state = JSON.parse(redoStack.pop());
    if (!state.layers.some((l) => l.id === selectedId)) selectedId = state.layers[0]?.id || null;
    syncAllUI();
    toast("Redid change");
  }

  const PROJECTS_KEY = "vyra_web_projects";

  function loadProjectList() {
    try {
      const raw = localStorage.getItem(PROJECTS_KEY);
      const list = raw ? JSON.parse(raw) : [];
      return Array.isArray(list) ? list : [];
    } catch (_) {
      return [];
    }
  }

  function saveProjectList(list) {
    try {
      localStorage.setItem(PROJECTS_KEY, JSON.stringify(list));
    } catch (_) {}
  }

  function autosave() {
    try {
      if (!state.id) state.id = uid();
      state.updatedAt = Date.now();
      const clean = { ...state, layers: state.layers.map((l) => ({ ...l })) };
      localStorage.setItem("vyra_web_autosave", JSON.stringify(clean));
      const list = loadProjectList().filter((p) => p.id !== clean.id);
      list.unshift(clean);
      saveProjectList(list.slice(0, 24));
    } catch (_) {}
  }

  function toast(msg) {
    const el = $("toast");
    el.textContent = msg;
    el.hidden = false;
    clearTimeout(toast._t);
    toast._t = setTimeout(() => { el.hidden = true; }, 2600);
  }

  // ---------- Easing & Keyframe Evaluation ----------
  function easeVal(t, type) {
    t = clamp(t, 0, 1);
    switch (type) {
      case "easeIn": return t * t;
      case "easeOut": return 1 - Math.pow(1 - t, 3);
      case "easeInOut": return t < 0.5 ? 2 * t * t : 1 - Math.pow(-2 * t + 2, 2) / 2;
      case "punch": {
        const c1 = 1.70158;
        const c3 = c1 + 1;
        return 1 + c3 * Math.pow(t - 1, 3) + c1 * Math.pow(t - 1, 2);
      }
      default: return t;
    }
  }

  function evalProp(layer, prop, globalTime) {
    const base = layer[prop] ?? 0;
    const kfs = (layer.keyframes || [])
      .filter((k) => k.prop === prop)
      .sort((a, b) => a.time - b.time);
    if (!kfs.length) return base;
    if (globalTime <= kfs[0].time) return kfs[0].value;
    if (globalTime >= kfs[kfs.length - 1].time) return kfs[kfs.length - 1].value;
    for (let i = 0; i < kfs.length - 1; i++) {
      const a = kfs[i];
      const b = kfs[i + 1];
      if (globalTime >= a.time && globalTime <= b.time) {
        const span = Math.max(0.0001, b.time - a.time);
        const f = easeVal((globalTime - a.time) / span, b.ease || a.ease || "linear");
        return a.value + (b.value - a.value) * f;
      }
    }
    return base;
  }

  // ---------- Canvas Compositor ----------
  const canvas = $("preview-canvas");
  const ctx = canvas.getContext("2d");

  function applyCanvasAspect() {
    const a = ASPECTS[state.aspect] || ASPECTS["16:9"];
    canvas.width = a.previewW;
    canvas.height = a.previewH;
    $("hud-res").textContent = `${a.w}×${a.h} · 30fps`;
    renderFrame(playhead);
  }

  function drawMediaCover(targetCtx, media, w, h) {
    const mw = media.videoWidth || media.naturalWidth || w;
    const mh = media.videoHeight || media.naturalHeight || h;
    if (!mw || !mh) return;
    const scale = Math.max(w / mw, h / mh);
    const dw = mw * scale;
    const dh = mh * scale;
    targetCtx.drawImage(media, -dw / 2, -dh / 2, dw, dh);
  }

  function drawSingleLayer(targetCtx, layer, t, W, H) {
    if (t < layer.start || t > layer.start + layer.duration) return;
    if (layer.type === "audio") return;

    const fx = layer.fx || DEFAULT_FX();
    const px = (evalProp(layer, "x", t) / 100) * (W / 2);
    const py = (evalProp(layer, "y", t) / 100) * (H / 2);
    const sc = evalProp(layer, "scale", t) / 100;
    const rot = (evalProp(layer, "rotation", t) * Math.PI) / 180;
    const op = clamp(evalProp(layer, "opacity", t) / 100, 0, 1);

    const shakeMag = fx.shake || 0;
    const sx = shakeMag ? Math.sin(t * 97.3) * shakeMag * (W / 1080) : 0;
    const sy = shakeMag ? Math.cos(t * 113.1) * shakeMag * (H / 1080) : 0;

    targetCtx.save();
    targetCtx.globalAlpha = op;
    targetCtx.globalCompositeOperation = layer.blend || "source-over";
    targetCtx.translate(W / 2 + px + sx, H / 2 + py + sy);
    targetCtx.rotate(rot);
    targetCtx.scale(sc, sc);

    const filterParts = [];
    if (fx.bright !== 100) filterParts.push(`brightness(${fx.bright}%)`);
    if (fx.contrast !== 100) filterParts.push(`contrast(${fx.contrast}%)`);
    if (fx.sat !== 100) filterParts.push(`saturate(${fx.sat}%)`);
    if (fx.hue !== 0) filterParts.push(`hue-rotate(${fx.hue}deg)`);
    if (fx.blur > 0) filterParts.push(`blur(${fx.blur}px)`);
    targetCtx.filter = filterParts.length ? filterParts.join(" ") : "none";

    if (fx.glow > 0) {
      targetCtx.shadowColor = layer.type === "text" ? (layer.stroke || "#00E5FF") : (layer.fill || "#00E5FF");
      targetCtx.shadowBlur = (fx.glow / 100) * 44;
    }

    const drawContent = (offsetX = 0, tintMode = null) => {
      targetCtx.save();
      if (offsetX) targetCtx.translate(offsetX, 0);
      if (layer.type === "solid") {
        const g = targetCtx.createLinearGradient(-W / 2, -H / 2, W / 2, H / 2);
        g.addColorStop(0, layer.fill || "#11162a");
        g.addColorStop(1, "#07090f");
        targetCtx.fillStyle = g;
        targetCtx.fillRect(-W / 2, -H / 2, W, H);
      } else if (layer.type === "shape") {
        const r = Math.min(W, H) * 0.28;
        targetCtx.strokeStyle = layer.fill || "#00E5FF";
        targetCtx.fillStyle = (layer.fill || "#00E5FF") + "24";
        targetCtx.lineWidth = Math.max(4, Math.min(W, H) * 0.012);
        if (layer.shapeKind === "circle") {
          targetCtx.beginPath();
          targetCtx.arc(0, 0, r, 0, Math.PI * 2);
          targetCtx.fill();
          targetCtx.stroke();
        } else if (layer.shapeKind === "diamond") {
          targetCtx.beginPath();
          targetCtx.moveTo(0, -r);
          targetCtx.lineTo(r, 0);
          targetCtx.lineTo(0, r);
          targetCtx.lineTo(-r, 0);
          targetCtx.closePath();
          targetCtx.fill();
          targetCtx.stroke();
        } else {
          const rw = r * 1.9, rh = r * 1.15;
          targetCtx.beginPath();
          targetCtx.roundRect(-rw / 2, -rh / 2, rw, rh, 28);
          targetCtx.fill();
          targetCtx.stroke();
        }
      } else if (layer.type === "text") {
        const fs = (layer.fontSize || 96) * (W / 1280);
        targetCtx.font = `700 ${fs}px "Space Grotesk", "Inter", sans-serif`;
        targetCtx.textAlign = "center";
        targetCtx.textBaseline = "middle";
        const label = layer.text || "TEXT";
        if (tintMode === "r") {
          targetCtx.fillStyle = "rgba(255, 50, 90, 0.55)";
          targetCtx.fillText(label, 0, 0);
        } else if (tintMode === "b") {
          targetCtx.fillStyle = "rgba(0, 229, 255, 0.55)";
          targetCtx.fillText(label, 0, 0);
        } else {
          if (layer.stroke) {
            targetCtx.lineWidth = Math.max(2, fs * 0.045);
            targetCtx.strokeStyle = layer.stroke;
            targetCtx.strokeText(label, 0, 0);
          }
          targetCtx.fillStyle = layer.color || "#F3F5FA";
          targetCtx.fillText(label, 0, 0);
        }
      } else if (layer.type === "image" || layer.type === "video") {
        const el = mediaElements.get(layer.mediaId);
        if (el) {
          if (layer.type === "video") {
            const targetTime = clamp((t - layer.start) + (layer.sourceOffset || 0), 0, (el.duration || 100) - 0.01);
            if (!isPlaying && Math.abs(el.currentTime - targetTime) > 0.06) {
              try { el.currentTime = targetTime; } catch (_) {}
            }
          }
          drawMediaCover(targetCtx, el, W, H);
        } else {
          // Placeholder for reloaded project missing blob URL
          targetCtx.fillStyle = "#182036";
          targetCtx.fillRect(-W / 2, -H / 2, W, H);
          targetCtx.fillStyle = "#687288";
          targetCtx.font = `600 ${Math.round(W * 0.025)}px Inter, sans-serif`;
          targetCtx.textAlign = "center";
          targetCtx.fillText(`Re-import: ${layer.name}`, 0, 0);
        }
      }
      targetCtx.restore();
    };

    if (fx.rgb > 0) {
      targetCtx.save();
      targetCtx.globalAlpha = op * 0.6;
      drawContent(-fx.rgb * (W / 1080), "r");
      drawContent(fx.rgb * (W / 1080), "b");
      targetCtx.restore();
    }
    drawContent(0, null);
    targetCtx.filter = "none";
    targetCtx.shadowBlur = 0;
    targetCtx.restore();

    if (fx.vignette > 0) {
      const vg = targetCtx.createRadialGradient(W / 2, H / 2, Math.min(W, H) * 0.25, W / 2, H / 2, Math.max(W, H) * 0.7);
      vg.addColorStop(0, "rgba(0,0,0,0)");
      vg.addColorStop(1, `rgba(0,0,0,${(fx.vignette / 100) * 0.85})`);
      targetCtx.fillStyle = vg;
      targetCtx.fillRect(0, 0, W, H);
    }
  }

  function renderFrame(t, targetCtx = ctx, W = canvas.width, H = canvas.height) {
    targetCtx.save();
    targetCtx.globalAlpha = 1;
    targetCtx.globalCompositeOperation = "source-over";
    targetCtx.filter = "none";
    targetCtx.fillStyle = state.bg || "#07090F";
    targetCtx.fillRect(0, 0, W, H);

    for (const layer of state.layers) {
      drawSingleLayer(targetCtx, layer, t, W, H);
    }

    // Drop flash hits from Auto Headbop
    if (state.hbFlashTimes && state.hbFlashTimes.length) {
      let flashAlpha = 0;
      for (const ft of state.hbFlashTimes) {
        const dt = t - ft;
        if (dt >= 0 && dt < 0.18) {
          flashAlpha = Math.max(flashAlpha, (1 - dt / 0.18) * (state.hbPulseAmp || 0.35));
        }
      }
      if (flashAlpha > 0.01) {
        targetCtx.fillStyle = `rgba(255,255,255,${flashAlpha.toFixed(3)})`;
        targetCtx.fillRect(0, 0, W, H);
      }
    }
    targetCtx.restore();
  }

  // ---------- Playback ----------
  function syncMediaPlayback(playing) {
    const muted = $("preview-mute").checked;
    if (audioEl) {
      audioEl.muted = muted;
      if (playing) {
        try { audioEl.currentTime = clamp(playhead, 0, audioEl.duration || state.duration); } catch (_) {}
        audioEl.play().catch(() => {});
      } else {
        audioEl.pause();
      }
    }
    for (const layer of state.layers) {
      if (layer.type !== "video") continue;
      const v = mediaElements.get(layer.id) || mediaElements.get(layer.mediaId);
      if (!v) continue;
      v.muted = true;
      const inRange = playhead >= layer.start && playhead <= layer.start + layer.duration;
      if (playing && inRange) {
        const desired = clamp((playhead - layer.start) + (layer.sourceOffset || 0), 0, (v.duration || 100) - 0.02);
        if (Math.abs(v.currentTime - desired) > 0.12) {
          try { v.currentTime = desired; } catch (_) {}
        }
        if (v.paused) v.play().catch(() => {});
      } else if (!v.paused) {
        v.pause();
      }
    }
  }

  function tick(ts) {
    if (!isPlaying) return;
    if (!lastFrameTs) lastFrameTs = ts;
    const dt = Math.min(0.1, (ts - lastFrameTs) / 1000);
    lastFrameTs = ts;
    playhead += dt;
    if (playhead >= state.duration) {
      playhead = 0;
      syncMediaPlayback(true);
    } else {
      syncMediaPlayback(true);
    }
    renderFrame(playhead);
    updatePlayheadUI();
    rafId = requestAnimationFrame(tick);
  }

  function setPlaying(next) {
    isPlaying = next;
    $("btn-play").textContent = isPlaying ? "❚❚" : "▶";
    if (isPlaying) {
      lastFrameTs = 0;
      syncMediaPlayback(true);
      rafId = requestAnimationFrame(tick);
    } else {
      if (rafId) cancelAnimationFrame(rafId);
      syncMediaPlayback(false);
      renderFrame(playhead);
    }
  }

  function seekTo(sec) {
    playhead = clamp(sec, 0, state.duration);
    if (audioEl && isPlaying) {
      try { audioEl.currentTime = clamp(playhead, 0, audioEl.duration || state.duration); } catch (_) {}
    }
    renderFrame(playhead);
    updatePlayheadUI();
  }

  function fmtTime(sec) {
    const m = Math.floor(sec / 60);
    const s = Math.floor(sec % 60);
    const cs = Math.floor((sec % 1) * 100);
    return `${String(m).padStart(2, "0")}:${String(s).padStart(2, "0")}.${String(cs).padStart(2, "0")}`;
  }

  function updatePlayheadUI() {
    $("timecode").textContent = `${fmtTime(playhead)} / ${fmtTime(state.duration)}`;
    $("tl-playhead").style.left = `${playhead * zoomPxPerSec}px`;
  }

  // ---------- Audio Import & Real PCM Beat Detection ----------
  async function importAudioFile(file) {
    const url = URL.createObjectURL(file);
    toast("Analyzing music beats, kicks & drops…");
    try {
      const arrayBuf = await file.arrayBuffer();
      audioCtx = audioCtx || new (window.AudioContext || window.webkitAudioContext)();
      const decoded = await audioCtx.decodeAudioData(arrayBuf.slice(0));
      const analyzed = detectBeatsFromAudioBuffer(decoded);

      if (audioEl) {
        audioEl.pause();
        audioEl.src = "";
      }
      audioEl = new Audio(url);
      audioEl.crossOrigin = "anonymous";
      audioMediaSource = null;

      audioMeta = { name: file.name, url, duration: decoded.duration, ...analyzed };
      snapshot();
      state.beats = analyzed.beats;
      state.kicks = analyzed.kicks;
      state.drops = analyzed.drops;
      state.bpm = analyzed.bpm;
      state.duration = clamp(Math.ceil(decoded.duration), 4, 120);

      // Remove previous audio layer and add updated one
      state.layers = state.layers.filter((l) => l.type !== "audio");
      state.layers.push({
        id: uid(), name: file.name, type: "audio",
        start: 0, duration: state.duration, x: 0, y: 0, scale: 100, rotation: 0, opacity: 100,
        blend: "source-over", fx: DEFAULT_FX(), keyframes: []
      });

      $("audio-info").hidden = false;
      $("audio-name").textContent = file.name;
      $("audio-bpm").textContent = `${analyzed.bpm} BPM`;
      $("audio-stats").textContent = `${analyzed.beats.length} beats · ${analyzed.kicks.length} kicks · ${analyzed.drops.length} drops`;
      $("comp-dur").value = String(state.duration);
      $("comp-dur-val").textContent = `${state.duration}s`;
      $("hb-bpm").value = String(clamp(analyzed.bpm, 70, 185));
      $("hb-bpm-val").textContent = String(analyzed.bpm);

      syncAllUI();
      toast(`Music ready: ${analyzed.bpm} BPM · ${analyzed.drops.length} drops`);
    } catch (e) {
      toast("Could not decode audio file. Try MP3, WAV, or M4A.");
    }
  }

  function detectBeatsFromAudioBuffer(buf) {
    const ch = buf.getChannelData(0);
    const sr = buf.sampleRate;
    const win = Math.floor(sr * 0.04); // 40ms frames
    const energies = [];
    for (let i = 0; i + win < ch.length; i += win) {
      let sum = 0;
      for (let j = 0; j < win; j += 4) {
        const s = ch[i + j];
        sum += s * s;
      }
      energies.push(Math.sqrt(sum / (win / 4)));
    }

    const avg = energies.reduce((a, b) => a + b, 0) / Math.max(1, energies.length);
    const beats = [];
    const kicks = [];
    const drops = [];
    let lastBeat = -1;

    for (let i = 2; i < energies.length - 1; i++) {
      const t = (i * win) / sr;
      const e = energies[i];
      const prev = energies[i - 1];
      const isPeak = e > prev && e >= energies[i + 1];
      if (isPeak && e > avg * 1.28 && t - lastBeat > 0.24) {
        const r = Math.round(t * 1000) / 1000;
        beats.push(r);
        lastBeat = t;
        if (e > avg * 1.52) kicks.push(r);
        if (e > avg * 1.85 && (drops.length === 0 || t - drops[drops.length - 1] > 2.2)) {
          drops.push(r);
        }
      }
    }

    // Estimate BPM from median inter-beat interval
    const intervals = [];
    for (let i = 1; i < beats.length; i++) {
      const d = beats[i] - beats[i - 1];
      if (d > 0.25 && d < 1.2) intervals.push(d);
    }
    intervals.sort((a, b) => a - b);
    let bpm = intervals.length ? Math.round(60 / intervals[Math.floor(intervals.length / 2)]) : 132;
    while (bpm < 78) bpm *= 2;
    while (bpm > 175) bpm = Math.round(bpm / 2);

    if (beats.length < 4) return { ...generateBeatGrid(buf.duration, bpm), bpm };
    return { beats, kicks: kicks.length ? kicks : beats.filter((_, i) => i % 2 === 0), drops: drops.length ? drops : beats.filter((_, i) => i > 0 && i % 8 === 0), bpm };
  }

  // ---------- Visual Media Import ----------
  function importVisualFiles(files) {
    Array.from(files).forEach((file) => {
      const isVideo = file.type.startsWith("video/");
      const isImage = file.type.startsWith("image/");
      if (!isVideo && !isImage) {
        if (file.type.startsWith("audio/")) importAudioFile(file);
        return;
      }
      const id = uid();
      const url = URL.createObjectURL(file);
      const entry = { id, name: file.name, type: isVideo ? "video" : "image", url, duration: isVideo ? 6 : 4 };
      mediaFiles.set(id, entry);

      if (isVideo) {
        const v = document.createElement("video");
        v.src = url;
        v.muted = true;
        v.playsInline = true;
        v.preload = "auto";
        v.onloadedmetadata = () => {
          entry.duration = Math.max(1, v.duration || 6);
          renderMediaList();
          renderFrame(playhead);
        };
        mediaElements.set(id, v);
      } else {
        const img = new Image();
        img.src = url;
        img.onload = () => renderFrame(playhead);
        mediaElements.set(id, img);
      }

      addMediaLayerToTimeline(entry);
    });
    renderMediaList();
  }

  function addMediaLayerToTimeline(entry) {
    snapshot();
    const dur = Math.min(entry.duration || 5, Math.max(2, state.duration - playhead));
    const layer = {
      id: uid(), name: entry.name, type: entry.type, mediaId: entry.id,
      start: playhead, duration: dur, sourceOffset: 0,
      x: 0, y: 0, scale: 100, rotation: 0, opacity: 100,
      blend: "source-over", fx: DEFAULT_FX(), keyframes: []
    };
    state.layers.push(layer);
    selectedId = layer.id;
    syncAllUI();
    toast(`Added ${entry.name}`);
  }

  function renderMediaList() {
    const list = $("media-list");
    $("media-count").textContent = String(mediaFiles.size);
    list.innerHTML = "";
    if (mediaFiles.size === 0) {
      const empty = document.createElement("div");
      empty.className = "empty-hint";
      empty.textContent = "Import clips or music — everything runs locally in your browser with zero uploads.";
      list.appendChild(empty);
      return;
    }
    mediaFiles.forEach((m) => {
      const row = document.createElement("div");
      row.className = "media-item";
      const meta = document.createElement("div");
      meta.className = "media-item-meta";
      const nm = document.createElement("div");
      nm.className = "media-item-name";
      nm.textContent = m.name;
      const sub = document.createElement("div");
      sub.className = "muted small";
      sub.textContent = `${m.type.toUpperCase()} · ${m.duration.toFixed(1)}s`;
      meta.appendChild(nm);
      meta.appendChild(sub);

      const btn = document.createElement("button");
      btn.className = "btn-sm btn-primary-soft";
      btn.textContent = "+ Add";
      btn.onclick = () => addMediaLayerToTimeline(m);

      row.appendChild(meta);
      row.appendChild(btn);
      list.appendChild(row);
    });
  }

  // ---------- AUTO HEADBOP GENERATOR ----------
  function runAutoHeadbop() {
    const styleKey = $("hb-style").value;
    const preset = HEADBOP_PRESETS[styleKey] || HEADBOP_PRESETS.phonk;
    const intensity = Number($("hb-intensity").value) / 100;
    const smooth = Number($("hb-smooth").value) / 100;
    const bassOnly = $("hb-bass-only").checked;
    const hookText = $("hb-hook").value.trim() || "VYRA EDIT";

    if (!audioMeta) {
      const bpm = Number($("hb-bpm").value) || 132;
      const grid = generateBeatGrid(state.duration, bpm);
      state.beats = grid.beats;
      state.kicks = grid.kicks;
      state.drops = grid.drops;
      state.bpm = bpm;
    }

    const hits = (bassOnly ? state.kicks : state.beats).filter((t) => t < state.duration);
    if (!hits.length) {
      toast("No beats available — try adjusting BPM or importing music.");
      return;
    }

    snapshot();
    const visuals = Array.from(mediaFiles.values());
    const newLayers = [];
    const flashTimes = [];

    if (visuals.length > 0) {
      // Slice imported clips across beat sections (non-repetitive alternation)
      const step = Math.max(1, preset.cutsPerBeat);
      const cutTimes = [];
      for (let i = 0; i < hits.length; i += step) cutTimes.push(hits[i]);
      if (cutTimes[0] > 0.05) cutTimes.unshift(0);
      cutTimes.push(state.duration);

      for (let i = 0; i < cutTimes.length - 1; i++) {
        const start = cutTimes[i];
        const end = cutTimes[i + 1];
        const dur = Math.max(0.25, end - start);
        const src = visuals[i % visuals.length];
        const dir = i % 2 === 0 ? 1 : -1;
        const isDrop = state.drops.some((d) => Math.abs(d - start) < 0.16);
        const mult = intensity * hbMovementMult * (isDrop ? 1.35 : 1.0);
        const ease = smooth > 0.65 ? "easeInOut" : preset.ease;
        const zAmp = preset.zoom * mult;
        const rAmp = preset.rot * mult * dir;

        newLayers.push({
          id: uid(),
          name: `${src.name.slice(0, 14)} #${i + 1}${isDrop ? " ★" : ""}`,
          type: src.type,
          mediaId: src.id,
          start,
          duration: dur,
          sourceOffset: src.type === "video" ? ((i * 0.9) % Math.max(0.5, src.duration - dur)) : 0,
          x: 0, y: 0, scale: 100, rotation: 0, opacity: 100,
          blend: "source-over",
          fx: {
            ...DEFAULT_FX(),
            contrast: isDrop ? 128 : 112 + (i % 3) * 6,
            sat: isDrop ? 140 : 118,
            glow: Math.round(preset.glow * (isDrop ? 1.3 : 0.7)),
            rgb: Math.round(preset.rgb * mult * (isDrop ? 1.35 : (i % 3 === 0 ? 0.85 : 0.25))),
            shake: Math.round(preset.shake * mult * (isDrop ? 1.2 : 0.35)),
            vignette: 32
          },
          keyframes: [
            { id: uid(), prop: "scale", time: start, value: 100 + zAmp, ease },
            { id: uid(), prop: "scale", time: start + dur * 0.45, value: 100, ease: "easeOut" },
            { id: uid(), prop: "scale", time: end, value: 100 + zAmp * 0.28, ease: "easeIn" },
            { id: uid(), prop: "rotation", time: start, value: rAmp, ease },
            { id: uid(), prop: "rotation", time: end, value: 0, ease: "easeOut" }
          ]
        });
        if (isDrop || i % 4 === 0) flashTimes.push(start);
      }
    } else {
      // No clips imported yet — create a real energetic motion-graphics Headbop scene!
      newLayers.push({
        id: uid(), name: "Headbop Backdrop", type: "solid",
        start: 0, duration: state.duration, x: 0, y: 0, scale: 100, rotation: 0, opacity: 100,
        blend: "source-over", fill: styleKey === "phonk" ? "#1d1035" : "#0b1a30",
        fx: { ...DEFAULT_FX(), vignette: 48 }, keyframes: []
      });
      const shapeKfs = [];
      hits.slice(0, 28).forEach((bt, idx) => {
        const dir = idx % 2 === 0 ? 1 : -1;
        const mult = intensity * hbMovementMult;
        shapeKfs.push({ id: uid(), prop: "scale", time: bt, value: 92 + preset.zoom * mult * 1.15, ease: preset.ease });
        shapeKfs.push({ id: uid(), prop: "scale", time: bt + 0.22, value: 82, ease: "easeOut" });
        shapeKfs.push({ id: uid(), prop: "rotation", time: bt, value: preset.rot * mult * 1.8 * dir, ease: "easeOut" });
        if (idx % 4 === 0) flashTimes.push(bt);
      });
      newLayers.push({
        id: uid(), name: "Beat Pulse Ring", type: "shape",
        start: 0, duration: state.duration, x: 0, y: 0, scale: 90, rotation: 0, opacity: 88,
        blend: "lighter", fill: styleKey === "brazilian_funk" ? "#EC4899" : "#00E5FF", shapeKind: "diamond",
        fx: { ...DEFAULT_FX(), glow: 68, rgb: Math.round(preset.rgb * intensity), shake: Math.round(preset.shake * 0.4) },
        keyframes: shapeKfs
      });
    }

    // Animated typography hook synced to first drop or opening beat
    const titleKfs = [];
    const titleHits = hits.filter((_, i) => i % 2 === 0).slice(0, 16);
    titleHits.forEach((bt, idx) => {
      titleKfs.push({ id: uid(), prop: "scale", time: bt, value: 100 + preset.zoom * intensity * 0.65, ease: "punch" });
      titleKfs.push({ id: uid(), prop: "scale", time: bt + 0.22, value: 100, ease: "easeOut" });
      titleKfs.push({ id: uid(), prop: "rotation", time: bt, value: (idx % 2 === 0 ? 1 : -1) * 2.5 * intensity, ease: "easeOut" });
    });
    newLayers.push({
      id: uid(), name: `Hook: ${hookText}`, type: "text",
      start: 0, duration: Math.min(state.duration, Math.max(4, state.duration * 0.65)),
      x: 0, y: visuals.length ? 30 : 0, scale: 100, rotation: 0, opacity: 100,
      blend: "source-over", text: hookText, fontSize: 108,
      color: "#F3F5FA", stroke: styleKey === "brazilian_funk" ? "#EC4899" : "#00E5FF",
      fx: { ...DEFAULT_FX(), glow: 52, rgb: Math.round(preset.rgb * 0.55) },
      keyframes: titleKfs
    });

    // Preserve audio layer if present
    const audioLayers = state.layers.filter((l) => l.type === "audio");
    state.layers = [...newLayers, ...audioLayers];
    state.hbFlashTimes = flashTimes;
    state.hbPulseAmp = clamp(preset.flash * intensity, 0.1, 0.65);
    selectedId = newLayers[0]?.id || null;
    playhead = 0;

    const rep = $("hb-report");
    rep.hidden = false;
    rep.textContent = `Generated "${preset.label}" edit · ${state.bpm} BPM · ${hits.length} synced hits · ${flashTimes.length} flash accents · ${newLayers.length} editable layers.`;
    syncAllUI();
    toast(`Auto Headbop "${preset.label}" applied to timeline!`);
  }

  // ---------- Layer Actions ----------
  function getSelected() {
    return state.layers.find((l) => l.id === selectedId) || null;
  }

  function addLayer(kind) {
    snapshot();
    if (kind === "demo") {
      state = createInitialState();
      selectedId = state.layers[2].id;
      syncAllUI();
      toast("Loaded demo motion scene");
      return;
    }
    const base = {
      id: uid(),
      name: kind === "text" ? "New Title" : kind === "shape" ? "Glow Shape" : "Color Solid",
      type: kind,
      start: playhead,
      duration: Math.min(5, Math.max(1.5, state.duration - playhead)),
      x: 0, y: 0, scale: 100, rotation: 0, opacity: 100,
      blend: kind === "shape" ? "lighter" : "source-over",
      fx: { ...DEFAULT_FX(), glow: kind === "text" || kind === "shape" ? 35 : 0 },
      keyframes: []
    };
    if (kind === "text") {
      Object.assign(base, { text: "NEW TITLE", fontSize: 92, color: "#FFFFFF", stroke: "#00E5FF" });
    } else if (kind === "shape") {
      Object.assign(base, { fill: "#8B5CF6", shapeKind: "circle" });
    } else {
      Object.assign(base, { fill: "#131a2e" });
    }
    state.layers.push(base);
    selectedId = base.id;
    syncAllUI();
  }

  function splitSelected() {
    const l = getSelected();
    if (!l) return toast("Select a layer to split");
    if (playhead <= l.start + 0.15 || playhead >= l.start + l.duration - 0.15) {
      return toast("Move the playhead inside the selected clip");
    }
    snapshot();
    const leftDur = playhead - l.start;
    const right = JSON.parse(JSON.stringify(l));
    right.id = uid();
    right.name = `${l.name} B`;
    right.start = playhead;
    right.duration = l.duration - leftDur;
    right.sourceOffset = (l.sourceOffset || 0) + leftDur;
    l.duration = leftDur;
    const idx = state.layers.findIndex((x) => x.id === l.id);
    state.layers.splice(idx + 1, 0, right);
    selectedId = right.id;
    syncAllUI();
    toast("Split clip at playhead");
  }

  function duplicateSelected() {
    const l = getSelected();
    if (!l) return;
    snapshot();
    const copy = JSON.parse(JSON.stringify(l));
    copy.id = uid();
    copy.name = `${l.name} Copy`;
    state.layers.push(copy);
    selectedId = copy.id;
    syncAllUI();
  }

  function deleteSelected() {
    const l = getSelected();
    if (!l) return;
    snapshot();
    state.layers = state.layers.filter((x) => x.id !== l.id);
    selectedId = state.layers[0]?.id || null;
    syncAllUI();
  }

  function moveSelected(delta) {
    const idx = state.layers.findIndex((x) => x.id === selectedId);
    if (idx < 0) return;
    const next = clamp(idx + delta, 0, state.layers.length - 1);
    if (next === idx) return;
    snapshot();
    const [item] = state.layers.splice(idx, 1);
    state.layers.splice(next, 0, item);
    syncAllUI();
  }

  // ---------- Inspector & Timeline UI ----------
  function syncInspector() {
    const l = getSelected();
    $("hud-layer").textContent = l ? l.name : "No layer selected";
    if (!l) {
      $("insp-empty").hidden = false;
      $("insp-content").hidden = true;
      return;
    }
    $("insp-empty").hidden = true;
    $("insp-content").hidden = false;

    $("prop-name").value = l.name;
    $("text-props-box").hidden = l.type !== "text";
    $("solid-props-box").hidden = !(l.type === "solid" || l.type === "shape");
    if (l.type === "text") {
      $("prop-text").value = l.text || "";
      $("prop-font-size").value = l.fontSize || 96;
      $("prop-color").value = l.color || "#FFFFFF";
      $("prop-stroke").value = l.stroke || "#00E5FF";
    }
    if (l.type === "solid" || l.type === "shape") {
      $("prop-fill").value = l.fill || "#8B5CF6";
      $("prop-shape-kind").value = l.shapeKind || "rect";
    }

    $("prop-x").value = l.x || 0;
    $("prop-y").value = l.y || 0;
    $("prop-scale").value = l.scale ?? 100;
    $("prop-rot").value = l.rotation || 0;
    $("prop-opacity").value = l.opacity ?? 100;
    $("val-x").textContent = String(l.x || 0);
    $("val-y").textContent = String(l.y || 0);
    $("val-scale").textContent = `${l.scale ?? 100}%`;
    $("val-rot").textContent = `${l.rotation || 0}°`;
    $("val-opacity").textContent = `${l.opacity ?? 100}%`;
    $("prop-blend").value = l.blend || "source-over";
    $("prop-start").value = (l.start || 0).toFixed(2);
    $("prop-dur").value = (l.duration || 1).toFixed(2);

    const fx = l.fx || DEFAULT_FX();
    const bindFx = (id, key, suffix) => {
      $(id).value = fx[key];
      $(`val-${id}`).textContent = `${fx[key]}${suffix}`;
    };
    bindFx("fx-bright", "bright", "%");
    bindFx("fx-contrast", "contrast", "%");
    bindFx("fx-sat", "sat", "%");
    bindFx("fx-hue", "hue", "°");
    bindFx("fx-blur", "blur", "px");
    bindFx("fx-rgb", "rgb", "");
    bindFx("fx-glow", "glow", "%");
    bindFx("fx-vignette", "vignette", "%");
    bindFx("fx-shake", "shake", "");

    // Keyframe list
    const kList = $("kf-list");
    kList.innerHTML = "";
    const kfs = (l.keyframes || []).slice().sort((a, b) => a.time - b.time);
    if (!kfs.length) {
      const hint = document.createElement("div");
      hint.className = "muted small";
      hint.textContent = "No keyframes yet. Move the playhead and press + Add Keyframe.";
      kList.appendChild(hint);
    } else {
      kfs.forEach((kf) => {
        const row = document.createElement("div");
        row.className = "kf-item";
        const label = document.createElement("span");
        label.className = "mono";
        label.textContent = `${kf.prop} @ ${kf.time.toFixed(2)}s = ${Math.round(kf.value)} (${kf.ease})`;
        const del = document.createElement("button");
        del.className = "btn-sm btn-danger";
        del.textContent = "×";
        del.onclick = () => {
          snapshot();
          l.keyframes = l.keyframes.filter((x) => x.id !== kf.id);
          syncAllUI();
        };
        row.appendChild(label);
        row.appendChild(del);
        kList.appendChild(row);
      });
    }
  }

  function renderTimeline() {
    const totalW = Math.max(800, state.duration * zoomPxPerSec + 60);
    const area = $("timeline-area");
    area.style.width = `${totalW}px`;

    // Ruler ticks
    const ruler = $("tl-ruler");
    ruler.innerHTML = "";
    const step = zoomPxPerSec < 60 ? 2 : 1;
    for (let s = 0; s <= state.duration; s += step) {
      const tick = document.createElement("div");
      tick.className = "tl-tick";
      tick.style.left = `${s * zoomPxPerSec}px`;
      tick.textContent = `${s}s`;
      ruler.appendChild(tick);
    }

    // Beats & Drops
    const beatsEl = $("tl-beats");
    beatsEl.innerHTML = "";
    (state.beats || []).forEach((bt) => {
      const line = document.createElement("div");
      line.className = "beat-line" + ((state.drops || []).some((d) => Math.abs(d - bt) < 0.12) ? " drop" : "");
      line.style.left = `${bt * zoomPxPerSec}px`;
      beatsEl.appendChild(line);
    });

    // Layer rows (reverse so top visual layers appear at top)
    const tracks = $("tl-tracks");
    tracks.innerHTML = "";
    const ordered = state.layers.slice().reverse();
    ordered.forEach((layer) => {
      const row = document.createElement("div");
      row.className = "tl-row";

      const clip = document.createElement("div");
      clip.className = `tl-clip ${layer.type}` + (layer.id === selectedId ? " selected" : "");
      clip.style.left = `${layer.start * zoomPxPerSec}px`;
      clip.style.width = `${Math.max(28, layer.duration * zoomPxPerSec)}px`;

      const title = document.createElement("span");
      title.textContent = layer.name;
      clip.appendChild(title);

      // Keyframe diamonds
      (layer.keyframes || []).forEach((kf) => {
        if (kf.time < layer.start || kf.time > layer.start + layer.duration) return;
        const dot = document.createElement("div");
        dot.className = "tl-kf-dot";
        dot.style.left = `${(kf.time - layer.start) * zoomPxPerSec}px`;
        clip.appendChild(dot);
      });

      clip.onclick = (e) => {
        e.stopPropagation();
        selectedId = layer.id;
        syncInspector();
        renderTimeline();
      };

      // Drag clip horizontally to reposition in time
      clip.onpointerdown = (e) => {
        if (e.button !== 0) return;
        const startX = e.clientX;
        const origStart = layer.start;
        let moved = false;
        const onMove = (ev) => {
          const dx = ev.clientX - startX;
          if (Math.abs(dx) > 3) moved = true;
          if (moved) {
            layer.start = clamp(origStart + dx / zoomPxPerSec, 0, Math.max(0, state.duration - 0.25));
            clip.style.left = `${layer.start * zoomPxPerSec}px`;
            renderFrame(playhead);
          }
        };
        const onUp = () => {
          window.removeEventListener("pointermove", onMove);
          window.removeEventListener("pointerup", onUp);
          if (moved) { snapshot(); syncInspector(); }
        };
        window.addEventListener("pointermove", onMove);
        window.addEventListener("pointerup", onUp);
      };

      row.appendChild(clip);
      tracks.appendChild(row);
    });

    updatePlayheadUI();
  }

  function syncAllUI() {
    $("project-name").value = state.name;
    $("aspect-select").value = state.aspect;
    $("comp-dur").value = String(state.duration);
    $("comp-dur-val").textContent = `${state.duration}s`;
    $("comp-bg").value = state.bg || "#07090F";
    applyCanvasAspect();
    syncInspector();
    renderTimeline();
    renderMediaList();
    syncUndoButtons();
    autosave();
  }

  // ---------- Real Browser Video Export (MediaRecorder) ----------
  async function startVideoExport() {
    if (isExporting) return;
    if (typeof MediaRecorder === "undefined") {
      toast("Your browser does not support MediaRecorder export.");
      return;
    }

    const a = ASPECTS[state.aspect] || ASPECTS["16:9"];
    const fps = Number($("exp-fps").value) || 30;
    const bitrate = Number($("exp-bitrate").value) || 8000000;
    const offCanvas = document.createElement("canvas");
    offCanvas.width = a.w;
    offCanvas.height = a.h;
    const offCtx = offCanvas.getContext("2d");

    const stream = offCanvas.captureStream(fps);
    let recAudio = null;
    if (audioEl && audioMeta?.url) {
      try {
        recAudio = new Audio(audioMeta.url);
        recAudio.crossOrigin = "anonymous";
        audioCtx = audioCtx || new (window.AudioContext || window.webkitAudioContext)();
        const src = audioCtx.createMediaElementSource(recAudio);
        const dest = audioCtx.createMediaStreamDestination();
        src.connect(dest);
        dest.stream.getAudioTracks().forEach((tr) => stream.addTrack(tr));
      } catch (_) {}
    }

    const mimeCandidates = [
      "video/mp4;codecs=avc1",
      "video/webm;codecs=vp9,opus",
      "video/webm;codecs=vp8,opus",
      "video/webm"
    ];
    const mimeType = mimeCandidates.find((m) => MediaRecorder.isTypeSupported(m)) || "";
    const ext = mimeType.includes("mp4") ? "mp4" : "webm";

    const recorder = new MediaRecorder(stream, mimeType ? { mimeType, videoBitsPerSecond: bitrate } : { videoBitsPerSecond: bitrate });
    const chunks = [];
    recorder.ondataavailable = (e) => { if (e.data && e.data.size > 0) chunks.push(e.data); };

    isExporting = true;
    setPlaying(false);
    $("btn-exp-start").disabled = true;
    $("exp-progress-wrap").hidden = false;
    $("exp-progress-fill").style.width = "0%";
    $("exp-progress-text").textContent = "Rendering… 0%";

    recorder.onstop = () => {
      const blob = new Blob(chunks, { type: mimeType || "video/webm" });
      const dlUrl = URL.createObjectURL(blob);
      const link = document.createElement("a");
      link.href = dlUrl;
      const safeName = (state.name || "vyra-edit").replace(/[^a-z0-9-_]+/gi, "-").toLowerCase();
      link.download = `${safeName}.${ext}`;
      link.click();
      setTimeout(() => URL.revokeObjectURL(dlUrl), 10000);
      if (recAudio) { recAudio.pause(); recAudio.src = ""; }
      isExporting = false;
      $("btn-exp-start").disabled = false;
      $("exp-progress-text").textContent = `Done! Downloaded ${safeName}.${ext}`;
      $("exp-progress-fill").style.width = "100%";
      toast(`Exported ${safeName}.${ext}`);
    };

    recorder.start(250);
    if (recAudio) {
      recAudio.currentTime = 0;
      recAudio.play().catch(() => {});
    }

    const startWall = performance.now();
    const totalMs = state.duration * 1000;
    const stepRender = () => {
      if (!isExporting) {
        if (recorder.state !== "inactive") recorder.stop();
        return;
      }
      const elapsed = performance.now() - startWall;
      const t = Math.min(state.duration, elapsed / 1000);
      renderFrame(t, offCtx, a.w, a.h);
      const pct = Math.min(100, Math.round((elapsed / totalMs) * 100));
      $("exp-progress-fill").style.width = `${pct}%`;
      $("exp-progress-text").textContent = `Rendering… ${pct}%`;
      if (elapsed >= totalMs) {
        if (recorder.state !== "inactive") recorder.stop();
      } else {
        setTimeout(stepRender, 1000 / fps);
      }
    };
    stepRender();
  }

  // ---------- Event Wiring ----------
  // Left & right tabs
  document.querySelectorAll(".side-tab[data-side]").forEach((btn) => {
    btn.onclick = () => {
      document.querySelectorAll(".side-tab[data-side]").forEach((b) => b.classList.toggle("active", b === btn));
      document.querySelectorAll(".side-panel").forEach((p) => p.classList.toggle("active", p.id === `side-${btn.dataset.side}`));
    };
  });
  document.querySelectorAll(".side-tab[data-insp]").forEach((btn) => {
    btn.onclick = () => {
      document.querySelectorAll(".side-tab[data-insp]").forEach((b) => b.classList.toggle("active", b === btn));
      document.querySelectorAll(".insp-panel").forEach((p) => p.classList.toggle("active", p.id === `insp-${btn.dataset.insp}`));
    };
  });

  $("btn-headbop-tab").onclick = () => {
    document.querySelector('.side-tab[data-side="headbop"]').click();
  };

  // Imports & Drag/Drop
  $("btn-import-visual").onclick = () => $("file-visual").click();
  $("file-visual").onchange = (e) => { if (e.target.files.length) importVisualFiles(e.target.files); e.target.value = ""; };
  $("btn-import-audio").onclick = () => $("file-audio").click();
  $("file-audio").onchange = (e) => { if (e.target.files[0]) importAudioFile(e.target.files[0]); e.target.value = ""; };

  const dz = $("dropzone");
  dz.ondragover = (e) => { e.preventDefault(); dz.classList.add("drag"); };
  dz.ondragleave = () => dz.classList.remove("drag");
  dz.ondrop = (e) => {
    e.preventDefault();
    dz.classList.remove("drag");
    if (e.dataTransfer?.files?.length) importVisualFiles(e.dataTransfer.files);
  };

  // Topbar
  $("project-name").onchange = (e) => { snapshot(); state.name = e.target.value.trim() || "Untitled Edit"; autosave(); };
  $("aspect-select").onchange = (e) => { snapshot(); state.aspect = e.target.value; applyCanvasAspect(); };
  $("btn-undo").onclick = undo;
  $("btn-redo").onclick = redo;
  $("btn-save-json").onclick = () => {
    const blob = new Blob([JSON.stringify(state, null, 2)], { type: "application/json" });
    const url = URL.createObjectURL(blob);
    const a = document.createElement("a");
    a.href = url;
    a.download = `${(state.name || "vyra-project").replace(/[^a-z0-9-_]+/gi, "-").toLowerCase()}.vyra.json`;
    a.click();
    setTimeout(() => URL.revokeObjectURL(url), 5000);
    toast("Project JSON saved");
  };
  $("btn-load-json").onclick = () => $("file-json").click();
  $("file-json").onchange = async (e) => {
    const f = e.target.files[0];
    if (!f) return;
    try {
      const parsed = JSON.parse(await f.text());
      if (!Array.isArray(parsed.layers)) throw new Error("Invalid file");
      parsed.id = parsed.id || uid();
      openProjectObj(parsed);
      toast("Loaded project JSON (re-import media files if referenced)");
    } catch (_) {
      toast("Invalid project JSON file");
    }
    e.target.value = "";
  };

  // Create buttons
  document.querySelectorAll(".create-card[data-add]").forEach((btn) => {
    btn.onclick = () => addLayer(btn.dataset.add);
  });
  $("comp-dur").oninput = (e) => {
    state.duration = Number(e.target.value);
    $("comp-dur-val").textContent = `${state.duration}s`;
    renderTimeline();
  };
  $("comp-bg").oninput = (e) => { state.bg = e.target.value; renderFrame(playhead); };

  // Auto Headbop controls
  $("hb-bpm").oninput = (e) => $("hb-bpm-val").textContent = e.target.value;
  $("hb-intensity").oninput = (e) => $("hb-intensity-val").textContent = `${e.target.value}%`;
  $("hb-smooth").oninput = (e) => $("hb-smooth-val").textContent = `${e.target.value}%`;
  $("btn-generate-hb").onclick = runAutoHeadbop;
  document.querySelectorAll("[data-hb-act]").forEach((btn) => {
    btn.onclick = () => {
      const act = btn.dataset.hbAct;
      const intEl = $("hb-intensity");
      const smEl = $("hb-smooth");
      const stEl = $("hb-style");
      if (act === "stronger") { intEl.value = String(clamp(Number(intEl.value) + 18, 20, 150)); $("hb-intensity-val").textContent = `${intEl.value}%`; }
      else if (act === "smoother") { smEl.value = String(clamp(Number(smEl.value) + 20, 0, 100)); $("hb-smooth-val").textContent = `${smEl.value}%`; intEl.value = String(clamp(Number(intEl.value) - 10, 20, 150)); $("hb-intensity-val").textContent = `${intEl.value}%`; }
      else if (act === "moreMove") { hbMovementMult = clamp(hbMovementMult + 0.22, 0.3, 1.8); }
      else if (act === "lessMove") { hbMovementMult = clamp(hbMovementMult - 0.2, 0.3, 1.8); }
      else if (act === "cycleStyle") {
        const keys = Object.keys(HEADBOP_PRESETS);
        const idx = keys.indexOf(stEl.value);
        stEl.value = keys[(idx + 1) % keys.length];
      }
      runAutoHeadbop();
    };
  });

  // Transport
  $("btn-play").onclick = () => setPlaying(!isPlaying);
  $("btn-to-start").onclick = () => seekTo(0);
  $("btn-prev-frame").onclick = () => seekTo(playhead - 1 / 30);
  $("btn-next-frame").onclick = () => seekTo(playhead + 1 / 30);

  // Ruler scrubbing
  const rulerEl = $("tl-ruler");
  rulerEl.onpointerdown = (e) => {
    const scrub = (ev) => {
      const rect = rulerEl.getBoundingClientRect();
      seekTo((ev.clientX - rect.left) / zoomPxPerSec);
    };
    scrub(e);
    const onUp = () => {
      window.removeEventListener("pointermove", scrub);
      window.removeEventListener("pointerup", onUp);
    };
    window.addEventListener("pointermove", scrub);
    window.addEventListener("pointerup", onUp);
  };

  // Timeline buttons
  $("btn-split").onclick = splitSelected;
  $("btn-dup").onclick = duplicateSelected;
  $("btn-up").onclick = () => moveSelected(1);
  $("btn-down").onclick = () => moveSelected(-1);
  $("btn-del").onclick = deleteSelected;
  $("tl-zoom").oninput = (e) => { zoomPxPerSec = Number(e.target.value); renderTimeline(); };

  // Inspector bindings
  const editLayer = (fn) => { const l = getSelected(); if (!l) return; fn(l); renderFrame(playhead); autosave(); };
  $("prop-name").oninput = (e) => editLayer((l) => { l.name = e.target.value; renderTimeline(); });
  $("prop-text").oninput = (e) => editLayer((l) => { l.text = e.target.value; });
  $("prop-font-size").oninput = (e) => editLayer((l) => { l.fontSize = Number(e.target.value) || 96; });
  $("prop-color").oninput = (e) => editLayer((l) => { l.color = e.target.value; });
  $("prop-stroke").oninput = (e) => editLayer((l) => { l.stroke = e.target.value; });
  $("prop-fill").oninput = (e) => editLayer((l) => { l.fill = e.target.value; });
  $("prop-shape-kind").onchange = (e) => editLayer((l) => { l.shapeKind = e.target.value; });
  $("prop-x").oninput = (e) => editLayer((l) => { l.x = Number(e.target.value); $("val-x").textContent = e.target.value; });
  $("prop-y").oninput = (e) => editLayer((l) => { l.y = Number(e.target.value); $("val-y").textContent = e.target.value; });
  $("prop-scale").oninput = (e) => editLayer((l) => { l.scale = Number(e.target.value); $("val-scale").textContent = `${e.target.value}%`; });
  $("prop-rot").oninput = (e) => editLayer((l) => { l.rotation = Number(e.target.value); $("val-rot").textContent = `${e.target.value}°`; });
  $("prop-opacity").oninput = (e) => editLayer((l) => { l.opacity = Number(e.target.value); $("val-opacity").textContent = `${e.target.value}%`; });
  $("prop-blend").onchange = (e) => editLayer((l) => { l.blend = e.target.value; });
  $("prop-start").onchange = (e) => editLayer((l) => { l.start = Math.max(0, Number(e.target.value) || 0); renderTimeline(); });
  $("prop-dur").onchange = (e) => editLayer((l) => { l.duration = Math.max(0.2, Number(e.target.value) || 1); renderTimeline(); });

  const fxMap = [
    ["fx-bright", "bright", "%"], ["fx-contrast", "contrast", "%"], ["fx-sat", "sat", "%"],
    ["fx-hue", "hue", "°"], ["fx-blur", "blur", "px"], ["fx-rgb", "rgb", ""],
    ["fx-glow", "glow", "%"], ["fx-vignette", "vignette", "%"], ["fx-shake", "shake", ""]
  ];
  fxMap.forEach(([id, key, suffix]) => {
    $(id).oninput = (e) => editLayer((l) => {
      l.fx = l.fx || DEFAULT_FX();
      l.fx[key] = Number(e.target.value);
      $(`val-${id}`).textContent = `${e.target.value}${suffix}`;
    });
  });
  $("btn-reset-fx").onclick = () => {
    const l = getSelected();
    if (!l) return;
    snapshot();
    l.fx = DEFAULT_FX();
    syncAllUI();
  };

  $("btn-add-kf").onclick = () => {
    const l = getSelected();
    if (!l) return;
    const prop = $("kf-prop").value;
    const ease = $("kf-ease").value;
    const val = evalProp(l, prop, playhead);
    snapshot();
    l.keyframes = (l.keyframes || []).filter((k) => !(k.prop === prop && Math.abs(k.time - playhead) < 0.04));
    l.keyframes.push({ id: uid(), prop, time: Math.round(playhead * 100) / 100, value: val, ease });
    syncAllUI();
    toast(`Keyframe added for ${prop} at ${playhead.toFixed(2)}s`);
  };

  // Export modal
  $("btn-export").onclick = () => { $("export-modal").hidden = false; };
  $("btn-exp-cancel").onclick = () => { isExporting = false; $("export-modal").hidden = true; };
  $("btn-exp-start").onclick = startVideoExport;

  // Keyboard shortcuts
  window.addEventListener("keydown", (e) => {
    if ($("editor-view").hidden) return;
    if (["INPUT", "SELECT", "TEXTAREA"].includes(document.activeElement?.tagName)) return;
    if (e.code === "Space") { e.preventDefault(); setPlaying(!isPlaying); }
    else if ((e.metaKey || e.ctrlKey) && e.key.toLowerCase() === "z") { e.preventDefault(); if (e.shiftKey) redo(); else undo(); }
    else if ((e.metaKey || e.ctrlKey) && e.key.toLowerCase() === "y") { e.preventDefault(); redo(); }
    else if (e.key.toLowerCase() === "s") { e.preventDefault(); splitSelected(); }
    else if (e.key === "Delete" || e.key === "Backspace") { e.preventDefault(); deleteSelected(); }
  });

  // ---------- Home Page & Project Library ----------
  function showHome() {
    setPlaying(false);
    autosave();
    $("editor-view").hidden = true;
    $("home-view").hidden = false;
    renderHomeProjects();
  }

  function showEditor(sideTab = null, inspTab = null) {
    $("home-view").hidden = true;
    $("editor-view").hidden = false;
    if (sideTab) {
      const btn = document.querySelector(`.side-tab[data-side="${sideTab}"]`);
      if (btn) btn.click();
    }
    if (inspTab) {
      const btn = document.querySelector(`.side-tab[data-insp="${inspTab}"]`);
      if (btn) btn.click();
    }
    syncAllUI();
  }

  function openProjectObj(proj) {
    state = JSON.parse(JSON.stringify(proj));
    if (!state.id) state.id = uid();
    selectedId = state.layers[0]?.id || null;
    playhead = 0;
    undoStack = [];
    redoStack = [];
    showEditor();
  }

  function formatRelativeDate(ts) {
    if (!ts) return "Saved locally";
    const diff = Date.now() - ts;
    if (diff < 60_000) return "Just now";
    if (diff < 3_600_000) return `${Math.floor(diff / 60_000)}m ago`;
    if (diff < 86_400_000) return `${Math.floor(diff / 3_600_000)}h ago`;
    return new Date(ts).toLocaleDateString();
  }

  function renderHomeProjects() {
    const grid = $("home-projects-grid");
    grid.innerHTML = "";
    const list = loadProjectList().sort((a, b) => (b.updatedAt || 0) - (a.updatedAt || 0));

    if (!list.length) {
      const empty = document.createElement("div");
      empty.className = "empty-hint";
      empty.style.gridColumn = "1 / -1";
      empty.textContent = "No saved projects yet — click + New Project or Try Demo Scene to start editing.";
      grid.appendChild(empty);
      return;
    }

    list.forEach((proj) => {
      const card = document.createElement("article");
      card.className = "home-proj-card";

      const thumb = document.createElement("div");
      thumb.className = "home-proj-thumb";
      const ratioBadge = document.createElement("span");
      ratioBadge.className = "badge-cyan mono";
      ratioBadge.textContent = proj.aspect || "16:9";
      const durBadge = document.createElement("span");
      durBadge.className = "muted small mono";
      durBadge.textContent = `${proj.duration || 12}s`;
      thumb.appendChild(ratioBadge);
      thumb.appendChild(durBadge);
      thumb.onclick = () => openProjectObj(proj);

      const meta = document.createElement("div");
      meta.className = "home-proj-meta";
      const title = document.createElement("strong");
      title.textContent = proj.name || "Untitled Edit";
      const sub = document.createElement("span");
      sub.className = "muted small";
      const layerCount = Array.isArray(proj.layers) ? proj.layers.length : 0;
      sub.textContent = `${layerCount} layer${layerCount === 1 ? "" : "s"} · ${formatRelativeDate(proj.updatedAt)}`;
      meta.appendChild(title);
      meta.appendChild(sub);
      meta.onclick = () => openProjectObj(proj);

      const actions = document.createElement("div");
      actions.className = "home-proj-actions";

      const openBtn = document.createElement("button");
      openBtn.className = "btn-sm btn-primary-soft";
      openBtn.textContent = "Open";
      openBtn.onclick = () => openProjectObj(proj);

      const dupBtn = document.createElement("button");
      dupBtn.className = "btn-sm btn-secondary";
      dupBtn.textContent = "Duplicate";
      dupBtn.onclick = () => {
        const copy = JSON.parse(JSON.stringify(proj));
        copy.id = uid();
        copy.name = `${proj.name || "Edit"} Copy`;
        copy.updatedAt = Date.now();
        const updated = [copy, ...loadProjectList()].slice(0, 24);
        saveProjectList(updated);
        renderHomeProjects();
        toast(`Duplicated "${proj.name || "Edit"}"`);
      };

      const delBtn = document.createElement("button");
      delBtn.className = "btn-sm btn-danger";
      delBtn.textContent = "Delete";
      delBtn.onclick = () => {
        const remaining = loadProjectList().filter((p) => p.id !== proj.id);
        saveProjectList(remaining);
        if (state.id === proj.id) {
          state = remaining[0] ? JSON.parse(JSON.stringify(remaining[0])) : createInitialState();
          selectedId = state.layers[0]?.id || null;
        }
        renderHomeProjects();
        toast("Project deleted");
      };

      actions.appendChild(openBtn);
      actions.appendChild(dupBtn);
      actions.appendChild(delBtn);

      card.appendChild(thumb);
      card.appendChild(meta);
      card.appendChild(actions);
      grid.appendChild(card);
    });
  }

  function openNewProjectModal() {
    $("np-name").value = `Edit ${loadProjectList().length + 1}`;
    $("new-project-modal").hidden = false;
    $("np-name").focus();
  }

  // Home page button bindings
  $("btn-go-home").onclick = showHome;
  $("home-btn-editor").onclick = () => showEditor();
  $("home-btn-new").onclick = openNewProjectModal;
  $("home-cta-new").onclick = openNewProjectModal;
  $("home-projects-new").onclick = openNewProjectModal;
  $("home-cta-headbop").onclick = () => showEditor("headbop", "transform");
  $("home-cta-demo").onclick = () => {
    state = createInitialState({ name: "Demo Motion Scene" });
    selectedId = state.layers[2]?.id || state.layers[0]?.id || null;
    playhead = 0;
    undoStack = [];
    redoStack = [];
    showEditor("create", "transform");
    toast("Demo scene loaded — press Space to play!");
  };
  $("home-cta-open").onclick = () => $("file-json").click();

  $("btn-np-cancel").onclick = () => { $("new-project-modal").hidden = true; };
  $("btn-np-create").onclick = () => {
    const name = $("np-name").value.trim() || "New Edit";
    const aspect = $("np-aspect").value || "16:9";
    const duration = clamp(Number($("np-duration").value) || 12, 3, 120);
    const fresh = createInitialState({ name, aspect, duration });
    $("new-project-modal").hidden = true;
    openProjectObj(fresh);
    toast(`Created "${name}"`);
  };

  document.querySelectorAll(".home-style-card[data-home-style]").forEach((btn) => {
    btn.onclick = () => {
      $("hb-style").value = btn.dataset.homeStyle;
      showEditor("headbop", "transform");
      runAutoHeadbop();
    };
  });

  document.querySelectorAll(".home-tool-card[data-open-side]").forEach((btn) => {
    btn.onclick = () => showEditor(btn.dataset.openSide, btn.dataset.openInsp);
  });

  $("home-tool-export").onclick = () => {
    showEditor();
    $("export-modal").hidden = false;
  };

  // Restore autosave / project library if present
  try {
    const saved = localStorage.getItem("vyra_web_autosave");
    if (saved) {
      const parsed = JSON.parse(saved);
      if (parsed && Array.isArray(parsed.layers) && parsed.layers.length) {
        if (!parsed.id) parsed.id = uid();
        state = parsed;
        selectedId = state.layers[0]?.id || null;
        const list = loadProjectList();
        if (!list.some((p) => p.id === state.id)) {
          saveProjectList([state, ...list].slice(0, 24));
        }
      }
    }
  } catch (_) {}

  // Register PWA service worker
  if ("serviceWorker" in navigator && window.location.protocol.startsWith("http")) {
    navigator.serviceWorker.register("./sw.js").catch(() => {});
  }

  // Launch on the Home Page by default
  syncAllUI();
  showHome();
})();
