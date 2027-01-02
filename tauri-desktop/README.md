# VYRA Studio — Tauri v2 Desktop Source

This folder packages the working `docs/` web editor into native desktop installers using **Tauri v2**.

## Prerequisites
- **Node.js** 18+
- **Rust** (`rustup` from https://rustup.rs)
- Platform WebView build tools (per official Tauri v2 prerequisites: https://v2.tauri.app/start/prerequisites/)

## Build Steps

1. Install the Tauri CLI:
   ```bash
   cd tauri-desktop
   npm install
   ```

2. (Optional, recommended before building on Mac) generate the full icon set including `icon.icns`:
   ```bash
   npm run icons
   ```

3. Build the installer:
   ```bash
   npm run build
   ```

4. Find the compiled installers inside:
   - `tauri-desktop/src-tauri/target/release/bundle/nsis/` (`.exe` installer)
   - `tauri-desktop/src-tauri/target/release/bundle/dmg/` (`.dmg` disk image)

5. Copy them into your site's `docs/downloads/` folder as:
   - `docs/downloads/vyra-studio-setup.exe`
   - `docs/downloads/vyra-studio.dmg`

   The Download page (`docs/download.html`) automatically detects them and switches each card to **Ready to download**.

> Note: Tauri creates each platform's installer when compiled on that matching operating system (build the `.exe` on a Windows PC, and build the `.dmg` on a Mac).
