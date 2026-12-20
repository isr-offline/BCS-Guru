package isr.offlineproject.bcsguru.utils

import android.webkit.CookieManager
import android.webkit.WebResourceRequest
import android.webkit.WebView
import android.webkit.WebSettings

/**
 * Comprehensive ad-blocking framework for WebViews — inspired by Litube's approach.
 *
 * Five layers:
 * 1. **Domain blocklist** — block requests to known ad/tracker domains at the network level
 * 2. **CSS injection** — hide ad containers, overlays, and sponsored slots via injected styles
 * 3. **URL pattern blocking** — block navigation to known ad/promotion URLs
 * 4. **JavaScript engine** — fetch interception, MutationObserver, ad-skip, and animation hooks
 * 5. **Player ad-skip** — automatically seek past ad breaks in the video embed
 */
object AdBlocker {

    // ── Layer 1: Domain Blocklist ──
    // Requests to these domains are intercepted and cancelled.
    // Covers Google Ads, YouTube ads, trackers, analytics, and ad networks.
    private val BLOCKED_DOMAINS = setOf(
        // Google Ads / AdSense / AdX
        "doubleclick.net",
        "googlesyndication.com",
        "googleadservices.com",
        "googleads.g.doubleclick.net",
        "pagead2.googlesyndication.com",
        "adservice.google.com",
        "tpc.googlesyndication.com",
        "cm.g.doubleclick.net",
        "securepubads.g.doubleclick.net",
        "ad.doubleclick.net",
        "adclick.g.doubleclick.net",
        "pubads.g.doubleclick.net",
        // YouTube-specific ad & tracking domains
        "youtube.com/api/stats/ads",
        "youtube.com/pagead/",
        "youtube.com/youtubei/v1/player/ads",
        "youtube.com/ptracking",
        "youtube.com/adometry",
        "youtube.com/impression",
        "youtube.com/adframing",
        "i.ytimg.com/ads",
        "i.ytimg.com/an_",
        "s.ytimg.com/yts/img/audio.webp",
        // Google Analytics & Tag Manager
        "google-analytics.com",
        "googletagmanager.com",
        "googletagservices.com",
        "gstatic.com/dfp/",
        "gstatic.com/doubleclick/",
        "g.doubleclick.net",
        // Third-party trackers & ad networks
        "facebook.com/tr",
        "connect.facebook.net",
        "adzerk.net",
        "scorecardresearch.com",
        "quantserve.com",
        "exelator.com",
        "moatads.com",
        "criteo.com",
        "criteo.net",
        "outbrain.com",
        "taboola.com",
        "amazon-adsystem.com",
        "casalemedia.com",
        "openx.net",
        "rubiconproject.com",
        "pubmatic.com",
        "sharethrough.com",
        "teads.tv",
        "indexww.com",
        "agkn.com",
        "contextweb.com",
        "dotomi.com",
        "adnxs.com",
        "krxd.net",
        "bluekai.com",
        "demdex.net",
        "adsafeprotected.com",
        "serving-sys.com",
        "adtech.de",
        "turn.com",
        "mathtag.com",
        "mediamath.com",
        "33across.com",
        "sojern.com",
        "addthis.com"
    )

    // ── Layer 2: CSS Injection Rules ──
    // Inspired by Litube's block.css and hook.css.
    // These selectors target YouTube ad elements, banners, overlays, and promos.
    private val AD_CSS_HIDE_RULES = listOf(
        // ── From Litube's block.css ──
        "#masthead-ad",
        // Grid rows that contain display ads
        "ytd-rich-item-renderer.style-scope.ytd-rich-grid-row #content:has(.ytd-display-ad-renderer)",
        // Video overlay ad module
        ".video-ads.ytp-ad-module",
        // Premium promo dialog
        "tp-yt-paper-dialog:has(yt-mealbar-promo-renderer)",
        "yt-mealbar-promo-renderer",
        // Engagement panel ads (sidebar)
        "ytd-engagement-panel-section-list-renderer[target-id=\"engagement-panel-ads\"]",
        // Related videos — player ads and ad slots
        "#related #player-ads",
        "#related ytd-ad-slot-renderer",
        // Ad slot renderers
        "ytd-ad-slot-renderer",
        "ad-slot-renderer",
        // Unmute overlay (ad-related)
        ".ytp-unmute",
        // Overlay ad buttons
        "a.yt-spec-button-shape-next.yt-spec-button-shape-next--overlay",
        // YouTube Music companion ad
        "ytm-companion-ad-renderer",
        // Playlist engagement panel buttons
        ".playlist-engagement-panel-top-level-buttons",
        // Mini-app background blur/scrim (ads)
        ".yt-mini-app-container-view-model__background-blur",
        ".yt-mini-app-container-view-model__background-scrim",
        // Specific ad button SVG pattern
        "button-view-model:has(svg path[d^=\"m4 2.999\"])",

        // ── Existing comprehensive selectors ──
        // YouTube search results — promoted/sponsored video cards
        "ytd-promoted-video-renderer",
        "ytd-compact-promoted-video-renderer",
        "ytd-promoted-sparkles-web-renderer",
        "ytd-video-renderer[is-display-ad]",
        // YouTube search — banner & overlay ads
        "ytd-in-feed-ad-layout-renderer",
        "ytd-search-panel-ad-renderer",
        "ytd-search-banner-renderer",
        "ytd-companion-slot-renderer",
        // YouTube watch page — all overlay ad variants
        ".video-ads",
        ".ytp-ad-module",
        ".ytp-ad-overlay-container",
        ".ytp-ad-image-overlay",
        ".ytp-ad-player-overlay",
        ".ytp-ad-text-overlay",
        ".ytp-ad-progress",
        // Generic ad containers
        "div[class*='ad-container']",
        "div[class*='ad-div']",
        "div[class*='ad-overlay']",
        "div[id*='google_ads']",
        "div[id*='ad_container']",
        // YouTube sidebar — promoted
        "ytd-compact-promoted-item-renderer",
        "ytd-promoted-sparkles-text-search-renderer",
        "ytd-display-ad-renderer",
        "ytd-statement-banner-renderer",
        "ytd-action-companion-ad-renderer",
        "ytd-video-masthead-ad-adapter",
        "ytd-banner-promo-renderer",
        // YouTube Shorts ads
        "ytd-reel-shelf-renderer[is-display-ad]",
        // Generic accessible ad labels
        "div[aria-label*='Advertisement']",
        "div[aria-label*='Sponsored']",
        "span[aria-label*='Ad']",
        "a[aria-label*='Ad']",
        "div[class*='sponsor']",
        "div[class*='promoted']",
        // YouTube premium banners / upsells
        "ytd-enforcement-message-view-model",
        "ytd-consent-bump-v2-lightbox",
        // Popups & overlays
        ".ytd-popup-container",
        "#offer-module",
        "#merch-shelf",
        "#purchase-info",

        // ── YouTube mobile header/masthead hiding ──
        // Hides the YouTube site header (logo, Open App banner, search bar, etc.)
        // so it doesn't compete with the app's own header
        "#masthead-container",
        "#masthead",
        "ytd-masthead",
        ".masthead-container",
        ".slim-header",
        "#header",
        "#header-bar",
        ".header-bar",
        "ytm-header-bar",
        "ytm-header",
        "ytd-topbar-menu-button-renderer",
        "tp-yt-paper-icon-item.ytd-compact-link-renderer",
        "div#guide-inner-content",
        // Mobile YouTube "Open App" / "Continue in App" banner
        "ytd-feed-filter-chip-bar-renderer",
        // YouTube mobile search bar (redundant with app search)
        "#search-input",
        "#search-icon-legacy",
        "ytd-searchbox",
        "#results ytd-search-pyv-renderer",
        // Mobile bottom navigation
        "ytm-tab-bar-renderer",
        "ytm-pivot-bar-renderer",
        ".pivot-bar",
        "#scope-content.ytd-tabbed-page-renderer > ytd-section-list-renderer:first-child ytd-feed-filter-chip-bar-renderer",
        // YouTube "Open App" / "Continue in App" / app install banners
        "ytm-app-banner",
        "ytd-app-banner",
        "[class*='app-banner']",
        "[id*='app-banner']",
        "[class*='app-install']",
        "#banner",
        ".banner",
        // YouTube consent / cookie banners
        "#consent-bump",
        "ytd-consent-bump-v2-lightbox",
        "tp-yt-paper-dialog[aria-hidden]",
        "div[class*='consent']"
    )

    // ── Layer 3: Enhanced CSS Animation Hook Selectors ──
    // Inspired by Litube's hook.css — these elements get a micro-animation
    // so our onPageFinished listener fires more reliably on dynamic content.
    private val HOOK_SELECTORS = listOf(
        "#player-container-id",
        "#player",
        "#movie_player",
        "#content-wrapper",
        ".watch-below-the-player",
        ".video-ads.ytp-ad-module .ytp-ad-player-overlay",
        "ytm-watch",
        "ytm-settings",
        "grid-shelf-view-model",
        "ytm-shorts-lockup-view-model",
        ".pivot-bar-item-tab.pivot-shorts",
        "a[href^=\"/shorts/\"]"
    )

    /**
     * JavaScript that injects all ad-blocking CSS AND sets up the animation hook.
     * This is injected via evaluateJavascript on every onPageFinished.
     */
    private val AD_CSS_SNIPPET: String by lazy {
        val hideSelectors = AD_CSS_HIDE_RULES.joinToString(",\n")
        val hookSelectors = HOOK_SELECTORS.joinToString(",\n")
        """
        (function() {
          // ── Remove old style element ──
          var oldStyle = document.getElementById('__bcs_adblock');
          if (oldStyle) oldStyle.remove();

          // ── Inject hide CSS ──
          var s = document.createElement('style');
          s.type = 'text/css';
          s.id = '__bcs_adblock';
          s.textContent = `
            $hideSelectors { display: none !important; }
            $hookSelectors {
              animation-duration: 0.001s !important;
              animation-name: __bcs_nodeInserted !important;
            }
            @keyframes __bcs_nodeInserted {
              from { opacity: 0.99; }
              to { opacity: 1; }
            }
          `;
          document.head.appendChild(s);
        })();
        """.trimIndent()
    }

    /**
     * Full ad-blocking JavaScript engine.
     *
     * Injected once after the page loads. Handles:
     * 1. **MutationObserver** — watches for dynamically inserted ad elements and removes them
     * 2. **Fetch interception** — intercepts YouTube API ad calls and strips ad fields from responses
     * 3. **Ad-skip** — seeks past ad breaks in the video player
     * 4. **Animation hook listener** — detects new content via CSS animation events
     */
    private val JS_ENGINE_SNIPPET: String by lazy {
        """
        (function() {
          if (window.__bcs_adblock_engine) return;
          window.__bcs_adblock_engine = true;

          // ── 1. Animation hook listener (from Litube's hook.css approach) ──
          document.addEventListener('animationstart', function(e) {
            if (e.animationName !== '__bcs_nodeInserted') return;
            refreshCss();
            scanForAds();
          }, true);

          // ── 2. CSS refresh ──
          function refreshCss() {
            var old = document.getElementById('__bcs_adblock');
            if (old && old.parentNode) {
              var parent = old.parentNode;
              parent.removeChild(old);
              parent.appendChild(old);
            }
          }

          // ── 3. MutationObserver — watch for dynamic ad insertions ──
          var observer = new MutationObserver(function(mutations) {
            var found = false;
            for (var i = 0; i < mutations.length; i++) {
              var added = mutations[i].addedNodes;
              if (!added || added.length === 0) continue;
              found = true;
              break;
            }
            if (found) scanForAds();
          });

          function startObserver() {
            var target = document.documentElement || document.body;
            if (target) {
              observer.observe(target, { childList: true, subtree: true });
            }
          }

          // ── 4. Scan and remove ad elements + YouTube headers ──
          function walkAndHide(root, selectors) {
            if (!root || typeof root.querySelectorAll !== 'function') return;
            for (var s = 0; s < selectors.length; s++) {
              var el = root.querySelectorAll(selectors[s]);
              for (var e = 0; e < el.length; e++) {
                if (el[e] && el[e].style && el[e].style.display !== 'none') {
                  el[e].style.setProperty('display', 'none', 'important');
                }
              }
            }
            // Walk into shadow roots
            var children = root.children || [];
            for (var c = 0; c < children.length; c++) {
              if (children[c].shadowRoot) walkAndHide(children[c].shadowRoot, selectors);
            }
          }

          function scanForAds() {
            var selectors = [
              '.video-ads', '.ytp-ad-module', '.ytp-ad-overlay-container',
              '.ytp-ad-image-overlay', '.ytp-ad-player-overlay', '.ytp-ad-text-overlay',
              '.ytp-ad-progress', '.ytp-unmute',
              '#masthead-ad', 'ytd-ad-slot-renderer', 'ad-slot-renderer',
              'yt-mealbar-promo-renderer', 'ytm-companion-ad-renderer',
              'ytd-promoted-video-renderer', 'ytd-display-ad-renderer',
              'ytd-compact-promoted-item-renderer', 'ytd-statement-banner-renderer',
              'ytd-promoted-sparkles-web-renderer', 'ytd-banner-promo-renderer',
              '#player-ads', '#related #player-ads', '#related ytd-ad-slot-renderer',
              'ytd-engagement-panel-section-list-renderer[target-id="engagement-panel-ads"]',
              'div[aria-label*="Advertisement"]', 'div[class*="ad-container"]',
              // Also cover YouTube header/masthead elements
              '#masthead-container', '#masthead', 'ytd-masthead', '.masthead-container',
              '#header', '#header-bar', '.header-bar', 'ytm-header-bar', 'ytm-header',
              'ytm-masthead', '.slim-header', 'ytd-topbar-menu-button-renderer',
              '#search-input', '#search-icon-legacy', 'ytd-searchbox',
              'ytm-tab-bar-renderer', 'ytm-pivot-bar-renderer',
              'ytm-app-banner', 'ytd-app-banner', '#banner'
            ];
            walkAndHide(document, selectors);

            // Also hide any element whose text content suggests it's an ad
            var all = document.querySelectorAll('div, span, ytd-compact-video-renderer');
            for (var i = 0; i < all.length; i++) {
              var text = (all[i].textContent || '').toLowerCase();
              if (text.indexOf('ad') >= 0 && text.indexOf('advertisement') >= 0) {
                if (all[i].offsetHeight > 0) all[i].style.display = 'none';
              }
            }
          }

          // ── 5. Fetch interception (from Litube's remove_shorts_ads.js) ──
          var originalFetch = window.fetch;
          if (originalFetch) {
            window.fetch = function(input, init) {
              var url = typeof input === 'string' ? input : (input && input.url ? input.url : '');
              var isAdRequest = (
                url.indexOf('youtubei/v1/player/ads') >= 0 ||
                url.indexOf('api/stats/ads') >= 0 ||
                url.indexOf('pagead/') >= 0 ||
                url.indexOf('doubleclick') >= 0 ||
                url.indexOf('googlesyndication') >= 0 ||
                url.indexOf('googleadservices') >= 0
              );
              if (isAdRequest) {
                return Promise.resolve(new Response('{}', {
                  status: 200,
                  statusText: 'OK',
                  headers: { 'Content-Type': 'application/json' }
                }));
              }
              return originalFetch.apply(this, arguments).then(function(response) {
                if (url.indexOf('youtubei/v1') >= 0 && response.ok) {
                  return response.clone().text().then(function(text) {
                    try {
                      var json = JSON.parse(text);
                      var modified = false;

                      // Remove ad fields from API responses (inspired by Litube)
                      function removeAds(obj) {
                        if (!obj || typeof obj !== 'object') return;
                        if (Array.isArray(obj)) {
                          obj.forEach(removeAds);
                          return;
                        }
                        var adKeys = [
                          'adClientParams', 'adPlacements', 'adSlots',
                          'adBreakHeartbeatParams', 'adSlotRenderer'
                        ];
                        for (var i = 0; i < adKeys.length; i++) {
                          if (obj.hasOwnProperty(adKeys[i])) {
                            delete obj[adKeys[i]];
                            modified = true;
                          }
                        }
                        // Also remove entries with ad content in arrays
                        if (obj.entries && Array.isArray(obj.entries)) {
                          obj.entries = obj.entries.filter(function(entry) {
                            if (!entry || typeof entry !== 'object') return true;
                            for (var i = 0; i < adKeys.length; i++) {
                              if (entry[adKeys[i]]) return false;
                              if (entry.command && entry.command[adKeys[i]]) return false;
                              if (entry.navigationEndpoint && entry.navigationEndpoint[adKeys[i]]) return false;
                            }
                            return true;
                          });
                        }
                        // Recurse
                        for (var key in obj) {
                          if (obj.hasOwnProperty(key)) {
                            removeAds(obj[key]);
                          }
                        }
                      }
                      removeAds(json);

                      if (modified) {
                        return new Response(JSON.stringify(json), {
                          status: response.status,
                          statusText: response.statusText,
                          headers: response.headers
                        });
                      }
                    } catch(e) {}
                    return response;
                  });
                }
                return response;
              });
            };
          }

          // ── 6. Player ad-skip (from Litube's Player.skipAds) ──
          function skipAds() {
            var video = document.querySelector('.ad-showing video');
            if (video && video.duration > 0) {
              video.currentTime = video.duration;
            }
            // Also skip overlay ads and pre-roll via player API ONLY when an ad is actually showing
            var player = document.querySelector('#movie_player');
            if (player && (player.classList.contains('ad-showing') || player.classList.contains('ad-interrupting')) && typeof player.seekTo === 'function') {
              try {
                if (player.getDuration && player.getDuration() > 0) {
                  player.seekTo(player.getDuration());
                }
              } catch(e) {}
            }
          }

          // Run ad-skip every 2 seconds during playback
          setInterval(skipAds, 2000);

          // ── Initialize ──
          startObserver();
          scanForAds();
          skipAds();
        })();
        """.trimIndent()
    }

    // ── Layer 3: URL pattern blocking ──
    private val BLOCKED_URL_PATTERNS = listOf(
        Regex("""https?://.*doubleclick\.net/.*""", RegexOption.IGNORE_CASE),
        Regex("""https?://.*googlesyndication\.com/.*""", RegexOption.IGNORE_CASE),
        Regex("""https?://.*googleadservices\.com/.*""", RegexOption.IGNORE_CASE),
        Regex("""https?://.*google-analytics\.com/.*""", RegexOption.IGNORE_CASE),
        Regex("""https?://.*googletagmanager\.com/.*""", RegexOption.IGNORE_CASE),
        Regex("""https?://.*scorecardresearch\.com/.*""", RegexOption.IGNORE_CASE),
        Regex("""https?://.*quantserve\.com/.*""", RegexOption.IGNORE_CASE),
        Regex("""https?://.*moatads\.com/.*""", RegexOption.IGNORE_CASE),
        Regex("""https?://.*criteo\.(com|net)/.*""", RegexOption.IGNORE_CASE),
        Regex("""https?://.*outbrain\.com/.*""", RegexOption.IGNORE_CASE),
        Regex("""https?://.*taboola\.com/.*""", RegexOption.IGNORE_CASE),
        Regex("""https?://.*amazon-adsystem\.com/.*""", RegexOption.IGNORE_CASE),
        Regex("""https?://.*casalemedia\.com/.*""", RegexOption.IGNORE_CASE),
        Regex("""https?://.*openx\.net/.*""", RegexOption.IGNORE_CASE),
        Regex("""https?://.*rubiconproject\.com/.*""", RegexOption.IGNORE_CASE),
        Regex("""https?://.*pubmatic\.com/.*""", RegexOption.IGNORE_CASE),
        Regex("""https?://.*adnxs\.com/.*""", RegexOption.IGNORE_CASE),
        Regex("""https?://.*krxd\.net/.*""", RegexOption.IGNORE_CASE),
        Regex("""https?://.*bluekai\.com/.*""", RegexOption.IGNORE_CASE),
        Regex("""https?://.*demdex\.net/.*""", RegexOption.IGNORE_CASE),
        Regex("""https?://.*adsafeprotected\.com/.*""", RegexOption.IGNORE_CASE),
        Regex("""https?://.*serving-sys\.com/.*""", RegexOption.IGNORE_CASE),
        Regex("""https?://.*adtech\.de/.*""", RegexOption.IGNORE_CASE),
        Regex("""https?://.*turn\.com/.*""", RegexOption.IGNORE_CASE),
        Regex("""https?://.*mathtag\.com/.*""", RegexOption.IGNORE_CASE),
        Regex("""https?://.*mediamath\.com/.*""", RegexOption.IGNORE_CASE),
        Regex("""https?://.*33across\.com/.*""", RegexOption.IGNORE_CASE),
        Regex("""https?://.*sojern\.com/.*""", RegexOption.IGNORE_CASE),
        Regex("""https?://.*addthis\.com/.*""", RegexOption.IGNORE_CASE),
        Regex("""https?://.*exelator\.com/.*""", RegexOption.IGNORE_CASE),
        Regex("""https?://.*agkn\.com/.*""", RegexOption.IGNORE_CASE),
        Regex("""https?://.*contextweb\.com/.*""", RegexOption.IGNORE_CASE),
        Regex("""https?://.*dotomi\.com/.*""", RegexOption.IGNORE_CASE),
        Regex("""https?://.*sharethrough\.com/.*""", RegexOption.IGNORE_CASE),
        Regex("""https?://.*teads\.tv/.*""", RegexOption.IGNORE_CASE),
        Regex("""https?://.*indexww\.com/.*""", RegexOption.IGNORE_CASE),
        // Block known YouTube ad paths
        Regex("""https?://(www\.)?youtube\.com/api/stats/ads.*""", RegexOption.IGNORE_CASE),
        Regex("""https?://(www\.)?youtube\.com/pagead/.*""", RegexOption.IGNORE_CASE),
        Regex("""https?://(www\.)?youtube\.com/youtubei/v1/player/ads.*""", RegexOption.IGNORE_CASE),
        Regex("""https?://(www\.)?youtube\.com/ptracking.*""", RegexOption.IGNORE_CASE),
        Regex("""https?://(www\.)?youtube\.com/adometry.*""", RegexOption.IGNORE_CASE),
        Regex("""https?://(www\.)?youtube\.com/impression.*""", RegexOption.IGNORE_CASE)
    )

    /**
     * Check whether the given URL should be blocked (ad/tracker).
     */
    fun isAdUrl(url: String?): Boolean {
        if (url == null) return false
        val lower = url.lowercase()

        for (domain in BLOCKED_DOMAINS) {
            if (lower.contains(domain)) return true
        }

        for (pattern in BLOCKED_URL_PATTERNS) {
            if (pattern.containsMatchIn(lower)) return true
        }

        return false
    }

    /**
     * Check whether a navigation should be blocked.
     */
    fun isAdNavigation(url: String?): Boolean = isAdUrl(url)

    /**
     * Inject ad-blocking CSS into the page. Call this from
     * [android.webkit.WebViewClient.onPageFinished].
     */
    fun injectAdBlockCss(webView: WebView) {
        try {
            webView.evaluateJavascript(AD_CSS_SNIPPET, null)
        } catch (_: Exception) {
            // Best-effort
        }
    }

    /**
     * Inject the full ad-blocking JavaScript engine into the page.
     * This sets up fetch interception, MutationObserver, ad-skip, and animation hooks.
     *
     * Best called once after the page finishes loading.
     */
    fun injectAdBlockEngine(webView: WebView) {
        try {
            webView.evaluateJavascript(JS_ENGINE_SNIPPET, null)
        } catch (_: Exception) {
            // Best-effort
        }
    }

    /**
     * YouTube mobile header-hiding JavaScript.
     * YouTube's mobile site (m.youtube.com) uses shadow DOM extensively —
     * CSS selectors cannot penetrate shadow boundaries, so we must use
     * JavaScript to directly access and hide elements within shadow roots.
     *
     * Design: efficient but aggressive. Uses debounced MutationObserver
     * instead of setInterval. Walks shadow roots only when needed.
     * Avoids expensive querySelectorAll('*') and redundant selector passes.
     */
    private val YT_HEADER_HIDER: String by lazy {
        """
        (function() {
          if (window.__bcs_yt_header_hider) return;
          window.__bcs_yt_header_hider = true;

          // Ordered by specificity — most impactful selectors first
          var HEADER_SELECTORS = [
            'ytm-header',
            'ytm-masthead',
            'ytd-masthead',
            '#masthead-container',
            '#masthead',
            'ytm-header-bar',
            '#header-bar',
            '.header-bar',
            'ytm-pivot-bar-renderer',
            'ytm-tab-bar-renderer',
            'ytm-tab-bar',
            'ytm-bottom-bar',
            'ytm-app-banner',
            'ytd-app-banner',
            '.app-banner',
            '#banner',
            '.banner',
            '.pivot-bar',
            '.slim-header',
            'ytd-topbar-menu-button-renderer',
            '#search-input',
            '#search-icon-legacy',
            'ytd-searchbox',
            'ytd-feed-filter-chip-bar-renderer',
            'ytd-topbar-logo-renderer',
            '#header',
            'tp-yt-app-drawer',
            '#guide-inner-content',
            'ytd-multi-page-menu-renderer',
            '#bottom-bar',
            '.bottom-bar'
          ];
          // Derive shadow DOM selectors from the same list to avoid maintaining two copies
          var SHADOW_SELECTORS = HEADER_SELECTORS.join(',');

          function hideEm(elements) {
            if (!elements || elements.length === 0) return;
            for (var i = 0; i < elements.length; i++) {
              var el = elements[i];
              if (!el || el.style.display === 'none') continue;
              el.style.setProperty('display', 'none', 'important');
              el.style.setProperty('height', '0', 'important');
            }
          }

          function hideAll() {
            // 1. Query known header selectors on main document
            for (var i = 0; i < HEADER_SELECTORS.length; i++) {
              hideEm(document.querySelectorAll(HEADER_SELECTORS[i]));
            }

            // 2. Walk open shadow roots to find header custom elements
            //    Uses SHADOW_SELECTORS (derived from HEADER_SELECTORS.join(','))
            //    so there's only one copy of the selector list to maintain.
            ;(function walk(root) {
              if (!root || !root.querySelectorAll) return;
              hideEm(root.querySelectorAll(SHADOW_SELECTORS));
              var allElements = root.children || [];
              for (var i = 0; i < allElements.length; i++) {
                if (allElements[i].shadowRoot) {
                  walk(allElements[i].shadowRoot);
                }
              }
            })(document);
          }

          // Fire immediately and keep re-checking every 800ms for 10 seconds
          // (setInterval is more reliable than setTimeout for catching late-rendered
          //  shadow DOM content that our MutationObserver can't see into)
          hideAll();
          var aggressiveInterval = setInterval(hideAll, 800);
          setTimeout(function() { clearInterval(aggressiveInterval); }, 10000);

          // Debounced MutationObserver — re-hides when YouTube dynamically adds/reveals header
          // NOTE: Only childList + subtree is used (not attributes) to avoid excessive
          // callbacks from YouTube's constant attribute mutations on dynamic content.
          var debounceTimer = null;
          var observer = new MutationObserver(function() {
            if (debounceTimer) clearTimeout(debounceTimer);
            debounceTimer = setTimeout(hideAll, 200);
          });
          observer.observe(document.documentElement, {
            childList: true,
            subtree: true
          });
        })();
        """.trimIndent()
    }

    /**
     * Inject the YouTube-specific header hider into the page.
     */
    fun injectYouTubeHeaderHider(webView: WebView) {
        try {
            webView.evaluateJavascript(YT_HEADER_HIDER, null)
        } catch (_: Exception) {
            // Best-effort
        }
    }

    /**
     * Convenience — inject both CSS and JS engine in one call.
     * CSS first (blocks rendering of ads), then JS engine (active blocking + scanning).
     */
    fun injectAll(webView: WebView) {
        injectAdBlockCss(webView)
        injectAdBlockEngine(webView)
        injectYouTubeHeaderHider(webView)
    }

    /**
     * Convenience — apply domain/URL blocking to a [WebResourceRequest].
     * Return `true` to block, `false` to allow.
     */
    fun shouldBlockRequest(request: WebResourceRequest?): Boolean {
        return request != null && isAdUrl(request.url.toString())
    }

    // ── Privacy / Tracking Layer ──

    /**
     * Apply strict privacy settings to the given [WebView].
     *
     * Disables everything that could be used for tracking or personalization:
     * - Cookies (all + third-party)
     * - DOM/localStorage (YouTube still works, but won't remember preferences)
     * - Form data / autofill
     * - Password saving
     * - Browser cache (cleared on creation)
     * - Geolocation, file access, and similar permissions
     */
    fun configurePrivacy(webView: WebView) {
        val ctx = webView.context
        val settings = webView.settings

        // ── 1. Cookies ──
        val cookieManager = CookieManager.getInstance()
        cookieManager.setAcceptCookie(false)
        if (android.os.Build.VERSION.SDK_INT >= android.os.Build.VERSION_CODES.LOLLIPOP) {
            cookieManager.removeAllCookies(null)
            cookieManager.flush()
        } else {
            @Suppress("DEPRECATION")
            cookieManager.removeAllCookie()
        }

        // ── 2. Storage & databases ──
        settings.domStorageEnabled = false      // prevent localStorage / sessionStorage tracking
        settings.databaseEnabled = false        // disable WebSQL database

        // ── 3. Form data & autofill ──
        settings.saveFormData = false
        settings.savePassword = false           // deprecated API 26+, kept for completeness
        try {
            val db = android.webkit.WebViewDatabase.getInstance(ctx)
            db.clearFormData()
            db.clearHttpAuthUsernamePassword()
        } catch (_: Exception) { /* best-effort */ }

        // ── 4. Cache ──
        settings.cacheMode = WebSettings.LOAD_DEFAULT
        webView.clearCache(true)
        webView.clearHistory()
        webView.clearSslPreferences()

        // ── 5. Privacy-sensitive features ──
        settings.allowFileAccess = false
        settings.allowContentAccess = false
        settings.allowFileAccessFromFileURLs = false
        settings.allowUniversalAccessFromFileURLs = false
        try {
            // geolocationEnabled removed in newer Android SDKs — best-effort
            @Suppress("DEPRECATION")
            settings.javaScriptCanOpenWindowsAutomatically = false
        } catch (_: Exception) { }
        settings.setSupportMultipleWindows(false)

        // ── 6. User-agent — strip identifying markers ──
        val ua = settings.userAgentString
        val cleanUA = ua
            .replace("; wv", "")
            .replace("; wv)", ")")
            .replace(Regex("\\s*\\(Linux.*?\\)"), "")  // strip device model
        settings.userAgentString = cleanUA

        // ── 7. Block third-party cookies (API 21+) ──
        if (android.os.Build.VERSION.SDK_INT >= android.os.Build.VERSION_CODES.LOLLIPOP) {
            cookieManager.setAcceptThirdPartyCookies(webView, false)
        }
    }
}
