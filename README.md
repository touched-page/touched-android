<div align="center">

# touched-android

**Lightweight Android WebView thin-shell with native `ACTION_SEND` share-to-capture, zero-CORS on-device metadata bridge, and self-hosted `touched-node` switching.**

[![Build Android APK](https://github.com/touched-page/touched-android/actions/workflows/android-apk.yml/badge.svg)](https://github.com/touched-page/touched-android/actions/workflows/android-apk.yml) [![Preview APK](https://img.shields.io/badge/APK-v0.1.0--preview.1-059669?logo=android&logoColor=white)](https://github.com/touched-page/touched-android/releases/download/v0.1.0-preview.1/touched-android-v0.1.0-preview.1.apk) [![License: MIT](https://img.shields.io/badge/license-MIT-3B82F6)](./LICENSE) [![Docs](https://img.shields.io/badge/docs-touched--page.github.io-0F172A)](https://touched-page.github.io/guide/android)

English | [简体中文](./README.zh-CN.md) | [Android Guide](https://touched-page.github.io/guide/android) | [Architecture](https://touched-page.github.io/guide/architecture) | [Open Protocol](https://touched-page.github.io/guide/protocol)

</div>

## Direct APK Download

- **Latest Preview APK (`v0.1.0-preview.1`)**: **[Download touched-android-v0.1.0-preview.1.apk](https://github.com/touched-page/touched-android/releases/download/v0.1.0-preview.1/touched-android-v0.1.0-preview.1.apk)**
- **Release Notes & SHA-256**: [https://github.com/touched-page/touched-android/releases/tag/v0.1.0-preview.1](https://github.com/touched-page/touched-android/releases/tag/v0.1.0-preview.1)
- **Requirements**: Android 8.0+ (`minSdk = 26`, `compileSdk = 35`) · Requests only `android.permission.INTERNET`.

<picture>
  <source media="(prefers-color-scheme: dark)" srcset="https://touched-page.github.io/screenshots/en/mobile-feed-dark.png" />
  <source media="(prefers-color-scheme: light)" srcset="https://touched-page.github.io/screenshots/en/mobile-feed-light.png" />
  <img alt="touched.page mobile library with 1-row toolbar and glass filter popover" src="https://touched-page.github.io/screenshots/en/mobile-feed-light.png" width="340" />
</picture>

---

## Why a Thin-Shell Instead of a Heavy Native Clone

Reading novels, watching anime, and browsing catalogs on phones happen inside native apps where desktop browser extensions do not exist. `touched-android` wraps the responsive web experience cleanly while adding the two native hooks mobile browsers lack (see [Architecture & Open-Core](https://touched-page.github.io/guide/architecture)):

1. **System Share Capture (`ShareUrlExtractor.kt`)**: Tap **Share -> touched.page** inside Qidian, Douban, Bilibili, WeRead, Steam, or any mobile browser to strip promotional copy, extract the canonical URL, and open `/share` ready to rate and file.
2. **Zero-CORS On-Device Metadata Bridge (`NativeBridge.kt`, `NativeBridgeUrlGuard.kt`)**: Injects `window.TouchedNative` strictly into your configured node origin. `fetchPageHtml` enforces public-IP DNS/SSRF validation (blocking loopback, RFC1918 private, link-local, CGNAT, ULA, and IPv4-mapped private addresses), max `5` redirects, and a `256 KB` cap—returning only `<title>`, `<meta>`, `<link rel="canonical">`, and JSON-LD.
3. **First-Class Self-Hosted Node Switching (`ServerSwitcherDialog.kt`)**: Defaults to `https://touched.page`, and switches cleanly to any self-hosted [`touched-node`](https://github.com/touched-page/touched-node) `https://` origin from the account dropdown or offline screen.

## Architecture

```mermaid
flowchart LR
  Apps["Qidian / Douban / Bilibili / WeRead / Steam"] -- "Android ACTION_SEND" --> Extract["ShareUrlExtractor.kt"]
  Extract --> WebView["MainActivity WebView (/share)"]
  WebView <--> Bridge["window.TouchedNative (Zero-CORS + SSRF Guard)"]
  Bridge -- "Direct HTTPS Fetch (<=256KB)" --> TargetSite["Original Work Webpage"]
  WebView --> Server["touched.page Cloud or Custom touched-node"]
```

## `window.TouchedNative` Bridge Contract

| Member | Behavior |
| --- | --- |
| `isNativeShell` | Always `true` inside the Android shell |
| `platform` | `"android"` |
| `fetchPageMetadata(url)` | High-level metadata extraction helper |
| `fetchPageHtml(reqId, url)` | On-device HTTPS head/JSON-LD extraction (zero server egress, SSRF-guarded) |
| `setStatusBarTheme(theme)` | Syncs system status bar contrast with `"light"` or `"dark"` theme |
| `openServerSwitcher()` | Opens the native node origin switcher dialog |

## Switching to Your Self-Hosted `touched-node`

1. Open the top-right account menu inside the app and tap **Switch Server** (or tap **Switch Node** on the connection fallback view).
2. Enter your self-hosted `touched-node` `https://` domain (e.g. `https://library.example.com`).
3. Release builds enforce HTTPS; Debug builds also allow `localhost`, `127.0.0.1`, and `10.0.2.2`.

## Local Development (JDK 17 · SDK 35 · Gradle 8.10.2)

```bash
gradle testDebugUnitTest assembleDebug --no-daemon
# Output: app/build/outputs/apk/debug/app-debug.apk
```

## Ecosystem

| Repository | Role | Docs & Tools |
| --- | --- | --- |
| [`touched-page/touched-node`](https://github.com/touched-page/touched-node) | Single-user self-hosted Personal Media Library, blog, `/t/:id` topics & `/mcp` node (Docker + embedded PGlite / PostgreSQL) | [Self-Hosting](https://touched-page.github.io/guide/self-hosting) · [Architecture](https://touched-page.github.io/guide/architecture) |
| [`touched-page/touched-frontend`](https://github.com/touched-page/touched-frontend) | Zero-DB Vercel personal blog & library template + `<touched-work-card>` Web Component | [Frontend Guide](https://touched-page.github.io/guide/frontend) |
| [`touched-page/extension`](https://github.com/touched-page/extension) | Chrome / Edge Manifest V3 1-click capture extension & `v1.2.0` 12-site starter rule pack with safe circular badges | [Extension Guide](https://touched-page.github.io/guide/extension) · [Rule Validator](https://touched-page.github.io/guide/extension#interactive-rule-pack-validator) |
| [`touched-page/extension-store`](https://github.com/touched-page/extension-store) | Community declarative site-rules registry (`registry.json` + automated ReDoS/badge/schema validator) | [Submit Rule PR](https://touched-page.github.io/guide/extension#submit-a-site-rule-pr) |
| [`touched-page/touched-android`](https://github.com/touched-page/touched-android) | Lightweight Android WebView thin-shell with `ACTION_SEND` share capture & zero-CORS bridge | [Android Shell](https://touched-page.github.io/guide/android) · [Preview APK](https://github.com/touched-page/touched-android/releases/download/v0.1.0-preview.1/touched-android-v0.1.0-preview.1.apk) |
| [`touched-page/mcp`](https://github.com/touched-page/mcp) | Official Model Context Protocol (MCP) server (Remote Streamable HTTP `/mcp` + local `stdio` CLI) for Claude, Cursor & OpenCode | [MCP Guide](https://touched-page.github.io/guide/mcp) |
| [`touched-page/touched-page.github.io`](https://github.com/touched-page/touched-page.github.io) | Official site, manifesto, Open-Core architecture, `touched.json v1` playground & badge/rule validator | [Live Docs](https://touched-page.github.io/) · [Playground](https://touched-page.github.io/guide/protocol#interactive-protocol-playground) |

## Contributing & License

Read [CONTRIBUTING.md](./CONTRIBUTING.md) to expand share-text extractors for more apps or test new Android versions. Released under the [MIT License](./LICENSE).
