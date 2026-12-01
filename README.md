# touched-android

`touched.page` 与自建 [`touched-node`](https://github.com/touched-page/touched-node) 的开源轻量级 Android WebView 薄壳客户端（MIT 协议）。提供系统级分享收录、客户端直连网页元数据抓取（零跨域代理）与多节点一键切换。

Thin Android WebView shell for `touched.page` and self-hosted `touched-node` instances, with Android system share capture, client-side metadata bridge, and server switcher.

---

## 直接下载预览版 APK / Direct APK Download

前往本仓库的 **[Releases](https://github.com/touched-page/touched-android/releases)** 页面可直接点击下载 `.apk` 安装包（无需登录 GitHub 或解压）。

---

## 架构说明 / Architecture

1. **WebView 薄壳（`MainActivity.kt`）**：仅申请 `android.permission.INTERNET`，Release 构建禁用明文 HTTP，持久化 Cookie 登录会话；OAuth 登录保留在 WebView 内完成，外部作品链接通过 Chrome Custom Tabs 打开；支持亮/暗状态栏同步与下拉刷新。
2. **零跨域元数据桥接（`NativeBridge.kt`, `NativeBridgeUrlGuard.kt`）**：仅向当前受信任节点同源页面注入 `window.TouchedNative`，严格拦截私网 / 回环 / 链路本地地址，最多跟随 5 次重定向，响应限制 256 KB 以内，仅提取 `<title>`、`<meta>`、`<link rel="canonical">` 与 JSON-LD。
3. **系统分享收录（`ShareUrlExtractor.kt`）**：注册 `ACTION_SEND` (`text/plain`)，从豆瓣、哔哩哔哩、起点、微信读书、Steam 等应用分享文本中清洗出作品链接与标题，跳转到当前节点的 `/share` 完成记录。
4. **节点切换（`ServerSwitcherDialog.kt`）**：默认连接 `https://touched.page`，支持通过 `window.TouchedNative.openServerSwitcher()` 或离线提示页切换到任意自建 `touched-node` 域名。

---

## 本地构建 / Building Locally

环境要求：JDK 17、Android SDK Platform 35（`compileSdk = 35`, `minSdk = 26`）、Gradle 8.10.2。

```bash
gradle testDebugUnitTest assembleDebug --no-daemon
```

调试安装包输出路径：`app/build/outputs/apk/debug/app-debug.apk`。

## License

[MIT](./LICENSE) © touched.page
