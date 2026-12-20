package isr.offlineproject.bcsguru.ui.screens

import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.tween
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.*
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.*
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import isr.offlineproject.bcsguru.data.ProBookProgressManager
import kotlinx.coroutines.Job
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch
import isr.offlineproject.bcsguru.ui.theme.amoledAccent
import isr.offlineproject.bcsguru.ui.theme.amoledSurface
import isr.offlineproject.bcsguru.ui.theme.amoledText

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun ProBookViewerScreen(
    htmlContent: String,
    title: String,
    bookId: String? = null,
    fontFamilyKey: String = "default",
    fontScale: Float = 1f,
    onBack: () -> Unit
) {
    val context = LocalContext.current
    val progressManager = remember { ProBookProgressManager(context) }

    // Non-observable scroll references — changes won't trigger recomposition.
    // This is critical to prevent WebView reload (AndroidView.update fires on recomposition).
    val scrollRef = remember { intArrayOf(0, 0) } // [scrollY, maxScroll]

    // Observable display state — throttled updates to avoid unnecessary recompositions
    var displayPercent by remember { mutableIntStateOf(0) }

    // Animated progress bar value (0..1)
    val animatedProgress by animateFloatAsState(
        targetValue = displayPercent / 100f,
        animationSpec = tween(300),
        label = "progress"
    )

    // Load initial scroll position from SharedPreferences
    val initialScrollY = remember(bookId) {
        if (bookId != null) progressManager.getScrollPosition(bookId) else 0
    }

    // Debounced save timer
    var saveTimer by remember { mutableStateOf<Job?>(null) }
    val scope = rememberCoroutineScope()

    // Handle scroll position changes from WebView JS bridge
    fun onScrollChanged(y: Int, max: Int) {
        scope.launch {
            scrollRef[0] = y
            scrollRef[1] = max

            // Only update Compose display state when percent changes by >= 2
            val newPct = if (max > 0) ((y.toFloat() / max) * 100).toInt().coerceIn(0, 100) else 0
            if (kotlin.math.abs(newPct - displayPercent) >= 2) {
                displayPercent = newPct
            }

            // Debounced save to SharedPreferences
            saveTimer?.cancel()
            if (bookId != null) {
                saveTimer = launch {
                    delay(1500)
                    progressManager.saveScrollPosition(bookId, y, max)
                }
            }
        }
    }

    // Save position on back navigation
    fun handleBack() {
        if (bookId != null && scrollRef[1] > 0) {
            progressManager.saveScrollPosition(bookId, scrollRef[0], scrollRef[1])
        }
        saveTimer?.cancel()
        onBack()
    }

    Scaffold(
        topBar = {
            TopAppBar(
                title = {
                    Column {
                        Text(
                            title,
                            maxLines = 1,
                            fontWeight = FontWeight.Bold,
                            fontSize = 16.sp
                        )
                        if (displayPercent > 0) {
                            Text(
                                "${displayPercent}% read",
                                fontSize = 11.sp,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        }
                    }
                },
                navigationIcon = {
                    IconButton(onClick = { handleBack() }) {
                        Icon(Icons.AutoMirrored.Filled.ArrowBack, contentDescription = "Back")
                    }
                }
            )
        }
    ) { padding ->
        Column(
            modifier = Modifier
                .fillMaxSize()
                .padding(padding)
        ) {
            // Reading progress bar (thin line below top bar)
            LinearProgressIndicator(
                progress = { animatedProgress },
                modifier = Modifier
                    .fillMaxWidth()
                    .height(3.dp),
                color = amoledAccent(Color(0xFFEC4899)),
                trackColor = amoledSurface(Color(0xFFFCE7F3)),
            )

            // Content area
            Box(
                modifier = Modifier
                    .fillMaxSize()
                    .background(amoledSurface(Color(0xFFF5F5F5))) // Debug: Light gray background
            ) {
                val rememberedOnScrollChanged = remember(bookId) {
                    { y: Int, max: Int -> onScrollChanged(y, max) }
                }
                PremiumHtmlView(
                    htmlContent = htmlContent,
                    modifier = Modifier.fillMaxSize(),
                    onScrollChanged = rememberedOnScrollChanged,
                    initialScrollY = initialScrollY,
                    fontFamilyKey = fontFamilyKey,
                    fontScale = fontScale
                )
            }
        }
    }

    // Save progress when composable is disposed (navigating away)
    DisposableEffect(bookId) {
        onDispose {
            if (bookId != null && scrollRef[1] > 0) {
                saveTimer?.cancel()
                progressManager.saveScrollPosition(bookId, scrollRef[0], scrollRef[1])
            }
        }
    }
}
