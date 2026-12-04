<div align="center">

# touched-android（`touched`）

**轻量级 Android WebView 薄壳客户端（桌面全小写短名 `touched`，与 `t.` 圆标统一）：配合移动端 PWA `/share` 与 `catalog.touched.page`，承载移动端 0ms 软切页悬浮底栏与 iOS 二级设置体验，提供起点、豆瓣、Bilibili、微信读书、Steam 系统分享直收、端侧零跨域元数据桥接与自建 `touched-node` 一键切换。**

[![Build Android APK](https://github.com/touched-page/touched-android/actions/workflows/android-apk.yml/badge.svg)](https://github.com/touched-page/touched-android/actions/workflows/android-apk.yml) [![Preview APK](https://img.shields.io/badge/APK-v0.1.0--preview.1-059669?logo=android&logoColor=white)](https://github.com/touched-page/touched-android/releases/download/v0.1.0-preview.1/touched-android-v0.1.0-preview.1.apk) [![License: AGPL-3.0](https://img.shields.io/badge/license-AGPL--3.0-3B82F6)](./LICENSE) [![Docs](https://img.shields.io/badge/docs-touched--page.github.io-0F172A)](https://touched-page.github.io/guide/android)

[English](./README.md) | 简体中文 | [Android 文档](https://touched-page.github.io/zh/guide/android) | [系统架构](https://touched-page.github.io/zh/guide/architecture) | [开放协议](https://touched-page.github.io/zh/guide/protocol)

</div>

## 直接下载安装包（APK）

- **最新预览版（`v0.1.0-preview.1`）**：**[直接下载 touched-android-v0.1.0-preview.1.apk](https://github.com/touched-page/touched-android/releases/download/v0.1.0-preview.1/touched-android-v0.1.0-preview.1.apk)**
- **发布说明与 SHA-256 校验**：[https://github.com/touched-page/touched-android/releases/tag/v0.1.0-preview.1](https://github.com/touched-page/touched-android/releases/tag/v0.1.0-preview.1)
- **系统要求**：Android 8.0 及以上（`minSdk = 26`，`compileSdk = 35`），仅申请 `android.permission.INTERNET` 一项权限；手机桌面安装名称为全小写 **`touched`**。

<table><tr><td align="center">

<picture>
  <source media="(prefers-color-scheme: dark)" srcset="https://touched-page.github.io/screenshots/zh/mobile-app-dark.png" />
  <source media="(prefers-color-scheme: light)" srcset="https://touched-page.github.io/screenshots/zh/mobile-app-light.png" />
  <img alt="touched 移动端个人媒体库（单行工具栏、纯净锁头与悬浮液态玻璃底栏）" src="https://touched-page.github.io/screenshots/zh/mobile-app-light.png" width="260" />
</picture>

</td><td align="center">

<picture>
  <source media="(prefers-color-scheme: dark)" srcset="https://touched-page.github.io/screenshots/zh/mobile-share-dark.png" />
  <source media="(prefers-color-scheme: light)" srcset="https://touched-page.github.io/screenshots/zh/mobile-share-light.png" />
  <img alt="touched 移动端 PWA /share 配合 catalog.touched.page 与系统分享入库" src="https://touched-page.github.io/screenshots/zh/mobile-share-light.png" width="260" />
</picture>

</td><td align="center">

<picture>
  <source media="(prefers-color-scheme: dark)" srcset="https://touched-page.github.io/screenshots/zh/mobile-settings-dark.png" />
  <source media="(prefers-color-scheme: light)" srcset="https://touched-page.github.io/screenshots/zh/mobile-settings-light.png" />
  <img alt="touched 移动端 iOS 二级钻取设置总览" src="https://touched-page.github.io/screenshots/zh/mobile-settings-light.png" width="260" />
</picture>

</td></tr></table>

---

## 为什么做成薄壳客户端

手机上的追番、看书与逛游戏库大多发生在原生 App 里，没有桌面浏览器扩展可用。`touched.page` 在任何手机浏览器中已可直接通过 PWA `/share` 搭配 [`https://catalog.touched.page`](https://github.com/touched-page/catalog-edge)（`/v1/extract` 覆盖 **84 个认证来源** + **15 个免密钥与中日韩书库搜索源**）完成收录；`touched-android` 完整承载这一移动端 Web 外壳（0ms 悬浮底栏软切页与路由骨架屏、智能吸顶单行工具栏、纯净碳黑画廊暗色与 `color-scheme: only light` 瓷白亮色、iOS 二级钻取 `/settings`，并隐藏传统网页页脚），再补齐手机浏览器缺失的原生能力（见 [系统架构与开源边界](https://touched-page.github.io/zh/guide/architecture)）：

1. **系统分享直收（`ShareUrlExtractor.kt`）→ PWA `/share`**：在起点读书、豆瓣、Bilibili、微信读书、Steam 或任意浏览器点击 **分享 → touched.page**，自动剥离推广口令并提取标准作品链接，直达 `/share` 并联动 `catalog.touched.page` `/v1/extract` 与端侧回退，几秒完成打分入库。
2. **端侧零跨域元数据桥接（`NativeBridge.kt`, `NativeBridgeUrlGuard.kt`）**：仅向当前受信任节点同源页面注入 `window.TouchedNative`。当边缘解析遇到人机验证拦截时，`fetchPageHtml` 直接由手机端侧请求并严格校验公网 IP/DNS（拦截回环、RFC1918 私网、链路本地、CGNAT、ULA 与 IPv4 映射私网地址），最多跟随 `5` 次重定向、体积限制 `256 KB`，仅提取 `<title>`、`<meta>`、`<link rel="canonical">` 与 JSON-LD。
3. **原生自建节点切换（`ServerSwitcherDialog.kt`）**：默认连接 `https://touched.page`，在右上角账号菜单或断网回退页可一键切换至任意自建 [`touched-node`](https://github.com/touched-page/touched-node) 的 `https://` 域名。

## 客户端架构

```mermaid
flowchart LR
  Apps["起点 / 豆瓣 / Bilibili / 微信读书 / Steam"] -- "系统分享 ACTION_SEND" --> Extract["ShareUrlExtractor.kt"]
  Extract --> WebView["MainActivity WebView (/share)"]
  WebView -- "URL 解析（84 来源）与免密钥搜索" --> Edge["catalog.touched.page (AGPL-3.0 catalog-edge)"]
  WebView <--> Bridge["window.TouchedNative (零跨域 + 公网 IP 守卫)"]
  Bridge -- "端侧直连抓取 (<=256KB)" --> TargetSite["原平台作品网页"]
  WebView --> Server["touched.page 主站或自建 touched-node"]
```

## `window.TouchedNative` 桥接契约

| 接口 / 属性 | 说明 |
| --- | --- |
| `isNativeShell` | Android 薄壳内恒为 `true` |
| `platform` | `"android"` |
| `fetchPageMetadata(url)` | 端侧作品元数据抓取辅助方法 |
| `fetchPageHtml(reqId, url)` | 端侧直连抓取网页头部与 JSON-LD（零服务端代理外发、内置 SSRF 防护） |
| `setStatusBarTheme(theme)` | 随明暗主题切换同步系统状态栏文字与图标对比度 |
| `openServerSwitcher()` | 唤起原生节点地址切换弹窗 |

## 切换到自建 `touched-node`

1. 在应用右上角头像下拉菜单中点击 **切换节点**（或于加载失败提示页点击「切换节点」）。
2. 输入你的自建 `touched-node` `https://` 域名（如 `https://library.example.com`）。
3. Release 构建强制 HTTPS；Debug 构建额外允许 `localhost`、`127.0.0.1` 与 `10.0.2.2` 本地调试。

## 本地构建（JDK 17 · SDK 35 · Gradle 8.10.2）

```bash
gradle testDebugUnitTest assembleDebug --no-daemon
# 输出路径：app/build/outputs/apk/debug/app-debug.apk
```

## 开源生态矩阵

| 仓库 | 协议 | 定位 | 文档与在线工具 |
| --- | --- | --- | --- |
| [`touched-page/touched-node`](https://github.com/touched-page/touched-node) | `AGPL-3.0` | 单人自建个人媒体库与博客（评价 + 随笔），内置嵌入式 PGlite / PostgreSQL、`/t/:id` 主题页与 `/mcp`，可选对接独立 [`catalog-edge`](https://github.com/touched-page/catalog-edge) | [自建部署](https://touched-page.github.io/zh/guide/self-hosting) · [系统架构](https://touched-page.github.io/zh/guide/architecture) |
| [`touched-page/catalog-edge`](https://github.com/touched-page/catalog-edge) | `AGPL-3.0` | 独立 Cloudflare Worker 目录边缘服务：覆盖 84 个认证来源的防 SSRF 链接解析（`/v1/extract`）、免密钥与中日韩书库联邦搜索及可选 HMAC `catalogSig` 签名（零运行时依赖） | [一键部署](https://deploy.workers.cloudflare.com/?url=https://github.com/touched-page/catalog-edge) · [系统架构](https://touched-page.github.io/zh/guide/architecture) |
| [`touched-page/extension`](https://github.com/touched-page/extension) | `AGPL-3.0` | 可选 Chrome / Edge（MV3）采集伴侣，用于 Cloudflare/WAF/需登录站点与浏览时一键收录（`84` 个认证来源 + `v1.2.0` 12 站点 14 条声明式规则） | [扩展指南](https://touched-page.github.io/zh/guide/extension) · [规则校验器](https://touched-page.github.io/zh/guide/extension#%E5%9C%A8%E7%BA%BF%E8%A7%84%E5%88%99%E5%8C%85%E6%A0%A1%E9%AA%8C%E4%B8%8E-url-%E6%B5%8B%E8%AF%95%E5%99%A8) |
| [`touched-page/touched-android`](https://github.com/touched-page/touched-android) | `AGPL-3.0` | 轻量级 Android 薄壳客户端（桌面短名 `touched`），配合 Mobile PWA `/share` 与 [`catalog-edge`](https://github.com/touched-page/catalog-edge)，支持系统分享直收、端侧零跨域桥接与原生软切页 | [Android 客户端](https://touched-page.github.io/zh/guide/android) · [下载 APK](https://github.com/touched-page/touched-android/releases/download/v0.1.0-preview.1/touched-android-v0.1.0-preview.1.apk) |
| [`touched-page/touched-frontend`](https://github.com/touched-page/touched-frontend) | `Apache-2.0` | 零数据库 Vercel 独立前端模板（`我 · 随笔 · 库`）与 `<touched-work-card>` 独立嵌入卡片 | [前端与卡片](https://touched-page.github.io/zh/guide/frontend) |
| [`touched-page/extension-store`](https://github.com/touched-page/extension-store) | `Apache-2.0` | 社区声明式站点规则商店注册表（`registry.json` + 自动 ReDoS/徽标/Schema 校验） | [提交规则 PR](https://touched-page.github.io/zh/guide/extension#%E6%8F%90%E4%BA%A4%E4%BD%A0%E7%9A%84%E7%AB%99%E7%82%B9%E8%A7%84%E5%88%99) |
| [`touched-page/mcp`](https://github.com/touched-page/mcp) | `Apache-2.0` | 官方 Model Context Protocol (MCP) 服务端（远程 Streamable HTTP `/mcp` + 本地 `stdio` CLI，12 个安全工具） | [MCP 指南](https://touched-page.github.io/zh/guide/mcp) |
| [`touched-page/touched-page.github.io`](https://github.com/touched-page/touched-page.github.io) | `Apache-2.0` | 官方网站、产品理念、系统架构、`touched.json v1` 演练场与规则/徽标校验器 | [中文文档](https://touched-page.github.io/zh/) · [协议演练场](https://touched-page.github.io/zh/guide/protocol#%E5%9C%A8%E7%BA%BF%E5%8D%8F%E8%AE%AE%E6%A0%A1%E9%AA%8C%E4%B8%8E%E9%A2%84%E8%A7%88%E6%BC%94%E7%BB%83%E5%9C%BA) |
| [`touched-page/.github`](https://github.com/touched-page/.github) | `Apache-2.0` | 开源组织主页、全生态 9 仓导航与社区协作约定 | [English](https://github.com/touched-page) · [简体中文](https://github.com/touched-page/.github/blob/main/profile/README.zh-CN.md) |

## 参与共建与协议

欢迎阅读 [CONTRIBUTING.md](./CONTRIBUTING.md) 为更多国内/海外 App 补充分享链接清洗规则。本项目采用 [GNU Affero General Public License v3.0（AGPL-3.0-only）](./LICENSE) 开源，并附带 [NOTICE](./NOTICE) 中的第 7(b) 条合理署名保留条款。
