package isr.offlineproject.bcsguru.ui.screens

import android.annotation.SuppressLint
import android.app.Activity
import android.content.Intent
import android.content.pm.ActivityInfo
import android.content.res.Configuration
import android.graphics.Bitmap
import android.net.Uri
import android.view.View
import android.view.ViewGroup
import android.webkit.WebChromeClient
import android.webkit.WebResourceRequest
import android.webkit.WebView
import android.webkit.WebViewClient
import androidx.activity.compose.BackHandler
import androidx.core.view.WindowInsetsCompat
import androidx.core.view.WindowInsetsControllerCompat
import androidx.compose.animation.*
import androidx.compose.animation.core.tween
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.BasicTextField
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.*
import androidx.compose.foundation.clickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.material.icons.filled.*
import androidx.compose.ui.platform.LocalConfiguration
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalView
import androidx.compose.material3.*
import kotlinx.coroutines.delay
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.input.nestedscroll.nestedScroll
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.viewinterop.AndroidView
import isr.offlineproject.bcsguru.model.SyllabusNode
import isr.offlineproject.bcsguru.model.VideoBookmark
import isr.offlineproject.bcsguru.utils.AdBlocker
import isr.offlineproject.bcsguru.utils.NetworkGate
import isr.offlineproject.bcsguru.viewmodel.MainScreen
import isr.offlineproject.bcsguru.ui.theme.t
import isr.offlineproject.bcsguru.viewmodel.QuestionViewModel
import java.text.SimpleDateFormat
import java.util.Date
import isr.offlineproject.bcsguru.ui.theme.LocalAppLanguage
import isr.offlineproject.bcsguru.ui.theme.amoledAccent
import isr.offlineproject.bcsguru.ui.theme.amoledSurface
import isr.offlineproject.bcsguru.ui.theme.amoledText

// ─── Color Palette ───
private val Red600 = Color(0xFFDC2626)
private val Teal600 = Color(0xFF0D9488)
private val Purple600 = Color(0xFF7C3AED)
private val Indigo600 = Color(0xFF4F46E5)
@Composable
private fun redGradient() = Brush.linearGradient(listOf(amoledAccent(Red600), amoledAccent(Color(0xFFF97316))))
@Composable
private fun purpleGradient() = Brush.linearGradient(listOf(amoledAccent(Purple600), amoledAccent(Color(0xFFA855F7))))
@Composable
private fun tealGradient() = Brush.linearGradient(listOf(amoledAccent(Teal600), amoledAccent(Color(0xFF2DD4BF))))

// ──────────────────────────────────────────────
//  Video Screen — Queue + Clean UI
// ──────────────────────────────────────────────

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun VideoScreen(viewModel: QuestionViewModel) {
    val uiState by viewModel.uiState.collectAsState()

    val isEnglish = uiState.userSettings.language == "English"
    var syllabusNodes by remember { mutableStateOf(uiState.syllabusTree) }
    var pathStack by remember { mutableStateOf(listOf<SyllabusNode>()) }
    var navigationStack by remember { mutableStateOf(listOf<List<SyllabusNode>>()) }

    var currentSearchQuery by remember { mutableStateOf<String?>(null) }
    var customSearchQuery by remember { mutableStateOf("") }
    var isPlayingVideo by remember { mutableStateOf(false) }
    var isFullscreen by remember { mutableStateOf(false) }
    var isBrowsingYouTube by remember { mutableStateOf(false) }
    var currentVideoUrl by remember { mutableStateOf<String?>(null) }
    var isLoadingWebView by remember { mutableStateOf(false) }
    var webViewProgress by remember { mutableIntStateOf(0) }
    var showAllWatchHistory by remember { mutableStateOf(false) }
    var showAllSaved by remember { mutableStateOf(false) }
    var showChannelDialog by remember { mutableStateOf(false) }

    // ── Orientation & Screen State ──
    val configuration = LocalConfiguration.current
    val isLandscape = configuration.orientation == Configuration.ORIENTATION_LANDSCAPE
    val isLandscapeVideo = isPlayingVideo && isLandscape

    // ── Queue State ──
    val videoQueue = remember { mutableStateListOf<String>() }
    var queueIndex by remember { mutableIntStateOf(0) }
    var isQueuePlaying by remember { mutableStateOf(false) }

    val currentTopicPath = pathStack.joinToString(" > ") { it.title }
    val isAtRoot = pathStack.isEmpty() && currentSearchQuery == null
    // Capture View once at composable level (needed by goBack and PlayerView)
    val activityView = LocalView.current
    val hostContext = LocalContext.current

    fun findActivity(): Activity? {
        var ctx: android.content.Context? = hostContext
        while (ctx is android.content.ContextWrapper) {
            if (ctx is Activity) return ctx
            ctx = ctx.baseContext
        }
        return (activityView.context as? Activity)
    }

    fun restoreSystemBars() {
        val act = findActivity() ?: return
        val win = act.window
        win.clearFlags(
            android.view.WindowManager.LayoutParams.FLAG_LAYOUT_IN_SCREEN
                    or android.view.WindowManager.LayoutParams.FLAG_LAYOUT_NO_LIMITS
        )
        if (android.os.Build.VERSION.SDK_INT >= android.os.Build.VERSION_CODES.P) {
            win.attributes.layoutInDisplayCutoutMode =
                android.view.WindowManager.LayoutParams.LAYOUT_IN_DISPLAY_CUTOUT_MODE_DEFAULT
        }
        val ctrl = WindowInsetsControllerCompat(win, win.decorView)
        ctrl.show(WindowInsetsCompat.Type.systemBars())
    }

    fun enterFullscreen(rotateToLandscape: Boolean = true) {
        val act = findActivity()
        if (act != null) {
            val win = act.window
            val decor = win.decorView
            win.setFlags(
                android.view.WindowManager.LayoutParams.FLAG_LAYOUT_IN_SCREEN
                        or android.view.WindowManager.LayoutParams.FLAG_LAYOUT_NO_LIMITS,
                android.view.WindowManager.LayoutParams.FLAG_LAYOUT_IN_SCREEN
                        or android.view.WindowManager.LayoutParams.FLAG_LAYOUT_NO_LIMITS
            )
            if (android.os.Build.VERSION.SDK_INT >= android.os.Build.VERSION_CODES.P) {
                win.attributes.layoutInDisplayCutoutMode =
                    android.view.WindowManager.LayoutParams.LAYOUT_IN_DISPLAY_CUTOUT_MODE_ALWAYS
            }
            val ctrl = WindowInsetsControllerCompat(win, decor)
            ctrl.hide(WindowInsetsCompat.Type.systemBars())
            ctrl.systemBarsBehavior = WindowInsetsControllerCompat.BEHAVIOR_SHOW_TRANSIENT_BARS_BY_SWIPE

            if (rotateToLandscape) {
                act.requestedOrientation = ActivityInfo.SCREEN_ORIENTATION_LANDSCAPE
            }
        }
        isFullscreen = true
    }

    fun exitFullscreen(rotateToPortrait: Boolean = true) {
        val act = findActivity()
        restoreSystemBars()
        if (act != null) {
            if (rotateToPortrait) {
                act.requestedOrientation = ActivityInfo.SCREEN_ORIENTATION_PORTRAIT
            } else {
                act.requestedOrientation = ActivityInfo.SCREEN_ORIENTATION_UNSPECIFIED
            }
        }
        isFullscreen = false
    }

    // ── Auto-rotate & sync orientation with fullscreen mode ──
    var prevLandscape by remember { mutableStateOf(isLandscape) }
    LaunchedEffect(isLandscape, isPlayingVideo) {
        val orientationChanged = isLandscape != prevLandscape
        prevLandscape = isLandscape
        if (isPlayingVideo && orientationChanged) {
            if (isLandscape && !isFullscreen) {
                enterFullscreen(rotateToLandscape = false)
            } else if (!isLandscape && isFullscreen) {
                exitFullscreen(rotateToPortrait = false)
            }
        }
        // Once returned to portrait, release any forced orientation lock so sensor can rotate freely
        if (!isLandscape) {
            val act = findActivity()
            if (act?.requestedOrientation == ActivityInfo.SCREEN_ORIENTATION_PORTRAIT) {
                delay(400)
                act.requestedOrientation = ActivityInfo.SCREEN_ORIENTATION_UNSPECIFIED
            }
        }
    }

    // ── Sync video player state to ViewModel (controls bottom bar visibility) ──
    LaunchedEffect(isPlayingVideo) {
        viewModel.setVideoPlayerActive(isPlayingVideo)
        if (!isPlayingVideo) {
            isFullscreen = false
            val act = findActivity()
            act?.requestedOrientation = ActivityInfo.SCREEN_ORIENTATION_UNSPECIFIED
            restoreSystemBars()
        }
    }

    // ── Ensure orientation and system bars are restored when leaving screen ──
    DisposableEffect(Unit) {
        onDispose {
            val act = (activityView.context as? Activity)
            act?.requestedOrientation = ActivityInfo.SCREEN_ORIENTATION_UNSPECIFIED
            restoreSystemBars()
        }
    }

    // ── Consume testSearchQuery from ViewModel (set from Settings "পরীক্ষা করুন" button) ──
    LaunchedEffect(uiState.testSearchQuery) {
        val testQuery = uiState.testSearchQuery
        if (testQuery != null) {
            currentSearchQuery = testQuery
            viewModel.clearTestSearchQuery() // prevent re-trigger on tab switch
        }
    }

    fun advanceQueue() {
        val nextIndex = queueIndex + 1
        if (nextIndex < videoQueue.size) {
            queueIndex = nextIndex
            currentSearchQuery = videoQueue[nextIndex]
        } else {
            videoQueue.clear()
            queueIndex = 0
            isQueuePlaying = false
            currentSearchQuery = null
        }
    }

    fun goBack() {
        when {
            isFullscreen -> exitFullscreen(rotateToPortrait = true)
            isPlayingVideo -> {
                exitFullscreen(rotateToPortrait = true)
                isPlayingVideo = false
                currentVideoUrl = null
            }
            isBrowsingYouTube -> { isBrowsingYouTube = false }
            currentSearchQuery != null -> {
                if (isQueuePlaying && videoQueue.isNotEmpty()) {
                    advanceQueue()
                } else {
                    currentSearchQuery = null
                    isQueuePlaying = false
                }
            }
            navigationStack.isNotEmpty() -> {
                syllabusNodes = navigationStack.last()
                navigationStack = navigationStack.dropLast(1)
                pathStack = pathStack.dropLast(1)
            }
            else -> viewModel.navigateTo(MainScreen.HOME)
        }
    }

    // ── Handle system back gesture / button ──
    val canGoBackLocally = isFullscreen || isPlayingVideo || isBrowsingYouTube ||
            currentSearchQuery != null || navigationStack.isNotEmpty()
    BackHandler(enabled = canGoBackLocally) {
        goBack()
    }

    val scrollBehavior = TopAppBarDefaults.enterAlwaysScrollBehavior()

    Scaffold(
        modifier = Modifier.nestedScroll(scrollBehavior.nestedScrollConnection),
        topBar = {
            if (!isFullscreen && !isBrowsingYouTube && !isLandscapeVideo) TopAppBar(
                title = {
                    Text(
                        text = when {
                            isPlayingVideo -> t("প্লেয়ার")
                            isBrowsingYouTube -> t("ব্রাউজ")
                            currentSearchQuery != null -> t("অনুসন্ধান")
                            else -> t("ভিডিও লাইব্রেরি")
                        },
                        style = MaterialTheme.typography.titleLarge,
                        fontWeight = FontWeight.Bold,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                },
                navigationIcon = {
                    val icon = when {
                        isPlayingVideo || currentSearchQuery != null || isBrowsingYouTube || navigationStack.isNotEmpty() ->
                            Icons.AutoMirrored.Filled.ArrowBack
                        else -> Icons.Default.VideoLibrary
                    }
                    IconButton(onClick = { goBack() }) {
                        Icon(icon, "Back", tint = MaterialTheme.colorScheme.onSurface)
                    }
                },
                actions = {
                    if (currentSearchQuery != null && isQueuePlaying) {
                        Text(
                            text = "${queueIndex + 1}/${videoQueue.size}",
                            style = MaterialTheme.typography.labelMedium,
                            fontWeight = FontWeight.Bold,
                            color = amoledAccent(Red600),
                            modifier = Modifier.padding(end = 8.dp)
                        )
                    }
                    if (!isPlayingVideo) {
                        IconButton(onClick = { showChannelDialog = true }) {
                            BadgedBox(
                                badge = {
                                    if (uiState.userSettings.preferredYouTubeChannels.isNotEmpty()) {
                                        Badge(
                                            containerColor = amoledAccent(Red600),
                                            contentColor = Color.White
                                        ) {
                                            Text("${uiState.userSettings.preferredYouTubeChannels.size}")
                                        }
                                    }
                                }
                            ) {
                                Icon(
                                    Icons.Default.Subscriptions,
                                    contentDescription = t("পছন্দের চ্যানেল সেটিংস"),
                                    tint = if (uiState.userSettings.preferredYouTubeChannels.isNotEmpty() && uiState.userSettings.youtubeChannelPrefixEnabled)
                                        amoledAccent(Red600)
                                    else
                                        MaterialTheme.colorScheme.onSurfaceVariant
                                )
                            }
                        }
                    }
                },
                colors = TopAppBarDefaults.topAppBarColors(
                    containerColor = MaterialTheme.colorScheme.surface.copy(alpha = 0.85f),
                    titleContentColor = MaterialTheme.colorScheme.onSurface
                ),
                scrollBehavior = scrollBehavior
            )
        },
        containerColor = MaterialTheme.colorScheme.background
    ) { paddingValues ->
        Box(
            modifier = Modifier
                .fillMaxSize()
                .then(
                    // ── Fullscreen / Landscape: skip Scaffold padding + consume system bar insets ──
                    if (isFullscreen || isLandscapeVideo) {
                        Modifier.consumeWindowInsets(WindowInsets.systemBars)
                    } else {
                        Modifier.padding(paddingValues)
                    }
                )
        ) {
            when {
                // ── Video Player ──
                isPlayingVideo && currentVideoUrl != null -> {
                    PlayerView(
                        videoUrl = currentVideoUrl!!,
                        topicPath = currentTopicPath,
                        viewModel = viewModel,
                        isFullscreen = isFullscreen,
                        onToggleFullscreen = {
                            if (isFullscreen || isLandscapeVideo) {
                                exitFullscreen(rotateToPortrait = true)
                            } else {
                                enterFullscreen(rotateToLandscape = true)
                            }
                        },
                        onBack = {
                            if (isFullscreen || isLandscapeVideo) {
                                exitFullscreen(rotateToPortrait = true)
                            } else {
                                exitFullscreen(rotateToPortrait = true)
                                isPlayingVideo = false
                                currentVideoUrl = null
                            }
                        }
                    )
                }

                // ── YouTube Browser (Litube-style full WebView) ──
                isBrowsingYouTube -> {
                    YouTubeWebView(
                        initialUrl = "https://m.youtube.com",
                        blockNonYouTubeDomains = true,
                        onVideoSelected = { videoUrl ->
                            isBrowsingYouTube = false
                            currentVideoUrl = videoUrl
                            isPlayingVideo = true
                        },
                        onLoadingStateChanged = { loading -> isLoadingWebView = loading },
                        onProgressChanged = { progress -> webViewProgress = progress },
                        modifier = Modifier.fillMaxSize()
                    )
                }

                // ── WebView Search (YouPipe) ──
                currentSearchQuery != null -> {
                    Column(Modifier.fillMaxSize()) {
                        // Queue progress bar
                        if (isQueuePlaying && videoQueue.size > 1) {
                            LinearProgressIndicator(
                                progress = { (queueIndex + 1).toFloat() / videoQueue.size },
                                modifier = Modifier.fillMaxWidth().height(2.dp),
                                color = amoledAccent(Red600),
                                trackColor = MaterialTheme.colorScheme.surfaceVariant
                            )
                            Row(
                                modifier = Modifier.fillMaxWidth().padding(horizontal = 16.dp, vertical = 6.dp),
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Icon(Icons.AutoMirrored.Filled.QueueMusic, null, tint = amoledAccent(Red600), modifier = Modifier.size(14.dp))
                                Spacer(Modifier.width(6.dp))
                                Text(
                                    text = t("প্লেলিস্ট: ") + "${queueIndex + 1} of ${videoQueue.size}",
                                    style = MaterialTheme.typography.labelSmall,
                                    color = amoledAccent(Red600),
                                    fontWeight = FontWeight.Medium,
                                    modifier = Modifier.weight(1f)
                                )
                                TextButton(
                                    onClick = {
                                        videoQueue.clear()
                                        queueIndex = 0
                                        isQueuePlaying = false
                                        currentSearchQuery = null
                                    },
                                    contentPadding = PaddingValues(horizontal = 8.dp, vertical = 0.dp)
                                ) {
                                    Text(t("বাতিল"), fontSize = 11.sp)
                                }
                            }
                        }

                        AnimatedVisibility(visible = isLoadingWebView || webViewProgress > 0) {
                            LinearProgressIndicator(
                                progress = { if (webViewProgress > 0) webViewProgress / 100f else 0f },
                                modifier = Modifier.fillMaxWidth().height(3.dp),
                                color = amoledAccent(Red600),
                                trackColor = MaterialTheme.colorScheme.surfaceVariant
                            )
                        }

                        Surface(
                            color = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.5f),
                            tonalElevation = 0.dp
                        ) {
                            Row(
                                modifier = Modifier.fillMaxWidth().padding(horizontal = 16.dp, vertical = 8.dp),
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Icon(Icons.Default.Search, null, tint = MaterialTheme.colorScheme.primary,
                                    modifier = Modifier.size(16.dp))
                                Spacer(Modifier.width(8.dp))
                                Column(modifier = Modifier.weight(1f)) {
                                    Text(
                                        text = currentSearchQuery!!,
                                        style = MaterialTheme.typography.bodySmall,
                                        fontWeight = FontWeight.Medium,
                                        color = MaterialTheme.colorScheme.onSurface,
                                        maxLines = 1, overflow = TextOverflow.Ellipsis
                                    )
                                    val matchedChannel = uiState.userSettings.preferredYouTubeChannels.firstOrNull {
                                        currentSearchQuery!!.contains(it, ignoreCase = true)
                                    }
                                    if (matchedChannel != null) {
                                        Text(
                                            text = matchedChannel,
                                            style = MaterialTheme.typography.labelSmall,
                                            color = amoledAccent(Red600),
                                            maxLines = 1
                                        )
                                    }
                                }
                                // ── Browse YouTube toggle ──
                                FilledTonalIconButton(
                                    onClick = { isBrowsingYouTube = true },
                                    modifier = Modifier.size(28.dp),
                                    colors = IconButtonDefaults.filledTonalIconButtonColors(
                                        containerColor = amoledAccent(Red600).copy(alpha = 0.12f),
                                        contentColor = amoledAccent(Red600)
                                    )
                                ) {
                                    Icon(Icons.Default.Language, null, modifier = Modifier.size(16.dp))
                                }
                                Spacer(Modifier.width(4.dp))
                                TextButton(onClick = { goBack() },
                                    contentPadding = PaddingValues(horizontal = 8.dp, vertical = 0.dp)) {
                                    Text(if (isQueuePlaying) t("পরবর্তী →") else t("বন্ধ"), fontSize = 11.sp, color = amoledAccent(Red600))
                                }
                            }
                        }

                        val searchUrl = java.net.URLEncoder.encode(
                            currentSearchQuery!!, "UTF-8"
                        ).let { encoded ->
                            "https://m.youtube.com/results?search_query=$encoded&hl=bn&gl=BD"
                        }
                        YouTubeWebView(
                            initialUrl = searchUrl,
                            onLoadingStateChanged = { loading -> isLoadingWebView = loading },
                            onProgressChanged = { progress -> webViewProgress = progress },
                            onVideoSelected = { videoUrl -> currentVideoUrl = videoUrl; isPlayingVideo = true },
                            modifier = Modifier.fillMaxSize()
                        )
                    }
                }

                // ── Syllabus Tree (Main View) ──
                else -> {
                    LazyColumn(
                        modifier = Modifier.fillMaxSize(),
                        contentPadding = PaddingValues(bottom = 16.dp)
                    ) {
                        // ── Queue Bar ──
                        if (videoQueue.isNotEmpty()) {
                            item {
                                QueueBar(
                                    queries = videoQueue,
                                    currentIndex = queueIndex,
                                    isPlaying = isQueuePlaying,
                                    onPlayAll = {
                                        if (videoQueue.isNotEmpty()) {
                                            queueIndex = 0
                                            isQueuePlaying = true
                                            currentSearchQuery = videoQueue[0]
                                        }
                                    },
                                    onRemoveItem = { index ->
                                        // Adjust queueIndex if removing before or at the current position
                                        if (index < queueIndex) queueIndex--
                                        else if (index == queueIndex && isQueuePlaying) {
                                            // Current item removed — advance if possible
                                            if (queueIndex + 1 < videoQueue.size) {
                                                // Don't advance yet; onRemoveAt will shift us
                                            } else {
                                                isQueuePlaying = false
                                                currentSearchQuery = null
                                            }
                                        }
                                        videoQueue.removeAt(index)
                                        if (videoQueue.isEmpty()) {
                                            queueIndex = 0
                                            isQueuePlaying = false
                                            currentSearchQuery = null
                                        }
                                    },
                    onJumpToItem = { index ->
                        queueIndex = index
                        if (videoQueue.isNotEmpty()) {
                            isQueuePlaying = true
                            currentSearchQuery = videoQueue[index]
                        }
                    },
                                    onClearAll = {
                                        videoQueue.clear()
                                        queueIndex = 0
                                        isQueuePlaying = false
                                    }
                                )
                            }
                        }

                        // ── Search Bar ──
                        item {
                            SearchBarCard(
                                userSettings = uiState.userSettings,
                                onSearch = { query -> currentSearchQuery = query },
                                onOpenChannelSettings = { showChannelDialog = true },
                                onSelectChannel = { channel ->
                                    viewModel.updateSettings(
                                        uiState.userSettings.copy(
                                            selectedYouTubeChannel = channel,
                                            youtubeChannelPrefixEnabled = true
                                        )
                                    )
                                },
                                onTogglePrefix = { enabled ->
                                    viewModel.updateSettings(
                                        uiState.userSettings.copy(youtubeChannelPrefixEnabled = enabled)
                                    )
                                }
                            )
                        }

                        // ── Continue Watching (top 3 most recent, only at root) ──
                        if (isAtRoot && uiState.watchHistory.isNotEmpty()) {
                            item {
                                ContinueWatchingSection(
                                    videos = uiState.watchHistory.take(3),
                                    onResume = { video ->
                                        currentVideoUrl = video.url
                                        isPlayingVideo = true
                                    }
                                )
                            }
                        }

                        // ── Breadcrumb Chips ──
                        if (pathStack.isNotEmpty()) {
                            item {
                                Row(
                                    modifier = Modifier.fillMaxWidth().padding(horizontal = 16.dp, vertical = 4.dp),
                                    horizontalArrangement = Arrangement.spacedBy(6.dp)
                                ) {
                                    pathStack.forEach { node ->
                                        AssistChip(
                                            onClick = {},
                                            label = {
                                                Text(node.title.let {
                                                    if (it.length > 12) it.take(12) + "..." else it
                                                }, fontSize = 11.sp, maxLines = 1)
                                            },
                                            leadingIcon = {
                                                Icon(Icons.Default.Folder, null, modifier = Modifier.size(14.dp))
                                            },
                                            shape = RoundedCornerShape(10.dp),
                                            colors = AssistChipDefaults.assistChipColors(
                                                containerColor = MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.4f),
                                                labelColor = MaterialTheme.colorScheme.onPrimaryContainer
                                            )
                                        )
                                    }
                                }
                            }
                        }

                        // ── Stats Row ──
                        if (isAtRoot) {
                            item {
                                Row(
                                    modifier = Modifier.fillMaxWidth().padding(horizontal = 16.dp, vertical = 4.dp),
                                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                                ) {
                                    StatChip(Icons.Default.History, "${uiState.watchHistory.size}" + t("টি দেখা"), tealGradient(), Modifier.weight(1f))
                                    StatChip(Icons.Default.Bookmark, "${uiState.savedVideos.size}" + t("টি সংরক্ষিত"), redGradient(), Modifier.weight(1f))
                                    StatChip(Icons.Default.VideoLibrary, "${syllabusNodes.size}" + t("টি বিভাগ"),
                                        Brush.linearGradient(listOf(amoledAccent(Indigo600), amoledAccent(Color(0xFF818CF8)))), Modifier.weight(1f))
                                }
                            }
                        }

                        // ── Watch History Section ──
                        if (isAtRoot && uiState.watchHistory.isNotEmpty()) {
                            item { SectionHeader(Icons.Default.History, t("সাম্প্রতিক ভিডিও"), uiState.watchHistory.size, amoledAccent(Teal600)) }

                            val displayHistory = if (showAllWatchHistory) uiState.watchHistory else uiState.watchHistory.take(5)
                            items(displayHistory) { video ->
                                VideoBookmarkCard(
                                    video = video, isSaved = viewModel.isVideoSaved(video.id), isRecent = true,
                                    onClick = { currentVideoUrl = video.url; isPlayingVideo = true },
                                    onSaveToggle = { viewModel.toggleSavedVideo(video) }
                                )
                            }
                            if (uiState.watchHistory.size > 5) {
                                item { ShowMoreButton(showAllWatchHistory, uiState.watchHistory.size, amoledAccent(Teal600),
                                    onToggle = { showAllWatchHistory = !showAllWatchHistory }) }
                            }
                            item { Spacer(Modifier.height(4.dp)) }
                        }

                        // ── Saved Videos Section ──
                        if (isAtRoot && uiState.savedVideos.isNotEmpty()) {
                            item { SectionHeader(Icons.Default.Bookmark, t("সংরক্ষিত ভিডিও"), uiState.savedVideos.size, amoledAccent(Red600)) }

                            val displaySaved = if (showAllSaved) uiState.savedVideos else uiState.savedVideos.take(5)
                            items(displaySaved) { video ->
                                VideoBookmarkCard(
                                    video = video, isSaved = true, isRecent = false,
                                    onClick = { currentVideoUrl = video.url; isPlayingVideo = true },
                                    onSaveToggle = { viewModel.toggleSavedVideo(video) }
                                )
                            }
                            if (uiState.savedVideos.size > 5) {
                                item { ShowMoreButton(showAllSaved, uiState.savedVideos.size, amoledAccent(Red600),
                                    onToggle = { showAllSaved = !showAllSaved }) }
                            }
                            item { Spacer(Modifier.height(4.dp)) }
                        }

                        // ── Section header for current folder ──
                        if (pathStack.isNotEmpty()) {
                            item {
                                SectionHeader(Icons.Default.Folder, currentTopicPath, syllabusNodes.size, amoledAccent(Purple600))
                            }
                        }

                        // ── Empty State ──
                        if (syllabusNodes.isEmpty() && pathStack.isEmpty()) {
                            item {
                                EmptyState()
                            }
                        }

                        // ── Node Cards ──
                        items(syllabusNodes) { node ->
                            AnimatedVisibility(
                                visible = true,
                                enter = fadeIn(animationSpec = tween(300)) +
                                        slideInVertically(initialOffsetY = { it / 4 }, animationSpec = tween(300))
                            ) {
                                VideoSyllabusNodeCard(
                                    node = node,
                                    isInQueue = videoQueue.contains(buildSearchQuery(pathStack + node, uiState.userSettings)),
                                    onClick = {
                                        if (node.isTopic) {
                                            currentSearchQuery = buildSearchQuery(pathStack + node, uiState.userSettings)
                                        } else if (node.children != null) {
                                            navigationStack = navigationStack + listOf(syllabusNodes)
                                            pathStack = pathStack + node
                                            syllabusNodes = node.children
                                        }
                                    },
                                    onAddToQueue = {
                                        if (node.isTopic) {
                                            val query = buildSearchQuery(pathStack + node, uiState.userSettings)
                                            if (!videoQueue.contains(query)) {
                                                videoQueue.add(query)
                                            }
                                        }
                                    }
                                )
                            }
                        }

                        item { Spacer(Modifier.height(32.dp)) }
                    }
                }
            }
        }
    }

    if (showChannelDialog) {
        ChannelSettingsDialog(
            channels = uiState.userSettings.preferredYouTubeChannels.toMutableList(),
            onSave = { updatedChannels ->
                val active = if (uiState.userSettings.selectedYouTubeChannel in updatedChannels) {
                    uiState.userSettings.selectedYouTubeChannel
                } else {
                    updatedChannels.firstOrNull()
                }
                viewModel.updateSettings(
                    uiState.userSettings.copy(
                        preferredYouTubeChannels = updatedChannels,
                        selectedYouTubeChannel = active
                    )
                )
                showChannelDialog = false
            },
            onDismiss = { showChannelDialog = false }
        )
    }
}

// ─── Queue Bar ───

@Composable
private fun QueueBar(
    queries: List<String>,
    currentIndex: Int,
    isPlaying: Boolean,
    onPlayAll: () -> Unit,
    onRemoveItem: (Int) -> Unit,
    onClearAll: () -> Unit,
    onJumpToItem: (Int) -> Unit
) {
    Card(
        modifier = Modifier
            .fillMaxWidth()
            .padding(horizontal = 12.dp, vertical = 6.dp),
        shape = RoundedCornerShape(16.dp),
        colors = CardDefaults.cardColors(containerColor = amoledAccent(Red600).copy(alpha = 0.08f)),
        elevation = CardDefaults.cardElevation(defaultElevation = 2.dp)
    ) {
        Column(Modifier.padding(12.dp)) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                Icon(Icons.AutoMirrored.Filled.QueueMusic, null, tint = amoledAccent(Red600), modifier = Modifier.size(20.dp))
                Spacer(Modifier.width(8.dp))
                Text(
                    text = t("প্লেলিস্ট") + " (${queries.size})",
                    style = MaterialTheme.typography.titleSmall,
                    fontWeight = FontWeight.Bold,
                    color = amoledAccent(Red600),
                    modifier = Modifier.weight(1f)
                )
                TextButton(onClick = onClearAll, contentPadding = PaddingValues(horizontal = 6.dp, vertical = 0.dp)) {
                    Text(t("সব মুছুন"), fontSize = 11.sp, color = amoledAccent(Red600).copy(alpha = 0.7f))
                }
            }
            Spacer(Modifier.height(6.dp))
            // Show queued items as chips in a horizontal row
            LazyRow(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                items(queries.size) { index ->
                    val query = queries[index]
                    val isActive = isPlaying && index == currentIndex
                    InputChip(
                        selected = isActive,
                        onClick = { onJumpToItem(index) },
                        label = {
                            Text(
                                text = query.let { if (it.length > 18) it.take(18) + "..." else it },
                                fontSize = 10.sp,
                                maxLines = 1,
                                fontWeight = if (isActive) FontWeight.Bold else FontWeight.Normal
                            )
                        },
                        trailingIcon = {
                            IconButton(
                                onClick = { onRemoveItem(index) },
                                modifier = Modifier.size(16.dp)
                            ) {
                                Icon(Icons.Default.Close, null, tint = amoledAccent(Red600).copy(alpha = 0.6f),
                                    modifier = Modifier.size(12.dp))
                            }
                        },
                        shape = RoundedCornerShape(10.dp),
                        border = null,
                        colors = InputChipDefaults.inputChipColors(
                            containerColor = if (isActive) amoledAccent(Red600).copy(alpha = 0.15f) else MaterialTheme.colorScheme.surface,
                            labelColor = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    )
                }
            }
            Spacer(Modifier.height(8.dp))
            // Play All button
            Button(
                onClick = onPlayAll,
                modifier = Modifier.fillMaxWidth(),
                shape = RoundedCornerShape(12.dp),
                colors = ButtonDefaults.buttonColors(containerColor = amoledAccent(Red600)),
                enabled = !isPlaying
            ) {
                Icon(Icons.Default.PlayArrow, null, modifier = Modifier.size(18.dp))
                Spacer(Modifier.width(6.dp))
                Text(
                    if (isPlaying) t("চলছে...") else t("সব সার্চ করুন") + " (${queries.size})",
                    fontWeight = FontWeight.Bold
                )
            }
        }
    }
}

// ─── Player View ───

@Composable
private fun PlayerView(
    videoUrl: String,
    topicPath: String,
    viewModel: QuestionViewModel,
    isFullscreen: Boolean = false,
    onToggleFullscreen: () -> Unit = {},
    onBack: () -> Unit
) {
    val videoId = extractYouTubeVideoId(videoUrl)
    val isSaved = videoId?.let { viewModel.isVideoSaved(it) } ?: false
    val isEnglish = LocalAppLanguage.current == "English"
    val context = LocalContext.current
    val configuration = LocalConfiguration.current
    val isLandscape = configuration.orientation == Configuration.ORIENTATION_LANDSCAPE
    val effectivelyFullscreen = isFullscreen || isLandscape

    var showControls by remember { mutableStateOf(true) }
    var isPlayerLoading by remember(videoUrl) { mutableStateOf(true) }
    var playbackSpeed by remember { mutableFloatStateOf(1.0f) }
    var isPlaying by remember { mutableStateOf(true) }
    var playerWebView by remember { mutableStateOf<WebView?>(null) }

    val speedOptions = listOf(0.75f, 1.0f, 1.25f, 1.5f, 2.0f)

    // ── Auto-hide floating controls after 3.5s in fullscreen / landscape ──
    LaunchedEffect(effectivelyFullscreen, showControls) {
        if (effectivelyFullscreen && showControls) {
            delay(3500)
            showControls = false
        }
    }

    // ── Track watch history ──
    LaunchedEffect(videoId) {
        if (videoId != null) {
            viewModel.addToWatchHistory(
                VideoBookmark(
                    id = videoId, url = videoUrl,
                    title = topicPath.ifEmpty { if (isEnglish) "Video #${videoId.take(7)}" else "ভিডিও #${videoId.take(7)}" }
                )
            )
        }
    }

    val evalPlayerJs: (String) -> Unit = { js ->
        playerWebView?.post {
            playerWebView?.evaluateJavascript(js, null)
        }
    }

    val bgDark = Color(0xFF0B0F19)
    val cardDark = Color(0xFF131A2A)
    val accent = amoledAccent(Red600)

    // Single movable WebView instance so toggling fullscreen/portrait never
    // reloads or interrupts video playback.
    val sharedPlayerWebView = remember(videoUrl) {
        movableContentOf {
            Box(modifier = Modifier.fillMaxSize().background(Color.Black)) {
                VideoPlayerWebView(
                    videoUrl = videoUrl,
                    onWebViewReady = { playerWebView = it },
                    onLoadingChanged = { isPlayerLoading = it },
                    onEnterFullscreen = { if (!isFullscreen) onToggleFullscreen() },
                    onExitFullscreen = { if (isFullscreen) onToggleFullscreen() },
                    modifier = Modifier.fillMaxSize()
                )
                if (isPlayerLoading) {
                    Column(
                        modifier = Modifier
                            .fillMaxSize()
                            .background(Color.Black.copy(alpha = 0.65f)),
                        horizontalAlignment = Alignment.CenterHorizontally,
                        verticalArrangement = Arrangement.Center
                    ) {
                        CircularProgressIndicator(color = accent, modifier = Modifier.size(36.dp))
                        Spacer(Modifier.height(10.dp))
                        Text(
                            text = if (isEnglish) "Loading video..." else "ভিডিও লোড হচ্ছে...",
                            color = Color.White.copy(alpha = 0.85f),
                            fontSize = 12.sp
                        )
                    }
                }
            }
        }
    }

    if (effectivelyFullscreen) {
        // ── Fullscreen / Landscape Cinema Mode ──
        // WebView is 100% touchable (no full-screen blocking overlay over YouTube controls).
        Box(
            modifier = Modifier
                .fillMaxSize()
                .background(Color.Black)
        ) {
            sharedPlayerWebView()

            // Floating Top Controls Bar (auto-hides)
            AnimatedVisibility(
                visible = showControls,
                enter = fadeIn(tween(200)) + slideInVertically(initialOffsetY = { -it }),
                exit = fadeOut(tween(200)) + slideOutVertically(targetOffsetY = { -it }),
                modifier = Modifier
                    .align(Alignment.TopCenter)
                    .fillMaxWidth()
            ) {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .background(
                            Brush.verticalGradient(
                                listOf(Color.Black.copy(alpha = 0.78f), Color.Transparent)
                            )
                        )
                        .statusBarsPadding()
                        .displayCutoutPadding()
                        .padding(horizontal = 12.dp, vertical = 10.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    FilledIconButton(
                        onClick = onBack,
                        colors = IconButtonDefaults.filledIconButtonColors(
                            containerColor = Color.Black.copy(alpha = 0.55f),
                            contentColor = Color.White
                        ),
                        modifier = Modifier.size(40.dp)
                    ) {
                        Icon(Icons.AutoMirrored.Filled.ArrowBack, null, modifier = Modifier.size(20.dp))
                    }
                    Spacer(Modifier.width(10.dp))
                    Text(
                        text = topicPath.ifEmpty { t("ভিডিও প্লেয়ার") },
                        color = Color.White,
                        style = MaterialTheme.typography.titleSmall,
                        fontWeight = FontWeight.SemiBold,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                        modifier = Modifier.weight(1f)
                    )
                    Spacer(Modifier.width(8.dp))
                    // Speed Cycle Chip
                    Surface(
                        onClick = {
                            val nextIdx = (speedOptions.indexOf(playbackSpeed) + 1) % speedOptions.size
                            val next = speedOptions[nextIdx]
                            playbackSpeed = next
                            evalPlayerJs("window.bcsSetSpeed && window.bcsSetSpeed($next);")
                        },
                        shape = RoundedCornerShape(20.dp),
                        color = Color.White.copy(alpha = 0.18f)
                    ) {
                        Text(
                            text = "${playbackSpeed}x",
                            color = Color.White,
                            fontSize = 12.sp,
                            fontWeight = FontWeight.Bold,
                            modifier = Modifier.padding(horizontal = 10.dp, vertical = 6.dp)
                        )
                    }
                    Spacer(Modifier.width(6.dp))
                    if (videoId != null) {
                        val bookmark = VideoBookmark(
                            id = videoId, url = videoUrl,
                            title = topicPath.ifEmpty { "ভিডিও #${videoId.take(7)}" }
                        )
                        FilledIconButton(
                            onClick = { viewModel.toggleSavedVideo(bookmark) },
                            colors = IconButtonDefaults.filledIconButtonColors(
                                containerColor = if (isSaved) accent.copy(alpha = 0.9f) else Color.White.copy(alpha = 0.18f),
                                contentColor = Color.White
                            ),
                            modifier = Modifier.size(38.dp)
                        ) {
                            Icon(
                                if (isSaved) Icons.Default.Bookmark else Icons.Default.BookmarkBorder,
                                null,
                                modifier = Modifier.size(18.dp)
                            )
                        }
                        Spacer(Modifier.width(6.dp))
                    }
                    FilledIconButton(
                        onClick = onToggleFullscreen,
                        colors = IconButtonDefaults.filledIconButtonColors(
                            containerColor = Color.White.copy(alpha = 0.18f),
                            contentColor = Color.White
                        ),
                        modifier = Modifier.size(38.dp)
                    ) {
                        Icon(Icons.Default.FullscreenExit, t("ফুল স্ক্রিন বন্ধ"), modifier = Modifier.size(20.dp))
                    }
                }
            }

            // Small unobtrusive corner pill when floating controls are hidden
            AnimatedVisibility(
                visible = !showControls,
                enter = fadeIn(tween(250)),
                exit = fadeOut(tween(150)),
                modifier = Modifier
                    .align(Alignment.TopEnd)
                    .statusBarsPadding()
                    .displayCutoutPadding()
                    .padding(10.dp)
            ) {
                Surface(
                    onClick = { showControls = true },
                    shape = CircleShape,
                    color = Color.Black.copy(alpha = 0.5f),
                    border = BorderStroke(1.dp, Color.White.copy(alpha = 0.2f))
                ) {
                    Icon(
                        Icons.Default.Tune,
                        contentDescription = if (isEnglish) "Show Controls" else "কন্ট্রোল দেখান",
                        tint = Color.White,
                        modifier = Modifier.padding(8.dp).size(18.dp)
                    )
                }
            }
        }
    } else {
        // ── Portrait Mode: 16:9 Cinema Stage + Modern Transport & Info Panel ──
        Column(
            modifier = Modifier
                .fillMaxSize()
                .background(bgDark)
        ) {
            // Compact Top Header
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .statusBarsPadding()
                    .padding(horizontal = 8.dp, vertical = 6.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                IconButton(onClick = onBack) {
                    Icon(
                        Icons.AutoMirrored.Filled.ArrowBack,
                        contentDescription = "Back",
                        tint = Color.White
                    )
                }
                Text(
                    text = topicPath.ifEmpty { t("ভিডিও প্লেয়ার") },
                    color = Color.White,
                    style = MaterialTheme.typography.titleSmall,
                    fontWeight = FontWeight.SemiBold,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                    modifier = Modifier.weight(1f)
                )
                IconButton(onClick = { openVideoInExternalApp(context, videoUrl) }) {
                    Icon(
                        Icons.AutoMirrored.Filled.OpenInNew,
                        contentDescription = if (isEnglish) "Open in YouTube" else "YouTube-এ খুলুন",
                        tint = Color.White.copy(alpha = 0.85f),
                        modifier = Modifier.size(20.dp)
                    )
                }
            }

            // 16:9 Interactive Video Stage
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .aspectRatio(16f / 9f)
                    .background(Color.Black)
            ) {
                sharedPlayerWebView()
            }

            // Scrollable Modern Controls & Info Panel
            Column(
                modifier = Modifier
                    .weight(1f)
                    .fillMaxWidth()
                    .verticalScroll(rememberScrollState())
                    .navigationBarsPadding()
                    .padding(16.dp),
                verticalArrangement = Arrangement.spacedBy(14.dp)
            ) {
                // Quick Transport & Fullscreen Bar
                Surface(
                    shape = RoundedCornerShape(20.dp),
                    color = cardDark,
                    border = BorderStroke(1.dp, Color.White.copy(alpha = 0.08f))
                ) {
                    Column(
                        modifier = Modifier.padding(horizontal = 14.dp, vertical = 12.dp),
                        verticalArrangement = Arrangement.spacedBy(12.dp)
                    ) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceEvenly,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            IconButton(
                                onClick = { evalPlayerJs("window.bcsSeekBy && window.bcsSeekBy(-10);") }
                            ) {
                                Icon(Icons.Default.Replay10, "-10s", tint = Color.White, modifier = Modifier.size(26.dp))
                            }

                            FilledIconButton(
                                onClick = {
                                    isPlaying = !isPlaying
                                    evalPlayerJs("window.bcsPlayPause && window.bcsPlayPause();")
                                },
                                colors = IconButtonDefaults.filledIconButtonColors(
                                    containerColor = accent,
                                    contentColor = Color.White
                                ),
                                modifier = Modifier.size(50.dp)
                            ) {
                                Icon(
                                    if (isPlaying) Icons.Default.Pause else Icons.Default.PlayArrow,
                                    contentDescription = if (isPlaying) "Pause" else "Play",
                                    modifier = Modifier.size(28.dp)
                                )
                            }

                            IconButton(
                                onClick = { evalPlayerJs("window.bcsSeekBy && window.bcsSeekBy(10);") }
                            ) {
                                Icon(Icons.Default.Forward10, "+10s", tint = Color.White, modifier = Modifier.size(26.dp))
                            }

                            IconButton(onClick = onToggleFullscreen) {
                                Icon(
                                    Icons.Default.Fullscreen,
                                    contentDescription = t("ফুল স্ক্রিন"),
                                    tint = Color.White.copy(alpha = 0.9f),
                                    modifier = Modifier.size(26.dp)
                                )
                            }
                        }

                        // Playback Speed Pills
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.spacedBy(6.dp),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Icon(
                                Icons.Default.Speed,
                                contentDescription = null,
                                tint = Color.White.copy(alpha = 0.65f),
                                modifier = Modifier.size(16.dp)
                            )
                            Text(
                                text = if (isEnglish) "Speed" else "গতি",
                                color = Color.White.copy(alpha = 0.7f),
                                fontSize = 12.sp,
                                modifier = Modifier.padding(end = 4.dp)
                            )
                            speedOptions.forEach { rate ->
                                val selected = playbackSpeed == rate
                                Surface(
                                    onClick = {
                                        playbackSpeed = rate
                                        evalPlayerJs("window.bcsSetSpeed && window.bcsSetSpeed($rate);")
                                    },
                                    modifier = Modifier.weight(1f),
                                    shape = RoundedCornerShape(10.dp),
                                    color = if (selected) accent else Color.White.copy(alpha = 0.08f)
                                ) {
                                    Text(
                                        text = "${rate}x",
                                        color = Color.White,
                                        fontSize = 11.sp,
                                        fontWeight = if (selected) FontWeight.Bold else FontWeight.Medium,
                                        textAlign = androidx.compose.ui.text.style.TextAlign.Center,
                                        modifier = Modifier.padding(vertical = 6.dp)
                                    )
                                }
                            }
                        }
                    }
                }

                // Video Info & Quick Actions Card
                Surface(
                    shape = RoundedCornerShape(20.dp),
                    color = cardDark,
                    border = BorderStroke(1.dp, Color.White.copy(alpha = 0.08f))
                ) {
                    Column(
                        modifier = Modifier.padding(16.dp),
                        verticalArrangement = Arrangement.spacedBy(12.dp)
                    ) {
                        Text(
                            text = topicPath.ifEmpty { t("ভিডিও প্লেয়ার") },
                            color = Color.White,
                            fontSize = 16.sp,
                            fontWeight = FontWeight.Bold,
                            lineHeight = 22.sp
                        )
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.spacedBy(10.dp)
                        ) {
                            if (videoId != null) {
                                val bookmark = VideoBookmark(
                                    id = videoId, url = videoUrl,
                                    title = topicPath.ifEmpty { "ভিডিও #${videoId.take(7)}" }
                                )
                                Button(
                                    onClick = { viewModel.toggleSavedVideo(bookmark) },
                                    modifier = Modifier.weight(1f),
                                    shape = RoundedCornerShape(12.dp),
                                    colors = ButtonDefaults.buttonColors(
                                        containerColor = if (isSaved) accent else Color.White.copy(alpha = 0.12f),
                                        contentColor = Color.White
                                    )
                                ) {
                                    Icon(
                                        if (isSaved) Icons.Default.Bookmark else Icons.Default.BookmarkBorder,
                                        null,
                                        modifier = Modifier.size(18.dp)
                                    )
                                    Spacer(Modifier.width(6.dp))
                                    Text(
                                        if (isSaved) (if (isEnglish) "Saved" else "সেভ করা")
                                        else (if (isEnglish) "Save" else "সেভ করুন"),
                                        fontSize = 13.sp
                                    )
                                }
                            }

                            OutlinedButton(
                                onClick = {
                                    isPlayerLoading = true
                                    playerWebView?.reload()
                                },
                                modifier = Modifier.weight(1f),
                                shape = RoundedCornerShape(12.dp),
                                border = BorderStroke(1.dp, Color.White.copy(alpha = 0.2f)),
                                colors = ButtonDefaults.outlinedButtonColors(contentColor = Color.White)
                            ) {
                                Icon(Icons.Default.Refresh, null, modifier = Modifier.size(18.dp))
                                Spacer(Modifier.width(6.dp))
                                Text(if (isEnglish) "Reload" else "রিলোড", fontSize = 13.sp)
                            }
                        }

                        OutlinedButton(
                            onClick = { openVideoInExternalApp(context, videoUrl) },
                            modifier = Modifier.fillMaxWidth(),
                            shape = RoundedCornerShape(12.dp),
                            border = BorderStroke(1.dp, Color.White.copy(alpha = 0.2f)),
                            colors = ButtonDefaults.outlinedButtonColors(contentColor = Color.White)
                        ) {
                            Icon(Icons.AutoMirrored.Filled.OpenInNew, null, modifier = Modifier.size(18.dp))
                            Spacer(Modifier.width(8.dp))
                            Text(
                                if (isEnglish) "Watch in YouTube App" else "YouTube অ্যাপে দেখুন",
                                fontSize = 13.sp
                            )
                        }
                    }
                }
            }
        }
    }
}

// ─── Hero Header ───

@Composable
private fun HeroHeader(pathStack: List<SyllabusNode>, queueCount: Int = 0) {
    Box(
        modifier = Modifier
            .fillMaxWidth()
            .background(
                Brush.verticalGradient(listOf(
                    amoledAccent(Red600).copy(alpha = 0.08f),
                    amoledAccent(Purple600).copy(alpha = 0.04f),
                    Color.Transparent
                ))
            )
            .padding(top = 16.dp, bottom = 8.dp, start = 20.dp, end = 20.dp)
    ) {
        Column {
            Text(
                text = if (pathStack.isEmpty()) t("ভিডিও লাইব্রেরি") else pathStack.last().title,
                style = MaterialTheme.typography.headlineSmall,
                fontWeight = FontWeight.Bold,
                color = MaterialTheme.colorScheme.onBackground
            )
            Spacer(Modifier.height(4.dp))
            Text(
                text = t("ইউটিউবে বিসিএস সিলেবাসের ভিডিও দেখুন"),
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.outlineVariant
            )
        }
    }
}

// ─── Search Bar Card ───

@Composable
private fun SearchBarCard(
    userSettings: isr.offlineproject.bcsguru.model.UserSettings,
    onSearch: (String) -> Unit,
    onOpenChannelSettings: () -> Unit,
    onSelectChannel: (String?) -> Unit,
    onTogglePrefix: (Boolean) -> Unit
) {
    var text by remember { mutableStateOf("") }
    val channels = userSettings.preferredYouTubeChannels
    val prefixEnabled = userSettings.youtubeChannelPrefixEnabled
    val activeChannel = if (prefixEnabled) {
        if (!userSettings.selectedYouTubeChannel.isNullOrBlank() && userSettings.selectedYouTubeChannel in channels) {
            userSettings.selectedYouTubeChannel
        } else {
            channels.firstOrNull()
        }
    } else null

    fun submitSearch(rawQuery: String) {
        val query = rawQuery.trim()
        if (query.isBlank()) return
        val finalQuery = if (!activeChannel.isNullOrBlank() && !query.contains(activeChannel, ignoreCase = true)) {
            "$activeChannel $query"
        } else {
            query
        }
        onSearch(finalQuery)
    }

    Card(
        modifier = Modifier.fillMaxWidth().padding(horizontal = 16.dp, vertical = 8.dp),
        shape = RoundedCornerShape(20.dp),
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
        elevation = CardDefaults.cardElevation(defaultElevation = 2.dp)
    ) {
        Column(modifier = Modifier.padding(12.dp)) {
            // Search Input Box
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .background(
                        color = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.35f),
                        shape = RoundedCornerShape(14.dp)
                    )
                    .padding(horizontal = 12.dp, vertical = 6.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                Icon(
                    Icons.Default.Search,
                    contentDescription = null,
                    tint = MaterialTheme.colorScheme.primary,
                    modifier = Modifier.size(20.dp)
                )
                Spacer(Modifier.width(10.dp))
                BasicTextField(
                    value = text,
                    onValueChange = { text = it },
                    singleLine = true,
                    modifier = Modifier.weight(1f),
                    textStyle = MaterialTheme.typography.bodyMedium.copy(color = MaterialTheme.colorScheme.onSurface),
                    keyboardOptions = androidx.compose.foundation.text.KeyboardOptions(
                        imeAction = androidx.compose.ui.text.input.ImeAction.Search
                    ),
                    keyboardActions = androidx.compose.foundation.text.KeyboardActions(
                        onSearch = { submitSearch(text) }
                    ),
                    decorationBox = { innerTextField ->
                        Box {
                            if (text.isEmpty()) {
                                Text(
                                    if (activeChannel != null) t("[$activeChannel] এ খুঁজুন...") else t("ইউটিউবে খুঁজুন (যেমন: সন্ধি BCS)"),
                                    style = MaterialTheme.typography.bodyMedium,
                                    color = MaterialTheme.colorScheme.outlineVariant
                                )
                            }
                            innerTextField()
                        }
                    }
                )
                if (text.isNotBlank()) {
                    IconButton(
                        onClick = { submitSearch(text) },
                        modifier = Modifier.size(32.dp)
                    ) {
                        Icon(
                            Icons.AutoMirrored.Filled.ArrowForward,
                            contentDescription = "Search",
                            tint = amoledAccent(Red600),
                            modifier = Modifier.size(20.dp)
                        )
                    }
                }
            }

            // Channel Priority Quick Selector (shown only when user has added channels)
            if (channels.isNotEmpty()) {
                Spacer(Modifier.height(8.dp))
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Icon(
                        Icons.Default.Subscriptions,
                        contentDescription = null,
                        tint = if (prefixEnabled) amoledAccent(Red600) else Color.Gray,
                        modifier = Modifier.size(16.dp)
                    )
                    Spacer(Modifier.width(6.dp))
                    Text(
                        t("প্রায়োরিটি:"),
                        fontSize = 11.sp,
                        fontWeight = FontWeight.Bold,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                    Spacer(Modifier.width(6.dp))

                    LazyRow(
                        modifier = Modifier.weight(1f),
                        horizontalArrangement = Arrangement.spacedBy(6.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        // "None / General" chip
                        item(key = "none") {
                            FilterChip(
                                selected = !prefixEnabled || activeChannel == null,
                                onClick = {
                                    if (prefixEnabled && activeChannel != null) {
                                        onTogglePrefix(false)
                                    }
                                },
                                label = { Text(t("সাধারণ"), fontSize = 11.sp) },
                                shape = RoundedCornerShape(12.dp),
                                colors = FilterChipDefaults.filterChipColors(
                                    selectedContainerColor = MaterialTheme.colorScheme.surfaceVariant,
                                    selectedLabelColor = MaterialTheme.colorScheme.onSurfaceVariant
                                )
                            )
                        }

                        // Each channel chip
                        items(channels, key = { it }) { channel ->
                            val isSelected = prefixEnabled && channel == activeChannel
                            FilterChip(
                                selected = isSelected,
                                onClick = {
                                    onTogglePrefix(true)
                                    onSelectChannel(channel)
                                },
                                label = {
                                    Text(
                                        channel,
                                        fontSize = 11.sp,
                                        fontWeight = if (isSelected) FontWeight.Bold else FontWeight.Normal
                                    )
                                },
                                leadingIcon = if (isSelected) {
                                    { Icon(Icons.Default.Check, null, modifier = Modifier.size(14.dp)) }
                                } else null,
                                shape = RoundedCornerShape(12.dp),
                                colors = FilterChipDefaults.filterChipColors(
                                    selectedContainerColor = amoledAccent(Red600),
                                    selectedLabelColor = Color.White,
                                    selectedLeadingIconColor = Color.White
                                )
                            )
                        }

                        // Add channel chip
                        item(key = "add_channel") {
                            IconButton(
                                onClick = onOpenChannelSettings,
                                modifier = Modifier.size(28.dp)
                            ) {
                                Icon(
                                    Icons.Default.AddCircleOutline,
                                    contentDescription = t("চ্যানেল যোগ করুন"),
                                    tint = amoledAccent(Red600),
                                    modifier = Modifier.size(20.dp)
                                )
                            }
                        }
                    }

                    IconButton(
                        onClick = onOpenChannelSettings,
                        modifier = Modifier.size(28.dp)
                    ) {
                        Icon(
                            Icons.Default.Tune,
                            contentDescription = t("সেটিংস"),
                            tint = MaterialTheme.colorScheme.onSurfaceVariant,
                            modifier = Modifier.size(18.dp)
                        )
                    }
                }
            }
        }
    }
}

// ─── Stat Chip ───

@Composable
private fun StatChip(icon: ImageVector, label: String, gradient: Brush, modifier: Modifier = Modifier) {
    Surface(modifier = modifier, shape = RoundedCornerShape(12.dp), color = Color.Transparent) {
        Box(modifier = Modifier.background(gradient.let { it }).padding(horizontal = 10.dp, vertical = 8.dp)) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                Icon(icon, null, tint = Color.White, modifier = Modifier.size(14.dp).background(tealGradient(), CircleShape).padding(2.dp))
                Spacer(Modifier.width(4.dp))
                Text(label, fontSize = 10.sp, fontWeight = FontWeight.Medium, color = MaterialTheme.colorScheme.onSurfaceVariant)
            }
        }
    }
}

// ─── Section Header ───

@Composable
private fun SectionHeader(icon: ImageVector, title: String, count: Int, accentColor: Color) {
    Row(
        modifier = Modifier.fillMaxWidth().padding(horizontal = 20.dp, vertical = 12.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        Surface(modifier = Modifier.size(28.dp), shape = RoundedCornerShape(8.dp), color = accentColor.copy(alpha = 0.15f)) {
            Box(contentAlignment = Alignment.Center) {
                Icon(icon, null, tint = accentColor, modifier = Modifier.size(16.dp))
            }
        }
        Spacer(Modifier.width(10.dp))
        Text(title, style = MaterialTheme.typography.titleSmall, fontWeight = FontWeight.Bold,
            color = MaterialTheme.colorScheme.onSurface, maxLines = 1, overflow = TextOverflow.Ellipsis, modifier = Modifier.weight(1f))
        Surface(shape = RoundedCornerShape(8.dp), color = accentColor.copy(alpha = 0.12f)) {
            Text("$count", modifier = Modifier.padding(horizontal = 8.dp, vertical = 2.dp),
                fontSize = 11.sp, fontWeight = FontWeight.Bold, color = MaterialTheme.colorScheme.onSurfaceVariant)
        }
    }
}

// ─── Show More Button ───

@Composable
private fun ShowMoreButton(expanded: Boolean, total: Int, accentColor: Color, onToggle: () -> Unit) {
    Box(modifier = Modifier.fillMaxWidth().padding(horizontal = 16.dp), contentAlignment = Alignment.Center) {
        TextButton(onClick = onToggle) {
            Text(if (expanded) t("সংক্ষিপ্ত দেখুন") else t("আরও দেখুন") + " ($total)",
                color = accentColor, fontSize = 13.sp, fontWeight = FontWeight.Medium)
        }
    }
}

// ─── Empty State ───

@Composable
private fun EmptyState() {
    Box(
        modifier = Modifier.fillMaxWidth().padding(vertical = 48.dp, horizontal = 32.dp),
        contentAlignment = Alignment.Center
    ) {
        Column(horizontalAlignment = Alignment.CenterHorizontally) {
            Surface(modifier = Modifier.size(72.dp), shape = CircleShape, color = amoledAccent(Red600).copy(alpha = 0.1f)) {
                Box(contentAlignment = Alignment.Center) {
                    Icon(Icons.Default.VideoLibrary, null, tint = amoledAccent(Red600), modifier = Modifier.size(36.dp))
                }
            }
            Spacer(Modifier.height(20.dp))
            Text(t("সিলেবাস লোড হয়নি"), style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.Bold)
            Spacer(Modifier.height(6.dp))
            Text(t("পরে আবার চেষ্টা করুন"), style = MaterialTheme.typography.bodyMedium,
                color = MaterialTheme.colorScheme.outlineVariant, textAlign = TextAlign.Center)
        }
    }
}

// ─── Continue Watching Section ───

@Composable
private fun ContinueWatchingSection(
    videos: List<VideoBookmark>,
    onResume: (VideoBookmark) -> Unit
) {
    Column(
        modifier = Modifier
            .fillMaxWidth()
            .padding(top = 4.dp, bottom = 8.dp)
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 20.dp, vertical = 8.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            Surface(
                modifier = Modifier.size(28.dp),
                shape = RoundedCornerShape(8.dp),
                color = amoledAccent(Purple600).copy(alpha = 0.15f)
            ) {
                Box(contentAlignment = Alignment.Center) {
                    Icon(Icons.Default.PlayCircle, null, tint = amoledAccent(Purple600), modifier = Modifier.size(16.dp))
                }
            }
            Spacer(Modifier.width(10.dp))
            Text(
                t("চলমান ভিডিও"),
                style = MaterialTheme.typography.titleSmall,
                fontWeight = FontWeight.Bold,
                color = MaterialTheme.colorScheme.onSurface
            )
            Spacer(Modifier.width(8.dp))
            Surface(
                shape = RoundedCornerShape(8.dp),
                color = amoledAccent(Purple600).copy(alpha = 0.12f)
            ) {
                Text(
                    "${videos.size}",
                    modifier = Modifier.padding(horizontal = 8.dp, vertical = 2.dp),
                    fontSize = 11.sp,
                    fontWeight = FontWeight.Bold,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
            }
        }

        LazyRow(
            contentPadding = PaddingValues(horizontal = 16.dp),
            horizontalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            items(videos) { video ->
                ContinueWatchingCard(video = video, onResume = onResume)
            }
        }
    }
}

@Composable
private fun ContinueWatchingCard(
    video: VideoBookmark,
    onResume: (VideoBookmark) -> Unit
) {
    val dateFormat = remember { SimpleDateFormat("d MMM", java.util.Locale.getDefault()) }
    val dateStr = remember(video.lastWatchedAt) {
        try { dateFormat.format(Date(video.lastWatchedAt)) } catch (_: Exception) { "" }
    }

    Card(
        onClick = { onResume(video) },
        modifier = Modifier
            .width(200.dp)
            .heightIn(min = 80.dp),
        shape = RoundedCornerShape(16.dp),
        colors = CardDefaults.cardColors(
            containerColor = MaterialTheme.colorScheme.surface
        ),
        elevation = CardDefaults.cardElevation(defaultElevation = 2.dp)
    ) {
        Row(
            modifier = Modifier.padding(12.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            // Play icon placeholder
            Surface(
                modifier = Modifier.size(44.dp),
                shape = RoundedCornerShape(12.dp),
                color = amoledAccent(Purple600).copy(alpha = 0.1f)
            ) {
                Box(contentAlignment = Alignment.Center) {
                    Icon(
                        Icons.Default.PlayArrow,
                        null,
                        tint = amoledAccent(Purple600),
                        modifier = Modifier.size(24.dp)
                    )
                }
            }
            Spacer(Modifier.width(12.dp))
            Column(modifier = Modifier.weight(1f)) {
                Text(
                    video.title,
                    style = MaterialTheme.typography.bodySmall,
                    fontWeight = FontWeight.SemiBold,
                    maxLines = 2,
                    overflow = TextOverflow.Ellipsis,
                    color = MaterialTheme.colorScheme.onSurface
                )
                Spacer(Modifier.height(4.dp))
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Surface(
                        shape = RoundedCornerShape(4.dp),
                        color = amoledAccent(Purple600).copy(alpha = 0.1f)
                    ) {
                        Text(
                            dateStr,
                            modifier = Modifier.padding(horizontal = 6.dp, vertical = 2.dp),
                            fontSize = 9.sp,
                            fontWeight = FontWeight.Medium,
                            color = amoledAccent(Purple600)
                        )
                    }
                    Spacer(Modifier.width(6.dp))
                    FilledTonalIconButton(
                        onClick = { onResume(video) },
                        modifier = Modifier.size(24.dp),
                        colors = IconButtonDefaults.filledTonalIconButtonColors(
                            containerColor = amoledAccent(Purple600).copy(alpha = 0.12f),
                            contentColor = amoledAccent(Purple600)
                        )
                    ) {
                        Icon(
                            Icons.Default.PlayArrow,
                            null,
                            modifier = Modifier.size(14.dp)
                        )
                    }
                }
            }
        }
    }
}

// ──────────────────────────────────────────────
//  VideoBookmarkCard
// ──────────────────────────────────────────────

@Composable
fun VideoBookmarkCard(
    video: VideoBookmark,
    isSaved: Boolean,
    isRecent: Boolean,
    onClick: () -> Unit,
    onSaveToggle: () -> Unit
) {
    val dateFormat = remember { SimpleDateFormat("hh:mm a", java.util.Locale.getDefault()) }
    val dateStr = remember(video.lastWatchedAt) {
        try { dateFormat.format(Date(video.lastWatchedAt)) } catch (_: Exception) { "" }
    }
    val accentColor = if (isSaved) amoledAccent(Red600) else amoledAccent(Teal600)
    val accentBg = accentColor.copy(alpha = 0.08f)

    Card(
        onClick = onClick,
        modifier = Modifier.fillMaxWidth().padding(horizontal = 16.dp, vertical = 4.dp),
        shape = RoundedCornerShape(16.dp),
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
        elevation = CardDefaults.cardElevation(defaultElevation = 1.dp)
    ) {
        Row(modifier = Modifier.padding(12.dp), verticalAlignment = Alignment.CenterVertically) {
            Surface(modifier = Modifier.size(48.dp), shape = RoundedCornerShape(14.dp), color = accentBg) {
                Box(contentAlignment = Alignment.Center) {
                    Icon(if (isSaved) Icons.Default.Bookmark else Icons.Default.History, null,
                        tint = accentColor, modifier = Modifier.size(22.dp))
                }
            }
            Spacer(Modifier.width(14.dp))
            Column(modifier = Modifier.weight(1f)) {
                Text(video.title, style = MaterialTheme.typography.bodyMedium, fontWeight = FontWeight.SemiBold,
                    maxLines = 1, overflow = TextOverflow.Ellipsis, color = MaterialTheme.colorScheme.onSurface)
                Spacer(Modifier.height(2.dp))
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Surface(shape = RoundedCornerShape(4.dp), color = accentBg) {
                        Text(
                            if (isRecent) t("দেখেছেন ") + dateStr else t("সংরক্ষিত"),
                            modifier = Modifier.padding(horizontal = 6.dp, vertical = 2.dp),
                            fontSize = 10.sp, fontWeight = FontWeight.Medium, color = accentColor
                        )
                    }
                    Spacer(Modifier.width(6.dp))
                    Text(video.id.take(7), fontSize = 9.sp, fontFamily = FontFamily.Monospace,
                        color = MaterialTheme.colorScheme.outlineVariant)
                }
            }
            Spacer(Modifier.width(8.dp))
            FilledIconButton(onClick = onSaveToggle,
                colors = IconButtonDefaults.filledIconButtonColors(
                    containerColor = if (isSaved) amoledAccent(Red600).copy(alpha = 0.12f) else Color.Transparent,
                    contentColor = if (isSaved) amoledAccent(Red600) else MaterialTheme.colorScheme.outlineVariant),
                modifier = Modifier.size(36.dp)) {
                Icon(if (isSaved) Icons.Default.Bookmark else Icons.Default.BookmarkBorder, null, modifier = Modifier.size(18.dp))
            }
            Spacer(Modifier.width(4.dp))
            FilledIconButton(onClick = onClick,
                colors = IconButtonDefaults.filledIconButtonColors(
                    containerColor = amoledAccent(Red600).copy(alpha = 0.12f), contentColor = amoledAccent(Red600)),
                modifier = Modifier.size(36.dp)) {
                Icon(Icons.Default.PlayArrow, null, modifier = Modifier.size(20.dp))
            }
        }
    }
}

// ─── VideoSyllabusNodeCard ───

@Composable
fun VideoSyllabusNodeCard(
    node: SyllabusNode,
    isInQueue: Boolean = false,
    onClick: () -> Unit,
    onAddToQueue: () -> Unit = {}
) {
    val subjectInfo = getSubjectInfo(node.title)
    val nodeColor = subjectInfo?.color ?: amoledAccent(Purple600)

    Card(
        onClick = onClick,
        modifier = Modifier.fillMaxWidth().padding(horizontal = 16.dp, vertical = 4.dp),
        shape = RoundedCornerShape(16.dp),
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
        elevation = CardDefaults.cardElevation(defaultElevation = 1.dp, pressedElevation = 4.dp)
    ) {
        Row(modifier = Modifier.padding(14.dp), verticalAlignment = Alignment.CenterVertically) {
            Surface(modifier = Modifier.size(52.dp), shape = RoundedCornerShape(14.dp), color = nodeColor.copy(alpha = 0.1f)) {
                Box(contentAlignment = Alignment.Center) {
                    Icon(if (node.isTopic) Icons.Default.PlayCircle else Icons.Default.Folder, null,
                        tint = nodeColor, modifier = Modifier.size(26.dp))
                }
            }
            Spacer(Modifier.width(16.dp))
            Column(modifier = Modifier.weight(1f)) {
                Text(node.title, style = MaterialTheme.typography.bodyLarge, fontWeight = FontWeight.SemiBold,
                    maxLines = 1, overflow = TextOverflow.Ellipsis, color = MaterialTheme.colorScheme.onSurface)
                Spacer(Modifier.height(2.dp))
                if (node.isTopic) {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Surface(shape = RoundedCornerShape(6.dp), color = amoledAccent(Red600).copy(alpha = 0.1f)) {
                            Text(t("ইউটিউবে দেখুন"),
                                modifier = Modifier.padding(horizontal = 8.dp, vertical = 2.dp),
                                fontSize = 11.sp, fontWeight = FontWeight.Medium, color = amoledAccent(Red600))
                        }
                        if (isInQueue) {
                            Spacer(Modifier.width(6.dp))
                            Surface(shape = RoundedCornerShape(6.dp), color = amoledAccent(Teal600).copy(alpha = 0.1f)) {
                                Text(t("যুক্ত"),
                                    modifier = Modifier.padding(horizontal = 6.dp, vertical = 2.dp),
                                    fontSize = 10.sp, fontWeight = FontWeight.Bold, color = amoledAccent(Teal600))
                            }
                        }
                    }
                } else {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Icon(Icons.Default.School, null, modifier = Modifier.size(12.dp), tint = MaterialTheme.colorScheme.outlineVariant)
                        Spacer(Modifier.width(4.dp))
                        Text("${node.children?.size ?: 0}" + t(" টি টপিক"), style = MaterialTheme.typography.labelMedium,
                            color = MaterialTheme.colorScheme.outlineVariant)
                    }
                }
            }
            // Action buttons
            if (node.isTopic) {
                // Add to Queue button
                FilledTonalIconButton(
                    onClick = onAddToQueue,
                    modifier = Modifier.size(32.dp),
                    colors = IconButtonDefaults.filledTonalIconButtonColors(
                        containerColor = if (isInQueue) amoledAccent(Teal600).copy(alpha = 0.15f) else MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.5f),
                        contentColor = if (isInQueue) amoledAccent(Teal600) else MaterialTheme.colorScheme.outlineVariant
                    )
                ) {
                    Icon(
                        imageVector = if (isInQueue) Icons.Default.CheckCircle else Icons.AutoMirrored.Filled.QueueMusic,
                        contentDescription = if (isInQueue) t("যুক্ত") else t("প্লেলিস্টে যুক্ত করুন"),
                        modifier = Modifier.size(18.dp)
                    )
                }
                Spacer(Modifier.width(6.dp))
            }
            Icon(
                imageVector = if (!node.isTopic) Icons.Default.ChevronRight else Icons.Default.PlayCircle,
                contentDescription = null,
                tint = if (!node.isTopic) MaterialTheme.colorScheme.outlineVariant else amoledAccent(Red600),
                modifier = Modifier.size(if (!node.isTopic) 22.dp else 28.dp)
            )
        }
    }
}

// ─── Helpers ───

private fun buildSearchQuery(
    path: List<SyllabusNode>,
    userSettings: isr.offlineproject.bcsguru.model.UserSettings = isr.offlineproject.bcsguru.model.UserSettings()
): String {
    val parts = path.takeLast(3).map { it.title.trim() }
    val baseQuery = (parts + listOf("BCS", "lecture")).joinToString(" ")
    // Prepend the active/preferred channel name as search prefix — YouTube's ranking algorithm
    // prioritizes results from that channel when the channel name is prepended.
    if (userSettings.youtubeChannelPrefixEnabled) {
        val channelPrefix = if (!userSettings.selectedYouTubeChannel.isNullOrBlank() &&
            userSettings.selectedYouTubeChannel in userSettings.preferredYouTubeChannels) {
            userSettings.selectedYouTubeChannel
        } else {
            userSettings.preferredYouTubeChannels.firstOrNull()
        }
        if (!channelPrefix.isNullOrBlank()) {
            return "$channelPrefix $baseQuery"
        }
    }
    return baseQuery
}

// ──────────────────────────────────────────────
//  YouTubeWebView (unified — search + browse)
// ──────────────────────────────────────────────

/**
 * Unified WebView for all YouTube pages — search results or free browsing.
 *
 * Merges the old YouTubeSearchWebView and YouTubeBrowserWebView:
 * - Loads any YouTube URL via `initialUrl` (search results, home page, etc.)
 * - Applies AdBlocker.injectAll() on each page load
 * - Intercepts video clicks via shouldOverrideUrlLoading using extractYouTubeVideoId
 * - Optionally blocks non-YouTube domains (for browsing mode)
 * - Blocks ad/tracker requests via shouldInterceptRequest
 */
@SuppressLint("SetJavaScriptEnabled")
@Composable
fun YouTubeWebView(
    initialUrl: String,
    blockNonYouTubeDomains: Boolean = false,
    onLoadingStateChanged: (Boolean) -> Unit,
    onProgressChanged: (Int) -> Unit,
    onVideoSelected: (String) -> Unit,
    modifier: Modifier = Modifier
) {
    AndroidView(
        factory = { ctx ->
            try {
                WebView(ctx).apply {
                settings.javaScriptEnabled = true
                settings.domStorageEnabled = true
                settings.loadWithOverviewMode = true
                settings.useWideViewPort = true
                settings.mediaPlaybackRequiresUserGesture = false
                settings.userAgentString = settings.userAgentString
                    .replace("; wv", "").replace("; wv)", ")")

                // ── Privacy first: no cookies, no tracking ──
                AdBlocker.configurePrivacy(this)
                settings.javaScriptEnabled = true

                webViewClient = object : WebViewClient() {
                    override fun onPageStarted(view: WebView?, url: String?, favicon: Bitmap?) {
                        onLoadingStateChanged(true)
                    }

                    override fun onPageFinished(view: WebView?, url: String?) {
                        onLoadingStateChanged(false)
                        // Inject CSS/JS blockers + header hider on each page
                        if (view != null) AdBlocker.injectAll(view)
                    }

                    override fun shouldOverrideUrlLoading(
                        view: WebView?,
                        request: WebResourceRequest?
                    ): Boolean {
                        val url = request?.url?.toString() ?: return false
                        // Network kill switch: swallow every navigation.
                        if (NetworkGate.isBlocked()) return true
                        // Intercept video URLs → play in-app
                        if (extractYouTubeVideoId(url) != null) {
                            onVideoSelected(url)
                            return true
                        }
                        // Optional: block non-YouTube domains from loading in the WebView
                        if (blockNonYouTubeDomains) {
                            val host = request.url.host ?: return false
                            if (!host.contains("youtube.com") && !host.contains("ytimg.com") &&
                                !host.contains("googlevideo.com") && !host.contains("ggpht.com") &&
                                !host.contains("gstatic.com") && !host.contains("google.com")) {
                                openVideoInExternalApp(ctx, url)
                                return true
                            }
                        }
                        return false
                    }

                    override fun shouldInterceptRequest(
                        view: WebView?,
                        request: WebResourceRequest?
                    ): android.webkit.WebResourceResponse? {
                        // Network kill switch: refuse every request.
                        if (NetworkGate.isBlocked()) return NetworkGate.blockedResponse()
                        if (AdBlocker.shouldBlockRequest(request)) {
                            return android.webkit.WebResourceResponse(
                                "text/plain", "UTF-8",
                                java.io.ByteArrayInputStream("".toByteArray())
                            )
                        }
                        return null
                    }
                }

                var customView: View? = null
                var customViewCallback: WebChromeClient.CustomViewCallback? = null

                webChromeClient = object : WebChromeClient() {
                    override fun onProgressChanged(view: WebView?, progress: Int) {
                        onProgressChanged(progress)
                    }

                    override fun onShowCustomView(view: View?, callback: CustomViewCallback?) {
                        customView = view
                        customViewCallback = callback
                        if (view != null) {
                            val activity = (ctx as? Activity)
                            val decor = activity?.window?.decorView as? ViewGroup
                            decor?.addView(
                                view,
                                ViewGroup.LayoutParams(
                                    ViewGroup.LayoutParams.MATCH_PARENT,
                                    ViewGroup.LayoutParams.MATCH_PARENT
                                )
                            )
                        }
                    }

                    override fun onHideCustomView() {
                        if (customView != null) {
                            val activity = (ctx as? Activity)
                            val decor = activity?.window?.decorView as? ViewGroup
                            decor?.removeView(customView)
                            customView = null
                            customViewCallback?.onCustomViewHidden()
                            customViewCallback = null
                        }
                    }
                }

                layoutParams = ViewGroup.LayoutParams(
                    ViewGroup.LayoutParams.MATCH_PARENT,
                    ViewGroup.LayoutParams.MATCH_PARENT
                )
                if (!NetworkGate.isBlocked()) loadUrl(initialUrl)
                }
            } catch (_: Throwable) {
                onLoadingStateChanged(false)
                webViewUnavailableFallback(ctx, dark = false)
            }
        },
        modifier = modifier,
        onRelease = {
            (it as? WebView)?.destroy()
        }
    )
}

// ──────────────────────────────────────────────
//  VideoPlayerWebView (YouTube embed)
// ──────────────────────────────────────────────

@SuppressLint("SetJavaScriptEnabled")
@Composable
fun VideoPlayerWebView(
    videoUrl: String,
    modifier: Modifier = Modifier,
    onWebViewReady: (WebView) -> Unit = {},
    onLoadingChanged: (Boolean) -> Unit = {},
    onEnterFullscreen: () -> Unit = {},
    onExitFullscreen: () -> Unit = {}
) {
    val videoId = remember(videoUrl) { extractYouTubeVideoId(videoUrl) }
    val embedUrl = remember(videoUrl, videoId) {
        if (videoId != null) {
            "https://www.youtube.com/embed/$videoId?autoplay=1&rel=0&modestbranding=1&playsinline=1&enablejsapi=1&fs=1&origin=https://www.youtube.com"
        } else {
            videoUrl
        }
    }
    val playerHtml = remember(embedUrl, videoId) {
        """<!DOCTYPE html>
<html><head>
<meta name="viewport" content="width=device-width, initial-scale=1.0, maximum-scale=1.0, user-scalable=no">
<style>
*{margin:0;padding:0;box-sizing:border-box}
html,body{background:#000;width:100%;height:100%;display:flex;align-items:center;justify-content:center;overflow:hidden}
iframe{width:100%;height:100%;border:none}
</style>
</head><body>
<iframe id="yt_iframe" src="$embedUrl" allow="autoplay; encrypted-media; fullscreen" allowfullscreen></iframe>
<script>
var bcsPlaying = true;
var bcsCurrentTime = 0;
function bcsSendCmd(func, args) {
  var frame = document.getElementById('yt_iframe');
  if (!frame || !frame.contentWindow) return;
  frame.contentWindow.postMessage(JSON.stringify({
    event: 'command',
    func: func,
    args: args || []
  }), '*');
}
window.addEventListener('message', function(e) {
  try {
    var data = typeof e.data === 'string' ? JSON.parse(e.data) : e.data;
    if (data && data.event === 'infoDelivery' && data.info) {
      if (typeof data.info.currentTime === 'number') bcsCurrentTime = data.info.currentTime;
      if (typeof data.info.playerState === 'number') bcsPlaying = (data.info.playerState === 1 || data.info.playerState === 3);
    }
  } catch(_) {}
});
(function subscribeInfo() {
  var frame = document.getElementById('yt_iframe');
  if (frame && frame.contentWindow) {
    frame.contentWindow.postMessage(JSON.stringify({ event: 'listening', id: 1 }), '*');
  }
  setTimeout(subscribeInfo, 1500);
})();
window.bcsPlayPause = function() {
  if (bcsPlaying) {
    bcsSendCmd('pauseVideo');
    bcsPlaying = false;
  } else {
    bcsSendCmd('playVideo');
    bcsPlaying = true;
  }
};
window.bcsSeekBy = function(sec) {
  var target = Math.max(0, bcsCurrentTime + sec);
  bcsCurrentTime = target;
  bcsSendCmd('seekTo', [target, true]);
};
window.bcsSetSpeed = function(rate) {
  bcsSendCmd('setPlaybackRate', [rate]);
};
</script>
</body></html>"""
    }

    AndroidView(
        factory = { ctx ->
            try {
                var customView: View? = null
                var customViewCallback: WebChromeClient.CustomViewCallback? = null

                WebView(ctx).apply {
                setBackgroundColor(android.graphics.Color.BLACK)
                settings.javaScriptEnabled = true
                settings.domStorageEnabled = true
                settings.loadWithOverviewMode = true
                settings.useWideViewPort = true
                settings.mediaPlaybackRequiresUserGesture = false
                settings.userAgentString = settings.userAgentString.replace("; wv", "").replace("; wv)", ")")
                // ── Privacy first: no cookies, no tracking, no history ──
                AdBlocker.configurePrivacy(this)

                webViewClient = object : WebViewClient() {
                    override fun onPageStarted(view: WebView?, url: String?, favicon: Bitmap?) {
                        onLoadingChanged(true)
                    }
                    override fun onPageFinished(view: WebView?, url: String?) {
                        onLoadingChanged(false)
                        if (view != null) AdBlocker.injectAll(view)
                    }
                    override fun shouldInterceptRequest(view: WebView?, request: WebResourceRequest?): android.webkit.WebResourceResponse? {
                        // Network kill switch: refuse every request.
                        if (NetworkGate.isBlocked()) return NetworkGate.blockedResponse()
                        if (AdBlocker.shouldBlockRequest(request)) {
                            return android.webkit.WebResourceResponse("text/plain", "UTF-8",
                                java.io.ByteArrayInputStream("".toByteArray()))
                        }
                        return null
                    }
                }
                webChromeClient = object : WebChromeClient() {
                    override fun onShowCustomView(view: View?, callback: CustomViewCallback?) {
                        customView = view
                        customViewCallback = callback
                        onEnterFullscreen()
                        if (view != null) {
                            var c: android.content.Context? = ctx
                            var act: Activity? = null
                            while (c is android.content.ContextWrapper) {
                                if (c is Activity) { act = c; break }
                                c = c.baseContext
                            }
                            if (act == null) act = c as? Activity
                            val decor = act?.window?.decorView as? ViewGroup
                            decor?.addView(
                                view,
                                ViewGroup.LayoutParams(
                                    ViewGroup.LayoutParams.MATCH_PARENT,
                                    ViewGroup.LayoutParams.MATCH_PARENT
                                )
                            )
                        }
                    }

                    override fun onHideCustomView() {
                        if (customView != null) {
                            var c: android.content.Context? = ctx
                            var act: Activity? = null
                            while (c is android.content.ContextWrapper) {
                                if (c is Activity) { act = c; break }
                                c = c.baseContext
                            }
                            if (act == null) act = c as? Activity
                            val decor = act?.window?.decorView as? ViewGroup
                            decor?.removeView(customView)
                            customView = null
                            customViewCallback?.onCustomViewHidden()
                            customViewCallback = null
                        }
                        onExitFullscreen()
                    }
                }
                layoutParams = ViewGroup.LayoutParams(ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.MATCH_PARENT)
                onWebViewReady(this)
                if (!NetworkGate.isBlocked()) {
                    loadDataWithBaseURL("https://www.youtube.com", playerHtml, "text/html", "UTF-8", null)
                } else {
                    onLoadingChanged(false)
                }
                }
            } catch (_: Throwable) {
                onLoadingChanged(false)
                webViewUnavailableFallback(ctx, dark = true)
            }
        },
        modifier = modifier.fillMaxSize(),
        onRelease = { webView ->
            (webView as? WebView)?.destroy()
        }
    )
}

private fun webViewUnavailableFallback(ctx: android.content.Context, dark: Boolean): View {
    return android.widget.TextView(ctx).apply {
        text = "এই ডিভাইসে WebView উপলব্ধ নয় বা আপডেট হচ্ছে।"
        gravity = android.view.Gravity.CENTER
        setPadding(48, 48, 48, 48)
        if (dark) {
            setBackgroundColor(android.graphics.Color.BLACK)
            setTextColor(android.graphics.Color.WHITE)
        }
    }
}

// ─── External App Launcher ───

/** Try to open a YouTube video URL in an external app.
 *  Priority: 1. Official YouTube app  2. Litube (YouTube frontend)  3. Browser.
 *  @param context  Used to start the Activity (must have FLAG_ACTIVITY_NEW_TASK if not from an Activity).
 *  @param videoUrl Full YouTube URL (e.g. https://www.youtube.com/watch?v=...).
 */
private fun openVideoInExternalApp(context: android.content.Context, videoUrl: String) {
    // 1. Official YouTube app
    try {
        context.startActivity(Intent(Intent.ACTION_VIEW, Uri.parse(videoUrl)).apply {
            setPackage("com.google.android.youtube")
            addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
        })
        return
    } catch (_: Exception) {}
    // 2. Litube — open-source YouTube frontend
    try {
        context.startActivity(Intent(Intent.ACTION_VIEW, Uri.parse(videoUrl)).apply {
            setPackage("com.hhst.youtubelite")
            addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
        })
        return
    } catch (_: Exception) {}
    // 3. Any browser (last resort)
    try {
        context.startActivity(Intent(Intent.ACTION_VIEW, Uri.parse(videoUrl)).apply {
            addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
        })
    } catch (_: Exception) {}
}

// ─── Utility ───

private fun extractYouTubeVideoId(url: String): String? {
    val patterns = listOf(
        Regex("""(?:youtube\.com/watch\?.*v=|youtu\.be/|youtube\.com/embed/|m\.youtube\.com/watch\?.*v=)([a-zA-Z0-9_-]{11})"""),
        Regex("""[?&]v=([a-zA-Z0-9_-]{11})""")
    )
    for (pattern in patterns) {
        val match = pattern.find(url)
        if (match != null) return match.groupValues[1]
    }
    return null
}
