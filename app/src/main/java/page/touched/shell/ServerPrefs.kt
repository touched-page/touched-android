package page.touched.shell

import android.content.Context
import java.net.URI
import java.net.URISyntaxException
import java.util.logging.Logger

class ServerPrefs(context: Context) {

    private val prefs = context.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)

    fun getServerBaseUrl(): String {
        val stored = prefs.getString(KEY_SERVER_URL, null)
        return normalizeServerUrl(stored, allowCleartextLocal = BuildConfig.DEBUG)
            ?: DEFAULT_SERVER_URL
    }

    fun setServerBaseUrl(rawUrl: String): String? {
        val normalized = normalizeServerUrl(rawUrl, allowCleartextLocal = BuildConfig.DEBUG)
            ?: return null
        prefs.edit().putString(KEY_SERVER_URL, normalized).apply()
        return normalized
    }

    fun resetToDefault(): String {
        prefs.edit().remove(KEY_SERVER_URL).apply()
        return DEFAULT_SERVER_URL
    }

    fun getServerOrigin(): String {
        return extractOrigin(getServerBaseUrl()) ?: DEFAULT_SERVER_URL
    }

    companion object {
        const val DEFAULT_SERVER_URL = "https://touched.page"
        private const val PREFS_NAME = "touched_shell_prefs"
        private const val KEY_SERVER_URL = "server_base_url"
        private const val MAX_SERVER_URL_LENGTH = 512
        private val LOCAL_CLEARTEXT_HOSTS = setOf("localhost", "127.0.0.1", "10.0.2.2")
        private val logger = Logger.getLogger("ServerPrefs")

        fun normalizeServerUrl(
            raw: String?,
            allowCleartextLocal: Boolean = false,
        ): String? {
            val trimmed = raw?.trim().orEmpty()
            if (trimmed.isEmpty() || trimmed.length > MAX_SERVER_URL_LENGTH) return null
            if (trimmed.any { it.isWhitespace() || it.code < 0x20 }) return null
            if (!trimmed.contains("://")) return null

            val uri = try {
                URI(trimmed)
            } catch (e: URISyntaxException) {
                logger.fine("Invalid server URL syntax: ${e.message}")
                return null
            }

            val scheme = uri.scheme?.lowercase() ?: return null
            if (uri.rawUserInfo != null || uri.rawAuthority?.contains('@') == true) return null
            if (uri.rawAuthority?.endsWith(':') == true) return null
            if (uri.rawQuery != null || uri.rawFragment != null) return null

            val host = uri.host?.lowercase()?.takeIf { it.isNotBlank() } ?: return null
            when (scheme) {
                "https" -> Unit
                "http" -> {
                    if (!allowCleartextLocal || host !in LOCAL_CLEARTEXT_HOSTS) return null
                }
                else -> return null
            }

            val port = uri.port
            if (port != -1 && port !in 1..65535) return null
            val effectivePort = when {
                scheme == "https" && port == 443 -> -1
                scheme == "http" && port == 80 -> -1
                else -> port
            }
            val portPart = if (effectivePort == -1) "" else ":$effectivePort"

            val rawPath = (uri.rawPath ?: "").trimEnd('/')
            if (rawPath.split('/').any { it == "." || it == ".." }) return null

            return "$scheme://$host$portPart$rawPath"
        }

        fun extractOrigin(url: String?): String? {
            val trimmed = url?.trim().orEmpty()
            if (trimmed.isEmpty()) return null
            val uri = try {
                URI(trimmed)
            } catch (e: URISyntaxException) {
                logger.fine("Cannot extract origin from invalid URI: ${e.message}")
                return null
            }
            val scheme = uri.scheme?.lowercase() ?: return null
            if (scheme != "https" && scheme != "http") return null
            if (uri.rawUserInfo != null || uri.rawAuthority?.contains('@') == true) return null
            val host = uri.host?.lowercase()?.takeIf { it.isNotBlank() } ?: return null
            val port = uri.port
            if (port != -1 && port !in 1..65535) return null
            val effectivePort = when {
                scheme == "https" && port == 443 -> -1
                scheme == "http" && port == 80 -> -1
                else -> port
            }
            val portPart = if (effectivePort == -1) "" else ":$effectivePort"
            return "$scheme://$host$portPart"
        }
    }
}
