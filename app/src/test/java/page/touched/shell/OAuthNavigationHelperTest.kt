package page.touched.shell

import org.json.JSONObject
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test

class OAuthNavigationHelperTest {

    private val defaultBase = "https://touched.page"

    @Test
    fun `validates custom tab oauth urls strictly by origin scheme and path`() {
        assertEquals(
            "https://touched.page/api/auth/oauth/google/start?app=android",
            OAuthNavigationHelper.validateOAuthCustomTabUrl(
                "https://touched.page/api/auth/oauth/google/start?app=android",
                defaultBase,
            ),
        )
        assertEquals(
            "http://10.0.2.2:4200/api/auth/oauth/github/start?intent=link",
            OAuthNavigationHelper.validateOAuthCustomTabUrl(
                "http://10.0.2.2:4200/api/auth/oauth/github/start?intent=link",
                "http://10.0.2.2:4200",
                allowHttpDebug = true,
            ),
        )

        val blocked = listOf(
            null,
            "",
            "http://touched.page/api/auth/oauth/google/start",
            "https://evil.example/api/auth/oauth/google/start",
            "https://touched.page/settings",
            "https://touched.page/api/auth/oauth/../settings",
            "https://touched.page/api/auth/oauth/%2e%2e/settings",
            "https://touched.page/api/auth/oauth/android-exchange?ticket=abc",
            "https://touched.page/api/auth/oauth/google/callback?code=1",
            "https://user@touched.page/api/auth/oauth/google/start",
            "javascript:alert(1)",
        )
        for (url in blocked) {
            assertNull("Expected rejected URL: $url", OAuthNavigationHelper.validateOAuthCustomTabUrl(url, defaultBase))
        }
        assertNull(
            OAuthNavigationHelper.validateOAuthCustomTabUrl(
                "http://10.0.2.2:4200/api/auth/oauth/github/start",
                "http://10.0.2.2:4200",
                allowHttpDebug = false,
            ),
        )
    }

    @Test
    fun `appends app=android on main frame oauth start urls when missing`() {
        assertEquals(
            "https://touched.page/api/auth/oauth/linuxdo/start?app=android",
            OAuthNavigationHelper.resolveMainFrameOAuthCustomTabUrl(
                "https://touched.page/api/auth/oauth/linuxdo/start",
                defaultBase,
            ),
        )
        assertEquals(
            "https://touched.page/api/auth/oauth/github/start?intent=link&app=android#top",
            OAuthNavigationHelper.resolveMainFrameOAuthCustomTabUrl(
                "https://touched.page/api/auth/oauth/github/start?intent=link#top",
                defaultBase,
            ),
        )
        assertEquals(
            "https://touched.page/api/auth/oauth/google/start?app=android&invite=INV1",
            OAuthNavigationHelper.resolveMainFrameOAuthCustomTabUrl(
                "https://touched.page/api/auth/oauth/google/start?app=android&invite=INV1",
                defaultBase,
            ),
        )
        assertNull(
            OAuthNavigationHelper.resolveMainFrameOAuthCustomTabUrl(
                "https://touched.page/api/auth/oauth/android-exchange?ticket=tok_123",
                defaultBase,
            ),
        )
        assertNull(
            OAuthNavigationHelper.resolveMainFrameOAuthCustomTabUrl(
                "https://touched.page/api/auth/oauth/linuxdo/callback?code=abc",
                defaultBase,
            ),
        )
        assertNull(
            OAuthNavigationHelper.resolveMainFrameOAuthCustomTabUrl(
                "https://touched.page/works/k7m4p9x2",
                defaultBase,
            ),
        )
    }

    @Test
    fun `matches oauth host allowlist including linuxdo and github`() {
        assertTrue(OAuthNavigationHelper.isOAuthHost("github.com"))
        assertTrue(OAuthNavigationHelper.isOAuthHost("api.github.com"))
        assertTrue(OAuthNavigationHelper.isOAuthHost("connect.linux.do"))
        assertTrue(OAuthNavigationHelper.isOAuthHost("linux.do"))
        assertTrue(OAuthNavigationHelper.isOAuthHost("auth.linux.do"))

        assertFalse(OAuthNavigationHelper.isOAuthHost(null))
        assertFalse(OAuthNavigationHelper.isOAuthHost(""))
        assertFalse(OAuthNavigationHelper.isOAuthHost("evil-linux.do"))
        assertFalse(OAuthNavigationHelper.isOAuthHost("evilgithub.com"))
        assertFalse(OAuthNavigationHelper.isOAuthHost("touched.page"))
    }

    @Test
    fun `resolves touched oauth-callback deep links for ticket and error flows`() {
        assertEquals(
            "https://touched.page/api/auth/oauth/android-exchange?ticket=tkt_A1-z9",
            OAuthNavigationHelper.resolveOAuthCallbackTargetUrl(
                defaultBase,
                "touched://oauth-callback?ticket=tkt_A1-z9",
            ),
        )
        assertEquals(
            "https://node.example.org/api/auth/oauth/android-exchange?ticket=ok_1",
            OAuthNavigationHelper.resolveOAuthCallbackTargetUrl(
                "https://node.example.org/",
                "touched://oauth-callback?ticket=ok_1",
            ),
        )
        assertEquals(
            "https://touched.page/login?error=access_denied&provider=github",
            OAuthNavigationHelper.resolveOAuthCallbackTargetUrl(
                defaultBase,
                "touched://oauth-callback?error=access_denied&provider=github",
            ),
        )
        assertEquals(
            "https://touched.page/login?error=email_auth_disabled",
            OAuthNavigationHelper.resolveOAuthCallbackTargetUrl(
                defaultBase,
                "touched://oauth-callback?error=email_auth_disabled&provider=bad/provider",
            ),
        )
        assertEquals(
            "https://touched.page/login?error=oauth_failed",
            OAuthNavigationHelper.resolveOAuthCallbackTargetUrl(
                defaultBase,
                "touched://oauth-callback?ticket=../bad",
            ),
        )
        assertNull(
            OAuthNavigationHelper.resolveOAuthCallbackTargetUrl(
                defaultBase,
                "https://touched.page/login",
            ),
        )
        assertNull(
            OAuthNavigationHelper.resolveOAuthCallbackTargetUrl(
                defaultBase,
                "touched://other-host?ticket=abc",
            ),
        )
    }

    @Test
    fun `builds google credential result json payloads`() {
        val ok = JSONObject(OAuthNavigationHelper.buildGoogleSignInSuccessJson("eyJ.id.token"))
        assertTrue(ok.getBoolean("ok"))
        assertEquals("eyJ.id.token", ok.getString("idToken"))

        val cancelled = JSONObject(
            OAuthNavigationHelper.buildGoogleSignInErrorJson(
                cancelled = true,
                fallback = false,
                reason = "user_cancelled",
            ),
        )
        assertFalse(cancelled.getBoolean("ok"))
        assertTrue(cancelled.getBoolean("cancelled"))
        assertFalse(cancelled.getBoolean("fallback"))
        assertEquals("user_cancelled", cancelled.getString("reason"))

        val fallback = JSONObject(
            OAuthNavigationHelper.buildGoogleSignInErrorJson(
                cancelled = false,
                fallback = true,
                reason = "no_credential",
            ),
        )
        assertFalse(fallback.getBoolean("ok"))
        assertFalse(fallback.getBoolean("cancelled"))
        assertTrue(fallback.getBoolean("fallback"))
        assertEquals("no_credential", fallback.getString("reason"))
    }
}
