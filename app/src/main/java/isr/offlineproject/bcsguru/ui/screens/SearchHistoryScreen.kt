package isr.offlineproject.bcsguru.ui.screens

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.core.tween
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.*
import androidx.compose.material.icons.filled.*
import androidx.compose.material.icons.outlined.Report
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.hapticfeedback.HapticFeedbackType
import androidx.compose.ui.input.nestedscroll.NestedScrollConnection
import androidx.compose.ui.input.nestedscroll.NestedScrollSource
import androidx.compose.ui.input.nestedscroll.nestedScroll
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.LocalHapticFeedback
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.unit.Velocity
import kotlinx.coroutines.launch
import kotlinx.coroutines.delay
import isr.offlineproject.bcsguru.model.Question
import isr.offlineproject.bcsguru.viewmodel.MainScreen
import isr.offlineproject.bcsguru.ui.theme.t
import isr.offlineproject.bcsguru.viewmodel.QuestionViewModel
import isr.offlineproject.bcsguru.ui.theme.amoledAccent
import isr.offlineproject.bcsguru.ui.theme.amoledSurface
import isr.offlineproject.bcsguru.ui.theme.amoledText

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun SearchHistoryScreen(viewModel: QuestionViewModel) {
    val uiState by viewModel.uiState.collectAsState()
    val isEnglish = uiState.userSettings.language == "English"
    var searchQuery by remember { mutableStateOf<String?>(null) }
    var searchingQuestion by remember { mutableStateOf<Question?>(null) }
    var showArchiveOptions by remember { mutableStateOf(false) }

    val historyQuestions = uiState.searchHistoryQuestions
    val problematicIds = uiState.problematicQuestionIds
    val archivedSearchCount = uiState.archivedSearchCount
    val archivedProblematicCount = uiState.archivedProblematicCount

    val haptic = LocalHapticFeedback.current
    var isRefreshing by remember { mutableStateOf(false) }
    val refreshScope = rememberCoroutineScope()

    Scaffold(
        topBar = {
            TopAppBar(
                title = {
                    Column {
                        Text(t("সার্চ ইতিহাস"), fontWeight = FontWeight.Bold, fontSize = 18.sp)
                        if (historyQuestions.isNotEmpty()) {
                            Text(
                                if (isEnglish) "${historyQuestions.size} questions" else "${historyQuestions.size}টি প্রশ্ন",
                                fontSize = 12.sp,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        }
                    }
                },
                navigationIcon = {
                    IconButton(onClick = { viewModel.navigateTo(MainScreen.HOME) }) {
                        Icon(Icons.AutoMirrored.Filled.ArrowBack, contentDescription = "Back")
                    }
                },
                actions = {
                    // Refresh button
                    IconButton(
                        onClick = {
                            if (isRefreshing) return@IconButton
                            haptic.performHapticFeedback(HapticFeedbackType.LongPress)
                            isRefreshing = true
                            refreshScope.launch {
                                val refresh = launch { viewModel.refreshSearchHistory() }
                                delay(400)
                                refresh.join()
                                isRefreshing = false
                            }
                        }
                    ) {
                        Icon(Icons.Default.Refresh, t("রিফ্রেশ"))
                    }

                    if (historyQuestions.isNotEmpty() || archivedSearchCount > 0 || archivedProblematicCount > 0) {
                        var showClearMenu by remember { mutableStateOf(false) }
                        IconButton(onClick = { showClearMenu = true }) {
                            Icon(Icons.Default.DeleteSweep, t("সাফ করুন"))
                        }
                        DropdownMenu(
                            expanded = showClearMenu,
                            onDismissRequest = { showClearMenu = false }
                        ) {
                            DropdownMenuItem(
                                text = { Text(t("ইতিহাস সাফ করুন")) },
                                leadingIcon = { Icon(Icons.Default.History, null) },
                                onClick = {
                                    showClearMenu = false
                                    viewModel.clearAllSearchHistory()
                                }
                            )
                            if (archivedSearchCount > 0) {
                                DropdownMenuItem(
                                    text = { Text(t("আর্কাইভ সাফ করুন")) },
                                    leadingIcon = { Icon(Icons.Default.Archive, null) },
                                    onClick = {
                                        showClearMenu = false
                                        viewModel.clearArchivedSearchHistory()
                                    }
                                )
                            }
                            if (archivedProblematicCount > 0) {
                                DropdownMenuItem(
                                    text = { Text(t("সমস্যা আর্কাইভ সাফ")) },
                                    leadingIcon = { Icon(Icons.Default.Report, null) },
                                    onClick = {
                                        showClearMenu = false
                                        viewModel.clearArchivedProblematic()
                                    }
                                )
                            }
                        }
                    }
                },
                colors = TopAppBarDefaults.topAppBarColors(
                    containerColor = MaterialTheme.colorScheme.surface
                )
            )
        },
        containerColor = amoledSurface(Color(0xFFF8FAFC))
    ) { paddingValues ->
        val listState = rememberLazyListState()
        var pullDistance by remember { mutableFloatStateOf(0f) }
        val density = LocalDensity.current
        val pullThresholdPx = with(density) { 150.dp.toPx() }

        // NestedScrollConnection to detect pull-down overscroll at the top
        val pullConnection = remember {
            object : NestedScrollConnection {
                override fun onPreScroll(available: Offset, source: NestedScrollSource): Offset {
                    // Retract the pull indicator when scrolling back up
                    if (pullDistance > 0f && available.y < 0f) {
                        val consumed = available.y.coerceAtLeast(-pullDistance)
                        pullDistance += consumed
                        return Offset(0f, consumed)
                    }
                    return Offset.Zero
                }

                override fun onPostScroll(consumed: Offset, available: Offset, source: NestedScrollSource): Offset {
                    if (source == NestedScrollSource.UserInput &&
                        listState.firstVisibleItemIndex == 0 &&
                        listState.firstVisibleItemScrollOffset == 0 &&
                        available.y > 0f) {
                        pullDistance += available.y
                        if (pullDistance >= pullThresholdPx && !isRefreshing) {
                            isRefreshing = true
                            pullDistance = 0f
                            haptic.performHapticFeedback(HapticFeedbackType.LongPress)
                            refreshScope.launch {
                                val refresh = launch { viewModel.refreshSearchHistory() }
                                delay(400)
                                refresh.join()
                                isRefreshing = false
                            }
                        }
                    }
                    return Offset.Zero
                }

                override suspend fun onPostFling(consumed: Velocity, available: Velocity): Velocity {
                    if (pullDistance > 0f && !isRefreshing) pullDistance = 0f
                    return Velocity.Zero
                }
            }
        }

        Box(
            modifier = Modifier
                .padding(paddingValues)
                .nestedScroll(pullConnection)
                .fillMaxSize()
        ) {
            Column(modifier = Modifier.fillMaxSize()) {
            // ── Refresh indicator ──
            AnimatedVisibility(visible = isRefreshing || pullDistance > 0f) {
                LinearProgressIndicator(
                    modifier = Modifier.fillMaxWidth(),
                    color = amoledAccent(Color(0xFF6366F1)),
                    trackColor = Color.Transparent
                )
            }

            // ── Archive Banner ──
            if (archivedSearchCount > 0 || archivedProblematicCount > 0) {
                Card(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 16.dp, vertical = 8.dp),
                    shape = RoundedCornerShape(12.dp),
                    colors = CardDefaults.cardColors(
                        containerColor = amoledSurface(Color(0xFFFFF8E1))
                    )
                ) {
                    Column(modifier = Modifier.padding(12.dp)) {
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            Icon(
                                Icons.Default.Archive,
                                null,
                                tint = amoledText(Color(0xFFB45309)),
                                modifier = Modifier.size(20.dp)
                            )
                            Spacer(Modifier.width(8.dp))
                            Text(
                                t("আর্কাইভে আছে"),
                                fontWeight = FontWeight.SemiBold,
                                fontSize = 13.sp,
                                color = amoledText(Color(0xFF92400E)),
                        )
                        }
                        Spacer(Modifier.height(8.dp))
                        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                            if (archivedSearchCount > 0) {
                                AssistChip(
                                    onClick = { viewModel.restoreArchivedSearchHistory() },
                                    label = { Text(if (isEnglish) "Search (${archivedSearchCount})" else "সার্চ (${archivedSearchCount})", fontSize = 12.sp) },
                                    leadingIcon = {
                                        Icon(Icons.Default.History, null, Modifier.size(16.dp))
                                    },
                                    colors = AssistChipDefaults.assistChipColors(
                                        containerColor = amoledSurface(Color(0xFFFDE68A))
                                    )
                                )
                            }
                            if (archivedProblematicCount > 0) {
                                AssistChip(
                                    onClick = { viewModel.restoreArchivedProblematic() },
                                    label = { Text(if (isEnglish) "Problem (${archivedProblematicCount})" else "সমস্যা (${archivedProblematicCount})", fontSize = 12.sp) },
                                    leadingIcon = {
                                        Icon(Icons.Default.Report, null, Modifier.size(16.dp))
                                    },
                                    colors = AssistChipDefaults.assistChipColors(
                                        containerColor = amoledSurface(Color(0xFFFECACA))
                                    )
                                )
                            }
                        }
                    }
                }
            }

            // ── Content ──
            if (historyQuestions.isEmpty()) {
                // Empty State
                Box(
                    modifier = Modifier.fillMaxSize(),
                    contentAlignment = Alignment.Center
                ) {
                    Column(horizontalAlignment = Alignment.CenterHorizontally) {
                        Icon(
                            Icons.Default.History,
                            null,
                            modifier = Modifier.size(72.dp),
                            tint = Color.LightGray
                        )
                        Spacer(Modifier.height(16.dp))
                        Text(
                            t("এখনো কোনো সার্চ করা হয়নি"),
                            color = Color.Gray,
                            fontWeight = FontWeight.Medium,
                            fontSize = 16.sp
                        )
                        Spacer(Modifier.height(8.dp))
                        Text(
                            t("প্রশ্ন খুঁজতে হোমপেজে সার্চ বার ব্যবহার করুন"),
                            color = Color.LightGray,
                            fontSize = 13.sp
                        )
                        Spacer(Modifier.height(24.dp))
                        OutlinedButton(
                            onClick = { viewModel.navigateTo(MainScreen.SEARCH) },
                            shape = RoundedCornerShape(12.dp)
                        ) {
                            Icon(Icons.Default.Search, null, modifier = Modifier.size(18.dp))
                            Spacer(Modifier.width(8.dp))
                            Text(t("প্রশ্ন খুঁজুন"))
                        }
                    }
                }
            } else {
                LazyColumn(
                    state = listState,
                    modifier = Modifier.fillMaxSize(),
                    contentPadding = PaddingValues(horizontal = 16.dp, vertical = 8.dp),
                    verticalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    items(historyQuestions, key = { it.id }) { question ->
                        SearchHistoryQuestionCard(
                            question = question,
                            isProblematic = problematicIds.contains(question.id),
                            onTap = { viewModel.navigateToQuestionDetail(question) },
                            onToggleProblematic = { viewModel.toggleProblematic(question) },
                            onSearchWeb = { 
                                searchQuery = question.question
                                searchingQuestion = question
                            }
                        )
                    }

                    // Bottom spacer
                    item { Spacer(Modifier.height(16.dp)) }
                }
            }
        }
    }

    // ── Search Web Sheet ──
    searchQuery?.let { query ->
        val sq = searchingQuestion
        SearchWebSheet(
            query = query,
            browserQuery = sq?.let { it.searchTextWithOptions() },
            onDismiss = { searchQuery = null; searchingQuestion = null },
            questionId = sq?.id,
            isProblematic = sq?.let { problematicIds.contains(it.id) } == true,
            isInSearchHistory = sq?.let { historyQuestions.any { hq -> hq.id == it.id } } == true,
            onToggleProblematic = sq?.let { { viewModel.toggleProblematic(it) } },
            onAddToSearchHistory = sq?.let { { viewModel.addToSearchHistory(it) } }
        )
    }
    }  // closes Scaffold content lambda
}  // closes SearchHistoryScreen

@Composable
private fun SearchHistoryQuestionCard(
    question: Question,
    isProblematic: Boolean,
    onTap: () -> Unit,
    onToggleProblematic: () -> Unit,
    onSearchWeb: () -> Unit
) {
    val problematicColor by animateColorAsState(
        targetValue = if (isProblematic) amoledAccent(Color(0xFFEF4444)) else Color(0xFF9CA3AF),
        animationSpec = tween(300),
        label = "problematicColor"
    )

    Card(
        modifier = Modifier.fillMaxWidth(),
        shape = RoundedCornerShape(14.dp),
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
        elevation = CardDefaults.cardElevation(defaultElevation = 1.dp)
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .clickable(onClick = onTap)
                .padding(14.dp)
        ) {
            // ── Badges Row ──
            Row(
                horizontalArrangement = Arrangement.spacedBy(6.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                // Subject Badge
                Surface(
                    color = if (MaterialTheme.colorScheme.background == Color.White)
                        amoledSurface(Color(0xFFEFF6FF)) else amoledAccent(Color(0xFF1E3A8A)),
                    shape = RoundedCornerShape(4.dp)
                ) {
                    Text(
                        text = question.subject,
                        modifier = Modifier.padding(horizontal = 8.dp, vertical = 2.dp),
                        fontSize = 11.sp,
                        fontWeight = FontWeight.Bold,
                        color = if (MaterialTheme.colorScheme.background == Color.White)
                            amoledText(Color(0xFF3B82F6)) else amoledAccent(Color(0xFF93C5FD))
                    )
                }

                // Topic / Exam Badge
                val meta = question.topic ?: question.examName
                if (meta != null) {
                    Surface(
                        color = if (MaterialTheme.colorScheme.background == Color.White)
                            amoledSurface(Color(0xFFF3F4F6)) else Color(0xFF374151),
                        shape = RoundedCornerShape(4.dp)
                    ) {
                        Text(
                            text = meta,
                            modifier = Modifier.padding(horizontal = 8.dp, vertical = 2.dp),
                            fontSize = 11.sp,
                            fontWeight = FontWeight.Medium,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                }
            }

            Spacer(Modifier.height(10.dp))

            // ── Question Text ──
            Text(
                text = question.question,
                style = MaterialTheme.typography.bodyLarge.copy(
                    fontWeight = FontWeight.Medium,
                    lineHeight = 22.sp
                ),
                maxLines = 3,
                overflow = TextOverflow.Ellipsis,
                color = MaterialTheme.colorScheme.onSurface
            )

            Spacer(Modifier.height(10.dp))

            // ── Action Buttons Row ──
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.End,
                verticalAlignment = Alignment.CenterVertically
            ) {
                // Search on Web
                IconButton(
                    onClick = onSearchWeb,
                    modifier = Modifier.size(36.dp)
                ) {
                    Icon(
                        Icons.Default.Search,
                        t("ওয়েবে খুঁজুন"),
                        tint = amoledAccent(Color(0xFF6366F1)),
                        modifier = Modifier.size(20.dp)
                    )
                }

                Spacer(Modifier.width(4.dp))

                // Mark as Problematic
                IconButton(
                    onClick = onToggleProblematic,
                    modifier = Modifier.size(36.dp)
                ) {
                    Icon(
                        if (isProblematic) Icons.Filled.Report else Icons.Outlined.Report,
                        t("সমস্যাযুক্ত"),
                        tint = problematicColor,
                        modifier = Modifier.size(20.dp)
                    )
                }
            }
        }
    }
}
