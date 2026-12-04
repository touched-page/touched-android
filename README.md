<div align="center">

# touched-android (`touched`)

**Lightweight Android WebView thin-shell (launcher name: lowercase `touched`, matching the `t.` mark) complementing Mobile PWA `/share` + `catalog.touched.page` with native `ACTION_SEND` share-to-capture, zero-CORS on-device metadata bridge, native-feel mobile Soft-Nav & iOS-style `/settings`, and self-hosted `touched-node` switching.**

[![Build Android APK](https://github.com/touched-page/touched-android/actions/workflows/android-apk.yml/badge.svg)](https://github.com/touched-page/touched-android/actions/workflows/android-apk.yml) [![Preview APK](https://img.shields.io/badge/APK-v0.1.0--preview.1-059669?logo=android&logoColor=white)](https://github.com/touched-page/touched-android/releases/download/v0.1.0-preview.1/touched-android-v0.1.0-preview.1.apk) [![License: AGPL-3.0](https://img.shields.io/badge/license-AGPL--3.0-3B82F6)](./LICENSE) [![Docs](https://img.shields.io/badge/docs-touched--page.github.io-0F172A)](https://touched-page.github.io/guide/android)

English | [简体中文](./README.zh-CN.md) | [Android Guide](https://touched-page.github.io/guide/android) | [Architecture](https://touched-page.github.io/guide/architecture) | [Open Protocol](https://touched-page.github.io/guide/protocol)

</div>

## Direct APK Download

- **Latest Preview APK (`v0.1.0-preview.1`)**: **[Download touched-android-v0.1.0-preview.1.apk](https://github.com/touched-page/touched-android/releases/download/v0.1.0-preview.1/touched-android-v0.1.0-preview.1.apk)**
- **Release Notes & SHA-256**: [https://github.com/touched-page/touched-android/releases/tag/v0.1.0-preview.1](https://github.com/touched-page/touched-android/releases/tag/v0.1.0-preview.1)
- **Requirements**: Android 8.0+ (`minSdk = 26`, `compileSdk = 35`) · Requests only `android.permission.INTERNET` · Installed launcher name: **`touched`** (all-lowercase).

<table><tr><td align="center">

<picture>
  <source media="(prefers-color-scheme: dark)" srcset="https://touched-page.github.io/screenshots/en/mobile-app-dark.png" />
  <source media="(prefers-color-scheme: light)" srcset="https://touched-page.github.io/screenshots/en/mobile-app-light.png" />
  <img alt="touched mobile library with 36px toolbar, pure lock icon, and floating liquid-glass dock" src="https://touched-page.github.io/screenshots/en/mobile-app-light.png" width="260" />
</picture>

</td><td align="center">

<picture>
  <source media="(prefers-color-scheme: dark)" srcset="https://touched-page.github.io/screenshots/en/mobile-share-dark.png" />
  <source media="(prefers-color-scheme: light)" srcset="https://touched-page.github.io/screenshots/en/mobile-share-light.png" />
  <img alt="touched Mobile PWA /share powered by catalog.touched.page /v1/extract and ACTION_SEND" src="https://touched-page.github.io/screenshots/en/mobile-share-light.png" width="260" />
</picture>

</td><td align="center">

<picture>
  <source media="(prefers-color-scheme: dark)" srcset="https://touched-page.github.io/screenshots/en/mobile-settings-dark.png" />
  <source media="(prefers-color-scheme: light)" srcset="https://touched-page.github.io/screenshots/en/mobile-settings-light.png" />
  <img alt="touched mobile iOS-style drill-down Settings overview" src="https://touched-page.github.io/screenshots/en/mobile-settings-light.png" width="260" />
</picture>

</td></tr></table>

---

## Why a Thin-Shell Instead of a Heavy Native Clone

Reading novels, watching anime, and browsing catalogs on phones happen inside native apps where desktop browser extensions do not exist. `touched.page` already works cleanly in any mobile browser via Mobile PWA `/share` and [`https://catalog.touched.page`](https://github.com/touched-page/catalog-edge) (`/v1/extract` across **84 verified sources** + **15 keyless & CJK search providers**). `touched-android` wraps that native-feel mobile Soft-Nav web shell (0ms floating bottom dock, route skeletons, smart auto-hide toolbars, Pure Carbon Dark & Porcelain Light with `color-scheme: only light`, iOS-style drill-down `/settings`, and zero web footer) while adding the native hooks mobile browsers lack (see [Architecture & Open-Core](https://touched-page.github.io/guide/architecture)):

1. **System Share Capture (`ShareUrlExtractor.kt`) -> PWA `/share`**: Tap **Share -> touched.page** inside Qidian, Douban, Bilibili, WeRead, Steam, or any mobile browser to strip promotional copy, extract the canonical URL, and open `/share` backed by `catalog.touched.page` `/v1/extract` and your on-device fallback.
2. **Zero-CORS On-Device Metadata Bridge (`NativeBridge.kt`, `NativeBridgeUrlGuard.kt`)**: Injects `window.TouchedNative` strictly into your configured node origin. `fetchPageHtml` enforces public-IP DNS/SSRF validation (blocking loopback, RFC1918 private, link-local, CGNAT, ULA, and IPv4-mapped private addresses), max `5` redirects, and a `256 KB` cap—returning only `<title>`, `<meta>`, `<link rel="canonical">`, and JSON-LD directly from your phone when an edge extractor hits a challenge wall.
3. **First-Class Self-Hosted Node Switching (`ServerSwitcherDialog.kt`)**: Defaults to `https://touched.page`, and switches cleanly to any self-hosted [`touched-node`](https://github.com/touched-page/touched-node) `https://` origin from the account dropdown or offline screen.

## Architecture

```mermaid
flowchart LR
  Apps["Qidian / Douban / Bilibili / WeRead / Steam"] -- "Android ACTION_SEND" --> Extract["ShareUrlExtractor.kt"]
  Extract --> WebView["MainActivity WebView (/share)"]
  WebView -- "URL Extract (84 Sources) & Keyless Search" --> Edge["catalog.touched.page (AGPL-3.0 catalog-edge)"]
  WebView <--> Bridge["window.TouchedNative (Zero-CORS + SSRF Guard)"]
  Bridge -- "Direct On-Device HTTPS Fetch (<=256KB)" --> TargetSite["Original Work Webpage"]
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

| Repository | License | Role | Docs & Tools |
| --- | --- | --- | --- |
| [`touched-page/touched-node`](https://github.com/touched-page/touched-node) | `AGPL-3.0` | Single-user self-hosted Personal Media Library & blog (Reviews + Posts) with `/t/:id` topics, `/mcp`, embedded PGlite / PostgreSQL, and optional [`catalog-edge`](https://github.com/touched-page/catalog-edge) integration | [Self-Hosting](https://touched-page.github.io/guide/self-hosting) · [Architecture](https://touched-page.github.io/guide/architecture) |
| [`touched-page/catalog-edge`](https://github.com/touched-page/catalog-edge) | `AGPL-3.0` | Standalone Cloudflare Worker for 84-site SSRF-hardened URL metadata extraction (`/v1/extract`), keyless & CJK book federated search, and optional HMAC `catalogSig` signing (zero runtime deps) | [1-Click Deploy](https://deploy.workers.cloudflare.com/?url=https://github.com/touched-page/catalog-edge) · [Architecture](https://touched-page.github.io/guide/architecture) |
| [`touched-page/extension`](https://github.com/touched-page/extension) | `AGPL-3.0` | Optional Chrome / Edge (MV3) companion for Cloudflare/login-walled sites & 1-click capture while browsing (`84` verified sources + `v1.2.0` 12-site / 14-rule starter pack with safe circular badges) | [Extension Guide](https://touched-page.github.io/guide/extension) · [Rule Validator](https://touched-page.github.io/guide/extension#interactive-rule-pack-validator) |
| [`touched-page/touched-android`](https://github.com/touched-page/touched-android) | `AGPL-3.0` | Lightweight Android thin-shell (`touched`) complementing Mobile PWA `/share` & [`catalog-edge`](https://github.com/touched-page/catalog-edge) with `ACTION_SEND`, zero-CORS on-device bridge & native Soft-Nav shell | [Android Shell](https://touched-page.github.io/guide/android) · [Preview APK](https://github.com/touched-page/touched-android/releases/download/v0.1.0-preview.1/touched-android-v0.1.0-preview.1.apk) |
| [`touched-page/touched-frontend`](https://github.com/touched-page/touched-frontend) | `Apache-2.0` | Zero-DB Vercel personal blog (`Me · Posts · Library`) & `<touched-work-card>` Web Component | [Frontend Guide](https://touched-page.github.io/guide/frontend) |
| [`touched-page/extension-store`](https://github.com/touched-page/extension-store) | `Apache-2.0` | Community declarative site-rules registry (`registry.json` + automated ReDoS/badge/schema validator) | [Submit Rule PR](https://touched-page.github.io/guide/extension#submit-a-site-rule-pr) |
| [`touched-page/mcp`](https://github.com/touched-page/mcp) | `Apache-2.0` | Official Model Context Protocol (MCP) server (Remote Streamable HTTP `/mcp` + local `stdio` CLI) with 12 safe tools | [MCP Guide](https://touched-page.github.io/guide/mcp) |
| [`touched-page/touched-page.github.io`](https://github.com/touched-page/touched-page.github.io) | `Apache-2.0` | Official site, manifesto, Open-Core architecture, `touched.json v1` playground & badge/rule validator | [Live Docs](https://touched-page.github.io/) · [Playground](https://touched-page.github.io/guide/protocol#interactive-protocol-playground) |
| [`touched-page/.github`](https://github.com/touched-page/.github) | `Apache-2.0` | Organization profile, 9-repo ecosystem index & community standards | [EN Profile](https://github.com/touched-page) · [简体中文](https://github.com/touched-page/.github/blob/main/profile/README.zh-CN.md) |

## Contributing & License

Read [CONTRIBUTING.md](./CONTRIBUTING.md) to expand share-text extractors for more apps or test new Android versions. Released under the [GNU Affero General Public License v3.0 (AGPL-3.0-only)](./LICENSE) with Section 7(b) attribution preservation in [NOTICE](./NOTICE).
