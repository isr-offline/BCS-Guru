package isr.offlineproject.bcsguru.ui.screens

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.*
import androidx.compose.material3.*
import androidx.compose.runtime.Composable
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.setValue
import androidx.compose.runtime.remember
import androidx.compose.runtime.mutableStateOf

import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp
import androidx.compose.material.icons.filled.CloudUpload

import isr.offlineproject.bcsguru.viewmodel.MainScreen
import isr.offlineproject.bcsguru.viewmodel.QuestionViewModel
import isr.offlineproject.bcsguru.ui.components.UploadExamDialog


@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun JobQuestionsScreen(viewModel: QuestionViewModel) {
    val uiState by viewModel.uiState.collectAsState()
    val context = androidx.compose.ui.platform.LocalContext.current

    var showDialog by androidx.compose.runtime.remember { androidx.compose.runtime.mutableStateOf(false) }
    val category = uiState.selectedJobCategory ?: "Jobs"
    val setName = uiState.currentJobSetName ?: ""

    if (showDialog) {
        UploadExamDialog(
            category = category,
            onDismiss = { showDialog = false },
            onUpload = { name, date, stream ->
                viewModel.uploadQuestionsFromCsv(stream, category = category, examName = name, examDate = date)
                showDialog = false
            }
        )
    }

    Scaffold(
        topBar = {
            TopAppBar(
                title = { Text(setName.ifBlank { "প্রশ্নসমূহ" }) },
                navigationIcon = {
                    IconButton(onClick = { viewModel.navigateTo(MainScreen.JOB_EXAMS) }) {
                        Icon(Icons.AutoMirrored.Filled.ArrowBack, contentDescription = "Back")
                    }
                },
                actions = {
                    IconButton(onClick = { showDialog = true }) {
                        Icon(Icons.Default.CloudUpload, "Add Questions")
                    }
                }
            )
        }
    ) { paddingValues ->


        if (uiState.searchResults.isEmpty()) {
            Box(Modifier.fillMaxSize().padding(paddingValues), contentAlignment = androidx.compose.ui.Alignment.Center) {
                Text("এই সেটে কোনো প্রশ্ন পাওয়া যায়নি", color = MaterialTheme.colorScheme.onSurfaceVariant)
            }
        } else {
            LazyColumn(
                modifier = Modifier
                    .fillMaxSize()
                    .padding(paddingValues)
                    .background(MaterialTheme.colorScheme.background),
                contentPadding = PaddingValues(16.dp),
                verticalArrangement = Arrangement.spacedBy(16.dp)
            ) {
                items(uiState.searchResults) { question ->
                    SearchQuestionItem(question)
                }
            }
        }
    }
}
