package isr.offlineproject.bcsguru.ui.screens

import androidx.compose.animation.*
import androidx.compose.animation.core.tween
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyListState
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.*
import androidx.compose.material.icons.filled.*
import androidx.compose.material3.*
import androidx.compose.runtime.*
import kotlinx.coroutines.flow.first
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import isr.offlineproject.bcsguru.model.HomeSection
import isr.offlineproject.bcsguru.model.HomeSectionStyle
import isr.offlineproject.bcsguru.model.homeCardShapeFromString
import isr.offlineproject.bcsguru.viewmodel.MainScreen
import isr.offlineproject.bcsguru.viewmodel.QuestionViewModel
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.interaction.collectIsPressedAsState
import androidx.compose.ui.draw.scale
import androidx.compose.ui.focus.focusModifier
import androidx.compose.foundation.lazy.rememberLazyListState
import isr.offlineproject.bcsguru.ui.theme.t
import isr.offlineproject.bcsguru.ui.theme.amoledAccent
import isr.offlineproject.bcsguru.ui.theme.amoledSurface

/**
 * A modular simpler home screen with polished visuals.
 * Renders only the sections the user has enabled, in their chosen order.
 */
@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun SimpleHomeScreen(
    viewModel: QuestionViewModel,
    onOpenDrawer: () -> Unit,
    listState: LazyListState = rememberLazyListState()
) {
    val uiState by viewModel.uiState.collectAsState()
    val isEnglish = uiState.userSettings.language == "English"
    val avgScore = uiState.cachedAvgScore
    val sections = remember(uiState.userSettings.simpleHomeSections) {
        viewModel.getSimpleHomeSections()
    }

    // Persist exact scroll position (item index + pixel offset) whenever leaving SimpleHomeScreen
    DisposableEffect(listState) {
        onDispose {
            viewModel.saveHomeScroll(
                listState.firstVisibleItemIndex,
                listState.firstVisibleItemScrollOffset
            )
        }
    }

    val activeStyles = uiState.userSettings.simpleHomeSectionStyles

    LazyColumn(
        modifier = Modifier
            .fillMaxSize()
            .background(MaterialTheme.colorScheme.background)
            .statusBarsPadding(),
        state = listState,
        verticalArrangement = Arrangement.spacedBy(0.dp)
    ) {
        val seenGroups = mutableSetOf<String>()

        // ── Header (always shown, not toggleable) ──
        item(key = "simple_header", contentType = "header") {
            SimpleHeader(
                name = uiState.userProfile.name,
                levelName = viewModel.getStudentLevel().first,
                xp = viewModel.getStudentLevel().second,
                onOpenDrawer = onOpenDrawer
            )
        }

        // ── Google-style Search Bar ──
        item(key = "simple_search_bar", contentType = "search") {
            Box(modifier = Modifier.padding(top = 6.dp, bottom = 4.dp)) {
                HomeSearchBar(
                    onClick = { viewModel.navigateTo(MainScreen.SEARCH) },
                    onHistoryClick = { viewModel.navigateTo(MainScreen.SEARCH_HISTORY) },
                    onDictionaryClick = { viewModel.navigateTo(MainScreen.DICTIONARY) }
                )
            }
        }

        // ── Section divider before first section ──
        if (sections.isNotEmpty()) {
            item(key = "section_divider", contentType = "divider") {
                Spacer(Modifier.height(4.dp))
            }
        }

        // ── Continue Reading (Topic / Question Bank) ──
        val continueSession = uiState.continueReadingSession
        if (continueSession != null) {
            item(key = "simple_continue_reading", contentType = "continue_reading") {
                Box(modifier = Modifier.padding(horizontal = 16.dp, vertical = 6.dp)) {
                    ContinueReadingHomeCard(
                        session = continueSession,
                        onResume = { viewModel.resumeContinueReading() },
                        onDismiss = { viewModel.dismissContinueReading() }
                    )
                }
            }
        }

        // ── Render each enabled section in order ──
        for (section in sections) {
            val style = activeStyles[section.name] ?: HomeSectionStyle()
            val sectionGroup = style.groupName.ifBlank { null }
            val sectionShape = homeCardShapeFromString(style.cardShape)
            val sectionColor = Color(style.accentColor)

            // ── Group Header ──
            if (sectionGroup != null && seenGroups.add(sectionGroup)) {
                item(key = "group_${sectionGroup}", contentType = "group_header") {
                    AnimatedGroupHeader(sectionGroup)
                }
            }

            // ── Section Content ──
            when (section) {
                HomeSection.STATS -> {
                    item(key = "stats", contentType = "stats") {
                        PolishedStatsRow(
                            avgScore = avgScore,
                            streak = uiState.cachedStreak,
                            todayPracticed = uiState.cachedTodayPracticedCount,
                            dailyGoal = uiState.userSettings.dailyGoal,
                            accuracy = uiState.cachedAccuracy,
                            cardShape = sectionShape,
                            accentColor = sectionColor
                        )
                    }
                }

                HomeSection.QUICK_START -> {
                    item(key = "qs_title") {
                        PolishedSectionTitle(t("দ্রুত শুরু করুন"))
                    }
                    item(key = "qs_row") {
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .horizontalScroll(rememberScrollState())
                                .padding(horizontal = 16.dp),
                            horizontalArrangement = Arrangement.spacedBy(12.dp)
                        ) {
                            PolishedQuickCard(
                                title = t("কুইক স্প্রিন্ট"),
                                subtitle = t("১০টি প্রশ্ন"),
                                icon = Icons.Default.Speed,
                                color = amoledAccent(Color(0xFF8B5CF6))
                            ) { viewModel.startExam("Quick Sprint", count = 10) }
                            PolishedQuickCard(
                                title = t("রিয়েল বিসিএস"),
                                subtitle = t("২০০ প্রশ্ন"),
                                icon = Icons.Default.EmojiEvents,
                                color = amoledAccent(Color(0xFFF59E0B))
                            ) { viewModel.startExam("Real", count = 200) }
                            PolishedQuickCard(
                                title = t("মডেল টেস্ট"),
                                subtitle = t("পূর্ণ পরীক্ষা"),
                                icon = Icons.AutoMirrored.Filled.FactCheck,
                                color = amoledAccent(Color(0xFF10B981))
                            ) { viewModel.startExam("Model", count = 200) }
                            PolishedQuickCard(
                                title = t("লাইভ টেস্ট"),
                                subtitle = t("আজকের বিষয়"),
                                icon = Icons.Default.FlashOn,
                                color = amoledAccent(Color(0xFF6366F1))
                            ) { viewModel.startExam("Live") }
                        }
                    }
                }

                HomeSection.TODAYS_STUDY_PLAN -> {
                    if (uiState.todaysStudyTopics.isNotEmpty()) {
                        item(key = "sp_title") {
                            PolishedSectionTitle(t("আজকের পড়া"))
                        }
                        item(key = "sp_card") {
                            TodayStudyCard(
                                topics = uiState.todaysStudyTopics,
                                onClick = { viewModel.navigateTo(MainScreen.ADVANCED_STUDY_PLAN) }
                            )
                        }
                    }
                }

                HomeSection.DAILY_DOSE -> {
                    // The ডেইলি ডোজ card (same section as the full home) sits
                    // right under the "আজকের পড়া" study-plan section.
                    item(key = "daily_dose") {
                        Box(modifier = Modifier.padding(horizontal = 16.dp, vertical = 4.dp)) {
                            DailyDoseSection(
                                doses = uiState.dailyDoses,
                                completedIds = uiState.completedDoseIds,
                                onRefresh = { viewModel.refreshDoseByType(it) },
                                onToggleCompletion = { viewModel.toggleDoseCompletion(it) }
                            )
                        }
                    }
                }

                HomeSection.TOOLS_RESOURCES -> {
                    item(key = "tools_title") {
                        PolishedSectionTitle(t("টুলস ও রিসোর্স"))
                    }
                    item(key = "tools_row") {
                        val tools = listOf(
                            ToolItem(t("সিলেবাস"), Icons.Default.AutoStories, amoledAccent(Color(0xFFEC4899))) { viewModel.navigateTo(MainScreen.SYLLABUS) },
                            ToolItem(t("নোটস"), Icons.Default.MenuBook, amoledAccent(Color(0xFF6366F1))) { viewModel.navigateTo(MainScreen.NOTES) },
                            ToolItem(t("পরীক্ষা"), Icons.Default.EmojiEvents, amoledAccent(Color(0xFFF59E0B))) { viewModel.navigateTo(MainScreen.EXAM_SELECTION) },
                            ToolItem(t("প্রশ্ন ব্যাংক"), Icons.AutoMirrored.Filled.LibraryBooks, amoledAccent(Color(0xFFF59E0B))) { viewModel.navigateTo(MainScreen.QUESTION_BANK) },
                            ToolItem(t("প্র্যাকটিস"), Icons.Default.AppRegistration, amoledAccent(Color(0xFF06B6D4))) { viewModel.navigateTo(MainScreen.PRACTICE_SETUP) },
                            ToolItem(t("ফলাফল"), Icons.Default.BarChart, amoledAccent(Color(0xFF8B5CF6))) { viewModel.navigateTo(MainScreen.HISTORY) },
                            ToolItem(t("ভিডিও"), Icons.Default.VideoLibrary, amoledAccent(Color(0xFFDC2626))) { viewModel.navigateTo(MainScreen.VIDEO) },
                            ToolItem(t("পিডিএফ"), Icons.Default.PictureAsPdf, amoledAccent(Color(0xFFE11D48))) { viewModel.navigateTo(MainScreen.PDF_LIBRARY) },
                            ToolItem(t("OMR শিট PDF"), Icons.Default.GridView, amoledAccent(Color(0xFF16A34A))) { viewModel.navigateTo(MainScreen.OMR_GENERATOR) },
                            ToolItem(t("OMR স্ক্যানার"), Icons.Default.CameraAlt, amoledAccent(Color(0xFF6366F1))) { viewModel.navigateTo(MainScreen.OMR_SCANNER) },
                            ToolItem(t("অভিধান"), Icons.AutoMirrored.Filled.MenuBook, amoledAccent(Color(0xFF7C3AED))) { viewModel.navigateTo(MainScreen.DICTIONARY) },
                            ToolItem(t("মানচিত্র"), Icons.Default.Map, amoledAccent(Color(0xFF10B981))) { viewModel.navigateTo(MainScreen.INTERACTIVE_MAP) },
                            ToolItem(t("সার্চ"), Icons.Default.Search, amoledAccent(Color(0xFF06B6D4))) { viewModel.navigateTo(MainScreen.SEARCH) },
                            ToolItem(t("ট্র্যাকার"), Icons.Default.Timeline, amoledAccent(Color(0xFF14B8A6))) { viewModel.navigateTo(MainScreen.PREPARATION_TRACKER) },
                            ToolItem(t("সেটিংস"), Icons.Default.Settings, Color(0xFF64748B)) { viewModel.navigateTo(MainScreen.SETTINGS) },
                        )
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .horizontalScroll(rememberScrollState())
                                .padding(horizontal = 16.dp),
                            horizontalArrangement = Arrangement.spacedBy(12.dp)
                        ) {
                            tools.forEach { tool ->
                                GlassToolChip(
                                    icon = tool.icon,
                                    label = tool.label,
                                    color = tool.color,
                                    onClick = tool.onClick
                                )
                            }
                        }
                    }
                }

                HomeSection.WORD_OF_DAY -> {
                    item(key = "word") {
                        Box(modifier = Modifier.padding(horizontal = 16.dp, vertical = 4.dp)) {
                            WordOfTheDayCard(
                                onClick = { viewModel.navigateTo(MainScreen.DICTIONARY) }
                            )
                        }
                    }
                }

                HomeSection.RECENT_RESULTS -> {
                    if (uiState.recentExamHistory.isNotEmpty()) {
                        item(key = "recent_title") {
                            PolishedSectionTitle(t("সাম্প্রতিক ফলাফল"))
                        }
                        item(key = "recent_list") {
                            Column(modifier = Modifier.padding(horizontal = 16.dp)) {
                                uiState.recentExamHistory.take(5).forEach { result ->
                                    RecentResultItem(result = result)
                                    Spacer(Modifier.height(6.dp))
                                }
                            }
                        }
                    }
                }
            }
        }

        item { Spacer(Modifier.height(80.dp)) }
    }
}

// ═══════════════════════════════════════
//  SECTION PIECES
// ═══════════════════════════════════════

// ─── Animated Group Header ───

@Composable
private fun AnimatedGroupHeader(groupName: String) {
    val animProgress by animateFloatAsState(
        targetValue = 1f,
        animationSpec = tween(400, delayMillis = 50)
    )

    Box(
        modifier = Modifier
            .fillMaxWidth()
            .padding(horizontal = 20.dp, vertical = 8.dp)
    ) {
        Row(
            verticalAlignment = Alignment.CenterVertically,
            modifier = Modifier
                .background(
                    MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.4f),
                    RoundedCornerShape(10.dp)
                )
                .padding(horizontal = 12.dp, vertical = 5.dp)
        ) {
            // Animated folder icon
            Icon(
                Icons.Default.Folder,
                null,
                modifier = Modifier.size(15.dp),
                tint = MaterialTheme.colorScheme.primary.copy(alpha = animProgress)
            )
            Spacer(Modifier.width(7.dp))
            Text(
                groupName,
                fontSize = 11.sp,
                fontWeight = FontWeight.SemiBold,
                letterSpacing = 0.5.sp,
                color = MaterialTheme.colorScheme.primary.copy(alpha = animProgress)
            )
            Spacer(Modifier.width(5.dp))
            // Small decorative line
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .height(1.dp)
                    .background(
                        MaterialTheme.colorScheme.primary.copy(alpha = 0.15f * animProgress),
                        RoundedCornerShape(1.dp)
                    )
            )
        }
    }
}

// ─── Polished Section Title ───

@Composable
private fun PolishedSectionTitle(title: String) {
    val barAnim by animateFloatAsState(
        targetValue = 1f,
        animationSpec = tween(350)
    )

    Row(
        verticalAlignment = Alignment.CenterVertically,
        modifier = Modifier
            .fillMaxWidth()
            .padding(start = 20.dp, end = 20.dp, top = 20.dp, bottom = 6.dp)
    ) {
        // Animated gradient bar
        Box(
            modifier = Modifier
                .width((4 * barAnim).dp)
                .height(22.dp)
                .clip(RoundedCornerShape(2.dp))
                .background(
                    Brush.verticalGradient(
                        listOf(
                            MaterialTheme.colorScheme.primary,
                            MaterialTheme.colorScheme.secondary
                        )
                    )
                )
        )
        Spacer(Modifier.width(12.dp))
        Text(
            title,
            style = MaterialTheme.typography.titleSmall,
            fontWeight = FontWeight.Bold,
            color = MaterialTheme.colorScheme.onSurface,
            letterSpacing = 0.3.sp
        )
    }
}

// ─── Header ───

@Composable
private fun SimpleHeader(
    name: String,
    levelName: String,
    xp: Int,
    onOpenDrawer: () -> Unit
) {
    val calendar = java.util.Calendar.getInstance()
    val hour = calendar.get(java.util.Calendar.HOUR_OF_DAY)
    val greeting = when (hour) {
        in 5..11 -> t("শুভ সকাল")
        in 12..16 -> t("শুভ অপরাহ্ণ")
        in 17..20 -> t("শুভ সন্ধ্যা")
        else -> t("শুভ রাত্রি")
    }

    Box(
        modifier = Modifier
            .fillMaxWidth()
            .padding(top = 8.dp, bottom = 4.dp)
    ) {
        Surface(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 16.dp),
            shape = RoundedCornerShape(24.dp),
            color = Color.Transparent,
            tonalElevation = 0.dp
        ) {
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .background(
                        Brush.linearGradient(
                            colors = listOf(
                                MaterialTheme.colorScheme.primary,
                                MaterialTheme.colorScheme.primary.copy(alpha = 0.85f),
                                MaterialTheme.colorScheme.primaryContainer
                            ),
                            start = Offset.Zero,
                            end = Offset(800f, 400f)
                        ),
                        RoundedCornerShape(24.dp)
                    )
                    .padding(16.dp)
            ) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    // Avatar with subtle glow
                    Box(
                        modifier = Modifier
                            .size(44.dp)
                            .background(
                                Color.White.copy(alpha = 0.2f),
                                RoundedCornerShape(14.dp)
                            ),
                        contentAlignment = Alignment.Center
                    ) {
                        val initial = name.firstOrNull()?.uppercase() ?: "ব"
                        Text(
                            initial,
                            fontWeight = FontWeight.Black,
                            fontSize = 20.sp,
                            color = Color.White
                        )
                    }
                    Spacer(Modifier.width(14.dp))
                    Column(Modifier.weight(1f)) {
                        Text(
                            greeting,
                            fontSize = 11.sp,
                            color = Color.White.copy(alpha = 0.7f),
                            fontWeight = FontWeight.Medium,
                            letterSpacing = 0.5.sp
                        )
                        Text(
                            name,
                            style = MaterialTheme.typography.titleMedium,
                            fontWeight = FontWeight.Bold,
                            color = Color.White,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis,
                            letterSpacing = 0.3.sp
                        )
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            Surface(
                                color = Color.White.copy(alpha = 0.2f),
                                shape = RoundedCornerShape(6.dp)
                            ) {
                                Row(
                                    modifier = Modifier.padding(horizontal = 6.dp, vertical = 2.dp),
                                    verticalAlignment = Alignment.CenterVertically
                                ) {
                                    Icon(
                                        Icons.Default.MilitaryTech,
                                        null,
                                        tint = amoledAccent(Color(0xFFFFD700)),
                                        modifier = Modifier.size(12.dp)
                                    )
                                    Spacer(Modifier.width(3.dp))
                                    Text(
                                        levelName,
                                        fontSize = 10.sp,
                                        fontWeight = FontWeight.Bold,
                                        color = Color.White
                                    )
                                }
                            }
                            Spacer(Modifier.width(6.dp))
                            Text(
                                "$xp XP",
                                fontSize = 11.sp,
                                fontWeight = FontWeight.Bold,
                                color = Color.White.copy(alpha = 0.9f)
                            )
                        }
                    }
                    IconButton(
                        onClick = onOpenDrawer,
                        modifier = Modifier
                            .size(36.dp)
                            .clip(RoundedCornerShape(10.dp))
                            .background(amoledSurface(Color.White).copy(alpha = 0.2f))
                    ) {
                        Icon(Icons.Default.Menu, "Menu", tint = Color.White)
                    }
                }
            }
        }
    }
}

// ═══════════════════════════════════════
//  POLISHED STATS — animated arc rings
// ═══════════════════════════════════════

@Composable
private fun PolishedStatsRow(
    avgScore: Int,
    streak: Int,
    todayPracticed: Int,
    dailyGoal: Int,
    accuracy: Int,
    cardShape: androidx.compose.ui.graphics.Shape = RoundedCornerShape(16.dp),
    accentColor: Color = amoledAccent(Color(0xFF7C3AED))
) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .padding(horizontal = 16.dp, vertical = 8.dp),
        horizontalArrangement = Arrangement.spacedBy(10.dp)
    ) {
        ArcStatCard(
            title = t("নির্ভুলতা"),
            value = "$accuracy%",
            progress = (accuracy / 100f).coerceIn(0f, 1f),
            color = accentColor.copy(alpha = 0.85f),
            shape = cardShape,
            modifier = Modifier.weight(1f)
        )
        ArcStatCard(
            title = t("স্ট্রিক"),
            value = "$streak" + t(" দিন"),
            progress = (streak / 30f).coerceIn(0f, 1f),
            color = accentColor.copy(alpha = 0.7f),
            shape = cardShape,
            modifier = Modifier.weight(1f)
        )
        ArcStatCard(
            title = t("আজ"),
            value = "$todayPracticed/$dailyGoal",
            progress = (todayPracticed.toFloat() / dailyGoal).coerceIn(0f, 1f),
            color = accentColor,
            shape = cardShape,
            modifier = Modifier.weight(1f)
        )
    }
}

@Composable
private fun ArcStatCard(
    title: String,
    value: String,
    progress: Float,
    color: Color,
    shape: androidx.compose.ui.graphics.Shape = RoundedCornerShape(16.dp),
    modifier: Modifier = Modifier
) {
    val animProgress by animateFloatAsState(
        targetValue = progress,
        animationSpec = tween(700, delayMillis = 100)
    )
    // Small horizontal offset for subtle card lift
    val elevationAnim by animateFloatAsState(
        targetValue = if (progress > 0.3f) 3f else 1f,
        animationSpec = tween(500)
    )

    Card(
        modifier = modifier,
        shape = shape,
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
        elevation = CardDefaults.cardElevation(elevationAnim.dp)
    ) {
        Column(
            modifier = Modifier.padding(top = 12.dp, start = 10.dp, end = 10.dp, bottom = 10.dp),
            horizontalAlignment = Alignment.CenterHorizontally
        ) {
            // Animated arc ring
            Box(
                modifier = Modifier.size(50.dp),
                contentAlignment = Alignment.Center
            ) {
                Canvas(modifier = Modifier.fillMaxSize()) {
                    val strokeWidth = 5.dp.toPx()
                    val arcSize = Size(size.width - strokeWidth, size.height - strokeWidth)
                    val topLeft = Offset(strokeWidth / 2, strokeWidth / 2)

                    // Background track
                    drawArc(
                        color = color.copy(alpha = 0.1f),
                        startAngle = -90f,
                        sweepAngle = 360f,
                        useCenter = false,
                        topLeft = topLeft,
                        size = arcSize,
                        style = Stroke(width = strokeWidth, cap = StrokeCap.Round)
                    )
                    // Progress arc
                    drawArc(
                        color = color,
                        startAngle = -90f,
                        sweepAngle = 360f * animProgress,
                        useCenter = false,
                        topLeft = topLeft,
                        size = arcSize,
                        style = Stroke(width = strokeWidth, cap = StrokeCap.Round)
                    )
                }
                // Center text (smaller value)
                Text(
                    value,
                    fontSize = 10.sp,
                    fontWeight = FontWeight.Black,
                    color = color,
                    textAlign = TextAlign.Center,
                    maxLines = 1
                )
            }
            Spacer(Modifier.height(8.dp))
            Text(
                title,
                fontSize = 9.sp,
                color = MaterialTheme.colorScheme.outlineVariant,
                fontWeight = FontWeight.Medium,
                textAlign = TextAlign.Center,
                maxLines = 1
            )
        }
    }
}

// ═══════════════════════════════════════
//  POLISHED QUICK ACTION CARD
// ═══════════════════════════════════════

@Composable
private fun PolishedQuickCard(
    title: String,
    subtitle: String,
    icon: ImageVector,
    color: Color,
    onClick: () -> Unit
) {
    val interactionSource = remember { MutableInteractionSource() }
    val isPressed by interactionSource.collectIsPressedAsState()
    val scale by animateFloatAsState(
        targetValue = if (isPressed) 0.94f else 1f,
        animationSpec = tween(100)
    )
    val elevation by animateFloatAsState(
        targetValue = if (isPressed) 1f else 4f,
        animationSpec = tween(200)
    )

    Card(
        onClick = onClick,
        modifier = Modifier
            .width(150.dp)
            .height(120.dp)
            .scale(scale),
        interactionSource = interactionSource,
        shape = RoundedCornerShape(20.dp),
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
        elevation = CardDefaults.cardElevation(elevation.dp)
    ) {
        Box(modifier = Modifier.fillMaxSize()) {
            // Subtle gradient overlay at the bottom
            Box(
                modifier = Modifier
                    .fillMaxSize()
                    .background(
                        Brush.verticalGradient(
                            colors = listOf(
                                Color.Transparent,
                                color.copy(alpha = 0.04f)
                            ),
                            startY = 0f,
                            endY = Float.POSITIVE_INFINITY
                        )
                    )
            )
            Column(
                modifier = Modifier
                    .fillMaxSize()
                    .padding(14.dp),
                verticalArrangement = Arrangement.SpaceBetween
            ) {
                // Icon with glossy effect
                Box(
                    modifier = Modifier
                        .size(40.dp)
                        .background(color.copy(alpha = 0.12f), RoundedCornerShape(12.dp)),
                    contentAlignment = Alignment.Center
                ) {
                    // Glossy highlight overlay
                    Box(
                        modifier = Modifier
                            .size(20.dp)
                            .align(Alignment.TopStart)
                            .offset(x = 4.dp, y = 4.dp)
                            .background(
                                Color.White.copy(alpha = 0.3f),
                                RoundedCornerShape(topStart = 6.dp, bottomEnd = 6.dp)
                            )
                    )
                    Icon(icon, null, tint = color, modifier = Modifier.size(20.dp))
                }
                Column {
                    Text(
                        title,
                        fontWeight = FontWeight.Bold,
                        fontSize = 14.sp,
                        color = MaterialTheme.colorScheme.onSurface,
                        letterSpacing = 0.2.sp
                    )
                    Text(
                        subtitle,
                        fontSize = 10.sp,
                        color = color.copy(alpha = 0.8f),
                        fontWeight = FontWeight.Medium
                    )
                }
            }
        }
    }
}

// ═══════════════════════════════════════
//  TODAY'S STUDY CARD
// ═══════════════════════════════════════

@Composable
private fun TodayStudyCard(
    topics: List<String>,
    onClick: () -> Unit
) {
    Card(
        modifier = Modifier
            .fillMaxWidth()
            .padding(horizontal = 16.dp),
        shape = RoundedCornerShape(20.dp),
        colors = CardDefaults.cardColors(containerColor = Color.Transparent),
        elevation = CardDefaults.cardElevation(2.dp),
        onClick = onClick
    ) {
        Box(
            modifier = Modifier
                .background(
                    Brush.horizontalGradient(
                        listOf(amoledAccent(Color(0xFF06B6D4)), amoledAccent(Color(0xFF3B82F6)))
                    ),
                    RoundedCornerShape(20.dp)
                )
        ) {
            Row(
                Modifier.padding(16.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                Box(
                    modifier = Modifier
                        .size(44.dp)
                        .background(
                            Color.White.copy(alpha = 0.2f),
                            RoundedCornerShape(12.dp)
                        ),
                    contentAlignment = Alignment.Center
                ) {
                    Icon(
                        Icons.AutoMirrored.Filled.EventNote,
                        null,
                        tint = Color.White
                    )
                }
                Spacer(Modifier.width(14.dp))
                Column(Modifier.weight(1f)) {
                    Text(
                        t("আজকের পড়ার বিষয়"),
                        fontWeight = FontWeight.Bold,
                        color = Color.White,
                        fontSize = 14.sp
                    )
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        val topicsJoined = topics.joinToString(", ")
                        Text(
                            topicsJoined,
                            fontSize = 12.sp,
                            color = Color.White.copy(alpha = 0.85f),
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                        BanglaTag(topicsJoined)
                    }
                }
                Icon(Icons.Default.ChevronRight, null, tint = Color.White)
            }
        }
    }
}

// ═══════════════════════════════════════
//  GLASS TOOL CHIP
// ═══════════════════════════════════════

private data class ToolItem(
    val label: String,
    val icon: ImageVector,
    val color: Color,
    val onClick: () -> Unit
)

@Composable
private fun GlassToolChip(
    icon: ImageVector,
    label: String,
    color: Color,
    onClick: () -> Unit
) {
    val interactionSource = remember { MutableInteractionSource() }
    val isPressed by interactionSource.collectIsPressedAsState()
    val scale by animateFloatAsState(
        targetValue = if (isPressed) 0.92f else 1f,
        animationSpec = tween(100)
    )
    val elevation by animateFloatAsState(
        targetValue = if (isPressed) 1f else 3f,
        animationSpec = tween(100)
    )

    Card(
        onClick = onClick,
        modifier = Modifier
            .width(100.dp)
            .height(80.dp)
            .scale(scale),
        interactionSource = interactionSource,
        shape = RoundedCornerShape(16.dp),
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
        elevation = CardDefaults.cardElevation(elevation.dp)
    ) {
        Column(
            modifier = Modifier.fillMaxSize().padding(10.dp),
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.Center
        ) {
            // Glass-like icon bubble
            Box(
                modifier = Modifier
                    .size(34.dp)
                    .background(
                        color.copy(alpha = 0.12f),
                        RoundedCornerShape(10.dp)
                    ),
                contentAlignment = Alignment.Center
            ) {
                Icon(icon, null, tint = color, modifier = Modifier.size(18.dp))
            }
            Spacer(Modifier.height(5.dp))
            Text(
                label,
                fontSize = 10.sp,
                fontWeight = FontWeight.SemiBold,
                color = MaterialTheme.colorScheme.onSurface,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
                textAlign = TextAlign.Center
            )
        }
    }
}
