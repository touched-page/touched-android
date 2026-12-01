package page.touched.shell

import java.net.URI
import java.net.URISyntaxException
import java.net.URLEncoder
import java.nio.charset.StandardCharsets
import java.util.logging.Logger

object ShareUrlExtractor {

    private const val MAX_URL_LENGTH = 2048
    private const val MAX_TITLE_LENGTH = 200
    private const val MAX_TEXT_PARAM_LENGTH = 1000

    private val logger = Logger.getLogger("ShareUrlExtractor")

    private val urlFindRegex = Regex(
        """https?://[^\s<>"'`\u3000，。！？；：、》」』】〉）…《「『【〈（]+""",
        RegexOption.IGNORE_CASE,
    )

    private val trailingPunctRegex = Regex(
        """[.,;:!?'"，。！？；：、》」』】〉）\]}>…]+$""",
    )

    private val guillemetTitleRegex = Regex("""《([^《》\r\n]{1,120})》""")
    private val whitespaceCollapseRegex = Regex("""\s+""")
    private val edgeNoiseRegex = Regex(
        """^[\s\-–—|·:：,，/()（）\[\]【】。；！？'"]+|[\s\-–—|·:：,，/()（）\[\]【】。；！？'"]+$""",
    )

    data class ExtractedShare(
        val url: String?,
        val fallbackTitle: String,
    )

    fun extract(subject: String?, text: String?): ExtractedShare {
        val rawSubject = subject?.trim().orEmpty()
        val rawText = text?.trim().orEmpty()

        val url = extractFirstHttpUrl(rawText) ?: extractFirstHttpUrl(rawSubject)

        val guillemetTitle = extractGuillemetTitle(rawSubject, url)
            ?: extractGuillemetTitle(rawText, url)

        val fallbackTitle = when {
            !guillemetTitle.isNullOrBlank() -> guillemetTitle
            else -> {
                val fromSubject = cleanTitleCandidate(rawSubject, url)
                if (fromSubject.isNotBlank()) fromSubject else cleanTitleCandidate(rawText, url)
            }
        }

        return ExtractedShare(
            url = url,
            fallbackTitle = fallbackTitle.take(MAX_TITLE_LENGTH),
        )
    }

    fun buildShareRouteUrl(
        serverBaseUrl: String,
        subject: String?,
        text: String?,
    ): String {
        val base = serverBaseUrl.trim().trimEnd('/')
        val extracted = extract(subject, text)
        val params = mutableListOf<Pair<String, String>>()

        if (!extracted.url.isNullOrBlank()) {
            params += "url" to extracted.url
        }
        if (extracted.fallbackTitle.isNotBlank()) {
            params += "title" to extracted.fallbackTitle
        }
        val cleanText = text?.trim()?.take(MAX_TEXT_PARAM_LENGTH).orEmpty()
        if (cleanText.isNotBlank()) {
            params += "text" to cleanText
        }

        if (params.isEmpty()) return "$base/share"
        val query = params.joinToString("&") { (key, value) ->
            "${encodeParam(key)}=${encodeParam(value)}"
        }
        return "$base/share?$query"
    }

    internal fun extractFirstHttpUrl(raw: String?): String? {
        if (raw.isNullOrBlank()) return null
        for (match in urlFindRegex.findAll(raw)) {
            val cleaned = trimTrailingPunctuation(match.value)
            if (cleaned.isEmpty() || cleaned.length > MAX_URL_LENGTH) continue
            val uri = try {
                URI(cleaned)
            } catch (e: URISyntaxException) {
                logger.fine("Ignored invalid shared URL candidate: ${e.message}")
                continue
            }
            val scheme = uri.scheme?.lowercase() ?: continue
            if (scheme != "http" && scheme != "https") continue
            if (uri.rawUserInfo != null || uri.rawAuthority?.contains('@') == true) continue
            if (uri.host.isNullOrBlank()) continue
            if (uri.port != -1 && uri.port !in 1..65535) continue
            return cleaned
        }
        return null
    }

    private fun trimTrailingPunctuation(raw: String): String {
        var candidate = raw.trim()
        while (candidate.isNotEmpty()) {
            val last = candidate.last()
            if (last == ')' || last == ']') {
                val open = if (last == ')') '(' else '['
                val openCount = candidate.count { it == open }
                val closeCount = candidate.count { it == last }
                if (closeCount > openCount) {
                    candidate = candidate.dropLast(1)
                    continue
                }
                break
            }
            if (trailingPunctRegex.containsMatchIn(last.toString())) {
                candidate = candidate.dropLast(1)
                continue
            }
            break
        }
        return candidate
    }

    private fun extractGuillemetTitle(raw: String, extractedUrl: String?): String? {
        if (raw.isBlank()) return null
        val withoutUrl = stripUrls(raw, extractedUrl)
        val match = guillemetTitleRegex.find(withoutUrl) ?: return null
        val inner = match.groupValues[1]
            .replace(whitespaceCollapseRegex, " ")
            .trim()
        return inner.takeIf { it.isNotBlank() }?.take(MAX_TITLE_LENGTH)
    }

    private fun cleanTitleCandidate(raw: String, extractedUrl: String?): String {
        if (raw.isBlank()) return ""
        val withoutUrl = stripUrls(raw, extractedUrl)
        return withoutUrl
            .replace(whitespaceCollapseRegex, " ")
            .replace(edgeNoiseRegex, "")
            .trim()
            .take(MAX_TITLE_LENGTH)
    }

    private fun stripUrls(raw: String, extractedUrl: String?): String {
        var text = raw
        if (!extractedUrl.isNullOrBlank()) {
            text = text.replace(extractedUrl, " ")
        }
        return text.replace(urlFindRegex, " ")
    }

    private fun encodeParam(value: String): String {
        return URLEncoder.encode(value, StandardCharsets.UTF_8.name()).replace("+", "%20")
    }
}
