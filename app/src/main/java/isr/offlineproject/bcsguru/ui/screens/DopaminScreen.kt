package isr.offlineproject.bcsguru.ui.screens

import android.content.ClipData
import android.content.ClipboardManager
import android.content.Context
import android.content.Intent
import android.widget.Toast
import androidx.compose.animation.*
import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.MutableTransitionState
import androidx.compose.animation.core.tween
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.*
import androidx.compose.material.icons.filled.*
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalHapticFeedback
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import isr.offlineproject.bcsguru.model.*
import isr.offlineproject.bcsguru.repository.DopaminRepository
import isr.offlineproject.bcsguru.ui.theme.amoledSurface
import isr.offlineproject.bcsguru.ui.theme.amoledText
import isr.offlineproject.bcsguru.utils.LocalHapticsEnabled
import isr.offlineproject.bcsguru.utils.performLightTick
import isr.offlineproject.bcsguru.viewmodel.QuestionViewModel
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.distinctUntilChanged
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext

/** Safety cap for the infinite feed so long scrolling sessions stay smooth. */
private const val MAX_FEED_ITEMS = 120

private val FilterGroups = listOf(
    Triple(TopicGroup.ALL, "সব", Icons.Default.GridView),
    Triple(TopicGroup.LANGUAGE_LITERATURE, "ভাষা ও সাহিত্য", Icons.AutoMirrored.Filled.MenuBook),
    Triple(TopicGroup.GENERAL_KNOWLEDGE, "সাধারণ জ্ঞান ও বিশ্ব", Icons.Default.Public),
    Triple(TopicGroup.MATH_SCIENCE, "বিজ্ঞান ও গণিত", Icons.Default.Calculate)
)

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun DopaminScreen(
    viewModel: QuestionViewModel,
    onBack: () -> Unit,
    listState: androidx.compose.foundation.lazy.LazyListState = androidx.compose.foundation.lazy.rememberLazyListState()
) {
    val context = LocalContext.current
    val uiState by viewModel.uiState.collectAsState()
    val isEnglish = uiState.userSettings.language == "English"
    val haptic = LocalHapticFeedback.current
    val hapticsEnabled = LocalHapticsEnabled.current
    val scope = rememberCoroutineScope()

    var selectedGroup by remember { mutableStateOf(DopaminRepository.activeGroup) }
    var allFilteredPosts by remember {
        mutableStateOf(DopaminRepository.activeAllFilteredPosts)
    }

    // Infinite paging stream
    val pageSize = 20
    var displayedPosts by remember {
        mutableStateOf(DopaminRepository.activeDisplayedPosts)
    }

    // True while a feed build (initial load / refresh / filter change) runs off-thread
    var isBuildingFeed by remember { mutableStateOf(false) }

    // Feed building reads + parses JSON assets — do it off the main thread so the
    // first frame and the refresh action never hitch scrolling.
    suspend fun buildFeed(group: TopicGroup, forceShuffle: Boolean): List<DopaminPost> =
        withContext(Dispatchers.Default) { DopaminRepository.getFilteredPosts(context, group, forceRefresh = forceShuffle) }

    // First entry with a cold cache: build the feed off the main thread instead of
    // stalling the first frame with asset reads + JSON parsing.
    LaunchedEffect(Unit) {
        if (displayedPosts.isEmpty()) {
            isBuildingFeed = true
            try {
                val fresh = buildFeed(selectedGroup, forceShuffle = false)
                allFilteredPosts = fresh
                displayedPosts = fresh.take(pageSize)
                DopaminRepository.activeAllFilteredPosts = fresh
                DopaminRepository.activeDisplayedPosts = displayedPosts
            } finally {
                isBuildingFeed = false
            }
        }
    }

    // Sync back to repository
    LaunchedEffect(selectedGroup) {
        DopaminRepository.activeGroup = selectedGroup
    }
    LaunchedEffect(allFilteredPosts) {
        DopaminRepository.activeAllFilteredPosts = allFilteredPosts
    }
    LaunchedEffect(displayedPosts) {
        DopaminRepository.activeDisplayedPosts = displayedPosts
    }

    // Function to reload/refresh
    fun refreshFeed(forceShuffle: Boolean = false) {
        scope.launch {
            isBuildingFeed = true
            try {
                val fresh = buildFeed(selectedGroup, forceShuffle)
                allFilteredPosts = fresh
                displayedPosts = fresh.take(pageSize)
                DopaminRepository.activeAllFilteredPosts = fresh
                DopaminRepository.activeDisplayedPosts = displayedPosts
                listState.scrollToItem(0)
            } finally {
                isBuildingFeed = false
            }
        }
    }

    // React to filter chip changes
    fun onFilterSelected(group: TopicGroup) {
        if (selectedGroup != group) {
            selectedGroup = group
            scope.launch {
                isBuildingFeed = true
                try {
                    val filtered = buildFeed(group, forceShuffle = false)
                    allFilteredPosts = filtered
                    displayedPosts = filtered.take(pageSize)
                    DopaminRepository.activeAllFilteredPosts = filtered
                    DopaminRepository.activeDisplayedPosts = displayedPosts
                    listState.scrollToItem(0)
                } finally {
                    isBuildingFeed = false
                }
            }
        }
    }

    // Infinite scroll trigger: load more when near end
    LaunchedEffect(listState) {
        snapshotFlow { listState.layoutInfo.visibleItemsInfo.lastOrNull()?.index }
            .distinctUntilChanged()
            .collect { lastVisibleIndex ->
                if (lastVisibleIndex != null && lastVisibleIndex >= displayedPosts.size - 4) {
                    val currentSize = displayedPosts.size
                    if (currentSize < allFilteredPosts.size) {
                        val nextBatch = allFilteredPosts.drop(currentSize).take(pageSize)
                        displayedPosts = displayedPosts + nextBatch
                    } else if (allFilteredPosts.isNotEmpty() && displayedPosts.size < MAX_FEED_ITEMS) {
                        // Infinite-feel feed: cycle reshuffled content up to a safety cap so
                        // memory stays bounded and long sessions don't degrade
                        val reshuffled = allFilteredPosts.shuffled().take(pageSize)
                        displayedPosts = displayedPosts + reshuffled
                    }
                }
            }
    }

    // Interaction states preserved in memory
    val likedPosts = remember {
        mutableStateMapOf<String, Boolean>().apply { putAll(DopaminRepository.likedPosts) }
    }
    val likeCounts = remember {
        mutableStateMapOf<String, Int>().apply { putAll(DopaminRepository.likeCounts) }
    }
    val savedPosts = remember {
        mutableStateMapOf<String, Boolean>().apply { putAll(DopaminRepository.savedPosts) }
    }
    val expandedPosts = remember {
        mutableStateMapOf<String, Boolean>().apply { putAll(DopaminRepository.expandedPosts) }
    }

    var lastTopBackClick by remember { mutableLongStateOf(0L) }

    Scaffold(
        topBar = {
            TopAppBar(
                title = {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Surface(
                            shape = CircleShape,
                            color = MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.5f),
                            modifier = Modifier.size(38.dp)
                        ) {
                            Box(contentAlignment = Alignment.Center) {
                                Icon(
                                    Icons.Default.Bolt,
                                    contentDescription = null,
                                    tint = MaterialTheme.colorScheme.primary,
                                    modifier = Modifier.size(24.dp)
                                )
                            }
                        }
                        Spacer(Modifier.width(10.dp))
                        Column {
                            Row(verticalAlignment = Alignment.CenterVertically) {
                                Text(
                                    text = "ডোপামিন ফিড",
                                    fontWeight = FontWeight.Bold,
                                    fontSize = 18.sp
                                )
                                Spacer(Modifier.width(6.dp))
                                Surface(
                                    color = MaterialTheme.colorScheme.primary.copy(alpha = 0.12f),
                                    shape = RoundedCornerShape(6.dp)
                                ) {
                                    Text(
                                        text = "LIVE",
                                        color = MaterialTheme.colorScheme.primary,
                                        fontSize = 10.sp,
                                        fontWeight = FontWeight.Black,
                                        modifier = Modifier.padding(horizontal = 5.dp, vertical = 1.dp)
                                    )
                                }
                            }
                            Text(
                                text = "জ্ঞানভিত্তিক সোশ্যাল স্ক্রোলিং",
                                fontSize = 11.sp,
                                color = Color.Gray
                            )
                        }
                    }
                },
                navigationIcon = {
                    IconButton(
                        onClick = {
                            val now = System.currentTimeMillis()
                            if (now - lastTopBackClick < 2000) {
                                onBack()
                            } else {
                                lastTopBackClick = now
                                haptic.performLightTick(hapticsEnabled)
                                Toast.makeText(context, "ডোপামিন ফিড থেকে বের হতে আবার ব্যাক বাটন চাপুন", Toast.LENGTH_SHORT).show()
                            }
                        }
                    ) {
                        Icon(
                            Icons.AutoMirrored.Filled.ArrowBack,
                            contentDescription = "Back",
                            tint = amoledText(Color(0xFF1E293B))
                        )
                    }
                },
                actions = {
                    IconButton(
                        onClick = {
                            haptic.performLightTick(hapticsEnabled)
                            refreshFeed(forceShuffle = true)
                            Toast.makeText(context, "নতুন পোস্ট রিলোড হয়েছে!", Toast.LENGTH_SHORT).show()
                        }
                    ) {
                        Icon(
                            Icons.Default.Refresh,
                            contentDescription = "Refresh",
                            tint = MaterialTheme.colorScheme.primary
                        )
                    }
                },
                colors = TopAppBarDefaults.topAppBarColors(
                    containerColor = amoledSurface(Color.White)
                )
            )
        },
        containerColor = amoledSurface(Color(0xFFF1F5F9))
    ) { paddingValues ->
        Column(
            modifier = Modifier
                .fillMaxSize()
                .padding(paddingValues)
        ) {
            // ── Filter Chips Bar ──
            Surface(
                color = amoledSurface(Color.White),
                shadowElevation = 1.dp
            ) {
                LazyRow(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 16.dp, vertical = 8.dp),
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    items(FilterGroups, key = { it.first.name }) { (group, label, icon) ->
                        val isSelected = selectedGroup == group
                        FilterChip(
                            selected = isSelected,
                            onClick = {
                                haptic.performLightTick(hapticsEnabled)
                                onFilterSelected(group)
                            },
                            label = {
                                Text(
                                    label,
                                    fontWeight = if (isSelected) FontWeight.Bold else FontWeight.Medium,
                                    fontSize = 13.sp
                                )
                            },
                            leadingIcon = {
                                Icon(icon, contentDescription = null, modifier = Modifier.size(16.dp))
                            },
                            colors = FilterChipDefaults.filterChipColors(
                                selectedContainerColor = MaterialTheme.colorScheme.primary,
                                selectedLabelColor = Color.White,
                                selectedLeadingIconColor = Color.White,
                                containerColor = amoledSurface(Color(0xFFF1F5F9)),
                                labelColor = amoledText(Color(0xFF334155))
                            ),
                            shape = RoundedCornerShape(20.dp)
                        )
                    }
                }
            }

            // Subtle progress line while a feed build runs off-thread
            if (isBuildingFeed) {
                LinearProgressIndicator(
                    modifier = Modifier.fillMaxWidth(),
                    color = MaterialTheme.colorScheme.primary,
                    trackColor = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.4f)
                )
            }

            // ── Infinite Social Feed ──
            // Stable, unique keys: post id + occurrence index (the infinite feed appends
            // reshuffled duplicates, so bare ids would collide and crash LazyColumn).
            // Precomputed once per list change — no O(n²) indexOf inside composition.
            val feedItems = remember(displayedPosts) {
                displayedPosts.mapIndexed { index, post -> "p$index:${post.id}" to post }
            }

            // Occurrence keys that already played their entrance animation, so scrolling
            // back to an earlier card within the session doesn't replay the fade/slide.
            val animatedFeedKeys = remember { mutableSetOf<String>() }

            LazyColumn(
                state = listState,
                modifier = Modifier.fillMaxSize(),
                contentPadding = PaddingValues(top = 10.dp, bottom = 40.dp),
                verticalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                if (uiState.userSettings.showStoryCard) {
                    item(key = "dopamin_stories", contentType = "stories") {
                        Column(modifier = Modifier.padding(horizontal = 16.dp)) {
                            StorySection(
                                isEnglish = isEnglish,
                                hapticsEnabled = hapticsEnabled,
                                viewModel = viewModel
                            )
                        }
                    }
                }
                items(feedItems, key = { it.first }, contentType = { "dopamin_post" }) { (feedKey, post) ->
                    val isLiked = likedPosts[post.id] ?: false
                    val likeCount = likeCounts[post.id] ?: post.initialLikes
                    val isSaved = savedPosts[post.id] ?: false
                    val isExpanded = expandedPosts[post.id] ?: false

                    // Entrance animation: every newly composed card (fresh pages of the
                    // infinite feed, and the feed's initial load) fades in and slides up
                    // once; scroll-backs within the session never replay it.
                    val entranceState = remember {
                        MutableTransitionState(feedKey in animatedFeedKeys).apply { targetState = true }
                    }
                    SideEffect { animatedFeedKeys.add(feedKey) }

                    AnimatedVisibility(
                        visibleState = entranceState,
                        enter = fadeIn(tween(durationMillis = 300, easing = FastOutSlowInEasing)) +
                            slideInVertically(
                                initialOffsetY = { it / 5 },
                                animationSpec = tween(durationMillis = 300, easing = FastOutSlowInEasing)
                            )
                    ) {
                    DopaminPostCard(
                        post = post,
                        isLiked = isLiked,
                        likeCount = likeCount,
                        isSaved = isSaved,
                        isExpanded = isExpanded,
                        onToggleLike = {
                            haptic.performLightTick(hapticsEnabled)
                            val nextState = !isLiked
                            likedPosts[post.id] = nextState
                            val count = if (nextState) likeCount + 1 else (likeCount - 1).coerceAtLeast(0)
                            likeCounts[post.id] = count
                            DopaminRepository.likedPosts[post.id] = nextState
                            DopaminRepository.likeCounts[post.id] = count
                        },
                        onToggleSave = {
                            haptic.performLightTick(hapticsEnabled)
                            val nextSaved = !isSaved
                            savedPosts[post.id] = nextSaved
                            DopaminRepository.savedPosts[post.id] = nextSaved
                            val msg = if (nextSaved) "পোস্টটি সংরক্ষিত হয়েছে!" else "সংরক্ষণ বাতিল করা হয়েছে"
                            Toast.makeText(context, msg, Toast.LENGTH_SHORT).show()
                        },
                        onToggleExpand = {
                            val next = !isExpanded
                            expandedPosts[post.id] = next
                            DopaminRepository.expandedPosts[post.id] = next
                        },
                        onCopyText = {
                            haptic.performLightTick(hapticsEnabled)
                            val clipboard = context.getSystemService(Context.CLIPBOARD_SERVICE) as ClipboardManager
                            val clip = ClipData.newPlainText("Dopamin Post", "${post.title}\n\n${post.content}")
                            clipboard.setPrimaryClip(clip)
                            Toast.makeText(context, "টেক্সট কপি করা হয়েছে!", Toast.LENGTH_SHORT).show()
                        },
                        onShare = {
                            haptic.performLightTick(hapticsEnabled)
                            val shareIntent = Intent(Intent.ACTION_SEND).apply {
                                type = "text/plain"
                                putExtra(Intent.EXTRA_SUBJECT, post.title)
                                putExtra(
                                    Intent.EXTRA_TEXT,
                                    "★ ${post.title} ★\n\n${post.content}\n\n(শেয়ার্ড ফ্রম BCS Guru অ্যাপ)"
                                )
                            }
                            context.startActivity(Intent.createChooser(shareIntent, "শেয়ার করুন"))
                        },
                        onOpenDetail = {
                            haptic.performLightTick(hapticsEnabled)
                            navigateToPostDetail(post, viewModel)
                        }
                    )
                    }
                }

                // Loading spinner at the bottom (hidden once the feed cap is reached)
                if (displayedPosts.size < MAX_FEED_ITEMS) item(key = "feed_footer_loader") {
                    Box(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(20.dp),
                        contentAlignment = Alignment.Center
                    ) {
                        CircularProgressIndicator(
                            modifier = Modifier.size(24.dp),
                            color = MaterialTheme.colorScheme.primary,
                            strokeWidth = 2.dp
                        )
                    }
                }
            }
        }
    }
}

/**
 * Social-media-style feed card for each knowledge post.
 */
@Composable
fun DopaminPostCard(
    post: DopaminPost,
    isLiked: Boolean,
    likeCount: Int,
    isSaved: Boolean,
    isExpanded: Boolean,
    onToggleLike: () -> Unit,
    onToggleSave: () -> Unit,
    onToggleExpand: () -> Unit,
    onCopyText: () -> Unit,
    onShare: () -> Unit,
    onOpenDetail: () -> Unit
) {
    val themeColor = Color(post.themeColor)

    Card(
        modifier = Modifier
            .fillMaxWidth()
            .padding(horizontal = 12.dp),
        shape = RoundedCornerShape(20.dp),
        colors = CardDefaults.cardColors(containerColor = amoledSurface(Color.White)),
        elevation = CardDefaults.cardElevation(defaultElevation = 2.dp),
        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.35f))
    ) {
        Column(Modifier.padding(16.dp)) {
            // ── 1. Author/Source Row (Social Media Style) ──
            Row(
                verticalAlignment = Alignment.CenterVertically,
                modifier = Modifier.fillMaxWidth()
            ) {
                // Profile Avatar with theme border
                Box(
                    modifier = Modifier
                        .size(44.dp)
                        .background(themeColor.copy(alpha = 0.12f), CircleShape)
                        .clip(CircleShape),
                    contentAlignment = Alignment.Center
                ) {
                    Text(
                        text = post.sourceAvatarText,
                        fontSize = 20.sp
                    )
                }

                Spacer(Modifier.width(10.dp))

                Column(modifier = Modifier.weight(1f)) {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Text(
                            text = post.sourceName,
                            fontWeight = FontWeight.Bold,
                            fontSize = 14.5.sp,
                            color = amoledText(Color(0xFF0F172A)),
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis,
                            modifier = Modifier.weight(1f, fill = false)
                        )
                        Spacer(Modifier.width(4.dp))
                        // Verified badge
                        Icon(
                            Icons.Default.CheckCircle,
                            contentDescription = "Verified",
                            tint = Color(0xFF1D9BF0),
                            modifier = Modifier.size(15.dp)
                        )
                    }

                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(4.dp)
                    ) {
                        Text(
                            text = post.timeOrBadge,
                            fontSize = 11.5.sp,
                            color = Color.Gray,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis,
                            modifier = Modifier.weight(1f, fill = false)
                        )
                        Text("•", fontSize = 11.sp, color = Color.LightGray)
                        Surface(
                            shape = RoundedCornerShape(6.dp),
                            color = themeColor.copy(alpha = 0.12f)
                        ) {
                            Text(
                                text = post.categoryBadge,
                                fontSize = 10.sp,
                                fontWeight = FontWeight.Bold,
                                color = themeColor,
                                maxLines = 1,
                                softWrap = false,
                                overflow = TextOverflow.Ellipsis,
                                modifier = Modifier.padding(horizontal = 6.dp, vertical = 2.dp)
                            )
                        }
                    }
                }

                // Bookmark icon button
                IconButton(
                    onClick = onToggleSave,
                    modifier = Modifier.size(36.dp)
                ) {
                    Icon(
                        if (isSaved) Icons.Default.Bookmark else Icons.Default.BookmarkBorder,
                        contentDescription = "Save",
                        tint = if (isSaved) themeColor else Color(0xFF64748B),
                        modifier = Modifier.size(20.dp)
                    )
                }
            }

            Spacer(Modifier.height(12.dp))

            // ── 2. Post Title (Headline) ──
            Text(
                text = post.title,
                fontWeight = FontWeight.ExtraBold,
                fontSize = 17.5.sp,
                color = amoledText(Color(0xFF0F172A)),
                lineHeight = 25.sp
            )

            Spacer(Modifier.height(8.dp))

            // ── 3. Post Content with "See More" (আরও দেখুন) ──
            val shouldTruncate = post.content.length > 170
            val displayedText = if (!isExpanded && shouldTruncate) {
                post.content.take(170).trimEnd() + "..."
            } else {
                post.content
            }

            Text(
                text = displayedText,
                fontSize = 14.5.sp,
                color = amoledText(Color(0xFF334155)),
                lineHeight = 22.sp
            )

            if (shouldTruncate) {
                Text(
                    text = if (isExpanded) "সংক্ষেপ করুন ▲" else "আরও দেখুন... ▼",
                    fontWeight = FontWeight.Bold,
                    fontSize = 13.sp,
                    color = themeColor,
                    modifier = Modifier
                        .padding(top = 4.dp)
                        .clickable(onClick = onToggleExpand)
                )
            }

            // ── 4. Highlight Attachment Card (Visual Media / Snippet) ──
            if (post.highlightBoxTitle != null && post.highlightBoxContent != null) {
                Spacer(Modifier.height(12.dp))
                Surface(
                    shape = RoundedCornerShape(14.dp),
                    color = themeColor.copy(alpha = 0.07f),
                    border = BorderStroke(1.dp, themeColor.copy(alpha = 0.2f)),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Column(Modifier.padding(12.dp)) {
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            Icon(
                                Icons.Default.AutoAwesome,
                                contentDescription = null,
                                tint = themeColor,
                                modifier = Modifier.size(15.dp)
                            )
                            Spacer(Modifier.width(6.dp))
                            Text(
                                text = post.highlightBoxTitle,
                                fontWeight = FontWeight.Bold,
                                fontSize = 12.5.sp,
                                color = themeColor
                            )
                        }
                        Spacer(Modifier.height(6.dp))
                        Text(
                            text = post.highlightBoxContent,
                            fontSize = 13.sp,
                            color = amoledText(Color(0xFF1E293B)),
                            lineHeight = 19.sp
                        )
                    }
                }
            }

            Spacer(Modifier.height(14.dp))
            HorizontalDivider(
                thickness = 0.8.dp,
                color = MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.25f)
            )
            Spacer(Modifier.height(8.dp))

            // ── 5. Social Action Bar (Like, Copy, Share, Detail) ──
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween
            ) {
                // Like Button
                Row(
                    modifier = Modifier
                        .clip(RoundedCornerShape(8.dp))
                        .clickable(onClick = onToggleLike)
                        .padding(horizontal = 8.dp, vertical = 6.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Icon(
                        if (isLiked) Icons.Default.Favorite else Icons.Default.FavoriteBorder,
                        contentDescription = "Like",
                        tint = if (isLiked) Color(0xFFEF4444) else Color(0xFF64748B),
                        modifier = Modifier.size(19.dp)
                    )
                    Spacer(Modifier.width(6.dp))
                    Text(
                        text = "$likeCount",
                        fontSize = 13.sp,
                        fontWeight = if (isLiked) FontWeight.Bold else FontWeight.Medium,
                        color = if (isLiked) Color(0xFFEF4444) else amoledText(Color(0xFF64748B))
                    )
                }

                // Copy Button
                Row(
                    modifier = Modifier
                        .clip(RoundedCornerShape(8.dp))
                        .clickable(onClick = onCopyText)
                        .padding(horizontal = 8.dp, vertical = 6.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Icon(
                        Icons.Default.ContentCopy,
                        contentDescription = "Copy",
                        tint = Color(0xFF64748B),
                        modifier = Modifier.size(18.dp)
                    )
                    Spacer(Modifier.width(5.dp))
                    Text(
                        text = "কপি",
                        fontSize = 12.5.sp,
                        color = amoledText(Color(0xFF64748B)),
                        fontWeight = FontWeight.Medium
                    )
                }

                // Share Button
                Row(
                    modifier = Modifier
                        .clip(RoundedCornerShape(8.dp))
                        .clickable(onClick = onShare)
                        .padding(horizontal = 8.dp, vertical = 6.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Icon(
                        Icons.Default.Share,
                        contentDescription = "Share",
                        tint = Color(0xFF64748B),
                        modifier = Modifier.size(18.dp)
                    )
                    Spacer(Modifier.width(5.dp))
                    Text(
                        text = "শেয়ার",
                        fontSize = 12.5.sp,
                        color = amoledText(Color(0xFF64748B)),
                        fontWeight = FontWeight.Medium
                    )
                }

                // Full Detail Button
                Surface(
                    shape = RoundedCornerShape(12.dp),
                    color = themeColor.copy(alpha = 0.12f),
                    modifier = Modifier.clickable(onClick = onOpenDetail)
                ) {
                    Row(
                        modifier = Modifier.padding(horizontal = 10.dp, vertical = 6.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Text(
                            text = "বিস্তারিত",
                            fontSize = 12.sp,
                            fontWeight = FontWeight.Bold,
                            color = themeColor
                        )
                        Spacer(Modifier.width(2.dp))
                        Icon(
                            Icons.Default.ChevronRight,
                            contentDescription = null,
                            tint = themeColor,
                            modifier = Modifier.size(16.dp)
                        )
                    }
                }
            }
        }
    }
}

/**
 * Deep-link directly into the dedicated detail screen for the underlying item.
 */
private fun navigateToPostDetail(post: DopaminPost, viewModel: QuestionViewModel) {
    val obj = post.rawObject ?: return
    when (obj) {
        is Author -> viewModel.selectAuthor(obj)
        is LiteraryWork -> viewModel.selectLiteraryWork(obj)
        is HistoryEvent -> viewModel.selectHistoryEvent(obj)
        is WarCrisisTreaty -> viewModel.selectWarCrisisTreaty(obj)
        is Organization -> viewModel.selectOrganization(obj)
        is Equipment -> viewModel.selectEquipment(obj)
        is ConfusedTerm -> viewModel.selectConfusedTerm(obj)
        is Acronym -> viewModel.selectAcronym(obj)
        is MathShortcut -> viewModel.selectMathShortcut(obj)
        is DidYouKnow -> viewModel.selectDidYouKnow(obj)
        is GrammarRule -> {
            val isEng = post.itemType == DopaminItemType.ENGLISH_GRAMMAR
            viewModel.selectGrammarRule(obj, isEnglish = isEng)
        }
        is Word -> viewModel.selectWord(obj)
    }
}
