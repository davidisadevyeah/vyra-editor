(() => {
  const OWNER = "davidisadevyeah";
  const REPO = "vyra-editor";
  const API_URL = `https://api.github.com/repos/${OWNER}/${REPO}/releases/latest`;
  const RELEASES_URL = `https://github.com/${OWNER}/${REPO}/releases`;
  const ACTIONS_URL = `https://github.com/${OWNER}/${REPO}/actions`;

  const elBadge = document.getElementById("release-badge");
  const elDot = document.getElementById("release-dot");
  const elBtn = document.getElementById("primary-download-btn");
  const elBtnLabel = document.getElementById("primary-download-label");
  const elVersion = document.getElementById("meta-version");
  const elSize = document.getElementById("meta-size");
  const elStatusNote = document.getElementById("release-status-note");
  const elBuildsSection = document.getElementById("all-builds");
  const elBuildsGrid = document.getElementById("builds-grid");
  const elDateLabel = document.getElementById("release-date-label");

  function formatBytes(bytes) {
    if (!Number.isFinite(bytes) || bytes <= 0) return "";
    const mb = bytes / (1024 * 1024);
    return `${mb.toFixed(1)} MB`;
  }

  function formatDate(iso) {
    if (!iso) return "";
    const d = new Date(iso);
    if (Number.isNaN(d.getTime())) return "";
    return d.toLocaleDateString(undefined, { year: "numeric", month: "short", day: "numeric" });
  }

  function makeBuildCard(asset) {
    const card = document.createElement("div");
    card.className = "build-card";

    const info = document.createElement("div");
    const title = document.createElement("h3");
    const isRelease = asset.name.toLowerCase().includes("release");
    title.textContent = isRelease ? "Signed Release APK" : "Debug APK";

    const sub = document.createElement("p");
    const sizeTxt = formatBytes(asset.size);
    sub.textContent = sizeTxt ? `${asset.name} · ${sizeTxt}` : asset.name;

    info.appendChild(title);
    info.appendChild(sub);

    const link = document.createElement("a");
    link.href = asset.browser_download_url;
    link.className = isRelease ? "btn btn-sm btn-primary" : "btn btn-sm btn-secondary";
    link.textContent = "Download";
    link.setAttribute("rel", "noopener noreferrer");

    card.appendChild(info);
    card.appendChild(link);
    return card;
  }

  async function loadLatestRelease() {
    try {
      const res = await fetch(API_URL, {
        headers: { Accept: "application/vnd.github+json" }
      });

      if (res.status === 404) {
        elBadge.textContent = "Android 7.0+ · No tagged release yet";
        elSize.textContent = "Use CI Artifacts";
        elBtn.href = ACTIONS_URL;
        elBtnLabel.textContent = "Get Debug APK from Actions";
        elStatusNote.textContent = "No tagged GitHub Release has been published yet. Download the latest APK artifact from ";
        const a = document.createElement("a");
        a.href = ACTIONS_URL;
        a.target = "_blank";
        a.rel = "noopener noreferrer";
        a.textContent = "GitHub Actions";
        elStatusNote.appendChild(a);
        elStatusNote.appendChild(document.createTextNode(", or push a tag like "));
        const c = document.createElement("code");
        c.textContent = "v1.0.0";
        elStatusNote.appendChild(c);
        elStatusNote.appendChild(document.createTextNode(" to publish a release automatically."));
        return;
      }

      if (!res.ok) throw new Error(`HTTP ${res.status}`);

      const release = await res.json();
      const apks = Array.isArray(release.assets)
        ? release.assets.filter((a) => typeof a.name === "string" && a.name.toLowerCase().endsWith(".apk"))
        : [];

      const tag = release.tag_name || "v1.0";
      const published = formatDate(release.published_at);
      elVersion.textContent = tag;

      if (apks.length === 0) {
        elBadge.textContent = `Android 7.0+ · ${tag} published`;
        elSize.textContent = "See Releases";
        elBtn.href = release.html_url || RELEASES_URL;
        elBtnLabel.textContent = `View ${tag} Release`;
        return;
      }

      const preferred =
        apks.find((a) => a.name.toLowerCase().includes("release")) || apks[0];

      elDot.classList.add("ready");
      elBadge.textContent = `Android 7.0+ · Latest ${tag}`;
      elBtn.href = preferred.browser_download_url;
      elBtnLabel.textContent = `Download APK (${tag})`;
      elSize.textContent = formatBytes(preferred.size) || "APK Ready";

      if (published) {
        elDateLabel.textContent = `Published ${published}`;
      }

      elBuildsGrid.innerHTML = "";
      apks.forEach((asset) => elBuildsGrid.appendChild(makeBuildCard(asset)));
      elBuildsSection.hidden = false;

      const kind = preferred.name.toLowerCase().includes("release") ? "signed release" : "debug";
      elStatusNote.textContent = "Directly downloads ";
      const c = document.createElement("code");
      c.textContent = preferred.name;
      elStatusNote.appendChild(c);
      elStatusNote.appendChild(document.createTextNode(` (${kind}) from `));
      const a = document.createElement("a");
      a.href = release.html_url || RELEASES_URL;
      a.target = "_blank";
      a.rel = "noopener noreferrer";
      a.textContent = "GitHub Releases";
      elStatusNote.appendChild(a);
      elStatusNote.appendChild(document.createTextNode("."));
    } catch (_) {
      elBadge.textContent = "Android 7.0+ · GitHub Releases";
      elSize.textContent = "View on GitHub";
      elBtn.href = RELEASES_URL;
      elBtnLabel.textContent = "Open Releases";
    }
  }

  // Install guide tabs
  document.querySelectorAll(".tab-btn").forEach((btn) => {
    btn.addEventListener("click", () => {
      const target = btn.getAttribute("data-tab");
      document.querySelectorAll(".tab-btn").forEach((b) => {
        const active = b === btn;
        b.classList.toggle("active", active);
        b.setAttribute("aria-selected", String(active));
      });
      document.querySelectorAll(".steps-panel").forEach((panel) => {
        panel.classList.toggle("active", panel.id === `tab-${target}`);
      });
    });
  });

  loadLatestRelease();
})();
