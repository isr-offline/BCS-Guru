package isr.offlineproject.bcsguru.ui.screens

import android.content.Intent
import android.net.Uri
import android.widget.Toast
import androidx.activity.compose.BackHandler
import androidx.compose.foundation.background
import androidx.compose.foundation.gestures.detectTapGestures
import androidx.compose.foundation.horizontalScroll
import androidx.compose.ui.draw.clip
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.rememberScrollState
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyListState
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.automirrored.filled.OpenInNew
import androidx.compose.material.icons.filled.AutoStories
import androidx.compose.material.icons.filled.Bookmark
import androidx.compose.material.icons.filled.BookmarkBorder
import androidx.compose.material.icons.filled.Check
import androidx.compose.material.icons.filled.ChevronRight
import androidx.compose.material.icons.filled.Copyright
import androidx.compose.material.icons.filled.Download
import androidx.compose.material.icons.filled.CopyAll
import androidx.compose.material.icons.filled.FormatListNumbered
import androidx.compose.material.icons.filled.KeyboardArrowDown
import androidx.compose.material.icons.filled.KeyboardArrowUp
import androidx.compose.material.icons.filled.Refresh
import androidx.compose.material.icons.filled.SearchOff
import androidx.compose.material.icons.filled.TextDecrease
import androidx.compose.material.icons.filled.TextIncrease
import androidx.compose.material.icons.filled.PhotoLibrary
import androidx.compose.material.icons.filled.PushPin
import androidx.compose.material.icons.filled.Stop
import androidx.compose.material.icons.filled.Translate
import androidx.compose.material.icons.filled.VolumeUp
import androidx.compose.material.icons.outlined.PushPin
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.text.SpanStyle
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.buildAnnotatedString
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextDecoration
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.foundation.clickable
import isr.offlineproject.bcsguru.data.ArticleCandidate
import isr.offlineproject.bcsguru.data.FreeAiSearch
import isr.offlineproject.bcsguru.data.SavedWikiArticleStore
import isr.offlineproject.bcsguru.data.TopicWikiDefaultStore
import isr.offlineproject.bcsguru.data.WikiArticle
import isr.offlineproject.bcsguru.data.WikiBlock
import isr.offlineproject.bcsguru.data.WikiImage
import isr.offlineproject.bcsguru.data.WikiSeg
import isr.offlineproject.bcsguru.data.WikiTable
import isr.offlineproject.bcsguru.data.segsText
import isr.offlineproject.bcsguru.ui.components.WordLookupSheet
import isr.offlineproject.bcsguru.service.TtsManager
import isr.offlineproject.bcsguru.ui.theme.amoledAccent
import isr.offlineproject.bcsguru.ui.theme.amoledDivider
import isr.offlineproject.bcsguru.viewmodel.MainScreen
import isr.offlineproject.bcsguru.viewmodel.QuestionViewModel
import kotlinx.coroutines.launch

/**
 * Full-screen Wikipedia reading view for the topic currently open in the
 * Learning screen. Fetches the FULL plain-text article (not just the summary)
 * and renders it as a comfortable reading experience.
 */
@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun WikiReadingScreen(viewModel: QuestionViewModel) {
    val uiState by viewModel.uiState.collectAsState()
    val topic = uiState.syllabusPath.lastOrNull() ?: ""
    val context = LocalContext.current
    val scope = rememberCoroutineScope()

    // Capture a pending saved article synchronously at composition (before any
    // LaunchedEffect clears it) so saved articles open with zero loading frame.
    val pendingArticle = remember { uiState.wikiArticleToOpen }
    var article by remember { mutableStateOf(pendingArticle) }
    var loading by remember { mutableStateOf(pendingArticle == null) }
    var failed by remember { mutableStateOf(false) }
    var fontSize by remember { mutableFloatStateOf(17f) }
    var loadingRelated by remember { mutableStateOf<String?>(null) }
    var isSavedArticle by remember { mutableStateOf(false) }
    var openedFromSavedList by remember { mutableStateOf(pendingArticle != null) }
    var showToc by remember { mutableStateOf(false) }
    var langMenuOpen by remember { mutableStateOf(false) }
    var switchingLanguage by remember { mutableStateOf(false) }
    var lookupWord by remember { mutableStateOf<String?>(null) }
    // End-matter sections (References / See also / …) are collapsed by default.
    var expandedSections by remember { mutableStateOf(setOf<String>()) }
    // Topic-default pin: whether the current article is the pinned default for
    // the topic, and which article the screen first showed (a later related/link
    // jump to a DIFFERENT article surfaces the "make default" banner).
    var isDefaultArticle by remember { mutableStateOf(false) }
    var originalTitle by remember { mutableStateOf(pendingArticle?.title) }
    // Whether the current article came from the saved store on disk instead of
    // the network — drives the "অফলাইন থেকে" badge and skips pointless image
    // prefetches (saved articles carry URL-only images, which can't load
    // offline anyway). Pending saved-article opens start offline-loaded.
    var loadedOffline by remember { mutableStateOf(pendingArticle != null) }
    // Reading-path history: every related/link/language jump pushes the current
    // article so Back retraces the path instead of dropping straight out to the
    // origin screen. Popped articles come from memory — instant, no re-fetch.
    val articleHistory = remember { mutableStateListOf<WikiArticle>() }
    // The offline-source flag for each history entry, parallel to articleHistory
    // — so Back restores the correct "অফলাইন থেকে" badge: popping back from a
    // network article to an offline-loaded one must show the badge again (and
    // vice versa). Every mutation of articleHistory keeps this list in sync.
    val offlineHistory = remember { mutableStateListOf<Boolean>() }
    val listState = rememberLazyListState()
    // Read-aloud (TTS) state for the top-bar speaker button.
    var speaking by remember { mutableStateOf(false) }

    fun toggleSection(key: String) {
        expandedSections =
            if (key in expandedSections) expandedSections - key else expandedSections + key
    }

    remember { SavedWikiArticleStore.init(context) }

    // Stop narration when this screen leaves composition (user navigates away).
    DisposableEffect(Unit) {
        onDispose { TtsManager.stop() }
    }
    // Stop narration when the user jumps to a different article mid-speech.
    LaunchedEffect(article?.url) {
        if (speaking) {
            TtsManager.stop()
            speaking = false
        }
    }

    // Unified body layout (paragraphs + inline images + tables) with heading
    // detection — one source of truth for BOTH the rendered article and the
    // table-of-contents indices, so a TOC tap always lands on the right section.
    val bodyItems = remember(article) {
        article?.let { buildBodyItems(it) } ?: emptyList()
    }
    // Extra LazyColumn items that sit between the header (index 0) and the body
    // — the "make default" banner and the photo-gallery strip — shift the
    // body's real indices, so the TOC must account for them or taps land one
    // item early. Gallery shows only for degraded (oversized) articles.
    val galleryShown = article?.let { it.body.isEmpty() && it.images.size > 1 } == true
    // "Make default" banner: only for topic opens (not the saved list), only
    // after the user navigated to a DIFFERENT article (usually the right one via
    // related/link), and only while the current article isn't already pinned.
    val showDefaultBanner = !openedFromSavedList && topic.isNotBlank() &&
        article?.let { it.title != originalTitle } == true && !isDefaultArticle
    val bodyOffset = 1 + (if (showDefaultBanner) 1 else 0) + (if (galleryShown) 1 else 0)
    // LazyColumn index = bodyOffset + position in bodyItems. Real heading levels
    // (2/3/4) drive TOC indentation. Headings inside a collapsible section map
    // to the section's own index (their rows live inside it) and carry the
    // section key so tapping expands it first. Repeated section names (e.g.
    // multiple "আরও দেখুন") are deduped keeping the first occurrence.
    val headings = remember(bodyItems, showDefaultBanner, galleryShown) {
        buildList {
            bodyItems.forEachIndexed { i, item ->
                when (item) {
                    is ReaderItem.Heading ->
                        add(TocEntry(i + bodyOffset, item.text, item.level, null))
                    is ReaderItem.Section -> {
                        // The section key is its bodyItems position so duplicate
                        // section names (two "Notes" etc.) expand independently.
                        val key = "s$i"
                        add(TocEntry(i + bodyOffset, item.heading.text, item.heading.level, key))
                        item.items.filterIsInstance<ReaderItem.Heading>().forEach { h ->
                            add(TocEntry(i + bodyOffset, h.text, h.level, key))
                        }
                    }
                    else -> Unit
                }
            }
        }.distinctBy { it.text }
    }

    // Warm the image cache for the just-loaded article so its lead + first
    // inline images render instantly (no loading placeholders) when the reader
    // switches to it. Runs in the background; skips already-cached URLs.
    fun prefetchArticleImages(a: WikiArticle) {
        val urls = a.images.take(3).map { it.url }.filter { it.isNotBlank() }
        if (urls.isNotEmpty()) scope.launch { prefetchImages(urls) }
    }

    // Topic resolution — offline first, network last:
    //   1) the pinned default's saved copy (by exact article title),
    //   2) any saved article matching this topic (normalized), then the network:
    //   3) the pinned default, 4) normal topic resolution.
    suspend fun loadForTopic(): WikiArticle? {
        // Read the pin once — every step below prefers it over the most recently
        // saved article, so a topic's default never loses to the last bookmark.
        val pinned = TopicWikiDefaultStore.get(context, topic)
        pinned?.let { (title, _) ->
            SavedWikiArticleStore.load(SavedWikiArticleStore.keyFor(title))?.let { a ->
                loadedOffline = true
                return a
            }
        }
        findSavedForTopic(topic, pinned?.first)?.let { a ->
            loadedOffline = true
            return a
        }
        loadedOffline = false
        pinned?.let { (title, language) ->
            FreeAiSearch.articleForTitle(title, language)?.let { return it }
            // Pinned default unavailable (deleted / offline) — say so instead of
            // silently showing the wrong auto-resolved article again.
            Toast.makeText(
                context,
                "ডিফল্ট আর্টিকেল লোড করা যায়নি — সাধারণভাবে খোলা হচ্ছে",
                Toast.LENGTH_SHORT
            ).show()
        }
        return FreeAiSearch.fullArticle(topic)
    }

    fun load() {
        scope.launch {
            loading = true
            failed = false
            article = null
            articleHistory.clear()
            offlineHistory.clear()
            loadedOffline = false
            article = if (topic.isBlank()) null else loadForTopic()
            // Skip the image prefetch for offline-loaded articles — their
            // images are URL-only and any fetch would just fail without a
            // network (they render from cache if viewed before).
            article?.takeIf { !loadedOffline }?.let { prefetchArticleImages(it) }
            originalTitle = article?.title
            loading = false
            failed = article == null
        }
    }

    // Pin / unpin the current article as this topic's default.
    fun toggleDefault() {
        val a = article ?: return
        if (topic.isBlank() || openedFromSavedList) return
        if (isDefaultArticle) {
            TopicWikiDefaultStore.remove(context, topic)
            isDefaultArticle = false
            Toast.makeText(context, "ডিফল্ট আর্টিকেল সরানো হয়েছে", Toast.LENGTH_SHORT).show()
        } else {
            TopicWikiDefaultStore.save(context, topic, a.title, a.language)
            isDefaultArticle = true
            Toast.makeText(context, "এই টপিকের জন্য ডিফল্ট আর্টিকেল সেট করা হয়েছে", Toast.LENGTH_SHORT).show()
        }
    }

    // Pop one step of the reading path (instant, from memory); returns whether
    // a step was popped — false means the path is exhausted.
    fun goBackInHistory(): Boolean {
        val prev = articleHistory.removeLastOrNull() ?: return false
        val prevOffline = offlineHistory.removeLastOrNull() ?: false
        article = prev
        loadedOffline = prevOffline
        return true
    }

    // Push the current article so Back can retrace the reading path. The stack
    // is capped so a long browsing session can't accumulate tens of MB of
    // article content in memory — the oldest step simply falls off.
    fun pushHistory(a: WikiArticle) {
        if (articleHistory.size >= 20) {
            articleHistory.removeAt(0)
            offlineHistory.removeAt(0)
        }
        articleHistory.add(a)
        // Capture the article's source so a later Back restores the badge too.
        offlineHistory.add(loadedOffline)
    }

    // Jump to a related article by its exact title (no topic resolution needed).
    fun loadArticle(title: String, language: String) {
        if (loadingRelated != null || switchingLanguage) return
        val pushed = article
        article?.let { pushHistory(it) }
        scope.launch {
            loadingRelated = title
            // Offline-first: a saved copy of this article loads instantly, so a
            // related/link jump works with no network at all.
            val saved = SavedWikiArticleStore.load(SavedWikiArticleStore.keyFor(title))
            val result = saved ?: FreeAiSearch.articleForTitle(title, language)
            // Only land on the result if the user hasn't already popped back
            // past this navigation (Back during the fetch). If they did, unwind
            // the push and discard the stale result instead of stranding them
            // on a new article with a broken history.
            if (result != null && pushed != null && articleHistory.lastOrNull() === pushed) {
                article = result
                // Jump should feel instant: pull the lead + inline images into
                // the cache while the reader renders. Skipped for disk-loaded
                // articles — URL-only images, no network to fetch them.
                loadedOffline = saved != null
                if (!loadedOffline) prefetchArticleImages(result)
            } else {
                // Undo the push ONLY if it's still on top — a Back press during
                // the fetch already popped it (goBackInHistory), and removing
                // again would drop an OLDER history entry.
                if (articleHistory.lastOrNull() === pushed) {
                    articleHistory.removeLastOrNull()
                    offlineHistory.removeLastOrNull()
                }
                if (result == null) {
                    Toast.makeText(context, "আর্টিকেল লোড করা যায়নি", Toast.LENGTH_SHORT).show()
                }
            }
            loadingRelated = null
        }
    }

    // Switch the reader between the Bengali and English version of the article.
    // A language switch is also a navigation step — Back restores the version
    // you were reading before (both copies live in memory, so it's instant).
    fun switchLanguage() {
        val a = article ?: return
        if (switchingLanguage || loadingRelated != null) return
        val target = if (a.language == "bn") "en" else "bn"
        article?.let { pushHistory(it) }
        scope.launch {
            switchingLanguage = true
            langMenuOpen = false
            val counterpart = FreeAiSearch.counterpartTitle(a.language, a.title)
            if (counterpart.isNullOrBlank()) {
                // Undo the push only if it's still on top (Back may have already
                // popped it mid-fetch) — and keep offlineHistory in sync.
                if (articleHistory.lastOrNull() === a) {
                    articleHistory.removeLastOrNull()
                    offlineHistory.removeLastOrNull()
                }
                switchingLanguage = false
                Toast.makeText(
                    context,
                    if (target == "bn") "এই আর্টিকেলের বাংলা সংস্করণ নেই" else "No Bangla version of this article",
                    Toast.LENGTH_SHORT
                ).show()
                return@launch
            }
            // Offline-first for the translated copy too, when it's saved.
            val saved = SavedWikiArticleStore.load(SavedWikiArticleStore.keyFor(counterpart))
            val result = saved ?: FreeAiSearch.articleForTitle(counterpart, target)
            switchingLanguage = false
            // Same race guard as loadArticle: if Back popped mid-switch, drop the
            // stale result instead of overriding the user's restored article.
            if (result != null && articleHistory.lastOrNull() === a) {
                article = result
                loadedOffline = saved != null
                if (!loadedOffline) prefetchArticleImages(result)
            } else {
                // Undo the push only if it's still on top (Back may have already
                // popped it mid-fetch — never remove an older entry).
                if (articleHistory.lastOrNull() === a) {
                    articleHistory.removeLastOrNull()
                    offlineHistory.removeLastOrNull()
                }
                if (result == null) {
                    Toast.makeText(context, "আর্টিকেল লোড করা যায়নি", Toast.LENGTH_SHORT).show()
                }
            }
        }
    }

    // Permanently save (or un-save) the current article.
    fun toggleSave() {
        val a = article ?: return
        if (!a.hasContent) return
        scope.launch {
            val key = SavedWikiArticleStore.keyFor(a.title)
            val newSaved = !isSavedArticle
            if (newSaved) {
                // Record the syllabus topic alongside so opening that topic
                // later can find this article offline (and the saved list shows
                // a meaningful "টপিক" label).
                SavedWikiArticleStore.save(key, topic.ifBlank { a.title }, a)
            } else {
                SavedWikiArticleStore.remove(key)
            }
            isSavedArticle = newSaved
            Toast.makeText(
                context,
                if (newSaved) "আর্টিকেল সংরক্ষণ করা হয়েছে" else "সংরক্ষণ সরানো হয়েছে",
                Toast.LENGTH_SHORT
            ).show()
        }
    }

    // On entry: clear the consumed pending article, or fetch by topic.
    LaunchedEffect(Unit) {
        if (pendingArticle != null) {
            viewModel.clearPendingWikiArticle()
        } else if (topic.isNotBlank()) {
            load()
        } else {
            loading = false
            failed = true
        }
    }

    // Best-effort self-heal: saved articles written before the spacing fix have
    // no body blocks (schema < 2), so they open as plain text without links.
    // Quietly re-fetch once to restore clickable links when online; the saved
    // plain text stays put if the fetch fails.
    LaunchedEffect(openedFromSavedList, pendingArticle?.title) {
        val a = pendingArticle
        if (openedFromSavedList && a != null && a.body.isEmpty() && a.hasContent) {
            val fresh = FreeAiSearch.articleForTitle(a.title, a.language.ifEmpty { "bn" })
            if (fresh != null) {
                article = fresh
                // The self-heal refetched the article from the network — drop
                // the offline badge so the UI reflects its real source.
                loadedOffline = false
            }
        }
    }

    // Track saved state whenever the article changes (incl. related jumps);
    // also close the table of contents and collapse sections so stale state
    // can't linger from the previous article.
    LaunchedEffect(article?.url) {
        val a = article
        showToc = false
        expandedSections = emptySet()
        if (a != null) {
            isSavedArticle = SavedWikiArticleStore.isSaved(SavedWikiArticleStore.keyFor(a.title))
            val pinned = if (!openedFromSavedList && topic.isNotBlank())
                TopicWikiDefaultStore.get(context, topic) else null
            isDefaultArticle = pinned != null && pinned.first == a.title && pinned.second == a.language
            listState.scrollToItem(0)
        }
    }

    // Back retraces the reading path first; only when the stack is empty does
    // it return to the screen this reader was opened from.
    BackHandler {
        if (!goBackInHistory()) {
            viewModel.navigateTo(if (openedFromSavedList) MainScreen.SAVED_WIKI else MainScreen.LEARNING)
        }
    }

    Scaffold(
        topBar = {
            TopAppBar(
                title = {
                    Column {
                        Text(
                            article?.title ?: topic,
                            maxLines = 1,
                            fontWeight = FontWeight.Bold,
                            fontSize = 16.sp
                        )
                        Text(
                            "উইকিপিডিয়া · পূর্ণ আর্টিকেল",
                            maxLines = 1,
                            fontSize = 11.sp,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                },
                navigationIcon = {
                    IconButton(
                        onClick = {
                            if (!goBackInHistory()) {
                                viewModel.navigateTo(
                                    if (openedFromSavedList) MainScreen.SAVED_WIKI else MainScreen.LEARNING
                                )
                            }
                        }
                    ) {
                        Icon(Icons.AutoMirrored.Filled.ArrowBack, contentDescription = "Back")
                    }
                },
                actions = {
                    // Read the article aloud (offline TTS — Bengali sherpa voice
                    // for bn articles, the device's default engine for English).
                    if (article != null) {
                        IconButton(
                            onClick = {
                                if (speaking) {
                                    TtsManager.stop()
                                    speaking = false
                                } else {
                                    val lang = article?.language?.takeIf { it == "en" } ?: "bn"
                                    when (TtsManager.speakChunked(
                                        context,
                                        articlePlainText(article!!),
                                        language = lang
                                    ) { speaking = false }) {
                                        TtsManager.SpeakResult.SPEAKING,
                                        TtsManager.SpeakResult.INITIALIZING -> speaking = true
                                        TtsManager.SpeakResult.NO_ENGINE ->
                                            Toast.makeText(context, "কোনো ভয়েস ইঞ্জিন পাওয়া যায়নি", Toast.LENGTH_SHORT).show()
                                    }
                                }
                            },
                            enabled = loadingRelated == null
                        ) {
                            Icon(
                                if (speaking) Icons.Default.Stop else Icons.Default.VolumeUp,
                                contentDescription = if (speaking) "পড়া থামান" else "আর্টিকেল পড়ে শোনান",
                                tint = if (speaking) amoledAccent(Color(0xFF10B981))
                                else MaterialTheme.colorScheme.onSurface
                            )
                        }
                    }
                    // Language switch: বাংলা <-> English version of this article
                    if (article != null && !switchingLanguage) {
                        Box {
                            IconButton(
                                onClick = { langMenuOpen = true },
                                enabled = loadingRelated == null
                            ) {
                                Icon(
                                    Icons.Default.Translate,
                                    "ভাষা পরিবর্তন",
                                    tint = MaterialTheme.colorScheme.onSurface
                                )
                            }
                            DropdownMenu(
                                expanded = langMenuOpen,
                                onDismissRequest = { langMenuOpen = false }
                            ) {
                                Text(
                                    "আর্টিকেলের ভাষা",
                                    fontSize = 12.sp,
                                    fontWeight = FontWeight.Bold,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                                    modifier = Modifier.padding(horizontal = 16.dp, vertical = 6.dp)
                                )
                                DropdownMenuItem(
                                    text = { Text("বাংলা", fontSize = 14.sp) },
                                    onClick = {
                                        if (article?.language != "bn") switchLanguage() else langMenuOpen = false
                                    },
                                    trailingIcon = {
                                        if (article?.language == "bn") {
                                            Icon(Icons.Default.Check, null, modifier = Modifier.size(16.dp), tint = amoledAccent(Color(0xFF10B981)))
                                        }
                                    }
                                )
                                DropdownMenuItem(
                                    text = { Text("English", fontSize = 14.sp) },
                                    onClick = {
                                        if (article?.language != "en") switchLanguage() else langMenuOpen = false
                                    },
                                    trailingIcon = {
                                        if (article?.language == "en") {
                                            Icon(Icons.Default.Check, null, modifier = Modifier.size(16.dp), tint = amoledAccent(Color(0xFF10B981)))
                                        }
                                    }
                                )
                            }
                        }
                    }
                    // Table of contents — jump to any section
                    if (headings.isNotEmpty()) {
                        IconButton(
                            onClick = { showToc = true },
                            enabled = loadingRelated == null
                        ) {
                            Icon(
                                Icons.Default.FormatListNumbered,
                                "সূচিপত্র",
                                tint = MaterialTheme.colorScheme.onSurface
                            )
                        }
                    }
                    // Make this article the topic's default (fixes wrong auto-resolution)
                    if (!openedFromSavedList && topic.isNotBlank() && article != null) {
                        IconButton(
                            onClick = { toggleDefault() },
                            enabled = loadingRelated == null
                        ) {
                            Icon(
                                if (isDefaultArticle) Icons.Filled.PushPin else Icons.Outlined.PushPin,
                                contentDescription = if (isDefaultArticle) "ডিফল্ট আর্টিকেল সরান" else "এই টপিকের ডিফল্ট আর্টিকেল করুন",
                                tint = if (isDefaultArticle) amoledAccent(Color(0xFF10B981))
                                else MaterialTheme.colorScheme.onSurface
                            )
                        }
                    }
                    // Save / un-save the article
                    if (article != null) {
                        IconButton(
                            onClick = { toggleSave() },
                            enabled = loadingRelated == null
                        ) {
                            Icon(
                                if (isSavedArticle) Icons.Filled.Bookmark else Icons.Default.BookmarkBorder,
                                contentDescription = if (isSavedArticle) "সংরক্ষণ সরান" else "আর্টিকেল সংরক্ষণ",
                                tint = if (isSavedArticle) amoledAccent(Color(0xFF10B981))
                                else MaterialTheme.colorScheme.onSurface
                            )
                        }
                    }
                    // Reading-mode font size controls
                    IconButton(
                        onClick = { fontSize = (fontSize - 1f).coerceAtLeast(13f) },
                        enabled = article != null
                    ) {
                        Icon(Icons.Default.TextDecrease, "ছোট ফন্ট", tint = MaterialTheme.colorScheme.onSurface)
                    }
                    Text(
                        "${fontSize.toInt()}",
                        fontSize = 12.sp,
                        fontWeight = FontWeight.SemiBold,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                    IconButton(
                        onClick = { fontSize = (fontSize + 1f).coerceAtMost(24f) },
                        enabled = article != null
                    ) {
                        Icon(Icons.Default.TextIncrease, "বড় ফন্ট", tint = MaterialTheme.colorScheme.onSurface)
                    }
                }
            )
        },
        floatingActionButton = {
            // Quick scroll controls for long articles (offset above the system
            // navigation bar so they never sit under the gesture pill).
            if (article != null) {
                Column(
                    modifier = Modifier.navigationBarsPadding(),
                    horizontalAlignment = Alignment.End,
                    verticalArrangement = Arrangement.spacedBy(12.dp)
                ) {
                    FloatingActionButton(
                        onClick = { scope.launch { listState.animateScrollToItem(0) } },
                        modifier = Modifier.size(46.dp),
                        shape = CircleShape,
                        containerColor = MaterialTheme.colorScheme.surface,
                        elevation = FloatingActionButtonDefaults.elevation(4.dp)
                    ) {
                        Icon(Icons.Default.KeyboardArrowUp, "উপরে যান", tint = Color(0xFF6366F1))
                    }
                    FloatingActionButton(
                        onClick = { scope.launch { listState.animateScrollToItem(Int.MAX_VALUE) } },
                        modifier = Modifier.size(46.dp),
                        shape = CircleShape,
                        containerColor = MaterialTheme.colorScheme.surface,
                        elevation = FloatingActionButtonDefaults.elevation(4.dp)
                    ) {
                        Icon(Icons.Default.KeyboardArrowDown, "নিচে যান", tint = Color(0xFF6366F1))
                    }
                }
            }
        }
    ) { padding ->
        Box(
            modifier = Modifier
                .fillMaxSize()
                .padding(padding)
                .background(MaterialTheme.colorScheme.background)
        ) {
            when {
                loading -> LoadingWikiCard()

                failed -> WikiErrorCard(
                    onRetry = { load() },
                    onOpenBrowser = {
                        try {
                            context.startActivity(Intent(Intent.ACTION_VIEW, Uri.parse("https://www.google.com/search?q=${Uri.encode(topic)}")))
                        } catch (_: Exception) {}
                    }
                )

                else -> article?.let { a ->
                    WikiArticleContent(
                        article = a,
                        fontSize = fontSize,
                        listState = listState,
                        bodyItems = bodyItems,
                        loadingRelated = loadingRelated,
                        showDefaultBanner = showDefaultBanner,
                        loadedOffline = loadedOffline,
                        previousTitle = articleHistory.lastOrNull()?.title,
                        onBackInHistory = ::goBackInHistory,
                        onSetDefault = { toggleDefault() },
                        expandedSections = expandedSections,
                        onToggleSection = ::toggleSection,
                        onOpenRelated = { loadArticle(it.title, a.language) },
                        onOpenLink = { title -> loadArticle(title, a.language) },
                        onWordLookup = { lookupWord = it },
                        onOpenSource = {
                            try {
                                context.startActivity(Intent(Intent.ACTION_VIEW, Uri.parse(a.url)))
                            } catch (_: Exception) {}
                        },
                        onOpenContributors = {
                            try {
                                // ?action=history lists every revision with its author.
                                context.startActivity(
                                    Intent(Intent.ACTION_VIEW, Uri.parse("${a.url}?action=history"))
                                )
                            } catch (_: Exception) {}
                        },
                        onCopy = {
                            val cm = context.getSystemService(android.content.Context.CLIPBOARD_SERVICE)
                                    as android.content.ClipboardManager
                            cm.setPrimaryClip(android.content.ClipData.newPlainText("উইকিপিডিয়া", a.content))
                            Toast.makeText(context, "আর্টিকেল কপি করা হয়েছে", Toast.LENGTH_SHORT).show()
                        }
                    )
                }
            }
        }
    }

    // ── Table of contents: tappable section list for quick navigation ──
    if (showToc) {
        ModalBottomSheet(
            onDismissRequest = { showToc = false },
            containerColor = MaterialTheme.colorScheme.surface
        ) {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(bottom = 24.dp)
            ) {
                Row(
                    modifier = Modifier.padding(horizontal = 20.dp, vertical = 4.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Icon(
                        Icons.Default.FormatListNumbered,
                        null,
                        modifier = Modifier.size(18.dp),
                        tint = amoledAccent(Color(0xFF6366F1))
                    )
                    Spacer(Modifier.width(8.dp))
                    Text(
                        "সূচিপত্র",
                        fontSize = 16.sp,
                        fontWeight = FontWeight.Bold,
                        color = MaterialTheme.colorScheme.onSurface
                    )
                    Spacer(Modifier.weight(1f))
                    Text(
                        "${headings.size}টি অংশ",
                        fontSize = 12.sp,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
                Spacer(Modifier.height(8.dp))
                HorizontalDivider(color = amoledDivider(Color(0xFFE2E8F0)), thickness = 0.5.dp)
                Spacer(Modifier.height(8.dp))

                if (headings.isEmpty()) {
                    Box(
                        modifier = Modifier.fillMaxWidth().padding(vertical = 32.dp),
                        contentAlignment = Alignment.Center
                    ) {
                        Text(
                            "এই আর্টিকেলে কোনো অংশ পাওয়া যায়নি",
                            fontSize = 13.sp,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                } else {
                    LazyColumn(
                        modifier = Modifier.heightIn(max = 420.dp),
                        contentPadding = PaddingValues(horizontal = 12.dp)
                    ) {
                        itemsIndexed(headings) { _, entry ->
                            Row(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .clickable {
                                        showToc = false
                                        entry.expandKey?.let { key ->
                                            if (key !in expandedSections) toggleSection(key)
                                        }
                                        scope.launch { listState.animateScrollToItem(entry.index) }
                                    }
                                    .padding(horizontal = 12.dp, vertical = 10.dp),
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Spacer(Modifier.width(((entry.level - 2) * 12).dp))
                                Icon(
                                    Icons.Default.ChevronRight,
                                    null,
                                    modifier = Modifier.size(14.dp),
                                    tint = amoledAccent(Color(0xFF6366F1)).copy(alpha = 0.55f)
                                )
                                Spacer(Modifier.width(10.dp))
                                Text(
                                    entry.text,
                                    modifier = Modifier.weight(1f),
                                    fontSize = if (entry.level <= 2) 14.sp else 13.sp,
                                    fontWeight = if (entry.level <= 2) FontWeight.SemiBold else FontWeight.Normal,
                                    color = MaterialTheme.colorScheme.onSurface,
                                    maxLines = 2,
                                    overflow = TextOverflow.Ellipsis
                                )
                            }
                            HorizontalDivider(
                                color = amoledDivider(Color(0xFFE2E8F0)),
                                thickness = 0.5.dp,
                                modifier = Modifier.padding(start = 40.dp)
                            )
                        }
                    }
                }
            }
        }
    }

    // ── Long-press dictionary: show the meaning of the selected word ──
    lookupWord?.let { word ->
        WordLookupSheet(
            initialWord = word,
            onDismiss = { lookupWord = null }
        )
    }
}

@Composable
private fun LoadingWikiCard() {
    Column(
        modifier = Modifier.fillMaxSize().padding(32.dp),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.Center
    ) {
        CircularProgressIndicator(color = amoledAccent(Color(0xFF6366F1)), strokeWidth = 3.dp)
        Spacer(Modifier.height(16.dp))
        Text(
            "উইকিপিডিয়া থেকে আর্টিকেল আনছে...",
            fontSize = 14.sp,
            fontWeight = FontWeight.SemiBold,
            color = MaterialTheme.colorScheme.onSurface
        )
        Spacer(Modifier.height(4.dp))
        Text(
            "পূর্ণ আর্টিকেল লোড হচ্ছে — একটু অপেক্ষা করুন",
            fontSize = 12.sp,
            color = MaterialTheme.colorScheme.onSurfaceVariant
        )
    }
}

@Composable
private fun WikiErrorCard(onRetry: () -> Unit, onOpenBrowser: () -> Unit) {
    Column(
        modifier = Modifier.fillMaxSize().padding(32.dp),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.Center
    ) {
        Icon(
            Icons.Default.SearchOff,
            null,
            modifier = Modifier.size(40.dp),
            tint = MaterialTheme.colorScheme.error
        )
        Spacer(Modifier.height(12.dp))
        Text(
            "আর্টিকেল পাওয়া যায়নি",
            fontSize = 15.sp,
            fontWeight = FontWeight.Bold,
            color = MaterialTheme.colorScheme.onSurface
        )
        Spacer(Modifier.height(4.dp))
        Text(
            "এই টপিকের জন্য উইকিপিডিয়ায় পূর্ণ আর্টিকেল খুঁজে পাওয়া যায়নি। ইন্টারনেট সংযোগ পরীক্ষা করে আবার চেষ্টা করুন।",
            fontSize = 12.5.sp,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
            textAlign = TextAlign.Center
        )
        Spacer(Modifier.height(16.dp))
        Button(
            onClick = onRetry,
            shape = RoundedCornerShape(10.dp),
            colors = ButtonDefaults.buttonColors(containerColor = Color(0xFF6366F1))
        ) {
            Icon(Icons.Default.Refresh, null, modifier = Modifier.size(16.dp))
            Spacer(Modifier.width(6.dp))
            Text("আবার চেষ্টা করুন", fontSize = 13.sp)
        }
        Spacer(Modifier.height(8.dp))
        TextButton(onClick = onOpenBrowser) {
            Icon(Icons.AutoMirrored.Filled.OpenInNew, null, modifier = Modifier.size(14.dp))
            Spacer(Modifier.width(6.dp))
            Text("গুগলে খুঁজুন", fontSize = 13.sp)
        }
    }
}

/**
 * One element of the article body. Headings carry their level (2/3/4) so the
 * reader can style and the table-of-contents can indent them; paragraphs and
 * list items keep their inline [WikiSeg] segments so links stay tappable.
 * [Section] wraps a standard end-matter heading (References / See also / …)
 * plus everything under it; it renders as a single collapsible row.
 */
internal sealed interface ReaderItem {
    data class Heading(val level: Int, val text: String) : ReaderItem
    data class Paragraph(val segments: List<WikiSeg>) : ReaderItem
    data class ListItem(val segments: List<WikiSeg>, val ordered: Boolean, val number: Int) : ReaderItem
    data class InlineImage(val image: WikiImage) : ReaderItem
    data class Table(val table: WikiTable, val index: Int) : ReaderItem
    data class Section(val heading: Heading, val items: List<ReaderItem>) : ReaderItem
}

/** One entry in the table-of-contents; [expandKey] expands the enclosing section first. */
private data class TocEntry(val index: Int, val text: String, val level: Int, val expandKey: String?)

/**
 * Flattens an article (title + all body text) into a single speakable string
 * for the read-aloud (TTS) feature. Headings/paragraphs/list items are joined
 * with paragraph breaks; collapsible end-matter sections are included too.
 */
private fun articlePlainText(article: WikiArticle): String = buildString {
    append(article.title.ifBlank { article.sourceName })
    fun appendItem(item: ReaderItem) {
        when (item) {
            is ReaderItem.Heading -> {
                append("\n\n").append(item.text)
            }
            is ReaderItem.Paragraph -> {
                append("\n\n").append(segsText(item.segments))
            }
            is ReaderItem.ListItem -> {
                append("\n").append(segsText(item.segments))
            }
            is ReaderItem.Section -> item.items.forEach { appendItem(it) }
            else -> Unit
        }
    }
    buildBodyItems(article).forEach { appendItem(it) }
}

/**
 * Offline-first: a saved article for the syllabus topic — normalizes away
 * parenthetical suffixes like "X (১৯১৪)" and case/whitespace differences, so
 * opening a saved topic loads directly from disk with no network. Preference
 * order (see [pickBestSavedMatch]): the pinned default's article, then an
 * article whose title IS the topic, then the most recent topic-saved article.
 */
private suspend fun findSavedForTopic(topic: String, pinnedTitle: String? = null): WikiArticle? {
    val saved = SavedWikiArticleStore.all()
    val idx = pickBestSavedMatch(
        saved.map { it.article.title to it.topic },
        topic,
        pinnedTitle
    ) ?: return null
    return saved[idx].article
}

/**
 * Picks the best saved article for a topic from most-recently-saved candidates
 * (articleTitle, storedTopic), with three preference tiers:
 *  1. the PINNED default's article — the user's explicit "this is the one"
 *     choice, which must beat the last thing they bookmarked;
 *  2. an article whose title IS the topic (its own page beats related pages —
 *     a related article saved while browsing carries the topic as its stored
 *     origin, so a topic-field-only match must not shadow the topic's page);
 *  3. the most recent article saved while viewing the topic.
 * Pure + internal so the selection is unit-testable offline.
 */
internal fun pickBestSavedMatch(
    candidates: List<Pair<String, String>>,
    topic: String,
    pinnedTitle: String? = null
): Int? {
    val want = normalizeTopicKey(topic)
    if (want.isBlank()) return null
    val wantPinned = pinnedTitle?.let { normalizeTopicKey(it) }.orEmpty()
    var pinnedIdx: Int? = null
    var titleIdx: Int? = null
    var topicIdx: Int? = null
    for ((i, c) in candidates.withIndex()) {
        val title = normalizeTopicKey(c.first)
        when {
            wantPinned.isNotBlank() && title == wantPinned -> {
                // Nothing outranks the user's explicit pinned choice.
                pinnedIdx = pinnedIdx ?: i
                break
            }
            title == want -> titleIdx = titleIdx ?: i
            normalizeTopicKey(c.second) == want -> topicIdx = topicIdx ?: i
        }
        // Stop once both fallback tiers are found (the pinned tier breaks above).
        if (titleIdx != null && topicIdx != null) break
    }
    return pinnedIdx ?: titleIdx ?: topicIdx
}

internal fun normalizeTopicKey(t: String): String =
    t.trim().lowercase()
        .replace(Regex("\\s+"), " ")
        .replace(Regex("\\([^)]*\\)"), "")
        .trim()

/** Light heading detection used only as fallback when no body blocks exist. */
private fun isHeadingParagraph(p: String): Boolean = p.length in 2..60 &&
    !p.contains("।") &&
    !p.endsWith(".") && !p.endsWith("?") && !p.endsWith("!") &&
    !p.contains(". ") && !p.contains("?") && !p.contains("!")

/**
 * Builds the flat article body from structured blocks (headings, paragraphs,
 * list items) with inline images interleaved and data tables appended. When no
 * structured body is available (e.g. older saved articles) it falls back to
 * splitting [WikiArticle.content] with heuristic heading detection. Used by
 * BOTH the rendered reader and the table-of-contents.
 */
private fun buildBodyItems(article: WikiArticle): List<ReaderItem> {
    val items = mutableListOf<ReaderItem>()
    val inlineImages = article.images.drop(1)
    var inlineCount = 0

    val blocks = if (article.body.isNotEmpty()) {
        article.body
    } else {
        article.content.split(Regex("\\n{2,}"))
            .map { it.trim() }
            .filter { it.isNotBlank() }
            .map { p ->
                if (isHeadingParagraph(p)) WikiBlock(type = "h2", level = 2, segments = listOf(WikiSeg.Plain(p)))
                else WikiBlock(type = "p", segments = listOf(WikiSeg.Plain(p)))
            }
    }

    blocks.forEach { block ->
        // Re-normalize persisted segments too — idempotent, and it repairs the
        // glued/phantom-spaced bodies written before the spacing fix.
        val segs = FreeAiSearch.normalizeSegments(block.segments)
        when (block.type) {
            "h2", "h3", "h4" -> {
                val text = segsText(segs).trim()
                if (text.isNotBlank()) items.add(ReaderItem.Heading(block.level, text))
            }
            "p" -> {
                if (segsText(segs).isNotBlank()) items.add(ReaderItem.Paragraph(segs))
            }
            "li" -> {
                if (segsText(segs).isNotBlank()) {
                    items.add(ReaderItem.ListItem(segs, block.ordered, block.number))
                }
            }
        }
        // Inline image after the first body block, then every ~4 more.
        if (inlineCount < inlineImages.size && (items.size == 1 || items.size % 4 == 0)) {
            items.add(ReaderItem.InlineImage(inlineImages[inlineCount]))
            inlineCount++
        }
    }
    article.tables.forEachIndexed { tableIndex, table ->
        items.add(ReaderItem.Table(table, tableIndex + 1))
    }
    return groupCollapsibleSections(items)
}

/**
 * Standard end-matter sections that are long and rarely read — collapsed by
 * default so the article stays scannable. Matches Bengali + English names.
 */
internal val COLLAPSIBLE_SECTIONS = setOf(
    // English
    "references", "see also", "bibliography", "external links", "further reading",
    "notes", "citations", "sources", "footnotes", "notes and references", "references and notes",
    // Bangla
    "তথ্যসূত্র", "গ্রন্থপঞ্জী", "গ্রন্থপঞ্জি", "আরও দেখুন", "আরো দেখুন", "বহিঃসংযোগ",
    "টীকা", "পাদটীকা", "উৎস", "নোট"
)

/**
 * Groups each collapsible heading with the items under it (up to the next
 * heading of the same or higher level) into a [ReaderItem.Section]. Keeps the
 * LazyColumn item count unchanged whether a section is expanded or collapsed,
 * so table-of-contents scroll indices never shift.
 */
internal fun groupCollapsibleSections(flat: List<ReaderItem>): List<ReaderItem> {
    val out = mutableListOf<ReaderItem>()
    var i = 0
    while (i < flat.size) {
        val item = flat[i]
        val heading = item as? ReaderItem.Heading
        if (heading == null || heading.text.trim().lowercase() !in COLLAPSIBLE_SECTIONS) {
            out.add(item)
            i++
            continue
        }
        val inner = mutableListOf<ReaderItem>()
        var j = i + 1
        while (j < flat.size) {
            val next = flat[j]
            val nextHeading = next as? ReaderItem.Heading
            if (nextHeading != null && nextHeading.level <= heading.level) break
            inner.add(next)
            j++
        }
        out.add(ReaderItem.Section(heading, inner))
        i = j
    }
    return out
}

@Composable
private fun WikiArticleContent(
    article: WikiArticle,
    fontSize: Float,
    listState: LazyListState,
    bodyItems: List<ReaderItem>,
    loadingRelated: String?,
    showDefaultBanner: Boolean,
    loadedOffline: Boolean,
    onSetDefault: () -> Unit,
    expandedSections: Set<String>,
    onToggleSection: (String) -> Unit,
    onOpenRelated: (ArticleCandidate) -> Unit,
    onOpenLink: (String) -> Unit,
    onWordLookup: (String) -> Unit,
    onOpenSource: () -> Unit,
    onOpenContributors: () -> Unit,
    onCopy: () -> Unit,
    previousTitle: String?,
    onBackInHistory: () -> Unit
) {
    // Inline images are interleaved between body paragraphs so the article
    // reads like a real page: after the lead paragraph, then every ~3 more.
    val leadImage = article.images.firstOrNull()

    // LazyColumn so 80-200KB articles only compose the visible paragraphs.
    // (listState is hoisted so the scroll-to-top/bottom FABs can drive it.)
    LazyColumn(
        state = listState,
        modifier = Modifier.fillMaxSize(),
        // Extra bottom padding so the footer action card never hides behind the
        // scroll-to-top/bottom FABs when scrolled to the end.
        contentPadding = PaddingValues(start = 20.dp, top = 20.dp, end = 20.dp, bottom = 120.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        // ── Header: source badge + title ──
        item {
            Column {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Icon(
                        Icons.Default.AutoStories,
                        null,
                        modifier = Modifier.size(18.dp),
                        tint = amoledAccent(Color(0xFF6366F1))
                    )
                    Spacer(Modifier.width(6.dp))
                    Text(
                        "উইকিপিডিয়া আর্টিকেল",
                        fontSize = 13.sp,
                        fontWeight = FontWeight.Bold,
                        color = amoledAccent(Color(0xFF6366F1))
                    )
                    Spacer(Modifier.weight(1f))
                    Surface(
                        shape = RoundedCornerShape(50),
                        color = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.6f)
                    ) {
                        Text(
                            "${article.sourceName} · ${if (article.language == "bn") "বাংলা" else "English"}",
                            fontSize = 11.sp,
                            fontWeight = FontWeight.Medium,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                            modifier = Modifier.padding(horizontal = 10.dp, vertical = 4.dp)
                        )
                    }
                    // Offline badge: the article was read from the saved store on
                    // disk, so it's clear the content is available with no network.
                    if (loadedOffline) {
                        Spacer(Modifier.width(6.dp))
                        Surface(
                            shape = RoundedCornerShape(50),
                            color = Color(0xFF10B981).copy(alpha = 0.14f)
                        ) {
                            Row(
                                modifier = Modifier.padding(horizontal = 10.dp, vertical = 4.dp),
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Icon(
                                    Icons.Filled.Download,
                                    null,
                                    modifier = Modifier.size(11.dp),
                                    tint = Color(0xFF10B981)
                                )
                                Spacer(Modifier.width(4.dp))
                                Text(
                                    "অফলাইন থেকে",
                                    fontSize = 11.sp,
                                    fontWeight = FontWeight.Medium,
                                    color = Color(0xFF10B981)
                                )
                            }
                        }
                    }
                }
                Spacer(Modifier.height(10.dp))
                Text(
                    article.title,
                    fontSize = 22.sp,
                    lineHeight = 30.sp,
                    fontWeight = FontWeight.ExtraBold,
                    color = MaterialTheme.colorScheme.onSurface
                )
                HorizontalDivider(
                    modifier = Modifier.padding(top = 12.dp),
                    color = amoledDivider(Color(0xFFE2E8F0)),
                    thickness = 0.5.dp
                )

                // ── Back chip: jump straight back to the previously read
                // article (the same thing the system Back does, made visible
                // so long reading paths stay easy to retrace). ──
                if (previousTitle != null) {
                    Spacer(Modifier.height(10.dp))
                    Surface(
                        onClick = onBackInHistory,
                        shape = RoundedCornerShape(50),
                        color = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.55f)
                    ) {
                        Row(
                            modifier = Modifier.padding(horizontal = 10.dp, vertical = 6.dp),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Icon(
                                Icons.AutoMirrored.Filled.ArrowBack,
                                null,
                                modifier = Modifier.size(13.dp),
                                tint = amoledAccent(Color(0xFF6366F1))
                            )
                            Spacer(Modifier.width(6.dp))
                            Text(
                                "পেছনে: $previousTitle",
                                fontSize = 12.sp,
                                fontWeight = FontWeight.Medium,
                                color = MaterialTheme.colorScheme.onSurfaceVariant,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis
                            )
                        }
                    }
                }

                // ── Lead image: the article's hero shot right under the title ──
                if (leadImage != null) {
                    Spacer(Modifier.height(14.dp))
                    RemoteImage(
                        url = leadImage.url,
                        contentDescription = leadImage.caption.ifBlank { article.title },
                        modifier = Modifier
                            .fillMaxWidth()
                            .clip(RoundedCornerShape(12.dp))
                    )
                    if (leadImage.caption.isNotBlank()) {
                        Spacer(Modifier.height(6.dp))
                        Text(
                            leadImage.caption,
                            fontSize = 12.sp,
                            lineHeight = 17.sp,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                }
            }
        }

        // ── "Make default" banner: appears after the user navigated to a
        // DIFFERENT article (usually the right one via related/link) so the
        // topic opens it directly next time instead of the wrong auto-result. ──
        if (showDefaultBanner) {
            item {
                Card(
                    modifier = Modifier.fillMaxWidth(),
                    shape = RoundedCornerShape(12.dp),
                    colors = CardDefaults.cardColors(
                        containerColor = Color(0xFF6366F1).copy(alpha = 0.12f)
                    )
                ) {
                    Row(
                        modifier = Modifier.padding(horizontal = 12.dp, vertical = 10.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Icon(
                            Icons.Filled.PushPin,
                            null,
                            modifier = Modifier.size(18.dp),
                            tint = amoledAccent(Color(0xFF6366F1))
                        )
                        Spacer(Modifier.width(10.dp))
                        Column(Modifier.weight(1f)) {
                            Text(
                                "এই আর্টিকেলটি কি সঠিক?",
                                fontSize = 13.sp,
                                fontWeight = FontWeight.Bold,
                                color = MaterialTheme.colorScheme.onSurface
                            )
                            Text(
                                "এখন থেকে এই টপিক খুললে সরাসরি এই আর্টিকেলটি দেখানো হবে",
                                fontSize = 11.sp,
                                lineHeight = 15.sp,
                                color = MaterialTheme.colorScheme.onSurfaceVariant,
                                maxLines = 2,
                                overflow = TextOverflow.Ellipsis
                            )
                        }
                        Spacer(Modifier.width(8.dp))
                        TextButton(
                            onClick = onSetDefault,
                            shape = RoundedCornerShape(8.dp)
                        ) {
                            Text(
                                "ডিফল্ট করুন",
                                fontSize = 12.5.sp,
                                fontWeight = FontWeight.SemiBold,
                                color = amoledAccent(Color(0xFF6366F1))
                            )
                        }
                    }
                }
            }
        }

        // ── Photo gallery: for pages whose HTML exceeded the parse cap (no
        // structured body), the reader falls back to plain text — show the REST
        // thumbnails as a small strip so huge articles still have pictures. ──
        if (article.body.isEmpty() && article.images.size > 1) {
            item(key = "photo_gallery") {
                Column {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Icon(
                            Icons.Filled.PhotoLibrary,
                            null,
                            modifier = Modifier.size(16.dp),
                            tint = amoledAccent(Color(0xFF6366F1))
                        )
                        Spacer(Modifier.width(6.dp))
                        Text(
                            "ফটো গ্যালারি",
                            fontSize = 13.sp,
                            fontWeight = FontWeight.Bold,
                            color = amoledAccent(Color(0xFF6366F1))
                        )
                        Spacer(Modifier.weight(1f))
                        Text(
                            "${article.images.size - 1}টি ছবি",
                            fontSize = 11.sp,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                    Spacer(Modifier.height(8.dp))
                    LazyRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        items(article.images.drop(1), key = { it.url }) { img ->
                            Box(
                                modifier = Modifier
                                    .width(128.dp)
                                    .height(96.dp)
                                    .clip(RoundedCornerShape(10.dp)),
                                contentAlignment = Alignment.Center
                            ) {
                                RemoteImage(
                                    url = img.url,
                                    contentDescription = article.title,
                                    modifier = Modifier.fillMaxSize(),
                                    contentScale = ContentScale.Crop
                                )
                            }
                        }
                    }
                }
            }
        }

        // ── Body: headings, paragraphs, lists, inline images, tables ──
        itemsIndexed(bodyItems) { i, item ->
            if (item is ReaderItem.Section) {
                // Collapsible end-matter section (References / See also / …).
                // The header row is always visible; the content is hidden until
                // expanded. One LazyColumn item regardless of state, so TOC
                // scroll indices stay stable.
                val key = "s$i"
                val expanded = key in expandedSections
                Column {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .clip(RoundedCornerShape(10.dp))
                            .clickable(role = Role.Button) { onToggleSection(key) }
                            .padding(vertical = 6.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Icon(
                            if (expanded) Icons.Default.KeyboardArrowDown else Icons.Default.ChevronRight,
                            if (expanded) "সংকুচিত করুন" else "প্রসারিত করুন",
                            modifier = Modifier.size(22.dp),
                            tint = amoledAccent(Color(0xFF6366F1))
                        )
                        Spacer(Modifier.width(8.dp))
                        Text(
                            item.heading.text,
                            modifier = Modifier.weight(1f),
                            fontSize = (fontSize + 3f).sp,
                            lineHeight = (fontSize + 10f).sp,
                            fontWeight = FontWeight.Bold,
                            color = amoledAccent(Color(0xFF1E293B))
                        )
                        Text(
                            if (expanded) "সংকুচিত করুন" else "প্রসারিত করুন",
                            fontSize = 11.sp,
                            fontWeight = FontWeight.Medium,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                    if (expanded) {
                        Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                            item.items.forEach { inner ->
                                WikiBodyItem(
                                    item = inner,
                                    article = article,
                                    fontSize = fontSize,
                                    onOpenLink = onOpenLink,
                                    onWordLookup = onWordLookup
                                )
                            }
                        }
                    }
                }
            } else {
                WikiBodyItem(
                    item = item,
                    article = article,
                    fontSize = fontSize,
                    onOpenLink = onOpenLink,
                    onWordLookup = onWordLookup
                )
            }
        }

        // ── Related articles ──
        if (article.related.isNotEmpty()) {
            item {
                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Icon(
                            Icons.Default.AutoStories,
                            null,
                            modifier = Modifier.size(16.dp),
                            tint = amoledAccent(Color(0xFF6366F1))
                        )
                        Spacer(Modifier.width(6.dp))
                        Text(
                            "সম্পর্কিত আর্টিকেল",
                            fontSize = 13.sp,
                            fontWeight = FontWeight.Bold,
                            color = amoledAccent(Color(0xFF6366F1))
                        )
                        Spacer(Modifier.weight(1f))
                        Text(
                            "${article.related.size}টি",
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
                            article.related.forEachIndexed { index, related ->
                                val isLoadingThis = loadingRelated == related.title
                                Row(
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .clickable(enabled = !isLoadingThis) {
                                            onOpenRelated(related)
                                        }
                                        .padding(horizontal = 12.dp, vertical = 10.dp),
                                    verticalAlignment = Alignment.CenterVertically
                                ) {
                                    Text(
                                        "${index + 1}",
                                        fontSize = 11.sp,
                                        fontWeight = FontWeight.Bold,
                                        color = amoledAccent(Color(0xFF6366F1)).copy(alpha = 0.6f),
                                        modifier = Modifier.width(20.dp)
                                    )
                                    Text(
                                        related.title,
                                        modifier = Modifier.weight(1f),
                                        fontSize = 13.5.sp,
                                        fontWeight = FontWeight.Medium,
                                        color = MaterialTheme.colorScheme.onSurface,
                                        maxLines = 2,
                                        overflow = TextOverflow.Ellipsis
                                    )
                                    Spacer(Modifier.width(8.dp))
                                    if (isLoadingThis) {
                                        CircularProgressIndicator(
                                            modifier = Modifier.size(16.dp),
                                            strokeWidth = 2.dp,
                                            color = Color(0xFF6366F1)
                                        )
                                    } else {
                                        Icon(
                                            Icons.AutoMirrored.Filled.OpenInNew,
                                            null,
                                            modifier = Modifier.size(14.dp),
                                            tint = amoledAccent(Color(0xFF6366F1)).copy(alpha = 0.5f)
                                        )
                                    }
                                }
                                if (index < article.related.lastIndex) {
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

        // ── Footer actions ──
        item {
            Column {
                Card(
                    modifier = Modifier.fillMaxWidth(),
                    shape = RoundedCornerShape(14.dp),
                    colors = CardDefaults.cardColors(
                        containerColor = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.35f)
                    )
                ) {
                    Row(
                        modifier = Modifier.padding(12.dp),
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        OutlinedButton(
                            onClick = onCopy,
                            modifier = Modifier.weight(1f),
                            shape = RoundedCornerShape(10.dp)
                        ) {
                            Icon(Icons.Default.CopyAll, null, modifier = Modifier.size(16.dp))
                            Spacer(Modifier.width(6.dp))
                            Text("কপি", fontSize = 13.sp)
                        }
                        Button(
                            onClick = onOpenSource,
                            modifier = Modifier.weight(1f),
                            shape = RoundedCornerShape(10.dp),
                            colors = ButtonDefaults.buttonColors(containerColor = Color(0xFF6366F1))
                        ) {
                            Icon(Icons.AutoMirrored.Filled.OpenInNew, null, modifier = Modifier.size(16.dp))
                            Spacer(Modifier.width(6.dp))
                            Text("উৎস খুলুন", fontSize = 13.sp)
                        }
                    }
                }
                Spacer(Modifier.height(10.dp))

                // ── Creative Commons attribution ──
                // Wikipedia content is CC BY-SA: credit the article's contributors
                // and link the revision history for the full author list.
                Card(
                    modifier = Modifier.fillMaxWidth(),
                    shape = RoundedCornerShape(12.dp),
                    colors = CardDefaults.cardColors(
                        containerColor = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.25f)
                    )
                ) {
                    Row(
                        modifier = Modifier.padding(12.dp),
                        verticalAlignment = Alignment.Top
                    ) {
                        Icon(
                            Icons.Default.Copyright,
                            null,
                            modifier = Modifier.size(16.dp),
                            tint = amoledAccent(Color(0xFF6366F1))
                        )
                        Spacer(Modifier.width(10.dp))
                        Column(verticalArrangement = Arrangement.spacedBy(3.dp)) {
                            Text(
                                "এই নিবন্ধটি উইকিপিডিয়ার অবদানকারীরা লিখেছেন এবং ক্রিয়েটিভ কমন্স অ্যাট্রিবিউশন-শেয়ার অ্যালাইক (CC BY-SA 4.0) লাইসেন্সে প্রকাশিত।",
                                fontSize = 11.5.sp,
                                lineHeight = 17.sp,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                            TextButton(
                                onClick = onOpenContributors,
                                contentPadding = PaddingValues(0.dp),
                                modifier = Modifier.height(28.dp)
                            ) {
                                Text(
                                    "লেখকদের তালিকা দেখুন",
                                    fontSize = 11.5.sp,
                                    fontWeight = FontWeight.SemiBold,
                                    color = amoledAccent(Color(0xFF6366F1))
                                )
                                Spacer(Modifier.width(4.dp))
                                Icon(
                                    Icons.AutoMirrored.Filled.OpenInNew,
                                    null,
                                    modifier = Modifier.size(12.dp),
                                    tint = amoledAccent(Color(0xFF6366F1))
                                )
                            }
                        }
                    }
                }
            }
        }
    }
}

/**
 * Renders one non-section body element (heading, paragraph, list item, inline
 * image or table). Sections are handled by the caller because they own the
 * expand/collapse state.
 */
@Composable
private fun WikiBodyItem(
    item: ReaderItem,
    article: WikiArticle,
    fontSize: Float,
    onOpenLink: (String) -> Unit,
    onWordLookup: (String) -> Unit
) {
    when (item) {
        is ReaderItem.Heading -> {
            // Section headings: bold with level-based sizing so the
            // hierarchy reads clearly.
            Text(
                item.text,
                fontSize = when (item.level) {
                    2 -> (fontSize + 3f).sp
                    3 -> (fontSize + 1.5f).sp
                    else -> fontSize.sp
                },
                lineHeight = (fontSize + 10f).sp,
                fontWeight = FontWeight.Bold,
                color = amoledAccent(Color(0xFF1E293B)),
                modifier = Modifier.padding(top = 8.dp)
            )
        }

        is ReaderItem.Paragraph -> {
            WikiLinkText(
                segments = item.segments,
                fontSize = fontSize,
                color = MaterialTheme.colorScheme.onSurface,
                onOpenLink = onOpenLink,
                onWordLookup = onWordLookup
            )
        }

        is ReaderItem.ListItem -> {
            Row(verticalAlignment = Alignment.Top) {
                Text(
                    if (item.ordered) "${item.number}." else "•",
                    fontSize = fontSize.sp,
                    lineHeight = (fontSize + 8f).sp,
                    fontWeight = FontWeight.Bold,
                    color = amoledAccent(Color(0xFF6366F1)),
                    modifier = Modifier.width(24.dp)
                )
                WikiLinkText(
                    segments = item.segments,
                    fontSize = fontSize,
                    color = MaterialTheme.colorScheme.onSurface,
                    onOpenLink = onOpenLink,
                    onWordLookup = onWordLookup,
                    modifier = Modifier.weight(1f)
                )
            }
        }

        is ReaderItem.InlineImage -> {
            Spacer(Modifier.height(4.dp))
            RemoteImage(
                url = item.image.url,
                contentDescription = item.image.caption.ifBlank { article.title },
                modifier = Modifier
                    .fillMaxWidth()
                    .clip(RoundedCornerShape(12.dp))
            )
            if (item.image.caption.isNotBlank()) {
                Spacer(Modifier.height(4.dp))
                Text(
                    item.image.caption,
                    fontSize = 12.sp,
                    lineHeight = 17.sp,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
            }
            Spacer(Modifier.height(4.dp))
        }

        is ReaderItem.Table -> {
            WikiTableCard(table = item.table, index = item.index)
        }

        is ReaderItem.Section -> Unit // handled by the caller
    }
}

/**
 * Renders inline article segments as text where links are tappable, colored
 * and underlined. Tapping a link opens that article in-place via [onOpenLink];
 * long-pressing any word extracts it and hands it to [onWordLookup] so the
 * reader can open the offline dictionary for that word.
 */
@Composable
private fun WikiLinkText(
    segments: List<WikiSeg>,
    fontSize: Float,
    color: Color,
    onOpenLink: (String) -> Unit,
    onWordLookup: (String) -> Unit,
    modifier: Modifier = Modifier
) {
    // amoledAccent is @Composable, so resolve the tint before the non-composable
    // buildAnnotatedString lambda.
    val linkColor = amoledAccent(Color(0xFF6366F1))
    val fullText = remember(segments) { segsText(segments) }
    val annotated = remember(segments) {
        buildAnnotatedString {
            for (seg in segments) {
                when (seg) {
                    is WikiSeg.Plain -> append(seg.text)
                    is WikiSeg.Link -> {
                        val start = length
                        append(seg.text)
                        addStyle(
                            SpanStyle(
                                color = linkColor,
                                fontWeight = FontWeight.SemiBold,
                                textDecoration = TextDecoration.Underline
                            ),
                            start, length
                        )
                        addStringAnnotation(
                            tag = LINK_ANNOTATION,
                            annotation = seg.title,
                            start = start,
                            end = length
                        )
                    }
                }
            }
        }
    }
    var layoutResult by remember { mutableStateOf<androidx.compose.ui.text.TextLayoutResult?>(null) }

    Text(
        text = annotated,
        modifier = modifier.pointerInput(annotated, fullText) {
            detectTapGestures(
                onTap = { position ->
                    val layout = layoutResult ?: return@detectTapGestures
                    val offset = layout.getOffsetForPosition(position)
                    annotated.getStringAnnotations(LINK_ANNOTATION, offset, offset)
                        .firstOrNull()
                        ?.let { onOpenLink(it.item) }
                },
                onLongPress = { position ->
                    val layout = layoutResult ?: return@detectTapGestures
                    val offset = layout.getOffsetForPosition(position)
                    extractWordAt(fullText, offset)?.let { onWordLookup(it) }
                }
            )
        },
        style = TextStyle(
            fontSize = fontSize.sp,
            lineHeight = (fontSize + 8f).sp,
            color = color
        ),
        onTextLayout = { layoutResult = it }
    )
}

/**
 * Returns the word (letters, digits, hyphen, apostrophe) surrounding [offset]
 * in [text], or null when the offset lands on punctuation/whitespace.
 */
internal fun extractWordAt(text: String, offset: Int): String? {
    if (text.isEmpty()) return null
    // A word char is anything that isn't whitespace or punctuation — this also
    // covers Bangla combining marks (matras/hasanta) that isLetterOrDigit misses,
    // so a whole Bangla word extracts correctly.
    fun isWordChar(c: Char): Boolean {
        if (c.isWhitespace()) return false
        // Keep apostrophes — they join words (Bengal's).
        if (c == '\'') return true
        val type = Character.getType(c)
        // Reject punctuation, but keep dashes — they join words (e-mail).
        // Combining marks (matras/hasanta) stay word chars so Bangla words
        // extract whole.
        val punct = type == Character.CONNECTOR_PUNCTUATION.toInt() ||
            type == Character.START_PUNCTUATION.toInt() ||
            type == Character.END_PUNCTUATION.toInt() ||
            type == Character.OTHER_PUNCTUATION.toInt()
        return !punct
    }
    val idx = offset.coerceIn(0, text.length - 1)
    if (!isWordChar(text[idx])) return null
    var start = idx
    var end = idx
    while (start > 0 && isWordChar(text[start - 1])) start--
    while (end < text.length - 1 && isWordChar(text[end + 1])) end++
    val word = text.substring(start, end + 1)
    // Keep only if it actually contains a letter/digit (a lone hyphen etc. is not a word).
    return word.takeIf { it.any { c -> c.isLetterOrDigit() } }
}

private const val LINK_ANNOTATION = "WIKI_LINK"

/**
 * Renders one extracted Wikipedia data table as a compact grid card: bold
 * header row, alternating row tint, and horizontal scroll for wide tables.
 */
@Composable
private fun WikiTableCard(table: WikiTable, index: Int) {
    val allRows = listOf(table.header) + table.rows
    val maxCols = allRows.maxOf { it.size }.coerceAtLeast(1)
    val minCellWidth = 72.dp

    Card(
        modifier = Modifier.fillMaxWidth(),
        shape = RoundedCornerShape(14.dp),
        colors = CardDefaults.cardColors(
            containerColor = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.35f)
        )
    ) {
        Column {
            // Table caption / number
            Text(
                "তথ্যসারণি ${index}",
                fontSize = 11.sp,
                fontWeight = FontWeight.Bold,
                color = amoledAccent(Color(0xFF6366F1)),
                modifier = Modifier.padding(horizontal = 12.dp, vertical = 8.dp)
            )
            HorizontalDivider(color = amoledDivider(Color(0xFFE2E8F0)), thickness = 0.5.dp)

            // Wide tables scroll horizontally; narrow ones fit the screen.
            val scroll = maxCols >= 4
            val content: @Composable () -> Unit = {
                Column {
                    allRows.forEachIndexed { rowIndex, row ->
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .background(
                                    when {
                                        rowIndex == 0 -> amoledAccent(Color(0xFF6366F1)).copy(alpha = 0.14f)
                                        rowIndex % 2 == 1 -> MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.25f)
                                        else -> Color.Transparent
                                    }
                                )
                                .padding(horizontal = 12.dp, vertical = 7.dp),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            repeat(maxCols) { col ->
                                val cell = row.getOrNull(col).orEmpty()
                                Box(
                                    modifier = Modifier
                                        .weight(1f)
                                        .padding(end = 8.dp)
                                ) {
                                    Text(
                                        cell,
                                        fontSize = if (rowIndex == 0) 12.5.sp else 12.sp,
                                        fontWeight = if (rowIndex == 0) FontWeight.Bold else FontWeight.Normal,
                                        color = if (rowIndex == 0) amoledAccent(Color(0xFF1E293B))
                                        else MaterialTheme.colorScheme.onSurface.copy(alpha = 0.88f),
                                        maxLines = if (rowIndex == 0) 2 else 4,
                                        overflow = TextOverflow.Ellipsis
                                    )
                                }
                            }
                        }
                        if (rowIndex < allRows.lastIndex) {
                            HorizontalDivider(
                                color = amoledDivider(Color(0xFFE2E8F0)),
                                thickness = 0.5.dp
                            )
                        }
                    }
                }
            }

            if (scroll) {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .horizontalScroll(rememberScrollState())
                ) {
                    Column(Modifier.width(minCellWidth * maxCols)) { content() }
                }
            } else {
                content()
            }
        }
    }
}
