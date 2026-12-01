package page.touched.shell

import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test
import java.net.InetAddress

class NativeBridgeUrlGuardTest {

    @Test
    fun `blocks dangerous schemes cleartext and private urls`() {
        val blocked = listOf(
            null,
            "",
            "javascript:alert(1)",
            "file:///etc/passwd",
            "http://example.com",
            "data:text/html,<script>alert(1)</script>",
            "https://127.0.0.1/",
            "https://localhost/",
            "https://sub.localhost/",
            "https://printer.local/",
            "https://intranet/",
            "https://192.168.1.1/",
            "https://10.0.0.5/",
            "https://172.16.0.1/",
            "https://169.254.169.254/",
            "https://100.64.0.1/",
            "https://[::1]/",
            "https://[::ffff:127.0.0.1]/",
            "https://[fe80::1]/",
            "https://[fc00::1]/",
            "https://user:pass@example.com/",
        )

        for (candidate in blocked) {
            assertNull("Expected blocked URL: $candidate", NativeBridgeUrlGuard.validatePublicHttpsUrl(candidate))
        }
    }

    @Test
    fun `allows public https work urls`() {
        val qidian = NativeBridgeUrlGuard.validatePublicHttpsUrl("https://book.qidian.com/info/1036370336/")
        assertNotNull(qidian)
        assertEquals("book.qidian.com", qidian?.host)

        val steam = NativeBridgeUrlGuard.validatePublicHttpsUrl("https://store.steampowered.com/app/632470/")
        assertNotNull(steam)
        assertEquals("store.steampowered.com", steam?.host)

        val publicIpv6 = NativeBridgeUrlGuard.validatePublicHttpsUrl("https://[2606:4700:4700::1111]/")
        assertNotNull(publicIpv6)
    }

    @Test
    fun `checks public vs non-public ip addresses including ipv4-mapped ipv6`() {
        assertTrue(NativeBridgeUrlGuard.isPublicIpAddress(InetAddress.getByName("8.8.8.8")))
        assertTrue(NativeBridgeUrlGuard.isPublicIpAddress(InetAddress.getByName("1.1.1.1")))
        assertTrue(NativeBridgeUrlGuard.isPublicIpAddress(InetAddress.getByName("2606:4700:4700::1111")))

        val nonPublicIps = listOf(
            "127.0.0.1",
            "10.0.0.1",
            "172.16.0.1",
            "172.31.255.254",
            "192.168.1.10",
            "169.254.169.254",
            "100.64.0.1",
            "0.0.0.0",
            "224.0.0.1",
            "255.255.255.255",
            "::1",
            "::",
            "fe80::1",
            "fc00::1",
            "fd12:3456:789a::1",
            "ff02::1",
            "::ffff:127.0.0.1",
            "::ffff:192.168.1.1",
            "64:ff9b::10.0.0.1",
        )

        for (ip in nonPublicIps) {
            val addr = InetAddress.getByName(ip)
            assertFalse("Expected non-public IP: $ip", NativeBridgeUrlGuard.isPublicIpAddress(addr))
        }
    }

    @Test
    fun `sanitizes html head preserving json-ld and og meta while stripping scripts`() {
        val rawHtml = """
            <!doctype html>
            <html>
            <head>
              <meta charset="utf-8" />
              <title>诡秘之主 - 起点中文网</title>
              <meta property="og:title" content="诡秘之主" />
              <meta property="og:novel:author" content="爱潜水的乌贼" />
              <meta property="og:image" content="//bookcover.yuewen.com/qdbimg/349573/1010868264/180" />
              <link rel="canonical" href="https://book.qidian.com/info/1010868264/" />
              <script>window.alert('xss');</script>
              <script src="https://evil.example.com/tracker.js"></script>
              <script type="application/ld+json">{"@type":"Book","name":"诡秘之主"}</script>
            </head>
            <body><script>evilBody();</script></body>
            </html>
        """.trimIndent()

        val result = NativeBridgeUrlGuard.extractSanitizedHead(
            rawHtml = rawHtml,
            finalUrl = "https://book.qidian.com/info/1010868264/",
        )

        assertEquals("诡秘之主", result.title)
        assertEquals("爱潜水的乌贼", result.creator)
        assertEquals("https://bookcover.yuewen.com/qdbimg/349573/1010868264/180", result.coverUrl)
        assertTrue(result.htmlHead.contains("application/ld+json"))
        assertTrue(result.htmlHead.contains("rel=\"canonical\""))
        assertFalse(result.htmlHead.contains("window.alert"))
        assertFalse(result.htmlHead.contains("tracker.js"))
        assertFalse(result.htmlHead.contains("evilBody"))
    }

    @Test
    fun `caps sanitized head output and drops unsafe cover urls`() {
        val hugeMeta = buildString {
            append("<head><meta property=\"og:image\" content=\"http://insecure.example/a.jpg\" />")
            repeat(500) { idx ->
                append("<meta name=\"k$idx\" content=\"${"a".repeat(300)}\" />")
            }
            append("</head>")
        }

        val result = NativeBridgeUrlGuard.extractSanitizedHead(
            rawHtml = hugeMeta,
            finalUrl = "https://example.org/item/1",
        )
        assertNull(result.coverUrl)
        assertTrue(result.htmlHead.toByteArray(Charsets.UTF_8).size <= 96 * 1024)
    }

    @Test
    fun `normalizes and validates server urls`() {
        assertEquals(
            "https://touched.page",
            ServerPrefs.normalizeServerUrl("https://touched.page/"),
        )
        assertEquals(
            "https://node.example.org:8443",
            ServerPrefs.normalizeServerUrl("https://NODE.example.org:8443/"),
        )
        assertNull(ServerPrefs.normalizeServerUrl("http://example.com", allowCleartextLocal = true))
        assertNull(ServerPrefs.normalizeServerUrl("http://10.0.2.2:4200", allowCleartextLocal = false))
        assertEquals(
            "http://10.0.2.2:4200",
            ServerPrefs.normalizeServerUrl("http://10.0.2.2:4200/", allowCleartextLocal = true),
        )
        assertEquals(
            "http://localhost:4200",
            ServerPrefs.normalizeServerUrl("http://localhost:4200", allowCleartextLocal = true),
        )
        assertNull(ServerPrefs.normalizeServerUrl("https://user:pass@touched.page"))
        assertNull(ServerPrefs.normalizeServerUrl("https://touched.page?q=1"))
        assertNull(ServerPrefs.normalizeServerUrl("https://touched.page#hash"))
        assertNull(ServerPrefs.normalizeServerUrl("javascript:alert(1)"))
        assertNull(ServerPrefs.normalizeServerUrl("https://example.org/${"a".repeat(520)}"))

        assertEquals(
            "https://touched.page",
            ServerPrefs.extractOrigin("https://touched.page/works/k7m4p9x2?sort=top"),
        )
    }
}
