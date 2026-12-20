package isr.offlineproject.bcsguru.ui.screens

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.*
import androidx.compose.material.icons.filled.Info
import androidx.compose.material.icons.filled.Report
import androidx.compose.material.icons.filled.Search
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import isr.offlineproject.bcsguru.ui.components.CopyExplanationButton
import isr.offlineproject.bcsguru.ui.components.SpeakButton
import isr.offlineproject.bcsguru.ui.components.MathTextRenderer
import isr.offlineproject.bcsguru.viewmodel.MainScreen
import isr.offlineproject.bcsguru.viewmodel.QuestionViewModel
import isr.offlineproject.bcsguru.ui.screens.QuestionImage
import isr.offlineproject.bcsguru.ui.theme.amoledAccent
import isr.offlineproject.bcsguru.ui.theme.amoledSurface
import isr.offlineproject.bcsguru.ui.theme.amoledText

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun QuestionDetailScreen(viewModel: QuestionViewModel) {
    val uiState by viewModel.uiState.collectAsState()
    val question = uiState.selectedSearchQuestion
    val scrollState = rememberScrollState()
    var searchQuery by remember { mutableStateOf<String?>(null) }
    // Bumped when a note is saved from the web sheet so the note card refreshes.
    var noteVersion by remember { mutableIntStateOf(0) }

    Scaffold(
        topBar = {
            TopAppBar(
                title = { Text("বিস্তারিত প্রশ্ন", fontWeight = FontWeight.Bold) },
                navigationIcon = {
                    IconButton(onClick = { viewModel.navigateTo(MainScreen.SEARCH) }) {
                        Icon(Icons.AutoMirrored.Filled.ArrowBack, contentDescription = "Back")
                    }
                },
                actions = {
                    if (question != null) {
                        val isProblematic = uiState.problematicQuestionIds.contains(question.id)
                        IconButton(onClick = { viewModel.toggleProblematic(question) }) {
                            Icon(
                                imageVector = Icons.Default.Report,
                                contentDescription = if (isProblematic) "সমস্যামুক্ত করুন" else "সমস্যাযুক্ত হিসাবে চিহ্নিত করুন",
                                tint = if (isProblematic) amoledText(Color(0xFFEF4444)) else Color(0xFF9CA3AF)
                            )
                        }
                        IconButton(onClick = { searchQuery = question.question }) {
                            Icon(
                                imageVector = Icons.Default.Search,
                                contentDescription = "ওয়েবে খুঁজুন",
                                tint = amoledText(Color(0xFF6366F1)),
                        )
                        }
                    }
                },
                colors = TopAppBarDefaults.topAppBarColors(containerColor = amoledSurface(Color.White))
            )
        },
        containerColor = amoledSurface(Color(0xFFF8FAFC))
    ) { padding ->
        if (question == null) {
            Box(Modifier.fillMaxSize().padding(padding), contentAlignment = Alignment.Center) {
                Text("unsupported result", color = Color.Gray)
            }
        } else {
            Column(
                modifier = Modifier
                    .padding(padding)
                    .fillMaxSize()
                    .verticalScroll(scrollState)
                    .padding(16.dp)
            ) {
                // Header with Metadata
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    Badge(question.subject, amoledSurface(Color(0xFFEFF6FF)), amoledAccent(Color(0xFF3B82F6)))
                    question.topic?.let { Badge(it, amoledSurface(Color(0xFFF3F4F6)), Color(0xFF6B7280)) }
                    question.examName?.let { Badge(it, amoledSurface(Color(0xFFFFF7ED)), amoledAccent(Color(0xFFEA580C))) }
                }

                Spacer(Modifier.height(20.dp))

                // Question Body
                Card(
                    modifier = Modifier.fillMaxWidth(),
                    shape = RoundedCornerShape(16.dp),
                    colors = CardDefaults.cardColors(containerColor = amoledSurface(Color.White)),
                    elevation = CardDefaults.cardElevation(defaultElevation = 0.dp)
                ) {
                    Column(modifier = Modifier.padding(20.dp)) {
                        Text(
                            text = "প্রশ্ন:",
                            fontSize = 14.sp,
                            fontWeight = FontWeight.Bold,
                            color = Color(0xFF64748B),
                            modifier = Modifier.padding(bottom = 8.dp)
                        )
                        
                        MathTextRenderer(
                            text = question.question,
                            textStyle = MaterialTheme.typography.titleLarge.copy(
                                fontSize = 20.sp,
                                lineHeight = 28.sp,
                                fontWeight = FontWeight.Bold
                            )
                        )
                        
                        QuestionImage(imageUrl = question.questionImg)
                    }
                }

                Spacer(Modifier.height(16.dp))

                // Options
                Text(
                    text = "বিকল্পসমূহ:",
                    fontSize = 14.sp,
                    fontWeight = FontWeight.Bold,
                    color = Color(0xFF64748B),
                    modifier = Modifier.padding(start = 4.dp, bottom = 8.dp)
                )

                question.options.forEachIndexed { index, option ->
                    val isCorrect = index == question.correctAnswer
                    
                    val optionImg = when (index) {
                        0 -> question.opt1Img
                        1 -> question.opt2Img
                        2 -> question.opt3Img
                        else -> question.opt4Img
                    }
                    
                    OptionItem(
                        index = index,
                        text = option,
                        imageUrl = optionImg,
                        isCorrect = isCorrect
                    )
                    Spacer(Modifier.height(8.dp))
                }

                // Explanation Section
                if (!question.explanation.isNullOrBlank()) {
                    Spacer(Modifier.height(24.dp))
                    
                    Card(
                        modifier = Modifier.fillMaxWidth(),
                        shape = RoundedCornerShape(16.dp),
                        colors = CardDefaults.cardColors(containerColor = amoledSurface(Color(0xFFF0F9FF))),
                        elevation = CardDefaults.cardElevation(0.dp)
                    ) {
                        Column(modifier = Modifier.padding(16.dp)) {
                            Row(verticalAlignment = Alignment.CenterVertically) {
                                Icon(
                                    Icons.Default.Info,
                                    contentDescription = null,
                                    tint = amoledText(Color(0xFF0284C7)), modifier =  Modifier.size(20.dp)
                                )
                                Spacer(Modifier.width(8.dp))
                                Text(
                                    "ব্যাখ্যা:",
                                    fontWeight = FontWeight.Bold,
                                    color = amoledAccent(Color(0xFF0369A1)),
                                    fontSize = 16.sp,
                                    modifier = Modifier.weight(1f)
                                )
                                // Copy keeps the exact formatting (bold/italic +
                                // $math$) — not an unformatted plain-text dump.
                                CopyExplanationButton(
                                    text = question.explanation,
                                    label = "ব্যাখ্যা",
                                    tint = amoledAccent(Color(0xFF0369A1))
                                )
                                SpeakButton(
                                    text = question.explanation,
                                    label = "ব্যাখ্যা",
                                    tint = amoledAccent(Color(0xFF0369A1)),
                                    activeTint = amoledAccent(Color(0xFF0369A1))
                                )
                            }
                            
                            Spacer(Modifier.height(12.dp))
                            
                            MathTextRenderer(
                                text = question.explanation,
                                textStyle = MaterialTheme.typography.bodyLarge.copy(
                                    lineHeight = 24.sp
                                ),
                                color = amoledAccent(Color(0xFF0C4A6E))
                            )
                            QuestionImage(imageUrl = question.explanationImg)
                        }
                    }
                }

                // User's own saved explanation (from the web browser) — shown
                // in addition to the database explanation, never instead.
                Spacer(Modifier.height(16.dp))
                SavedQuestionNote(questionId = question.id, version = noteVersion)
                
                Spacer(Modifier.height(40.dp))
            }
        }
    }

    // ── Search Web Sheet ──
    searchQuery?.let { query ->
        val q = question
        SearchWebSheet(
            query = query,
            browserQuery = q?.let { it.searchTextWithOptions() },
            onDismiss = { searchQuery = null },
            questionId = q?.id,
            isProblematic = q?.let { uiState.problematicQuestionIds.contains(it.id) } == true,
            isInSearchHistory = q?.let { uiState.searchHistoryQuestions.any { hq -> hq.id == it.id } } == true,
            onToggleProblematic = q?.let { { viewModel.toggleProblematic(it) } },
            onAddToSearchHistory = q?.let { { viewModel.addToSearchHistory(it) } },
            onExplanationSaved = { noteVersion++ }
        )
    }
}

@Composable
private fun Badge(text: String, bgColor: Color, textColor: Color) {
    Surface(
        color = bgColor,
        shape = RoundedCornerShape(6.dp)
    ) {
        Text(
            text = text,
            modifier = Modifier.padding(horizontal = 10.dp, vertical = 4.dp),
            fontSize = 12.sp,
            fontWeight = FontWeight.Bold,
            color = textColor
        )
    }
}

@Composable
private fun OptionItem(index: Int, text: String, imageUrl: String? = null, isCorrect: Boolean) {
    val prefix = when(index) {
        0 -> "ক"
        1 -> "খ"
        2 -> "গ"
        3 -> "ঘ"
        else -> (index + 1).toString()
    }

    Card(
        modifier = Modifier.fillMaxWidth(),
        shape = RoundedCornerShape(12.dp),
        colors = CardDefaults.cardColors(
            containerColor = if (isCorrect) amoledSurface(Color(0xFFDCFCE7)) else Color.White
        ),
        border = if (isCorrect) androidx.compose.foundation.BorderStroke(1.5.dp, amoledAccent(Color(0xFF22C55E))) else null,
        elevation = CardDefaults.cardElevation(0.dp)
    ) {
        Row(
            modifier = Modifier.padding(16.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            Surface(
                color = if (isCorrect) amoledAccent(Color(0xFF22C55E)) else amoledSurface(Color(0xFFF1F5F9)),
                shape = RoundedCornerShape(8.dp),
                modifier = Modifier.size(32.dp)
            ) {
                Box(contentAlignment = Alignment.Center) {
                    Text(
                        text = prefix,
                        fontWeight = FontWeight.Bold,
                        color = if (isCorrect) Color.White else Color(0xFF64748B),
                        fontSize = 14.sp
                    )
                }
            }
            
            Spacer(Modifier.width(16.dp))
            
            Column(modifier = Modifier.weight(1f), verticalArrangement = Arrangement.Center) {
                MathTextRenderer(
                    text = text,
                    textStyle = MaterialTheme.typography.bodyLarge.copy(
                        fontWeight = if (isCorrect) FontWeight.Bold else FontWeight.Normal
                    ),
                    color = if (isCorrect) amoledAccent(Color(0xFF166534)) else MaterialTheme.colorScheme.onSurface
                )
                QuestionImage(imageUrl = imageUrl)
            }
        }
    }
}
