package isr.offlineproject.bcsguru.ui.components

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.clickable
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.MenuBook
import androidx.compose.material.icons.filled.AddCircle
import androidx.compose.material.icons.filled.CheckCircle
import androidx.compose.material.icons.filled.Work
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.window.Dialog
import androidx.compose.ui.window.DialogProperties
import isr.offlineproject.bcsguru.model.Question
import isr.offlineproject.bcsguru.ui.theme.amoledAccent
import isr.offlineproject.bcsguru.ui.theme.amoledSurface
import java.util.UUID

/**
 * Systematic dialog for manually adding MCQ questions to the user database (`user_questions`),
 * supporting both Subject/Topic-wise organization and Job Solution / Question Bank sets.
 */
@Composable
fun ManualAddQuestionDialog(
    initialMode: Int = 0, // 0 = Subject/Topic, 1 = Job Solution / Exam Bank
    initialPath: List<String> = emptyList(),
    initialJobCategory: String = "জব সলিউশন",
    availableSubjects: List<String> = emptyList(),
    jobCategories: List<String> = listOf("জব সলিউশন", "বিসিএস", "প্রাইমারি", "এনটিআরসিএ"),
    onDismiss: () -> Unit,
    onSaveQuestion: (question: Question, syllabusPath: List<String>?) -> Unit
) {
    var mode by remember { mutableIntStateOf(initialMode) } // 0 = Subject/Topic, 1 = Job/Bank

    // Subject/Topic fields
    val cleanPath = remember(initialPath) {
        initialPath.map { it.replace(Regex("^[০-৯0-9]+\\.\\s*"), "").trim() }
    }
    var subject by remember { mutableStateOf(cleanPath.getOrNull(0) ?: availableSubjects.firstOrNull().orEmpty()) }
    var subcategory by remember { mutableStateOf(if (cleanPath.size >= 3) cleanPath[1] else "") }
    var topic by remember { mutableStateOf(if (cleanPath.size >= 2) cleanPath.last() else "") }

    // Job Solution / Bank fields
    var selectedJobCategory by remember { mutableStateOf(initialJobCategory.ifBlank { "জব সলিউশন" }) }
    var examName by remember { mutableStateOf("") }
    var examDate by remember { mutableStateOf("") }

    // Question fields
    var questionText by remember { mutableStateOf("") }
    var optionA by remember { mutableStateOf("") }
    var optionB by remember { mutableStateOf("") }
    var optionC by remember { mutableStateOf("") }
    var optionD by remember { mutableStateOf("") }
    var correctIndex by remember { mutableIntStateOf(0) } // 0..3
    var explanation by remember { mutableStateOf("") }
    var difficulty by remember { mutableStateOf("Medium") }
    var importance by remember { mutableStateOf("2-Star") }
    var addedCount by remember { mutableIntStateOf(0) }

    val optionLabels = listOf("ক", "খ", "গ", "ঘ")
    val accent = amoledAccent(Color(0xFF4F46E5))
    val green = amoledAccent(Color(0xFF10B981))

    val isMetadataValid = if (mode == 0) {
        subject.isNotBlank() && topic.isNotBlank()
    } else {
        selectedJobCategory.isNotBlank() && examName.isNotBlank()
    }
    val isQuestionValid = questionText.isNotBlank() &&
        optionA.isNotBlank() && optionB.isNotBlank() &&
        optionC.isNotBlank() && optionD.isNotBlank()
    val canSave = isMetadataValid && isQuestionValid

    fun buildAndDispatch() {
        val options = listOf(optionA.trim(), optionB.trim(), optionC.trim(), optionD.trim())
        val cleanSubj = subject.trim().ifBlank { "সাধারণ" }
        val cleanSubcat = subcategory.trim().takeIf { it.isNotBlank() }
        val cleanTopic = topic.trim().takeIf { it.isNotBlank() }
        val cleanExam = examName.trim().takeIf { it.isNotBlank() }
        val cleanDate = examDate.trim().takeIf { it.isNotBlank() }

        val q = if (mode == 0) {
            Question(
                id = "user_manual_${UUID.randomUUID()}",
                question = questionText.trim(),
                options = options,
                correctAnswer = correctIndex,
                explanation = explanation.trim().ifBlank { null },
                subject = cleanSubj,
                difficulty = difficulty,
                category = cleanSubj,
                subcategory = cleanSubcat,
                topic = cleanTopic,
                importance = importance,
                examName = cleanTopic,
                examDate = null
            )
        } else {
            Question(
                id = "user_manual_${UUID.randomUUID()}",
                question = questionText.trim(),
                options = options,
                correctAnswer = correctIndex,
                explanation = explanation.trim().ifBlank { null },
                subject = cleanSubj,
                difficulty = difficulty,
                category = selectedJobCategory,
                subcategory = cleanExam,
                topic = cleanTopic,
                importance = importance,
                examName = cleanExam,
                examDate = cleanDate
            )
        }

        val syllabusPath = if (mode == 0) {
            val rawRoot = initialPath.firstOrNull()?.takeIf {
                it.replace(Regex("^[০-৯0-9]+\\.\\s*"), "").trim() == cleanSubj
            } ?: cleanSubj
            listOfNotNull(rawRoot, cleanSubcat, cleanTopic)
        } else null

        onSaveQuestion(q, syllabusPath)
        addedCount++
    }

    fun clearQuestionFields() {
        questionText = ""
        optionA = ""
        optionB = ""
        optionC = ""
        optionD = ""
        correctIndex = 0
        explanation = ""
    }

    Dialog(
        onDismissRequest = onDismiss,
        properties = DialogProperties(usePlatformDefaultWidth = false)
    ) {
        Surface(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 16.dp, vertical = 20.dp),
            shape = RoundedCornerShape(24.dp),
            color = amoledSurface(MaterialTheme.colorScheme.surface),
            tonalElevation = 6.dp
        ) {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(18.dp)
            ) {
                // Header
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.SpaceBetween
                ) {
                    Column(modifier = Modifier.weight(1f)) {
                        Text(
                            text = "ম্যানুয়াল প্রশ্ন যোগ করুন",
                            style = MaterialTheme.typography.titleMedium,
                            fontWeight = FontWeight.Bold
                        )
                        Text(
                            text = "ব্যবহারকারীর ডাটাবেজে (User DB) সংরক্ষিত হবে",
                            style = MaterialTheme.typography.labelSmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                    if (addedCount > 0) {
                        Surface(
                            shape = RoundedCornerShape(10.dp),
                            color = green.copy(alpha = 0.14f)
                        ) {
                            Text(
                                text = "$addedCount টি যোগ হয়েছে",
                                modifier = Modifier.padding(horizontal = 8.dp, vertical = 4.dp),
                                fontSize = 11.sp,
                                fontWeight = FontWeight.Bold,
                                color = green
                            )
                        }
                    }
                }

                Spacer(Modifier.height(12.dp))

                // Mode Switcher (Subject/Topic vs Job Solution/Bank)
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    FilterChip(
                        selected = mode == 0,
                        onClick = { mode = 0 },
                        modifier = Modifier.weight(1f),
                        label = { Text("বিষয় ও টপিক", fontSize = 12.sp, fontWeight = FontWeight.SemiBold) },
                        leadingIcon = { Icon(Icons.AutoMirrored.Filled.MenuBook, null, modifier = Modifier.size(16.dp)) }
                    )
                    FilterChip(
                        selected = mode == 1,
                        onClick = { mode = 1 },
                        modifier = Modifier.weight(1f),
                        label = { Text("জব সলিউশন / ব্যাংক", fontSize = 12.sp, fontWeight = FontWeight.SemiBold) },
                        leadingIcon = { Icon(Icons.Default.Work, null, modifier = Modifier.size(16.dp)) }
                    )
                }

                Spacer(Modifier.height(8.dp))

                // Scrollable Form Body
                Column(
                    modifier = Modifier
                        .weight(1f, fill = false)
                        .heightIn(max = 460.dp)
                        .verticalScroll(rememberScrollState()),
                    verticalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    if (mode == 0) {
                        // Subject Quick Chips
                        if (availableSubjects.isNotEmpty()) {
                            Text(
                                "বিষয় নির্বাচন বা লিখুন *",
                                style = MaterialTheme.typography.labelSmall,
                                fontWeight = FontWeight.SemiBold,
                                color = accent
                            )
                            Row(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .horizontalScroll(rememberScrollState()),
                                horizontalArrangement = Arrangement.spacedBy(6.dp)
                            ) {
                                availableSubjects.forEach { s ->
                                    val clean = s.replace(Regex("^[০-৯0-9]+\\.\\s*"), "").trim()
                                    FilterChip(
                                        selected = subject == clean,
                                        onClick = { subject = clean },
                                        label = { Text(clean, fontSize = 11.sp, maxLines = 1) }
                                    )
                                }
                            }
                        }
                        OutlinedTextField(
                            value = subject,
                            onValueChange = { subject = it },
                            label = { Text("বিষয় (Subject) *") },
                            placeholder = { Text("উদা: বাংলা ভাষা ও সাহিত্য") },
                            modifier = Modifier.fillMaxWidth(),
                            singleLine = true
                        )
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            OutlinedTextField(
                                value = subcategory,
                                onValueChange = { subcategory = it },
                                label = { Text("উপ-বিভাগ (ঐচ্ছিক)") },
                                placeholder = { Text("উদা: ব্যাকরণ") },
                                modifier = Modifier.weight(1f),
                                singleLine = true
                            )
                            OutlinedTextField(
                                value = topic,
                                onValueChange = { topic = it },
                                label = { Text("টপিক (Topic) *") },
                                placeholder = { Text("উদা: সন্ধি") },
                                modifier = Modifier.weight(1f),
                                singleLine = true
                            )
                        }
                    } else {
                        Text(
                            "প্রশ্ন ব্যাংক ক্যাটাগরি *",
                            style = MaterialTheme.typography.labelSmall,
                            fontWeight = FontWeight.SemiBold,
                            color = accent
                        )
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .horizontalScroll(rememberScrollState()),
                            horizontalArrangement = Arrangement.spacedBy(6.dp)
                        ) {
                            jobCategories.forEach { cat ->
                                FilterChip(
                                    selected = selectedJobCategory == cat,
                                    onClick = { selectedJobCategory = cat },
                                    label = { Text(cat, fontSize = 12.sp) }
                                )
                            }
                        }
                        OutlinedTextField(
                            value = examName,
                            onValueChange = { examName = it },
                            label = { Text("পরীক্ষার সেট / পদের নাম *") },
                            placeholder = { Text("উদা: সোনালী ব্যাংক অফিসার (২০২৬)") },
                            modifier = Modifier.fillMaxWidth(),
                            singleLine = true
                        )
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            OutlinedTextField(
                                value = examDate,
                                onValueChange = { examDate = it },
                                label = { Text("তারিখ / সাল (ঐচ্ছিক)") },
                                placeholder = { Text("উদা: 2026") },
                                modifier = Modifier.weight(1f),
                                singleLine = true
                            )
                            OutlinedTextField(
                                value = subject,
                                onValueChange = { subject = it },
                                label = { Text("বিষয় ট্যাগ (ঐচ্ছিক)") },
                                placeholder = { Text("উদা: সাধারণ জ্ঞান") },
                                modifier = Modifier.weight(1f),
                                singleLine = true
                            )
                        }
                    }

                    HorizontalDivider(modifier = Modifier.padding(vertical = 2.dp))

                    // Question & Options
                    OutlinedTextField(
                        value = questionText,
                        onValueChange = { questionText = it },
                        label = { Text("প্রশ্ন *") },
                        placeholder = { Text("প্রশ্নটি লিখুন...") },
                        modifier = Modifier.fillMaxWidth(),
                        minLines = 2,
                        maxLines = 4
                    )

                    val optValues = listOf(optionA, optionB, optionC, optionD)
                    val optSetters: List<(String) -> Unit> = listOf(
                        { optionA = it },
                        { optionB = it },
                        { optionC = it },
                        { optionD = it }
                    )

                    optValues.forEachIndexed { idx, optVal ->
                        val isCorrect = correctIndex == idx
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            Surface(
                                onClick = { correctIndex = idx },
                                shape = RoundedCornerShape(10.dp),
                                color = if (isCorrect) green.copy(alpha = 0.16f) else MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.5f),
                                border = BorderStroke(
                                    1.dp,
                                    if (isCorrect) green else MaterialTheme.colorScheme.outlineVariant
                                )
                            ) {
                                Row(
                                    modifier = Modifier.padding(horizontal = 10.dp, vertical = 10.dp),
                                    verticalAlignment = Alignment.CenterVertically
                                ) {
                                    if (isCorrect) {
                                        Icon(
                                            Icons.Default.CheckCircle,
                                            contentDescription = "সঠিক",
                                            tint = green,
                                            modifier = Modifier.size(16.dp)
                                        )
                                        Spacer(Modifier.width(4.dp))
                                    }
                                    Text(
                                        optionLabels[idx],
                                        fontWeight = FontWeight.Bold,
                                        fontSize = 13.sp,
                                        color = if (isCorrect) green else MaterialTheme.colorScheme.onSurface
                                    )
                                }
                            }
                            OutlinedTextField(
                                value = optVal,
                                onValueChange = optSetters[idx],
                                label = { Text("অপশন ${optionLabels[idx]} *") },
                                modifier = Modifier.weight(1f),
                                singleLine = true
                            )
                        }
                    }

                    OutlinedTextField(
                        value = explanation,
                        onValueChange = { explanation = it },
                        label = { Text("ব্যাখ্যা (ঐচ্ছিক)") },
                        placeholder = { Text("উত্তরের ব্যাখ্যা লিখুন...") },
                        modifier = Modifier.fillMaxWidth(),
                        minLines = 2,
                        maxLines = 4
                    )

                    // Difficulty & Importance
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .horizontalScroll(rememberScrollState()),
                        horizontalArrangement = Arrangement.spacedBy(6.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        listOf("Easy", "Medium", "Hard").forEach { diff ->
                            FilterChip(
                                selected = difficulty == diff,
                                onClick = { difficulty = diff },
                                label = { Text(diff, fontSize = 11.sp) }
                            )
                        }
                        Spacer(Modifier.width(4.dp))
                        listOf("1-Star", "2-Star", "3-Star").forEach { imp ->
                            FilterChip(
                                selected = importance == imp,
                                onClick = { importance = imp },
                                label = { Text(imp, fontSize = 11.sp) }
                            )
                        }
                    }
                }

                Spacer(Modifier.height(12.dp))

                // Action Buttons
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    TextButton(onClick = onDismiss) {
                        Text("বন্ধ করুন")
                    }
                    Spacer(Modifier.weight(1f))
                    OutlinedButton(
                        onClick = {
                            buildAndDispatch()
                            clearQuestionFields()
                        },
                        enabled = canSave,
                        shape = RoundedCornerShape(12.dp)
                    ) {
                        Icon(Icons.Default.AddCircle, null, modifier = Modifier.size(16.dp))
                        Spacer(Modifier.width(4.dp))
                        Text("আরও যোগ", fontSize = 12.sp)
                    }
                    Button(
                        onClick = {
                            buildAndDispatch()
                            onDismiss()
                        },
                        enabled = canSave,
                        shape = RoundedCornerShape(12.dp),
                        colors = ButtonDefaults.buttonColors(containerColor = accent)
                    ) {
                        Text("সেভ", fontSize = 12.sp, fontWeight = FontWeight.Bold)
                    }
                }
            }
        }
    }
}
