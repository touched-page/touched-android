package page.touched.shell

import org.json.JSONObject
import java.net.URI
import java.net.URISyntaxException
import java.net.URLDecoder
import java.net.URLEncoder
import java.nio.charset.StandardCharsets
import java.util.logging.Logger

object OAuthNavigationHelper {

    private const val MAX_URL_LENGTH = 2048
    private const val OAUTH_PATH_PREFIX = "/api/auth/oauth/"
    private const val ANDROID_EXCHANGE_PATH = "/api/auth/oauth/android-exchange"
    private val TICKET_REGEX = Regex("""^[A-Za-z0-9_-]{1,512}$""")
    private val PROVIDER_REGEX = Regex("""^[A-Za-z0-9_-]{1,32}$""")
    private val logger = Logger.getLogger("OAuthNavigationHelper")

    fun isOAuthHost(rawHost: String?): Boolean {
        val host = rawHost?.trim()?.lowercase()?.trimEnd('.').orEmpty()
        if (host.isEmpty()) return false
        return host == "github.com" ||
            host.endsWith(".github.com") ||
            host == "connect.linux.do" ||
            host == "linux.do" ||
            host.endsWith(".linux.do")
    }

    fun validateOAuthCustomTabUrl(
        rawUrl: String?,
        serverBaseUrl: String,
        allowHttpDebug: Boolean = false,
    ): String? {
        val trimmed = rawUrl?.trim().orEmpty()
        if (trimmed.isEmpty() || trimmed.length > MAX_URL_LENGTH) return null
        if (trimmed.any { it.isWhitespace() || it.code < 0x20 }) return null

        val uri = try {
            URI(trimmed)
        } catch (e: URISyntaxException) {
            logger.fine("Blocked malformed OAuth Custom Tab URL: ${e.message}")
            return null
        }

        val scheme = uri.scheme?.lowercase() ?: return null
        if (scheme != "https" && !(allowHttpDebug && scheme == "http")) return null
        if (uri.rawUserInfo != null || uri.rawAuthority?.contains('@') == true) return null

        val targetOrigin = ServerPrefs.extractOrigin(trimmed) ?: return null
        val serverOrigin = ServerPrefs.extractOrigin(serverBaseUrl) ?: return null
        if (!targetOrigin.equals(serverOrigin, ignoreCase = true)) return null

        val rawPath = uri.rawPath ?: return null
        val decodedPath = uri.path ?: return null
        if (!isStartableOAuthPath(rawPath) || !isStartableOAuthPath(decodedPath)) return null

        return uri.toASCIIString()
    }

    fun resolveMainFrameOAuthCustomTabUrl(
        rawUrl: String?,
        serverBaseUrl: String,
        allowHttpDebug: Boolean = false,
    ): String? {
        val validated = validateOAuthCustomTabUrl(rawUrl, serverBaseUrl, allowHttpDebug) ?: return null
        val uri = try {
            URI(validated)
        } catch (e: URISyntaxException) {
            logger.fine("Failed to parse validated OAuth URL: ${e.message}")
            return null
        }

        val rawQuery = uri.rawQuery.orEmpty()
        if (hasNonBlankQueryParam(rawQuery, "app")) {
            return validated
        }

        val cleanQuery = rawQuery.trimEnd('&')
        val nextQuery = if (cleanQuery.isEmpty()) "app=android" else "$cleanQuery&app=android"
        val origin = ServerPrefs.extractOrigin(validated) ?: return null
        val rawPath = uri.rawPath.orEmpty()
        val fragmentPart = uri.rawFragment?.let { "#$it" }.orEmpty()
        return "$origin$rawPath?$nextQuery$fragmentPart"
    }

    fun resolveOAuthCallbackTargetUrl(
        serverBaseUrl: String,
        callbackUriString: String?,
    ): String? {
        val trimmed = callbackUriString?.trim().orEmpty()
        if (trimmed.isEmpty() || trimmed.length > MAX_URL_LENGTH) return null

        val uri = try {
            URI(trimmed)
        } catch (e: URISyntaxException) {
            logger.fine("Ignored malformed OAuth callback URI: ${e.message}")
            return null
        }

        if (!uri.scheme.equals("touched", ignoreCase = true)) return null
        if (!uri.host.equals("oauth-callback", ignoreCase = true)) return null

        val origin = ServerPrefs.extractOrigin(serverBaseUrl) ?: ServerPrefs.DEFAULT_SERVER_URL
        val params = parseQueryParams(uri.rawQuery)

        val ticket = params["ticket"]?.trim().orEmpty()
        if (TICKET_REGEX.matches(ticket)) {
            return "$origin$ANDROID_EXCHANGE_PATH?ticket=${encodeParam(ticket)}"
        }

        val error = params["error"]?.trim().orEmpty()
        if (error.isNotEmpty()) {
            val safeError = error.take(128)
            val provider = params["provider"]?.trim()?.takeIf { PROVIDER_REGEX.matches(it) }
            val providerSuffix = if (provider != null) "&provider=${encodeParam(provider)}" else ""
            return "$origin/login?error=${encodeParam(safeError)}$providerSuffix"
        }

        return "$origin/login?error=oauth_failed"
    }

    fun buildGoogleSignInSuccessJson(idToken: String): String {
        return JSONObject().apply {
            put("ok", true)
            put("idToken", idToken)
        }.toString()
    }

    fun buildGoogleSignInErrorJson(
        cancelled: Boolean,
        fallback: Boolean,
        reason: String,
    ): String {
        return JSONObject().apply {
            put("ok", false)
            put("cancelled", cancelled)
            put("fallback", fallback)
            put("reason", reason)
        }.toString()
    }

    private fun isStartableOAuthPath(path: String): Boolean {
        if (!path.startsWith(OAUTH_PATH_PREFIX)) return false
        if (path.split('/').any { it == "." || it == ".." }) return false
        if (path == ANDROID_EXCHANGE_PATH || path.startsWith("$ANDROID_EXCHANGE_PATH/")) return false
        if (path == "/api/auth/oauth/callback" || path.endsWith("/callback")) return false
        return true
    }

    private fun hasNonBlankQueryParam(rawQuery: String, key: String): Boolean {
        if (rawQuery.isEmpty()) return false
        for (pair in rawQuery.split('&')) {
            if (pair.isEmpty()) continue
            val eqIdx = pair.indexOf('=')
            val rawKey = if (eqIdx >= 0) pair.substring(0, eqIdx) else pair
            val rawVal = if (eqIdx >= 0) pair.substring(eqIdx + 1) else ""
            if (decodeParam(rawKey) == key && decodeParam(rawVal).trim().isNotEmpty()) {
                return true
            }
        }
        return false
    }

    private fun parseQueryParams(rawQuery: String?): Map<String, String> {
        if (rawQuery.isNullOrBlank()) return emptyMap()
        val result = LinkedHashMap<String, String>()
        for (pair in rawQuery.split('&')) {
            if (pair.isEmpty()) continue
            val eqIdx = pair.indexOf('=')
            val rawKey = if (eqIdx >= 0) pair.substring(0, eqIdx) else pair
            val rawVal = if (eqIdx >= 0) pair.substring(eqIdx + 1) else ""
            val key = decodeParam(rawKey)
            if (key.isNotEmpty() && key !in result) {
                result[key] = decodeParam(rawVal)
            }
        }
        return result
    }

    private fun decodeParam(raw: String): String {
        return try {
            URLDecoder.decode(raw, StandardCharsets.UTF_8.name())
        } catch (e: IllegalArgumentException) {
            logger.fine("Failed to decode query parameter: ${e.message}")
            ""
        }
    }

    private fun encodeParam(value: String): String {
        return URLEncoder.encode(value, StandardCharsets.UTF_8.name()).replace("+", "%20")
    }
}
