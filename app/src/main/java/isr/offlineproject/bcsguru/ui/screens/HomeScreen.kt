package isr.offlineproject.bcsguru.ui.screens

import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.snap
import androidx.compose.animation.core.tween
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyListState
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.*
import androidx.compose.material.icons.filled.*
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.drawBehind
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.lerp
import androidx.compose.ui.graphics.luminance
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.drawscope.rotate
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.layout.onSizeChanged
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.LocalHapticFeedback
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import isr.offlineproject.bcsguru.service.TtsManager
import isr.offlineproject.bcsguru.ui.theme.amoledAccent
import isr.offlineproject.bcsguru.ui.theme.amoledSurface
import isr.offlineproject.bcsguru.ui.theme.amoledText
import isr.offlineproject.bcsguru.ui.theme.t
import isr.offlineproject.bcsguru.utils.LocalHapticsEnabled
import isr.offlineproject.bcsguru.utils.performLightTick
import isr.offlineproject.bcsguru.viewmodel.MainScreen
import isr.offlineproject.bcsguru.viewmodel.QuestionViewModel

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun HomeScreen(
    viewModel: QuestionViewModel,
    onOpenDrawer: () -> Unit,
    listState: LazyListState = rememberLazyListState()
) {
    val uiState by viewModel.uiState.collectAsState()
    val isEnglish = uiState.userSettings.language == "English"
    val hapticsEnabled = uiState.userSettings.hapticFeedback
    val haptic = LocalHapticFeedback.current
    var selectedToolCategory by rememberSaveable { mutableIntStateOf(0) }
    var isDailyDoseExpanded by rememberSaveable { mutableStateOf(false) }

    val onSearchClick = remember(viewModel) { { viewModel.navigateTo(MainScreen.SEARCH) } }
    val onAdvancedPlanClick = remember(viewModel) { { viewModel.navigateTo(MainScreen.ADVANCED_STUDY_PLAN) } }
    val onDictionaryClick = remember(viewModel) { { viewModel.navigateTo(MainScreen.DICTIONARY) } }
    val onHistoryClick = remember(viewModel) { { viewModel.navigateTo(MainScreen.HISTORY) } }
    val onDopaminClick = remember(viewModel) { { viewModel.navigateTo(MainScreen.DOPAMIN) } }
    val onTopicClick = remember(viewModel) {
        { path: List<String> ->
            viewModel.setLearningTopic(path)
            viewModel.navigateTo(MainScreen.LEARNING)
        }
    }
    val onToggleAjkerPoraCompletion = remember(viewModel) {
        { path: List<String> -> viewModel.toggleAjkerPoraCompletion(path) }
    }
    val onRefreshDose = remember(viewModel) {
        { type: isr.offlineproject.bcsguru.model.DoseType -> viewModel.refreshDoseByType(type) }
    }
    val onToggleDose = remember(viewModel) {
        { id: String -> viewModel.toggleDoseCompletion(id) }
    }
    val onHistoryDetailClick = remember(viewModel) {
        { result: isr.offlineproject.bcsguru.model.QuizResult -> viewModel.viewHistoryDetail(result) }
    }

    // Persist exact scroll position whenever leaving HomeScreen
    DisposableEffect(listState) {
        onDispose {
            viewModel.saveHomeScroll(
                listState.firstVisibleItemIndex,
                listState.firstVisibleItemScrollOffset
            )
        }
    }

    val isDarkBg = MaterialTheme.colorScheme.background.luminance() < 0.5f
    val isAmoledBg = MaterialTheme.colorScheme.background == Color.Black
    val primaryColor = MaterialTheme.colorScheme.primary
    val tertiaryColor = MaterialTheme.colorScheme.tertiary
    val gradientColors = remember(isDarkBg, isAmoledBg, primaryColor, tertiaryColor) {
        when {
            isAmoledBg -> listOf(
                Color(0xFF151922),
                Color(0xFF0A0D12),
                Color.Black
            )
            isDarkBg -> listOf(
                lerp(primaryColor, Color.Black, 0.35f),
                lerp(tertiaryColor, Color.Black, 0.55f),
                Color(0xFF0B101B)
            )
            else -> listOf(
                primaryColor,
                lerp(primaryColor, tertiaryColor, 0.45f),
                lerp(primaryColor, Color(0xFF0F172A), 0.50f)
            )
        }
    }

    Box(modifier = Modifier.fillMaxSize()) {
        CompositionLocalProvider(LocalHapticsEnabled provides hapticsEnabled) {
            Box(
                modifier = Modifier
                    .fillMaxSize()
                    .drawBehind {
                        drawRect(
                            brush = Brush.linearGradient(
                                colors = gradientColors,
                                start = Offset.Zero,
                                end = Offset(size.width, size.height * 0.65f)
                            )
                        )
                    }
            ) {
                Column(
                    modifier = Modifier
                        .fillMaxSize()
                        .statusBarsPadding()
                ) {
                    // ── Fixed Header & Search Bar over fixed gradient background ──
                    val levelInfo = uiState.studentLevel
                    HomeHeader(uiState.userProfile.name, levelInfo.first, levelInfo.second, onOpenDrawer, uiState.userProfile.avatar)
                    Spacer(Modifier.height(8.dp))
                    HomeSearchBar(
                        onClick = onSearchClick,
                        onFilterClick = { viewModel.openAdvancedSearch(openFilterSheet = true) },
                        onHistoryClick = { viewModel.navigateTo(MainScreen.SEARCH_HISTORY) },
                        onDictionaryClick = { viewModel.navigateTo(MainScreen.DICTIONARY) }
                    )
                    Spacer(Modifier.height(6.dp))
                    val quickFilters = remember {
                        listOf(
                            Triple("বিসিএস", null as String?, "বিসিএস"),
                            Triple("বাংলা", "বাংলা", null as String?),
                            Triple("ইংরেজি", "ইংরেজি", null as String?),
                            Triple("গণিত", "গণিত", null as String?),
                            Triple("বিজ্ঞান", "বিজ্ঞান", null as String?),
                            Triple("কম্পিউটার", "কম্পিউটার", null as String?),
                            Triple("প্রাইমারি", null as String?, "প্রাইমারি")
                        )
                    }
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .horizontalScroll(rememberScrollState())
                            .padding(horizontal = 16.dp),
                        horizontalArrangement = Arrangement.spacedBy(7.dp)
                    ) {
                        quickFilters.forEach { (label, subj, exam) ->
                            Surface(
                                onClick = {
                                    haptic.performLightTick(hapticsEnabled)
                                    viewModel.openAdvancedSearch(subject = subj, examSource = exam)
                                },
                                shape = CircleShape,
                                color = Color.White.copy(alpha = 0.18f),
                                border = BorderStroke(0.8.dp, Color.White.copy(alpha = 0.28f))
                            ) {
                                Text(
                                    text = t(label),
                                    color = Color.White,
                                    fontSize = 11.sp,
                                    fontWeight = FontWeight.SemiBold,
                                    modifier = Modifier.padding(horizontal = 11.dp, vertical = 5.dp)
                                )
                            }
                        }
                    }
                    Spacer(Modifier.height(10.dp))

                    // ── Fixed Stats Dashboard behind, Hovering Rounded Sheet in front ──
                    Box(
                        modifier = Modifier
                            .weight(1f)
                            .fillMaxWidth()
                    ) {
                        var statsHeightPx by remember { mutableIntStateOf(0) }
                        val density = LocalDensity.current
                        val sheetTopPadding = with(density) {
                            if (statsHeightPx > 0) statsHeightPx.toDp() + 14.dp else 176.dp
                        }

                        Box(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(horizontal = 16.dp)
                                .onSizeChanged { statsHeightPx = it.height }
                        ) {
                            HomeStatsDashboard(viewModel, uiState)
                        }

                        LazyColumn(
                            modifier = Modifier.fillMaxSize(),
                            state = listState,
                            contentPadding = PaddingValues(top = sheetTopPadding, bottom = 96.dp),
                            verticalArrangement = Arrangement.spacedBy(16.dp)
                        ) {
                            // ── Hovering Rounded Content Sheet ──
                            item(key = "home_content_sheet", contentType = "home_content_sheet") {
                                Surface(
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .padding(horizontal = 6.dp),
                                    shape = RoundedCornerShape(22.dp),
                                    color = MaterialTheme.colorScheme.background,
                                    border = BorderStroke(
                                        1.dp,
                                        MaterialTheme.colorScheme.outline.copy(alpha = 0.4f)
                                    ),
                                    shadowElevation = 12.dp
                                ) {
                            Column(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .padding(vertical = 16.dp),
                                verticalArrangement = Arrangement.spacedBy(16.dp)
                            ) {
                                // ── Continue Reading (Topic / Question Bank) ──
                                val continueSession = uiState.continueReadingSession
                                if (continueSession != null) {
                                    Column(modifier = Modifier.padding(horizontal = 16.dp)) {
                                        ContinueReadingHomeCard(
                                            session = continueSession,
                                            onResume = { viewModel.resumeContinueReading() },
                                            onDismiss = { viewModel.dismissContinueReading() }
                                        )
                                    }
                                }

                                // ── TTS Engine Prompt ──
                                val context = LocalContext.current
                                val ttsEngineMissing = remember(
                                    uiState.userSettings.ttsVoice,
                                    uiState.userSettings.ttsUseInAppEngine
                                ) {
                                    uiState.userSettings.ttsVoice != "en" &&
                                        !TtsManager.isBengaliEngineAvailable(context)
                                }
                                if (ttsEngineMissing && !uiState.userSettings.ttsEnginePromptDismissed) {
                                    Column(modifier = Modifier.padding(horizontal = 16.dp)) {
                                        TtsEngineInstallPrompt(
                                            isEnglish = isEnglish,
                                            onDownload = { openUrl(context, TtsManager.MODEL_APK_URL) },
                                            onDismiss = {
                                                viewModel.updateSettings(
                                                    uiState.userSettings.copy(ttsEnginePromptDismissed = true)
                                                )
                                            }
                                        )
                                    }
                                }

                                // ── Hub 1: আজকের প্রস্তুতি ও লক্ষ্য (Today's Focus & Progress) ──
                                if (continueSession != null || (ttsEngineMissing && !uiState.userSettings.ttsEnginePromptDismissed)) {
                                    HomeSectionDivider()
                                }

                                Column(modifier = Modifier.padding(horizontal = 16.dp)) {
                                    SectionHeader(t("আজকের প্রস্তুতি ও লক্ষ্য"), Icons.Default.CheckCircle)
                                }

                                Column(modifier = Modifier.padding(horizontal = 16.dp)) {
                                    Card(
                                        modifier = Modifier.fillMaxWidth(),
                                        shape = RoundedCornerShape(18.dp),
                                        colors = CardDefaults.cardColors(
                                            containerColor = MaterialTheme.colorScheme.surfaceContainerHigh
                                        ),
                                        border = BorderStroke(1.dp, MaterialTheme.colorScheme.primary.copy(alpha = 0.25f)),
                                        elevation = CardDefaults.cardElevation(1.dp),
                                        onClick = {
                                            haptic.performLightTick(hapticsEnabled)
                                            onAdvancedPlanClick()
                                        }
                                    ) {
                                        Row(
                                            modifier = Modifier.padding(14.dp),
                                            verticalAlignment = Alignment.CenterVertically
                                        ) {
                                            Surface(
                                                modifier = Modifier.size(42.dp),
                                                shape = RoundedCornerShape(12.dp),
                                                color = MaterialTheme.colorScheme.primaryContainer
                                            ) {
                                                Box(contentAlignment = Alignment.Center) {
                                                    Icon(
                                                        Icons.AutoMirrored.Filled.EventNote,
                                                        null,
                                                        tint = MaterialTheme.colorScheme.onPrimaryContainer,
                                                        modifier = Modifier.size(22.dp)
                                                    )
                                                }
                                            }
                                            Spacer(Modifier.width(14.dp))
                                            Column(Modifier.weight(1f)) {
                                                val topicsText = if (uiState.todaysStudyTopics.isNotEmpty()) {
                                                    uiState.todaysStudyTopics.joinToString(", ")
                                                } else {
                                                    t("দৈনিক স্টাডি প্ল্যান ও টার্গেট দেখুন")
                                                }
                                                Text(
                                                    text = t("আজকের পড়ার বিষয়"),
                                                    style = MaterialTheme.typography.titleSmall,
                                                    fontWeight = FontWeight.Bold,
                                                    color = MaterialTheme.colorScheme.onSurface
                                                )
                                                Spacer(Modifier.height(2.dp))
                                                Text(
                                                    text = topicsText,
                                                    style = MaterialTheme.typography.bodySmall,
                                                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                                                    maxLines = 1,
                                                    overflow = TextOverflow.Ellipsis
                                                )
                                            }
                                            Icon(
                                                Icons.Default.ChevronRight,
                                                null,
                                                tint = MaterialTheme.colorScheme.onSurfaceVariant,
                                                modifier = Modifier.size(20.dp)
                                            )
                                        }
                                    }
                                }

                                Column(modifier = Modifier.padding(horizontal = 16.dp)) {
                                    Row(
                                        modifier = Modifier.fillMaxWidth(),
                                        horizontalArrangement = Arrangement.spacedBy(10.dp)
                                    ) {
                                        CompactDailyDoseCard(
                                            doseCount = uiState.dailyDoses.size,
                                            modifier = Modifier.weight(1f),
                                            onClick = {
                                                isDailyDoseExpanded = !isDailyDoseExpanded
                                            }
                                        )
                                        CompactWordOfTheDayCard(
                                            modifier = Modifier.weight(1f),
                                            onClick = onDictionaryClick
                                        )
                                    }

                                    if (isDailyDoseExpanded && uiState.dailyDoses.isNotEmpty()) {
                                        Spacer(Modifier.height(10.dp))
                                        DailyDoseSection(
                                            uiState.dailyDoses,
                                            uiState.completedDoseIds,
                                            onRefresh = onRefreshDose,
                                            onToggleCompletion = onToggleDose
                                        )
                                    }
                                }

                                Column(modifier = Modifier.padding(horizontal = 16.dp)) {
                                    AjkerPoraSection(
                                        viewModel = viewModel,
                                        recommendedTopics = uiState.recommendedTopics,
                                        completedCount = uiState.recommendedTopics.count { it.isCompleted },
                                        totalCount = uiState.recommendedTopics.size,
                                        studyDayNumber = uiState.studyDayNumber,
                                        planDays = uiState.userSettings.selectedPlanDays,
                                        onTopicClick = onTopicClick,
                                        onToggleCompletion = onToggleAjkerPoraCompletion
                                    )
                                }

                                // ── Hub 2: পরীক্ষা ও অনুশীলন (Exam Selection Entry) ──
                                HomeSectionDivider()

                                val examAccent = amoledAccent(Color(0xFFF59E0B))
                                Column(modifier = Modifier.padding(horizontal = 16.dp)) {
                                    Surface(
                                        modifier = Modifier
                                            .fillMaxWidth()
                                            .clip(RoundedCornerShape(18.dp))
                                            .clickable {
                                                haptic.performLightTick(hapticsEnabled)
                                                viewModel.navigateTo(MainScreen.EXAM_SELECTION)
                                            },
                                        color = MaterialTheme.colorScheme.surfaceContainerHigh,
                                        border = BorderStroke(1.dp, examAccent.copy(alpha = 0.28f)),
                                        shape = RoundedCornerShape(18.dp)
                                    ) {
                                        Row(
                                            modifier = Modifier.padding(horizontal = 16.dp, vertical = 14.dp),
                                            verticalAlignment = Alignment.CenterVertically
                                        ) {
                                            Box(
                                                modifier = Modifier
                                                    .size(44.dp)
                                                    .background(examAccent.copy(alpha = 0.14f), RoundedCornerShape(12.dp)),
                                                contentAlignment = Alignment.Center
                                            ) {
                                                Icon(
                                                    Icons.Default.EmojiEvents,
                                                    contentDescription = null,
                                                    tint = examAccent,
                                                    modifier = Modifier.size(22.dp)
                                                )
                                            }
                                            Spacer(Modifier.width(12.dp))
                                            Column(modifier = Modifier.weight(1f)) {
                                                Text(
                                                    text = t("পরীক্ষা ও অনুশীলন"),
                                                    fontWeight = FontWeight.Bold,
                                                    fontSize = 15.sp,
                                                    color = MaterialTheme.colorScheme.onSurface
                                                )
                                                Text(
                                                    text = t("মডেল টেস্ট, কুইক স্প্রিন্ট, মাল্টিপ্লেয়ার ও কাস্টম পরীক্ষা"),
                                                    fontSize = 11.sp,
                                                    color = MaterialTheme.colorScheme.onSurfaceVariant
                                                )
                                            }
                                            Icon(
                                                Icons.Default.ChevronRight,
                                                contentDescription = null,
                                                tint = examAccent,
                                                modifier = Modifier.size(20.dp)
                                            )
                                        }
                                    }
                                }

                                // ── Hub 3: প্রশ্ন ব্যাংক ও লাইব্রেরি (Question Bank, Pro Books & PDF Library) ──
                                HomeSectionDivider()

                                Column(modifier = Modifier.padding(horizontal = 16.dp)) {
                                    QuestionBankHomeSection(viewModel)
                                }

                                HomeSectionDivider()

                                Column(modifier = Modifier.padding(horizontal = 16.dp)) {
                                    ProBookHomeSection(viewModel, uiState.proBookLibrary)
                                }

                                HomeSectionDivider()

                                Column(modifier = Modifier.padding(horizontal = 16.dp)) {
                                    PdfLibraryHomeSection(viewModel, uiState.globalPdfLibrary, uiState.userPdfLibrary)
                                }

                                // ── Hub 4: নোটস ও জ্ঞানভাণ্ডার (Notes & Knowledge Hub Entry) ──
                                HomeSectionDivider()

                                val notesAccent = amoledAccent(Color(0xFF6366F1))
                                Column(modifier = Modifier.padding(horizontal = 16.dp)) {
                                    Surface(
                                        modifier = Modifier
                                            .fillMaxWidth()
                                            .clip(RoundedCornerShape(18.dp))
                                            .clickable {
                                                haptic.performLightTick(hapticsEnabled)
                                                viewModel.navigateTo(MainScreen.NOTES)
                                            },
                                        color = MaterialTheme.colorScheme.surfaceContainerHigh,
                                        border = BorderStroke(1.dp, notesAccent.copy(alpha = 0.25f)),
                                        shape = RoundedCornerShape(18.dp)
                                    ) {
                                        Row(
                                            modifier = Modifier.padding(horizontal = 16.dp, vertical = 14.dp),
                                            verticalAlignment = Alignment.CenterVertically
                                        ) {
                                            Box(
                                                modifier = Modifier
                                                    .size(44.dp)
                                                    .background(notesAccent.copy(alpha = 0.14f), RoundedCornerShape(12.dp)),
                                                contentAlignment = Alignment.Center
                                            ) {
                                                Icon(
                                                    Icons.Default.AutoStories,
                                                    contentDescription = null,
                                                    tint = notesAccent,
                                                    modifier = Modifier.size(22.dp)
                                                )
                                            }
                                            Spacer(Modifier.width(12.dp))
                                            Column(modifier = Modifier.weight(1f)) {
                                                Text(
                                                    text = t("নোটস ও জ্ঞানভাণ্ডার"),
                                                    fontWeight = FontWeight.Bold,
                                                    fontSize = 15.sp,
                                                    color = MaterialTheme.colorScheme.onSurface
                                                )
                                                Text(
                                                    text = t("বিষয়ভিত্তিক জ্ঞানভাণ্ডার, ব্যাকরণ, সাহিত্য, ইতিহাস ও গণিত শর্টকাট"),
                                                    fontSize = 11.sp,
                                                    color = MaterialTheme.colorScheme.onSurfaceVariant
                                                )
                                            }
                                            Icon(
                                                Icons.Default.ChevronRight,
                                                contentDescription = null,
                                                tint = notesAccent,
                                                modifier = Modifier.size(20.dp)
                                            )
                                        }
                                    }
                                }

                                // ── Hub 5: প্রয়োজনীয় টুলস ও ফিচার (Essential Tools & Utilities) ──
                                HomeSectionDivider()

                                EssentialToolsSection(
                                    viewModel = viewModel,
                                    selectedToolCategory = selectedToolCategory,
                                    onSelectToolCategory = { selectedToolCategory = it },
                                    isEnglish = isEnglish,
                                    problematicCount = uiState.problematicQuestionIds.size,
                                    searchHistoryCount = uiState.searchHistoryQuestions.size
                                )
                            }
                        }
                    }
                        }
                    }
                }
            }

            // Tour overlay on top of all content
            if (uiState.showTour) {
                AppTourOverlay(
                    onDismiss = { viewModel.dismissTour() },
                    onEditProfile = { viewModel.dismissTourAndGoToProfile() }
                )
            }
        }
    }
}

@Composable
fun HomeHeader(
    name: String,
    levelName: String,
    xp: Int,
    onOpenDrawer: () -> Unit,
    avatar: String? = null
) {
    val hour = remember { java.util.Calendar.getInstance().get(java.util.Calendar.HOUR_OF_DAY) }
    val greeting = when (hour) {
        in 5..11 -> t("শুভ সকাল")
        in 12..16 -> t("শুভ অপরাহ্ণ")
        in 17..20 -> t("শুভ সন্ধ্যা")
        else -> t("শুভ রাত্রি")
    }
    val isUriAvatar = avatar?.startsWith("content://") == true || avatar?.startsWith("file://") == true
    val showEmoji = avatar != null && avatar.isNotEmpty() && !isUriAvatar
    val displayAvatar = if (showEmoji) avatar else (name.firstOrNull()?.uppercase() ?: "ব")

    Row(
        modifier = Modifier
            .fillMaxWidth()
            .padding(horizontal = 16.dp, vertical = 10.dp),
        horizontalArrangement = Arrangement.SpaceBetween,
        verticalAlignment = Alignment.CenterVertically
    ) {
        Row(
            verticalAlignment = Alignment.CenterVertically,
            modifier = Modifier.weight(1f)
        ) {
            Surface(
                modifier = Modifier.size(46.dp),
                shape = RoundedCornerShape(14.dp),
                color = Color.White.copy(alpha = 0.20f),
                border = BorderStroke(1.dp, Color.White.copy(alpha = 0.30f))
            ) {
                Box(contentAlignment = Alignment.Center) {
                    if (isUriAvatar) {
                        OfflineImage(
                            imagePath = avatar!!,
                            contentDescription = "Profile picture",
                            modifier = Modifier.fillMaxSize().clip(RoundedCornerShape(14.dp)),
                            contentScale = ContentScale.Crop
                        )
                    } else if (showEmoji) {
                        Text(displayAvatar, fontSize = 22.sp)
                    } else {
                        Text(
                            displayAvatar,
                            fontWeight = FontWeight.Black,
                            fontSize = 20.sp,
                            color = Color.White
                        )
                    }
                }
            }
            Spacer(Modifier.width(12.dp))
            Column {
                Text(
                    text = greeting,
                    style = MaterialTheme.typography.labelSmall,
                    color = Color.White.copy(alpha = 0.85f),
                    fontWeight = FontWeight.Medium
                )
                Text(
                    text = name,
                    style = MaterialTheme.typography.titleMedium,
                    fontWeight = FontWeight.Bold,
                    color = Color.White
                )
                Spacer(Modifier.height(2.dp))
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Surface(
                        color = Color.White.copy(alpha = 0.20f),
                        shape = RoundedCornerShape(6.dp)
                    ) {
                        Row(
                            modifier = Modifier.padding(horizontal = 6.dp, vertical = 2.dp),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Icon(
                                Icons.Default.MilitaryTech,
                                null,
                                tint = Color(0xFFFBBF24),
                                modifier = Modifier.size(12.dp)
                            )
                            Spacer(Modifier.width(3.dp))
                            Text(
                                levelName,
                                style = MaterialTheme.typography.labelSmall,
                                fontWeight = FontWeight.Bold,
                                color = Color.White
                            )
                        }
                    }
                    Spacer(Modifier.width(8.dp))
                    Text(
                        "$xp XP",
                        style = MaterialTheme.typography.labelSmall,
                        fontWeight = FontWeight.Bold,
                        color = Color.White.copy(alpha = 0.90f)
                    )
                }
            }
        }

        FilledTonalIconButton(
            onClick = onOpenDrawer,
            modifier = Modifier.size(42.dp),
            shape = RoundedCornerShape(12.dp),
            colors = IconButtonDefaults.filledTonalIconButtonColors(
                containerColor = Color.White.copy(alpha = 0.20f),
                contentColor = Color.White
            )
        ) {
            Icon(Icons.Default.Menu, "Menu", modifier = Modifier.size(20.dp))
        }
    }
}

@Composable
fun HomeSearchBar(
    onClick: () -> Unit,
    onFilterClick: (() -> Unit)? = null,
    onHistoryClick: (() -> Unit)? = null,
    onDictionaryClick: (() -> Unit)? = null
) {
    val haptic = LocalHapticFeedback.current
    val hapticsEnabled = LocalHapticsEnabled.current
    Surface(
        modifier = Modifier
            .fillMaxWidth()
            .padding(horizontal = 16.dp, vertical = 4.dp)
            .height(52.dp)
            .clip(CircleShape)
            .clickable(onClick = {
                haptic.performLightTick(hapticsEnabled)
                onClick()
            }),
        shape = CircleShape,
        color = Color.White,
        border = BorderStroke(0.8.dp, Color(0xFFE0E0E0)),
        shadowElevation = 4.dp,
        tonalElevation = 0.dp
    ) {
        Row(
            modifier = Modifier
                .fillMaxSize()
                .padding(start = 16.dp, end = 10.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            Box(
                modifier = Modifier.size(26.dp),
                contentAlignment = Alignment.Center
            ) {
                androidx.compose.foundation.Canvas(modifier = Modifier.fillMaxSize()) {
                    val stroke = 2.6.dp.toPx()
                    val pad = stroke / 2f
                    val arcSize = androidx.compose.ui.geometry.Size(size.width - stroke, size.height - stroke)
                    val tl = Offset(pad, pad)
                    drawArc(Color(0xFF4285F4), -45f, 90f, false, tl, arcSize, style = Stroke(stroke, cap = StrokeCap.Round))
                    drawArc(Color(0xFF34A853), 45f, 90f, false, tl, arcSize, style = Stroke(stroke, cap = StrokeCap.Round))
                    drawArc(Color(0xFFFBBC05), 135f, 90f, false, tl, arcSize, style = Stroke(stroke, cap = StrokeCap.Round))
                    drawArc(Color(0xFFEA4335), 225f, 90f, false, tl, arcSize, style = Stroke(stroke, cap = StrokeCap.Round))
                }
                Icon(
                    Icons.Default.Search,
                    contentDescription = null,
                    tint = Color(0xFF3C4043),
                    modifier = Modifier.size(15.dp)
                )
            }
            Spacer(Modifier.width(12.dp))
            Text(
                text = t("প্রশ্ন, নোটস বা অভিধান খুঁজুন..."),
                color = Color(0xFF5F6368),
                fontSize = 14.5.sp,
                fontWeight = FontWeight.Normal,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
                modifier = Modifier.weight(1f)
            )
            if (onFilterClick != null) {
                IconButton(
                    onClick = {
                        haptic.performLightTick(hapticsEnabled)
                        onFilterClick()
                    },
                    modifier = Modifier.size(34.dp)
                ) {
                    Icon(
                        Icons.Default.Tune,
                        contentDescription = t("অ্যাডভান্সড ফিল্টার"),
                        tint = Color(0xFF5F6368),
                        modifier = Modifier.size(19.dp)
                    )
                }
            }
            if (onHistoryClick != null) {
                IconButton(
                    onClick = {
                        haptic.performLightTick(hapticsEnabled)
                        onHistoryClick()
                    },
                    modifier = Modifier.size(36.dp)
                ) {
                    Icon(
                        Icons.Default.History,
                        contentDescription = t("অনুসন্ধানের ইতিহাস"),
                        tint = Color(0xFF5F6368),
                        modifier = Modifier.size(20.dp)
                    )
                }
            }
            if (onDictionaryClick != null) {
                IconButton(
                    onClick = {
                        haptic.performLightTick(hapticsEnabled)
                        onDictionaryClick()
                    },
                    modifier = Modifier.size(36.dp)
                ) {
                    Icon(
                        Icons.AutoMirrored.Filled.MenuBook,
                        contentDescription = t("অভিধান"),
                        tint = MaterialTheme.colorScheme.primary,
                        modifier = Modifier.size(20.dp)
                    )
                }
            }
        }
    }
}

@Composable
fun HomeStatsDashboard(
    viewModel: QuestionViewModel,
    uiState: isr.offlineproject.bcsguru.viewmodel.UIState = viewModel.uiState.value
) {
    val haptic = LocalHapticFeedback.current
    val hapticsEnabled = LocalHapticsEnabled.current
    val isEnglish = uiState.userSettings.language == "English"
    val accuracy = uiState.cachedAccuracy
    val streak = uiState.cachedStreak
    val todayPracticed = uiState.cachedTodayPracticedCount
    val dailyGoal = uiState.userSettings.dailyGoal

    val syllabusPaths = uiState.completedSyllabusPaths.size
    val plan = uiState.studyPlan
    val todayQ = uiState.todayQuestionProgress

    val (syllabusPct, goalTarget, goalSolved) = remember(
        syllabusPaths,
        plan?.totalTopics,
        plan?.completedTopics,
        uiState.syllabusTopicTotal,
        todayQ.target,
        todayQ.solved,
        dailyGoal,
        todayPracticed
    ) {
        val planHasTopics = plan != null && plan.totalTopics > 0
        val totalTopics = if (planHasTopics) plan.totalTopics else uiState.syllabusTopicTotal
        val completedTopics = if (planHasTopics) plan.completedTopics else syllabusPaths
        val pct = if (totalTopics > 0) (completedTopics * 100 / totalTopics).coerceAtMost(100) else 0
        val target = if (plan != null && todayQ.target > 0) todayQ.target else dailyGoal
        val solved = if (plan != null && todayQ.target > 0) todayQ.solved else todayPracticed
        Triple(pct, target, solved)
    }

    val cardBg = MaterialTheme.colorScheme.primaryContainer
    val cardText = MaterialTheme.colorScheme.onPrimaryContainer
    val isDarkCard = cardBg.luminance() < 0.45f
    val cardBgSecondary = MaterialTheme.colorScheme.secondaryContainer
    val pillBg = if (isDarkCard) Color.White.copy(alpha = 0.09f) else Color.White.copy(alpha = 0.75f)
    val pillLabelColor = if (isDarkCard) cardText.copy(alpha = 0.78f) else Color(0xFF475569)
    val pillValueColor = if (isDarkCard) cardText else MaterialTheme.colorScheme.primary
    val pillTrackColor = cardText.copy(alpha = 0.15f)

    Card(
        modifier = Modifier
            .fillMaxWidth()
            .clickable {
                haptic.performLightTick(hapticsEnabled)
                viewModel.navigateTo(MainScreen.PREPARATION_TRACKER)
            },
        shape = RoundedCornerShape(22.dp),
        colors = CardDefaults.cardColors(
            containerColor = cardBg,
            contentColor = cardText
        ),
        border = BorderStroke(1.dp, MaterialTheme.colorScheme.primary.copy(alpha = 0.25f)),
        elevation = CardDefaults.cardElevation(defaultElevation = 2.dp)
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .background(
                    Brush.linearGradient(
                        listOf(
                            cardBg,
                            cardBgSecondary.copy(alpha = 0.85f)
                        )
                    )
                )
                .padding(16.dp)
        ) {
            // Header Row: Level + Streak Chip
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Column {
                    Text(
                        text = t("প্রিপারেশন লেভেল").uppercase(),
                        style = MaterialTheme.typography.labelSmall,
                        fontWeight = FontWeight.Bold,
                        color = cardText.copy(alpha = 0.8f),
                        letterSpacing = 0.8.sp
                    )
                    Spacer(Modifier.height(2.dp))
                    Text(
                        text = uiState.studentLevel.first,
                        style = MaterialTheme.typography.titleMedium,
                        fontWeight = FontWeight.ExtraBold,
                        color = cardText
                    )
                }

                Surface(
                    color = pillBg,
                    contentColor = cardText,
                    shape = RoundedCornerShape(12.dp),
                    border = BorderStroke(1.dp, cardText.copy(alpha = 0.12f))
                ) {
                    Row(
                        modifier = Modifier.padding(horizontal = 10.dp, vertical = 6.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Text(
                            text = "🔥 ${if (isEnglish) "$streak Day Streak" else "$streak দিন স্ট্রিক"}",
                            style = MaterialTheme.typography.labelMedium,
                            fontWeight = FontWeight.Bold,
                            color = cardText
                        )
                    }
                }
            }

            HorizontalDivider(
                modifier = Modifier.padding(vertical = 12.dp),
                color = cardText.copy(alpha = 0.14f)
            )

            // 3 Clean Stat Blocks
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                // Block 1: সঠিকতার হার
                StatPillBlock(
                    label = t("সঠিকতার হার"),
                    value = "$accuracy%",
                    progress = (accuracy / 100f).coerceIn(0f, 1f),
                    indicatorColor = pillValueColor,
                    pillBg = pillBg,
                    labelColor = pillLabelColor,
                    valueColor = pillValueColor,
                    trackColor = pillTrackColor,
                    borderColor = cardText.copy(alpha = 0.12f),
                    modifier = Modifier.weight(1f)
                )

                // Block 2: আজকের লক্ষ্য
                val goalProgress = if (goalTarget > 0) (goalSolved.toFloat() / goalTarget).coerceIn(0f, 1f) else 0f
                StatPillBlock(
                    label = t("আজকের লক্ষ্য"),
                    value = "$goalSolved/$goalTarget",
                    progress = goalProgress,
                    indicatorColor = MaterialTheme.colorScheme.secondary,
                    pillBg = pillBg,
                    labelColor = pillLabelColor,
                    valueColor = pillValueColor,
                    trackColor = pillTrackColor,
                    borderColor = cardText.copy(alpha = 0.12f),
                    modifier = Modifier.weight(1f)
                )

                // Block 3: সিলেবাস কভার
                StatPillBlock(
                    label = t("সিলেবাস কভার"),
                    value = "$syllabusPct%",
                    progress = (syllabusPct / 100f).coerceIn(0f, 1f),
                    indicatorColor = MaterialTheme.colorScheme.tertiary,
                    pillBg = pillBg,
                    labelColor = pillLabelColor,
                    valueColor = pillValueColor,
                    trackColor = pillTrackColor,
                    borderColor = cardText.copy(alpha = 0.12f),
                    modifier = Modifier.weight(1f)
                )
            }
        }
    }
}

@Composable
private fun StatPillBlock(
    label: String,
    value: String,
    progress: Float,
    indicatorColor: Color,
    pillBg: Color = MaterialTheme.colorScheme.surfaceContainerLow,
    labelColor: Color = MaterialTheme.colorScheme.onSurfaceVariant,
    valueColor: Color = indicatorColor,
    trackColor: Color = MaterialTheme.colorScheme.surfaceVariant,
    borderColor: Color = MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.25f),
    modifier: Modifier = Modifier
) {
    Surface(
        modifier = modifier,
        shape = RoundedCornerShape(14.dp),
        color = pillBg,
        border = BorderStroke(1.dp, borderColor)
    ) {
        Column(
            modifier = Modifier.padding(10.dp),
            horizontalAlignment = Alignment.CenterHorizontally
        ) {
            Text(
                text = label,
                style = MaterialTheme.typography.labelSmall,
                color = labelColor,
                fontWeight = FontWeight.Medium,
                maxLines = 1
            )
            Spacer(Modifier.height(4.dp))
            Text(
                text = value,
                style = MaterialTheme.typography.titleMedium,
                fontWeight = FontWeight.ExtraBold,
                color = valueColor
            )
            Spacer(Modifier.height(8.dp))
            LinearProgressIndicator(
                progress = { progress },
                modifier = Modifier
                    .fillMaxWidth()
                    .height(4.dp)
                    .clip(RoundedCornerShape(2.dp)),
                color = indicatorColor,
                trackColor = trackColor
            )
        }
    }
}
