package isr.offlineproject.bcsguru.ui.screens

import android.content.Context
import android.content.Intent
import android.graphics.Bitmap
import android.graphics.Canvas
import android.graphics.Color as AndroidColor
import android.graphics.Paint
import android.graphics.Path
import android.graphics.pdf.PdfDocument
import android.net.Uri
import android.text.Layout
import android.text.StaticLayout
import android.text.TextPaint
import android.widget.Toast
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.filled.*
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.core.content.FileProvider
import com.google.zxing.BarcodeFormat
import com.google.zxing.qrcode.QRCodeWriter
import isr.offlineproject.bcsguru.data.OmrGeneratorPrefs
import isr.offlineproject.bcsguru.omr.OmrSheetSpec
import isr.offlineproject.bcsguru.service.StudyPlanEngine.bn
import isr.offlineproject.bcsguru.ui.theme.amoledAccent
import isr.offlineproject.bcsguru.ui.theme.amoledSurface
import isr.offlineproject.bcsguru.ui.theme.t
import isr.offlineproject.bcsguru.viewmodel.MainScreen
import isr.offlineproject.bcsguru.viewmodel.QuestionViewModel
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import java.io.File
import java.io.FileOutputStream
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun OmrPdfGeneratorScreen(viewModel: QuestionViewModel) {
    val context = LocalContext.current
    val scope = rememberCoroutineScope()

    // Hoisted translation — t() is @Composable and can't be called from a coroutine.
    val strCreateFailed = t("PDF তৈরি করা যায়নি!")

    // Restore the last-used config (exam meta + batch counts) so re-generating
    // a batch reproduces the previous run — every change is persisted back.
    val saved = remember { OmrGeneratorPrefs.load(context.applicationContext) }
    var examName by remember { mutableStateOf(saved.examName.ifBlank { "৪৬তম বিসিএস প্রিলিমিনারি টেস্ট [Sample]" }) }
    var authority by remember { mutableStateOf(saved.authority.ifBlank { "বাংলাদেশ সরকারি কর্ম কমিশন" }) }
    var centerName by remember { mutableStateOf(saved.centerName.ifBlank { "ঢাকা" }) }
    // Questions per page snaps to QPP_STEPS (5, then every 10 up to 200).
    var qppIndex by remember {
        mutableStateOf(
            QPP_STEPS.indices.minBy { kotlin.math.abs(QPP_STEPS[it] - saved.questionsPerPage.coerceIn(5, OmrSheetSpec.MAX_QUESTIONS_PER_PAGE)) }
        )
    }
    var pagesPerStudent by remember {
        mutableStateOf(saved.pagesPerStudent.coerceIn(1, OmrSheetSpec.MAX_PAGES_PER_STUDENT).toFloat())
    }
    var studentCount by remember {
        mutableStateOf(saved.studentCount.coerceIn(1, OmrSheetSpec.MAX_STUDENTS).toFloat())
    }
    // Registration & Roll number grid widths: 3..12 digit columns independently.
    var regDigits by remember { mutableStateOf(saved.regDigits.coerceIn(OmrSheetSpec.MIN_ID_DIGITS, OmrSheetSpec.MAX_ID_DIGITS)) }
    var rollDigits by remember { mutableStateOf(saved.rollDigits.coerceIn(OmrSheetSpec.MIN_ID_DIGITS, OmrSheetSpec.MAX_ID_DIGITS)) }
    // Answer grid layout: columnar (5 columns x 40 rows) or linear (single column).
    var linearGrid by remember { mutableStateOf(saved.linearGrid) }
    var selectedThemeIndex by rememberSaveable { mutableIntStateOf(0) }
    val selectedTheme = OmrSheetTheme.entries[selectedThemeIndex.coerceIn(0, OmrSheetTheme.entries.lastIndex)]
    var showStudentSignature by rememberSaveable { mutableStateOf(true) }
    var showInvigilatorSignature by rememberSaveable { mutableStateOf(true) }
    var isGenerating by remember { mutableStateOf(false) }
    var generatedFile by remember { mutableStateOf<File?>(null) }

    val qpp = QPP_STEPS[qppIndex]
    val pages = pagesPerStudent.toInt()
    val students = studentCount.toInt()
    val totalPages = students * pages
    val tooBig = totalPages > 2000

    // Persist the whole config whenever any input changes.
    LaunchedEffect(examName, authority, centerName, qpp, pagesPerStudent, studentCount, regDigits, rollDigits, linearGrid) {
        OmrGeneratorPrefs.save(
            context = context.applicationContext,
            examName = examName,
            authority = authority,
            centerName = centerName,
            questionsPerPage = qpp,
            pagesPerStudent = pages,
            studentCount = students,
            regDigits = regDigits,
            rollDigits = rollDigits,
            linearGrid = linearGrid
        )
    }

    // True once a batch has been generated (this session or a previous one) —
    // unlocks the one-tap "regenerate last batch" action.
    var hasGeneratedBatch by remember { mutableStateOf(saved.generatedOnce) }

    // Shared by the main generate button and the one-tap regenerate action —
    // both use the current (restored) config, so no form interaction needed.
    fun startGeneration() {
        isGenerating = true
        scope.launch(Dispatchers.Default) {
            val file = createOmrPdfFile(
                context = context,
                examName = examName.trim().ifBlank { "৪৬তম বিসিএস প্রিলিমিনারি টেস্ট [Sample]" },
                authority = authority.trim().ifBlank { "বাংলাদেশ সরকারি কর্ম কমিশন" },
                centerName = centerName.trim().ifBlank { "ঢাকা" },
                questionsPerPage = qpp,
                pagesPerStudent = pages,
                studentCount = students,
                regDigits = regDigits,
                rollDigits = rollDigits,
                linear = linearGrid,
                theme = selectedTheme,
                showStudentSignature = showStudentSignature,
                showInvigilatorSignature = showInvigilatorSignature
            )
            withContext(Dispatchers.Main) {
                isGenerating = false
                if (file != null) {
                    hasGeneratedBatch = true
                    OmrGeneratorPrefs.markGenerated(context.applicationContext)
                    generatedFile = file
                } else {
                    Toast.makeText(context, strCreateFailed, Toast.LENGTH_SHORT).show()
                }
            }
        }
    }

    Scaffold(
        topBar = {
            TopAppBar(
                title = { Text(t("OMR শিট PDF")) },
                navigationIcon = {
                    IconButton(onClick = { viewModel.navigateTo(MainScreen.HOME) }) {
                        Icon(Icons.AutoMirrored.Filled.ArrowBack, "Back")
                    }
                }
            )
        }
    ) { padding ->
        Column(
            modifier = Modifier
                .padding(padding)
                .fillMaxSize()
                .verticalScroll(rememberScrollState())
                .padding(16.dp),
            verticalArrangement = Arrangement.spacedBy(16.dp)
        ) {
            // ── How it works ──
            Card(
                shape = RoundedCornerShape(16.dp),
                colors = CardDefaults.cardColors(containerColor = amoledSurface(Color(0xFFF0FDF4)))
            ) {
                Column(Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Icon(Icons.Default.Info, null, tint = amoledAccent(Color(0xFF16A34A)))
                        Spacer(Modifier.width(8.dp))
                        Text(t("BCS-স্টাইল উত্তরপত্র"), fontWeight = FontWeight.Bold)
                    }
                    Text(
                        t("প্রতিটি পাতায় অনন্য QR ও সিরিয়াল — যাচাই করতে যেকোনো QR স্ক্যান করুন"),
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
            }

            // ── Live Sheet Preview ──
            val previewBitmap = remember(examName, authority, centerName, qpp, pages, students, regDigits, rollDigits, linearGrid, selectedTheme, showStudentSignature, showInvigilatorSignature) {
                renderOmrPreviewBitmap(
                    context = context,
                    examName = examName.trim().ifBlank { "৪৬তম বিসিএস প্রিলিমিনারি টেস্ট [Sample]" },
                    authority = authority.trim().ifBlank { "বাংলাদেশ সরকারি কর্ম কমিশন" },
                    centerName = centerName.trim().ifBlank { "ঢাকা" },
                    qpp = qpp,
                    pagesPerStudent = pages,
                    studentCount = students,
                    regDigits = regDigits,
                    rollDigits = rollDigits,
                    linear = linearGrid,
                    theme = selectedTheme,
                    showStudentSignature = showStudentSignature,
                    showInvigilatorSignature = showInvigilatorSignature
                )
            }
            if (previewBitmap != null) {
                Card(
                    shape = RoundedCornerShape(16.dp),
                    colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceContainerLow),
                    border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.5f))
                ) {
                    Column(Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                                Icon(Icons.Default.Visibility, null, tint = selectedTheme.previewColor, modifier = Modifier.size(18.dp))
                                Text(t("লাইভ প্রিভিউ"), style = MaterialTheme.typography.titleSmall, fontWeight = FontWeight.Bold)
                            }
                            Text(
                                "${bn(if (linearGrid) minOf(qpp, OmrSheetSpec.LINEAR_ROWS_PER_PAGE) else qpp)} ${t("প্রশ্ন")}",
                                style = MaterialTheme.typography.labelSmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        }
                        Surface(
                            modifier = Modifier
                                .fillMaxWidth()
                                .aspectRatio(OmrSheetSpec.PAGE_W / OmrSheetSpec.PAGE_H),
                            shape = RoundedCornerShape(10.dp),
                            color = Color.White,
                            shadowElevation = 2.dp,
                            border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant)
                        ) {
                            Image(
                                bitmap = previewBitmap.asImageBitmap(),
                                contentDescription = "OMR Sheet Preview",
                                modifier = Modifier.fillMaxSize(),
                                contentScale = ContentScale.Fit
                            )
                        }
                    }
                }
            }

            // ── One-tap: regenerate the last batch without touching the form ──
            if (hasGeneratedBatch && !isGenerating) {
                Button(
                    onClick = { startGeneration() },
                    modifier = Modifier.fillMaxWidth().height(56.dp),
                    shape = RoundedCornerShape(12.dp),
                    colors = ButtonDefaults.buttonColors(containerColor = amoledAccent(Color(0xFF16A34A)))
                ) {
                    Icon(Icons.Default.Refresh, null)
                    Spacer(Modifier.width(10.dp))
                    Text(t("শেষ ব্যাচ আবার তৈরি করুন"), style = MaterialTheme.typography.titleSmall)
                }
                Text(
                    t("পূর্বের সেটিংসে একই ব্যাচ তৈরি হবে — ফর্ম না ভরেই।"),
                    style = MaterialTheme.typography.labelSmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    modifier = Modifier.align(Alignment.CenterHorizontally)
                )
            }

            // ── Sheet configuration ──
            Card(shape = RoundedCornerShape(16.dp)) {
                Column(Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(14.dp)) {
                    Text(t("পরীক্ষার নাম"), style = MaterialTheme.typography.titleSmall, fontWeight = FontWeight.Bold)
                    OutlinedTextField(
                        value = examName,
                        onValueChange = { examName = it },
                        singleLine = true,
                        shape = RoundedCornerShape(12.dp),
                        modifier = Modifier.fillMaxWidth()
                    )

                    Text(t("পরীক্ষা পরিচালনা কর্তৃপক্ষ"), style = MaterialTheme.typography.titleSmall, fontWeight = FontWeight.Bold)
                    OutlinedTextField(
                        value = authority,
                        onValueChange = { authority = it },
                        singleLine = true,
                        shape = RoundedCornerShape(12.dp),
                        modifier = Modifier.fillMaxWidth()
                    )

                    Text(t("কেন্দ্রের নাম"), style = MaterialTheme.typography.titleSmall, fontWeight = FontWeight.Bold)
                    OutlinedTextField(
                        value = centerName,
                        onValueChange = { centerName = it },
                        singleLine = true,
                        shape = RoundedCornerShape(12.dp),
                        modifier = Modifier.fillMaxWidth()
                    )

                    HorizontalDivider()

                    Text(t("শিটের রঙ"), style = MaterialTheme.typography.titleSmall, fontWeight = FontWeight.Bold)
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .horizontalScroll(rememberScrollState()),
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        OmrSheetTheme.entries.forEachIndexed { idx, theme ->
                            val isSelected = selectedThemeIndex == idx
                            FilterChip(
                                selected = isSelected,
                                onClick = { selectedThemeIndex = idx },
                                leadingIcon = {
                                    Box(
                                        modifier = Modifier
                                            .size(12.dp)
                                            .clip(CircleShape)
                                            .background(theme.previewColor)
                                    )
                                },
                                label = { Text(t(theme.labelBn), style = MaterialTheme.typography.labelSmall) },
                                shape = RoundedCornerShape(12.dp)
                            )
                        }
                    }

                    HorizontalDivider()

                    Text(t("গ্রিড বিন্যাস"), style = MaterialTheme.typography.titleSmall, fontWeight = FontWeight.Bold)
                    Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                        FilterChip(
                            selected = !linearGrid,
                            onClick = { linearGrid = false },
                            label = { Text(t("কলাম গ্রিড")) }
                        )
                        FilterChip(
                            selected = linearGrid,
                            onClick = { linearGrid = true },
                            label = { Text(t("লিনিয়ার গ্রিড")) }
                        )
                    }
                    Text(
                        if (linearGrid)
                            t("লিনিয়ার গ্রিডে প্রতি পাতায় সর্বোচ্চ ৪০টি প্রশ্ন থাকে — বেশি হলে পৃষ্ঠা বাড়ান।")
                        else
                            t("কলাম গ্রিডে প্রতি পাতায় ২০০টি প্রশ্ন (৫ কলাম × ৪০ সারি)।"),
                        style = MaterialTheme.typography.labelSmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )

                    Row(horizontalArrangement = Arrangement.SpaceBetween, modifier = Modifier.fillMaxWidth()) {
                        Text(t("প্রশ্ন (প্রতি পাতায়)"), style = MaterialTheme.typography.bodyMedium)
                        Text("${bn(if (linearGrid) minOf(qpp, OmrSheetSpec.LINEAR_ROWS_PER_PAGE) else qpp)}", fontWeight = FontWeight.Bold)
                    }
                    Slider(
                        value = qppIndex.toFloat(),
                        onValueChange = { qppIndex = it.toInt().coerceIn(0, QPP_STEPS.lastIndex) },
                        valueRange = 0f..QPP_STEPS.lastIndex.toFloat(),
                        steps = QPP_STEPS.lastIndex - 1
                    )

                    Row(horizontalArrangement = Arrangement.SpaceBetween, modifier = Modifier.fillMaxWidth()) {
                        Text(t("পৃষ্ঠা (প্রতি শিক্ষার্থী)"), style = MaterialTheme.typography.bodyMedium)
                        Text("${bn(pages)}", fontWeight = FontWeight.Bold)
                    }
                    Slider(
                        value = pagesPerStudent,
                        onValueChange = { pagesPerStudent = it },
                        valueRange = 1f..3f,
                        steps = 1
                    )

                    Row(horizontalArrangement = Arrangement.SpaceBetween, modifier = Modifier.fillMaxWidth()) {
                        Text(t("শিক্ষার্থীর সংখ্যা"), style = MaterialTheme.typography.bodyMedium)
                        Text("${bn(students)}", fontWeight = FontWeight.Bold)
                    }
                    Slider(
                        value = studentCount,
                        onValueChange = { studentCount = it },
                        valueRange = 1f..OmrSheetSpec.MAX_STUDENTS.toFloat(),
                        steps = OmrSheetSpec.MAX_STUDENTS - 2
                    )

                    HorizontalDivider()

                    Row(horizontalArrangement = Arrangement.SpaceBetween, modifier = Modifier.fillMaxWidth()) {
                        Text(t("রেজি. নম্বরের ডিজিট"), style = MaterialTheme.typography.titleSmall, fontWeight = FontWeight.Bold)
                        Text("${bn(regDigits)} ${t("ডিজিট")}", fontWeight = FontWeight.Bold, color = MaterialTheme.colorScheme.primary)
                    }
                    Slider(
                        value = regDigits.toFloat(),
                        onValueChange = { regDigits = it.toInt().coerceIn(OmrSheetSpec.MIN_ID_DIGITS, OmrSheetSpec.MAX_ID_DIGITS) },
                        valueRange = OmrSheetSpec.MIN_ID_DIGITS.toFloat()..OmrSheetSpec.MAX_ID_DIGITS.toFloat(),
                        steps = OmrSheetSpec.MAX_ID_DIGITS - OmrSheetSpec.MIN_ID_DIGITS - 1
                    )

                    Row(horizontalArrangement = Arrangement.SpaceBetween, modifier = Modifier.fillMaxWidth()) {
                        Text(t("রোল নম্বরের ডিজিট"), style = MaterialTheme.typography.titleSmall, fontWeight = FontWeight.Bold)
                        Text("${bn(rollDigits)} ${t("ডিজিট")}", fontWeight = FontWeight.Bold, color = MaterialTheme.colorScheme.primary)
                    }
                    Slider(
                        value = rollDigits.toFloat(),
                        onValueChange = { rollDigits = it.toInt().coerceIn(OmrSheetSpec.MIN_ID_DIGITS, OmrSheetSpec.MAX_ID_DIGITS) },
                        valueRange = OmrSheetSpec.MIN_ID_DIGITS.toFloat()..OmrSheetSpec.MAX_ID_DIGITS.toFloat(),
                        steps = OmrSheetSpec.MAX_ID_DIGITS - OmrSheetSpec.MIN_ID_DIGITS - 1
                    )

                    Text(
                        t("সঠিক সংখ্যা নির্বাচন করুন — স্ক্যানারের সাথেও মিলিয়ে নিন।"),
                        style = MaterialTheme.typography.labelSmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )

                    HorizontalDivider()

                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Column(modifier = Modifier.weight(1f)) {
                            Text(t("শিক্ষার্থীর স্বাক্ষর"), style = MaterialTheme.typography.titleSmall, fontWeight = FontWeight.Bold)
                            Text(
                                t("ফুটারে পরীক্ষার্থীর স্বাক্ষরের ঘর"),
                                style = MaterialTheme.typography.labelSmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        }
                        Switch(
                            checked = showStudentSignature,
                            onCheckedChange = { showStudentSignature = it }
                        )
                    }

                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Column(modifier = Modifier.weight(1f)) {
                            Text(t("পরিদর্শকের স্বাক্ষর"), style = MaterialTheme.typography.titleSmall, fontWeight = FontWeight.Bold)
                            Text(
                                t("ফুটারে পরিদর্শকের স্বাক্ষরের ঘর"),
                                style = MaterialTheme.typography.labelSmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        }
                        Switch(
                            checked = showInvigilatorSignature,
                            onCheckedChange = { showInvigilatorSignature = it }
                        )
                    }

                    HorizontalDivider()

                    Row(horizontalArrangement = Arrangement.SpaceBetween, modifier = Modifier.fillMaxWidth()) {
                        Text(t("মোট পাতা"), style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                        Text(
                            "${bn(students)} ${t("শিক্ষার্থী")} × ${bn(pages)} ${t("পাতা")} = ${bn(totalPages)}",
                            style = MaterialTheme.typography.bodySmall,
                            fontWeight = FontWeight.Bold
                        )
                    }

                    if (tooBig) {
                        Text(
                            t("সর্বোচ্চ ২০০০ পাতা — ব্যাচ ছোট করুন"),
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.error
                        )
                    } else if (totalPages > 500) {
                        Text(
                            t("বড় ব্যাচ তৈরি করতে কিছু সময় লাগবে"),
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    } else {
                        Text(
                            t("প্রতিটি শিক্ষার্থী ও পাতার জন্য আলাদা সিরিয়াল ও QR তৈরি হবে।"),
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                }
            }

            // ── Generate ──
            if (isGenerating) {
                Row(
                    modifier = Modifier.fillMaxWidth().height(64.dp),
                    horizontalArrangement = Arrangement.Center,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    CircularProgressIndicator()
                    Spacer(Modifier.width(16.dp))
                    Text(t("উত্তরপত্র তৈরি হচ্ছে..."))
                }
            } else {
                Button(
                    onClick = { startGeneration() },
                    enabled = !tooBig,
                    modifier = Modifier.fillMaxWidth().height(64.dp),
                    shape = RoundedCornerShape(12.dp),
                    colors = ButtonDefaults.buttonColors(containerColor = amoledAccent(Color(0xFFE11D48)))
                ) {
                    Icon(Icons.Default.PictureAsPdf, null)
                    Spacer(Modifier.width(12.dp))
                    Text(t("উত্তরপত্র PDF তৈরি করুন"), style = MaterialTheme.typography.titleMedium)
                }
            }
        }
    }

    // Result dialog: share or open the generated PDF.
    generatedFile?.let { file ->
        AlertDialog(
            onDismissRequest = { generatedFile = null },
            title = { Text(t("PDF তৈরি হয়েছে")) },
            text = {
                Text(t("উত্তরপত্র প্রস্তুত! শেয়ার করুন বা দেখুন।"))
            },
            confirmButton = {
                TextButton(onClick = {
                    sharePdf(context, file)
                    generatedFile = null
                }) { Text(t("শেয়ার")) }
            },
            dismissButton = {
                TextButton(onClick = {
                    openPdf(context, file)
                    generatedFile = null
                }) { Text(t("খুলুন")) }
            }
        )
    }
}

// ────────────────────────────── Sheet colors & paints ──────────────────────────────

private enum class OmrSheetTheme(
    val labelBn: String,
    val primary: Int,
    val dark: Int,
    val light: Int,
    val zebra: Int,
    val divider: Int,
    val previewColor: Color
) {
    ROSE(
        "গোলাপি (BCS)",
        AndroidColor.rgb(219, 39, 119),
        AndroidColor.rgb(157, 23, 77),
        AndroidColor.argb(0x14, 219, 39, 119),
        AndroidColor.argb(0x16, 219, 39, 119),
        AndroidColor.argb(0x45, 157, 23, 77),
        Color(0xFFDB2777)
    ),
    TEAL(
        "সবুজ-নীল",
        AndroidColor.rgb(13, 148, 136),
        AndroidColor.rgb(17, 94, 89),
        AndroidColor.argb(0x14, 13, 148, 136),
        AndroidColor.argb(0x16, 13, 148, 136),
        AndroidColor.argb(0x45, 17, 94, 89),
        Color(0xFF0D9488)
    ),
    INDIGO(
        "নীল (আধুনিক)",
        AndroidColor.rgb(37, 99, 235),
        AndroidColor.rgb(30, 64, 175),
        AndroidColor.argb(0x14, 37, 99, 235),
        AndroidColor.argb(0x16, 37, 99, 235),
        AndroidColor.argb(0x45, 30, 64, 175),
        Color(0xFF2563EB)
    ),
    MONO(
        "সাদা-কালো (প্রিন্ট)",
        AndroidColor.rgb(51, 65, 85),
        AndroidColor.rgb(15, 23, 42),
        AndroidColor.argb(0x10, 51, 65, 85),
        AndroidColor.argb(0x14, 51, 65, 85),
        AndroidColor.argb(0x40, 30, 41, 59),
        Color(0xFF334155)
    )
}

private val INK = AndroidColor.rgb(0x1F, 0x29, 0x37)             // near-black
private val LETTER_GRAY = AndroidColor.rgb(0xAE, 0xB4, 0xBC)     // letter inside bubble — dark enough to read clearly,
                                                                   // light enough (darkness ≈0.30, vs the 0.45 fill
                                                                   // threshold) that the scanner never reads it as a mark
private val GREEN = AndroidColor.rgb(34, 197, 94)                // logo ring

private val BANGLA_DIGITS = mapOf(
    '0' to '০', '1' to '১', '2' to '২', '3' to '৩', '4' to '৪',
    '5' to '৫', '6' to '৬', '7' to '৭', '8' to '৮', '9' to '৯'
)

/** Two-digit Bangla numeral, e.g. 3 -> "০৩" (used for question numbers). */
private fun bn2(n: Int): String = if (n < 10) "০" + bn(n) else bn(n)

private const val ALIGN_LEFT = 1
private const val ALIGN_RIGHT = 2
private const val ALIGN_CENTER = 0

/** Questions-per-page choices: 5, then every 10 up to 200. */
private val QPP_STEPS = listOf(5) + (10..200 step 10)

/** Shared paints — created once per batch (thousands of pages) instead of per page. */
private class SheetPaints(theme: OmrSheetTheme) {
    val frame = Paint().apply { color = INK; style = Paint.Style.STROKE; strokeWidth = 1.4f; isAntiAlias = true }
    val corner = Paint().apply { color = INK; style = Paint.Style.STROKE; strokeWidth = 2.2f; isAntiAlias = true }
    val cornerFill = Paint().apply { color = INK; isAntiAlias = true }
    val pinkStroke = Paint().apply { color = theme.primary; style = Paint.Style.STROKE; strokeWidth = 1.1f; isAntiAlias = true }
    val pinkStrokeThick = Paint().apply { color = theme.primary; style = Paint.Style.STROKE; strokeWidth = 1.6f; isAntiAlias = true }
    val pinkFill = Paint().apply { color = theme.primary }
    val pinkFillLight = Paint().apply { color = theme.light }
    val pinkZebra = Paint().apply { color = theme.zebra }
    val headerText = TextPaint().apply { textSize = 5.6f; color = AndroidColor.WHITE; isFakeBoldText = true; isAntiAlias = true }
    val divider = Paint().apply { color = theme.divider; strokeWidth = 0.55f; isAntiAlias = true }
    val colDivider = Paint().apply { color = theme.divider; strokeWidth = 0.7f; isAntiAlias = true }
    val groupLine = Paint().apply { color = theme.divider; strokeWidth = 0.75f; isAntiAlias = true }
    val greenRing = Paint().apply { color = GREEN; style = Paint.Style.STROKE; strokeWidth = 1.4f; isAntiAlias = true }
    val bubble = Paint().apply { color = INK; style = Paint.Style.STROKE; strokeWidth = 0.95f; isAntiAlias = true }
    val bubbleSmall = Paint().apply { color = INK; style = Paint.Style.STROKE; strokeWidth = 0.8f; isAntiAlias = true }
    val dash = Paint().apply { color = theme.dark; strokeWidth = 1.2f; isAntiAlias = true }
    val cutBlade = Paint().apply { color = theme.dark; strokeWidth = 1.0f; isAntiAlias = true }
    val whiteFill = Paint().apply { color = AndroidColor.WHITE }
    val bandText = TextPaint().apply { textSize = 7f; color = AndroidColor.WHITE; isFakeBoldText = true; isAntiAlias = true }
    val pillText = TextPaint().apply { textSize = 5.5f; color = theme.dark; isFakeBoldText = true; isAntiAlias = true }

    val authority = TextPaint().apply { textSize = 9.5f; color = INK; isFakeBoldText = true; isAntiAlias = true }
    val title = TextPaint().apply { textSize = 12f; color = INK; isFakeBoldText = true; isAntiAlias = true }
    val labelBold = TextPaint().apply { textSize = 6.5f; color = INK; isFakeBoldText = true; isAntiAlias = true }
    val colHead = TextPaint().apply { textSize = 5.6f; color = theme.dark; isFakeBoldText = true; isAntiAlias = true }
    val serialDot = Paint().apply { color = theme.dark; isAntiAlias = true }
    val note = TextPaint().apply { textSize = 5.8f; color = AndroidColor.GRAY; isAntiAlias = true }
    val qNum = TextPaint().apply {
        textSize = 6.2f
        color = AndroidColor.BLACK
        typeface = android.graphics.Typeface.DEFAULT_BOLD
        isFakeBoldText = true
        isAntiAlias = true
        textAlign = Paint.Align.RIGHT
    }
    val letter = TextPaint().apply {
        textSize = 4.6f
        color = LETTER_GRAY
        isAntiAlias = true
        textAlign = Paint.Align.CENTER
    }
    val banner = TextPaint().apply { textSize = 7.5f; color = theme.dark; isFakeBoldText = true; isAntiAlias = true }
    val badge = TextPaint().apply { textSize = 7f; color = AndroidColor.WHITE; isFakeBoldText = true; isAntiAlias = true }
    val serialLatin = TextPaint().apply { textSize = 11.5f; color = theme.dark; isFakeBoldText = true; isAntiAlias = true }
    val serialTop = TextPaint().apply { textSize = 8f; color = theme.dark; isFakeBoldText = true; isAntiAlias = true }
    val digitLabel = TextPaint().apply {
        textSize = 4.2f
        color = theme.dark
        typeface = android.graphics.Typeface.DEFAULT_BOLD
        isFakeBoldText = true
        isAntiAlias = true
        textAlign = Paint.Align.RIGHT
    }
    val qrLabel = TextPaint().apply { textSize = 5f; color = AndroidColor.DKGRAY; isAntiAlias = true }
    val footer = TextPaint().apply { textSize = 5.8f; color = AndroidColor.GRAY; isAntiAlias = true }
    val typewriterFooter = TextPaint().apply {
        textSize = 1.7f
        color = INK
        typeface = android.graphics.Typeface.MONOSPACE
        letterSpacing = 0.04f
        isAntiAlias = true
    }
}

private fun renderOmrPreviewBitmap(
    context: Context,
    examName: String,
    authority: String,
    centerName: String,
    qpp: Int,
    pagesPerStudent: Int,
    studentCount: Int,
    regDigits: Int,
    rollDigits: Int = regDigits,
    linear: Boolean,
    theme: OmrSheetTheme,
    showStudentSignature: Boolean = true,
    showInvigilatorSignature: Boolean = true
): Bitmap? {
    return try {
        val scale = 1.1f
        val bmp = Bitmap.createBitmap(
            (OmrSheetSpec.PAGE_W * scale).toInt(),
            (OmrSheetSpec.PAGE_H * scale).toInt(),
            Bitmap.Config.ARGB_8888
        )
        val canvas = Canvas(bmp)
        canvas.drawColor(AndroidColor.WHITE)
        canvas.scale(scale, scale)
        drawSheetPage(
            c = canvas,
            paints = SheetPaints(theme),
            context = context,
            examName = examName,
            authority = authority,
            centerName = centerName,
            qpp = qpp,
            pagesPerStudent = pagesPerStudent,
            studentIndex = 1,
            studentCount = studentCount,
            pageNo = 1,
            serial = "000000000001",
            batchId = "PREVIEW",
            createdLabel = "Preview",
            regColumns = regDigits,
            rollColumns = rollDigits,
            linear = linear,
            showStudentSignature = showStudentSignature,
            showInvigilatorSignature = showInvigilatorSignature
        )
        bmp
    } catch (_: Exception) {
        null
    }
}

/**
 * Build a batch of BCS-style OMR answer sheets (one PDF, [studentCount] sheets
 * of [pagesPerStudent] pages each, up to 2000 students). Every page carries its
 * own 6-digit serial and 3+3 QR codes; the QR payload embeds serial + page +
 * a time/date batch id, so every generated page is unique even if the same
 * batch is generated twice.
 */
private fun createOmrPdfFile(
    context: Context,
    examName: String,
    authority: String,
    centerName: String,
    questionsPerPage: Int,
    pagesPerStudent: Int,
    studentCount: Int,
    regDigits: Int = OmrSheetSpec.REG_COLUMNS_DEFAULT,
    rollDigits: Int = regDigits,
    linear: Boolean = false,
    theme: OmrSheetTheme = OmrSheetTheme.ROSE,
    showStudentSignature: Boolean = true,
    showInvigilatorSignature: Boolean = true
): File? {
    val s = OmrSheetSpec
    val qpp = questionsPerPage.coerceIn(1, s.MAX_QUESTIONS_PER_PAGE)
    val pages = pagesPerStudent.coerceIn(1, s.MAX_PAGES_PER_STUDENT)
    val students = studentCount.coerceIn(1, s.MAX_STUDENTS)
    val regCols = regDigits.coerceIn(s.MIN_ID_DIGITS, s.MAX_ID_DIGITS)
    val rollCols = rollDigits.coerceIn(s.MIN_ID_DIGITS, s.MAX_ID_DIGITS)

    // Time/date based unique batch id — every generation run differs.
    val now = Date()
    val batchId = SimpleDateFormat("yyyyMMdd-HHmmss", Locale.US).format(now) +
        "-" + (1000..9999).random()
    val createdLabel = SimpleDateFormat("dd/MM/yyyy HH:mm", Locale.US).format(now)

    val paints = SheetPaints(theme)
    val doc = PdfDocument()
    var absolutePage = 0
    for (stu in 1..students) {
        val serial = String.format(Locale.US, "%012d", stu)
        for (pg in 1..pages) {
            val page = doc.startPage(
                PdfDocument.PageInfo.Builder(s.PAGE_W.toInt(), s.PAGE_H.toInt(), ++absolutePage).create()
            )
            drawSheetPage(
                c = page.canvas,
                paints = paints,
                context = context,
                examName = examName,
                authority = authority,
                centerName = centerName,
                qpp = qpp,
                pagesPerStudent = pages,
                studentIndex = stu,
                studentCount = students,
                pageNo = pg,
                serial = serial,
                batchId = batchId,
                createdLabel = createdLabel,
                regColumns = regCols,
                rollColumns = rollCols,
                linear = linear,
                showStudentSignature = showStudentSignature,
                showInvigilatorSignature = showInvigilatorSignature
            )
            doc.finishPage(page)
        }
    }

    val fileName = "BCS_Guru_OMR_${students}x${pages}_${System.currentTimeMillis()}.pdf"
    val file = File(context.cacheDir, fileName)
    return try {
        doc.writeTo(FileOutputStream(file))
        doc.close()
        file
    } catch (e: Exception) {
        e.printStackTrace()
        doc.close()
        null
    }
}

/** Draw one A4 OMR page (frame, header, ID grids, QR strip, cut line, banners, answer grid, footer). */
private fun drawSheetPage(
    c: Canvas,
    paints: SheetPaints,
    context: Context,
    examName: String,
    authority: String,
    centerName: String,
    qpp: Int,
    pagesPerStudent: Int,
    studentIndex: Int,
    studentCount: Int,
    pageNo: Int,
    serial: String,
    batchId: String,
    createdLabel: String,
    regColumns: Int = OmrSheetSpec.REG_COLUMNS_DEFAULT,
    rollColumns: Int = regColumns,
    linear: Boolean = false,
    showStudentSignature: Boolean = true,
    showInvigilatorSignature: Boolean = true
) {
    val s = OmrSheetSpec
    val W = s.PAGE_W
    val H = s.PAGE_H
    val m = s.FRAME_MARGIN

    fun bangla(text: String, paint: TextPaint, maxWidth: Int, cx: Float, y: Float, align: Int = ALIGN_CENTER) {
        val layoutAlign = when (align) {
            ALIGN_LEFT -> Layout.Alignment.ALIGN_NORMAL
            ALIGN_RIGHT -> Layout.Alignment.ALIGN_OPPOSITE
            else -> Layout.Alignment.ALIGN_CENTER
        }
        val layout = StaticLayout.Builder.obtain(text, 0, text.length, paint, maxWidth)
            .setAlignment(layoutAlign)
            .build()
        val x = when (align) {
            ALIGN_LEFT -> cx
            ALIGN_RIGHT -> cx - maxWidth
            else -> cx - maxWidth / 2f
        }
        c.save()
        c.translate(x, y)
        layout.draw(c)
        c.restore()
    }

    // ── Frame + corner registration marks ──
    c.drawRect(m, m, W - m, H - m, paints.frame)
    c.drawLine(m - 5f, m - 8f, m - 5f, m + 2f, paints.corner)
    c.drawLine(m - 8f, m - 5f, m + 2f, m - 5f, paints.corner)
    c.drawLine(W - m + 5f, m - 8f, W - m + 5f, m + 2f, paints.corner)
    c.drawLine(W - m + 8f, m - 5f, W - m - 2f, m - 5f, paints.corner)
    c.drawLine(m - 5f, H - m + 8f, m - 5f, H - m - 2f, paints.corner)
    c.drawLine(m - 8f, H - m + 5f, m + 2f, H - m + 5f, paints.corner)
    c.drawLine(W - m + 5f, H - m + 8f, W - m + 5f, H - m - 2f, paints.corner)
    c.drawLine(W - m + 8f, H - m + 5f, W - m - 2f, H - m + 5f, paints.corner)
    // Solid optical fiducial squares at the 4 corners
    c.drawRect(m - 7f, m - 7f, m - 3f, m - 3f, paints.cornerFill)
    c.drawRect(W - m + 3f, m - 7f, W - m + 7f, m - 3f, paints.cornerFill)
    c.drawRect(m - 7f, H - m + 3f, m - 3f, H - m + 7f, paints.cornerFill)
    c.drawRect(W - m + 3f, H - m + 3f, W - m + 7f, H - m + 7f, paints.cornerFill)

    // ── Header (themed card) ──
    c.drawRoundRect(m, m, W - m, 45f, 4f, 4f, paints.pinkFillLight)
    c.drawRoundRect(m, m, W - m, 45f, 4f, 4f, paints.pinkStrokeThick)
    // Vector logo (official bcsguru.svg, resolution-independent). The sheet page
    // is rasterized at ~72dpi, so the logo is drawn as large as the header allows
    // (30x30px) — big enough to stay crisp at normal print/zoom instead of a
    // tiny 22px mark. Clipped to a circle and finished with the green ring.
    try {
        val vd = context.getDrawable(isr.offlineproject.bcsguru.R.drawable.ic_app_logo_vector)
        if (vd != null) {
            val save = c.save()
            val clip = Path().apply { addCircle(33f, 29f, 14.5f, Path.Direction.CW) }
            c.clipPath(clip)
            vd.setBounds(18, 14, 48, 44)
            vd.draw(c)
            c.restoreToCount(save)
            c.drawCircle(33f, 29f, 15.5f, paints.greenRing)
        }
    } catch (_: Exception) { }

    // Safe center zone between logo (52f) and center badge (W - m - 122f)
    val headerCenterX = (52f + (W - m - 122f)) / 2f
    val authText = if (authority.length > 32) authority.take(31) + "…" else authority
    val titleText = if (examName.length > 42) examName.take(41) + "…" else examName
    bangla(authText, paints.authority, 360, headerCenterX, 13.5f)
    bangla(titleText, paints.title, 390, headerCenterX, 26f)

    // Center badge (top-right)
    val badgeText = if (centerName.length > 13) centerName.take(13) else centerName
    c.drawRoundRect(W - m - 118f, 14f, W - m - 3f, 41f, 4f, 4f, paints.pinkFill)
    bangla("কেন্দ্র: $badgeText", paints.badge, 108, W - m - 60.5f, 21f)

    // ── ID section: four boxed 0-9 bubble grids ALL side by side in one row —
    //    রেজি. নম্বর | রোল নম্বর | সেট কোড | প্রশ্ন কোড. No writing fields:
    //    everything is machine-read. Boxes and column x come from OmrSheetSpec
    //    so the camera scanner reads the exact same grids. ──
    val idPitch = s.idGridPitch(regColumns, rollColumns)
    val regCols = (0 until regColumns).map { s.regFirstColX() + it * idPitch }
    val rollCols = (0 until rollColumns).map { s.rollFirstColX(regColumns, rollColumns) + it * idPitch }
    val setCols = (0 until s.SET_COLUMNS).map { s.setFirstColX(regColumns, rollColumns) + it * idPitch }
    val qCols = (0 until s.QCODE_COLUMNS).map { s.qcodeFirstColX(regColumns, rollColumns) + it * idPitch }
    val halfWriteW = minOf(7.5f, (idPitch - 2.2f) / 2f)
    // One modern card: solid pink header band with the heading centered in
    // white, a handwritten write-in row (boxes aligned to the digit columns,
    // so handwritten digits sit directly above their bubbles), zebra-striped
    // bubble rows, thin column separators, and the ০-৯ labels right-aligned
    // against the grid in the brand color. All bubble centers come from
    // OmrSheetSpec, so the scanner reads the same grid.
    fun drawDigitBox(boxX: Float, boxW: Float, heading: String, colCenters: List<Float>) {
        val boxTop = s.DIGIT_BOX_TOP
        val boxBottom = boxTop + s.DIGIT_BOX_H
        val headerH = s.DIGIT_HEADER_H
        val rowTop = s.DIGIT_FIRST_ROW_Y
        val rowBottom = rowTop + 9 * s.REG_ROW_PITCH

        // Clean white card base + subtle theme tint
        c.drawRoundRect(boxX, boxTop, boxX + boxW, boxBottom, 5f, 5f, paints.whiteFill)
        c.drawRoundRect(boxX, boxTop, boxX + boxW, boxBottom, 5f, 5f, paints.pinkFillLight)

        // Zebra: alternate bubble rows tinted inside the grid
        for (row in 1..9 step 2) {
            val y = rowTop + row * s.REG_ROW_PITCH
            c.drawRect(boxX + 2f, y - 1.85f, boxX + boxW - 2f, y + 1.85f, paints.pinkZebra)
        }

        // Solid header band (rounded top, squared bottom) + centered heading
        c.drawRoundRect(boxX, boxTop, boxX + boxW, boxTop + headerH, 5f, 5f, paints.pinkFill)
        c.drawRect(boxX, boxTop + headerH - 3f, boxX + boxW, boxTop + headerH, paints.pinkFill)
        bangla(heading, paints.headerText, (boxW - 4f).toInt(), boxX + boxW / 2f, boxTop + 3.4f, ALIGN_CENTER)

        // Outer border
        c.drawRoundRect(boxX, boxTop, boxX + boxW, boxBottom, 5f, 5f, paints.pinkStrokeThick)

        // Handwritten write-in row: crisp digit cells directly above each bubble column
        val writeTop = boxTop + headerH + 1.2f
        val writeH = 6.2f
        for (cx in colCenters) {
            c.drawRoundRect(cx - halfWriteW, writeTop, cx + halfWriteW, writeTop + writeH, 1.8f, 1.8f, paints.whiteFill)
            c.drawRoundRect(cx - halfWriteW, writeTop, cx + halfWriteW, writeTop + writeH, 1.8f, 1.8f, paints.pinkStroke)
        }
        c.drawLine(boxX + 2f, writeTop + writeH + 0.8f, boxX + boxW - 2f, writeTop + writeH + 0.8f, paints.divider)

        // Subtle separators between digit columns
        for (i in 1 until colCenters.size) {
            val dx = (colCenters[i - 1] + colCenters[i]) / 2f
            c.drawLine(dx, rowTop - 1.5f, dx, rowBottom + 1.5f, paints.divider)
        }

        // 0-9 rows: razor-sharp direct-drawn digit labels centered vertically on each row
        val digitFm = paints.digitLabel.fontMetrics
        val digitCenterOffset = -(digitFm.ascent + digitFm.descent) / 2f
        val labelX = s.firstColX(boxX) - s.REG_BUBBLE_R - 2.2f
        for (row in 0..9) {
            val y = rowTop + row * s.REG_ROW_PITCH
            c.drawText(bn(row), labelX, y + digitCenterOffset, paints.digitLabel)
            for (cx in colCenters) {
                c.drawCircle(cx, y, s.REG_BUBBLE_R, paints.bubbleSmall)
            }
        }
    }
    drawDigitBox(s.DIGIT_BOX_LEFT, s.digitBoxW(regColumns, idPitch), "রেজি. নম্বর", regCols)
    drawDigitBox(s.rollBoxX(regColumns, rollColumns), s.digitBoxW(rollColumns, idPitch), "রোল নম্বর", rollCols)
    drawDigitBox(s.setBoxX(regColumns, rollColumns), s.digitBoxW(s.SET_COLUMNS, idPitch), "সেট কোড", setCols)
    drawDigitBox(s.qcodeBoxX(regColumns, rollColumns), s.digitBoxW(s.QCODE_COLUMNS, idPitch), "প্রশ্ন কোড", qCols)

    // ── QR strip (personal part): full-width card matching the digit-box
    //    language — solid pink header band, light body, three identical QRs
    //    (left / center / right) so any single one survives a torn or
    //    ink-damaged sheet ──
    val qrTop = 118f
    val qrBottom = 164f
    val qrHeaderH = 14f
    c.drawRoundRect(m, qrTop, W - m, qrBottom, 5f, 5f, paints.pinkFillLight)
    c.drawRoundRect(m, qrTop, W - m, qrTop + qrHeaderH, 5f, 5f, paints.pinkFill)
    c.drawRect(m, qrTop + qrHeaderH - 3f, W - m, qrTop + qrHeaderH, paints.pinkFill)
    bangla("শনাক্তকরণ QR কোড", paints.headerText, 300, W / 2f, qrTop + 3.1f, ALIGN_CENTER)
    c.drawLine(m + 2f, qrTop + qrHeaderH, W - m - 2f, qrTop + qrHeaderH, paints.divider)
    c.drawRoundRect(m, qrTop, W - m, qrBottom, 5f, 5f, paints.pinkStrokeThick)
    val qr = buildQr("BCSGURU|$serial|$pageNo|$batchId", 26)
    if (qr != null) {
        c.drawBitmap(qr, 24f, 135f, null)
        c.drawBitmap(qr, (W - 26f) / 2f, 135f, null)
        c.drawBitmap(qr, W - 24f - 26f, 135f, null)
    }
    // Human-readable serial beside the top QRs, balanced between left-center and center-right QRs.
    val leftGapCenter = (50f + (W - 26f) / 2f) / 2f
    val rightGapCenter = ((W + 26f) / 2f + (W - 24f - 26f)) / 2f
    bangla("সিরিয়াল নম্বর:", paints.footer, 160, leftGapCenter, 136.5f, ALIGN_CENTER)
    bangla(serial, paints.serialTop, 160, leftGapCenter, 147.5f, ALIGN_CENTER)
    bangla("পৃষ্ঠা:", paints.footer, 160, rightGapCenter, 136.5f, ALIGN_CENTER)
    bangla(
        "পাতা ${bn(pageNo)} / ${bn(pagesPerStudent)}",
        paints.note, 180, rightGapCenter, 148.5f, ALIGN_CENTER
    )

    // ── Answer-sheet cut line: dashed separator with a white pill chip
    //    (scissors + "কাটার লাইন") straddling the line. ──
    val cutY = 173f
    var dashX = m + 3f
    while (dashX < W - m - 3f) {
        c.drawLine(dashX, cutY, minOf(dashX + 7f, W - m - 3f), cutY, paints.dash)
        dashX += 12f
    }
    c.drawRoundRect(W / 2f - 36f, 166.5f, W / 2f + 36f, 179.5f, 6.5f, 6.5f, paints.whiteFill)
    c.drawRoundRect(W / 2f - 36f, 166.5f, W / 2f + 36f, 179.5f, 6.5f, 6.5f, paints.pinkStrokeThick)
    drawScissors(c, W / 2f - 21f, cutY, paints)
    bangla("কাটার লাইন", paints.pillText, 48, W / 2f - 10f, 169.5f, ALIGN_LEFT)

    // ── Top instruction panel (181–229): full card — solid header band
    //    with the instruction heading, then the প্রশ্ন | ক | খ | গ | ঘ column
    //    headers as the bottom row, so the grid below reads as a proper table. ──
    val panelTop = 181f
    val panelBottom = 229f
    val panelHeaderH = 14f
    c.drawRoundRect(m, panelTop, W - m, panelBottom, 5f, 5f, paints.pinkFillLight)
    c.drawRoundRect(m, panelTop, W - m, panelTop + panelHeaderH, 5f, 5f, paints.pinkFill)
    c.drawRect(m, panelTop + panelHeaderH - 3f, W - m, panelTop + panelHeaderH, paints.pinkFill)
    bangla("উত্তরদান নির্দেশনা", paints.headerText, 300, W / 2f, panelTop + 3.1f, ALIGN_CENTER)
    c.drawLine(m + 2f, panelTop + panelHeaderH, W - m - 2f, panelTop + panelHeaderH, paints.divider)
    val topBannerCx = (m + (W - m - 92f)) / 2f
    bangla("এ অংশের বৃত্তসমূহ কালো বলপয়েন্ট কলমে ভরাট করুন", paints.banner, 380, topBannerCx, 198f, ALIGN_CENTER)
    drawSerialDots(c, paints, serial, W - m - 8f, 202.5f)
    c.drawLine(m + 2f, 211f, W - m - 2f, 211f, paints.divider)
    val rowsPerPage = if (linear) minOf(qpp, s.LINEAR_ROWS_PER_PAGE) else qpp
    val firstQuestion = (pageNo - 1) * rowsPerPage

    // Column-header row প্রশ্ন|ক|খ|গ|ঘ: drawn above every active column in columnar mode
    // and above the single column in linear mode.
    if (linear) {
        bangla("প্রশ্ন", paints.colHead, 40, s.LINEAR_NUM_X - 8f, 217f, ALIGN_CENTER)
        for (k in s.OPTION_LABELS.indices) {
            bangla(s.OPTION_LABELS[k], paints.colHead, 30, s.LINEAR_OPTION_OFFSETS[k], 217f, ALIGN_CENTER)
        }
    } else {
        val activeCols = ((rowsPerPage - 1) / s.ROWS_PER_COLUMN + 1).coerceIn(1, s.COLUMNS)
        for (col in 0 until activeCols) {
            val qIdx = col * s.ROWS_PER_COLUMN
            bangla("প্রশ্ন", paints.colHead, 24, s.questionX(qIdx) - 10f, 217f, ALIGN_CENTER)
            for (k in s.OPTION_LABELS.indices) {
                bangla(s.OPTION_LABELS[k], paints.colHead, 16, s.optionX(qIdx, k), 217f, ALIGN_CENTER)
            }
            if (col > 0) {
                val divX = s.questionX(qIdx) - 27f
                val colRows = minOf(s.ROWS_PER_COLUMN, rowsPerPage - qIdx)
                val colBottom = s.questionY(qIdx + colRows - 1) + s.BUBBLE_R + 3f
                c.drawLine(divX, 213f, divX, colBottom, paints.colDivider)
            }
        }
    }

    // ── Answer grid: zebra-tinted alternate rows + 5-row grouping hairlines ──
    for (i in 0 until rowsPerPage) {
        val y = s.questionY(i, linear)
        if (i % 2 == 1) {
            c.drawRect(m + 2f, y - s.BUBBLE_R, W - m - 2f, y + s.BUBBLE_R, paints.pinkZebra)
        }
        val rowInCol = if (linear) i else i % s.ROWS_PER_COLUMN
        if (rowInCol % 5 == 4 && i + 1 < rowsPerPage) {
            val lineY = y + s.ROW_H / 2f
            if (linear) {
                c.drawLine(m + 4f, lineY, W - m - 4f, lineY, paints.groupLine)
            } else {
                val col = i / s.ROWS_PER_COLUMN
                val colStartX = s.questionX(col * s.ROWS_PER_COLUMN) - 24f
                val colEndX = s.optionX(col * s.ROWS_PER_COLUMN, s.OPTION_LABELS.lastIndex) + s.BUBBLE_R + 4f
                c.drawLine(colStartX, lineY, colEndX, lineY, paints.groupLine)
            }
        }
    }
    val letterFm = paints.letter.fontMetrics
    val letterCenterOffset = -(letterFm.ascent + letterFm.descent) / 2f
    for (i in 0 until rowsPerPage) {
        val y = s.questionY(i, linear)
        c.drawText(bn2(firstQuestion + i + 1), s.questionX(i, linear) - 6f, y + 2.0f, paints.qNum)
        for (k in s.OPTION_LABELS.indices) {
            val bx = s.optionX(i, k, linear)
            c.drawCircle(bx, y, s.BUBBLE_R, paints.bubble)
            c.drawText(s.OPTION_LABELS[k], bx, y + letterCenterOffset, paints.letter)
        }
    }

    // ── Bottom instruction banner (answer part): solid themed band with white
    //    instruction text — the serial dots sit on a white chip ──
    c.drawRoundRect(m, 751f, W - m, 766f, 5f, 5f, paints.pinkFill)
    val bottomBannerCx = (m + (W - m - 100f)) / 2f
    bangla("এ অংশের বৃত্তসমূহ কালো বলপয়েন্ট কলমে ভরাট করুন", paints.bandText, 380, bottomBannerCx, 754f, ALIGN_CENTER)
    // Wide enough for the 12-digit dot-matrix serial (76.8pt) + padding.
    c.drawRoundRect(W - m - 96f, 753f, W - m - 8f, 764f, 3f, 3f, paints.whiteFill)
    c.drawRoundRect(W - m - 96f, 753f, W - m - 8f, 764f, 3f, 3f, paints.pinkStroke)
    drawSerialDots(c, paints, serial, W - m - 12f, 758.5f)

    // ── Footer (answer part: 3 QRs left/center/right + serial + optional signatures) ──
    val qr2 = buildQr("BCSGURU|$serial|$pageNo|$batchId", 34)
    if (qr2 != null) {
        c.drawBitmap(qr2, 24f, 768f, null)
        c.drawBitmap(qr2, (W - 34f) / 2f, 768f, null)
        c.drawBitmap(qr2, W - 24f - 34f, 768f, null)
        bangla("QR ১", paints.qrLabel, 34, 41f, 805f)
        bangla("QR ২", paints.qrLabel, 34, W / 2f, 805f)
        bangla("QR ৩", paints.qrLabel, 34, W - 41f, 805f)
    }
    bangla("সিরিয়াল নম্বর:", paints.footer, 180, 68f, 775f, ALIGN_LEFT)
    bangla(serial, paints.serialLatin, 180, 68f, 787.5f, ALIGN_LEFT)
    bangla(
        "পাতা ${bn(pageNo)} / ${bn(pagesPerStudent)}",
        paints.footer, 200, 68f, 804f, ALIGN_LEFT
    )

    if (showStudentSignature && showInvigilatorSignature) {
        // Both signature boxes side-by-side between QR 2 (right=314.5f) and QR 3 (left=537f)
        c.drawRoundRect(326f, 772f, 422f, 811f, 3f, 3f, paints.pinkFillLight)
        c.drawRoundRect(326f, 772f, 422f, 811f, 3f, 3f, paints.pinkStroke)
        c.drawLine(334f, 798f, 414f, 798f, paints.divider)
        bangla("পরীক্ষার্থীর স্বাক্ষর", paints.qrLabel, 90, 374f, 801f, ALIGN_CENTER)

        c.drawRoundRect(430f, 772f, 526f, 811f, 3f, 3f, paints.pinkFillLight)
        c.drawRoundRect(430f, 772f, 526f, 811f, 3f, 3f, paints.pinkStroke)
        c.drawLine(438f, 798f, 518f, 798f, paints.divider)
        bangla("পরিদর্শকের স্বাক্ষর", paints.qrLabel, 90, 478f, 801f, ALIGN_CENTER)
    } else if (showStudentSignature || showInvigilatorSignature) {
        val label = if (showStudentSignature) "পরীক্ষার্থীর স্বাক্ষর" else "পরিদর্শকের স্বাক্ষর"
        c.drawRoundRect(370f, 772f, 482f, 811f, 3f, 3f, paints.pinkFillLight)
        c.drawRoundRect(370f, 772f, 482f, 811f, 3f, 3f, paints.pinkStroke)
        c.drawLine(380f, 798f, 472f, 798f, paints.divider)
        bangla(label, paints.qrLabel, 104, 426f, 801f, ALIGN_CENTER)
    }
    bangla(
        "বিসিএস গুরু — OMR উত্তরপত্র  |  BCS Guru — OMR Answer Sheet  ·  $createdLabel",
        paints.typewriterFooter,
        540,
        W / 2f,
        820.5f,
        ALIGN_CENTER
    )
}

/** Draw a small scissors icon (two finger holes + crossed blades) at (x, y). */
private fun drawScissors(c: Canvas, x: Float, y: Float, paints: SheetPaints) {
    c.drawCircle(x - 3.2f, y - 2.2f, 1.7f, paints.pinkFill)
    c.drawCircle(x + 3.2f, y - 2.2f, 1.7f, paints.pinkFill)
    c.drawLine(x - 3.2f, y - 2.2f, x + 3.5f, y + 5.5f, paints.cutBlade)
    c.drawLine(x + 3.2f, y - 2.2f, x - 3.5f, y + 5.5f, paints.cutBlade)
    c.drawCircle(x, y, 0.7f, paints.pinkFill)
}

/** 3×5 dot-matrix digit patterns (row-major, bit 2 = leftmost dot). */
private val DOT_DIGITS = mapOf(
    '0' to intArrayOf(0b111, 0b101, 0b101, 0b101, 0b111),
    '1' to intArrayOf(0b010, 0b110, 0b010, 0b010, 0b111),
    '2' to intArrayOf(0b111, 0b001, 0b111, 0b100, 0b111),
    '3' to intArrayOf(0b111, 0b001, 0b111, 0b001, 0b111),
    '4' to intArrayOf(0b101, 0b101, 0b111, 0b001, 0b001),
    '5' to intArrayOf(0b111, 0b100, 0b111, 0b001, 0b111),
    '6' to intArrayOf(0b111, 0b100, 0b111, 0b101, 0b111),
    '7' to intArrayOf(0b111, 0b001, 0b001, 0b001, 0b001),
    '8' to intArrayOf(0b111, 0b101, 0b111, 0b101, 0b111),
    '9' to intArrayOf(0b111, 0b101, 0b111, 0b001, 0b111)
)

/** Draw [serial] (digits only) as red dots, right-aligned to [rightEdge] at [cy]. */
private fun drawSerialDots(c: Canvas, paints: SheetPaints, serial: String, rightEdge: Float, cy: Float) {
    val dotR = 0.6f
    val pitch = 1.5f
    val digitW = 2 * pitch + 2 * dotR      // width of one 3×5 digit
    val digitH = 4 * pitch + 2 * dotR      // height of one 3×5 digit
    val gap = 2.4f
    var x = rightEdge - (serial.length * digitW + (serial.length - 1) * gap)
    for (ch in serial) {
        val pat = DOT_DIGITS[ch] ?: continue
        for (row in 0 until 5) {
            val bits = pat[row]
            for (col in 0 until 3) {
                if ((bits shr (2 - col)) and 1 == 1) {
                    c.drawCircle(x + col * pitch, cy - digitH / 2f + row * pitch, dotR, paints.serialDot)
                }
            }
        }
        x += digitW + gap
    }
}

/** Small scannable QR bitmap (33 modules scaled up), or null on failure. */
private fun buildQr(content: String, size: Int = 44): Bitmap? {
    return try {
        val matrix = QRCodeWriter().encode(content, BarcodeFormat.QR_CODE, 33, 33)
        val bmp = Bitmap.createBitmap(33, 33, Bitmap.Config.RGB_565)
        for (x in 0 until 33) {
            for (y in 0 until 33) {
                bmp.setPixel(x, y, if (matrix.get(x, y)) AndroidColor.BLACK else AndroidColor.WHITE)
            }
        }
        Bitmap.createScaledBitmap(bmp, size, size, false)
    } catch (e: Exception) {
        null
    }
}

fun openPdf(context: Context, file: File) {
    try {
        val uri: Uri = FileProvider.getUriForFile(context, "${context.packageName}.provider", file)
        val intent = Intent(Intent.ACTION_VIEW).apply {
            setDataAndType(uri, "application/pdf")
            addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION)
        }
        context.startActivity(Intent.createChooser(intent, "Open PDF"))
    } catch (e: Exception) {
        Toast.makeText(context, "PDF খোলা যায়নি", Toast.LENGTH_SHORT).show()
    }
}
