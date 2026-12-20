package isr.offlineproject.bcsguru.ui.screens

import android.annotation.SuppressLint
import android.content.ClipData
import android.content.ClipboardManager
import android.content.Context
import android.graphics.Bitmap
import android.net.Uri
import android.os.Handler
import android.os.Looper
import android.view.ActionMode
import android.view.Menu
import android.view.MenuItem
import android.view.MotionEvent
import android.view.ViewGroup
import android.widget.Toast
import android.webkit.WebChromeClient
import android.webkit.WebView
import android.webkit.WebViewClient
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.text.selection.SelectionContainer
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.automirrored.filled.ArrowForward
import androidx.compose.material.icons.automirrored.filled.OpenInNew
import androidx.compose.material.icons.filled.*
import androidx.compose.material.icons.outlined.Report
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.viewinterop.AndroidView
import isr.offlineproject.bcsguru.data.AiAnswer
import isr.offlineproject.bcsguru.data.ArticleCandidate
import isr.offlineproject.bcsguru.data.FreeAiSearch
import isr.offlineproject.bcsguru.utils.NetworkGate
import isr.offlineproject.bcsguru.data.UserQuestionNoteStore
import isr.offlineproject.bcsguru.data.UserSettingsStore
import isr.offlineproject.bcsguru.data.WikiAnswerCache
import isr.offlineproject.bcsguru.data.normalizeWikiSlug
import org.json.JSONTokener
import isr.offlineproject.bcsguru.ui.theme.amoledAccent
import isr.offlineproject.bcsguru.ui.theme.amoledDivider
import kotlinx.coroutines.launch

// ── Browsing History Entry ──
data class WebHistoryEntry(val title: String, val url: String)

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun SearchWebSheet(
    query: String,
    browserQuery: String? = null,
    onDismiss: () -> Unit,
    questionId: String? = null,
    isProblematic: Boolean = false,
    isInSearchHistory: Boolean = false,
    onToggleProblematic: (() -> Unit)? = null,
    onAddToSearchHistory: (() -> Unit)? = null,
    onExplanationSaved: (() -> Unit)? = null
) {
    val sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true)
    var webView by remember { mutableStateOf<WebView?>(null) }
    var canGoBack by remember { mutableStateOf(false) }
    var canGoForward by remember { mutableStateOf(false) }
    var isLoading by remember { mutableStateOf(true) }
    var progress by remember { mutableIntStateOf(0) }

    // ── Wikipedia Answer mode ──
    var aiMode by remember { mutableStateOf(false) }         // true = Wikipedia tab, false = browser (default)
    var aiLoading by remember { mutableStateOf(false) }
    var aiAnswer by remember { mutableStateOf<AiAnswer?>(null) }
    var aiFailed by remember { mutableStateOf(false) }
    var aiFetched by remember { mutableStateOf(false) }
    var loadingCandidate by remember { mutableStateOf<String?>(null) }
    var isSavedAnswer by remember { mutableStateOf(false) }

    val scope = rememberCoroutineScope()
    val context = LocalContext.current

    // Host for the auto-save confirm snackbar — carries the Undo action so a
    // mistaken selection can be reverted in one tap.
    val snackbarHostState = remember { SnackbarHostState() }

    // Whether selecting text in the browser auto-saves it as the explanation
    // (user toggle in Settings, read once when the sheet opens; defaults ON).
    val autoSaveExplanation = remember { UserSettingsStore.autoSaveExplanationEnabled(context) }

    // Per-question cache key so re-opening the same question shows the answer instantly.
    remember { WikiAnswerCache.init(context) }
    val cacheKey = remember(questionId, query) { WikiAnswerCache.cacheKey(questionId, query) }

    fun fetchAiAnswer() {
        scope.launch {
            aiLoading = true
            aiFailed = false

            // Previously "no answer" → show the not-found state instantly.
            if (WikiAnswerCache.isNotFound(cacheKey)) {
                aiAnswer = null
                aiLoading = false
                aiFailed = true
                aiFetched = true
                isSavedAnswer = false
                return@launch
            }

            // Cache hit → show instantly, no network call.
            val cached = WikiAnswerCache.get(cacheKey)
            if (cached != null) {
                aiAnswer = cached
                aiLoading = false
                aiFetched = true
                isSavedAnswer = WikiAnswerCache.isSaved(cacheKey)
                return@launch
            }

            val result = FreeAiSearch.search(query)
            aiAnswer = result
            aiLoading = false
            aiFailed = !result.hasContent
            aiFetched = true
            if (result.hasContent) {
                val wasSaved = WikiAnswerCache.isSaved(cacheKey)
                isSavedAnswer = wasSaved
                WikiAnswerCache.put(cacheKey, result, saved = wasSaved, query = query)
            } else {
                WikiAnswerCache.markNotFound(cacheKey)
            }
        }
    }

    // Fetch the Wikipedia answer lazily — only the first time the user opens that tab.
    LaunchedEffect(aiMode) {
        if (aiMode && !aiFetched) fetchAiAnswer()
    }

    // Swap the answer to a different article picked from the candidates list.
    fun loadCandidate(candidate: ArticleCandidate) {
        val language = aiAnswer?.sourceLanguage ?: "bn"
        scope.launch {
            loadingCandidate = candidate.title
            val result = FreeAiSearch.summaryFor(candidate.title, language)
            if (result != null) {
                // Keep the alternate list so the user can keep picking articles.
                val updated = result.copy(candidates = aiAnswer?.candidates.orEmpty())
                aiAnswer = updated
                WikiAnswerCache.put(cacheKey, updated, saved = isSavedAnswer, query = query)
            }
            loadingCandidate = null
        }
    }

    // Permanently save (or un-save) the current answer for this question.
    fun toggleSave() {
        if (loadingCandidate != null) return   // don't persist a stale answer mid-swap
        val answer = aiAnswer ?: return
        if (!answer.hasContent) return
        scope.launch {
            val newSaved = !isSavedAnswer
            WikiAnswerCache.put(cacheKey, answer, saved = newSaved, query = query)
            isSavedAnswer = newSaved
            Toast.makeText(
                context,
                if (newSaved) "উইকিপিডিয়া উত্তর সংরক্ষণ করা হয়েছে" else "সংরক্ষণ সরানো হয়েছে",
                Toast.LENGTH_SHORT
            ).show()
        }
    }

    fun copyToClipboard(text: String) {
        val cm = context.getSystemService(Context.CLIPBOARD_SERVICE) as ClipboardManager
        cm.setPrimaryClip(ClipData.newPlainText("উইকিপিডিয়া উত্তর", text))
    }

    // Saves selected browser text as the user's own explanation for this question.
    // Stored in the user store keyed by question id — the main question database
    // is never touched. Callers bump their note version to re-render the note.
    //
    // When [isAuto] is true (the auto-save-on-select path) a snackbar with an
    // Undo action is shown instead of a plain toast: a mistaken selection can be
    // reverted in one tap, restoring the previous explanation (or removing the
    // note if there was none). Manual saves keep the plain confirm toast.
    fun saveSelectionAsExplanation(text: String, isAuto: Boolean) {
        val qid = questionId
        if (qid.isNullOrBlank() || text.isBlank()) return
        // Snapshot BEFORE saving so Undo can restore exactly what was there.
        val previous = if (isAuto) UserQuestionNoteStore.get(context, qid) else null
        UserQuestionNoteStore.save(context, qid, text)
        onExplanationSaved?.invoke()
        if (isAuto) {
            scope.launch {
                val result = snackbarHostState.showSnackbar(
                    message = "ব্যাখ্যা হিসেবে সংরক্ষণ করা হয়েছে",
                    actionLabel = "পূর্বাবস্থায় ফেরান",
                    duration = SnackbarDuration.Long
                )
                if (result == SnackbarResult.ActionPerformed) {
                    if (previous != null) {
                        UserQuestionNoteStore.save(context, qid, previous)
                    } else {
                        UserQuestionNoteStore.remove(context, qid)
                    }
                    onExplanationSaved?.invoke()
                }
            }
        } else {
            Toast.makeText(
                context,
                "ব্যাখ্যা হিসেবে সংরক্ষণ করা হয়েছে",
                Toast.LENGTH_SHORT
            ).show()
        }
    }

    // ── Browsing History ──
    val historyEntries = remember { mutableStateListOf<WebHistoryEntry>() }
    var showHistory by remember { mutableStateOf(false) }
    var problematicUrls by remember { mutableStateOf(setOf<String>()) }

    val learningEngine = remember { UserSettingsStore.getEffectiveLearningSearchEngine(context) }
    val encodedQuery = Uri.encode(browserQuery ?: query)
    val searchUrl = remember(learningEngine, query, browserQuery) {
        when (learningEngine) {
            "bing" -> "https://www.bing.com/search?q=$encodedQuery"
            "duckduckgo" -> "https://duckduckgo.com/?q=$encodedQuery"
            "brave" -> "https://search.brave.com/search?q=$encodedQuery"
            "perplexity" -> "https://www.perplexity.ai/search?q=$encodedQuery"
            else -> "https://www.google.com/search?q=$encodedQuery"
        }
    }

    ModalBottomSheet(
        onDismissRequest = onDismiss,
        sheetState = sheetState,
        shape = RoundedCornerShape(topStart = 20.dp, topEnd = 20.dp),
        containerColor = MaterialTheme.colorScheme.surface,
        tonalElevation = 0.dp,
        dragHandle = null
    ) {
        Column(modifier = Modifier.fillMaxSize().heightIn(min = 400.dp, max = 700.dp)) {
            // ── Header Bar ──
            Surface(
                color = MaterialTheme.colorScheme.surface,
                shadowElevation = 4.dp
            ) {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 8.dp, vertical = 4.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    // Close
                    IconButton(onClick = onDismiss, modifier = Modifier.size(36.dp)) {
                        Icon(Icons.Default.Close, "Close", modifier = Modifier.size(20.dp))
                    }

                    // Back
                    IconButton(
                        onClick = { webView?.goBack() },
                        enabled = canGoBack && !aiMode,
                        modifier = Modifier.size(36.dp)
                    ) {
                        Icon(Icons.AutoMirrored.Filled.ArrowBack, "Back", modifier = Modifier.size(20.dp),
                            tint = if (canGoBack && !aiMode) MaterialTheme.colorScheme.onSurface else Color.Gray)
                    }

                    // Forward
                    IconButton(
                        onClick = { webView?.goForward() },
                        enabled = canGoForward && !aiMode,
                        modifier = Modifier.size(36.dp)
                    ) {
                        Icon(Icons.AutoMirrored.Filled.ArrowForward, "Forward", modifier = Modifier.size(20.dp),
                            tint = if (canGoForward && !aiMode) MaterialTheme.colorScheme.onSurface else Color.Gray)
                    }

                    // Title / URL
                    Column(modifier = Modifier.weight(1f).padding(horizontal = 4.dp)) {
                        val engineTitle = when (learningEngine) {
                            "bing" -> "Bing সার্চ"
                            "duckduckgo" -> "DuckDuckGo সার্চ"
                            "brave" -> "Brave সার্চ"
                            "perplexity" -> "Perplexity সার্চ"
                            else -> "ওয়েব সার্চ"
                        }
                        Text(
                            text = if (aiMode) "উইকিপিডিয়া" else engineTitle,
                            fontSize = 14.sp,
                            fontWeight = FontWeight.Bold,
                            color = MaterialTheme.colorScheme.onSurface,
                            maxLines = 1
                        )
                        Text(
                            text = if (aiLoading) "উত্তর তৈরি হচ্ছে..." else query.take(40) + if (query.length > 40) "..." else "",
                            fontSize = 11.sp,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                            maxLines = 1
                        )
                    }

                    // ── History Button ──
                    IconButton(
                        onClick = { showHistory = !showHistory },
                        modifier = Modifier.size(36.dp)
                    ) {
                        Icon(
                            Icons.Default.History,
                            "History",
                            modifier = Modifier.size(20.dp),
                            tint = if (showHistory || historyEntries.isNotEmpty())
                                amoledAccent(Color(0xFF6366F1)) else MaterialTheme.colorScheme.onSurface
                        )
                    }

                    // ── Mark as Search (save original question to search history) ──
                    if (questionId != null && onAddToSearchHistory != null) {
                        IconButton(
                            onClick = onAddToSearchHistory,
                            modifier = Modifier.size(36.dp)
                        ) {
                            Icon(
                                if (isInSearchHistory) Icons.Filled.Bookmark else Icons.Default.BookmarkBorder,
                                "সার্চ ইতিহাসে সংরক্ষণ",
                                modifier = Modifier.size(20.dp),
                                tint = if (isInSearchHistory) amoledAccent(Color(0xFF6366F1)) else Color(0xFF9CA3AF)
                            )
                        }
                    }

                    // ── Save Wiki Answer (permanent) ──
                    if (aiMode && (aiAnswer?.hasContent == true)) {
                        IconButton(
                            onClick = { toggleSave() },
                            enabled = loadingCandidate == null,
                            modifier = Modifier.size(36.dp)
                        ) {
                            Icon(
                                if (isSavedAnswer) Icons.Filled.Bookmark else Icons.Default.BookmarkBorder,
                                if (isSavedAnswer) "সংরক্ষণ সরান" else "উইকিপিডিয়া উত্তর সংরক্ষণ",
                                modifier = Modifier.size(20.dp),
                                tint = if (isSavedAnswer) amoledAccent(Color(0xFF10B981)) else Color(0xFF9CA3AF)
                            )
                        }
                    }

                    // ── Mark as Problematic ──
                    if (questionId != null && onToggleProblematic != null) {
                        IconButton(
                            onClick = onToggleProblematic,
                            modifier = Modifier.size(36.dp)
                        ) {
                            Icon(
                                if (isProblematic) Icons.Filled.Report else Icons.Outlined.Report,
                                "সমস্যাযুক্ত",
                                modifier = Modifier.size(20.dp),
                                tint = if (isProblematic) amoledAccent(Color(0xFFEF4444)) else Color(0xFF9CA3AF)
                            )
                        }
                    }

                    // Refresh (reload browser, or re-fetch AI answer)
                    IconButton(
                        onClick = { if (aiMode) fetchAiAnswer() else webView?.reload() },
                        modifier = Modifier.size(36.dp)
                    ) {
                        Icon(Icons.Default.Refresh, "Refresh", modifier = Modifier.size(20.dp))
                    }
                }
            }

            // ── Tab Switcher: ব্রাউজার (default) | উইকিপিডিয়া ──
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 12.dp, vertical = 6.dp),
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                SearchTabChip(
                    label = "ব্রাউজার",
                    icon = { Icon(Icons.Default.Public, null, modifier = Modifier.size(15.dp)) },
                    active = !aiMode,
                    accent = MaterialTheme.colorScheme.primary,
                    modifier = Modifier.weight(1f)
                ) { aiMode = false; if (isLoading) isLoading = false }
                SearchTabChip(
                    label = "উইকিপিডিয়া",
                    icon = { Icon(Icons.Filled.AutoStories, null, modifier = Modifier.size(15.dp)) },
                    active = aiMode,
                    accent = Color(0xFF6366F1),
                    modifier = Modifier.weight(1f)
                ) { aiMode = true }
            }

            // ── Progress Bar (browser only) ──
            if (isLoading && !aiMode) {
                LinearProgressIndicator(
                    progress = { progress / 100f },
                    modifier = Modifier.fillMaxWidth().height(3.dp),
                    color = amoledAccent(Color(0xFF6366F1)),
                    trackColor = Color.Transparent
                )
            }

            // ── History Panel ──
            if (showHistory && historyEntries.isNotEmpty()) {
                HistoryPanel(
                    entries = historyEntries,
                    currentUrl = webView?.url ?: "",
                    problematicUrls = problematicUrls,
                    onEntryClick = { entry ->
                        if (!NetworkGate.isBlocked()) webView?.loadUrl(entry.url)
                        showHistory = false
                    },
                    onToggleProblematicUrl = { url ->
                        problematicUrls = if (problematicUrls.contains(url))
                            problematicUrls - url
                        else
                            problematicUrls + url
                    },
                    onClearAll = {
                        historyEntries.clear()
                        problematicUrls = emptySet()
                        showHistory = false
                    },
                    onClose = { showHistory = false }
                )
            }

            // ── Content ──
            // The WebView stays composed at all times so the browser session (history,
            // back/forward) survives tab switches; the AI answer panel overlays it.
            Box(modifier = Modifier.fillMaxWidth().weight(1f)) {
                AndroidView(
                    factory = { ctx ->
                        try {
                            SheetScrollingWebView(
                                ctx,
                                autoSaveEnabled = autoSaveExplanation,
                                onSaveSelection = if (questionId != null)
                                    { selected, isAuto -> saveSelectionAsExplanation(selected, isAuto) }
                                else null
                            ).apply {
                                layoutParams = ViewGroup.LayoutParams(
                                    ViewGroup.LayoutParams.MATCH_PARENT,
                                    ViewGroup.LayoutParams.MATCH_PARENT
                                )
                                settings.javaScriptEnabled = true
                                settings.domStorageEnabled = true
                                settings.loadWithOverviewMode = true
                                settings.useWideViewPort = true
                                settings.builtInZoomControls = true
                                settings.displayZoomControls = false

                                webViewClient = object : WebViewClient() {
                                override fun shouldInterceptRequest(
                                    view: WebView?,
                                    request: android.webkit.WebResourceRequest?
                                ): android.webkit.WebResourceResponse? {
                                    // Network kill switch: refuse every request.
                                    if (NetworkGate.isBlocked()) return NetworkGate.blockedResponse()
                                    return super.shouldInterceptRequest(view, request)
                                }

                                override fun onPageStarted(view: WebView?, url: String?, favicon: Bitmap?) {
                                    isLoading = true
                                }

                                override fun onPageFinished(view: WebView?, url: String?) {
                                    isLoading = false
                                    canGoBack = view?.canGoBack() ?: false
                                    canGoForward = view?.canGoForward() ?: false
                                }

                                override fun doUpdateVisitedHistory(view: WebView?, url: String?, isReload: Boolean) {
                                    canGoBack = view?.canGoBack() ?: false
                                    canGoForward = view?.canGoForward() ?: false
                                    // Track page title and URL in our own history
                                    if (url != null && view != null) {
                                        val title = view.title ?: url
                                        // Avoid duplicating consecutive same URLs (e.g. on reload)
                                        if (historyEntries.isEmpty() || historyEntries.last().url != url) {
                                            historyEntries.add(WebHistoryEntry(title = title, url = url))
                                        }
                                    }
                                }
                            }

                            webChromeClient = object : WebChromeClient() {
                                override fun onProgressChanged(view: WebView?, newProgress: Int) {
                                    progress = newProgress
                                }
                                override fun onReceivedTitle(view: WebView?, title: String?) {
                                    super.onReceivedTitle(view, title)
                                    // Update the title of the latest history entry
                                    if (title != null && historyEntries.isNotEmpty()) {
                                        val last = historyEntries.lastIndex
                                        historyEntries[last] = historyEntries[last].copy(title = title)
                                    }
                                }
                            }

                            if (!NetworkGate.isBlocked()) loadUrl(searchUrl)
                            webView = this
                        }
                        } catch (_: Throwable) {
                            android.widget.TextView(ctx).apply {
                                text = "এই ডিভাইসে WebView উপলব্ধ নয় বা আপডেট হচ্ছে।"
                                gravity = android.view.Gravity.CENTER
                                setPadding(32, 32, 32, 32)
                            }
                        }
                    },
                    onRelease = { view -> (view as? WebView)?.destroy() },
                    modifier = Modifier.fillMaxSize()
                )

                if (aiMode) {
                    AiAnswerContent(
                        loading = aiLoading,
                        answer = aiAnswer,
                        failed = aiFailed,
                        query = query,
                        loadingCandidate = loadingCandidate,
                        onPickCandidate = { loadCandidate(it) },
                        modifier = Modifier.fillMaxSize(),
                        onCopy = { copyToClipboard(it) },
                        onOpenBrowser = { aiMode = false },
                        onOpenUrl = { url ->
                            if (!NetworkGate.isBlocked()) webView?.loadUrl(url)
                            aiMode = false
                        }
                    )
                }
            }

            // ── Auto-save confirm snackbar (with Undo action) ──
            SnackbarHost(
                hostState = snackbarHostState,
                modifier = Modifier.padding(horizontal = 8.dp)
            )
        }
    }
}

/**
 * WebView subclass used by the search sheet:
 *  - Blocks the parent scroll/gesture container from intercepting the page's
 *    vertical drags (the "barely scrolls 1-10px" symptom) — without this the
 *    bottom sheet's swipe gesture eats most of each scroll attempt.
 *  - Auto-saves the selected text as the user's own explanation: selecting text
 *    on a page immediately saves it (with a short debounce so handle-dragging
 *    settles on the final selection), no extra tap needed. Only selections of
 *    [MIN_AUTO_SAVE_LENGTH] characters or more auto-save — shorter ones are
 *    treated as accidental taps. The custom "ব্যাখ্যায় যোগ করুন" action-bar
 *    item is kept as a manual fallback/confirm and always saves.
 *    Auto-save can be turned off in Settings ([autoSaveEnabled]); the manual
 *    menu item then remains the only way to save a selection.
 *    Only active when a callback is provided ([onSaveSelection]); the callback
 *    receives the selected text plus an isAuto flag (true for auto-saves, so
 *    the caller can offer an Undo action on the confirm toast).
 */
private class SheetScrollingWebView(
    context: Context,
    private val autoSaveEnabled: Boolean = true,
    // text, isAuto — isAuto=true when the save came from the debounced auto-save
    // (so the caller can show an Undo action); false for the manual menu item.
    private val onSaveSelection: ((text: String, isAuto: Boolean) -> Unit)? = null
) : WebView(context) {

    private val SAVE_SELECTION_MENU_ID = 0x53455858 // arbitrary unique id

    // Selections shorter than this (in characters) are treated as accidental
    // taps — a single word shouldn't silently overwrite the explanation. Only
    // the AUTO save is gated by it; the manual menu item always saves.
    private val MIN_AUTO_SAVE_LENGTH = 20

    // Debounced auto-save: fires shortly after the selection settles so the
    // user's final (possibly handle-adjusted) selection is what gets saved.
    private val autoSaveHandler = Handler(Looper.getMainLooper())
    private var autoSaveRunnable: Runnable? = null
    private var lastAutoSavedText: String? = null

    // Cancel any pending auto-save when the view goes away, so the debounce
    // never runs `evaluateJavascript` on a detached/destroyed WebView (which
    // throws). The flag also guards the capture path itself.
    private var viewDetached = false

    override fun onAttachedToWindow() {
        super.onAttachedToWindow()
        viewDetached = false
    }

    override fun onDetachedFromWindow() {
        viewDetached = true
        autoSaveRunnable?.let { autoSaveHandler.removeCallbacks(it) }
        autoSaveRunnable = null
        super.onDetachedFromWindow()
    }

    override fun onTouchEvent(event: MotionEvent): Boolean {
        when (event.actionMasked) {
            MotionEvent.ACTION_DOWN ->
                parent?.requestDisallowInterceptTouchEvent(true)
            MotionEvent.ACTION_UP, MotionEvent.ACTION_CANCEL ->
                parent?.requestDisallowInterceptTouchEvent(false)
        }
        return super.onTouchEvent(event)
    }

    // ── custom text-selection action ─────────────────────────────────────────

    private fun wrapActionModeCallback(original: ActionMode.Callback): ActionMode.Callback =
        object : ActionMode.Callback {
            override fun onCreateActionMode(mode: ActionMode?, menu: Menu?): Boolean {
                val created = original.onCreateActionMode(mode, menu)
                if (onSaveSelection != null && menu != null) {
                    menu.add(
                        Menu.NONE,
                        SAVE_SELECTION_MENU_ID,
                        100,
                        "ব্যাখ্যায় যোগ করুন"
                    )
                    // Auto-save: the selection is complete by the time the action
                    // mode appears, so save it right away — nothing more to tap.
                    // Skipped when the user turned auto-save off in Settings.
                    if (autoSaveEnabled) scheduleAutoSave(150L)
                }
                return created
            }

            override fun onPrepareActionMode(mode: ActionMode?, menu: Menu?): Boolean {
                // Selection handles are being dragged — re-capture once the user
                // pauses, so the final (expanded/shrunk) selection is what saves.
                if (onSaveSelection != null && autoSaveEnabled) scheduleAutoSave(350L)
                return original.onPrepareActionMode(mode, menu)
            }

            override fun onActionItemClicked(mode: ActionMode?, item: MenuItem?): Boolean {
                if (item?.itemId == SAVE_SELECTION_MENU_ID) {
                    captureSelectionAndSave(auto = false)
                    mode?.finish()
                    return true
                }
                return original.onActionItemClicked(mode, item)
            }

            override fun onDestroyActionMode(mode: ActionMode?) {
                // Dedup should only suppress re-fires within one selection
                // gesture — reset it so selecting the same text again on
                // another page still saves (and confirms with a toast).
                lastAutoSavedText = null
                original.onDestroyActionMode(mode)
            }
        }

    /** Cancels any pending auto-save and (re)schedules one after [delayMs]. */
    private fun scheduleAutoSave(delayMs: Long) {
        if (onSaveSelection == null) return
        autoSaveRunnable?.let { autoSaveHandler.removeCallbacks(it) }
        val runnable = Runnable {
            autoSaveRunnable = null
            captureSelectionAndSave(auto = true)
        }
        autoSaveRunnable = runnable
        autoSaveHandler.postDelayed(runnable, delayMs)
    }

    private fun captureSelectionAndSave(auto: Boolean = false) {
        if (viewDetached) return  // evaluating JS on a detached WebView throws
        evaluateJavascript("(function(){return window.getSelection().toString();})()") { result ->
            val text = runCatching {
                // evaluateJavascript returns a JSON-encoded string.
                (JSONTokener(result).nextValue() as? String)?.trim().orEmpty()
            }.getOrDefault("")
            if (text.isNotBlank()) {
                // Don't re-save the exact same text (e.g. debounce re-fires or
                // the user taps the manual menu item again) — avoids double toasts.
                if (auto && text == lastAutoSavedText) return@evaluateJavascript
                // Skip accidental short selections (single words) — only the
                // auto-save is gated; the manual menu item still saves any length.
                if (auto && text.length < MIN_AUTO_SAVE_LENGTH) return@evaluateJavascript
                lastAutoSavedText = text
                onSaveSelection?.invoke(text, auto)
            }
        }
    }

    // Both entry points are needed: the two-arg (floating) variant is used on
    // API 23+, the single-arg one on older/legacy paths.
    @Suppress("DEPRECATION")
    override fun startActionMode(callback: ActionMode.Callback): ActionMode =
        super.startActionMode(wrapActionModeCallback(callback))

    override fun startActionMode(callback: ActionMode.Callback, type: Int): ActionMode =
        super.startActionMode(wrapActionModeCallback(callback), type)
}

// ── Tab chip ──
@Composable
private fun SearchTabChip(
    label: String,
    icon: @Composable () -> Unit,
    active: Boolean,
    accent: Color,
    modifier: Modifier = Modifier,
    onClick: () -> Unit
) {
    Surface(
        onClick = onClick,
        shape = RoundedCornerShape(10.dp),
        color = if (active) accent.copy(alpha = 0.12f) else MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.5f),
        modifier = modifier
    ) {
        Row(
            modifier = Modifier.padding(horizontal = 12.dp, vertical = 8.dp),
            horizontalArrangement = Arrangement.Center,
            verticalAlignment = Alignment.CenterVertically
        ) {
            icon()
            Spacer(Modifier.width(6.dp))
            Text(
                label,
                fontSize = 13.sp,
                fontWeight = FontWeight.SemiBold,
                color = if (active) accent else MaterialTheme.colorScheme.onSurfaceVariant
            )
        }
    }
}

// ── AI Answer content ──
@Composable
private fun AiAnswerContent(
    loading: Boolean,
    answer: AiAnswer?,
    failed: Boolean,
    query: String,
    loadingCandidate: String?,
    onPickCandidate: (ArticleCandidate) -> Unit,
    modifier: Modifier = Modifier,
    onCopy: (String) -> Unit,
    onOpenBrowser: () -> Unit,
    onOpenUrl: (String) -> Unit
) {
    Column(
        modifier = modifier
            .fillMaxWidth()
            .background(MaterialTheme.colorScheme.surface)  // cover the WebView underneath
            .verticalScroll(rememberScrollState())
            .padding(16.dp),
        verticalArrangement = Arrangement.spacedBy(14.dp)
    ) {
        when {
            loading -> {
                // ── Loading state ──
                Card(
                    modifier = Modifier.fillMaxWidth(),
                    shape = RoundedCornerShape(16.dp),
                    colors = CardDefaults.cardColors(
                        containerColor = Color(0xFF6366F1).copy(alpha = 0.08f)
                    )
                ) {
                    Column(
                        modifier = Modifier.fillMaxWidth().padding(20.dp),
                        horizontalAlignment = Alignment.CenterHorizontally
                    ) {
                        CircularProgressIndicator(
                            modifier = Modifier.size(32.dp),
                            color = Color(0xFF6366F1),
                            strokeWidth = 3.dp
                        )
                        Spacer(Modifier.height(12.dp))
                        Text(
                            "উইকিপিডিয়া খুঁজছে...",
                            fontSize = 14.sp,
                            fontWeight = FontWeight.SemiBold,
                            color = MaterialTheme.colorScheme.onSurface
                        )
                        Spacer(Modifier.height(4.dp))
                        Text(
                            "বিনামূল্যে, লগইন ছাড়াই উইকিপিডিয়া থেকে উত্তর",
                            fontSize = 12.sp,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                }
            }

            answer != null && answer.hasContent -> {
                // ── Source badge ──
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Icon(
                        Icons.Filled.AutoAwesome,
                        null,
                        modifier = Modifier.size(16.dp),
                        tint = Color(0xFF6366F1)
                    )
                    Spacer(Modifier.width(6.dp))
                    Text(
                        "উইকিপিডিয়া থেকে উত্তর",
                        fontSize = 13.sp,
                        fontWeight = FontWeight.Bold,
                        color = Color(0xFF6366F1)
                    )
                    Spacer(Modifier.weight(1f))
                    Surface(
                        shape = RoundedCornerShape(50),
                        color = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.6f)
                    ) {
                        Text(
                            "${answer.sourceName} · ${if (answer.sourceLanguage == "bn") "বাংলা" else "English"}",
                            fontSize = 11.sp,
                            fontWeight = FontWeight.Medium,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                            modifier = Modifier.padding(horizontal = 10.dp, vertical = 4.dp)
                        )
                    }
                }

                // ── Answer card ──
                Card(
                    modifier = Modifier.fillMaxWidth(),
                    shape = RoundedCornerShape(16.dp),
                    colors = CardDefaults.cardColors(
                        containerColor = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.35f)
                    )
                ) {
                    Column(modifier = Modifier.padding(16.dp)) {
                        Text(
                            answer.title,
                            fontSize = 16.sp,
                            fontWeight = FontWeight.Bold,
                            color = MaterialTheme.colorScheme.onSurface
                        )
                        Spacer(Modifier.height(4.dp))
                        Text(
                            "প্রশ্ন: $query",
                            fontSize = 12.sp,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                            maxLines = 2,
                            overflow = TextOverflow.Ellipsis
                        )
                        HorizontalDivider(
                            modifier = Modifier.padding(vertical = 10.dp),
                            color = amoledDivider(Color(0xFFE2E8F0)),
                            thickness = 0.5.dp
                        )
                        SelectionContainer {
                            Text(
                                answer.summary,
                                fontSize = 15.sp,
                                lineHeight = 24.sp,
                                color = MaterialTheme.colorScheme.onSurface
                            )
                        }

                        // ── Related links (only used by DuckDuckGo fallback answers) ──
                        if (answer.candidates.isEmpty() && answer.relatedLinks.isNotEmpty()) {
                            Spacer(Modifier.height(12.dp))
                            answer.relatedLinks.take(3).forEach { (name, url) ->
                                if (url.isNotBlank()) {
                                    Row(
                                        modifier = Modifier
                                            .fillMaxWidth()
                                            .clickable { onOpenUrl(url) }
                                            .padding(vertical = 6.dp),
                                        verticalAlignment = Alignment.CenterVertically
                                    ) {
                                        Icon(
                                            Icons.AutoMirrored.Filled.OpenInNew,
                                            null,
                                            modifier = Modifier.size(14.dp),
                                            tint = Color(0xFF6366F1)
                                        )
                                        Spacer(Modifier.width(6.dp))
                                        Text(
                                            name,
                                            fontSize = 12.5.sp,
                                            color = Color(0xFF6366F1),
                                            maxLines = 1,
                                            overflow = TextOverflow.Ellipsis,
                                            modifier = Modifier.weight(1f)
                                        )
                                    }
                                }
                            }
                        }

                        // ── Actions ──
                        Spacer(Modifier.height(12.dp))
                        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                            OutlinedButton(
                                onClick = { onCopy(answer.summary) },
                                modifier = Modifier.weight(1f),
                                shape = RoundedCornerShape(10.dp)
                            ) {
                                Icon(Icons.Default.CopyAll, null, modifier = Modifier.size(16.dp))
                                Spacer(Modifier.width(6.dp))
                                Text("কপি", fontSize = 13.sp)
                            }
                            if (answer.sourceUrl.isNotBlank()) {
                                Button(
                                    onClick = { onOpenUrl(answer.sourceUrl) },
                                    modifier = Modifier.weight(1f),
                                    shape = RoundedCornerShape(10.dp),
                                    colors = ButtonDefaults.buttonColors(
                                        containerColor = Color(0xFF6366F1)
                                    )
                                ) {
                                    Icon(Icons.AutoMirrored.Filled.OpenInNew, null, modifier = Modifier.size(16.dp))
                                    Spacer(Modifier.width(6.dp))
                                    Text("উৎস খুলুন", fontSize = 13.sp)
                                }
                            }
                        }
                        Spacer(Modifier.height(6.dp))
                        Text(
                            "উত্তরটি উইকিপিডিয়ার সারসংক্ষেপ; বিস্তারিত ও নির্ভুলতার জন্য উৎস পৃষ্ঠা দেখুন।",
                            fontSize = 11.sp,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                }

                // ── Alternate articles (pick a different search result) ──
                val alternates = answer.candidates.filter { it.url.isNotBlank() }
                if (alternates.isNotEmpty()) {
                    Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            Icon(
                                Icons.Filled.AutoStories,
                                null,
                                modifier = Modifier.size(16.dp),
                                tint = Color(0xFF6366F1)
                            )
                            Spacer(Modifier.width(6.dp))
                            Text(
                                "আরও ফলাফল",
                                fontSize = 13.sp,
                                fontWeight = FontWeight.Bold,
                                color = Color(0xFF6366F1)
                            )
                            Spacer(Modifier.weight(1f))
                            Text(
                                "${minOf(alternates.size, 8)}টি নিবন্ধ",
                                fontSize = 11.sp,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        }
                        Card(
                            modifier = Modifier.fillMaxWidth(),
                            shape = RoundedCornerShape(14.dp),
                            colors = CardDefaults.cardColors(
                                containerColor = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.35f)
                            )
                        ) {
                            Column {
                                alternates.take(8).forEachIndexed { index, candidate ->
                                    val isCurrent = answer.sourceUrl.isNotBlank() &&
                                        normalizeWikiSlug(candidate.url) == normalizeWikiSlug(answer.sourceUrl)
                                    val isLoadingThis = loadingCandidate == candidate.title
                                    Row(
                                        modifier = Modifier
                                            .fillMaxWidth()
                                            .clickable(enabled = !isLoadingThis && !isCurrent) {
                                                onPickCandidate(candidate)
                                            }
                                            .padding(horizontal = 12.dp, vertical = 10.dp),
                                        verticalAlignment = Alignment.CenterVertically
                                    ) {
                                        Text(
                                            "${index + 1}",
                                            fontSize = 11.sp,
                                            fontWeight = FontWeight.Bold,
                                            color = Color(0xFF6366F1).copy(alpha = 0.6f),
                                            modifier = Modifier.width(20.dp)
                                        )
                                        Column(modifier = Modifier.weight(1f)) {
                                            Text(
                                                candidate.title,
                                                fontSize = 13.5.sp,
                                                fontWeight = if (isCurrent) FontWeight.Bold else FontWeight.Medium,
                                                color = if (isCurrent) Color(0xFF6366F1)
                                                else MaterialTheme.colorScheme.onSurface,
                                                maxLines = 2,
                                                overflow = TextOverflow.Ellipsis
                                            )
                                            if (candidate.snippet.isNotBlank()) {
                                                Spacer(Modifier.height(2.dp))
                                                Text(
                                                    candidate.snippet,
                                                    fontSize = 11.5.sp,
                                                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                                                    maxLines = 2,
                                                    overflow = TextOverflow.Ellipsis
                                                )
                                            }
                                        }
                                        Spacer(Modifier.width(8.dp))
                                        when {
                                            isLoadingThis -> CircularProgressIndicator(
                                                modifier = Modifier.size(16.dp),
                                                strokeWidth = 2.dp,
                                                color = Color(0xFF6366F1)
                                            )
                                            isCurrent -> Icon(
                                                Icons.Filled.CheckCircle,
                                                null,
                                                modifier = Modifier.size(16.dp),
                                                tint = Color(0xFF6366F1)
                                            )
                                            else -> Icon(
                                                Icons.AutoMirrored.Filled.OpenInNew,
                                                null,
                                                modifier = Modifier.size(14.dp),
                                                tint = Color(0xFF6366F1).copy(alpha = 0.5f)
                                            )
                                        }
                                    }
                                    if (index < alternates.lastIndex) {
                                        HorizontalDivider(
                                            color = amoledDivider(Color(0xFFE2E8F0)),
                                            thickness = 0.5.dp,
                                            modifier = Modifier.padding(start = 32.dp)
                                        )
                                    }
                                }
                            }
                        }
                    }
                }
            }

            else -> {
                // ── Failed / no answer state ──
                Card(
                    modifier = Modifier.fillMaxWidth(),
                    shape = RoundedCornerShape(16.dp),
                    colors = CardDefaults.cardColors(
                        containerColor = MaterialTheme.colorScheme.errorContainer.copy(alpha = 0.4f)
                    )
                ) {
                    Column(
                        modifier = Modifier.fillMaxWidth().padding(20.dp),
                        horizontalAlignment = Alignment.CenterHorizontally
                    ) {
                        Icon(
                            Icons.Default.SearchOff,
                            null,
                            modifier = Modifier.size(36.dp),
                            tint = MaterialTheme.colorScheme.error
                        )
                        Spacer(Modifier.height(10.dp))
                        Text(
                            "উইকিপিডিয়ায় উত্তর পাওয়া যায়নি",
                            fontSize = 15.sp,
                            fontWeight = FontWeight.Bold,
                            color = MaterialTheme.colorScheme.onSurface
                        )
                        Spacer(Modifier.height(4.dp))
                        Text(
                            "এই প্রশ্নের জন্য উইকিপিডিয়ায় উত্তর পাওয়া যায়নি। পুনরায় চেষ্টা করুন, অথবা ব্রাউজার ট্যাবে গুগলে সার্চ করুন।",
                            fontSize = 12.5.sp,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                            textAlign = androidx.compose.ui.text.style.TextAlign.Center
                        )
                        Spacer(Modifier.height(12.dp))
                        Button(
                            onClick = onOpenBrowser,
                            shape = RoundedCornerShape(10.dp)
                        ) {
                            Icon(Icons.Default.Public, null, modifier = Modifier.size(16.dp))
                            Spacer(Modifier.width(6.dp))
                            Text("ব্রাউজারে সার্চ করুন", fontSize = 13.sp)
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun HistoryPanel(
    entries: List<WebHistoryEntry>,
    currentUrl: String,
    problematicUrls: Set<String> = emptySet(),
    onEntryClick: (WebHistoryEntry) -> Unit,
    onToggleProblematicUrl: ((String) -> Unit)? = null,
    onClearAll: () -> Unit,
    onClose: () -> Unit
) {
    Surface(
        color = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.5f),
        modifier = Modifier.fillMaxWidth()
    ) {
        Column(modifier = Modifier.padding(8.dp)) {
            // Header
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Icon(
                        Icons.Default.History,
                        null,
                        modifier = Modifier.size(16.dp),
                        tint = amoledAccent(Color(0xFF6366F1))
                    )
                    Spacer(Modifier.width(6.dp))
                    Text(
                        "ব্রাউজিং ইতিহাস (${entries.size})",
                        fontSize = 12.sp,
                        fontWeight = FontWeight.SemiBold,
                        color = amoledAccent(Color(0xFF6366F1))
                    )
                }
                Row {
                    TextButton(
                        onClick = onClearAll,
                        contentPadding = PaddingValues(horizontal = 8.dp, vertical = 0.dp)
                    ) {
                        Icon(Icons.Default.DeleteSweep, null, modifier = Modifier.size(14.dp))
                        Spacer(Modifier.width(4.dp))
                        Text("সাফ করুন", fontSize = 11.sp)
                    }
                    IconButton(onClick = onClose, modifier = Modifier.size(28.dp)) {
                        Icon(Icons.Default.Close, null, modifier = Modifier.size(16.dp))
                    }
                }
            }

            // Divider
            HorizontalDivider(
 color = amoledDivider(Color(0xFFE2E8F0)), thickness = 0.5.dp)

            // History List
            LazyColumn(
                modifier = Modifier
                    .fillMaxWidth()
                    .heightIn(max = 250.dp),
                verticalArrangement = Arrangement.spacedBy(2.dp)
            ) {
                itemsIndexed(entries) { index, entry ->
                    val isCurrent = entry.url == currentUrl
                    val isUrlProblematic = problematicUrls.contains(entry.url)
                    Surface(
                        onClick = { onEntryClick(entry) },
                        color = if (isCurrent) amoledAccent(Color(0xFF6366F1)).copy(alpha = 0.08f)
                                else Color.Transparent,
                        shape = RoundedCornerShape(8.dp)
                    ) {
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(horizontal = 8.dp, vertical = 8.dp),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            // Index number
                            Text(
                                text = "${index + 1}",
                                fontSize = 11.sp,
                                fontWeight = FontWeight.Bold,
                                color = amoledAccent(Color(0xFF6366F1)).copy(alpha = 0.6f),
                                modifier = Modifier.width(20.dp)
                            )

                            // Page info
                            Column(modifier = Modifier.weight(1f)) {
                                Text(
                                    text = entry.title,
                                    fontSize = 13.sp,
                                    fontWeight = if (isCurrent) FontWeight.Bold else FontWeight.Medium,
                                    color = MaterialTheme.colorScheme.onSurface,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis
                                )
                                Text(
                                    text = entry.url,
                                    fontSize = 10.sp,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis
                                )
                            }

                            // ── Problematic Toggle ──
                            if (onToggleProblematicUrl != null) {
                                IconButton(
                                    onClick = { onToggleProblematicUrl(entry.url) },
                                    modifier = Modifier.size(28.dp)
                                ) {
                                    Icon(
                                        if (isUrlProblematic) Icons.Filled.Report else Icons.Outlined.Report,
                                        if (isUrlProblematic) "সমস্যা সরান" else "সমস্যাযুক্ত",
                                        modifier = Modifier.size(16.dp),
                                        tint = if (isUrlProblematic) amoledAccent(Color(0xFFEF4444)) else Color(0xFF9CA3AF)
                                    )
                                }
                            }

                            // Active indicator / Open in new
                            if (isCurrent) {
                                Box(
                                    modifier = Modifier
                                        .size(8.dp)
                                        .background(amoledAccent(Color(0xFF6366F1)), RoundedCornerShape(4.dp))
                                )
                            } else {
                                Icon(
                                    Icons.AutoMirrored.Filled.OpenInNew,
                                    null,
                                    modifier = Modifier.size(14.dp),
                                    tint = amoledAccent(Color(0xFF6366F1)).copy(alpha = 0.4f)
                                )
                            }
                        }
                    }
                }
            }
        }
    }
}
