package isr.offlineproject.bcsguru.ui.screens

import android.annotation.SuppressLint
import android.graphics.Bitmap
import android.view.MotionEvent
import android.view.ViewGroup
import android.webkit.WebChromeClient
import android.webkit.WebView
import android.webkit.WebViewClient
import androidx.compose.animation.*
import androidx.compose.animation.core.*
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.gestures.awaitEachGesture
import androidx.compose.foundation.gestures.awaitFirstDown
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardActions
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.automirrored.filled.ArrowForward
import androidx.compose.material.icons.filled.*
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.focus.FocusRequester
import androidx.compose.ui.focus.focusRequester
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.input.pointer.PointerEventPass
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.platform.LocalSoftwareKeyboardController
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.viewinterop.AndroidView
import isr.offlineproject.bcsguru.utils.NetworkGate
import java.net.URLEncoder

// ─────────────────────────────────────────────────────────────────────────────
// Swipe-Up Gesture Modifier
// Detects upward swipe gestures without interfering with taps or horizontal drags
// ─────────────────────────────────────────────────────────────────────────────

fun Modifier.detectSwipeUpGesture(
    thresholdPx: Float = 35f,
    onSwipeUp: () -> Unit
): Modifier = this.pointerInput(Unit) {
    awaitEachGesture {
        val down = awaitFirstDown(requireUnconsumed = false, pass = PointerEventPass.Initial)
        var totalDragY = 0f
        var triggered = false
        while (true) {
            val event = awaitPointerEvent(pass = PointerEventPass.Initial)
            val change = event.changes.firstOrNull { it.id == down.id } ?: break
            if (!change.pressed) break
            val deltaY = change.position.y - change.previousPosition.y
            totalDragY += deltaY
            // Upward swipe has negative deltaY
            if (totalDragY < -thresholdPx && !triggered) {
                triggered = true
                change.consume()
                onSwipeUp()
                break
            }
        }
        if (triggered) {
            // Consume remaining events until finger is lifted to avoid accidental clicks
            while (true) {
                val event = awaitPointerEvent(pass = PointerEventPass.Initial)
                val change = event.changes.firstOrNull { it.id == down.id } ?: break
                change.consume()
                if (!change.pressed) break
            }
        }
    }
}

// ─────────────────────────────────────────────────────────────────────────────
// Neutral Bottom Swipe Bar — shown when bottom navigation bar is NOT visible
// Prevents accidental scrolling or Android system home gesture navigation
// ─────────────────────────────────────────────────────────────────────────────

@Composable
fun NeutralBottomSwipeBar(
    onSwipeUp: () -> Unit,
    modifier: Modifier = Modifier
) {
    Surface(
        modifier = modifier
            .fillMaxWidth()
            .navigationBarsPadding(),
        color = MaterialTheme.colorScheme.surface,
        tonalElevation = 2.dp,
        shadowElevation = 3.dp
    ) {
        Box(
            modifier = Modifier
                .fillMaxWidth()
                .height(34.dp)
                .detectSwipeUpGesture(thresholdPx = 25f) { onSwipeUp() }
                .clickable(
                    interactionSource = remember { MutableInteractionSource() },
                    indication = null
                ) { onSwipeUp() },
            contentAlignment = Alignment.Center
        ) {
            // Sleek pill handle indicator
            Box(
                modifier = Modifier
                    .width(44.dp)
                    .height(4.dp)
                    .clip(CircleShape)
                    .background(MaterialTheme.colorScheme.onSurface.copy(alpha = 0.35f))
            )
        }
    }
}

// ─────────────────────────────────────────────────────────────────────────────
// Fallback Swipe-Up Gesture Zone at screen bottom edge
// ─────────────────────────────────────────────────────────────────────────────

@Composable
fun SwipeUpGestureZone(
    onSwipeUp: () -> Unit,
    modifier: Modifier = Modifier
) {
    Box(
        modifier = modifier
            .fillMaxWidth()
            .height(36.dp)
            .detectSwipeUpGesture(thresholdPx = 25f) { onSwipeUp() }
    )
}

// ─────────────────────────────────────────────────────────────────────────────
// Floating Search Bar — 50% transparent overlay with IME padding and engine picker
// ─────────────────────────────────────────────────────────────────────────────

@Composable
fun GlobalSearchBar(
    visible: Boolean,
    searchEngine: String = "google",
    searchEngineScope: String = "both",
    onDismiss: () -> Unit,
    onSearch: (String) -> Unit,
    onUpdateEngine: ((engine: String, scope: String) -> Unit)? = null
) {
    val focusRequester = remember { FocusRequester() }
    val keyboardController = LocalSoftwareKeyboardController.current
    var queryText by remember { mutableStateOf("") }
    var showEngineMenu by remember { mutableStateOf(false) }
    var activeScope by remember(searchEngineScope) { mutableStateOf(searchEngineScope) }

    val engineName = when (searchEngine) {
        "bing" -> "Bing"
        "duckduckgo" -> "DuckDuckGo"
        "brave" -> "Brave"
        "perplexity" -> "Perplexity"
        else -> "Google"
    }
    val engineColor = when (searchEngine) {
        "bing" -> Color(0xFF0078D4)
        "duckduckgo" -> Color(0xFFDE5833)
        "brave" -> Color(0xFFFB542B)
        "perplexity" -> Color(0xFF20808D)
        else -> Color(0xFF4285F4)
    }

    AnimatedVisibility(
        visible = visible,
        enter = slideInVertically(initialOffsetY = { it }) + fadeIn(animationSpec = tween(200)),
        exit = slideOutVertically(targetOffsetY = { it }) + fadeOut(animationSpec = tween(150))
    ) {
        // Fullscreen container with dim backdrop to dismiss on tap-outside
        Box(
            modifier = Modifier
                .fillMaxSize()
                .background(Color.Black.copy(alpha = 0.25f))
                .clickable(
                    interactionSource = remember { MutableInteractionSource() },
                    indication = null
                ) {
                    keyboardController?.hide()
                    queryText = ""
                    onDismiss()
                },
            contentAlignment = Alignment.BottomCenter
        ) {
            // Floating 25% transparent card (no glassmorphism, 75% opacity) above keyboard & nav bar
            Card(
                shape = RoundedCornerShape(28.dp),
                colors = CardDefaults.cardColors(
                    containerColor = MaterialTheme.colorScheme.surface.copy(alpha = 0.75f)
                ),
                elevation = CardDefaults.cardElevation(defaultElevation = 6.dp),
                modifier = Modifier
                    .fillMaxWidth()
                    .navigationBarsPadding()
                    .imePadding()
                    .padding(horizontal = 16.dp, vertical = 12.dp)
                    .clickable(
                        interactionSource = remember { MutableInteractionSource() },
                        indication = null
                    ) { /* prevent backdrop tap dismissal */ }
            ) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 8.dp, vertical = 4.dp)
                ) {
                    // Search engine icon + quick switcher button
                    Box {
                        Surface(
                            shape = CircleShape,
                            color = engineColor.copy(alpha = 0.15f),
                            modifier = Modifier
                                .size(36.dp)
                                .clickable { showEngineMenu = true }
                        ) {
                            Box(contentAlignment = Alignment.Center) {
                                Icon(
                                    Icons.Default.TravelExplore,
                                    contentDescription = "Search Engine: $engineName",
                                    tint = engineColor,
                                    modifier = Modifier.size(20.dp)
                                )
                            }
                        }

                        // Dropdown for quick search engine selection
                        DropdownMenu(
                            expanded = showEngineMenu,
                            onDismissRequest = { showEngineMenu = false }
                        ) {
                            Text(
                                text = "সার্চ ইঞ্জিন নির্বাচন:",
                                fontSize = 12.sp,
                                fontWeight = FontWeight.Bold,
                                modifier = Modifier.padding(horizontal = 12.dp, vertical = 6.dp),
                                color = MaterialTheme.colorScheme.primary
                            )
                            val engines = listOf(
                                "google" to "Google",
                                "bing" to "Bing",
                                "duckduckgo" to "DuckDuckGo",
                                "brave" to "Brave Search",
                                "perplexity" to "Perplexity"
                            )
                            engines.forEach { (key, name) ->
                                DropdownMenuItem(
                                    text = {
                                        Text(
                                            name,
                                            fontWeight = if (searchEngine == key) FontWeight.Bold else FontWeight.Normal
                                        )
                                    },
                                    leadingIcon = {
                                        RadioButton(
                                            selected = searchEngine == key,
                                            onClick = null
                                        )
                                    },
                                    onClick = {
                                        onUpdateEngine?.invoke(key, activeScope)
                                        showEngineMenu = false
                                    }
                                )
                            }

                            HorizontalDivider(modifier = Modifier.padding(vertical = 4.dp))

                            Text(
                                text = "প্রয়োগ হবে:",
                                fontSize = 11.sp,
                                fontWeight = FontWeight.SemiBold,
                                color = MaterialTheme.colorScheme.onSurfaceVariant,
                                modifier = Modifier.padding(horizontal = 12.dp, vertical = 4.dp)
                            )
                            DropdownMenuItem(
                                text = {
                                    Text(
                                        "শুধু গ্লোবাল সার্চ",
                                        fontWeight = if (activeScope == "global") FontWeight.Bold else FontWeight.Normal,
                                        fontSize = 13.sp
                                    )
                                },
                                leadingIcon = {
                                    RadioButton(
                                        selected = activeScope == "global",
                                        onClick = null
                                    )
                                },
                                onClick = {
                                    activeScope = "global"
                                    onUpdateEngine?.invoke(searchEngine, "global")
                                }
                            )
                            DropdownMenuItem(
                                text = {
                                    Text(
                                        "উভয় শিট (গ্লোবাল ও লার্নিং)",
                                        fontWeight = if (activeScope == "both") FontWeight.Bold else FontWeight.Normal,
                                        fontSize = 13.sp
                                    )
                                },
                                leadingIcon = {
                                    RadioButton(
                                        selected = activeScope == "both",
                                        onClick = null
                                    )
                                },
                                onClick = {
                                    activeScope = "both"
                                    onUpdateEngine?.invoke(searchEngine, "both")
                                }
                            )
                        }
                    }

                    Spacer(Modifier.width(8.dp))

                    // Search text field
                    TextField(
                        value = queryText,
                        onValueChange = { queryText = it },
                        placeholder = {
                            Text(
                                "${engineName}-এ সার্চ করুন...",
                                fontSize = 14.sp,
                                color = MaterialTheme.colorScheme.onSurface.copy(alpha = 0.6f)
                            )
                        },
                        singleLine = true,
                        keyboardOptions = KeyboardOptions(imeAction = ImeAction.Search),
                        keyboardActions = KeyboardActions(
                            onSearch = {
                                if (queryText.isNotBlank()) {
                                    keyboardController?.hide()
                                    onSearch(queryText.trim())
                                    queryText = ""
                                    onDismiss()
                                }
                            }
                        ),
                        colors = TextFieldDefaults.colors(
                            focusedContainerColor = Color.Transparent,
                            unfocusedContainerColor = Color.Transparent,
                            focusedIndicatorColor = Color.Transparent,
                            unfocusedIndicatorColor = Color.Transparent
                        ),
                        modifier = Modifier
                            .weight(1f)
                            .focusRequester(focusRequester),
                        textStyle = LocalTextStyle.current.copy(fontSize = 14.sp)
                    )

                    // Search button
                    IconButton(
                        onClick = {
                            if (queryText.isNotBlank()) {
                                keyboardController?.hide()
                                onSearch(queryText.trim())
                                queryText = ""
                                onDismiss()
                            }
                        }
                    ) {
                        Icon(
                            Icons.Default.Search,
                            contentDescription = "Search",
                            tint = engineColor
                        )
                    }

                    // Close button
                    IconButton(
                        onClick = {
                            keyboardController?.hide()
                            queryText = ""
                            onDismiss()
                        }
                    ) {
                        Icon(
                            Icons.Default.Close,
                            contentDescription = "Close",
                            tint = MaterialTheme.colorScheme.onSurface.copy(alpha = 0.6f),
                            modifier = Modifier.size(20.dp)
                        )
                    }
                }
            }
        }

        // Auto-focus text field when search bar opens
        LaunchedEffect(Unit) {
            focusRequester.requestFocus()
            keyboardController?.show()
        }
    }
}

// ─────────────────────────────────────────────────────────────────────────────
// Google/Multi-Engine Search Web Sheet — ModalBottomSheet internal WebView
// ─────────────────────────────────────────────────────────────────────────────

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun GoogleSearchWebSheet(
    query: String,
    searchEngine: String = "google",
    onDismiss: () -> Unit
) {
    val sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true)
    var webView by remember { mutableStateOf<WebView?>(null) }
    var canGoBack by remember { mutableStateOf(false) }
    var canGoForward by remember { mutableStateOf(false) }
    var isLoading by remember { mutableStateOf(true) }
    var progress by remember { mutableIntStateOf(0) }
    val engineName = when (searchEngine) {
        "bing" -> "Bing"
        "duckduckgo" -> "DuckDuckGo"
        "brave" -> "Brave"
        "perplexity" -> "Perplexity"
        else -> "Google"
    }
    var currentTitle by remember { mutableStateOf("$engineName সার্চ") }
    var currentUrl by remember { mutableStateOf("") }

    val encodedQuery = remember(query) { URLEncoder.encode(query, "UTF-8") }
    val searchUrl = remember(query, searchEngine) {
        when (searchEngine) {
            "bing" -> "https://www.bing.com/search?q=$encodedQuery"
            "duckduckgo" -> "https://duckduckgo.com/?q=$encodedQuery"
            "brave" -> "https://search.brave.com/search?q=$encodedQuery"
            "perplexity" -> "https://www.perplexity.ai/search?q=$encodedQuery"
            else -> "https://www.google.com/search?q=$encodedQuery"
        }
    }

    ModalBottomSheet(
        onDismissRequest = {
            webView?.destroy()
            onDismiss()
        },
        sheetState = sheetState,
        dragHandle = null,
        modifier = Modifier.fillMaxHeight(0.95f)
    ) {
        Column(modifier = Modifier.fillMaxSize()) {
            // ── Top Bar ──
            Surface(
                color = MaterialTheme.colorScheme.surface,
                shadowElevation = 2.dp
            ) {
                Column {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(horizontal = 8.dp, vertical = 6.dp)
                    ) {
                        // Close
                        IconButton(onClick = {
                            webView?.destroy()
                            onDismiss()
                        }) {
                            Icon(
                                Icons.Default.Close,
                                contentDescription = "Close",
                                tint = MaterialTheme.colorScheme.onSurface
                            )
                        }

                        // Title + URL
                        Column(
                            modifier = Modifier.weight(1f)
                        ) {
                            Text(
                                text = currentTitle,
                                fontWeight = FontWeight.SemiBold,
                                fontSize = 14.sp,
                                maxLines = 1,
                                overflow = androidx.compose.ui.text.style.TextOverflow.Ellipsis
                            )
                            Text(
                                text = currentUrl,
                                fontSize = 11.sp,
                                color = MaterialTheme.colorScheme.onSurface.copy(alpha = 0.5f),
                                maxLines = 1,
                                overflow = androidx.compose.ui.text.style.TextOverflow.Ellipsis
                            )
                        }

                        // Navigation buttons
                        IconButton(
                            onClick = { webView?.goBack() },
                            enabled = canGoBack
                        ) {
                            Icon(
                                Icons.AutoMirrored.Filled.ArrowBack,
                                contentDescription = "Back",
                                tint = if (canGoBack) MaterialTheme.colorScheme.primary
                                       else MaterialTheme.colorScheme.onSurface.copy(alpha = 0.3f)
                            )
                        }

                        IconButton(
                            onClick = { webView?.goForward() },
                            enabled = canGoForward
                        ) {
                            Icon(
                                Icons.AutoMirrored.Filled.ArrowForward,
                                contentDescription = "Forward",
                                tint = if (canGoForward) MaterialTheme.colorScheme.primary
                                       else MaterialTheme.colorScheme.onSurface.copy(alpha = 0.3f)
                            )
                        }

                        IconButton(onClick = { webView?.reload() }) {
                            Icon(
                                Icons.Default.Refresh,
                                contentDescription = "Reload",
                                tint = MaterialTheme.colorScheme.primary
                            )
                        }
                    }

                    // Progress bar
                    if (isLoading) {
                        LinearProgressIndicator(
                            progress = { progress / 100f },
                            modifier = Modifier.fillMaxWidth().height(2.dp),
                            color = Color(0xFF4285F4)
                        )
                    }
                }
            }

            // ── WebView ──
            Box(modifier = Modifier.fillMaxWidth().weight(1f)) {
                AndroidView(
                    factory = { ctx ->
                        GoogleSheetWebView(ctx).apply {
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
                                    if (url != null) currentUrl = url
                                }
                            }

                            webChromeClient = object : WebChromeClient() {
                                override fun onProgressChanged(view: WebView?, newProgress: Int) {
                                    progress = newProgress
                                }
                                override fun onReceivedTitle(view: WebView?, title: String?) {
                                    if (title != null) currentTitle = title
                                }
                            }

                            if (!NetworkGate.isBlocked()) loadUrl(searchUrl)
                            webView = this
                        }
                    },
                    modifier = Modifier.fillMaxSize()
                )
            }
        }
    }
}

// ─────────────────────────────────────────────────────────────────────────────
// WebView subclass — blocks parent gesture interception for smooth scrolling
// ─────────────────────────────────────────────────────────────────────────────

private class GoogleSheetWebView(
    context: android.content.Context
) : WebView(context) {

    @SuppressLint("ClickableViewAccessibility")
    override fun onTouchEvent(event: MotionEvent): Boolean {
        when (event.actionMasked) {
            MotionEvent.ACTION_DOWN ->
                parent?.requestDisallowInterceptTouchEvent(true)
            MotionEvent.ACTION_UP, MotionEvent.ACTION_CANCEL ->
                parent?.requestDisallowInterceptTouchEvent(false)
        }
        return super.onTouchEvent(event)
    }
}
