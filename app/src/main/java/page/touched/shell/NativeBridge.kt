package page.touched.shell

import android.util.Log
import android.webkit.JavascriptInterface
import android.webkit.WebView
import okhttp3.Dns
import okhttp3.MediaType.Companion.toMediaTypeOrNull
import okhttp3.OkHttpClient
import okhttp3.Request
import org.json.JSONObject
import java.io.ByteArrayOutputStream
import java.io.IOException
import java.io.InputStream
import java.lang.ref.WeakReference
import java.net.InetAddress
import java.net.URI
import java.net.URISyntaxException
import java.net.UnknownHostException
import java.nio.charset.Charset
import java.nio.charset.StandardCharsets
import java.nio.charset.UnsupportedCharsetException
import java.util.concurrent.Executors
import java.util.concurrent.TimeUnit
import java.util.concurrent.atomic.AtomicBoolean
import java.util.concurrent.atomic.AtomicInteger

class NativeBridge(
    webView: WebView,
    private val serverPrefs: ServerPrefs,
    private val onThemeChanged: (String) -> Unit,
    private val onOpenServerSwitcher: () -> Unit,
    private val onSignInWithGoogle: (String) -> Unit,
    private val onOpenOAuthCustomTab: (String) -> Unit,
) {

    private val webViewRef = WeakReference(webView)
    private val isShutdown = AtomicBoolean(false)
    private val threadSeq = AtomicInteger(1)

    private val executor = Executors.newFixedThreadPool(2) { runnable ->
        Thread(runnable, "touched-bridge-${threadSeq.getAndIncrement()}").apply {
            isDaemon = true
        }
    }

    private val publicDns = object : Dns {
        override fun lookup(hostname: String): List<InetAddress> {
            val resolved = Dns.SYSTEM.lookup(hostname)
            if (resolved.isEmpty() || resolved.any { !NativeBridgeUrlGuard.isPublicIpAddress(it) }) {
                throw UnknownHostException("Blocked non-public address for host: $hostname")
            }
            return resolved
        }
    }

    private val httpClient: OkHttpClient = OkHttpClient.Builder()
        .connectTimeout(8, TimeUnit.SECONDS)
        .readTimeout(8, TimeUnit.SECONDS)
        .writeTimeout(8, TimeUnit.SECONDS)
        .callTimeout(8, TimeUnit.SECONDS)
        .followRedirects(false)
        .followSslRedirects(false)
        .dns(publicDns)
        .build()

    fun isTrustedOrigin(currentUrl: String?): Boolean {
        val currentOrigin = ServerPrefs.extractOrigin(currentUrl) ?: return false
        val configuredOrigin = ServerPrefs.extractOrigin(serverPrefs.getServerBaseUrl()) ?: return false
        return currentOrigin.equals(configuredOrigin, ignoreCase = true)
    }

    @JavascriptInterface
    fun fetchPageHtml(reqId: String?, rawUrl: String?) {
        val safeReqId = reqId?.trim().orEmpty()
        if (!REQ_ID_REGEX.matches(safeReqId)) {
            Log.w(TAG, "Rejected invalid bridge request id")
            return
        }
        if (isShutdown.get()) return

        val view = webViewRef.get() ?: return
        view.post {
            if (isShutdown.get()) return@post
            if (!isTrustedOrigin(view.url)) {
                Log.w(TAG, "Blocked fetchPageHtml from untrusted origin")
                dispatchResult(safeReqId, errorPayload("untrusted_origin"))
                return@post
            }

            val validated = NativeBridgeUrlGuard.validatePublicHttpsUrl(rawUrl)
            if (validated == null) {
                Log.w(TAG, "Blocked fetchPageHtml for invalid or non-public URL")
                dispatchResult(safeReqId, errorPayload("blocked_url"))
                return@post
            }

            try {
                executor.execute {
                    val payload = executeBoundedFetch(validated.normalizedUrl)
                    dispatchResult(safeReqId, payload)
                }
            } catch (e: RuntimeException) {
                Log.w(TAG, "Failed to enqueue metadata fetch", e)
                dispatchResult(safeReqId, errorPayload("executor_unavailable"))
            }
        }
    }

    @JavascriptInterface
    fun setStatusBarTheme(theme: String?) {
        val normalized = when (theme?.trim()?.lowercase()) {
            "dark" -> "dark"
            "light" -> "light"
            else -> return
        }
        if (isShutdown.get()) return
        val view = webViewRef.get() ?: return
        view.post {
            if (isShutdown.get()) return@post
            if (!isTrustedOrigin(view.url)) {
                Log.w(TAG, "Blocked setStatusBarTheme from untrusted origin")
                return@post
            }
            onThemeChanged(normalized)
        }
    }

    @JavascriptInterface
    fun openServerSwitcher() {
        if (isShutdown.get()) return
        val view = webViewRef.get() ?: return
        view.post {
            if (isShutdown.get()) return@post
            if (!isTrustedOrigin(view.url)) {
                Log.w(TAG, "Blocked openServerSwitcher from untrusted origin")
                return@post
            }
            onOpenServerSwitcher()
        }
    }

    @JavascriptInterface
    fun signInWithGoogle(webClientId: String?) {
        if (isShutdown.get()) return
        val view = webViewRef.get() ?: return
        view.post {
            if (isShutdown.get()) return@post
            if (!isTrustedOrigin(view.url)) {
                Log.w(TAG, "Blocked signInWithGoogle from untrusted origin")
                return@post
            }
            val cleanClientId = webClientId?.trim().orEmpty()
            if (cleanClientId.isEmpty() || cleanClientId.length > 512) {
                Log.w(TAG, "Rejected invalid Google webClientId")
                dispatchGoogleSignInResult(
                    OAuthNavigationHelper.buildGoogleSignInErrorJson(
                        cancelled = false,
                        fallback = true,
                        reason = "invalid_client_id",
                    ),
                )
                return@post
            }
            onSignInWithGoogle(cleanClientId)
        }
    }

    @JavascriptInterface
    fun openOAuthCustomTab(rawUrl: String?) {
        if (isShutdown.get()) return
        val view = webViewRef.get() ?: return
        view.post {
            if (isShutdown.get()) return@post
            if (!isTrustedOrigin(view.url)) {
                Log.w(TAG, "Blocked openOAuthCustomTab from untrusted origin")
                return@post
            }
            val validated = OAuthNavigationHelper.validateOAuthCustomTabUrl(
                rawUrl = rawUrl,
                serverBaseUrl = serverPrefs.getServerBaseUrl(),
                allowHttpDebug = BuildConfig.DEBUG,
            )
            if (validated == null) {
                Log.w(TAG, "Blocked invalid openOAuthCustomTab URL")
                return@post
            }
            onOpenOAuthCustomTab(validated)
        }
    }

    fun dispatchGoogleSignInResult(jsonPayload: String) {
        if (isShutdown.get()) return
        val view = webViewRef.get() ?: return
        val script =
            "window.__touchedAndroidGoogleResult && window.__touchedAndroidGoogleResult(${JSONObject.quote(jsonPayload)});"
        view.post {
            if (!isShutdown.get() && isTrustedOrigin(view.url)) {
                view.evaluateJavascript(script, null)
            }
        }
    }

    fun shutdown() {
        if (isShutdown.compareAndSet(false, true)) {
            executor.shutdownNow()
        }
    }

    private fun executeBoundedFetch(initialUrl: String): String {
        var currentUrl = initialUrl
        var hops = 0

        while (true) {
            if (isShutdown.get()) return errorPayload("cancelled")
            val validated = NativeBridgeUrlGuard.validatePublicHttpsUrl(currentUrl)
                ?: return errorPayload("blocked_url")

            val request = Request.Builder()
                .url(validated.normalizedUrl)
                .get()
                .header("User-Agent", FETCH_USER_AGENT)
                .header("Accept", "text/html,application/xhtml+xml;q=0.9,*/*;q=0.5")
                .header("Accept-Language", "zh-CN,zh;q=0.9,en;q=0.8,ja;q=0.7,ko;q=0.6")
                .build()

            try {
                httpClient.newCall(request).execute().use { response ->
                    val code = response.code
                    if (code in 300..399) {
                        val location = response.header("Location")?.trim().orEmpty()
                        if (location.isEmpty()) return errorPayload("invalid_redirect")
                        if (hops >= MAX_REDIRECTS) return errorPayload("too_many_redirects")
                        currentUrl = resolveRedirectUrl(validated.normalizedUrl, location)
                            ?: return errorPayload("invalid_redirect")
                        hops += 1
                        return@use
                    }

                    if (!response.isSuccessful) {
                        return errorPayload("http_$code")
                    }

                    val body = response.body ?: return errorPayload("empty_body")
                    val mediaType = body.contentType()
                        ?: response.header("Content-Type")?.toMediaTypeOrNull()

                    val isHtml = mediaType != null && (
                        (mediaType.type.equals("text", ignoreCase = true) &&
                            mediaType.subtype.equals("html", ignoreCase = true)) ||
                            (mediaType.type.equals("application", ignoreCase = true) &&
                                mediaType.subtype.equals("xhtml+xml", ignoreCase = true))
                        )
                    if (!isHtml) {
                        return errorPayload("unsupported_content_type")
                    }

                    val bytes = readBoundedBytes(body.byteStream(), MAX_RESPONSE_BYTES)
                    val charset = resolveCharset(mediaType.charset(), bytes)
                    val html = String(bytes, charset)
                    val metadata = NativeBridgeUrlGuard.extractSanitizedHead(
                        rawHtml = html,
                        finalUrl = validated.normalizedUrl,
                    )

                    return JSONObject().apply {
                        put("ok", true)
                        put("finalUrl", metadata.finalUrl)
                        put("title", metadata.title)
                        put("htmlHead", metadata.htmlHead)
                        if (!metadata.coverUrl.isNullOrBlank()) put("coverUrl", metadata.coverUrl)
                        if (!metadata.creator.isNullOrBlank()) put("creator", metadata.creator)
                    }.toString()
                }
            } catch (e: IOException) {
                Log.w(TAG, "Bridge metadata fetch IO failure", e)
                return errorPayload("network_error")
            } catch (e: RuntimeException) {
                Log.w(TAG, "Bridge metadata fetch runtime failure", e)
                return errorPayload("fetch_error")
            }
        }
    }

    private fun resolveRedirectUrl(baseUrl: String, location: String): String? {
        return try {
            URI(baseUrl).resolve(location).toASCIIString()
        } catch (e: IllegalArgumentException) {
            Log.w(TAG, "Invalid redirect location", e)
            null
        } catch (e: URISyntaxException) {
            Log.w(TAG, "Malformed redirect URI", e)
            null
        }
    }

    private fun readBoundedBytes(stream: InputStream, maxBytes: Int): ByteArray {
        val out = ByteArrayOutputStream(minOf(maxBytes, 16384))
        val buffer = ByteArray(8192)
        var total = 0
        while (total < maxBytes) {
            val toRead = minOf(buffer.size, maxBytes - total)
            val read = stream.read(buffer, 0, toRead)
            if (read <= 0) break
            out.write(buffer, 0, read)
            total += read
        }
        return out.toByteArray()
    }

    private fun resolveCharset(headerCharset: Charset?, bytes: ByteArray): Charset {
        if (headerCharset != null) return headerCharset
        val headAscii = String(bytes, 0, minOf(bytes.size, 2048), StandardCharsets.ISO_8859_1)
        val match = META_CHARSET_REGEX.find(headAscii)
        val candidate = match?.groupValues?.getOrNull(1)?.trim()
        if (!candidate.isNullOrEmpty()) {
            try {
                return Charset.forName(candidate)
            } catch (e: UnsupportedCharsetException) {
                Log.w(TAG, "Unsupported HTML charset '$candidate', falling back to UTF-8", e)
            } catch (e: IllegalArgumentException) {
                Log.w(TAG, "Illegal HTML charset '$candidate', falling back to UTF-8", e)
            }
        }
        return StandardCharsets.UTF_8
    }

    private fun dispatchResult(reqId: String, payload: String) {
        if (isShutdown.get()) return
        val view = webViewRef.get() ?: return
        val script = "window.__tpNativeResolveMetadata && window.__tpNativeResolveMetadata(${JSONObject.quote(reqId)}, ${JSONObject.quote(payload)});"
        view.post {
            if (!isShutdown.get()) {
                view.evaluateJavascript(script, null)
            }
        }
    }

    private fun errorPayload(code: String): String {
        return JSONObject().apply {
            put("ok", false)
            put("error", code)
        }.toString()
    }

    companion object {
        private const val TAG = "NativeBridge"
        private const val MAX_REDIRECTS = 5
        private const val MAX_RESPONSE_BYTES = 256 * 1024
        private val FETCH_USER_AGENT =
            "Mozilla/5.0 (Linux; Android 15) AppleWebKit/537.36 (KHTML, like Gecko) Chrome/131.0.0.0 Mobile Safari/537.36 TouchedShell/${BuildConfig.VERSION_NAME}"

        private val REQ_ID_REGEX = Regex("""^[A-Za-z0-9_-]{1,64}$""")
        private val META_CHARSET_REGEX = Regex(
            """<meta[^>]+charset\s*=\s*["']?([A-Za-z0-9._-]+)""",
            RegexOption.IGNORE_CASE,
        )

        val BRIDGE_BOOTSTRAP_JS = """
            (function() {
              if (window.TouchedNative && window.TouchedNative.isNativeShell) return;
              var pending = Object.create(null);
              var seq = 0;

              function resolvePayload(reqId, jsonPayload) {
                var parsed;
                var validString = false;
                if (typeof jsonPayload === 'string') {
                  try {
                    parsed = JSON.parse(jsonPayload);
                    validString = true;
                  } catch (err) {
                    parsed = { ok: false, error: 'invalid_json_payload' };
                  }
                } else {
                  parsed = jsonPayload || { ok: false, error: 'empty_payload' };
                }
                var resolvedJson = validString ? jsonPayload : JSON.stringify(parsed);

                var entry = pending[reqId];
                if (entry) {
                  delete pending[reqId];
                  clearTimeout(entry.timer);
                  try {
                    entry.resolve(resolvedJson);
                  } catch (err) {
                    if (typeof console !== 'undefined' && console.warn) {
                      console.warn('[TouchedNative] resolve error', err);
                    }
                  }
                }

                if (typeof window.__tpNativeOnResolveMetadata === 'function') {
                  try {
                    window.__tpNativeOnResolveMetadata(reqId, validString ? jsonPayload : parsed);
                  } catch (err) {
                    if (typeof console !== 'undefined' && console.warn) {
                      console.warn('[TouchedNative] hook error', err);
                    }
                  }
                }
              }

              window.__tpNativeResolveMetadata = resolvePayload;

              window.TouchedNative = {
                isNativeShell: true,
                platform: 'android',
                fetchPageMetadata: function(url) {
                  return new Promise(function(resolve) {
                    if (!window.__TouchedAndroid || typeof window.__TouchedAndroid.fetchPageHtml !== 'function') {
                      resolve(JSON.stringify({ ok: false, error: 'bridge_unavailable' }));
                      return;
                    }
                    seq += 1;
                    var reqId = 'tp_' + seq + '_' + Date.now();
                    var timer = setTimeout(function() {
                      if (pending[reqId]) {
                        delete pending[reqId];
                        resolve(JSON.stringify({ ok: false, error: 'timeout' }));
                      }
                    }, 12000);
                    pending[reqId] = { resolve: resolve, timer: timer };
                    try {
                      window.__TouchedAndroid.fetchPageHtml(reqId, String(url || ''));
                    } catch (err) {
                      delete pending[reqId];
                      clearTimeout(timer);
                      resolve(JSON.stringify({ ok: false, error: 'bridge_call_failed' }));
                    }
                  });
                },
                fetchPageHtml: function(reqId, url) {
                  if (window.__TouchedAndroid && typeof window.__TouchedAndroid.fetchPageHtml === 'function') {
                    window.__TouchedAndroid.fetchPageHtml(String(reqId || ''), String(url || ''));
                  }
                },
                setStatusBarTheme: function(theme) {
                  if (window.__TouchedAndroid && typeof window.__TouchedAndroid.setStatusBarTheme === 'function') {
                    window.__TouchedAndroid.setStatusBarTheme(String(theme || ''));
                  }
                },
                openServerSwitcher: function() {
                  if (window.__TouchedAndroid && typeof window.__TouchedAndroid.openServerSwitcher === 'function') {
                    window.__TouchedAndroid.openServerSwitcher();
                  }
                },
                signInWithGoogle: function(webClientId) {
                  if (window.__TouchedAndroid && typeof window.__TouchedAndroid.signInWithGoogle === 'function') {
                    window.__TouchedAndroid.signInWithGoogle(String(webClientId || ''));
                    return true;
                  }
                  return false;
                },
                openOAuthCustomTab: function(rawUrl) {
                  if (window.__TouchedAndroid && typeof window.__TouchedAndroid.openOAuthCustomTab === 'function') {
                    window.__TouchedAndroid.openOAuthCustomTab(String(rawUrl || ''));
                    return true;
                  }
                  return false;
                }
              };
            })();
        """.trimIndent()
    }
}
