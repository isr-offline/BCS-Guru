package isr.offlineproject.bcsguru.ui.screens

import android.content.Intent
import android.net.Uri
import android.widget.Toast
import androidx.activity.compose.BackHandler
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.ui.input.nestedscroll.nestedScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.*
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.AutoAwesome
import androidx.compose.material.icons.filled.AutoStories
import androidx.compose.material.icons.filled.Description
import androidx.compose.material.icons.filled.Link
import androidx.compose.material.icons.filled.PictureAsPdf
import androidx.compose.material.icons.filled.Delete
import androidx.compose.material.icons.filled.Edit
import androidx.compose.material.icons.filled.Quiz
import androidx.compose.material.icons.filled.HourglassEmpty
import androidx.compose.material.icons.filled.CheckCircle
import androidx.compose.material.icons.filled.PostAdd
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.unit.sp
import androidx.compose.ui.platform.LocalHapticFeedback
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import isr.offlineproject.bcsguru.model.PdfResource
import isr.offlineproject.bcsguru.model.PdfType
import isr.offlineproject.bcsguru.ui.theme.t
import isr.offlineproject.bcsguru.viewmodel.QuestionViewModel
import java.io.File
import java.io.FileOutputStream
import java.util.UUID
import isr.offlineproject.bcsguru.ui.theme.amoledAccent
import isr.offlineproject.bcsguru.ui.theme.amoledSurface
import isr.offlineproject.bcsguru.ui.theme.amoledText
import isr.offlineproject.bcsguru.utils.performLightTick
import isr.offlineproject.bcsguru.viewmodel.MainScreen

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun LearningScreen(viewModel: QuestionViewModel) {
    val uiState by viewModel.uiState.collectAsState()
    val topicName = uiState.syllabusPath.lastOrNull() ?: "" // Assuming single topic stored here
    var showAddDialog by remember { mutableStateOf(false) }
    
    val context = LocalContext.current
    
    val scrollBehavior = TopAppBarDefaults.enterAlwaysScrollBehavior()

    
    var renamingPdf by remember { mutableStateOf<PdfResource?>(null) }
    var deletingPdf by remember { mutableStateOf<PdfResource?>(null) }
    var pendingPdfUri by remember { mutableStateOf<Uri?>(null) }
    var pendingPdfName by remember { mutableStateOf("") }
    var showPageDialog by remember { mutableStateOf(false) }
    var showPostmanInstallDialog by remember { mutableStateOf(false) }

    // File Picker with persistent permission
    val launcher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.OpenDocument()
    ) { uri: Uri? ->
        if (uri != null) {
            try {
                // Persist permission
                val takeFlags = Intent.FLAG_GRANT_READ_URI_PERMISSION
                context.contentResolver.takePersistableUriPermission(uri, takeFlags)

                // Get original filename
                var fileName = "Document.pdf"
                context.contentResolver.query(uri, null, null, null, null)?.use { cursor ->
                    if (cursor.moveToFirst()) {
                        val index = cursor.getColumnIndex(android.provider.OpenableColumns.DISPLAY_NAME)
                        if (index != -1) {
                            fileName = cursor.getString(index)
                        }
                    }
                }
                
                // Store for page-number dialog
                pendingPdfUri = uri
                pendingPdfName = fileName
                showPageDialog = true
            } catch (e: Exception) {
                e.printStackTrace()
                Toast.makeText(context, "ফাইল যুক্ত করতে সমস্যা হয়েছে: ${e.message}", Toast.LENGTH_SHORT).show()
            }
        }
    }

    if (showAddDialog) {
        AddPdfDialog(
            onDismiss = { showAddDialog = false },
            onPickFile = { 
                launcher.launch(arrayOf("application/pdf"))
                showAddDialog = false
            },
            onAddLink = { title, url ->
                 val resource = PdfResource(
                    id = UUID.randomUUID().toString(),
                    title = title,
                    uri = url,
                    type = PdfType.WEB_LINK
                )
                viewModel.addPdf(uiState.syllabusPath, resource)
                showAddDialog = false
            }
        )
    }

    // Page number dialog after picking a file
    if (showPageDialog && pendingPdfUri != null) {
        var pageInput by remember { mutableStateOf("") }
        AlertDialog(
            onDismissRequest = { showPageDialog = false; pendingPdfUri = null },
            title = { Text("পেজ নম্বর") },
            text = {
                Column {
                    Text("$pendingPdfName", fontSize = 12.sp, color = Color.Gray)
                    Spacer(Modifier.height(8.dp))
                    OutlinedTextField(
                        value = pageInput,
                        onValueChange = { pageInput = it.filter { c -> c.isDigit() } },
                        label = { Text("শুরুর পেজ (ঐচ্ছিক)") },
                        placeholder = { Text("0 = প্রথম পেজ") },
                        singleLine = true,
                        modifier = Modifier.fillMaxWidth()
                    )
                }
            },
            confirmButton = {
                TextButton(onClick = {
                    val page = pageInput.toIntOrNull() ?: 0
                    val resource = PdfResource(
                        id = UUID.randomUUID().toString(),
                        title = pendingPdfName,
                        uri = pendingPdfUri.toString(),
                        type = PdfType.LOCAL_STORAGE,
                        startPage = page
                    )
                    viewModel.addPdf(uiState.syllabusPath, resource)
                    Toast.makeText(context, "PDF যুক্ত করা হয়েছে", Toast.LENGTH_SHORT).show()
                    showPageDialog = false
                    pendingPdfUri = null
                }) { Text("যোগ করুন") }
            },
            dismissButton = {
                TextButton(onClick = { showPageDialog = false; pendingPdfUri = null }) { Text("বাতিল") }
            }
        )
    }

    // System back behaves exactly like the top-bar arrow: return to the smart
    // study planner when this topic was opened from it, otherwise the syllabus.
    BackHandler(enabled = true) { viewModel.navigateBackFromLearning() }

    Scaffold(
        modifier = Modifier.nestedScroll(scrollBehavior.nestedScrollConnection),
        topBar = {
            TopAppBar(
                title = { Text(topicName, maxLines = 1) },
                navigationIcon = {
                    IconButton(onClick = { viewModel.navigateBackFromLearning() }) {
                        Icon(Icons.AutoMirrored.Filled.ArrowBack, contentDescription = "Back")
                    }
                },
                actions = {
                    IconButton(onClick = { viewModel.togglePdfViewMode() }) {
                        Icon(
                            if (uiState.isPdfViewMode) Icons.Default.Quiz else Icons.Default.PictureAsPdf,
                            contentDescription = if (uiState.isPdfViewMode) "Show MCQs" else "Show PDFs",
                            tint = if (uiState.isPdfViewMode) MaterialTheme.colorScheme.primary else Color.Gray
                        )
                    }
                    // Wikipedia button — fetches the FULL article for this topic
                    // and opens it in the reading-mode screen.
                    IconButton(
                        onClick = { viewModel.navigateTo(MainScreen.WIKI_READER) },
                        modifier = Modifier.size(36.dp)
                    ) {
                        Icon(
                            Icons.Default.AutoStories,
                            contentDescription = "উইকিপিডিয়া",
                            tint = Color(0xFF6366F1)
                        )
                    }
                    IconButton(
                        onClick = {
                            isr.offlineproject.bcsguru.utils.McqPostmanUtils.launchMcqPostmanForTopic(
                                context = context,
                                path = uiState.syllabusPath,
                                onNotInstalled = { showPostmanInstallDialog = true }
                            )
                        }
                    ) {
                        Icon(
                            imageVector = Icons.Default.PostAdd,
                            contentDescription = "Generate CSV (MCQ Postman)",
                            tint = MaterialTheme.colorScheme.primary
                        )
                    }
                    if (uiState.isPdfViewMode) {
                        IconButton(onClick = { showAddDialog = true }) {
                            Icon(Icons.Default.Add, "Add PDF")
                        }
                    }
                },
                scrollBehavior = scrollBehavior
            )
        }
    ) { padding ->
        Column(
            modifier = Modifier
                .fillMaxSize()
                .padding(padding)
                .background(MaterialTheme.colorScheme.background)
        ) {
            if (uiState.isPdfViewMode) {
                // PDF LIST VIEW (Legacy)
                if (uiState.pdfList.isEmpty()) {
                    Box(Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
                        Column(horizontalAlignment = Alignment.CenterHorizontally) {
                            Text(t("এই টপিকে কোনো PDF নেই"), style = MaterialTheme.typography.bodyLarge, color = Color.Gray)
                            Spacer(Modifier.height(16.dp))
                            Button(onClick = { showAddDialog = true }) {
                                Icon(Icons.Default.Add, null)
                                Spacer(Modifier.width(8.dp))
                                Text(t("PDF যুক্ত করুন"))
                            }
                        }
                    }
                } else {
                    LazyColumn(
                        contentPadding = PaddingValues(16.dp),
                        verticalArrangement = Arrangement.spacedBy(12.dp)
                    ) {
                        items(uiState.pdfList) { pdf ->
                            PdfItemCard(
                                pdf = pdf,
                                onOpen = {
                                    if (pdf.type == PdfType.WEB_LINK) {
                                        val intent = Intent(Intent.ACTION_VIEW, Uri.parse(pdf.uri))
                                        context.startActivity(intent)
                                    } else {
                                        viewModel.openPdf(pdf.uri, pdf.startPage)
                                    }
                                },
                                onRename = { renamingPdf = it },
                                onDelete = { deletingPdf = it },
                                hapticsEnabled = uiState.userSettings.hapticFeedback
                            )
                        }
                    }
                }
            } else {
                // MCQ VIEW (New)
                if (uiState.isLoadingTopicQuestions) {
                    Box(Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
                        CircularProgressIndicator()
                    }
                } else if (uiState.currentTopicQuestions.isEmpty()) {
                    Box(Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
                        Column(
                            horizontalAlignment = Alignment.CenterHorizontally,
                            verticalArrangement = Arrangement.spacedBy(14.dp),
                            modifier = Modifier.padding(32.dp)
                        ) {
                            Icon(Icons.Default.HourglassEmpty, null, modifier = Modifier.size(64.dp), tint = Color.LightGray)
                            Text(t("এই টপিকে বর্তমানে কোনো প্রশ্ন নেই।"), style = MaterialTheme.typography.bodyLarge, color = Color.Gray)
                            Button(
                                onClick = {
                                    isr.offlineproject.bcsguru.utils.McqPostmanUtils.launchMcqPostmanForTopic(
                                        context = context,
                                        path = uiState.syllabusPath,
                                        onNotInstalled = { showPostmanInstallDialog = true }
                                    )
                                },
                                shape = RoundedCornerShape(12.dp),
                                colors = ButtonDefaults.buttonColors(
                                    containerColor = MaterialTheme.colorScheme.primary
                                )
                            ) {
                                Icon(Icons.Default.PostAdd, contentDescription = null, modifier = Modifier.size(20.dp))
                                Spacer(Modifier.width(8.dp))
                                Text("Generate CSV (MCQ Postman)", fontWeight = FontWeight.Bold)
                            }
                        }
                    }
                } else {
                    // Topic-completed banner — appears the moment reading every
                    // question in this topic auto-marks it done (planner + calendar).
                    val topicKey = uiState.syllabusPath.joinToString(" > ")
                    val topicDone = uiState.readTopicPaths.contains(topicKey) ||
                        uiState.completedSyllabusPaths.contains(topicKey)
                    if (topicDone) {
                        Surface(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(horizontal = 16.dp, vertical = 6.dp),
                            shape = RoundedCornerShape(12.dp),
                            color = amoledSurface(Color(0xFFE8F5E9))
                        ) {
                            Row(
                                modifier = Modifier.padding(horizontal = 14.dp, vertical = 10.dp),
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Icon(
                                    Icons.Default.CheckCircle,
                                    contentDescription = null,
                                    tint = amoledAccent(Color(0xFF2E7D32))
                                )
                                Spacer(Modifier.width(10.dp))
                                Column {
                                    Text(
                                        t("টপিক সম্পন্ন!"),
                                        style = MaterialTheme.typography.titleSmall,
                                        fontWeight = FontWeight.Bold,
                                        color = amoledText(Color(0xFF1B5E20))
                                    )
                                    Text(
                                        t("প্ল্যান ও ক্যালেন্ডারে যুক্ত হয়েছে"),
                                        style = MaterialTheme.typography.bodySmall,
                                        color = amoledText(Color(0xFF2E7D32))
                                    )
                                }
                            }
                        }
                    }
                    val questionClusters = remember(uiState.currentTopicQuestions) {
                        isr.offlineproject.bcsguru.utils.SmartQuestionDeduplicator.clusterQuestions(uiState.currentTopicQuestions)
                    }
                    val hiddenDuplicateCount = uiState.currentTopicQuestions.size - questionClusters.size

                    // Filter Row
                    androidx.compose.foundation.lazy.LazyRow(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(horizontal = 16.dp, vertical = 8.dp),
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        item {
                            FilterChip(
                                selected = uiState.smartDuplicateFilter,
                                onClick = { viewModel.toggleSmartDuplicateFilter() },
                                leadingIcon = {
                                    Icon(
                                        imageVector = Icons.Default.AutoAwesome,
                                        contentDescription = null,
                                        modifier = Modifier.size(16.dp)
                                    )
                                },
                                label = {
                                    Text(
                                        if (hiddenDuplicateCount > 0) {
                                            t("স্মার্ট ফিল্টার") + " (-$hiddenDuplicateCount)"
                                        } else {
                                            t("স্মার্ট ফিল্টার")
                                        }
                                    )
                                }
                            )
                        }
                        val filters = isr.offlineproject.bcsguru.viewmodel.McqFilterMode.entries
                        items(filters) { mode ->
                            val isSelected = uiState.mcqFilterMode == mode
                            FilterChip(
                                selected = isSelected,
                                onClick = { viewModel.setMcqFilterMode(mode) },
                                label = { 
                                    Text(when(mode) {
                                        isr.offlineproject.bcsguru.viewmodel.McqFilterMode.ALL -> t("সব")
                                        isr.offlineproject.bcsguru.viewmodel.McqFilterMode.UNREAD -> t("পড়া হয়নি")
                                        isr.offlineproject.bcsguru.viewmodel.McqFilterMode.REMEMBERED -> t("মনে রাখা")
                                        isr.offlineproject.bcsguru.viewmodel.McqFilterMode.NOT_REMEMBERED -> t("মনে নেই")
                                    })
                                }
                            )
                        }
                        item {
                            AssistChip(
                                onClick = {
                                    isr.offlineproject.bcsguru.utils.McqPostmanUtils.launchMcqPostmanForTopic(
                                        context = context,
                                        path = uiState.syllabusPath,
                                        onNotInstalled = { showPostmanInstallDialog = true }
                                    )
                                },
                                leadingIcon = {
                                    Icon(
                                        Icons.Default.PostAdd,
                                        contentDescription = null,
                                        modifier = Modifier.size(16.dp),
                                        tint = MaterialTheme.colorScheme.primary
                                    )
                                },
                                label = { Text("Generate CSV") }
                            )
                        }
                    }

                    val baseClusters = remember(uiState.currentTopicQuestions, questionClusters, uiState.smartDuplicateFilter) {
                        if (uiState.smartDuplicateFilter) {
                            questionClusters
                        } else {
                            uiState.currentTopicQuestions.map { q ->
                                isr.offlineproject.bcsguru.utils.SmartQuestionDeduplicator.QuestionCluster(
                                    representative = q,
                                    variants = emptyList(),
                                    allIds = listOf(q.id)
                                )
                            }
                        }
                    }

                    val filteredClusters = remember(baseClusters, uiState.mcqFilterMode, uiState.readQuestionIds, uiState.rememberedQuestionIds) {
                        when (uiState.mcqFilterMode) {
                            isr.offlineproject.bcsguru.viewmodel.McqFilterMode.ALL -> baseClusters
                            isr.offlineproject.bcsguru.viewmodel.McqFilterMode.UNREAD ->
                                baseClusters.filter { cluster -> !cluster.allIds.all { uiState.readQuestionIds.contains(it) } }
                            isr.offlineproject.bcsguru.viewmodel.McqFilterMode.REMEMBERED ->
                                baseClusters.filter { cluster -> cluster.allIds.any { uiState.rememberedQuestionIds.contains(it) } }
                            isr.offlineproject.bcsguru.viewmodel.McqFilterMode.NOT_REMEMBERED ->
                                baseClusters.filter { cluster -> cluster.allIds.none { uiState.rememberedQuestionIds.contains(it) } }
                        }
                    }

                    val readingCorrectCount = remember(uiState.readingAnswerResults, baseClusters) {
                        baseClusters.count { cluster ->
                            cluster.allIds.any { uiState.readingAnswerResults[it] == true }
                        }
                    }
                    val readingAnsweredCount = remember(uiState.readingAnswerResults, baseClusters) {
                        baseClusters.count { cluster ->
                            cluster.allIds.any { uiState.readingAnswerResults.containsKey(it) }
                        }
                    }
                    ReadingScoreBanner(
                        correctCount = readingCorrectCount,
                        answeredCount = readingAnsweredCount,
                        totalCount = baseClusters.size,
                        onReset = { viewModel.resetReadingAnswers() }
                    )

                    val mcqListState = androidx.compose.foundation.lazy.rememberLazyListState()

                    LaunchedEffect(uiState.pendingReadingScroll, uiState.isLoadingTopicQuestions, filteredClusters.size) {
                        val pending = uiState.pendingReadingScroll
                        if (pending != null && !uiState.isLoadingTopicQuestions && filteredClusters.isNotEmpty()) {
                            mcqListState.scrollToItem(
                                pending.first.coerceIn(0, filteredClusters.lastIndex),
                                pending.second.coerceAtLeast(0)
                            )
                            viewModel.clearPendingReadingScroll()
                        }
                    }

                    LaunchedEffect(
                        mcqListState.firstVisibleItemIndex,
                        mcqListState.firstVisibleItemScrollOffset,
                        filteredClusters.size,
                        uiState.isBatchReading
                    ) {
                        if (!uiState.isBatchReading && filteredClusters.isNotEmpty()) {
                            kotlinx.coroutines.delay(250)
                            viewModel.updateContinueReadingScroll(
                                mcqListState.firstVisibleItemIndex,
                                mcqListState.firstVisibleItemScrollOffset,
                                filteredClusters.size
                            )
                        }
                    }

                    DisposableEffect(uiState.isBatchReading, filteredClusters.size) {
                        onDispose {
                            if (!uiState.isBatchReading && filteredClusters.isNotEmpty()) {
                                viewModel.updateContinueReadingScroll(
                                    mcqListState.firstVisibleItemIndex,
                                    mcqListState.firstVisibleItemScrollOffset,
                                    filteredClusters.size
                                )
                            }
                        }
                    }

                    LazyColumn(
                        state = mcqListState,
                        contentPadding = PaddingValues(16.dp),
                        verticalArrangement = Arrangement.spacedBy(4.dp)
                    ) {
                        items(
                            count = filteredClusters.size,
                            key = { index -> filteredClusters[index].representative.id }
                        ) { index ->
                            val cluster = filteredClusters[index]
                            val question = cluster.representative
                            SmartStudyMcqItem(
                                index = index,
                                question = question,
                                isRemembered = cluster.allIds.any { uiState.rememberedQuestionIds.contains(it) },
                                isRead = cluster.allIds.all { uiState.readQuestionIds.contains(it) },
                                onRememberToggle = { id -> viewModel.toggleRememberQuestion(id) },
                                onReadToggle = { id, _ -> viewModel.toggleQuestionGroupReadStatus(id, cluster.allIds) },
                                onOptionClick = { id -> viewModel.markQuestionGroupAsRead(id, cluster.allIds) },
                                shuffleOptions = if (uiState.isBatchReading) uiState.batchReadingShuffleOptions else uiState.userSettings.shuffleOptions,
                                hapticsEnabled = uiState.userSettings.hapticFeedback,
                                duplicateVariants = cluster.variants,
                                onAnswerSelected = { id, isCorrect -> viewModel.recordReadingAnswer(id, isCorrect) }
                            )
                        }
                    }
                }
            }
        }
    }

    val currentRenaming = renamingPdf
    if (currentRenaming != null) {
        RenameDialog(
            currentName = currentRenaming.title,
            onDismiss = { renamingPdf = null },
            onRename = { newName ->
                viewModel.renamePdf(uiState.syllabusPath, currentRenaming.id, newName)
                renamingPdf = null
            }
        )
    }

    val currentDeleting = deletingPdf
    if (currentDeleting != null) {
        DeleteConfirmationDialog(
            pdfName = currentDeleting.title,
            onDismiss = { deletingPdf = null },
            onConfirm = {
                viewModel.removePdf(uiState.syllabusPath, currentDeleting.id)
                deletingPdf = null
            }
        )
    }

    if (showPostmanInstallDialog) {
        isr.offlineproject.bcsguru.ui.components.McqPostmanInstallDialog(
            onDismiss = { showPostmanInstallDialog = false }
        )
    }
}

@Composable
fun DeleteConfirmationDialog(pdfName: String, onDismiss: () -> Unit, onConfirm: () -> Unit) {
    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text(t("মুছে ফেলুন")) },
        text = { Text(t("আপনি কি নিশ্চিতভাবে '") + pdfName + t("' মুছে ফেলতে চান?")) },
        confirmButton = {
            Button(
                onClick = onConfirm,
                colors = ButtonDefaults.buttonColors(containerColor = MaterialTheme.colorScheme.error)
            ) {
                Text(t("মুছে ফেলুন"))
            }
        },
        dismissButton = {
            TextButton(onClick = onDismiss) { Text(t("বাতিল")) }
        }
    )
}

@Composable
fun RenameDialog(currentName: String, onDismiss: () -> Unit, onRename: (String) -> Unit) {
    var name by remember { mutableStateOf(currentName) }
    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text("Rename PDF") },
        text = {
            OutlinedTextField(
                value = name,
                onValueChange = { name = it },
                label = { Text("Name") },
                singleLine = true
            )
        },
        confirmButton = {
            Button(onClick = { if (name.isNotBlank()) onRename(name) }) {
                Text("Rename")
            }
        },
        dismissButton = {
            TextButton(onClick = onDismiss) { Text("Cancel") }
        }
    )
}

@Composable
fun AddPdfDialog(onDismiss: () -> Unit, onPickFile: () -> Unit, onAddLink: (String, String) -> Unit) {
    var isLinkMode by remember { mutableStateOf(false) }
    var title by remember { mutableStateOf("") }
    var url by remember { mutableStateOf("") }

    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text(if (isLinkMode) t("লিঙ্ক যুক্ত করুন") else t("PDF যুক্ত করুন")) },
        text = {
            if (isLinkMode) {
                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    OutlinedTextField(value = title, onValueChange = { title = it }, label = { Text("Title") })
                    OutlinedTextField(value = url, onValueChange = { url = it }, label = { Text("URL") })
                }
            } else {
                Column {
                    Button(onClick = onPickFile, modifier = Modifier.fillMaxWidth()) {
                        Icon(Icons.Default.Description, null)
                        Spacer(Modifier.width(8.dp))
                        Text(t("ডিভাইস থেকে আপলোড করুন"))
                    }
                    Spacer(Modifier.height(16.dp))
                    TextButton(onClick = { isLinkMode = true }, modifier = Modifier.fillMaxWidth()) {
                        Text(t("অথবা লিঙ্ক যুক্ত করুন"))
                    }
                }
            }
        },
        confirmButton = {
            if (isLinkMode) {
                Button(
                    onClick = { if (title.isNotBlank() && url.isNotBlank()) onAddLink(title, url) },
                    enabled = title.isNotBlank() && url.isNotBlank()
                ) {
                    Text(t("যুক্ত করুন"))
                }
            }
        },
        dismissButton = {
            TextButton(onClick = onDismiss) { Text(t("বাতিল")) }
        }
    )
}
@Composable
fun PdfItemCard(
    pdf: PdfResource,
    onOpen: () -> Unit,
    onRename: (PdfResource) -> Unit,
    onDelete: (PdfResource) -> Unit,
    // Haptic (vibration) tap feedback — gated by the settings toggle.
    hapticsEnabled: Boolean = true
) {
    val haptic = LocalHapticFeedback.current
    Card(
        onClick = {
            onOpen()
            // Light tick — opening the PDF viewer is navigation.
            haptic.performLightTick(hapticsEnabled)
        },
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
        elevation = CardDefaults.cardElevation(2.dp),
        shape = RoundedCornerShape(12.dp),
        modifier = Modifier.fillMaxWidth().padding(horizontal = 16.dp, vertical = 6.dp)
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(16.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            Surface(
                color = if (pdf.type == PdfType.WEB_LINK) amoledSurface(Color(0xFFE0F2FE)) else amoledSurface(Color(0xFFFCE7F3)),
                shape = RoundedCornerShape(8.dp),
                modifier = Modifier.size(40.dp)
            ) {
                Box(contentAlignment = Alignment.Center) {
                    Icon(
                        if (pdf.type == PdfType.WEB_LINK) Icons.Default.Link else Icons.Default.PictureAsPdf,
                        null,
                        tint = if (pdf.type == PdfType.WEB_LINK) amoledText(Color(0xFF0284C7)) else amoledText(Color(0xFFDB2777)),
                )
                }
            }
            Spacer(Modifier.width(16.dp))
            Column(modifier = Modifier.weight(1f)) {
                Text(pdf.title, style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.SemiBold)
                Text(
                    buildString {
                        append(if (pdf.type == PdfType.WEB_LINK) "Web Link" else "PDF Document")
                        if (pdf.startPage > 0) append(" • পেজ ${pdf.startPage + 1}")
                    },
                    style = MaterialTheme.typography.labelSmall, 
                    color = Color.Gray
                )
            }
            Spacer(Modifier.width(8.dp))
            IconButton(onClick = { onRename(pdf) }) {
                Icon(Icons.Default.Edit, "Rename", tint = Color.Gray)
            }
            IconButton(onClick = { onDelete(pdf) }) {
                Icon(Icons.Default.Delete, "Remove", tint = Color.Red.copy(alpha = 0.7f))
            }
        }
    }
}
