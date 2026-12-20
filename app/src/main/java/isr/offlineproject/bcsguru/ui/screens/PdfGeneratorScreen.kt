package isr.offlineproject.bcsguru.ui.screens

import android.content.Context
import android.content.Intent
import android.graphics.Canvas
import android.graphics.Paint
import android.graphics.Color as AndroidColor
import androidx.compose.ui.graphics.Color
import android.graphics.pdf.PdfDocument
import android.net.Uri
import android.text.Layout
import android.text.StaticLayout
import android.text.TextPaint
import android.widget.Toast
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.*
import androidx.compose.material.icons.filled.*
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.core.content.FileProvider
import isr.offlineproject.bcsguru.data.PdfGeneratorPrefs
import isr.offlineproject.bcsguru.model.Question
import isr.offlineproject.bcsguru.viewmodel.MainScreen
import isr.offlineproject.bcsguru.viewmodel.QuestionViewModel
import kotlinx.coroutines.launch
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import kotlin.math.roundToInt
import java.io.File
import java.io.FileOutputStream
import android.webkit.WebView
import androidx.compose.ui.viewinterop.AndroidView
import isr.offlineproject.bcsguru.ui.theme.t
import isr.offlineproject.bcsguru.utils.PdfHtmlGenerator
import isr.offlineproject.bcsguru.ui.theme.amoledAccent
import isr.offlineproject.bcsguru.ui.theme.amoledSurface
import isr.offlineproject.bcsguru.ui.theme.amoledText

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun PdfGeneratorScreen(viewModel: QuestionViewModel) {
    val uiState by viewModel.uiState.collectAsState()
    val context = LocalContext.current
    
    // Restore last-used inputs (exam meta + topic picks) so re-generating a
    // paper is one tap — every change is persisted back to SharedPreferences.
    val saved = remember { PdfGeneratorPrefs.load(context.applicationContext) }
    
    // Selection mode: "model", "exam_set", "custom"
    var selectionMode by remember { mutableStateOf(saved.mode) }
    
    // Exam set selection
    var selectedExamCategory by remember { mutableStateOf(saved.examCategory) }
    var selectedExamName by remember { mutableStateOf(saved.selectedExam) }
    
    // Exam meta (printed on the paper header — applies to all modes)
    var examName by remember { mutableStateOf(saved.examName) }
    var authority by remember { mutableStateOf(saved.authority) }
    var centerName by remember { mutableStateOf(saved.centerName) }
    // Multiple-set generation — every set gets a freshly-sampled paper + সেট badge.
    var setCount by remember { mutableStateOf(saved.setCount.coerceIn(1, 6).toFloat()) }
    // Custom mode: topic customizer picks (full syllabus path → weight)
    var topicPicks by remember {
        mutableStateOf(saved.topicPicks.map { TopicPick(it.first, it.second) })
    }
    var expandedSubject by remember { mutableStateOf<String?>(null) }

    // PDF settings — restored from the last-used config.
    var totalQuestions by remember { mutableStateOf(saved.totalQuestions.coerceIn(10, 200).toFloat()) }
    var isTwoColumn by remember { mutableStateOf(saved.isTwoColumn) }
    var showWatermark by remember { mutableStateOf(saved.showWatermark) }

    // Persist the last-used configuration whenever any of these inputs change.
    LaunchedEffect(
        selectionMode, examName, authority, centerName, topicPicks,
        totalQuestions, setCount, isTwoColumn, showWatermark,
        selectedExamCategory, selectedExamName
    ) {
        PdfGeneratorPrefs.save(
            context = context.applicationContext,
            mode = selectionMode,
            examName = examName,
            authority = authority,
            centerName = centerName,
            topicPicks = topicPicks.map { it.path to it.weight },
            totalQuestions = totalQuestions.toInt(),
            setCount = setCount.toInt(),
            isTwoColumn = isTwoColumn,
            showWatermark = showWatermark,
            examCategory = selectedExamCategory,
            selectedExam = selectedExamName
        )
    }
    
    // Watermark mode: "text" (BCS GURU), "icon" (app logo), "custom" (user text)
    // Initialized from persisted UserSettings so the choice survives sessions.
    var watermarkMode by remember { mutableStateOf(uiState.userSettings.watermarkType) }
    var customWatermarkText by remember { mutableStateOf(uiState.userSettings.customWatermarkText) }
    // Watermark tuning — angle (deg), opacity, size (px) — persisted too.
    var watermarkAngle by remember { mutableStateOf(uiState.userSettings.watermarkAngle) }
    var watermarkOpacity by remember { mutableStateOf(uiState.userSettings.watermarkOpacity) }
    var watermarkSize by remember { mutableStateOf(uiState.userSettings.watermarkSize) }
    var watermarkExpanded by remember { mutableStateOf(false) }
    var htmlContent by remember { mutableStateOf<String?>(null) }

    LaunchedEffect(Unit) {
        viewModel.ensureQuestionBankExamsLoaded()
    }

    // Get exam lists from UIState
    val bcsExams = uiState.bcsExams
    val primaryExams = uiState.primaryExams
    val ntrcaExams = uiState.ntrcaExams
    val jobSolutionExams = uiState.jobSolutionExams

    val examSets = when (selectedExamCategory) {
        "BCS" -> bcsExams
        "প্রাইমারি" -> primaryExams
        "এনটিআরসিএ" -> ntrcaExams
        "জব সলিউশন" -> jobSolutionExams
        else -> emptyList()
    }

    Scaffold(
        topBar = {
            TopAppBar(
                title = { Text(t("PDF জেনারেটর")) },
                navigationIcon = {
                    IconButton(onClick = { viewModel.navigateTo(MainScreen.HOME) }) {
                        Icon(Icons.AutoMirrored.Filled.ArrowBack, "Back")
                    }
                }
            )
        }
    ) { padding ->
        LazyColumn(
            modifier = Modifier
                .padding(padding)
                .fillMaxSize()
                .padding(16.dp),
            verticalArrangement = Arrangement.spacedBy(16.dp)
        ) {
            item {
                Text(t("প্রশ্নপত্র তৈরির পদ্ধতি নির্বাচন"), style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.Bold)
            }

            // ── Mode Selection Tabs ──
            item {
                SingleChoiceSegmentedButtonRow(
                    modifier = Modifier.fillMaxWidth(),
                    space = 8.dp
                ) {
                    SegmentedButton(
                        selected = selectionMode == "model",
                        onClick = { selectionMode = "model"; totalQuestions = 200f },
                        shape = SegmentedButtonDefaults.itemShape(index = 0, count = 3),
                        icon = { Icon(Icons.Default.School, null, Modifier.size(18.dp)) }
                    ) { Text(t("মডেল টেস্ট"), maxLines = 1, overflow = androidx.compose.ui.text.style.TextOverflow.Ellipsis) }
                    SegmentedButton(
                        selected = selectionMode == "exam_set",
                        onClick = { selectionMode = "exam_set"; totalQuestions = 100f },
                        shape = SegmentedButtonDefaults.itemShape(index = 1, count = 3),
                        icon = { Icon(Icons.Default.Folder, null, Modifier.size(18.dp)) }
                    ) { Text(t("এক্সাম সেট"), maxLines = 1, overflow = androidx.compose.ui.text.style.TextOverflow.Ellipsis) }
                    SegmentedButton(
                        selected = selectionMode == "custom",
                        onClick = { selectionMode = "custom"; totalQuestions = 50f },
                        shape = SegmentedButtonDefaults.itemShape(index = 2, count = 3),
                        icon = { Icon(Icons.Default.Edit, null, Modifier.size(18.dp)) }
                    ) { Text(t("কাস্টম"), maxLines = 1, overflow = androidx.compose.ui.text.style.TextOverflow.Ellipsis) }
                }
            }

            // ── Exam Info (header of the paper — all modes) ──
            item {
                Card(shape = RoundedCornerShape(16.dp)) {
                    Column(Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(12.dp)) {
                        Text(t("পরীক্ষার তথ্য"), style = MaterialTheme.typography.titleSmall, fontWeight = FontWeight.Bold)
                        OutlinedTextField(
                            value = examName,
                            onValueChange = { examName = it },
                            label = { Text(t("পরীক্ষার নাম")) },
                            placeholder = { Text(t("নমুনা প্রশ্নপত্র ও মডেল টেস্ট")) },
                            singleLine = true,
                            shape = RoundedCornerShape(12.dp),
                            modifier = Modifier.fillMaxWidth()
                        )
                        OutlinedTextField(
                            value = authority,
                            onValueChange = { authority = it },
                            label = { Text(t("পরীক্ষা পরিচালনা কর্তৃপক্ষ")) },
                            placeholder = { Text("বাংলাদেশ সরকারি কর্ম কমিশন") },
                            singleLine = true,
                            shape = RoundedCornerShape(12.dp),
                            modifier = Modifier.fillMaxWidth()
                        )
                        OutlinedTextField(
                            value = centerName,
                            onValueChange = { centerName = it },
                            label = { Text(t("কেন্দ্রের নাম")) },
                            placeholder = { Text("ঢাকা") },
                            singleLine = true,
                            shape = RoundedCornerShape(12.dp),
                            modifier = Modifier.fillMaxWidth()
                        )
                    }
                }
            }

            when (selectionMode) {
                // ═══ Model Test Mode ═══
                "model" -> {
                    item {
                        Card(
                            colors = CardDefaults.cardColors(containerColor = amoledSurface(Color(0xFFF0FDF4))),
                            shape = RoundedCornerShape(16.dp)
                        ) {
                            Column(Modifier.padding(16.dp)) {
                                Row(verticalAlignment = Alignment.CenterVertically) {
                                    Icon(Icons.Default.School, null, tint = amoledText(Color(0xFF16A34A)))
                                    Spacer(Modifier.width(8.dp))
                                    Text(t("BCS মডেল টেস্ট"), fontWeight = FontWeight.Bold, fontSize = 18.sp)
                                }
                                Spacer(Modifier.height(8.dp))
                                Text(
                                    t("বিসিএস এর আদলে ১০টি বিষয়ের সমন্বয়ে নির্ধারিত নম্বর বণ্টনে প্রশ্নপত্র তৈরি করুন।"),
                                    style = MaterialTheme.typography.bodySmall,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant
                                )
                                Spacer(Modifier.height(12.dp))
                                Row(horizontalArrangement = Arrangement.SpaceBetween, modifier = Modifier.fillMaxWidth()) {
                                    Text(t("প্রশ্ন সংখ্যা:"), style = MaterialTheme.typography.bodyMedium)
                                    Text("${totalQuestions.toInt()}" + t(" টি"), fontWeight = FontWeight.Bold)
                                }
                                Slider(
                                    value = totalQuestions,
                                    onValueChange = { totalQuestions = it },
                                    valueRange = 10f..200f,
                                    steps = 18
                                )
                                Text(t("বিষয় বন্টন:"), fontWeight = FontWeight.Medium, fontSize = 13.sp)
                                val distItems = listOf(
                                    t("বাংলা: ৩০"), t("ইংরেজি: ৩০"), t("বাংলাদেশ: ২৫"), t("আন্তর্জাতিক: ২৫"),
                                    t("বিজ্ঞান: ১৫"), t("কম্পিউটার: ১৫"), t("গণিত: ২০"), t("মানসিক: ১৫"), t("ভূগোল: ১০"), t("নৈতিকতা: ১৫")
                                )
                                Text(
                                    distItems.joinToString("  ·  "),
                                    style = MaterialTheme.typography.labelSmall,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                                    lineHeight = 18.sp
                                )
                            }
                        }
                    }
                }

                // ═══ Exam Set Mode ═══
                "exam_set" -> {
                    item {
                        Card(
                            shape = RoundedCornerShape(16.dp),
                            colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.3f))
                        ) {
                            Column(Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(12.dp)) {
                                Text(t("এক্সাম সেট নির্বাচন"), fontWeight = FontWeight.Bold)
                                
                                // Category selector
                                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                                    listOf("BCS", "প্রাইমারি", "এনটিআরসিএ", "জব সলিউশন").forEach { cat ->
                                        FilterChip(
                                            selected = selectedExamCategory == cat,
                                            onClick = { selectedExamCategory = cat; selectedExamName = null },
                                            label = { Text(cat) }
                                        )
                                    }
                                }

                                if (examSets.isEmpty()) {
                                    Text(t("কোনো এক্সাম সেট পাওয়া যায়নি"), color = MaterialTheme.colorScheme.error)
                                } else {
                                    // Exam set list
                                    Column(
                                        modifier = Modifier.height(200.dp).verticalScroll(rememberScrollState()),
                                        verticalArrangement = Arrangement.spacedBy(4.dp)
                                    ) {
                                        examSets.take(50).forEach { exam ->
                                            Surface(
                                                onClick = { selectedExamName = exam },
                                                shape = RoundedCornerShape(8.dp),
                                                color = if (selectedExamName == exam) MaterialTheme.colorScheme.primaryContainer
                                                        else MaterialTheme.colorScheme.surface,
                                                border = if (selectedExamName == exam) androidx.compose.foundation.BorderStroke(1.dp, MaterialTheme.colorScheme.primary)
                                                        else null
                                            ) {
                                                Text(
                                                    exam,
                                                    modifier = Modifier.padding(horizontal = 12.dp, vertical = 8.dp),
                                                    style = MaterialTheme.typography.bodyMedium,
                                                    fontWeight = if (selectedExamName == exam) FontWeight.Bold else FontWeight.Normal
                                                )
                                            }
                                        }
                                    }
                                    
                                    if (selectedExamName != null) {
                                        Row(horizontalArrangement = Arrangement.SpaceBetween, modifier = Modifier.fillMaxWidth()) {
                                            Text(t("প্রশ্ন সংখ্যা:"), style = MaterialTheme.typography.bodyMedium)
                                            Text("${totalQuestions.toInt()}" + t(" টি"), fontWeight = FontWeight.Bold)
                                        }
                                        Slider(
                                            value = totalQuestions,
                                            onValueChange = { totalQuestions = it },
                                            valueRange = 10f..200f,
                                            steps = 18
                                        )
                                    }
                                }
                            }
                        }
                    }
                }

                // ═══ Custom Mode (topic customizer) ═══
                "custom" -> {
                    item {
                        Card(
                            shape = RoundedCornerShape(16.dp),
                            colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.3f))
                        ) {
                            Column(Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
                                Text(t("টপিক কাস্টমাইজার"), fontWeight = FontWeight.Bold)
                                Text(
                                    t("বিষয় ও টপিক বেছে নিন এবং ওজন দিন — মোট প্রশ্ন ওজন অনুযায়ী ভাগ হবে।"),
                                    style = MaterialTheme.typography.labelSmall,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant
                                )

                                uiState.syllabusTree.forEach { subject ->
                                    val expanded = expandedSubject == subject.title
                                    Row(
                                        verticalAlignment = Alignment.CenterVertically,
                                        modifier = Modifier
                                            .fillMaxWidth()
                                            .clickable { expandedSubject = if (expanded) null else subject.title }
                                            .padding(vertical = 4.dp)
                                    ) {
                                        Icon(
                                            if (expanded) Icons.Default.ExpandLess else Icons.Default.ExpandMore,
                                            null,
                                            tint = MaterialTheme.colorScheme.onSurfaceVariant,
                                            modifier = Modifier.size(20.dp)
                                        )
                                        Spacer(Modifier.width(4.dp))
                                        Text(subject.title, fontWeight = FontWeight.SemiBold, style = MaterialTheme.typography.bodyMedium, modifier = Modifier.weight(1f))
                                        val subjectWeight = topicPicks.filter { it.path == listOf(subject.title) }.sumOf { it.weight }
                                        if (subjectWeight > 0) {
                                            Text("$subjectWeight", fontWeight = FontWeight.Bold, color = MaterialTheme.colorScheme.primary, style = MaterialTheme.typography.labelMedium)
                                        }
                                    }
                                    if (expanded) {
                                        val subjectNode = uiState.syllabusTree.find { it.title == subject.title }
                                        // Breadcrumb-label → full syllabus path (subject → category → topic),
                                        // matching how getQuestionsForPdf resolves descendant DB topics.
                                        val topicOptions: List<Pair<String, List<String>>> =
                                            listOf(t("সব টপিক (পুরো বিষয়)") to listOf(subject.title)) +
                                            (subjectNode?.children.orEmpty().flatMap { category ->
                                                if (category.isTopic) {
                                                    listOf(category.title to listOf(category.title))
                                                } else {
                                                    (category.children ?: emptyList()).map { topic ->
                                                        ("${category.title} > ${topic.title}") to listOf(category.title, topic.title)
                                                    }
                                                }
                                            })

                                        topicOptions.forEach { (label, path) ->
                                            val pick = topicPicks.find { it.path == path }
                                            Row(verticalAlignment = Alignment.CenterVertically) {
                                                Checkbox(
                                                    checked = pick != null,
                                                    onCheckedChange = { checked ->
                                                        topicPicks = if (checked) {
                                                            topicPicks + TopicPick(path, 1)
                                                        } else {
                                                            topicPicks.filterNot { it.path == path }
                                                        }
                                                    },
                                                    modifier = Modifier.size(36.dp)
                                                )
                                                Text(
                                                    label,
                                                    style = MaterialTheme.typography.bodySmall,
                                                    maxLines = 1,
                                                    overflow = androidx.compose.ui.text.style.TextOverflow.Ellipsis,
                                                    modifier = Modifier.weight(1f)
                                                )
                                                if (pick != null) {
                                                    IconButton(
                                                        onClick = {
                                                            topicPicks = topicPicks.map {
                                                                if (it.path == path) it.copy(weight = (it.weight - 1).coerceAtLeast(1)) else it
                                                            }
                                                        },
                                                        modifier = Modifier.size(30.dp)
                                                    ) { Icon(Icons.Default.Remove, null, Modifier.size(16.dp)) }
                                                    Text(
                                                        "${pick.weight}",
                                                        fontWeight = FontWeight.Bold,
                                                        style = MaterialTheme.typography.bodyMedium,
                                                        modifier = Modifier.width(22.dp),
                                                        textAlign = androidx.compose.ui.text.style.TextAlign.Center
                                                    )
                                                    IconButton(
                                                        onClick = {
                                                            topicPicks = topicPicks.map {
                                                                if (it.path == path) it.copy(weight = (it.weight + 1).coerceAtMost(10)) else it
                                                            }
                                                        },
                                                        modifier = Modifier.size(30.dp)
                                                    ) { Icon(Icons.Default.Add, null, Modifier.size(16.dp)) }
                                                }
                                            }
                                        }
                                    }
                                }

                                HorizontalDivider()

                                Row(horizontalArrangement = Arrangement.SpaceBetween, modifier = Modifier.fillMaxWidth()) {
                                    Text(t("প্রশ্ন সংখ্যা:"), style = MaterialTheme.typography.bodyMedium)
                                    Text("${totalQuestions.toInt()}" + t(" টি"), fontWeight = FontWeight.Bold)
                                }
                                Slider(
                                    value = totalQuestions,
                                    onValueChange = { totalQuestions = it },
                                    valueRange = 10f..200f,
                                    steps = 18
                                )
                            }
                        }
                    }
                }
            }

            // ── PDF Settings ──
            item {
                Card(modifier = Modifier.fillMaxWidth()) {
                    Column(Modifier.padding(16.dp)) {
                        Text(t("PDF সেটিংস"), style = MaterialTheme.typography.titleSmall, fontWeight = FontWeight.Bold)
                        Spacer(Modifier.height(8.dp))
                        
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            Text(t("কলাম: "), modifier = Modifier.weight(1f))
                            Row(verticalAlignment = Alignment.CenterVertically) {
                                RadioButton(selected = !isTwoColumn, onClick = { isTwoColumn = false })
                                Text(t("১টি"))
                                Spacer(Modifier.width(8.dp))
                                RadioButton(selected = isTwoColumn, onClick = { isTwoColumn = true })
                                Text(t("২টি"))
                            }
                        }
                        
                        HorizontalDivider(Modifier.padding(vertical = 8.dp))
                        
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            Text(t("সেট সংখ্যা: "), modifier = Modifier.weight(1f))
                            Text("${setCount.toInt()}", fontWeight = FontWeight.Bold)
                        }
                        Slider(
                            value = setCount,
                            onValueChange = { setCount = it },
                            valueRange = 1f..6f,
                            steps = 4
                        )
                        Text(
                            t("একাধিক সেটে প্রশ্ন আলাদাভাবে সাজানো হবে — প্রতিটি সেটের শিরোনামে সেট নম্বর থাকবে।"),
                            style = MaterialTheme.typography.labelSmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                        
                        HorizontalDivider(Modifier.padding(vertical = 8.dp))
                        
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            Text(t("ওয়াটারমার্ক: "), modifier = Modifier.weight(1f))
                            Switch(checked = showWatermark, onCheckedChange = { showWatermark = it })
                        }

                        if (showWatermark) {
                            Spacer(Modifier.height(6.dp))
                            Row(
                                verticalAlignment = Alignment.CenterVertically,
                                modifier = Modifier.fillMaxWidth().clickable { watermarkExpanded = !watermarkExpanded }
                            ) {
                                Text(
                                    t("ওয়াটারমার্ক কাস্টমাইজ"),
                                    style = MaterialTheme.typography.labelMedium,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                                    modifier = Modifier.weight(1f)
                                )
                                Icon(
                                    if (watermarkExpanded) Icons.Default.ExpandLess else Icons.Default.ExpandMore,
                                    contentDescription = null,
                                    tint = MaterialTheme.colorScheme.onSurfaceVariant
                                )
                            }
                            AnimatedVisibility(visible = watermarkExpanded) {
                                Column {
                                    Spacer(Modifier.height(10.dp))
                            Text(t("ওয়াটারমার্ক টাইপ:"), style = MaterialTheme.typography.labelMedium, color = MaterialTheme.colorScheme.onSurfaceVariant)
                            Spacer(Modifier.height(6.dp))
                            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                                FilterChip(
                                    selected = watermarkMode == "text",
                                    onClick = {
                                        watermarkMode = "text"
                                        viewModel.updateSettings(uiState.userSettings.copy(watermarkType = "text"))
                                    },
                                    label = { Text(t("টেক্সট"), maxLines = 1, overflow = androidx.compose.ui.text.style.TextOverflow.Ellipsis) },
                                    modifier = Modifier.weight(1f)
                                )
                                FilterChip(
                                    selected = watermarkMode == "icon",
                                    onClick = {
                                        watermarkMode = "icon"
                                        viewModel.updateSettings(uiState.userSettings.copy(watermarkType = "icon"))
                                    },
                                    label = { Text(t("অ্যাপ আইকন"), maxLines = 1, overflow = androidx.compose.ui.text.style.TextOverflow.Ellipsis) },
                                    modifier = Modifier.weight(1f)
                                )
                                FilterChip(
                                    selected = watermarkMode == "custom",
                                    onClick = {
                                        watermarkMode = "custom"
                                        viewModel.updateSettings(uiState.userSettings.copy(watermarkType = "custom"))
                                    },
                                    label = { Text(t("কাস্টম টেক্সট"), maxLines = 1, overflow = androidx.compose.ui.text.style.TextOverflow.Ellipsis) },
                                    modifier = Modifier.weight(1f)
                                )
                            }
                            if (watermarkMode == "custom") {
                                Spacer(Modifier.height(8.dp))
                                OutlinedTextField(
                                    value = customWatermarkText,
                                    onValueChange = {
                                        customWatermarkText = it
                                        viewModel.updateSettings(uiState.userSettings.copy(customWatermarkText = it))
                                    },
                                    label = { Text(t("ওয়াটারমার্ক টেক্সট লিখুন")) },
                                    placeholder = { Text("BCS GURU") },
                                    singleLine = true,
                                    modifier = Modifier.fillMaxWidth(),
                                    shape = RoundedCornerShape(12.dp)
                                )
                            }

                            // ── Watermark tuning: angle / opacity / size ──
                            Spacer(Modifier.height(12.dp))
                            Row(horizontalArrangement = Arrangement.SpaceBetween, modifier = Modifier.fillMaxWidth()) {
                                Text(t("কোণ:"), style = MaterialTheme.typography.bodyMedium)
                                Text("${watermarkAngle.roundToInt()}°", fontWeight = FontWeight.Bold, style = MaterialTheme.typography.bodyMedium)
                            }
                            Slider(
                                value = watermarkAngle,
                                onValueChange = {
                                    watermarkAngle = it
                                    viewModel.updateSettings(uiState.userSettings.copy(watermarkAngle = it))
                                },
                                valueRange = -90f..90f,
                                steps = 179
                            )
                            Row(horizontalArrangement = Arrangement.SpaceBetween, modifier = Modifier.fillMaxWidth()) {
                                Text(t("অস্বচ্ছতা:"), style = MaterialTheme.typography.bodyMedium)
                                Text("${(watermarkOpacity * 100).roundToInt()}%", fontWeight = FontWeight.Bold, style = MaterialTheme.typography.bodyMedium)
                            }
                            Slider(
                                value = watermarkOpacity,
                                onValueChange = {
                                    watermarkOpacity = it
                                    viewModel.updateSettings(uiState.userSettings.copy(watermarkOpacity = it))
                                },
                                valueRange = 0.02f..0.40f,
                                steps = 37
                            )
                            Row(horizontalArrangement = Arrangement.SpaceBetween, modifier = Modifier.fillMaxWidth()) {
                                Text(t("আকার:"), style = MaterialTheme.typography.bodyMedium)
                                Text("${watermarkSize.roundToInt()}px", fontWeight = FontWeight.Bold, style = MaterialTheme.typography.bodyMedium)
                            }
                            Slider(
                                value = watermarkSize,
                                onValueChange = {
                                    watermarkSize = it
                                    viewModel.updateSettings(uiState.userSettings.copy(watermarkSize = it))
                                },
                                valueRange = 40f..200f,
                                steps = 159
                            )
                                }
                            }
                        }
                    }
                }
            }

            // ── Live Paper Summary ──
            item {
                val modeLabel = when (selectionMode) {
                    "model" -> t("মডেল টেস্ট")
                    "exam_set" -> t("এক্সাম সেট")
                    else -> t("কাস্টম")
                }
                val selectionSummary = when (selectionMode) {
                    "exam_set" -> selectedExamName ?: t("কোনো এক্সাম সেট পাওয়া যায়নি")
                    "custom" -> "${topicPicks.size} ${t("টি টপিক")}"
                    else -> t("BCS মডেল টেস্ট")
                }
                Card(
                    modifier = Modifier.fillMaxWidth(),
                    shape = RoundedCornerShape(16.dp),
                    colors = CardDefaults.cardColors(
                        containerColor = MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.35f)
                    )
                ) {
                    Column(Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            Icon(Icons.Default.Summarize, null, tint = MaterialTheme.colorScheme.primary, modifier = Modifier.size(20.dp))
                            Spacer(Modifier.width(8.dp))
                            Text(t("পেপার সারাংশ"), style = MaterialTheme.typography.titleSmall, fontWeight = FontWeight.Bold)
                        }
                        Row(horizontalArrangement = Arrangement.SpaceBetween, modifier = Modifier.fillMaxWidth()) {
                            Text(t("পদ্ধতি"), style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                            Text(modeLabel, style = MaterialTheme.typography.bodySmall, fontWeight = FontWeight.SemiBold)
                        }
                        if (selectionSummary.isNotBlank()) {
                            Row(horizontalArrangement = Arrangement.SpaceBetween, modifier = Modifier.fillMaxWidth()) {
                                Text(t("নির্বাচন"), style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                                Text(selectionSummary, style = MaterialTheme.typography.bodySmall, fontWeight = FontWeight.SemiBold, maxLines = 1, overflow = androidx.compose.ui.text.style.TextOverflow.Ellipsis, modifier = Modifier.weight(1f, fill = false))
                            }
                        }
                        Row(horizontalArrangement = Arrangement.SpaceBetween, modifier = Modifier.fillMaxWidth()) {
                            Text(t("প্রশ্ন"), style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                            Text("${totalQuestions.toInt()}" + t(" টি") + " · " + (if (isTwoColumn) t("২ কলাম") else t("১ কলাম")), style = MaterialTheme.typography.bodySmall, fontWeight = FontWeight.SemiBold)
                        }
                        if (examName.isNotBlank()) {
                            Row(horizontalArrangement = Arrangement.SpaceBetween, modifier = Modifier.fillMaxWidth()) {
                                Text(t("পরীক্ষা"), style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                                Text(examName, style = MaterialTheme.typography.bodySmall, fontWeight = FontWeight.SemiBold, maxLines = 1, overflow = androidx.compose.ui.text.style.TextOverflow.Ellipsis, textAlign = androidx.compose.ui.text.style.TextAlign.End, modifier = Modifier.weight(1f, fill = false))
                            }
                        }
                        if (setCount.toInt() > 1) {
                            Row(horizontalArrangement = Arrangement.SpaceBetween, modifier = Modifier.fillMaxWidth()) {
                                Text(t("সেট"), style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                                Text("${setCount.toInt()}", style = MaterialTheme.typography.bodySmall, fontWeight = FontWeight.SemiBold)
                            }
                        }
                        Row(horizontalArrangement = Arrangement.SpaceBetween, modifier = Modifier.fillMaxWidth()) {
                            Text(t("ওয়াটারমার্ক"), style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                            Text(
                                if (!showWatermark) t("অফ") else {
                                    val typeLabel = when (watermarkMode) {
                                        "icon" -> t("অ্যাপ আইকন")
                                        "custom" -> t("কাস্টম টেক্সট")
                                        else -> t("টেক্সট")
                                    }
                                    "$typeLabel · ${watermarkAngle.roundToInt()}° · ${(watermarkOpacity * 100).roundToInt()}% · ${watermarkSize.roundToInt()}px"
                                },
                                style = MaterialTheme.typography.bodySmall,
                                fontWeight = FontWeight.SemiBold,
                                maxLines = 1,
                                overflow = androidx.compose.ui.text.style.TextOverflow.Ellipsis,
                                textAlign = androidx.compose.ui.text.style.TextAlign.End,
                                modifier = Modifier.weight(1f, fill = false)
                            )
                        }
                    }
                }
            }

            // ── Generate Button ──
            item {
                val scope = rememberCoroutineScope()
                var isGenerating by remember { mutableStateOf(false) }

                if (isGenerating) {
                    Row(
                        modifier = Modifier.fillMaxWidth().height(64.dp),
                        horizontalArrangement = Arrangement.Center,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        CircularProgressIndicator()
                        Spacer(Modifier.width(16.dp))
                        Text(t("প্রশ্নপত্র তৈরি হচ্ছে..."))
                    }
                } else {
                    val isEnabled = when (selectionMode) {
                        "model" -> true
                        "exam_set" -> selectedExamName != null
                        "custom" -> topicPicks.isNotEmpty()
                        else -> false
                    }

                    Button(
                        onClick = {
                            isGenerating = true
                            scope.launch(Dispatchers.Default) {
                                fun fetchQuestions(): List<Question> = when (selectionMode) {
                                    "model" -> viewModel.getQuestionsForPdf(mode = "model", total = totalQuestions.toInt())
                                    "exam_set" -> {
                                        if (selectedExamName != null) {
                                            viewModel.getQuestionsForPdf(
                                                mode = "exam_set",
                                                category = selectedExamCategory,
                                                examName = selectedExamName,
                                                total = totalQuestions.toInt()
                                            )
                                        } else {
                                            emptyList()
                                        }
                                    }
                                    "custom" -> {
                                        val filters = topicPicks.map { it.path to it.weight.toFloat() }
                                        if (filters.isNotEmpty()) {
                                            viewModel.getQuestionsForPdf(
                                                mode = "custom",
                                                filters = filters,
                                                total = totalQuestions.toInt()
                                            )
                                        } else emptyList()
                                    }
                                    else -> emptyList()
                                }

                                val isEnglish = uiState.userSettings.language == "English"
                                val setCountInt = setCount.toInt()
                                // Each set re-samples questions → differently-arranged paper per set.
                                val sets = (1..setCountInt).map { setIdx ->
                                    val label = if (setCountInt > 1) setLabel(setIdx, isEnglish) else ""
                                    label to fetchQuestions()
                                }
                                val nonEmpty = sets.filter { it.second.isNotEmpty() }

                                if (nonEmpty.isNotEmpty()) {
                                    val html = if (nonEmpty.size == 1) {
                                        PdfHtmlGenerator.generateHtml(
                                            questions = nonEmpty[0].second,
                                            isTwoColumn = isTwoColumn,
                                            showWatermark = showWatermark,
                                            watermarkMode = watermarkMode,
                                            customWatermarkText = customWatermarkText,
                                            watermarkAngle = watermarkAngle,
                                            watermarkOpacity = watermarkOpacity,
                                            watermarkSize = watermarkSize,
                                            context = context,
                                            fontFamilyKey = uiState.userSettings.fontFamily,
                                            fontScale = isr.offlineproject.bcsguru.ui.theme.AppFonts.fontSizeScaleByKey(
                                                uiState.userSettings.fontSize ?: "default"
                                            ),
                                            isEnglish = isEnglish,
                                            examName = examName,
                                            authority = authority,
                                            centerName = centerName,
                                            setLabel = nonEmpty[0].first
                                        )
                                    } else {
                                        PdfHtmlGenerator.generateHtmlForSets(
                                            sets = nonEmpty,
                                            isTwoColumn = isTwoColumn,
                                            showWatermark = showWatermark,
                                            watermarkMode = watermarkMode,
                                            customWatermarkText = customWatermarkText,
                                            watermarkAngle = watermarkAngle,
                                            watermarkOpacity = watermarkOpacity,
                                            watermarkSize = watermarkSize,
                                            context = context,
                                            fontFamilyKey = uiState.userSettings.fontFamily,
                                            fontScale = isr.offlineproject.bcsguru.ui.theme.AppFonts.fontSizeScaleByKey(
                                                uiState.userSettings.fontSize ?: "default"
                                            ),
                                            isEnglish = isEnglish,
                                            examName = examName,
                                            authority = authority,
                                            centerName = centerName
                                        )
                                    }
                                    withContext(Dispatchers.Main) {
                                        htmlContent = html
                                        isGenerating = false
                                    }
                                } else {
                                    withContext(Dispatchers.Main) {
                                        Toast.makeText(context, "কোনো প্রশ্ন পাওয়া যায়নি!", Toast.LENGTH_SHORT).show()
                                        isGenerating = false
                                    }
                                }
                            }
                        },
                        modifier = Modifier.fillMaxWidth().height(64.dp),
                        enabled = isEnabled,
                        shape = RoundedCornerShape(12.dp),
                        colors = ButtonDefaults.buttonColors(containerColor = amoledAccent(Color(0xFFE11D48)))
                    ) {
                        Icon(Icons.Default.PictureAsPdf, null)
                        Spacer(Modifier.width(12.dp))
                        Text(t("PDF প্রিভিউ দেখুন ও সেভ করুন"), style = MaterialTheme.typography.titleMedium)
                    }
                }
            }
        }
    }

    // Preview dialog
    val content = htmlContent
    if (content != null) {
        PdfPreviewDialog(
            htmlContent = content,
            onDismiss = { htmlContent = null },
            onPrint = { webView ->
                printWebView(context, webView)
            }
        )
    }
}

@Composable
fun DropdownSelector(label: String, options: List<String>, selected: String?, onSelect: (String) -> Unit) {
    var expanded by remember { mutableStateOf(false) }
    Box(modifier = Modifier.fillMaxWidth()) {
        OutlinedTextField(
            value = selected ?: "",
            onValueChange = {},
            label = { Text(label) },
            readOnly = true,
            modifier = Modifier.fillMaxWidth(),
            shape = RoundedCornerShape(12.dp),
            trailingIcon = {
                IconButton(onClick = { expanded = true }) {
                    Icon(if (expanded) Icons.Default.ArrowDropUp else Icons.Default.ArrowDropDown, null)
                }
            }
        )
        DropdownMenu(expanded = expanded, onDismissRequest = { expanded = false }, modifier = Modifier.fillMaxWidth(0.9f)) {
            options.forEach { option ->
                DropdownMenuItem(
                    text = { Text(option) },
                    onClick = {
                        onSelect(option)
                        expanded = false
                    }
                )
            }
        }
    }
}

/** One checked topic in the custom-mode topic customizer: full syllabus path + weight. */
private data class TopicPick(val path: List<String>, val weight: Int)

/** সেট label for a 1-based set index (Bangla letters ক-চ / English A-F). */
private fun setLabel(index: Int, isEnglish: Boolean): String {
    val letters = if (isEnglish) listOf("A", "B", "C", "D", "E", "F") else listOf("ক", "খ", "গ", "ঘ", "ঙ", "চ")
    return (if (isEnglish) "Set: " else "সেট: ") + letters.getOrElse(index - 1) { (index - 1).toString() }
}

fun createPdfFile(
    context: Context,
    questions: List<Question>,
    isTwoColumn: Boolean,
    showWatermark: Boolean,
    watermarkMode: String = "text",
    customWatermarkText: String = "",
    watermarkAngle: Float = -45f,
    watermarkOpacity: Float = 0.04f,
    watermarkSize: Float = 100f
): File? {
    val pdfDocument = PdfDocument()
    val pageWidth = 595
    val pageHeight = 842
    val margin = 40f
    val availableWidth = pageWidth - (margin * 2)
    val columnGap = 20f
    val columnWidth = if (isTwoColumn) (availableWidth - columnGap) / 2 else availableWidth
    
    val titlePaint = TextPaint().apply {
        textSize = 18f; color = AndroidColor.BLACK; isFakeBoldText = true; isAntiAlias = true
        textAlign = Paint.Align.CENTER
    }
    val subtitlePaint = TextPaint().apply {
        textSize = 11f; color = AndroidColor.DKGRAY; isAntiAlias = true; textAlign = Paint.Align.CENTER
    }
    val questionPaint = TextPaint().apply {
        textSize = 10f; color = AndroidColor.BLACK; isAntiAlias = true
    }
    val optionPaint = TextPaint().apply {
        textSize = 10f; color = AndroidColor.BLACK; isAntiAlias = true
    }
    val watermarkPaint = TextPaint().apply {
        textSize = watermarkSize * 0.6f
        // Alpha derives from the opacity slider so all modes honor the tuning.
        color = AndroidColor.argb((watermarkOpacity * 255).roundToInt().coerceIn(0, 255), 0, 0, 0)
        isFakeBoldText = true
        isAntiAlias = true
        textAlign = Paint.Align.CENTER
    }
    val footerPaint = TextPaint().apply {
        textSize = 9f; color = AndroidColor.GRAY; isAntiAlias = true; textAlign = Paint.Align.CENTER
    }
    val linePaint = Paint().apply { color = AndroidColor.LTGRAY; strokeWidth = 1f }

    var pageNumber = 1
    var pageInfo = PdfDocument.PageInfo.Builder(pageWidth, pageHeight, pageNumber).create()
    var page = pdfDocument.startPage(pageInfo)
    var canvas = page.canvas
    var currentColumn = 0
    var yPos = margin

    fun startNewPage() {
        pdfDocument.finishPage(page)
        pageNumber++
        pageInfo = PdfDocument.PageInfo.Builder(pageWidth, pageHeight, pageNumber).create()
        page = pdfDocument.startPage(pageInfo)
        canvas = page.canvas
        yPos = margin
        currentColumn = 0
    }

    fun drawPageExtras() {
        if (showWatermark) {
            canvas.save()
            canvas.rotate(watermarkAngle, pageWidth / 2f, pageHeight / 2f)
            when (watermarkMode) {
                "icon" -> {
                    // Vector logo — resolution-independent, so the watermark stays
                    // crisp at any size (the old 512px raster pixelated when scaled).
                    val icon = try {
                        context.getDrawable(isr.offlineproject.bcsguru.R.drawable.ic_app_logo_vector)
                    } catch (e: Exception) { null }
                    if (icon != null) {
                        val size = watermarkSize.toInt()
                        // Icons historically render ~2.5x stronger than text (10% vs 4%).
                        icon.alpha = (watermarkOpacity * 2.5f * 255).roundToInt().coerceIn(0, 255)
                        val cx = (pageWidth / 2f).roundToInt()
                        val cy = (pageHeight / 2f).roundToInt()
                        icon.setBounds(cx - size / 2, cy - size / 2, cx + size / 2, cy + size / 2)
                        icon.draw(canvas)
                    } else {
                        canvas.drawText("BCS GURU", pageWidth / 2f, pageHeight / 2f, watermarkPaint)
                    }
                }
                "custom" -> {
                    val text = customWatermarkText.trim().ifBlank { "BCS GURU" }
                    canvas.drawText(text, pageWidth / 2f, pageHeight / 2f, watermarkPaint)
                }
                else -> canvas.drawText("BCS GURU", pageWidth / 2f, pageHeight / 2f, watermarkPaint)
            }
            canvas.restore()
        }
        canvas.drawText("Page $pageNumber", pageWidth / 2f, pageHeight - margin / 2, footerPaint)
        if (isTwoColumn) {
            val midX = margin + columnWidth + (columnGap / 2)
            canvas.drawLine(midX, margin, midX, pageHeight - margin, linePaint)
        }
    }

    drawPageExtras()
    canvas.drawText("BCS GURU", pageWidth / 2f, yPos + 15, titlePaint)
    yPos += 30
    val subjectText = if (questions.isNotEmpty()) questions.first().subject else "General"
    canvas.drawText("Subject: $subjectText", pageWidth / 2f, yPos, subtitlePaint)
    yPos += 12
    canvas.drawText("Time: ${questions.size} Min   |   Marks: ${questions.size}", pageWidth / 2f, yPos, subtitlePaint)
    yPos += 15
    canvas.drawLine(margin, yPos, pageWidth - margin, yPos, linePaint)
    yPos += 15
    val columnStartY = yPos

    questions.forEachIndexed { qIndex, q ->
        val qText = "${qIndex + 1}. ${q.question}"
        val qLayout = StaticLayout.Builder.obtain(qText, 0, qText.length, questionPaint, columnWidth.toInt())
            .setAlignment(Layout.Alignment.ALIGN_NORMAL).setLineSpacing(1f, 1f).build()
        val optionLayouts = q.options.mapIndexed { opIndex, option ->
            val label = when(opIndex) { 0 -> "(ক) "; 1 -> "(খ) "; 2 -> "(গ) "; 3 -> "(ঘ) "; else -> " - " }
            val opText = "$label $option"
            val opColWidth = if (columnWidth > 200) (columnWidth / 2 - 5).toInt() else columnWidth.toInt()
            StaticLayout.Builder.obtain(opText, 0, opText.length, optionPaint, opColWidth)
                .setAlignment(Layout.Alignment.ALIGN_NORMAL).build()
        }
        val qHeight = qLayout.height
        val optionsHeight = if (columnWidth > 200) {
            val maxRow1 = maxOf(optionLayouts.getOrNull(0)?.height ?: 0, optionLayouts.getOrNull(1)?.height ?: 0)
            val maxRow2 = maxOf(optionLayouts.getOrNull(2)?.height ?: 0, optionLayouts.getOrNull(3)?.height ?: 0)
            maxRow1 + (if (optionLayouts.size > 2) maxRow2 + 3f else 0f) + 5f
        } else {
            optionLayouts.sumOf { it.height } + (optionLayouts.size * 3f) + 5f
        }
        val totalBlockHeight = qHeight + optionsHeight + 10f

        if (yPos + totalBlockHeight > pageHeight - margin - 20) {
            if (!isTwoColumn) {
                startNewPage()
                drawPageExtras()
            } else if (currentColumn == 0) {
                currentColumn = 1
                yPos = if (pageNumber == 1) columnStartY else margin
            } else {
                startNewPage()
                drawPageExtras()
            }
        }

        val xPos = if (currentColumn == 0) margin else margin + columnWidth + columnGap
        canvas.save()
        canvas.translate(xPos, yPos)
        qLayout.draw(canvas)
        canvas.restore()
        yPos += qLayout.height + 3f

        if (columnWidth > 200) {
            val subColWidth = columnWidth / 2
            val maxRow1 = maxOf(optionLayouts.getOrNull(0)?.height ?: 0, optionLayouts.getOrNull(1)?.height ?: 0)
            optionLayouts.forEachIndexed { index, layout ->
                val row = index / 2
                val col = index % 2
                val opX = xPos + (col * subColWidth)
                val opY = yPos + if (row == 0) 0f else maxRow1 + 3f
                canvas.save()
                canvas.translate(opX, opY)
                layout.draw(canvas)
                canvas.restore()
            }
        } else {
            optionLayouts.forEach { layout ->
                canvas.save()
                canvas.translate(xPos, yPos)
                layout.draw(canvas)
                canvas.restore()
                yPos += layout.height + 2f
            }
        }
        yPos += optionsHeight + 8f
        if (columnWidth <= 200) yPos -= (optionLayouts.size * 2f + 5f)
        yPos += 5f
    }

    pdfDocument.finishPage(page)
    val fileName = "BCS_Guru_Questions_${System.currentTimeMillis()}.pdf"
    val file = File(context.cacheDir, fileName)
    return try {
        pdfDocument.writeTo(FileOutputStream(file))
        pdfDocument.close()
        file
    } catch (e: Exception) {
        e.printStackTrace()
        pdfDocument.close()
        null
    }
}

fun sharePdf(context: Context, file: File) {
    val uri = FileProvider.getUriForFile(context, "${context.packageName}.provider", file)
    val intent = Intent(Intent.ACTION_SEND).apply {
        type = "application/pdf"
        putExtra(Intent.EXTRA_STREAM, uri)
        addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION)
    }
    context.startActivity(Intent.createChooser(intent, "Share PDF"))
}

@Composable
fun PdfPreviewDialog(
    htmlContent: String,
    onDismiss: () -> Unit,
    onPrint: (WebView) -> Unit
) {
    var webView: WebView? by remember { mutableStateOf(null) }

    androidx.compose.ui.window.Dialog(
        onDismissRequest = onDismiss,
        properties = androidx.compose.ui.window.DialogProperties(usePlatformDefaultWidth = false)
    ) {
        Card(
            modifier = Modifier.fillMaxSize().padding(16.dp),
            shape = RoundedCornerShape(16.dp)
        ) {
            Column(Modifier.fillMaxSize()) {
                Row(
                    modifier = Modifier.fillMaxWidth().padding(8.dp),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text(t("PDF প্রিভিউ"), style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.Bold)
                    IconButton(onClick = onDismiss) {
                        Icon(Icons.Default.Close, contentDescription = "Close")
                    }
                }
                HorizontalDivider()
                AndroidView(
                    modifier = Modifier.weight(1f).fillMaxWidth(),
                    factory = { ctx ->
                        WebView(ctx).apply {
                            settings.javaScriptEnabled = true
                            settings.domStorageEnabled = true
                            settings.loadWithOverviewMode = true
                            settings.useWideViewPort = true
                            settings.builtInZoomControls = true
                            settings.displayZoomControls = false
                            webViewClient = object : android.webkit.WebViewClient() {
                                override fun onPageFinished(view: WebView?, url: String?) {
                                    super.onPageFinished(view, url)
                                    webView = view
                                }
                            }
                            loadDataWithBaseURL(null, htmlContent, "text/html", "utf-8", null)
                        }
                    }
                )
                HorizontalDivider()
                Button(
                    onClick = { webView?.let { onPrint(it) } },
                    modifier = Modifier.fillMaxWidth().padding(16.dp),
                    colors = ButtonDefaults.buttonColors(containerColor = amoledAccent(Color(0xFFE11D48)))
                ) {
                    Icon(Icons.Default.Print, null)
                    Spacer(Modifier.width(8.dp))
                    Text(t("সেভ করুন (Save as PDF)"))
                }
            }
        }
    }
}

private fun printWebView(context: Context, webView: WebView) {
    val printManager = context.getSystemService(Context.PRINT_SERVICE) as? android.print.PrintManager
    val printAdapter = webView.createPrintDocumentAdapter("BCS_Guru_Question_Paper")
    val printAttributes = android.print.PrintAttributes.Builder()
        .setMediaSize(android.print.PrintAttributes.MediaSize.ISO_A4)
        .setMinMargins(android.print.PrintAttributes.Margins.NO_MARGINS)
        .build()
    printManager?.print("BCS Guru Question Paper", printAdapter, printAttributes)
}
