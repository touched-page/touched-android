<div align="center">

# touched-android (`touched`)

Lightweight Android app for [touched.page](https://touched.page) and self-hosted [`touched-node`](https://github.com/touched-page/touched-node), with direct share-to-save from other apps.

[![Build Android APK](https://github.com/touched-page/touched-android/actions/workflows/android-apk.yml/badge.svg)](https://github.com/touched-page/touched-android/actions/workflows/android-apk.yml) [![Preview APK](https://img.shields.io/badge/APK-v0.1.0--preview.1-059669?logo=android&logoColor=white)](https://github.com/touched-page/touched-android/releases/download/v0.1.0-preview.1/touched-android-v0.1.0-preview.1.apk) [![License: AGPL-3.0](https://img.shields.io/badge/license-AGPL--3.0-3B82F6)](./LICENSE) [![Docs](https://img.shields.io/badge/docs-touched--page.github.io-0F172A)](https://touched-page.github.io/guide/android)

English | [简体中文](./README.zh-CN.md) | [Android Guide](https://touched-page.github.io/guide/android) | [Self-Hosting](https://touched-page.github.io/guide/self-hosting)

</div>

## Download APK

- **Latest Preview (`v0.1.0-preview.1`)**: **[Download touched-android-v0.1.0-preview.1.apk](https://github.com/touched-page/touched-android/releases/download/v0.1.0-preview.1/touched-android-v0.1.0-preview.1.apk)**
- **Release Notes & Checksum**: [https://github.com/touched-page/touched-android/releases/tag/v0.1.0-preview.1](https://github.com/touched-page/touched-android/releases/tag/v0.1.0-preview.1)
- **Requirements**: Android 8.0+ · Requests only network access (`INTERNET`) · Launcher name: **`touched`**.

<table><tr><td align="center">

<picture>
  <source media="(prefers-color-scheme: dark)" srcset="https://touched-page.github.io/screenshots/en/mobile-app-dark.png" />
  <source media="(prefers-color-scheme: light)" srcset="https://touched-page.github.io/screenshots/en/mobile-app-light.png" />
  <img alt="touched Android personal library view" src="https://touched-page.github.io/screenshots/en/mobile-app-light.png" width="260" />
</picture>

</td><td align="center">

<picture>
  <source media="(prefers-color-scheme: dark)" srcset="https://touched-page.github.io/screenshots/en/mobile-share-dark.png" />
  <source media="(prefers-color-scheme: light)" srcset="https://touched-page.github.io/screenshots/en/mobile-share-light.png" />
  <img alt="touched Android quick share capture screen" src="https://touched-page.github.io/screenshots/en/mobile-share-light.png" width="260" />
</picture>

</td><td align="center">

<picture>
  <source media="(prefers-color-scheme: dark)" srcset="https://touched-page.github.io/screenshots/en/mobile-settings-dark.png" />
  <source media="(prefers-color-scheme: light)" srcset="https://touched-page.github.io/screenshots/en/mobile-settings-light.png" />
  <img alt="touched Android settings menu" src="https://touched-page.github.io/screenshots/en/mobile-settings-light.png" width="260" />
</picture>

</td></tr></table>

---

## What You Can Do

- **Share directly from other apps**: Tap **Share -> touched** inside Qidian, Douban, Bilibili, WeRead, Steam, or any mobile browser to clean promotional text and open the quick-save screen.
- **Read page details on your phone**: When a link needs your local connection, the app fetches basic page metadata (title, author, cover) directly on-device while blocking private local network addresses.
- **Switch servers anytime**: Connects to `https://touched.page` by default, and switches to any self-hosted `touched-node` HTTPS address from the account menu.
- **Minimal permissions**: Lightweight shell requesting only `INTERNET`, with synchronized dark and light status bars.

## Quick Start (3 Steps)

1. Install **[touched-android-v0.1.0-preview.1.apk](https://github.com/touched-page/touched-android/releases/download/v0.1.0-preview.1/touched-android-v0.1.0-preview.1.apk)** on Android 8.0 or newer.
2. Sign in to `https://touched.page`, or open the top-right account menu and tap **Switch Server** to point at your own `touched-node`.
3. In any reading, film, or game app, tap **Share** and choose **touched** to rate and save the work.

## Build from Source & Docs

- Main site: [https://touched.page](https://touched.page)
- Full Android guide & bridge reference: [Online Guide](https://touched-page.github.io/guide/android)

```bash
# Requires JDK 17, Android SDK 35, Gradle 8.10.2
gradle testDebugUnitTest assembleDebug --no-daemon
```

## Ecosystem

| Repository | License | What it does | Docs |
| --- | --- | --- | --- |
| [`touched-page/touched-node`](https://github.com/touched-page/touched-node) | `AGPL-3.0` | Self-hosted personal media library and blog with Docker, RSS, `touched.json`, and built-in MCP | [Self-Hosting](https://touched-page.github.io/guide/self-hosting) |
| [`touched-page/catalog-edge`](https://github.com/touched-page/catalog-edge) | `AGPL-3.0` | Cloudflare Worker for searching public catalogs and reading work details from pasted links | [1-Click Deploy](https://deploy.workers.cloudflare.com/?url=https://github.com/touched-page/catalog-edge) |
| [`touched-page/extension`](https://github.com/touched-page/extension) | `AGPL-3.0` | Optional Chrome and Edge extension for one-click saving and rating while browsing | [Extension Guide](https://touched-page.github.io/guide/extension) |
| [`touched-page/touched-android`](https://github.com/touched-page/touched-android) | `AGPL-3.0` | Lightweight Android app (`touched`) with share-to-save from other apps and node switching | [Android Guide](https://touched-page.github.io/guide/android) · [APK](https://github.com/touched-page/touched-android/releases/download/v0.1.0-preview.1/touched-android-v0.1.0-preview.1.apk) |
| [`touched-page/touched-frontend`](https://github.com/touched-page/touched-frontend) | `Apache-2.0` | Customizable Vercel personal blog template and embeddable `<touched-work-card>` widget | [Frontend Guide](https://touched-page.github.io/guide/frontend) |
| [`touched-page/extension-store`](https://github.com/touched-page/extension-store) | `Apache-2.0` | Community directory of plain-JSON site capture rules for the browser extension | [Submit a Rule](https://touched-page.github.io/guide/extension#submit-a-site-rule-pr) |
| [`touched-page/mcp`](https://github.com/touched-page/mcp) | `Apache-2.0` | Official MCP server connecting your library and taste profile to Claude, Cursor, and OpenCode | [MCP Guide](https://touched-page.github.io/guide/mcp) |
| [`touched-page/touched-page.github.io`](https://github.com/touched-page/touched-page.github.io) | `Apache-2.0` | Official website, guides, open protocol docs, and browser tools | [Docs](https://touched-page.github.io/) · [Playground](https://touched-page.github.io/guide/protocol#interactive-protocol-playground) |
| [`touched-page/.github`](https://github.com/touched-page/.github) | `Apache-2.0` | Organization profile and repository directory | [Profile](https://github.com/touched-page) |

## License

Released under [AGPL-3.0-only](./LICENSE) with attribution terms in [NOTICE](./NOTICE). See [CONTRIBUTING.md](./CONTRIBUTING.md) to contribute.
