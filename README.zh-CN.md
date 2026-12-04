<div align="center">

# touched-android（`touched`）

面向 [touched.page](https://touched.page) 与自建 [`touched-node`](https://github.com/touched-page/touched-node) 的轻量 Android 客户端，支持从其他 App 直接分享入库。

[![Build Android APK](https://github.com/touched-page/touched-android/actions/workflows/android-apk.yml/badge.svg)](https://github.com/touched-page/touched-android/actions/workflows/android-apk.yml) [![Preview APK](https://img.shields.io/badge/APK-v0.1.0--preview.1-059669?logo=android&logoColor=white)](https://github.com/touched-page/touched-android/releases/download/v0.1.0-preview.1/touched-android-v0.1.0-preview.1.apk) [![License: AGPL-3.0](https://img.shields.io/badge/license-AGPL--3.0-3B82F6)](./LICENSE) [![Docs](https://img.shields.io/badge/docs-touched--page.github.io-0F172A)](https://touched-page.github.io/guide/android)

[English](./README.md) | 简体中文 | [Android 指南](https://touched-page.github.io/zh/guide/android) | [自建部署](https://touched-page.github.io/zh/guide/self-hosting)

</div>

## 下载安装包（APK）

- **最新预览版（`v0.1.0-preview.1`）**：**[下载 touched-android-v0.1.0-preview.1.apk](https://github.com/touched-page/touched-android/releases/download/v0.1.0-preview.1/touched-android-v0.1.0-preview.1.apk)**
- **发布说明与校验值**：[https://github.com/touched-page/touched-android/releases/tag/v0.1.0-preview.1](https://github.com/touched-page/touched-android/releases/tag/v0.1.0-preview.1)
- **系统要求**：Android 8.0 及以上 · 仅申请联网权限（`INTERNET`）· 桌面图标名为 **`touched`**。

<table><tr><td align="center">

<picture>
  <source media="(prefers-color-scheme: dark)" srcset="https://touched-page.github.io/screenshots/zh/mobile-app-dark.png" />
  <source media="(prefers-color-scheme: light)" srcset="https://touched-page.github.io/screenshots/zh/mobile-app-light.png" />
  <img alt="touched Android 个人媒体库界面" src="https://touched-page.github.io/screenshots/zh/mobile-app-light.png" width="260" />
</picture>

</td><td align="center">

<picture>
  <source media="(prefers-color-scheme: dark)" srcset="https://touched-page.github.io/screenshots/zh/mobile-share-dark.png" />
  <source media="(prefers-color-scheme: light)" srcset="https://touched-page.github.io/screenshots/zh/mobile-share-light.png" />
  <img alt="touched Android 系统分享快收界面" src="https://touched-page.github.io/screenshots/zh/mobile-share-light.png" width="260" />
</picture>

</td><td align="center">

<picture>
  <source media="(prefers-color-scheme: dark)" srcset="https://touched-page.github.io/screenshots/zh/mobile-settings-dark.png" />
  <source media="(prefers-color-scheme: light)" srcset="https://touched-page.github.io/screenshots/zh/mobile-settings-light.png" />
  <img alt="touched Android 设置总览界面" src="https://touched-page.github.io/screenshots/zh/mobile-settings-light.png" width="260" />
</picture>

</td></tr></table>

---

## 核心功能

- **从其他 App 直接分享入库**：在起点、豆瓣、Bilibili、微信读书、Steam 或任意手机浏览器中点击 **分享 → touched**，自动清理分享口令并直达记录页。
- **本机直接读取页面信息**：遇到需要手机本地网络访问的作品页时，直接在端侧提取标题、作者与封面，并自动拦截内网地址。
- **随时切换自建节点**：默认连接 `https://touched.page`，可在右上角头像菜单中一键切换到你的自建 `touched-node`。
- **克制轻量**：仅申请 `INTERNET` 权限，状态栏随深浅主题自动切换。

## 三步快速开始

1. 在 Android 8.0 及以上设备安装 **[touched-android-v0.1.0-preview.1.apk](https://github.com/touched-page/touched-android/releases/download/v0.1.0-preview.1/touched-android-v0.1.0-preview.1.apk)**。
2. 登录 `https://touched.page`，或在右上角账号菜单中点击 **切换节点** 填入你的自建地址。
3. 在任意读书、影音或游戏 App 中点击 **分享 → touched**，即可快速打分入库。

## 本地构建与文档

- 官方网站：[https://touched.page](https://touched.page)
- 完整使用说明与桥接接口：[在线指南](https://touched-page.github.io/zh/guide/android)

```bash
# 需要 JDK 17、Android SDK 35、Gradle 8.10.2
gradle testDebugUnitTest assembleDebug --no-daemon
```

## 生态仓库

| 仓库 | 协议 | 用途 | 文档 |
| --- | --- | --- | --- |
| [`touched-page/touched-node`](https://github.com/touched-page/touched-node) | `AGPL-3.0` | 单人自建个人媒体库与博客节点，支持 Docker 一键启动、RSS、`touched.json` 与内置 MCP | [自建文档](https://touched-page.github.io/zh/guide/self-hosting) |
| [`touched-page/catalog-edge`](https://github.com/touched-page/catalog-edge) | `AGPL-3.0` | 独立 Cloudflare Worker，用于站内目录搜索与粘贴链接自动读取作品信息 | [一键部署](https://deploy.workers.cloudflare.com/?url=https://github.com/touched-page/catalog-edge) |
| [`touched-page/extension`](https://github.com/touched-page/extension) | `AGPL-3.0` | 可选 Chrome / Edge 浏览器扩展，浏览作品页时一键打分、归类与入库 | [扩展指南](https://touched-page.github.io/zh/guide/extension) |
| [`touched-page/touched-android`](https://github.com/touched-page/touched-android) | `AGPL-3.0` | 轻量 Android 客户端（`touched`），支持从其他 App 直接分享入库与切换自建节点 | [Android 指南](https://touched-page.github.io/zh/guide/android) · [下载 APK](https://github.com/touched-page/touched-android/releases/download/v0.1.0-preview.1/touched-android-v0.1.0-preview.1.apk) |
| [`touched-page/touched-frontend`](https://github.com/touched-page/touched-frontend) | `Apache-2.0` | 可自由定制的 Vercel 个人博客模板与可嵌入任意网页的 `<touched-work-card>` 卡片 | [前端模板](https://touched-page.github.io/zh/guide/frontend) |
| [`touched-page/extension-store`](https://github.com/touched-page/extension-store) | `Apache-2.0` | 浏览器扩展的社区纯 JSON 站点规则目录 | [提交规则](https://touched-page.github.io/zh/guide/extension#%E6%8F%90%E4%BA%A4%E4%BD%A0%E7%9A%84%E7%AB%99%E7%82%B9%E8%A7%84%E5%88%99) |
| [`touched-page/mcp`](https://github.com/touched-page/mcp) | `Apache-2.0` | 官方 MCP 服务，让 Claude、Cursor、OpenCode 直接读取你的个人库与品味画像 | [MCP 指南](https://touched-page.github.io/zh/guide/mcp) |
| [`touched-page/touched-page.github.io`](https://github.com/touched-page/touched-page.github.io) | `Apache-2.0` | 官方网站、使用指南、开放协议文档与在线工具 | [中文文档](https://touched-page.github.io/zh/) · [协议演练场](https://touched-page.github.io/zh/guide/protocol#%E5%9C%A8%E7%BA%BF%E5%8D%8F%E8%AE%AE%E6%A0%A1%E9%AA%8C%E4%B8%8E%E9%A2%84%E8%A7%88%E6%BC%94%E7%BB%83%E5%9C%BA) |
| [`touched-page/.github`](https://github.com/touched-page/.github) | `Apache-2.0` | 组织主页与公开仓库导航 | [中文简介](https://github.com/touched-page/.github/blob/main/profile/README.zh-CN.md) |

## 开源协议

本项目采用 [AGPL-3.0-only](./LICENSE) 开源，署名说明见 [NOTICE](./NOTICE)。参与贡献请阅读 [CONTRIBUTING.md](./CONTRIBUTING.md)。
