package isr.offlineproject.bcsguru.ui.screens

import androidx.compose.animation.core.*
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.lazy.rememberLazyListState
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.*
import androidx.compose.material.icons.filled.*
import androidx.compose.material3.*
import androidx.compose.material3.TabRowDefaults.tabIndicatorOffset
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.scale
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.text.font.FontWeight
import java.util.Locale
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import isr.offlineproject.bcsguru.viewmodel.MainScreen
import isr.offlineproject.bcsguru.viewmodel.QuestionViewModel
import isr.offlineproject.bcsguru.viewmodel.RankCandidate
import isr.offlineproject.bcsguru.data.LeaderboardEngine
import isr.offlineproject.bcsguru.ui.theme.amoledAccent
import isr.offlineproject.bcsguru.ui.theme.amoledSurface
import isr.offlineproject.bcsguru.ui.theme.amoledText

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun LeaderboardScreen(viewModel: QuestionViewModel) {
    var selectedTab by remember { mutableStateOf(0) }
    val uiState by viewModel.uiState.collectAsState()
    val levelInfo = viewModel.getStudentLevel()
    val myXp = levelInfo.second
    val myName = uiState.userProfile.name
    val myLevel = levelInfo.first

    // Simulated national rank (starts at 500K, improves with XP)
    val nationalRank = viewModel.getUserNationalRank()
    // Real rank within level
    val stageRank = viewModel.getUserStageRank()

    // Check if rank improved since last session
    val rankImproved = remember { viewModel.checkRankImprovement() }

    // Lazy load leaders
    val nationalLeaders by produceState<List<RankCandidate>>(initialValue = emptyList()) {
        value = viewModel.getNationalLeaderboard()
    }
    val levelLeaders by produceState<List<RankCandidate>>(initialValue = emptyList()) {
        value = viewModel.getLevelLeaderboard()
    }
    val rivals by produceState<List<LeaderboardEngine.BotProfile>>(initialValue = emptyList()) {
        value = viewModel.getRivals()
    }

    val nationalScrollState = rememberLazyListState()
    val levelScrollState = rememberLazyListState()

    // Entrance animation
    val headerAlpha by animateFloatAsState(
        targetValue = 1f,
        animationSpec = tween(600)
    )

    Scaffold(
        topBar = {
            TopAppBar(
                title = { Text("লিডারবোর্ড", fontWeight = FontWeight.Bold) },
                navigationIcon = {
                    IconButton(onClick = { viewModel.navigateTo(MainScreen.HOME) }) {
                        Icon(Icons.AutoMirrored.Filled.ArrowBack, "Back")
                    }
                },
                colors = TopAppBarDefaults.topAppBarColors(containerColor = amoledSurface(Color.White))
            )
        }
    ) { padding ->
        Box(
            modifier = Modifier
                .padding(padding)
                .fillMaxSize()
                .background(amoledSurface(Color(0xFFF8FAFC)))
        ) {
            Column(
                modifier = Modifier.fillMaxSize()
            ) {
                // ═══ My Rank Header Card (always visible) ═══
                MyRankHeader(
                    nationalRank = nationalRank,
                    myName = myName,
                    myLevel = myLevel,
                    myXp = myXp,
                    stageRank = stageRank,
                    myAccuracy = uiState.cachedAccuracy,
                    rankImproved = rankImproved,
                    modifier = Modifier.padding(horizontal = 16.dp, vertical = 12.dp)
                )

                // ═══ Rivals Row (when available) ═══
                if (rivals.isNotEmpty()) {
                    RivalsRow(rivals = rivals, modifier = Modifier.padding(horizontal = 16.dp, vertical = 4.dp))
                }

                // ═══ Tab Row ═══
                TabRow(
                    selectedTabIndex = selectedTab,
                    containerColor = amoledSurface(Color.White),
                    contentColor = Color(0xFF1E293B),
                    indicator = { tabPositions ->
                        TabRowDefaults.SecondaryIndicator(
                            Modifier.tabIndicatorOffset(tabPositions[selectedTab]),
                            color = amoledAccent(Color(0xFF6366F1))
                        )
                    }
                ) {
                    Tab(
                        selected = selectedTab == 0,
                        onClick = { selectedTab = 0 },
                        text = {
                            Row(verticalAlignment = Alignment.CenterVertically) {
                                Icon(Icons.Default.Public, null, modifier = Modifier.size(16.dp))
                                Spacer(Modifier.width(6.dp))
                                Text("জাতীয়", fontWeight = FontWeight.Bold, fontSize = 14.sp)
                            }
                        }
                    )
                    Tab(
                        selected = selectedTab == 1,
                        onClick = { selectedTab = 1 },
                        text = {
                            Row(verticalAlignment = Alignment.CenterVertically) {
                                Icon(Icons.Default.BarChart, null, modifier = Modifier.size(16.dp))
                                Spacer(Modifier.width(6.dp))
                                Text("আমার স্তর", fontWeight = FontWeight.Bold, fontSize = 14.sp)
                            }
                        }
                    )
                }

                // ═══ Tab Content ═══
                when (selectedTab) {
                    0 -> NationalTab(
                        leaders = nationalLeaders,
                        scrollState = nationalScrollState
                    )
                    1 -> LevelTab(
                        leaders = levelLeaders,
                        myName = myName,
                        userLevel = myLevel,
                        userXp = myXp,
                        scrollState = levelScrollState
                    )
                }
            }

            // ═══ Scroll-to-top FAB ═══
            val fabVisible by remember {
                derivedStateOf {
                    val state = if (selectedTab == 0) nationalScrollState else levelScrollState
                    state.firstVisibleItemIndex > 3
                }
            }
            val coroutineScope = rememberCoroutineScope()
            val fabScale by animateFloatAsState(
                targetValue = if (fabVisible) 1f else 0f,
                animationSpec = spring(
                    dampingRatio = 0.5f,
                    stiffness = Spring.StiffnessMedium
                ),
                label = "fabScale"
            )
            if (fabVisible) {
                FloatingActionButton(
                    onClick = {
                        val state = if (selectedTab == 0) nationalScrollState else levelScrollState
                        coroutineScope.launch {
                            state.animateScrollToItem(0)
                        }
                    },
                    modifier = Modifier
                        .align(Alignment.BottomEnd)
                        .padding(16.dp)
                        .scale(fabScale)
                        .graphicsLayer {
                            val t = fabScale
                            shadowElevation = t * 8.dp.toPx()
                        },
                    containerColor = amoledAccent(Color(0xFF6366F1)),
                    contentColor = Color.White,
                    shape = CircleShape,
                    elevation = FloatingActionButtonDefaults.elevation(
                        defaultElevation = 8.dp,
                        pressedElevation = 12.dp
                    )
                ) {
                    Icon(
                        Icons.Default.KeyboardArrowUp,
                        "Scroll to top",
                        modifier = Modifier.size(28.dp)
                    )
                }
            }
        }
    }
}

// ═══════════════════════════════════════════════════════
//  NATIONAL TAB — Only bots, no user entry
// ═══════════════════════════════════════════════════════
@Composable
private fun NationalTab(
    leaders: List<RankCandidate>,
    scrollState: androidx.compose.foundation.lazy.LazyListState
) {
    LazyColumn(
        state = scrollState,
        modifier = Modifier
            .fillMaxSize()
            .padding(horizontal = 16.dp),
        contentPadding = PaddingValues(vertical = 12.dp),
        verticalArrangement = Arrangement.spacedBy(10.dp)
    ) {
        // Section header
        item {
            Row(
                modifier = Modifier.fillMaxWidth().padding(bottom = 8.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text(
                    "শীর্ষ ৫০০ প্রতিযোগী (৪৭তম-৫১তম বিসিএস)",
                    fontWeight = FontWeight.Bold,
                    fontSize = 15.sp,
                    color = amoledText(Color(0xFF1E293B)),
                    modifier = Modifier.weight(1f)
                )
                Surface(
                    shape = RoundedCornerShape(12.dp),
                    color = amoledAccent(Color(0xFF6366F1)).copy(0.1f)
                ) {
                    Text(
                        "${leaders.size} জন",
                        modifier = Modifier.padding(horizontal = 10.dp, vertical = 4.dp),
                        fontSize = 11.sp,
                        fontWeight = FontWeight.Bold,
                        color = amoledText(Color(0xFF6366F1))
                    )
                }
            }
        }

        // Show all bot entries — no user inserted
        items(leaders) { entry ->
            LeaderboardItem(entry = entry, isCurrentUser = false)
        }

        // Bottom spacer
        item { Spacer(Modifier.height(80.dp)) }
    }
}

// ═══════════════════════════════════════════════════════
//  LEVEL TAB — Same-level leaderboard with user
// ═══════════════════════════════════════════════════════
@Composable
private fun LevelTab(
    leaders: List<RankCandidate>,
    myName: String,
    userLevel: String,
    userXp: Int,
    scrollState: androidx.compose.foundation.lazy.LazyListState
) {
    // Auto-scroll to user's entry in level tab
    LaunchedEffect(leaders) {
        val userIndex = leaders.indexOfFirst { it.name == myName && it.title == "আপনি" }
        if (userIndex >= 0) {
            delay(300)
            scrollState.animateScrollToItem(userIndex + 1) // +1 for header
        }
    }

    val levelColor = when (userLevel) {
        "Guru" -> amoledAccent(Color(0xFFE11D48))
        "Master" -> amoledAccent(Color(0xFFF59E0B))
        "Scholar" -> amoledAccent(Color(0xFF10B981))
        "Learner" -> amoledAccent(Color(0xFF6366F1))
        else -> Color(0xFF94A3B8)
    }

    LazyColumn(
        state = scrollState,
        modifier = Modifier
            .fillMaxSize()
            .padding(horizontal = 16.dp),
        contentPadding = PaddingValues(vertical = 12.dp),
        verticalArrangement = Arrangement.spacedBy(10.dp)
    ) {
        // Level info header
        item {
            Card(
                modifier = Modifier.fillMaxWidth(),
                shape = RoundedCornerShape(16.dp),
                colors = CardDefaults.cardColors(containerColor = levelColor.copy(0.08f))
            ) {
                Row(
                    modifier = Modifier.padding(16.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    // Level badge
                    Box(
                        modifier = Modifier
                            .size(44.dp)
                            .background(levelColor.copy(0.15f), RoundedCornerShape(12.dp)),
                        contentAlignment = Alignment.Center
                    ) {
                        Text(
                            userLevel.take(1),
                            fontWeight = FontWeight.Black,
                            fontSize = 20.sp,
                            color = levelColor
                        )
                    }
                    Spacer(Modifier.width(14.dp))
                    Column(Modifier.weight(1f)) {
                        Text(
                            "$userLevel স্তরের প্রতিযোগী",
                            fontWeight = FontWeight.Bold,
                            fontSize = 16.sp,
                            color = amoledText(Color(0xFF1E293B))
                        )
                        Text(
                            "${leaders.size} জন প্রতিযোগী",
                            fontSize = 12.sp,
                            color = Color.Gray
                        )
                    }
                    Surface(
                        shape = RoundedCornerShape(10.dp),
                        color = levelColor.copy(0.15f)
                    ) {
                        Text(
                            "$userXp XP",
                            modifier = Modifier.padding(horizontal = 10.dp, vertical = 4.dp),
                            fontWeight = FontWeight.Bold,
                            color = levelColor,
                            fontSize = 12.sp
                        )
                    }
                }
            }
        }

        if (leaders.isEmpty()) {
            item {
                Box(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(vertical = 40.dp),
                    contentAlignment = Alignment.Center
                ) {
                    Text("কোনো প্রতিযোগী পাওয়া যায়নি", color = Color.Gray)
                }
            }
        } else {
            items(leaders) { entry ->
                LeaderboardItem(
                    entry = entry,
                    isCurrentUser = entry.name == myName && entry.title == "আপনি"
                )
            }
        }

        item { Spacer(Modifier.height(80.dp)) }
    }
}

// ═══════════════════════════════════════════════════════
//  MY RANK HEADER CARD
// ═══════════════════════════════════════════════════════
@Composable
private fun MyRankHeader(
    nationalRank: Int,
    myName: String,
    myLevel: String,
    myXp: Int,
    stageRank: Pair<String, Int>,
    myAccuracy: Int,
    rankImproved: Boolean?,
    modifier: Modifier = Modifier
) {
    val headerColor = when {
        nationalRank <= 10 -> amoledAccent(Color(0xFF059669))
        nationalRank <= 10000 -> amoledAccent(Color(0xFF6366F1))
        else -> Color(0xFF1E293B)
    }

    val myNameInitial = myName.take(1).uppercase()

    // Animated trophy for rank improvement
    val trophyScale by animateFloatAsState(
        targetValue = if (rankImproved == true) 1f else 0f,
        animationSpec = spring(dampingRatio = 0.4f, stiffness = Spring.StiffnessLow)
    )
    val infiniteTransition = rememberInfiniteTransition(label = "trophyGlow")
    val trophyGlow by infiniteTransition.animateFloat(
        initialValue = 0.6f,
        targetValue = 1f,
        animationSpec = infiniteRepeatable(
            animation = tween(800, easing = EaseInOutCubic),
            repeatMode = RepeatMode.Reverse
        ),
        label = "trophyGlow"
    )

    Card(
        modifier = modifier.fillMaxWidth(),
        shape = RoundedCornerShape(24.dp),
        colors = CardDefaults.cardColors(containerColor = headerColor),
        elevation = CardDefaults.cardElevation(8.dp)
    ) {
        Column(
            modifier = Modifier.padding(20.dp),
            horizontalAlignment = Alignment.CenterHorizontally
        ) {
            // National Rank Badge
            Row(
                modifier = Modifier
                    .background(Color(0xFF1E293B).copy(0.25f), RoundedCornerShape(40.dp))
                    .padding(horizontal = 16.dp, vertical = 6.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                // Rank-improvement trophy
                if (rankImproved == true) {
                    Box(
                        modifier = Modifier
                            .scale(trophyScale)
                            .graphicsLayer(alpha = trophyGlow)
                    ) {
                        Icon(
                            Icons.Default.EmojiEvents,
                            null,
                            tint = amoledAccent(Color(0xFFFFD700)),
                            modifier = Modifier.size(22.dp)
                        )
                    }
                    Spacer(Modifier.width(6.dp))
                }
                Icon(
                    when {
                        nationalRank <= 10 -> Icons.Default.EmojiEvents
                        nationalRank <= 100 -> Icons.Default.MilitaryTech
                        else -> Icons.Default.Star
                    },
                    null,
                    tint = when {
                        nationalRank <= 10 -> amoledAccent(Color(0xFFFFD700))
                        nationalRank <= 100 -> amoledSurface(Color(0xFFC0C0C0))
                        else -> Color.White
                    },
                    modifier = Modifier.size(18.dp)
                )
                Spacer(Modifier.width(8.dp))
                Text(
                    "জাতীয় র্যাঙ্ক: #${String.format(Locale.US, "%,d", nationalRank)} / ৫০০,০০০",
                    color = Color.White,
                    fontWeight = FontWeight.ExtraBold,
                    fontSize = 14.sp
                )
            }

            Spacer(Modifier.height(14.dp))

            // User info row
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically
            ) {
                Box(
                    modifier = Modifier
                        .size(48.dp)
                        .background(Color(0xFF1E293B).copy(0.3f), CircleShape),
                    contentAlignment = Alignment.Center
                ) {
                    Text(myNameInitial, color = Color.White, fontWeight = FontWeight.Black, fontSize = 20.sp)
                }
                Spacer(Modifier.width(14.dp))
                Column(Modifier.weight(1f)) {
                    Text(myName, color = Color.White, fontWeight = FontWeight.Bold, fontSize = 18.sp)
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Text("$myLevel • $myXp XP", color = amoledText(Color(0xFFCBD5E1)), fontSize = 13.sp)
                        if (myAccuracy > 0) {
                            Spacer(Modifier.width(8.dp))
                            Surface(
                                shape = RoundedCornerShape(8.dp),
                                color = amoledText(Color(0xFF1E293B)).copy(0.3f)
                            ) {
                                Text(
                                    "${myAccuracy}%",
                                    modifier = Modifier.padding(horizontal = 6.dp, vertical = 2.dp),
                                    color = Color.White,
                                    fontSize = 10.sp,
                                    fontWeight = FontWeight.Bold
                                )
                            }
                        }
                    }
                }
            }

            Spacer(Modifier.height(14.dp))

            // Stage + Level Row
            Surface(
                shape = RoundedCornerShape(16.dp),
                color = amoledText(Color(0xFF1E293B)).copy(alpha = 0.25f)
            ) {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 16.dp, vertical = 10.dp),
                    horizontalArrangement = Arrangement.SpaceEvenly
                ) {
                    StatItem("আপনার স্তর", stageRank.first)
                    StatItem("স্তরে র্যাঙ্ক", "#${stageRank.second}")
                    StatItem("মোট এক্সপি", "$myXp")
                }
            }
        }
    }
}

// ═══════════════════════════════════════════════════════
//  RIVALS ROW
// ═══════════════════════════════════════════════════════
@Composable
private fun RivalsRow(
    rivals: List<LeaderboardEngine.BotProfile>,
    modifier: Modifier = Modifier
) {
    Column(modifier = modifier) {
        Row(
            verticalAlignment = Alignment.CenterVertically,
            modifier = Modifier.padding(bottom = 6.dp)
        ) {
            Icon(Icons.Default.Whatshot, null, tint = amoledText(Color(0xFFE11D48)), modifier = Modifier.size(16.dp))
            Spacer(Modifier.width(4.dp))
            Text(
                "প্রতিদ্বন্দ্বী",
                fontWeight = FontWeight.Bold,
                fontSize = 13.sp,
                color = amoledText(Color(0xFFE11D48)),
        )
        }
        LazyRow(
            horizontalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            items(rivals) { rival ->
                Card(
                    shape = RoundedCornerShape(14.dp),
                    colors = CardDefaults.cardColors(containerColor = amoledSurface(Color.White)),
                    elevation = CardDefaults.cardElevation(2.dp),
                    border = BorderStroke(1.dp, amoledAccent(Color(0xFFE11D48)).copy(0.2f))
                ) {
                    Row(
                        modifier = Modifier.padding(12.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Box(
                            modifier = Modifier
                                .size(36.dp)
                                .background(amoledAccent(Color(0xFFE11D48)).copy(0.1f), CircleShape),
                            contentAlignment = Alignment.Center
                        ) {
                            Text(
                                rival.name.take(1).uppercase(),
                                color = amoledAccent(Color(0xFFE11D48)),
                                fontWeight = FontWeight.Black,
                                fontSize = 14.sp
                            )
                        }
                        Spacer(Modifier.width(10.dp))
                        Column(modifier = Modifier.width(140.dp)) {
                            Text(
                                rival.name,
                                fontWeight = FontWeight.Bold,
                                fontSize = 12.sp,
                                color = amoledText(Color(0xFF1E293B)),
                                maxLines = 1
                            )
                            Text(
                                "${rival.xp} XP",
                                fontSize = 10.sp,
                                color = amoledAccent(Color(0xFFE11D48)),
                                fontWeight = FontWeight.Medium
                            )
                            if (rival.rivalryMessage != null) {
                                Text(
                                    rival.rivalryMessage,
                                    fontSize = 9.sp,
                                    color = Color(0xFF64748B),
                                    maxLines = 2,
                                    lineHeight = 11.sp
                                )
                            }
                        }
                    }
                }
            }
        }
    }
}

// ═══════════════════════════════════════════════════════
//  COMMON COMPONENTS
// ═══════════════════════════════════════════════════════

@Composable
private fun StatItem(label: String, value: String) {
    Column(horizontalAlignment = Alignment.CenterHorizontally) {
        Text(value, color = Color.White, fontWeight = FontWeight.Black, fontSize = 16.sp)
        Text(label, color = amoledText(Color(0xFFCBD5E1)), fontSize = 10.sp)
    }
}

@Composable
fun LeaderboardItem(entry: RankCandidate, isCurrentUser: Boolean = false) {
    val bgColor = if (isCurrentUser) amoledAccent(Color(0xFF6366F1)).copy(0.08f) else Color.White
    val borderColor = if (isCurrentUser) amoledAccent(Color(0xFF6366F1)).copy(0.3f) else amoledSurface(Color(0xFFF1F5F9))

    Card(
        modifier = Modifier.fillMaxWidth(),
        shape = RoundedCornerShape(16.dp),
        colors = CardDefaults.cardColors(containerColor = bgColor),
        elevation = CardDefaults.cardElevation(if (isCurrentUser) 4.dp else 1.dp),
        border = BorderStroke(1.dp, borderColor)
    ) {
        Row(
            modifier = Modifier.padding(horizontal = 14.dp, vertical = 12.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            // Rank Badge
            Box(
                modifier = Modifier
                    .size(36.dp)
                    .background(
                        when (entry.rank) {
                            1 -> Brush.verticalGradient(listOf(amoledAccent(Color(0xFFFFD700)), amoledAccent(Color(0xFFF59E0B))))
                            2 -> Brush.verticalGradient(listOf(amoledSurface(Color(0xFFE2E8F0)), Color(0xFF94A3B8)))
                            3 -> Brush.verticalGradient(listOf(amoledAccent(Color(0xFFCD7F32)), amoledAccent(Color(0xFF92400E))))
                            else -> Brush.verticalGradient(listOf(amoledSurface(Color(0xFFF1F5F9)), amoledSurface(Color(0xFFE2E8F0))))
                        },
                        CircleShape
                    ),
                contentAlignment = Alignment.Center
            ) {
                if (entry.rank <= 3) {
                    Icon(
                        Icons.Default.EmojiEvents,
                        null,
                        tint = Color.White,
                        modifier = Modifier.size(18.dp)
                    )
                } else {
                    Text(
                        "${entry.rank}",
                        fontWeight = FontWeight.Black,
                        color = if (isCurrentUser) amoledAccent(Color(0xFF6366F1)) else Color(0xFF64748B),
                        fontSize = 13.sp
                    )
                }
            }

            Spacer(Modifier.width(12.dp))

            // Name + Title
            Column(Modifier.weight(1f)) {
                Text(
                    entry.name,
                    fontWeight = FontWeight.Bold,
                    color = if (isCurrentUser) amoledAccent(Color(0xFF6366F1)) else amoledText(Color(0xFF1E293B)),
                    fontSize = 14.sp
                )
                Text(
                    if (isCurrentUser) "আপনি" else entry.title,
                    fontSize = 11.sp,
                    color = Color(0xFF64748B),
                    fontWeight = FontWeight.Medium,
                    maxLines = 1
                )
            }

            Spacer(Modifier.width(8.dp))

            // XP + Level
            Column(horizontalAlignment = Alignment.End) {
                Surface(
                    color = when (entry.level) {
                        "Guru" -> amoledAccent(Color(0xFFE11D48)).copy(0.1f)
                        "Master" -> amoledAccent(Color(0xFFF59E0B)).copy(0.1f)
                        "Scholar" -> amoledAccent(Color(0xFF10B981)).copy(0.1f)
                        "Learner" -> amoledAccent(Color(0xFF6366F1)).copy(0.1f)
                        else -> Color(0xFF94A3B8).copy(0.1f)
                    },
                    shape = RoundedCornerShape(8.dp)
                ) {
                    Text(
                        "${entry.xp} XP",
                        modifier = Modifier.padding(horizontal = 8.dp, vertical = 3.dp),
                        fontWeight = FontWeight.Black,
                        color = when (entry.level) {
                            "Guru" -> amoledAccent(Color(0xFFE11D48))
                            "Master" -> amoledAccent(Color(0xFFF59E0B))
                            "Scholar" -> amoledAccent(Color(0xFF10B981))
                            "Learner" -> amoledAccent(Color(0xFF6366F1))
                            else -> Color(0xFF94A3B8)
                        },
                        fontSize = 11.sp
                    )
                }
                Spacer(Modifier.height(3.dp))
                Text(
                    entry.level,
                    fontSize = 10.sp,
                    fontWeight = FontWeight.Bold,
                    color = when (entry.level) {
                        "Guru" -> amoledAccent(Color(0xFFE11D48))
                        "Master" -> amoledAccent(Color(0xFFF59E0B))
                        else -> amoledAccent(Color(0xFF10B981))
                    }
                )
            }
        }
    }
}
