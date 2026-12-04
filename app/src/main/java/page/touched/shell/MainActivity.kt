package page.touched.shell

import android.content.ActivityNotFoundException
import android.content.Context
import android.content.Intent
import android.content.res.Configuration
import android.graphics.drawable.ColorDrawable
import android.net.Uri
import android.os.Bundle
import android.util.Log
import android.view.MotionEvent
import android.view.ViewConfiguration
import android.view.ViewGroup
import android.webkit.CookieManager
import android.webkit.WebChromeClient
import android.webkit.WebResourceError
import android.webkit.WebResourceRequest
import android.webkit.WebSettings
import android.webkit.WebView
import android.webkit.WebViewClient
import android.widget.FrameLayout
import androidx.activity.OnBackPressedCallback
import androidx.activity.enableEdgeToEdge
import androidx.appcompat.app.AppCompatActivity
import androidx.browser.customtabs.CustomTabsIntent
import androidx.core.view.ViewCompat
import androidx.core.view.WindowInsetsCompat
import androidx.core.view.WindowInsetsControllerCompat
import androidx.swiperefreshlayout.widget.SwipeRefreshLayout
import androidx.webkit.ScriptHandler
import androidx.webkit.WebViewCompat
import androidx.webkit.WebViewFeature
import kotlin.math.abs

class MainActivity : AppCompatActivity() {

    private lateinit var serverPrefs: ServerPrefs
    private lateinit var rootContainer: FrameLayout
    private lateinit var swipeRefresh: SwipeRefreshLayout
    private lateinit var webView: WebView
    private lateinit var errorOverlay: ShellErrorOverlay
    private lateinit var nativeBridge: NativeBridge
    private var documentStartScriptHandler: ScriptHandler? = null
    private var isDarkMode: Boolean = false

    override fun onCreate(savedInstanceState: Bundle?) {
        enableEdgeToEdge()
        super.onCreate(savedInstanceState)

        serverPrefs = ServerPrefs(this)
        isDarkMode = isSystemNightMode(resources.configuration)

        buildUi()
        configureWebView()
        applyStatusBarAppearance(isDarkMode)

        onBackPressedDispatcher.addCallback(
            this,
            object : OnBackPressedCallback(true) {
                override fun handleOnBackPressed() {
                    if (webView.canGoBack()) {
                        webView.goBack()
                    } else {
                        finish()
                    }
                }
            },
        )

        if (handleOAuthCallbackIntent(intent)) {
            return
        }
        if (handleShareIntent(intent)) {
            return
        }
        if (savedInstanceState != null) {
            webView.restoreState(savedInstanceState)
        } else {
            webView.loadUrl(serverPrefs.getServerBaseUrl())
        }
    }

    override fun onNewIntent(intent: Intent) {
        super.onNewIntent(intent)
        setIntent(intent)
        if (handleOAuthCallbackIntent(intent)) {
            return
        }
        handleShareIntent(intent)
    }

    override fun onConfigurationChanged(newConfig: Configuration) {
        super.onConfigurationChanged(newConfig)
        isDarkMode = isSystemNightMode(newConfig)
        applyStatusBarAppearance(isDarkMode)
    }

    override fun onSaveInstanceState(outState: Bundle) {
        super.onSaveInstanceState(outState)
        webView.saveState(outState)
    }

    override fun onPause() {
        super.onPause()
        CookieManager.getInstance().flush()
    }

    override fun onStop() {
        super.onStop()
        CookieManager.getInstance().flush()
    }

    override fun onDestroy() {
        documentStartScriptHandler?.remove()
        documentStartScriptHandler = null
        nativeBridge.shutdown()
        webView.stopLoading()
        webView.destroy()
        super.onDestroy()
    }

    private fun buildUi() {
        rootContainer = FrameLayout(this).apply {
            layoutParams = ViewGroup.LayoutParams(
                ViewGroup.LayoutParams.MATCH_PARENT,
                ViewGroup.LayoutParams.MATCH_PARENT,
            )
        }

        webView = WebView(this).apply {
            layoutParams = ViewGroup.LayoutParams(
                ViewGroup.LayoutParams.MATCH_PARENT,
                ViewGroup.LayoutParams.MATCH_PARENT,
            )
        }

        swipeRefresh = HorizontalPassSwipeRefreshLayout(this).apply {
            layoutParams = FrameLayout.LayoutParams(
                FrameLayout.LayoutParams.MATCH_PARENT,
                FrameLayout.LayoutParams.MATCH_PARENT,
            )
            setColorSchemeColors(COLOR_SEAL, COLOR_INK)
            setOnChildScrollUpCallback { _, _ -> webView.canScrollVertically(-1) }
            setOnRefreshListener {
                errorOverlay.hide()
                webView.reload()
            }
            addView(webView)
        }

        errorOverlay = ShellErrorOverlay(
            context = this,
            onRetry = {
                errorOverlay.hide()
                webView.reload()
            },
            onSwitchServer = { showServerSwitcherDialog() },
        )

        rootContainer.addView(swipeRefresh)
        rootContainer.addView(errorOverlay.root)
        setContentView(rootContainer)

        ViewCompat.setOnApplyWindowInsetsListener(rootContainer) { view, insets ->
            val bars = insets.getInsets(WindowInsetsCompat.Type.systemBars())
            val ime = insets.getInsets(WindowInsetsCompat.Type.ime())
            view.setPadding(
                bars.left,
                bars.top,
                bars.right,
                maxOf(bars.bottom, ime.bottom),
            )
            WindowInsetsCompat.CONSUMED
        }
    }

    private fun configureWebView() {
        CookieManager.getInstance().setAcceptCookie(true)

        webView.settings.apply {
            javaScriptEnabled = true
            domStorageEnabled = true
            databaseEnabled = true
            allowFileAccess = false
            allowContentAccess = false
            setSupportMultipleWindows(false)
            useWideViewPort = true
            loadWithOverviewMode = true
            builtInZoomControls = false
            displayZoomControls = false
            mixedContentMode = if (BuildConfig.DEBUG) {
                WebSettings.MIXED_CONTENT_COMPATIBILITY_MODE
            } else {
                WebSettings.MIXED_CONTENT_NEVER_ALLOW
            }
            userAgentString = "$userAgentString TouchedShell/${BuildConfig.VERSION_NAME}"
        }

        nativeBridge = NativeBridge(
            webView = webView,
            serverPrefs = serverPrefs,
            onThemeChanged = { theme ->
                isDarkMode = theme == "dark"
                applyStatusBarAppearance(isDarkMode)
            },
            onOpenServerSwitcher = { showServerSwitcherDialog() },
            onSignInWithGoogle = { webClientId -> launchGoogleSignIn(webClientId) },
            onOpenOAuthCustomTab = { url -> openExternalUri(Uri.parse(url)) },
        )
        webView.addJavascriptInterface(nativeBridge, "__TouchedAndroid")
        refreshDocumentStartScript()

        webView.webChromeClient = object : WebChromeClient() {
            override fun onProgressChanged(view: WebView?, newProgress: Int) {
                if (newProgress >= 100) {
                    swipeRefresh.isRefreshing = false
                }
            }
        }

        webView.webViewClient = object : WebViewClient() {
            override fun shouldOverrideUrlLoading(
                view: WebView?,
                request: WebResourceRequest?,
            ): Boolean {
                val uri = request?.url ?: return false
                return handleUriNavigation(uri, isForMainFrame = request.isForMainFrame)
            }

            override fun onPageStarted(
                view: WebView?,
                url: String?,
                favicon: android.graphics.Bitmap?,
            ) {
                super.onPageStarted(view, url, favicon)
                errorOverlay.hide()
                if (nativeBridge.isTrustedOrigin(url)) {
                    view?.evaluateJavascript(NativeBridge.BRIDGE_BOOTSTRAP_JS, null)
                }
            }

            override fun onPageFinished(view: WebView?, url: String?) {
                super.onPageFinished(view, url)
                swipeRefresh.isRefreshing = false
                if (nativeBridge.isTrustedOrigin(url)) {
                    view?.evaluateJavascript(NativeBridge.BRIDGE_BOOTSTRAP_JS, null)
                }
            }

            override fun onReceivedError(
                view: WebView?,
                request: WebResourceRequest?,
                error: WebResourceError?,
            ) {
                super.onReceivedError(view, request, error)
                if (request?.isForMainFrame != true) return
                val desc = error?.description?.toString().orEmpty()
                if (desc == "net::ERR_ABORTED") return
                swipeRefresh.isRefreshing = false
                Log.w(TAG, "Main frame load error (${error?.errorCode}): $desc")
                errorOverlay.show()
            }
        }
    }

    private fun refreshDocumentStartScript() {
        documentStartScriptHandler?.remove()
        documentStartScriptHandler = null
        if (WebViewFeature.isFeatureSupported(WebViewFeature.DOCUMENT_START_SCRIPT)) {
            val origin = serverPrefs.getServerOrigin()
            documentStartScriptHandler = WebViewCompat.addDocumentStartJavaScript(
                webView,
                NativeBridge.BRIDGE_BOOTSTRAP_JS,
                setOf(origin),
            )
        }
    }

    private fun handleOAuthCallbackIntent(incomingIntent: Intent?): Boolean {
        if (incomingIntent?.action != Intent.ACTION_VIEW) return false
        val data = incomingIntent.data ?: return false
        val targetUrl = OAuthNavigationHelper.resolveOAuthCallbackTargetUrl(
            serverBaseUrl = serverPrefs.getServerBaseUrl(),
            callbackUriString = data.toString(),
        ) ?: return false

        errorOverlay.hide()
        webView.loadUrl(targetUrl)
        return true
    }

    private fun handleShareIntent(incomingIntent: Intent?): Boolean {
        if (incomingIntent?.action != Intent.ACTION_SEND) return false
        val subject = incomingIntent.getStringExtra(Intent.EXTRA_SUBJECT)
        val extraText = incomingIntent.getStringExtra(Intent.EXTRA_TEXT)
            ?: incomingIntent.clipData
                ?.takeIf { it.itemCount > 0 }
                ?.getItemAt(0)
                ?.coerceToText(this)
                ?.toString()

        val shareRouteUrl = ShareUrlExtractor.buildShareRouteUrl(
            serverBaseUrl = serverPrefs.getServerBaseUrl(),
            subject = subject,
            text = extraText,
        )
        errorOverlay.hide()
        webView.loadUrl(shareRouteUrl)
        return true
    }

    private fun launchGoogleSignIn(webClientId: String) {
        GoogleCredentialSignInHelper.launch(this, webClientId) { payload ->
            nativeBridge.dispatchGoogleSignInResult(payload)
        }
    }

    private fun handleUriNavigation(uri: Uri, isForMainFrame: Boolean): Boolean {
        val scheme = uri.scheme?.lowercase().orEmpty()
        if (scheme == "http" || scheme == "https") {
            val targetOrigin = ServerPrefs.extractOrigin(uri.toString())
            if (targetOrigin != null && targetOrigin.equals(serverPrefs.getServerOrigin(), ignoreCase = true)) {
                if (isForMainFrame) {
                    val oauthCustomTabUrl = OAuthNavigationHelper.resolveMainFrameOAuthCustomTabUrl(
                        rawUrl = uri.toString(),
                        serverBaseUrl = serverPrefs.getServerBaseUrl(),
                        allowHttpDebug = BuildConfig.DEBUG,
                    )
                    if (oauthCustomTabUrl != null) {
                        openExternalUri(Uri.parse(oauthCustomTabUrl))
                        return true
                    }
                }
                return false
            }

            val host = uri.host?.lowercase().orEmpty()
            if (isOAuthHost(host)) {
                return false
            }

            if (!isForMainFrame) {
                return false
            }

            openExternalUri(uri)
            return true
        }

        if (isForMainFrame && scheme == "touched" && uri.host.equals("oauth-callback", ignoreCase = true)) {
            val callbackTarget = OAuthNavigationHelper.resolveOAuthCallbackTargetUrl(
                serverBaseUrl = serverPrefs.getServerBaseUrl(),
                callbackUriString = uri.toString(),
            )
            if (callbackTarget != null) {
                errorOverlay.hide()
                webView.loadUrl(callbackTarget)
                return true
            }
        }

        if (isForMainFrame && (scheme == "mailto" || scheme == "tel")) {
            try {
                startActivity(Intent(Intent.ACTION_VIEW, uri))
            } catch (e: ActivityNotFoundException) {
                Log.w(TAG, "No handler for external scheme: $scheme", e)
            }
        }
        return true
    }

    private fun isOAuthHost(host: String): Boolean {
        return OAuthNavigationHelper.isOAuthHost(host)
    }

    private fun openExternalUri(uri: Uri) {
        try {
            val customTabs = CustomTabsIntent.Builder()
                .setShowTitle(true)
                .build()
            customTabs.launchUrl(this, uri)
        } catch (e: ActivityNotFoundException) {
            Log.w(TAG, "Custom Tabs unavailable, falling back to ACTION_VIEW", e)
            try {
                startActivity(Intent(Intent.ACTION_VIEW, uri))
            } catch (fallbackErr: ActivityNotFoundException) {
                Log.w(TAG, "No browser available to open external URL", fallbackErr)
            }
        }
    }

    private fun showServerSwitcherDialog() {
        ServerSwitcherDialog.show(this, serverPrefs) { newUrl ->
            refreshDocumentStartScript()
            errorOverlay.hide()
            webView.loadUrl(newUrl)
        }
    }

    private fun applyStatusBarAppearance(dark: Boolean) {
        val bgColor = if (dark) COLOR_BG_DARK else COLOR_BG_LIGHT
        val fgColor = if (dark) COLOR_FG_DARK else COLOR_FG_LIGHT

        window.setBackgroundDrawable(ColorDrawable(bgColor))
        rootContainer.setBackgroundColor(bgColor)
        errorOverlay.applyTheme(bgColor, fgColor)

        val controller = WindowInsetsControllerCompat(window, window.decorView)
        controller.isAppearanceLightStatusBars = !dark
        controller.isAppearanceLightNavigationBars = !dark
    }

    private fun isSystemNightMode(config: Configuration): Boolean {
        return (config.uiMode and Configuration.UI_MODE_NIGHT_MASK) == Configuration.UI_MODE_NIGHT_YES
    }

    private class HorizontalPassSwipeRefreshLayout(context: Context) : SwipeRefreshLayout(context) {
        private val touchSlop = ViewConfiguration.get(context).scaledTouchSlop
        private var downX = 0f
        private var downY = 0f
        private var declined = false

        override fun onInterceptTouchEvent(event: MotionEvent): Boolean {
            when (event.actionMasked) {
                MotionEvent.ACTION_DOWN -> {
                    downX = event.x
                    downY = event.y
                    declined = false
                }
                MotionEvent.ACTION_MOVE -> {
                    if (declined) return false
                    val dx = abs(event.x - downX)
                    val dy = abs(event.y - downY)
                    if (dx > touchSlop && dx > dy) {
                        declined = true
                        return false
                    }
                }
                MotionEvent.ACTION_UP, MotionEvent.ACTION_CANCEL -> {
                    declined = false
                }
            }
            return super.onInterceptTouchEvent(event)
        }
    }

    companion object {
        private const val TAG = "MainActivity"
        private const val COLOR_BG_LIGHT = 0xFFF4F5F8.toInt()
        private const val COLOR_BG_DARK = 0xFF0B0E14.toInt()
        private const val COLOR_FG_LIGHT = 0xFF1A1D24.toInt()
        private const val COLOR_FG_DARK = 0xFFEBEFF7.toInt()
        private const val COLOR_INK = 0xFF24314C.toInt()
        private const val COLOR_SEAL = 0xFFF75B47.toInt()
    }
}
