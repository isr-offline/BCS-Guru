package isr.offlineproject.bcsguru.ui.screens

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.*
import androidx.compose.material.icons.filled.CheckCircle
import androidx.compose.material.icons.filled.Cancel
import androidx.compose.material.icons.filled.HelpOutline
import androidx.compose.material.icons.filled.Search
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import isr.offlineproject.bcsguru.model.Question
import isr.offlineproject.bcsguru.ui.components.CopyExplanationButton
import isr.offlineproject.bcsguru.ui.components.SpeakButton
import isr.offlineproject.bcsguru.ui.components.MathTextRenderer
import isr.offlineproject.bcsguru.viewmodel.MainScreen
import isr.offlineproject.bcsguru.viewmodel.QuestionViewModel
import isr.offlineproject.bcsguru.ui.theme.amoledAccent
import isr.offlineproject.bcsguru.ui.theme.amoledSurface
import isr.offlineproject.bcsguru.ui.theme.amoledText

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun HistoryDetailScreen(viewModel: QuestionViewModel) {
    val uiState by viewModel.uiState.collectAsState()
    val result = uiState.selectedHistoryResult ?: return

    val questionsState = produceState<List<Question>?>(initialValue = null, result) {
        value = viewModel.getQuestionsByIds(result.correctIds + result.wrongIds + result.skippedIds.orEmpty())
    }
    val questions = questionsState.value

    var searchQuery by remember { mutableStateOf<String?>(null) }
    var searchingQuestion by remember { mutableStateOf<Question?>(null) }
    // Bumped when a note is saved from the web sheet so the note card refreshes.
    var noteVersion by remember { mutableIntStateOf(0) }

    Scaffold(
        topBar = {
            TopAppBar(
                title = { Text("পরীক্ষার বিস্তারিত", fontWeight = FontWeight.Bold) },
                navigationIcon = {
                    IconButton(onClick = { viewModel.navigateTo(MainScreen.HISTORY) }) {
                        Icon(Icons.AutoMirrored.Filled.ArrowBack, "Back")
                    }
                }
            )
        }
    ) { paddingValues ->
        if (questions == null) {
            // Modern loading state
            Box(
                modifier = Modifier
                    .fillMaxSize()
                    .padding(paddingValues)
                    .background(amoledSurface(Color(0xFFF8FAFC))),
                contentAlignment = Alignment.Center
            ) {
                Surface(
                    modifier = Modifier.size(160.dp),
                    shape = RoundedCornerShape(32.dp),
                    color = Color.White,
                    shadowElevation = 8.dp
                ) {
                    Column(
                        horizontalAlignment = Alignment.CenterHorizontally,
                        verticalArrangement = Arrangement.Center,
                        modifier = Modifier.padding(16.dp)
                    ) {
                        CircularProgressIndicator(
                            modifier = Modifier.size(54.dp),
                            color = amoledAccent(Color(0xFF6366F1)),
                            strokeWidth = 5.dp,
                            trackColor = amoledSurface(Color(0xFFEEF2FF))
                        )
                        Spacer(Modifier.height(16.dp))
                        Text(
                            text = "লোড হচ্ছে...",
                            fontSize = 14.sp,
                            fontWeight = FontWeight.Bold,
                            color = amoledText(Color(0xFF6366F1))
                        )
                    }
                }
            }
        } else {
        LazyColumn(
            modifier = Modifier
                .fillMaxSize()
                .padding(paddingValues)
                .background(amoledSurface(Color(0xFFF8FAFC))),
            contentPadding = PaddingValues(16.dp),
            verticalArrangement = Arrangement.spacedBy(16.dp)
        ) {
            // Summary Header
            item {
                Card(
                    modifier = Modifier.fillMaxWidth(),
                    shape = RoundedCornerShape(20.dp),
                    colors = CardDefaults.cardColors(containerColor = amoledSurface(Color.White)),
                    elevation = CardDefaults.cardElevation(2.dp)
                ) {
                    Column(Modifier.padding(20.dp)) {
                        Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = Alignment.CenterVertically) {
                            Column {
                                Row(verticalAlignment = Alignment.CenterVertically) {
                                    Text(result.subject, fontWeight = FontWeight.Bold, fontSize = 18.sp, color = amoledText(Color(0xFF6366F1)))
                                    BanglaTag(result.subject)
                                }
Text(result.date, fontSize = 12.sp, color = Color.Gray)
                            }
                            Surface(
                                color = amoledSurface(Color(0xFFF1F5F9)),
                                shape = RoundedCornerShape(8.dp)
                            ) {
                                Text(result.mode, modifier = Modifier.padding(horizontal = 12.dp, vertical = 4.dp), fontWeight = FontWeight.Bold, fontSize = 12.sp)
                            }
                        }
                        
                        HorizontalDivider(Modifier.padding(vertical = 16.dp))
                        
                        val correctCount = result.correctIds.size
                        val wrongCount = result.wrongIds.size
                        val total = result.total
                        val skippedCount = total - (correctCount + wrongCount)
                        val scoreDisplay = if (result.score % 1.0 == 0.0) result.score.toInt().toString() else "%.1f".format(result.score)
                        
                        DetailRow("সঠিক উত্তর", correctCount.toString(), amoledAccent(Color(0xFF10B981)))
                        DetailRow("ভুল উত্তর", wrongCount.toString(), amoledAccent(Color(0xFFEF4444)))
                        DetailRow("বাকি রেখেছেন", skippedCount.toString(), Color.Gray)
                        
                        HorizontalDivider(Modifier.padding(vertical = 12.dp))
                        
                        Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = Alignment.CenterVertically) {
                            Column {
                                Text("মোট মার্কস", fontWeight = FontWeight.Bold, fontSize = 14.sp)
                                if (result.mode == "Real") {
                                    Text("($correctCount - $wrongCount × 0.5)", fontSize = 10.sp, color = Color.Gray)
                                }
                            }
                            Text("$scoreDisplay/$total", fontWeight = FontWeight.Black, fontSize = 24.sp, color = amoledText(Color(0xFF10B981)))}
                    }
                }
            }

            item {
                Text("প্রশ্নের তালিকা", fontWeight = FontWeight.Bold, fontSize = 16.sp, modifier = Modifier.padding(vertical = 8.dp))
            }

            items(questions) { question ->
                val isCorrect = result.correctIds.contains(question.id)
                val isSkipped = result.skippedIds.orEmpty().contains(question.id)
                        HistoryQuestionItem(
                            question = question,
                            isCorrect = isCorrect,
                            isSkipped = isSkipped,
                            noteVersion = noteVersion,
                            onSearchClick = { searchQuery = question.question; searchingQuestion = question }
                        )
            }
        }
        }
    }

    // ── Search Web Sheet ──
    searchQuery?.let { query ->
        SearchWebSheet(
            query = query,
            browserQuery = searchingQuestion?.let { it.searchTextWithOptions() },
            onDismiss = { searchQuery = null; searchingQuestion = null },
            questionId = searchingQuestion?.id,
            isProblematic = searchingQuestion?.let { uiState.problematicQuestionIds.contains(it.id) } == true,
            isInSearchHistory = searchingQuestion?.let { uiState.searchHistoryQuestions.any { hq -> hq.id == it.id } } == true,
            onToggleProblematic = searchingQuestion?.let { { viewModel.toggleProblematic(it) } },
            onAddToSearchHistory = searchingQuestion?.let { { viewModel.addToSearchHistory(it) } },
            onExplanationSaved = { noteVersion++ }
        )
    }
}

@Composable
fun HistoryQuestionItem(
    question: Question,
    isCorrect: Boolean,
    isSkipped: Boolean = false,
    noteVersion: Int = 0,
    onSearchClick: (String) -> Unit = {}
) {
    Card(
        modifier = Modifier.fillMaxWidth(),
        shape = RoundedCornerShape(16.dp),
        colors = CardDefaults.cardColors(containerColor = amoledSurface(Color.White)),
        border = androidx.compose.foundation.BorderStroke(1.dp, amoledSurface(Color(0xFFE2E8F0)))
    ) {
        Column(Modifier.padding(16.dp)) {
            Row(verticalAlignment = Alignment.Top) {
                Icon(
                    imageVector = when {
                        isSkipped -> Icons.AutoMirrored.Filled.HelpOutline
                        isCorrect -> Icons.Default.CheckCircle
                        else -> Icons.Default.Cancel
                    },
                    contentDescription = null,
                    tint = when {
                        isSkipped -> Color(0xFF9CA3AF)
                        isCorrect -> amoledAccent(Color(0xFF10B981))
                        else -> amoledAccent(Color(0xFFEF4444))
                    },
                    modifier = Modifier.size(20.dp).padding(top = 2.dp)
                )
                Spacer(Modifier.width(12.dp))
                Column(modifier = Modifier.weight(1f)) {
                    MathTextRenderer(
                        text = question.question,
                        modifier = Modifier.fillMaxWidth(),
                        textStyle = MaterialTheme.typography.bodyMedium.copy(
                            fontWeight = FontWeight.Bold,
                            fontSize = 14.sp
                        ),
                        color = MaterialTheme.colorScheme.onSurface
                    )
                    Spacer(Modifier.height(8.dp))
                    
                    question.options.forEachIndexed { index, option ->
                        val isCorrectOption = index == question.correctAnswer
                        Row(
                            Modifier
                                .fillMaxWidth()
                                .background(
                                    if (isCorrectOption) amoledSurface(Color(0xFFDCFCE7)).copy(alpha = 0.5f) else Color.Transparent,
                                    RoundedCornerShape(4.dp)
                                )
                                .padding(4.dp),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            MathTextRenderer(
                                text = "${('ক'.code + index).toChar()}) $option",
                                modifier = Modifier.fillMaxWidth(),
                                textStyle = MaterialTheme.typography.bodyMedium.copy(
                                    fontSize = 13.sp,
                                    fontWeight = if (isCorrectOption) FontWeight.Bold else FontWeight.Normal
                                ),
                                color = if (isCorrectOption) amoledAccent(Color(0xFF166534)) else Color.DarkGray
                            )
                        }
                    }

                    if (!question.explanation.isNullOrBlank()) {
                        Spacer(Modifier.height(12.dp))
                        Row(
                            Modifier
                                .fillMaxWidth()
                                .background(amoledSurface(Color(0xFFF1F5F9)), RoundedCornerShape(8.dp))
                                .padding(12.dp),
                            verticalAlignment = Alignment.Top
                        ) {
                            MathTextRenderer(
                                text = "ব্যাখ্যা: ${question.explanation}",
                                modifier = Modifier.weight(1f),
                                textStyle = MaterialTheme.typography.bodySmall.copy(
                                    fontSize = 12.sp
                                ),
                                color = Color.DarkGray
                            )
                            // Copy keeps the exact formatting (bold/italic +
                            // $math$) — not an unformatted plain-text dump.
                            CopyExplanationButton(
                                text = question.explanation,
                                label = "ব্যাখ্যা",
                                iconSize = 14.dp
                            )
                            SpeakButton(
                                text = question.explanation,
                                label = "ব্যাখ্যা",
                                iconSize = 14.dp
                            )
                        }
                    }

                    // User's own saved explanation (from the web browser) —
                    // shown in addition to the database explanation.
                    SavedQuestionNote(questionId = question.id, version = noteVersion)
                }

                // Search the web button — opens mini popup with search results
                IconButton(
                    onClick = { onSearchClick(question.question) },
                    modifier = Modifier.size(32.dp)
                ) {
                    Icon(
                        imageVector = Icons.Default.Search,
                        contentDescription = "ওয়েবে খুঁজুন",
                        tint = amoledAccent(Color(0xFF6366F1)),
                        modifier = Modifier.size(18.dp)
                    )
                }
            }
        }
    }
}

