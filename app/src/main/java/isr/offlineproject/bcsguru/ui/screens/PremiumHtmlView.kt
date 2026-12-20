package isr.offlineproject.bcsguru.ui.screens

import android.view.View
import android.webkit.JavascriptInterface
import android.webkit.WebSettings
import android.webkit.WebView
import android.webkit.WebViewClient
import androidx.compose.runtime.Composable
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.viewinterop.AndroidView
import isr.offlineproject.bcsguru.ui.theme.AppFonts

/**
 * A Composable that renders HTML content in a WebView with optional
 * scroll position tracking.
 *
 * @param htmlContent The HTML body content (injected into a styled template)
 * @param modifier Modifier for the View
 * @param onScrollChanged Optional callback invoked with (scrollY, maxScroll) on scroll events
 * @param initialScrollY Optional initial scroll position to restore (0 = top)
 */
@Composable
fun PremiumHtmlView(
    htmlContent: String,
    modifier: Modifier = Modifier,
    onScrollChanged: ((scrollY: Int, maxScroll: Int) -> Unit)? = null,
    initialScrollY: Int = 0,
    fontFamilyKey: String = "default",
    fontScale: Float = 1f
) {
    android.util.Log.d("PremiumHtmlView", "Creating WebView with content length: ${htmlContent.length}")
    android.util.Log.d("PremiumHtmlView", "Content preview: ${htmlContent.take(100)}")

    val context = LocalContext.current
    // Embed the user-selected Unicode font (if needed) + CSS stack for WebView content.
    val fontFaceCss = remember(fontFamilyKey) { AppFonts.cssFontStyle(context, fontFamilyKey) }
    val fontStack = remember(fontFamilyKey) { AppFonts.optionByKey(fontFamilyKey).cssStack }

    val hasTracking = onScrollChanged != null

    // Inject scroll-tracking JavaScript when callbacks are provided
    val scrollScript = if (hasTracking) {
        """
        <script>
            var _scrollThrottle = null;
            window.addEventListener('scroll', function() {
                if (_scrollThrottle) return;
                _scrollThrottle = setTimeout(function() { _scrollThrottle = null; }, 300);
                var y = window.scrollY || window.pageYOffset;
                var max = Math.max(0, (document.documentElement.scrollHeight || document.body.scrollHeight) - window.innerHeight);
                ProBookBridge.onScroll(y, max);
            }, { passive: true });
            function restoreScroll(pos) {
                if (pos > 0) {
                    setTimeout(function() {
                        window.scrollTo(0, pos);
                    }, 100);
                }
            }
        </script>
        """.trimIndent()
    } else ""

    // Scroll restoration script that auto-runs on load
    val initialScrollScript = if (initialScrollY > 0) {
        "<script>restoreScroll($initialScrollY);</script>"
    } else ""

    val styledHtml = """
        <!DOCTYPE html>
        <html>
        <head>
            <meta charset="utf-8">
            <meta name="viewport" content="width=device-width, initial-scale=1.0, maximum-scale=1.0, user-scalable=no">
            $fontFaceCss
            <style>
                * {
                    box-sizing: border-box;
                }
                
                html, body {
                    height: 100%;
                    overflow-x: hidden;
                    scroll-behavior: smooth;
                }
                
                body {
                    font-family: $fontStack;
                    line-height: 1.75;
                    color: #1e293b;
                    padding: 16px 20px 40px 20px;
                    margin: 0;
                    background: #ffffff;
                    font-size: ${(16f * fontScale.coerceIn(0.5f, 2f)).toInt()}px;
                }
                
                h1, h2, h3, h4, h5, h6 {
                    color: #0f172a;
                    font-weight: 700;
                    margin-top: 28px;
                    margin-bottom: 16px;
                    line-height: 1.3;
                }
                
                h1 {
                    font-size: 1.8em;
                    padding-bottom: 12px;
                    border-bottom: 3px solid #ec4899;
                }
                
                h2 {
                    font-size: 1.5em;
                    padding-bottom: 8px;
                    border-bottom: 2px solid #f0f0f0;
                }
                
                h3 {
                    font-size: 1.3em;
                    color: #334155;
                }
                
                h4 {
                    font-size: 1.15em;
                    color: #475569;
                }
                
                p {
                    margin-bottom: 18px;
                    text-align: justify;
                    color: #334155;
                }
                
                strong {
                    font-weight: 700;
                    color: #0f172a;
                }
                
                em {
                    font-style: italic;
                    color: #475569;
                }
                
                code {
                    background: #f1f5f9;
                    padding: 2px 6px;
                    border-radius: 4px;
                    font-family: 'Courier New', monospace;
                    font-size: 0.9em;
                    color: #db2777;
                    border: 1px solid #e2e8f0;
                }
                
                pre {
                    background: #1e293b;
                    color: #e2e8f0;
                    padding: 16px;
                    border-radius: 8px;
                    overflow-x: auto;
                    margin: 20px 0;
                    line-height: 1.6;
                }
                
                pre code {
                    background: transparent;
                    color: #e2e8f0;
                    padding: 0;
                    border: none;
                    font-size: 0.9em;
                }
                
                blockquote {
                    background: #fef3c7;
                    border-left: 5px solid #f59e0b;
                    padding: 14px 18px;
                    margin: 24px 0;
                    border-radius: 0 8px 8px 0;
                    font-style: italic;
                    color: #92400e;
                    box-shadow: 0 2px 4px rgba(0,0,0,0.05);
                }
                
                ul, ol {
                    padding-left: 24px;
                    margin-bottom: 20px;
                }
                
                ul {
                    list-style-type: disc;
                }
                
                ol {
                    list-style-type: decimal;
                }
                
                li {
                    margin-bottom: 10px;
                    padding-left: 4px;
                    line-height: 1.7;
                }
                
                li p {
                    margin: 0;
                    display: inline;
                }
                
                table {
                    width: 100%;
                    border-collapse: collapse;
                    margin: 24px 0;
                    border-radius: 8px;
                    overflow: hidden;
                    box-shadow: 0 2px 8px rgba(0,0,0,0.1);
                    font-size: 0.95em;
                }
                
                th {
                    background: linear-gradient(135deg, #ec4899 0%, #db2777 100%);
                    color: white;
                    text-align: left;
                    padding: 14px 12px;
                    font-weight: 600;
                    border-bottom: 2px solid #be185d;
                }
                
                td {
                    padding: 12px;
                    border-bottom: 1px solid #e2e8f0;
                    background: white;
                }
                
                tr:nth-child(even) td {
                    background: #f8fafc;
                }
                
                a {
                    color: #db2777;
                    text-decoration: none;
                    border-bottom: 1px solid #fbcfe8;
                    transition: all 0.2s;
                }
                
                a:hover {
                    color: #be185d;
                    border-bottom: 2px solid #be185d;
                }
                
                .bengali-text {
                    font-size: 1.05em;
                    word-wrap: break-word;
                    overflow-wrap: break-word;
                }
                
                /* Improve rendering on Android WebView */
                * {
                    -webkit-font-smoothing: antialiased;
                }
            </style>
            $scrollScript
        </head>
        <body>
            <div class="bengali-text">
                $htmlContent
            </div>
            $initialScrollScript
        </body>
        </html>
    """.trimIndent()

    // Remember the last loaded HTML to avoid reloading on recomposition.
    // This prevents the WebView from resetting on every scroll-induced recomposition.
    val lastLoadedHtml = remember { mutableStateOf("") }

    AndroidView(
        modifier = modifier,
        factory = { context ->
            android.util.Log.d("PremiumHtmlView", "Creating WebView factory")
            WebView(context).apply {
                android.util.Log.d("PremiumHtmlView", "Configuring WebView")
                
                // Force WebView to use MATCH_PARENT for both dimensions
                layoutParams = android.view.ViewGroup.LayoutParams(
                    android.view.ViewGroup.LayoutParams.MATCH_PARENT,
                    android.view.ViewGroup.LayoutParams.MATCH_PARENT
                )
                
                webViewClient = WebViewClient()

                // Add JavaScript interface for scroll tracking
                if (hasTracking) {
                    addJavascriptInterface(
                        ScrollBridge { y, max -> onScrollChanged?.invoke(y, max) },
                        "ProBookBridge"
                    )
                }

                // Disable nested scrolling for better performance
                isNestedScrollingEnabled = false
                overScrollMode = View.OVER_SCROLL_IF_CONTENT_SCROLLS
                
                // Enable smooth scrolling
                isVerticalScrollBarEnabled = true
                isHorizontalScrollBarEnabled = false
                settings.javaScriptEnabled = true
                settings.domStorageEnabled = true
                settings.loadWithOverviewMode = true
                settings.useWideViewPort = false
                settings.setSupportZoom(false)
                settings.displayZoomControls = false
                settings.cacheMode = WebSettings.LOAD_CACHE_ELSE_NETWORK
                settings.layoutAlgorithm = WebSettings.LayoutAlgorithm.NORMAL
                settings.defaultTextEncodingName = "utf-8"
                settings.loadsImagesAutomatically = true
                settings.blockNetworkImage = false
            }
        },
        update = { webView ->
            // Only reload HTML when the content actually changes
            if (styledHtml != lastLoadedHtml.value) {
                lastLoadedHtml.value = styledHtml
                android.util.Log.d("PremiumHtmlView", "Loading HTML into WebView, length: ${styledHtml.length}")
                webView.loadDataWithBaseURL(null, styledHtml, "text/html", "utf-8", null)
            }
        }
    )
}

/** Bridge class exposed to JavaScript as "ProBookBridge". */
private class ScrollBridge(
    private val onScroll: (scrollY: Int, maxScroll: Int) -> Unit
) {
    @JavascriptInterface
    fun onScroll(scrollY: Int, maxScroll: Int) {
        onScroll(scrollY, maxScroll)
    }
}
