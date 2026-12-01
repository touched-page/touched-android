package page.touched.shell

import java.net.Inet4Address
import java.net.Inet6Address
import java.net.InetAddress
import java.net.URI
import java.net.URISyntaxException
import java.net.UnknownHostException
import java.nio.charset.StandardCharsets
import java.util.logging.Logger

object NativeBridgeUrlGuard {

    private const val MAX_URL_LENGTH = 2048
    private const val MAX_RAW_HEAD_SLICE_CHARS = 131072
    private const val MAX_HEAD_OUTPUT_BYTES = 96 * 1024

    private val logger = Logger.getLogger("NativeBridgeUrlGuard")

    private val blockedHosts = setOf(
        "localhost",
        "localhost.localdomain",
    )

    private val blockedSuffixes = listOf(
        ".localhost",
        ".local",
        ".internal",
        ".localdomain",
        ".home.arpa",
        ".arpa",
    )

    private val numericLabelRegex = Regex("""^(?:0[xX][0-9a-fA-F]+|[0-9]+)$""")
    private val decimalOctetRegex = Regex("""^(?:0|[1-9][0-9]{0,2})$""")

    private val headBlockRegex = Regex("""<head\b[^>]*>([\s\S]*?)</head>""", RegexOption.IGNORE_CASE)
    private val bodyStartRegex = Regex("""<body\b""", RegexOption.IGNORE_CASE)
    private val htmlCommentRegex = Regex("""<!--[\s\S]*?-->""")
    private val headTagRegex = Regex(
        """<title\b[^>]*>[\s\S]*?</title>|<meta\b[^>]*>|<link\b[^>]*>|<script\b([^>]*)>([\s\S]*?)</script>""",
        RegexOption.IGNORE_CASE,
    )
    private val attrRegex = Regex(
        """([a-zA-Z_:][-a-zA-Z0-9_:.]*)\s*=\s*(?:"([^"]*)"|'([^']*)'|([^\s"'=<>`]+))""",
    )
    private val whitespaceRegex = Regex("""\s+""")

    data class ValidatedUrl(
        val normalizedUrl: String,
        val host: String,
        val port: Int,
    )

    data class SanitizedHeadMetadata(
        val finalUrl: String,
        val title: String,
        val htmlHead: String,
        val coverUrl: String?,
        val creator: String?,
    )

    fun validatePublicHttpsUrl(rawUrl: String?): ValidatedUrl? {
        val trimmed = rawUrl?.trim().orEmpty()
        if (trimmed.isEmpty() || trimmed.length > MAX_URL_LENGTH) return null
        if (trimmed.any { it.isWhitespace() || it.code < 0x20 }) return null

        val uri = try {
            URI(trimmed)
        } catch (e: URISyntaxException) {
            logger.fine("Blocked malformed URL: ${e.message}")
            return null
        }

        val scheme = uri.scheme?.lowercase() ?: return null
        if (scheme != "https") return null
        if (uri.rawUserInfo != null || uri.rawAuthority?.contains('@') == true) return null
        if (uri.rawAuthority?.endsWith(':') == true) return null
        val port = uri.port
        if (port != -1 && port !in 1..65535) return null

        val rawHost = uri.host?.lowercase()?.trimEnd('.')?.takeIf { it.isNotBlank() } ?: return null
        if (rawHost.startsWith("[") && rawHost.endsWith("]")) {
            val ipv6Literal = rawHost.substring(1, rawHost.length - 1)
            val addr = parseIpv6Literal(ipv6Literal) ?: return null
            if (!isPublicIpAddress(addr)) return null
            return ValidatedUrl(uri.toASCIIString(), rawHost, port)
        }

        val labels = rawHost.split('.')
        if (labels.any { it.isEmpty() }) return null

        if (labels.all { numericLabelRegex.matches(it) }) {
            val ipv4Addr = parseStrictIpv4(labels) ?: return null
            if (!isPublicIpAddress(ipv4Addr)) return null
            return ValidatedUrl(uri.toASCIIString(), rawHost, port)
        }

        if (labels.size < 2) return null
        if (rawHost in blockedHosts || blockedSuffixes.any { rawHost.endsWith(it) }) return null

        return ValidatedUrl(uri.toASCIIString(), rawHost, port)
    }

    fun isPublicIpAddress(address: InetAddress): Boolean {
        if (address.isAnyLocalAddress ||
            address.isLoopbackAddress ||
            address.isLinkLocalAddress ||
            address.isSiteLocalAddress ||
            address.isMulticastAddress
        ) {
            return false
        }

        return when (address) {
            is Inet4Address -> isPublicIpv4Bytes(address.address)
            is Inet6Address -> isPublicIpv6Bytes(address.address)
            else -> false
        }
    }

    fun extractSanitizedHead(rawHtml: String, finalUrl: String): SanitizedHeadMetadata {
        val rawSlice = extractRawHeadSlice(rawHtml)
        val noComments = rawSlice.replace(htmlCommentRegex, "")

        val keptTags = mutableListOf<String>()
        var accumulatedBytes = "<head>\n\n</head>".toByteArray(StandardCharsets.UTF_8).size
        var rawTitleTag = ""
        val metaValues = mutableMapOf<String, String>()

        for (match in headTagRegex.findAll(noComments)) {
            val tagText = match.value
            val lowerTag = tagText.lowercase()

            val sanitizedTag = when {
                lowerTag.startsWith("<script") -> {
                    val attrs = parseAttributes(match.groupValues[1])
                    val scriptType = attrs["type"]?.substringBefore(';')?.trim()?.lowercase()
                    if (scriptType != "application/ld+json") {
                        null
                    } else {
                        val jsonBody = match.groupValues[2].trim()
                        if (jsonBody.isEmpty() || jsonBody.contains("<script", ignoreCase = true) || jsonBody.contains("</script", ignoreCase = true)) {
                            null
                        } else {
                            "<script type=\"application/ld+json\">$jsonBody</script>"
                        }
                    }
                }
                lowerTag.startsWith("<link") -> {
                    val attrs = parseAttributes(tagText)
                    val relTokens = attrs["rel"]?.lowercase()?.split(whitespaceRegex).orEmpty()
                    if ("canonical" in relTokens && !attrs["href"].isNullOrBlank()) tagText else null
                }
                lowerTag.startsWith("<title") -> {
                    if (rawTitleTag.isEmpty()) {
                        val inner = tagText.substringAfter('>').substringBeforeLast('<')
                        rawTitleTag = decodeBasicEntities(inner).replace(whitespaceRegex, " ").trim()
                    }
                    tagText
                }
                lowerTag.startsWith("<meta") -> {
                    val attrs = parseAttributes(tagText)
                    val key = (attrs["property"] ?: attrs["name"])?.trim()?.lowercase()
                    val content = attrs["content"]?.trim()
                    if (!key.isNullOrEmpty() && !content.isNullOrEmpty() && key !in metaValues) {
                        metaValues[key] = decodeBasicEntities(content)
                    }
                    tagText
                }
                else -> null
            } ?: continue

            val tagBytes = sanitizedTag.toByteArray(StandardCharsets.UTF_8).size + 1
            if (accumulatedBytes + tagBytes > MAX_HEAD_OUTPUT_BYTES) break
            accumulatedBytes += tagBytes
            keptTags += sanitizedTag
        }

        val htmlHead = if (keptTags.isEmpty()) {
            "<head></head>"
        } else {
            "<head>\n${keptTags.joinToString("\n")}\n</head>"
        }

        val title = sequenceOf(
            metaValues["og:novel:book_name"],
            metaValues["og:title"],
            metaValues["twitter:title"],
            rawTitleTag,
        ).mapNotNull { it?.replace(whitespaceRegex, " ")?.trim() }
            .firstOrNull { it.isNotEmpty() }
            .orEmpty()

        val coverCandidate = sequenceOf(
            metaValues["og:image:secure_url"],
            metaValues["og:image"],
            metaValues["og:novel:image"],
            metaValues["twitter:image"],
        ).mapNotNull { it?.trim() }.firstOrNull { it.isNotEmpty() }

        val coverUrl = resolveSafeCoverUrl(coverCandidate, finalUrl)

        val creator = sequenceOf(
            metaValues["og:novel:author"],
            metaValues["book:author"],
            metaValues["author"],
            metaValues["twitter:creator"],
        ).mapNotNull { it?.replace(whitespaceRegex, " ")?.trim() }
            .firstOrNull { it.isNotEmpty() }

        return SanitizedHeadMetadata(
            finalUrl = finalUrl,
            title = title,
            htmlHead = htmlHead,
            coverUrl = coverUrl,
            creator = creator,
        )
    }

    private fun extractRawHeadSlice(rawHtml: String): String {
        val headMatch = headBlockRegex.find(rawHtml)
        if (headMatch != null) {
            return headMatch.groupValues[1].take(MAX_RAW_HEAD_SLICE_CHARS)
        }
        val bodyMatch = bodyStartRegex.find(rawHtml)
        val endIndex = bodyMatch?.range?.first ?: rawHtml.length
        return rawHtml.substring(0, minOf(endIndex, MAX_RAW_HEAD_SLICE_CHARS))
    }

    private fun resolveSafeCoverUrl(candidate: String?, baseUrl: String): String? {
        if (candidate.isNullOrBlank()) return null
        val resolved = try {
            URI(baseUrl).resolve(candidate).toASCIIString()
        } catch (e: IllegalArgumentException) {
            logger.fine("Could not resolve cover URL candidate: ${e.message}")
            return null
        } catch (e: URISyntaxException) {
            logger.fine("Malformed cover URL candidate: ${e.message}")
            return null
        }
        return validatePublicHttpsUrl(resolved)?.normalizedUrl
    }

    private fun parseAttributes(tagOrAttrs: String): Map<String, String> {
        val result = LinkedHashMap<String, String>()
        for (match in attrRegex.findAll(tagOrAttrs)) {
            val name = match.groupValues[1].lowercase()
            val value = match.groupValues[2].ifEmpty {
                match.groupValues[3].ifEmpty { match.groupValues[4] }
            }
            if (name !in result) {
                result[name] = value
            }
        }
        return result
    }

    private fun decodeBasicEntities(input: String): String {
        return input
            .replace("&amp;", "&")
            .replace("&lt;", "<")
            .replace("&gt;", ">")
            .replace("&quot;", "\"")
            .replace("&#39;", "'")
            .replace("&#x27;", "'")
            .replace("&nbsp;", " ")
    }

    private fun parseStrictIpv4(labels: List<String>): InetAddress? {
        if (labels.size != 4) return null
        val bytes = ByteArray(4)
        for (i in 0 until 4) {
            val label = labels[i]
            if (!decimalOctetRegex.matches(label)) return null
            val value = label.toIntOrNull() ?: return null
            if (value !in 0..255) return null
            bytes[i] = value.toByte()
        }
        return try {
            InetAddress.getByAddress(bytes)
        } catch (e: UnknownHostException) {
            logger.fine("Failed to construct IPv4 address: ${e.message}")
            null
        }
    }

    private fun parseIpv6Literal(literal: String): InetAddress? {
        if (literal.isEmpty() || !literal.contains(':')) return null
        return try {
            InetAddress.getByName(literal)
        } catch (e: UnknownHostException) {
            logger.fine("Invalid IPv6 literal: ${e.message}")
            null
        }
    }

    private fun isPublicIpv4Bytes(bytes: ByteArray): Boolean {
        if (bytes.size != 4) return false
        val b0 = bytes[0].toInt() and 0xFF
        val b1 = bytes[1].toInt() and 0xFF
        val b2 = bytes[2].toInt() and 0xFF

        return when {
            b0 == 0 -> false
            b0 == 10 -> false
            b0 == 100 && (b1 and 0xC0) == 64 -> false
            b0 == 127 -> false
            b0 == 169 && b1 == 254 -> false
            b0 == 172 && b1 in 16..31 -> false
            b0 == 192 && b1 == 0 && b2 == 0 -> false
            b0 == 192 && b1 == 0 && b2 == 2 -> false
            b0 == 192 && b1 == 168 -> false
            b0 == 198 && (b1 == 18 || b1 == 19) -> false
            b0 == 198 && b1 == 51 && b2 == 100 -> false
            b0 == 203 && b1 == 113 && b2 == 0 -> false
            b0 >= 224 -> false
            else -> true
        }
    }

    private fun isPublicIpv6Bytes(bytes: ByteArray): Boolean {
        if (bytes.size != 16) return false
        val b0 = bytes[0].toInt() and 0xFF
        val b1 = bytes[1].toInt() and 0xFF

        val allZeroPrefix10 = (0 until 10).all { bytes[it].toInt() == 0 }
        if (allZeroPrefix10 && (bytes[10].toInt() and 0xFF) == 0xFF && (bytes[11].toInt() and 0xFF) == 0xFF) {
            return isPublicIpv4Bytes(bytes.copyOfRange(12, 16))
        }
        if (allZeroPrefix10 && bytes[10].toInt() == 0 && bytes[11].toInt() == 0) {
            val tail = bytes.copyOfRange(12, 16)
            if (tail.all { it.toInt() == 0 }) return false
            if (tail[0].toInt() == 0 && tail[1].toInt() == 0 && tail[2].toInt() == 0 && (tail[3].toInt() and 0xFF) == 1) return false
            return isPublicIpv4Bytes(tail)
        }
        if (b0 == 0x00 && b1 == 0x64 && (bytes[2].toInt() and 0xFF) == 0xFF && (bytes[3].toInt() and 0xFF) == 0x9B &&
            (4 until 12).all { bytes[it].toInt() == 0 }
        ) {
            return isPublicIpv4Bytes(bytes.copyOfRange(12, 16))
        }
        if (b0 == 0x20 && b1 == 0x02) {
            return isPublicIpv4Bytes(bytes.copyOfRange(2, 6))
        }

        if ((b0 and 0xFE) == 0xFC) return false
        if (b0 == 0xFE && (b1 and 0xC0) == 0x80) return false
        if (b0 == 0xFE && (b1 and 0xC0) == 0xC0) return false
        if (b0 == 0xFF) return false
        if (b0 == 0x01 && b1 == 0x00 && (2 until 8).all { bytes[it].toInt() == 0 }) return false
        if (b0 == 0x20 && b1 == 0x01 && (bytes[2].toInt() and 0xFF) == 0x0D && (bytes[3].toInt() and 0xFF) == 0xB8) return false

        return true
    }
}
