package isr.offlineproject.bcsguru.ui.screens

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.core.tween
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
fun ProblematicQuestionsScreen(viewModel: QuestionViewModel) {
    val uiState by viewModel.uiState.collectAsState()
    val isEnglish = uiState.userSettings.language == "English"
    var searchQuery by remember { mutableStateOf<String?>(null) }
    var searchingQuestion by remember { mutableStateOf<Question?>(null) }

    val problematicIds = uiState.problematicQuestionIds
    val archivedProblematicCount = uiState.archivedProblematicCount

    // Hydrate the problematic IDs into full Question objects
    val problematicQuestions = remember(problematicIds, uiState.questions) {
        if (problematicIds.isEmpty()) emptyList()
        else viewModel.getQuestionsByIds(problematicIds.toList())
    }

    val haptic = LocalHapticFeedback.current
    var isRefreshing by remember { mutableStateOf(false) }
    val refreshScope = rememberCoroutineScope()

    Scaffold(
        topBar = {
            TopAppBar(
                title = {
                    Column {
                        Text(t("সমস্যাযুক্ত প্রশ্ন"), fontWeight = FontWeight.Bold, fontSize = 18.sp)
                        if (problematicQuestions.isNotEmpty()) {
                            Text(
                                if (isEnglish) "${problematicQuestions.size} questions" else "${problematicQuestions.size}টি প্রশ্ন",
                                fontSize = 12.sp,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        }
                    }
                },
                navigationIcon = {
                    IconButton(onClick = { viewModel.navigateTo(MainScreen.HOME) }) {
                        Icon(Icons.AutoMirrored.Filled.ArrowBack, "Back")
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
                                val refresh = launch { viewModel.refreshProblematic() }
                                delay(400)
                                refresh.join()
                                isRefreshing = false
                            }
                        }
                    ) {
                        Icon(Icons.Default.Refresh, t("রিফ্রেশ"))
                    }

                    if (problematicQuestions.isNotEmpty() || archivedProblematicCount > 0) {
                        var showMenu by remember { mutableStateOf(false) }
                        IconButton(onClick = { showMenu = true }) {
                            Icon(Icons.Default.MoreVert, t("বিকল্প"))
                        }
                        DropdownMenu(
                            expanded = showMenu,
                            onDismissRequest = { showMenu = false }
                        ) {
                            DropdownMenuItem(
                                text = { Text(t("সব সমস্যা সরান")) },
                                leadingIcon = { Icon(Icons.Default.ReportOff, null) },
                                onClick = {
                                    showMenu = false
                                    problematicQuestions.forEach { viewModel.toggleProblematic(it) }
                                }
                            )
                            if (archivedProblematicCount > 0) {
                                DropdownMenuItem(
                                    text = { Text(t("আর্কাইভ থেকে পুনরুদ্ধার")) },
                                    leadingIcon = { Icon(Icons.Default.Unarchive, null) },
                                    onClick = {
                                        showMenu = false
                                        viewModel.restoreArchivedProblematic()
                                    }
                                )
                                DropdownMenuItem(
                                    text = { Text(t("আর্কাইভ সাফ করুন")) },
                                    leadingIcon = { Icon(Icons.Default.DeleteSweep, null) },
                                    onClick = {
                                        showMenu = false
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
        containerColor = amoledSurface(Color(0xFFFEF2F2))
    ) { paddingValues ->
        val listState = rememberLazyListState()
        var pullDistance by remember { mutableFloatStateOf(0f) }
        val density = LocalDensity.current
        val pullThresholdPx = with(density) { 150.dp.toPx() }

        // NestedScrollConnection to detect pull-down overscroll at the top
        val pullConnection = remember {
            object : NestedScrollConnection {
                override fun onPreScroll(available: Offset, source: NestedScrollSource): Offset {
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
                                val refresh = launch { viewModel.refreshProblematic() }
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
                    color = amoledAccent(Color(0xFFEF4444)),
                    trackColor = Color.Transparent
                )
            }

            // ── Info banner ──
            Card(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 16.dp, vertical = 8.dp),
                shape = RoundedCornerShape(12.dp),
                colors = CardDefaults.cardColors(containerColor = amoledSurface(Color(0xFFFFEDED)))
            ) {
                Row(
                    modifier = Modifier.padding(12.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Icon(
                        Icons.Default.Report,
                        null,
                        tint = amoledText(Color(0xFFDC2626)),
                        modifier = Modifier.size(20.dp)
                    )
                    Spacer(Modifier.width(8.dp))
                    Text(
                        t("এই প্রশ্নগুলো সমস্যাযুক্ত হিসেবে চিহ্নিত। আপনি রিপোর্ট আইকনে ক্লিক করে চিহ্নিতকরণ সরাতে পারেন।"),
                        fontSize = 12.sp,
                        color = amoledText(Color(0xFF991B1B)), lineHeight =  18.sp
                    )
                }
            }

            // ── Archive banner ──
            if (archivedProblematicCount > 0) {
                Card(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 16.dp, vertical = 4.dp),
                    shape = RoundedCornerShape(12.dp),
                    colors = CardDefaults.cardColors(containerColor = amoledSurface(Color(0xFFFFF8E1)))
                ) {
                    Row(
                        modifier = Modifier.padding(12.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Icon(
                            Icons.Default.Archive,
                            null,
                            tint = amoledText(Color(0xFFB45309)), modifier =  Modifier.size(18.dp)
                        )
                        Spacer(Modifier.width(8.dp))
                        Text(
                            if (isEnglish) "$archivedProblematicCount questions in archive" else "$archivedProblematicCount টি প্রশ্ন আর্কাইভে রয়েছে",
                            fontSize = 12.sp,
                            color = amoledAccent(Color(0xFF92400E))
                        )
                        Spacer(Modifier.weight(1f))
                        AssistChip(
                            onClick = { viewModel.restoreArchivedProblematic() },
                            label = { Text(t("পুনরুদ্ধার"), fontSize = 11.sp) },
                            colors = AssistChipDefaults.assistChipColors(
                                containerColor = amoledSurface(Color(0xFFFDE68A))
                            )
                        )
                    }
                }
            }

            // ── Content ──
            if (problematicQuestions.isEmpty()) {
                Box(
                    modifier = Modifier.fillMaxSize(),
                    contentAlignment = Alignment.Center
                ) {
                    Column(horizontalAlignment = Alignment.CenterHorizontally) {
                        Icon(
                            Icons.Default.ReportOff,
                            null,
                            modifier = Modifier.size(72.dp),
                            tint = Color.LightGray
                        )
                        Spacer(Modifier.height(16.dp))
                        Text(
                            t("কোনো সমস্যাযুক্ত প্রশ্ন নেই"),
                            color = Color.Gray,
                            fontWeight = FontWeight.Medium,
                            fontSize = 16.sp
                        )
                        Spacer(Modifier.height(8.dp))
                        Text(
                            t("প্রশ্নের বিস্তারিত স্ক্রিন থেকে সমস্যাযুক্ত হিসেবে চিহ্নিত করুন"),
                            color = Color.LightGray,
                            fontSize = 13.sp,
                            modifier = Modifier.padding(horizontal = 32.dp),
                            lineHeight = 20.sp
                        )
                    }
                }
            } else {
                LazyColumn(
                    state = listState,
                    modifier = Modifier.fillMaxSize(),
                    contentPadding = PaddingValues(horizontal = 16.dp, vertical = 8.dp),
                    verticalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    items(problematicQuestions, key = { it.id }) { question ->
                        ProblematicQuestionCard(
                            question = question,
                            onTap = { viewModel.navigateToQuestionDetail(question) },
                            onRemoveProblematic = { viewModel.toggleProblematic(question) },
                            onSearchWeb = {
                                searchQuery = question.question
                                searchingQuestion = question
                            }
                        )
                    }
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
            isInSearchHistory = sq?.let { uiState.searchHistoryQuestions.any { hq -> hq.id == it.id } } == true,
            onToggleProblematic = sq?.let { { viewModel.toggleProblematic(it) } },
            onAddToSearchHistory = sq?.let { { viewModel.addToSearchHistory(it) } }
        )
    }
    }  // closes Scaffold content lambda
}  // closes ProblematicQuestionsScreen

@Composable
private fun ProblematicQuestionCard(
    question: Question,
    onTap: () -> Unit,
    onRemoveProblematic: () -> Unit,
    onSearchWeb: () -> Unit
) {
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
                // Problematic badge
                Surface(
                    color = amoledSurface(Color(0xFFFEF2F2)),
                    shape = RoundedCornerShape(4.dp)
                ) {
                    Text(
                        t("সমস্যাযুক্ত"),
                        modifier = Modifier.padding(horizontal = 8.dp, vertical = 2.dp),
                        fontSize = 11.sp,
                        fontWeight = FontWeight.Bold,
                        color = amoledAccent(Color(0xFFDC2626))
                    )
                }

                // Subject badge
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
                            amoledAccent(Color(0xFF3B82F6)) else amoledAccent(Color(0xFF93C5FD))
                    )
                }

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

            // ── Action Buttons ──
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

                // Remove from Problematic
                IconButton(
                    onClick = onRemoveProblematic,
                    modifier = Modifier.size(36.dp)
                ) {
                    Icon(
                        Icons.Filled.Report,
                        t("সমস্যা সরান"),
                        tint = amoledAccent(Color(0xFFEF4444)),
                        modifier = Modifier.size(20.dp)
                    )
                }
            }
        }
    }
}
