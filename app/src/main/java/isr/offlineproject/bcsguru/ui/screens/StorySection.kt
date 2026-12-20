package isr.offlineproject.bcsguru.ui.screens

import androidx.activity.compose.BackHandler
import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.togetherWith
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.gestures.awaitEachGesture
import androidx.compose.foundation.gestures.awaitFirstDown
import androidx.compose.foundation.gestures.detectTapGestures
import androidx.compose.foundation.gestures.waitForUpOrCancellation
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.AutoStories
import androidx.compose.material.icons.filled.CalendarMonth
import androidx.compose.material.icons.filled.Celebration
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.History
import androidx.compose.material.icons.filled.Lightbulb
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.window.Dialog
import androidx.compose.ui.window.DialogProperties
import isr.offlineproject.bcsguru.data.DayEvents
import isr.offlineproject.bcsguru.data.DidYouKnowStore
import isr.offlineproject.bcsguru.data.HistoryStore
import isr.offlineproject.bcsguru.model.DayEvent
import isr.offlineproject.bcsguru.model.DidYouKnow
import isr.offlineproject.bcsguru.model.HistoryEvent
import isr.offlineproject.bcsguru.ui.theme.amoledAccent
import isr.offlineproject.bcsguru.ui.theme.amoledSurface
import isr.offlineproject.bcsguru.ui.theme.amoledText
import isr.offlineproject.bcsguru.ui.theme.t
import isr.offlineproject.bcsguru.utils.performActionTick
import isr.offlineproject.bcsguru.utils.performLightTick
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.delay
import kotlinx.coroutines.withContext

/**
 * One tappable "story" — a fullscreen slide with a title, an optional subtitle
 * and a list of content lines. [colors] are the story's gradient pair used for
 * the strip ring and the viewer background.
 */
data class DayStory(
    val title: String,
    val subtitle: String = "",
    val lines: List<String> = emptyList(),
    val icon: ImageVector = Icons.Default.CalendarMonth,
    val colors: Pair<Color, Color> = Color(0xFF06B6D4) to Color(0xFF3B82F6),
    // Stable identity for the per-day "seen" indicator. Computed from the
    // deck position + title so it survives app restarts within the same day
    // (the deck is deterministic) and never collides across stories.
    val id: String = "story-0"
)

object StoryCache {
    private var cachedDate: String? = null
    private var cachedLang: Boolean? = null
    @Volatile
    var cachedStories: List<DayStory>? = null
        private set

    fun getOrBuild(context: android.content.Context, isEnglish: Boolean): List<DayStory> {
        val today = java.text.SimpleDateFormat("yyyy-MM-dd", java.util.Locale.US).format(java.util.Date())
        val current = cachedStories
        if (cachedDate == today && cachedLang == isEnglish && current != null) {
            return current
        }
        synchronized(this) {
            val doubleCheck = cachedStories
            if (cachedDate == today && cachedLang == isEnglish && doubleCheck != null) {
                return doubleCheck
            }
            val built = buildStories(context.applicationContext, isEnglish)
            cachedStories = built
            cachedDate = today
            cachedLang = isEnglish
            return built
        }
    }
}

/**
 * Home "আজকের গল্প" (Today's Stories) strip — an Instagram-style row of
 * circular story cards built from the real content database:
 *   • the first card is always today's date ("ইতিহাসের এই দিনে" + "আজ বিশ্ব ___ দিবস")
 *   • followed by notable history events and did-you-know facts
 * Tapping a card opens the fullscreen auto-advancing viewer. Can be switched
 * off from Settings ("হোম স্ক্রিনে আজকের গল্প দেখান").
 */
@Composable
fun StorySection(
    isEnglish: Boolean,
    hapticsEnabled: Boolean = true,
    viewModel: isr.offlineproject.bcsguru.viewmodel.QuestionViewModel? = null
) {
    val context = LocalContext.current
    // Instantly use warm in-memory stories if available to prevent 0-height collapse and scroll jumps
    val warm = remember(isEnglish) { StoryCache.cachedStories }
    val stories by produceState<List<DayStory>>(initialValue = warm ?: emptyList(), isEnglish) {
        if (value.isEmpty()) {
            value = withContext(Dispatchers.IO) {
                StoryCache.getOrBuild(context, isEnglish)
            }
        }
    }
    var viewerStart by rememberSaveable { mutableStateOf<Int?>(null) }
    var seenIds by remember {
        mutableStateOf(
            if (viewModel != null) viewModel.getSeenStoriesForToday()
            else isr.offlineproject.bcsguru.repository.QuestionRepository(context).getSeenStoriesForToday()
        )
    }

    fun markSeen(id: String) {
        if (id in seenIds) return
        seenIds = seenIds + id
        if (viewModel != null) {
            viewModel.markStorySeenForToday(id)
        } else {
            isr.offlineproject.bcsguru.repository.QuestionRepository(context).markStorySeenForToday(id)
        }
    }

    if (stories.isEmpty()) return

    Column(modifier = Modifier.fillMaxWidth()) {
        SectionHeader(t(if (isEnglish) "Stories" else "আজকের গল্প"), Icons.Default.History)
        Spacer(Modifier.height(10.dp))
        LazyRow(
            modifier = Modifier.fillMaxWidth(),
            contentPadding = PaddingValues(end = 16.dp),
            horizontalArrangement = Arrangement.spacedBy(14.dp)
        ) {
            items(stories, key = { it.id }) { story ->
                StoryStripCard(
                    story = story,
                    isEnglish = isEnglish,
                    seen = story.id in seenIds,
                    onClick = {
                        markSeen(story.id)
                        viewerStart = stories.indexOf(story).coerceAtLeast(0)
                    }
                )
            }
        }
    }

    val startIndex = viewerStart
    if (startIndex != null && stories.isNotEmpty()) {
        StoryViewer(
            stories = stories,
            startIndex = startIndex,
            isEnglish = isEnglish,
            hapticsEnabled = hapticsEnabled,
            onSlideViewed = { viewed -> viewed.forEach { markSeen(it) } },
            onDismiss = { viewerStart = null }
        )
    }
}

// ── Strip ───────────────────────────────────────────────────────────────

@Composable
private fun StoryStripCard(
    story: DayStory,
    isEnglish: Boolean,
    seen: Boolean,
    onClick: () -> Unit
) {
    val sweepBrush = remember(story.colors) {
        Brush.sweepGradient(listOf(story.colors.first, story.colors.second, story.colors.first))
    }
    val ringModifier = remember(seen, sweepBrush) {
        if (seen) {
            Modifier.border(2.5.dp, Color(0xFF9E9E9E), CircleShape)
        } else {
            Modifier.border(2.5.dp, sweepBrush, CircleShape)
        }
    }

    Column(
        modifier = Modifier
            .width(72.dp)
            .clickable(onClick = onClick),
        horizontalAlignment = Alignment.CenterHorizontally
    ) {
        Box(
            modifier = Modifier
                .size(68.dp)
                .then(ringModifier)
                .padding(3.dp)
                .clip(CircleShape)
                .background(amoledSurface(MaterialTheme.colorScheme.surface)),
            contentAlignment = Alignment.Center
        ) {
            Icon(
                story.icon,
                contentDescription = null,
                tint = if (seen) Color(0xFF9E9E9E) else amoledAccent(story.colors.first),
                modifier = Modifier.size(30.dp)
            )
            // Unseen badge: a small accent dot pinned to the ring's top-right
            if (!seen) {
                Box(
                    modifier = Modifier
                        .align(Alignment.TopEnd)
                        .size(14.dp)
                        .border(2.dp, amoledSurface(MaterialTheme.colorScheme.surface), CircleShape)
                        .background(amoledAccent(story.colors.second), CircleShape)
                )
            }
        }
        Spacer(Modifier.height(6.dp))
        Text(
            story.title,
            fontSize = 10.sp,
            fontWeight = FontWeight.SemiBold,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis,
            textAlign = TextAlign.Center,
            color = amoledText(MaterialTheme.colorScheme.onSurface),
            modifier = Modifier.fillMaxWidth()
        )
    }
}

// ── Fullscreen viewer ───────────────────────────────────────────────────

/** One slide of the viewer — the shared auto-advance progress bar state. */
private const val STORY_DURATION_MS = 5000L

@Composable
fun StoryViewer(
    stories: List<DayStory>,
    startIndex: Int,
    isEnglish: Boolean,
    hapticsEnabled: Boolean = true,
    onSlideViewed: (List<String>) -> Unit = {},
    onDismiss: () -> Unit
) {
    val haptic = androidx.compose.ui.platform.LocalHapticFeedback.current
    var index by rememberSaveable { mutableStateOf(startIndex.coerceIn(0, stories.size - 1)) }
    // Stories actually reached this session (tap or auto-advance) — reported to
    // the caller on dismiss so only genuinely-opened cards turn gray.
    var viewed by remember { mutableStateOf<Set<String>>(emptySet()) }
    fun recordViewed(i: Int) {
        if (i in 0 until stories.size) {
            val id = stories[i].id
            if (id !in viewed) viewed = viewed + id
        }
    }
    recordViewed(index)
    val progress = remember { Animatable(0f) }
    // True while the user holds a finger down — the story freezes in place.
    var paused by remember { mutableStateOf(false) }
    // Report every story actually reached, then dismiss. Used by every exit
    // path (auto-advance end, back press, close button, dialog dismissal).
    // Declared as a lambda BEFORE its first use so every reference (incl. the
    // LaunchedEffect callback below) binds to this same instance.
    val close: () -> Unit = {
        onSlideViewed(viewed.toList())
        onDismiss()
    }

    // Auto-advance: a small tick loop drives the bar to 1f over STORY_DURATION_MS
    // and pauses whenever the user presses-and-holds. Restarts on every index
    // change so the bar resets per slide.
    LaunchedEffect(index) {
        recordViewed(index)
        progress.snapTo(0f)
        val tickMs = 50L
        val step = 1f / (STORY_DURATION_MS.toFloat() / tickMs)
        // Plain locals (not snapshot state): only read/written inside this
        // coroutine, so no recomposition is ever triggered.
        var pauseElapsedMs = 0L
        var pauseTickFired = false
        while (progress.value < 1f) {
            if (!paused) {
                progress.snapTo((progress.value + step).coerceAtMost(1f))
                pauseElapsedMs = 0L
                // A fresh pause (after releasing) may tick again.
                pauseTickFired = false
            } else {
                // Fire the pause tick once the hold really pauses the story
                // (≥150ms) — quick taps and scroll-intents stay quiet.
                pauseElapsedMs += tickMs
                if (!pauseTickFired && pauseElapsedMs >= 150L) {
                    pauseTickFired = true
                    haptic.performActionTick(hapticsEnabled)
                }
            }
            delay(tickMs)
        }
        if (index < stories.size - 1) {
            // A gentle tick when the slide completes and the next story begins.
            haptic.performLightTick(hapticsEnabled)
            index += 1
        } else {
            close()
        }
    }

    BackHandler(onBack = close)

    Dialog(
        onDismissRequest = close,
        properties = DialogProperties(usePlatformDefaultWidth = false)
    ) {
        val story = stories[index]
        Box(
            modifier = Modifier
                .fillMaxSize()
                .background(
                    Brush.linearGradient(listOf(story.colors.first, story.colors.second))
                )
                .systemBarsPadding()
        ) {
            BoxWithConstraints(
                modifier = Modifier
                    .fillMaxSize()
                    .padding(16.dp)
                    // Press & hold anywhere on the story to pause it (Instagram
                    // style). The non-consuming tracker below leaves taps and
                    // scrolling to the child handlers untouched.
                    .pointerInput(Unit) {
                        awaitEachGesture {
                            awaitFirstDown(requireUnconsumed = false)
                            paused = true
                            try {
                                waitForUpOrCancellation()
                            } finally {
                                paused = false
                            }
                        }
                    }
            ) {
                val segmentGap = 6.dp
                val segmentWidth = (maxWidth - segmentGap * (stories.size - 1)) / stories.size
                Column(Modifier.fillMaxSize()) {
                    // ── Progress bars ──
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(segmentGap)
                    ) {
                        stories.indices.forEach { i ->
                            Box(
                                modifier = Modifier
                                    .width(segmentWidth)
                                    .height(3.dp)
                                    .clip(RoundedCornerShape(2.dp))
                                    .background(Color.White.copy(alpha = 0.35f))
                            ) {
                                if (i == index) {
                                    val fill by progress.asState()
                                    Box(
                                        Modifier
                                            .fillMaxHeight()
                                            .fillMaxWidth(fill)
                                            .clip(RoundedCornerShape(2.dp))
                                            .background(Color.White)
                                    )
                                } else if (i < index) {
                                    Box(
                                        Modifier
                                            .fillMaxSize()
                                            .background(Color.White)
                                    )
                                }
                            }
                        }
                    }

                    // ── Top row: back / label / close ──
                    Spacer(Modifier.height(12.dp))
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        IconButton(onClick = {
                            haptic.performLightTick(hapticsEnabled)
                            close()
                        }) {
                            Icon(Icons.Default.Close, null, tint = Color.White)
                        }
                        Spacer(Modifier.weight(1f))
                        Text(
                            "${index + 1}/${stories.size}",
                            color = Color.White.copy(alpha = 0.85f),
                            fontSize = 12.sp,
                            fontWeight = FontWeight.Bold
                        )
                        Spacer(Modifier.weight(1f))
                        Spacer(Modifier.width(48.dp)) // balance the close button
                    }

                    // ── Story content ──
                    AnimatedContent(
                        targetState = index,
                        transitionSpec = { fadeIn(tween(280)) togetherWith fadeOut(tween(180)) },
                        label = "storyContent"
                    ) { targetIndex ->
                        val current = stories[targetIndex]
                        Surface(
                            color = Color.White.copy(alpha = 0.16f),
                            shape = RoundedCornerShape(24.dp),
                            modifier = Modifier
                                .fillMaxWidth()
                                .weight(1f, fill = false)
                                .padding(top = 10.dp)
                        ) {
                            Column(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .verticalScroll(rememberScrollState())
                                    .padding(20.dp)
                            ) {
                                Icon(
                                    current.icon,
                                    contentDescription = null,
                                    tint = Color.White,
                                    modifier = Modifier.size(40.dp)
                                )
                                Spacer(Modifier.height(14.dp))
                                Text(
                                    current.title,
                                    color = Color.White,
                                    fontSize = 22.sp,
                                    fontWeight = FontWeight.ExtraBold,
                                    lineHeight = 28.sp
                                )
                                if (current.subtitle.isNotBlank()) {
                                    Spacer(Modifier.height(6.dp))
                                    Text(
                                        current.subtitle,
                                        color = Color.White.copy(alpha = 0.85f),
                                        fontSize = 13.sp,
                                        fontWeight = FontWeight.SemiBold
                                    )
                                }
                                Spacer(Modifier.height(14.dp))
                                current.lines.forEach { line ->
                                    Row(Modifier.padding(vertical = 5.dp)) {
                                        Text(
                                            "•",
                                            color = Color.White,
                                            fontWeight = FontWeight.Bold,
                                            fontSize = 14.sp
                                        )
                                        Spacer(Modifier.width(10.dp))
                                        Text(
                                            line,
                                            color = Color.White,
                                            fontSize = 14.sp,
                                            lineHeight = 21.sp,
                                            modifier = Modifier.weight(1f)
                                        )
                                    }
                                }
                                Spacer(Modifier.height(24.dp))
                            }
                        }
                    }

                    // ── Tap zones: left third = previous, rest = next ──
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .weight(1f),
                        horizontalArrangement = Arrangement.spacedBy(0.dp)
                    ) {
                        Box(
                            Modifier
                                .weight(1f)
                                .fillMaxHeight()
                                .clickable {
                                    if (index > 0) {
                                        haptic.performLightTick(hapticsEnabled)
                                        index -= 1
                                    }
                                }
                        )
                        Box(
                            Modifier
                                .weight(1f)
                                .fillMaxHeight()
                                .clickable {
                                    if (index < stories.size - 1) {
                                        haptic.performLightTick(hapticsEnabled)
                                        index += 1
                                    } else {
                                        haptic.performActionTick(hapticsEnabled)
                                        close()
                                    }
                                }
                        )
                    }
                }
            }
        }
    }
}

// ── Story building ──────────────────────────────────────────────────────

/**
 * Builds today's story deck from the real content database:
 * today's dated entry (date + ইতিহাসের এই দিনে + আজ বিশ্ব ___ দিবস), the first
 * few notable history events and did-you-know facts.
 */
private fun buildStories(context: android.content.Context, isEnglish: Boolean): List<DayStory> {
    val stories = mutableListOf<DayStory>()
    val today = DayEvents.getForToday(context)

    // ── Card 1: today ──
    val todayTitle = if (isEnglish) "Today" else "আজ"
    val todaySubtitle = today?.banglaDate
        ?: (if (isEnglish) "A new day, a new chance" else "নতুন দিন, নতুন সম্ভাবনা")
    val todayLines = mutableListOf<String>()
    if (today != null) {
        if (today.history.isNotEmpty()) {
            todayLines.add(if (isEnglish) "This day in history" else "ইতিহাসের এই দিনে")
            today.history.forEach { item ->
                todayLines.add(if (item.year.isNotBlank()) "${item.year} — ${item.text}" else item.text)
            }
        }
        if (today.dibosh.isNotEmpty()) {
            todayLines.add(if (isEnglish) "Today is" else "আজ বিশ্ব")
            today.dibosh.forEach { todayLines.add(it) }
        }
    }
    if (todayLines.isEmpty()) {
        todayLines.add(
            if (isEnglish) "No special facts recorded for today. Study hard and make history!"
            else "আজকের জন্য বিশেষ তথ্য নেই। ভালো করে পড়ুন, ইতিহাস গড়ুন!"
        )
    }
    stories.add(
        DayStory(
            title = todayTitle,
            subtitle = todaySubtitle,
            lines = todayLines,
            icon = Icons.Default.CalendarMonth,
            colors = Color(0xFF06B6D4) to Color(0xFF3B82F6),
            id = storyId("today", todayTitle, todaySubtitle, todayLines)
        )
    )

    // ── History events ──
    HistoryStore.getEvents(context).take(3).forEach { ev ->
        val lines = mutableListOf(ev.description)
        ev.incidents.take(3).forEach { inc ->
            if (inc.title.isNotBlank()) lines.add("${inc.time} — ${inc.title}")
        }
        stories.add(
            DayStory(
                title = ev.title,
                subtitle = ev.period,
                lines = lines,
                icon = Icons.Default.AutoStories,
                colors = Color(0xFF8B5CF6) to Color(0xFFEC4899),
                id = storyId("history", ev.title, ev.period, lines)
            )
        )
    }

    // ── Observance fallback (when today has no day-event entry) ──
    if (today != null && today.dibosh.isNotEmpty()) {
        stories.add(
            DayStory(
                title = if (isEnglish) "Today is" else "আজ বিশ্ব",
                subtitle = today.banglaDate,
                lines = today.dibosh,
                icon = Icons.Default.Celebration,
                colors = Color(0xFFF59E0B) to Color(0xFFF97316),
                id = storyId("dibosh", today.banglaDate, "", today.dibosh)
            )
        )
    }

    // ── Did-you-know facts ──
    DidYouKnowStore.getFacts(context).take(2).forEach { fact ->
        stories.add(
            DayStory(
                title = fact.title,
                subtitle = fact.category,
                lines = listOf(fact.content),
                icon = Icons.Default.Lightbulb,
                colors = Color(0xFF10B981) to Color(0xFF14B8A6),
                id = storyId("dyk", fact.title, fact.category, listOf(fact.content))
            )
        )
    }

    return stories
}

/**
 * Stable per-content story id (title + subtitle + lines, prefixed by [kind]).
 * The same deck content always maps to the same id within a day, so the seen
 * marker survives restarts even if the deck is rebuilt or reordered.
 */
private fun storyId(kind: String, title: String, subtitle: String, lines: List<String>): String {
    val raw = "$kind|$title|$subtitle|${lines.joinToString("|")}"
    return "s-" + raw.hashCode().toUInt().toString(16)
}
