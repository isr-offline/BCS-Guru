package isr.offlineproject.bcsguru.ui.screens

import androidx.activity.compose.BackHandler
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material3.*
import androidx.compose.runtime.Composable
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import isr.offlineproject.bcsguru.ui.theme.t
import isr.offlineproject.bcsguru.viewmodel.MainScreen
import isr.offlineproject.bcsguru.viewmodel.QuestionViewModel

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun ExamSelectionScreen(viewModel: QuestionViewModel) {
    val uiState by viewModel.uiState.collectAsState()

    BackHandler(enabled = true) {
        viewModel.navigateTo(MainScreen.HOME)
    }

    Scaffold(
        topBar = {
            TopAppBar(
                title = {
                    Text(
                        text = t("পরীক্ষা ও অনুশীলন"),
                        fontWeight = FontWeight.Bold
                    )
                },
                navigationIcon = {
                    IconButton(onClick = { viewModel.navigateTo(MainScreen.HOME) }) {
                        Icon(Icons.AutoMirrored.Filled.ArrowBack, contentDescription = "Back")
                    }
                },
                colors = TopAppBarDefaults.topAppBarColors(
                    containerColor = MaterialTheme.colorScheme.surface
                )
            )
        }
    ) { padding ->
        LazyColumn(
            modifier = Modifier
                .fillMaxSize()
                .padding(padding)
                .background(MaterialTheme.colorScheme.background),
            contentPadding = PaddingValues(vertical = 12.dp),
            verticalArrangement = Arrangement.spacedBy(16.dp)
        ) {
            item(key = "exam_study_starters") {
                StudyStartersSection(viewModel)
            }

            item(key = "exam_quick_practice") {
                Column(modifier = Modifier.padding(horizontal = 16.dp)) {
                    if (uiState.showPostExamHint) {
                        PostExamHintFloating(
                            message = t("দুর্বল জায়গা চিহ্নিত করে আরও অনুশীলন করুন"),
                            onDismiss = { viewModel.dismissPostExamHint() },
                            onAnalyze = { viewModel.navigateTo(MainScreen.WEAK_AREA_SELECTION) },
                            modifier = Modifier
                                .align(Alignment.CenterHorizontally)
                                .padding(bottom = 12.dp)
                        )
                    }

                    HomeQuickTests(viewModel)

                    Spacer(Modifier.height(12.dp))
                    HomeTestCustomizer(
                        syllabus = uiState.syllabusTree,
                        onStartExam = { subject, path, count, filter ->
                            viewModel.startExam(
                                mode = "Practice",
                                subject = subject,
                                path = path,
                                count = count,
                                questionFilter = filter
                            )
                        }
                    )
                }
            }

            if (uiState.recentExamHistory.isNotEmpty()) {
                item(key = "exam_recent_results") {
                    Column(modifier = Modifier.padding(horizontal = 16.dp)) {
                        RecentResultsSection(
                            results = uiState.recentExamHistory,
                            onSeeAll = { viewModel.navigateTo(MainScreen.HISTORY) },
                            onItemClick = { result -> viewModel.viewHistoryDetail(result) }
                        )
                    }
                }
            }
        }
    }
}
