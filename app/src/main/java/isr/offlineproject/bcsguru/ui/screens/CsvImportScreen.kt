package isr.offlineproject.bcsguru.ui.screens

import android.content.Context
import androidx.compose.animation.*
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.automirrored.filled.PlaylistAddCheck
import androidx.compose.material.icons.filled.*
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import isr.offlineproject.bcsguru.model.Question
import isr.offlineproject.bcsguru.model.SyllabusNode
import isr.offlineproject.bcsguru.viewmodel.MainScreen
import isr.offlineproject.bcsguru.viewmodel.QuestionViewModel
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import isr.offlineproject.bcsguru.ui.theme.amoledAccent
import isr.offlineproject.bcsguru.ui.theme.amoledSurface
import isr.offlineproject.bcsguru.ui.theme.amoledText

/**
 * Flexible CSV Column Mapping
 */
private data class ColumnMapping(
    val topicIdx: Int? = null,
    val questionIdx: Int = 0,
    val option1Idx: Int = 1,
    val option2Idx: Int = 2,
    val option3Idx: Int = 3,
    val option4Idx: Int = 4,
    val correctAnswerIdx: Int = 5,
    val explanationIdx: Int? = 6,
    val difficultyIdx: Int? = 7,
    val importanceIdx: Int? = 8,
    val hasHeader: Boolean = true
)

private fun detectColumnMapping(firstLineFields: List<String>): ColumnMapping {
    val normalized = firstLineFields.map { it.trim().lowercase().replace("\"", "").replace(" ", "").replace("_", "") }

    var topicIdx: Int? = null
    var questionIdx = -1
    var option1Idx = -1
    var option2Idx = -1
    var option3Idx = -1
    var option4Idx = -1
    var correctAnswerIdx = -1
    var explanationIdx: Int? = null
    var difficultyIdx: Int? = null
    var importanceIdx: Int? = null

    for ((i, h) in normalized.withIndex()) {
        when {
            h in listOf("topic", "টপিক", "বিষয়", "বিষয়", "অধ্যায়", "অধ্যায়", "পাঠ", "chapter") -> topicIdx = i
            h in listOf("question", "questiontext", "প্রশ্ন", "q", "mcq") -> questionIdx = i
            h in listOf("option1", "opt1", "op1", "অপশন১", "অপশন1", "a") -> option1Idx = i
            h in listOf("option2", "opt2", "op2", "অপশন২", "অপশন2", "b") -> option2Idx = i
            h in listOf("option3", "opt3", "op3", "অপশন৩", "অপশন3", "c") -> option3Idx = i
            h in listOf("option4", "opt4", "op4", "অপশন৪", "অপশন4", "d") -> option4Idx = i
            h in listOf("correctanswer", "answer", "correct", "ans", "sothikuttor", "সঠিকউত্তর", "উত্তর") -> correctAnswerIdx = i
            h in listOf("explanation", "exp", "ব্যাখ্যা", "details", "expl") -> explanationIdx = i
            h in listOf("difficulty", "diff", "মান") -> difficultyIdx = i
            h in listOf("importance", "imp", "গুরুত্ব") -> importanceIdx = i
        }
    }

    if (questionIdx != -1 && option1Idx != -1 && option2Idx != -1 && option3Idx != -1 && option4Idx != -1 && correctAnswerIdx != -1) {
        return ColumnMapping(
            topicIdx = topicIdx,
            questionIdx = questionIdx,
            option1Idx = option1Idx,
            option2Idx = option2Idx,
            option3Idx = option3Idx,
            option4Idx = option4Idx,
            correctAnswerIdx = correctAnswerIdx,
            explanationIdx = explanationIdx,
            difficultyIdx = difficultyIdx,
            importanceIdx = importanceIdx,
            hasHeader = true
        )
    }

    // Support standard set_name, question_number, question, option1... header
    if (normalized.size >= 8 && normalized.getOrNull(0)?.contains("set") == true && (normalized.getOrNull(2) == "question" || normalized.getOrNull(2)?.contains("প্রশ্ন") == true)) {
        return ColumnMapping(
            topicIdx = null,
            questionIdx = 2,
            option1Idx = 3,
            option2Idx = 4,
            option3Idx = 5,
            option4Idx = 6,
            correctAnswerIdx = 7,
            explanationIdx = if (firstLineFields.size > 8) 8 else null,
            difficultyIdx = if (firstLineFields.size > 9) 9 else null,
            importanceIdx = if (firstLineFields.size > 10) 10 else null,
            hasHeader = true
        )
    }

    val isHeader = normalized.any {
        it.contains("question") || it.contains("option") || it.contains("correct") || it.contains("প্রশ্ন") || it.contains("উত্তর") || it.contains("topic") || it.contains("টপিক")
    }

    return ColumnMapping(
        topicIdx = null,
        questionIdx = 0,
        option1Idx = 1,
        option2Idx = 2,
        option3Idx = 3,
        option4Idx = 4,
        correctAnswerIdx = 5,
        explanationIdx = if (firstLineFields.size > 6) 6 else null,
        difficultyIdx = if (firstLineFields.size > 7) 7 else null,
        importanceIdx = if (firstLineFields.size > 8) 8 else null,
        hasHeader = isHeader
    )
}

/**
 * Parse correct answer value from string.
 * Supports digits (1-4, 0-3), English letters (A-D, a-d), Bengali digits (১-৪), Bengali letters (ক-ঘ), or option text.
 */
private fun parseCorrectAnswer(ansStr: String, options: List<String>): Int {
    val trimmed = ansStr.trim()
    val parseIntResult = trimmed.toIntOrNull()
    if (parseIntResult != null) {
        return if (parseIntResult in 1..4) parseIntResult - 1 else parseIntResult
    }

    if (trimmed.length == 1) {
        val ch = trimmed[0]
        when (ch) {
            in 'A'..'D' -> return ch - 'A'
            in 'a'..'d' -> return ch - 'a'
            '১' -> return 0
            '২' -> return 1
            '৩' -> return 2
            '৪' -> return 3
            'ক' -> return 0
            'খ' -> return 1
            'গ' -> return 2
            'ঘ' -> return 3
        }
    }

    val lower = trimmed.lowercase()
    options.forEachIndexed { index, option ->
        if (option.trim().lowercase() == lower) return index
    }
    options.forEachIndexed { index, option ->
        val optLower = option.trim().lowercase()
        if (optLower.isNotBlank() && (optLower.contains(lower) || lower.contains(optLower))) return index
    }

    return -1
}

/**
 * Split CSV content into individual records, respecting newlines within quotes.
 */
private fun splitCsvIntoRecords(csvContent: String): List<String> {
    val records = mutableListOf<String>()
    val current = StringBuilder()
    var inQuotes = false
    var i = 0
    while (i < csvContent.length) {
        val ch = csvContent[i]
        when {
            ch == '"' -> {
                current.append(ch)
                if (inQuotes && i + 1 < csvContent.length && csvContent[i + 1] == '"') {
                    current.append('"')
                    i++
                } else {
                    inQuotes = !inQuotes
                }
            }
            (ch == '\n' || ch == '\r') && !inQuotes -> {
                if (ch == '\r' && i + 1 < csvContent.length && csvContent[i + 1] == '\n') {
                    i++
                }
                val record = current.toString().trim()
                if (record.isNotBlank()) {
                    records.add(record)
                }
                current.clear()
            }
            else -> current.append(ch)
        }
        i++
    }
    val last = current.toString().trim()
    if (last.isNotBlank()) {
        records.add(last)
    }
    return records
}

/**
 * Parse a single CSV line respecting quoted fields.
 */
private fun parseCsvLine(line: String): List<String> {
    val result = mutableListOf<String>()
    val current = StringBuilder()
    var inQuotes = false
    var i = 0
    while (i < line.length) {
        val ch = line[i]
        when {
            ch == '"' && !inQuotes -> inQuotes = true
            ch == '"' && inQuotes -> {
                if (i + 1 < line.length && line[i + 1] == '"') {
                    current.append('"')
                    i++
                } else {
                    inQuotes = false
                }
            }
            ch == ',' && !inQuotes -> {
                result.add(current.toString().trim())
                current.clear()
            }
            else -> current.append(ch)
        }
        i++
    }
    result.add(current.toString().trim())
    return result
}

private data class ParsedQuestion(
    val rawTopic: String = "",
    val questionText: String,
    val options: List<String>,
    val correctAnswer: Int,
    val explanation: String,
    val difficulty: String,
    val importance: String,
    val lineNumber: Int,
    val isIncluded: Boolean = true,
    val error: String? = null
)

private data class SyllabusTopicInfo(
    val topicTitle: String,
    val subjectTitle: String,
    val categoryTitle: String,
    val subcategoryTitle: String,
    val fullPath: List<String>
)

private data class CsvTopicGroup(
    val rawTopicName: String,
    val questions: List<ParsedQuestion>,
    val isMatched: Boolean,
    val matchedSubject: String?,
    val matchedCategory: String?,
    val matchedSubcategory: String?,
    val matchedTopic: String?,
    val matchedFullPath: List<String>?,
    val suggestedTopics: List<SyllabusTopicInfo>,
    val isIncluded: Boolean, // if matched -> true by default, if not found -> false by default
    val isExpanded: Boolean = false
)

/**
 * Flattens the entire hierarchical syllabus tree into a searchable list of leaf topics.
 */
private fun flattenSyllabusTree(nodes: List<SyllabusNode>): List<SyllabusTopicInfo> {
    val result = mutableListOf<SyllabusTopicInfo>()
    for (subjectNode in nodes) {
        val subject = subjectNode.title
        fun traverse(node: SyllabusNode, path: List<String>) {
            val currentPath = path + node.title
            if (node.isTopic || node.children.isNullOrEmpty()) {
                val category = if (currentPath.size >= 2) currentPath[1] else subject
                val subcategory = if (currentPath.size >= 3) currentPath[2] else category
                result.add(
                    SyllabusTopicInfo(
                        topicTitle = node.title,
                        subjectTitle = subject,
                        categoryTitle = category,
                        subcategoryTitle = subcategory,
                        fullPath = currentPath
                    )
                )
            } else {
                node.children.forEach { child ->
                    traverse(child, currentPath)
                }
            }
        }
        subjectNode.children?.forEach { child ->
            traverse(child, listOf(subject))
        }
    }
    return result
}

private fun normalizeTopic(str: String): String {
    return str
        .replace(Regex("^[0-9০-৯]+\\.\\s*"), "") // strip leading numbers
        .replace("(", "").replace(")", "")
        .replace("-", "").replace("–", "").replace("—", "").replace("/", "")
        .replace(" ", "")
        .trim()
        .lowercase()
}

/**
 * Find the best match for rawTopic in the syllabus.
 * Returns Pair(matchedTopic, suggestions). If matchedTopic is null, rawTopic was not found.
 */
private fun findBestTopicMatch(
    rawTopic: String,
    allTopics: List<SyllabusTopicInfo>
): Pair<SyllabusTopicInfo?, List<SyllabusTopicInfo>> {
    val normRaw = normalizeTopic(rawTopic)
    if (normRaw.isBlank()) return null to emptyList()

    // 1. Exact match (normalized)
    val exact = allTopics.find { normalizeTopic(it.topicTitle) == normRaw }
    if (exact != null) {
        return exact to emptyList()
    }

    // 2. Contains match (either syllabus topic contains raw or raw contains syllabus topic)
    val containsMatches = allTopics.filter {
        val norm = normalizeTopic(it.topicTitle)
        norm.contains(normRaw) || normRaw.contains(norm)
    }
    if (containsMatches.isNotEmpty()) {
        val sorted = containsMatches.sortedBy { Math.abs(it.topicTitle.length - rawTopic.length) }
        val best = sorted.first()
        // If close match in length or subset
        if (Math.abs(best.topicTitle.length - rawTopic.length) <= 3 || normRaw.contains(normalizeTopic(best.topicTitle))) {
            return best to sorted.drop(1).take(4)
        }
    }

    // 3. Not directly found: calculate smart candidate suggestions based on keyword/token overlap
    val rawTokens = rawTopic.split(Regex("[\\s,–—/\\-]+")).filter { it.isNotBlank() && it.length > 1 }
    val scored = allTopics.map { topicInfo ->
        var score = 0
        val topicTokens = topicInfo.topicTitle.split(Regex("[\\s,–—/\\-]+")).filter { it.isNotBlank() && it.length > 1 }
        for (rt in rawTokens) {
            for (tt in topicTokens) {
                if (tt.equals(rt, ignoreCase = true)) score += 10
                else if (tt.contains(rt) || rt.contains(tt)) score += 5
            }
        }
        val normTopic = normalizeTopic(topicInfo.topicTitle)
        if (normTopic.contains(normRaw) || normRaw.contains(normTopic)) score += 7
        topicInfo to score
    }.filter { it.second > 0 }
     .sortedByDescending { it.second }
     .map { it.first }
     .distinctBy { it.topicTitle }

    val suggestions = if (scored.isNotEmpty()) {
        scored.take(5)
    } else {
        // Fallback suggestions: prominent syllabus topics
        allTopics.take(4)
    }

    return null to suggestions
}

private data class ParsedCsvResult(
    val questions: List<ParsedQuestion>,
    val errors: List<String>,
    val hasTopicColumn: Boolean
)

private fun parseCsvQuestions(csvContent: String): ParsedCsvResult {
    val lines = splitCsvIntoRecords(csvContent).filter { it.isNotBlank() }
    if (lines.isEmpty()) return ParsedCsvResult(emptyList(), listOf("CSV-এ কোনো ডাটা পাওয়া যায়নি"), false)

    val firstLineFields = parseCsvLine(lines[0])
    if (firstLineFields.size < 6 && lines.size > 1 && parseCsvLine(lines[1]).size < 6) {
        return ParsedCsvResult(emptyList(), listOf("CSV-এ কমপক্ষে ৬টি কলাম থাকতে হবে (প্রশ্ন, ৪টি অপশন, সঠিক উত্তর)"), false)
    }

    val mapping = detectColumnMapping(firstLineFields)
    val startIndex = if (mapping.hasHeader) 1 else 0

    val questions = mutableListOf<ParsedQuestion>()
    val errors = mutableListOf<String>()

    for (i in startIndex until lines.size) {
        val lineNum = i + 1
        val fields = parseCsvLine(lines[i])

        val maxRequiredIdx = maxOf(
            mapping.topicIdx ?: 0,
            mapping.questionIdx,
            mapping.option1Idx,
            mapping.option2Idx,
            mapping.option3Idx,
            mapping.option4Idx,
            mapping.correctAnswerIdx
        )
        if (fields.size <= maxRequiredIdx) {
            errors.add("লাইন $lineNum: প্রয়োজনীয় কলামগুলো অনুপস্থিত (পাওয়া গেছে ${fields.size}টি কলাম)")
            continue
        }

        val questionText = fields.getOrElse(mapping.questionIdx) { "" }.trim()
        if (questionText.isBlank()) {
            errors.add("লাইন $lineNum: প্রশ্ন খালি")
            continue
        }

        val opt1 = fields.getOrElse(mapping.option1Idx) { "" }.trim()
        val opt2 = fields.getOrElse(mapping.option2Idx) { "" }.trim()
        val opt3 = fields.getOrElse(mapping.option3Idx) { "" }.trim()
        val opt4 = fields.getOrElse(mapping.option4Idx) { "" }.trim()

        val options = listOf(opt1, opt2, opt3, opt4)
        if (options.any { it.isBlank() }) {
            errors.add("লাইন $lineNum: একটি বা একাধিক অপশন খালি")
            continue
        }

        val correctAnswerStr = fields.getOrElse(mapping.correctAnswerIdx) { "" }.trim()
        val correctAnswer = parseCorrectAnswer(correctAnswerStr, options)

        if (correctAnswer < 0 || correctAnswer > 3) {
            errors.add("লাইন $lineNum: সঠিক উত্তর অবৈধ ('$correctAnswerStr' — 1-4, A-D, ক-ঘ বা অপশন মিলতে হবে)")
            continue
        }

        val rawTopic = mapping.topicIdx?.let { fields.getOrElse(it) { "" } }?.trim() ?: ""
        val explanation = mapping.explanationIdx?.let { fields.getOrElse(it) { "" } }?.trim() ?: ""
        val difficultyStr = mapping.difficultyIdx?.let { fields.getOrElse(it) { "" } }?.trim() ?: "Medium"
        val importance = mapping.importanceIdx?.let { fields.getOrElse(it) { "" } }?.trim() ?: ""

        val normalizedDifficulty = when (difficultyStr.lowercase()) {
            "easy", "সহজ" -> "Easy"
            "medium", "মধ্যম" -> "Medium"
            "hard", "কঠিন" -> "Hard"
            else -> "Medium"
        }

        questions.add(
            ParsedQuestion(
                rawTopic = rawTopic,
                questionText = questionText,
                options = options,
                correctAnswer = correctAnswer,
                explanation = explanation,
                difficulty = normalizedDifficulty,
                importance = importance,
                lineNumber = lineNum,
                isIncluded = true
            )
        )
    }

    val hasTopicCol = mapping.topicIdx != null && questions.any { it.rawTopic.isNotBlank() }
    return ParsedCsvResult(questions, errors, hasTopicCol)
}

/**
 * Convert ParsedQuestion to Question model for the user database.
 */
private fun toQuestionModel(
    pq: ParsedQuestion,
    subject: String,
    category: String?,
    subcategory: String?,
    topic: String,
    index: Int
): Question {
    return Question(
        id = "user_csv_${System.currentTimeMillis()}_$index",
        question = pq.questionText,
        options = pq.options,
        correctAnswer = pq.correctAnswer,
        explanation = pq.explanation.ifBlank { null },
        subject = subject.ifBlank { "সাধারণ বিষয়" },
        difficulty = pq.difficulty,
        category = category?.ifBlank { null } ?: "সাধারণ",
        subcategory = subcategory?.ifBlank { null },
        topic = topic,
        importance = pq.importance.ifBlank { null },
        examName = null,
        examDate = null
    )
}

private suspend fun importTopicQuestions(
    context: Context,
    topicGroups: List<CsvTopicGroup>
): String {
    return withContext(Dispatchers.IO) {
        try {
            val db = isr.offlineproject.bcsguru.data.QuestionDatabase.getInstance(context)
            val allModels = mutableListOf<Question>()
            var totalTopicsCount = 0

            topicGroups.filter { it.isIncluded }.forEach { group ->
                val includedQuestions = group.questions.filter { it.isIncluded }
                if (includedQuestions.isNotEmpty()) {
                    totalTopicsCount++
                    val subject = group.matchedSubject?.ifBlank { "সাধারণ বিষয়" } ?: "সাধারণ বিষয়"
                    val subcategory = group.matchedSubcategory?.ifBlank { null }
                    val topic = group.matchedTopic?.ifBlank { group.rawTopicName } ?: group.rawTopicName

                    includedQuestions.forEachIndexed { qIdx, pq ->
                        allModels.add(
                            toQuestionModel(
                                pq = pq,
                                subject = subject,
                                category = group.matchedCategory ?: "সাধারণ",
                                subcategory = subcategory,
                                topic = topic,
                                index = allModels.size + qIdx
                            )
                        )
                    }
                }
            }

            if (allModels.isEmpty()) {
                return@withContext "কোনো প্রশ্ন নির্বাচন করা হয়নি।"
            }

            db.insertUserQuestions(allModels)

            "সফলভাবে $totalTopicsCount টি টপিকের মোট ${allModels.size}টি প্রশ্ন ব্যবহারকারী ডাটাবেজে যুক্ত হয়েছে!"
        } catch (e: Exception) {
            "ব্যর্থ: ${e.message ?: "অজানা ত্রুটি"}"
        }
    }
}

@Composable
private fun TopicSearchDialog(
    allTopics: List<SyllabusTopicInfo>,
    initialQuery: String,
    onTopicSelect: (SyllabusTopicInfo) -> Unit,
    onDismiss: () -> Unit
) {
    var searchQuery by remember { mutableStateOf(initialQuery) }
    val filteredTopics = remember(searchQuery) {
        val q = searchQuery.trim().lowercase()
        if (q.isBlank()) allTopics.take(30)
        else allTopics.filter {
            it.topicTitle.lowercase().contains(q) ||
            it.subjectTitle.lowercase().contains(q) ||
            it.subcategoryTitle.lowercase().contains(q)
        }.take(30)
    }

    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text("সিলেবাস থেকে টপিক নির্বাচন", fontWeight = FontWeight.Bold, fontSize = 16.sp) },
        text = {
            Column(modifier = Modifier.fillMaxWidth().heightIn(max = 400.dp)) {
                OutlinedTextField(
                    value = searchQuery,
                    onValueChange = { searchQuery = it },
                    placeholder = { Text("টপিক বা বিষয় খুঁজুন...") },
                    leadingIcon = { Icon(Icons.Default.Search, null) },
                    modifier = Modifier.fillMaxWidth(),
                    shape = RoundedCornerShape(10.dp),
                    singleLine = true
                )
                Spacer(Modifier.height(10.dp))
                LazyColumn(modifier = Modifier.weight(1f, fill = false)) {
                    items(filteredTopics) { topicInfo ->
                        Surface(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(vertical = 3.dp)
                                .clickable {
                                    onTopicSelect(topicInfo)
                                },
                            shape = RoundedCornerShape(8.dp),
                            color = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.5f)
                        ) {
                            Column(Modifier.padding(10.dp)) {
                                Text(
                                    topicInfo.topicTitle,
                                    fontWeight = FontWeight.Bold,
                                    fontSize = 13.sp,
                                    color = MaterialTheme.colorScheme.primary
                                )
                                Text(
                                    "${topicInfo.subjectTitle} ➔ ${topicInfo.subcategoryTitle}",
                                    fontSize = 11.sp,
                                    color = Color.Gray
                                )
                            }
                        }
                    }
                }
            }
        },
        confirmButton = {
            TextButton(onClick = onDismiss) {
                Text("বাতিল")
            }
        }
    )
}

// ── State ──

private data class CsvImportState(
    val csvContent: String = "",
    val parsedQuestions: List<ParsedQuestion> = emptyList(),
    val topicGroups: List<CsvTopicGroup> = emptyList(),
    val hasTopicColumn: Boolean = false,
    val errors: List<String> = emptyList(),
    val selectedSubject: String = "১. বাংলা ভাষা ও সাহিত্য",
    val selectedCategory: String = "ব্যবহারকারী",
    val selectedSubcategory: String = "",
    val selectedTopic: String = "",
    val customSubject: String = "",
    val customCategory: String = "",
    val customSubcategory: String = "",
    val customTopic: String = "",
    val isImporting: Boolean = false,
    val importResult: String? = null,
    val importSuccess: Boolean = false,
    val validated: Boolean = false
)

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun CsvImportScreen(
    viewModel: QuestionViewModel,
    sharedCsvContent: String
) {
    val context = LocalContext.current
    val scope = rememberCoroutineScope()
    var state by remember(sharedCsvContent) {
        mutableStateOf(CsvImportState(csvContent = sharedCsvContent))
    }
    val uiState by viewModel.uiState.collectAsState()

    // Parse on first composition
    LaunchedEffect(sharedCsvContent) {
        if (sharedCsvContent.isNotBlank() && !state.validated) {
            val parseResult = withContext(Dispatchers.Default) {
                parseCsvQuestions(sharedCsvContent)
            }
            val questions = parseResult.questions
            val hasTopic = parseResult.hasTopicColumn
            val groups = if (hasTopic) {
                val allTopics = flattenSyllabusTree(uiState.syllabusTree)
                questions.groupBy { it.rawTopic.trim() }
                    .filter { it.key.isNotBlank() }
                    .map { (topicName, qList) ->
                        val (match, suggestions) = findBestTopicMatch(topicName, allTopics)
                        CsvTopicGroup(
                            rawTopicName = topicName,
                            questions = qList,
                            isMatched = match != null,
                            matchedSubject = match?.subjectTitle,
                            matchedCategory = match?.categoryTitle ?: (if (match?.fullPath != null && match.fullPath.size >= 2) match.fullPath[1] else null),
                            matchedSubcategory = match?.subcategoryTitle,
                            matchedTopic = match?.topicTitle,
                            matchedFullPath = match?.fullPath,
                            suggestedTopics = suggestions,
                            isIncluded = match != null, // Matched topics are included, unmatched are ignored by default
                            isExpanded = false
                        )
                    }
            } else {
                emptyList()
            }

            state = state.copy(
                parsedQuestions = questions,
                topicGroups = groups,
                hasTopicColumn = hasTopic && groups.isNotEmpty(),
                errors = parseResult.errors,
                validated = true
            )
        }
    }

    // Effective metadata calculations
    val syllabusTree = uiState.syllabusTree
    val defaultSubjects = listOf(
        "১. বাংলা ভাষা ও সাহিত্য", "২. English Language & Literature",
        "৩. বাংলাদেশ বিষয়াবলি", "৪. আন্তর্জাতিক বিষয়াবলি",
        "৫. সাধারণ বিজ্ঞান", "৬. গাণিতিক যুক্তি",
        "৭. কম্পিউটার ও তথ্য প্রযুক্তি", "৮. ভূগোল, পরিবেশ ও দুর্যোগ ব্যবস্থাপনা",
        "৯. মানসিক দক্ষতা", "১০. নৈতিকতা, মূল্যবোধ ও সুশাসন"
    )
    val allSubjects = (syllabusTree.map { it.title } + defaultSubjects).distinct()

    val effectiveSubject = state.customSubject.ifBlank { state.selectedSubject }.ifBlank { allSubjects.firstOrNull() ?: "সাধারণ বিষয়" }
    val effectiveCategory = state.customCategory.ifBlank { state.selectedCategory }.ifBlank { "ব্যবহারকারী" }

    val cleanSubject = effectiveSubject.replace(Regex("^[0-9০-৯]+\\.\\s*"), "").trim()
    val subjectNode = syllabusTree.find { node ->
        val cleanNodeTitle = node.title.replace(Regex("^[0-9০-৯]+\\.\\s*"), "").trim()
        cleanNodeTitle.equals(cleanSubject, ignoreCase = true) ||
        cleanNodeTitle.contains(cleanSubject, ignoreCase = true) ||
        cleanSubject.contains(cleanNodeTitle, ignoreCase = true)
    }

    val subcategoriesList = subjectNode?.let { collectSubcategoriesFromNode(it) }?.distinct() ?: emptyList()
    val effectiveSubcategory = state.customSubcategory.ifBlank { state.selectedSubcategory }.ifBlank { subcategoriesList.firstOrNull() ?: "সাধারণ (General)" }

    val selectedSubcatNode = subjectNode?.let { root ->
        if (effectiveSubcategory.isNotBlank()) findSyllabusNodeByTitle(root, effectiveSubcategory) else null
    }

    val topicsFromTree = if (selectedSubcatNode != null) {
        collectLeafTopicsFromNode(selectedSubcatNode)
    } else if (subjectNode != null) {
        collectLeafTopicsFromNode(subjectNode)
    } else emptyList()

    val effectiveTopic = state.customTopic.ifBlank { state.selectedTopic }.ifBlank { topicsFromTree.firstOrNull() ?: "সাধারণ টপিক" }
    val isTopicValid = effectiveTopic.isNotBlank()

    var showDeleteUserDbDialog by remember { mutableStateOf(false) }
    var showConfirmDialog by remember { mutableStateOf(false) }
    var topicSearchForGroup by remember { mutableStateOf<String?>(null) }
    var selectedTopicFilter by remember { mutableStateOf("ALL") } // "ALL", "MATCHED", "UNMATCHED"

    val allSyllabusTopics = remember(syllabusTree) { flattenSyllabusTree(syllabusTree) }

    if (showDeleteUserDbDialog) {
        AlertDialog(
            onDismissRequest = { showDeleteUserDbDialog = false },
            title = { Text("ইম্পোর্টকৃত প্রশ্ন মুছবেন?") },
            text = { Text("শেয়ার করা CSV থেকে পূর্বের ইম্পোর্টকৃত সব প্রশ্ন (user_questions) ডাটাবেজ থেকে মুছে যাবে। মূল অ্যাপের প্রশ্ন অক্ষত থাকবে।") },
            confirmButton = {
                TextButton(onClick = {
                    showDeleteUserDbDialog = false
                    viewModel.deleteUserSharedDatabase {
                        android.widget.Toast.makeText(context, "ইম্পোর্টকৃত সব প্রশ্ন মুছে ফেলা হয়েছে", android.widget.Toast.LENGTH_SHORT).show()
                    }
                }) {
                    Text("হ্যাঁ, মুছুন", color = MaterialTheme.colorScheme.error)
                }
            },
            dismissButton = {
                TextButton(onClick = { showDeleteUserDbDialog = false }) {
                    Text("বাতিল")
                }
            }
        )
    }

    if (topicSearchForGroup != null) {
        TopicSearchDialog(
            allTopics = allSyllabusTopics,
            initialQuery = topicSearchForGroup ?: "",
            onTopicSelect = { selectedSyllabusTopic ->
                val groupName = topicSearchForGroup
                state = state.copy(
                    topicGroups = state.topicGroups.map { g ->
                        if (g.rawTopicName == groupName) {
                            g.copy(
                                isMatched = true,
                                isIncluded = true,
                                matchedSubject = selectedSyllabusTopic.subjectTitle,
                                matchedCategory = selectedSyllabusTopic.categoryTitle,
                                matchedSubcategory = selectedSyllabusTopic.subcategoryTitle,
                                matchedTopic = selectedSyllabusTopic.topicTitle,
                                matchedFullPath = selectedSyllabusTopic.fullPath
                            )
                        } else g
                    }
                )
                topicSearchForGroup = null
            },
            onDismiss = { topicSearchForGroup = null }
        )
    }

    if (showConfirmDialog) {
        val includedGroups = if (state.hasTopicColumn) {
            state.topicGroups.filter { it.isIncluded }
        } else {
            emptyList()
        }
        val totalIncludedQ = if (state.hasTopicColumn) {
            includedGroups.sumOf { g -> g.questions.count { it.isIncluded } }
        } else {
            state.parsedQuestions.size
        }
        val ignoredCount = state.topicGroups.count { !it.isIncluded }

        AlertDialog(
            onDismissRequest = { showConfirmDialog = false },
            icon = {
                Icon(
                    Icons.AutoMirrored.Filled.PlaylistAddCheck,
                    contentDescription = null,
                    tint = MaterialTheme.colorScheme.primary,
                    modifier = Modifier.size(36.dp)
                )
            },
            title = {
                Text(
                    "প্রশ্নগুলো ডাটাবেজে যুক্ত করবেন?",
                    fontWeight = FontWeight.Bold,
                    fontSize = 17.sp
                )
            },
            text = {
                Column(modifier = Modifier.fillMaxWidth().heightIn(max = 350.dp).verticalScroll(rememberScrollState())) {
                    Text(
                        if (state.hasTopicColumn)
                            "নির্বাচিত ${includedGroups.size}টি টপিকের মোট $totalIncludedQ টি প্রশ্ন আপনার ব্যবহারকারী ডাটাবেজে (User Database) যুক্ত হতে চলেছে।"
                        else
                            "মোট $totalIncludedQ টি প্রশ্ন '$effectiveTopic' টপিকে আপনার ব্যবহারকারী ডাটাবেজে যুক্ত হতে চলেছে।",
                        fontSize = 13.sp,
                        color = MaterialTheme.colorScheme.onSurface
                    )
                    Spacer(Modifier.height(12.dp))
                    if (state.hasTopicColumn) {
                        Surface(
                            color = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.5f),
                            shape = RoundedCornerShape(8.dp),
                            modifier = Modifier.fillMaxWidth()
                        ) {
                            Column(Modifier.padding(10.dp)) {
                                includedGroups.forEach { g ->
                                    val qCount = g.questions.count { it.isIncluded }
                                    Text(
                                        "• ${g.matchedTopic ?: g.rawTopicName}: $qCount টি প্রশ্ন (${g.matchedSubject ?: "সাধারণ বিষয়"})",
                                        fontSize = 12.sp,
                                        fontWeight = FontWeight.Medium,
                                        color = MaterialTheme.colorScheme.onSurfaceVariant
                                    )
                                }
                            }
                        }
                        if (ignoredCount > 0) {
                            Spacer(Modifier.height(8.dp))
                            Text(
                                "⚠️ বাদ দেওয়া হয়েছে: $ignoredCount টি টপিক (যেগুলো সিলেবাসে মেলেনি বা আনচেক করা)",
                                fontSize = 11.sp,
                                color = Color(0xFFB45309),
                                fontWeight = FontWeight.Medium
                            )
                        }
                    }
                    Spacer(Modifier.height(8.dp))
                    Text(
                        "💡 দ্রষ্টব্য: প্রশ্নগুলো মূল ডাটাবেজের সাথে কোনো সংঘর্ষ ছাড়াই আলাদা 'user_questions' টেবিলে সংরক্ষিত হবে।",
                        fontSize = 11.sp,
                        color = Color.Gray
                    )
                }
            },
            confirmButton = {
                Button(
                    onClick = {
                        showConfirmDialog = false
                        state = state.copy(isImporting = true)
                        scope.launch {
                            val result = withContext(Dispatchers.IO) {
                                if (state.hasTopicColumn) {
                                    importTopicQuestions(context, state.topicGroups)
                                } else {
                                    importCsvQuestions(
                                        context = context,
                                        questions = state.parsedQuestions,
                                        subject = effectiveSubject,
                                        category = effectiveCategory,
                                        subcategory = effectiveSubcategory.ifBlank { null },
                                        topic = effectiveTopic
                                    )
                                }
                            }
                            state = state.copy(
                                isImporting = false,
                                importResult = result,
                                importSuccess = result.startsWith("সফল")
                            )
                            if (result.startsWith("সফল")) {
                                viewModel.onCsvImportCompleted()
                                viewModel.clearSharedCsvContent()
                            }
                        }
                    },
                    colors = ButtonDefaults.buttonColors(containerColor = amoledAccent(Color(0xFF6366F1)))
                ) {
                    Text("হ্যাঁ, যুক্ত করুন", fontWeight = FontWeight.Bold)
                }
            },
            dismissButton = {
                TextButton(onClick = { showConfirmDialog = false }) {
                    Text("বাতিল")
                }
            }
        )
    }

    Scaffold(
        topBar = {
            TopAppBar(
                title = { Text("CSV ইম্পোর্ট") },
                navigationIcon = {
                    IconButton(onClick = { viewModel.navigateTo(MainScreen.HOME) }) {
                        Icon(Icons.AutoMirrored.Filled.ArrowBack, "Back")
                    }
                },
                actions = {
                    IconButton(onClick = { showDeleteUserDbDialog = true }) {
                        Icon(
                            Icons.Default.DeleteForever,
                            contentDescription = "ইউজার ডাটাবেজ মুছুন",
                            tint = amoledText(Color(0xFFEF4444))
                        )
                    }
                }
            )
        }
    ) { paddingValues ->
        Column(
            modifier = Modifier
                .padding(paddingValues)
                .fillMaxSize()
                .verticalScroll(rememberScrollState())
                .padding(16.dp),
            verticalArrangement = Arrangement.spacedBy(16.dp)
        ) {
            // ── Validation Status Card ──
            if (state.validated) {
                Card(
                    modifier = Modifier.fillMaxWidth(),
                    shape = RoundedCornerShape(12.dp),
                    colors = CardDefaults.cardColors(
                        containerColor = if (state.parsedQuestions.isNotEmpty()) amoledSurface(Color(0xFFF0FDF4))
                        else amoledSurface(Color(0xFFFEF2F2))
                    )
                ) {
                    Row(
                        modifier = Modifier.padding(16.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Icon(
                            if (state.parsedQuestions.isNotEmpty()) Icons.Default.CheckCircle else Icons.Default.ErrorOutline,
                            null,
                            tint = if (state.parsedQuestions.isNotEmpty()) amoledText(Color(0xFF059669)) else amoledText(Color(0xFFDC2626)),
                            modifier = Modifier.size(28.dp)
                        )
                        Spacer(Modifier.width(12.dp))
                        Column(Modifier.weight(1f)) {
                            if (state.hasTopicColumn) {
                                val matchedTopicsCount = state.topicGroups.count { it.isMatched }
                                val unmatchedTopicsCount = state.topicGroups.count { !it.isMatched }
                                Text(
                                    "✅ ${state.topicGroups.size}টি টপিকের মোট ${state.parsedQuestions.size}টি প্রশ্ন পার্স হয়েছে",
                                    fontWeight = FontWeight.Bold,
                                    fontSize = 14.sp,
                                    color = amoledAccent(Color(0xFF166534))
                                )
                                Text(
                                    "সিলেবাসে ম্যাচ করেছে: $matchedTopicsCount টি  |  মেলেনি: $unmatchedTopicsCount টি",
                                    fontSize = 11.sp,
                                    color = if (unmatchedTopicsCount > 0) amoledAccent(Color(0xFFB45309)) else amoledAccent(Color(0xFF15803D))
                                )
                            } else {
                                Text(
                                    if (state.parsedQuestions.isNotEmpty()) "✅ ${state.parsedQuestions.size}টি প্রশ্ন সফলভাবে পার্স হয়েছে"
                                    else "❌ কোনো বৈধ প্রশ্ন পাওয়া যায়নি",
                                    fontWeight = FontWeight.Bold,
                                    fontSize = 14.sp,
                                    color = if (state.parsedQuestions.isNotEmpty()) amoledAccent(Color(0xFF166534)) else amoledAccent(Color(0xFF991B1B))
                                )
                            }
                            if (state.errors.isNotEmpty()) {
                                Text(
                                    "${state.errors.size}টি ত্রুটি পাওয়া গেছে",
                                    fontSize = 11.sp,
                                    color = amoledAccent(Color(0xFFDC2626))
                                )
                            }
                        }
                    }
                }

                // Error breakdown
                if (state.errors.isNotEmpty()) {
                    Card(
                        modifier = Modifier.fillMaxWidth(),
                        shape = RoundedCornerShape(12.dp),
                        colors = CardDefaults.cardColors(containerColor = amoledSurface(Color(0xFFFFFBEB)))
                    ) {
                        Column(Modifier.padding(16.dp)) {
                            Text(
                                "পার্সিং ত্রুটি (${state.errors.size}টি):",
                                fontWeight = FontWeight.Bold,
                                fontSize = 13.sp,
                                color = amoledAccent(Color(0xFFB45309))
                            )
                            Spacer(Modifier.height(6.dp))
                            state.errors.take(10).forEach { err ->
                                Text(
                                    "• $err",
                                    fontSize = 11.sp,
                                    color = amoledAccent(Color(0xFFB45309)),
                                    lineHeight = 16.sp
                                )
                            }
                            if (state.errors.size > 10) {
                                Text(
                                    "... এবং আরও ${state.errors.size - 10}টি সমস্যা",
                                    fontSize = 11.sp,
                                    color = Color.Gray
                                )
                            }
                        }
                    }
                }

                // ── BRANCH 1: Multi-Topic Ingestion & Review ──
                if (state.hasTopicColumn && state.topicGroups.isNotEmpty()) {
                    // Filter Chips Row
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        FilterChip(
                            selected = selectedTopicFilter == "ALL",
                            onClick = { selectedTopicFilter = "ALL" },
                            label = { Text("সব টপিক (${state.topicGroups.size})", fontSize = 11.sp) }
                        )
                        FilterChip(
                            selected = selectedTopicFilter == "MATCHED",
                            onClick = { selectedTopicFilter = "MATCHED" },
                            label = { Text("ম্যাচ করা (${state.topicGroups.count { it.isMatched }})", fontSize = 11.sp) }
                        )
                        FilterChip(
                            selected = selectedTopicFilter == "UNMATCHED",
                            onClick = { selectedTopicFilter = "UNMATCHED" },
                            label = { Text("মেলেনি / বাদ (${state.topicGroups.count { !it.isMatched }})", fontSize = 11.sp) }
                        )
                    }

                    val filteredGroups = when (selectedTopicFilter) {
                        "MATCHED" -> state.topicGroups.filter { it.isMatched }
                        "UNMATCHED" -> state.topicGroups.filter { !it.isMatched }
                        else -> state.topicGroups
                    }

                    // Topic Accordion Cards
                    filteredGroups.forEach { group ->
                        Card(
                            modifier = Modifier.fillMaxWidth(),
                            shape = RoundedCornerShape(14.dp),
                            colors = CardDefaults.cardColors(
                                containerColor = if (group.isMatched) amoledSurface(Color(0xFFF8FAFC)) else amoledSurface(Color(0xFFFFFBEB))
                            ),
                            border = BorderStroke(
                                1.dp,
                                if (group.isMatched) Color(0xFF10B981).copy(alpha = 0.5f) else Color(0xFFF59E0B).copy(alpha = 0.5f)
                            )
                        ) {
                            Column(Modifier.padding(14.dp)) {
                                // Header Row
                                Row(verticalAlignment = Alignment.CenterVertically) {
                                    Checkbox(
                                        checked = group.isIncluded,
                                        onCheckedChange = { isChecked ->
                                            state = state.copy(
                                                topicGroups = state.topicGroups.map {
                                                    if (it.rawTopicName == group.rawTopicName) it.copy(isIncluded = isChecked) else it
                                                }
                                            )
                                        }
                                    )
                                    Spacer(Modifier.width(4.dp))
                                    Column(Modifier.weight(1f)) {
                                        Row(verticalAlignment = Alignment.CenterVertically) {
                                            Text(
                                                group.rawTopicName,
                                                fontWeight = FontWeight.Bold,
                                                fontSize = 15.sp,
                                                color = amoledText(Color(0xFF0F172A))
                                            )
                                            Spacer(Modifier.width(8.dp))
                                            Surface(
                                                shape = RoundedCornerShape(12.dp),
                                                color = if (group.isMatched) Color(0xFFDCFCE7) else Color(0xFFFEF3C7)
                                            ) {
                                                Text(
                                                    "${group.questions.count { it.isIncluded }}/${group.questions.size}টি প্রশ্ন",
                                                    fontSize = 11.sp,
                                                    fontWeight = FontWeight.SemiBold,
                                                    color = if (group.isMatched) Color(0xFF166534) else Color(0xFFB45309),
                                                    modifier = Modifier.padding(horizontal = 8.dp, vertical = 2.dp)
                                                )
                                            }
                                        }
                                        Spacer(Modifier.height(3.dp))
                                        if (group.isMatched) {
                                            Text(
                                                "✓ সিলেবাসে ম্যাচ করেছে: ${group.matchedSubject ?: ""} ➔ ${group.matchedTopic ?: ""}",
                                                fontSize = 11.sp,
                                                color = amoledAccent(Color(0xFF059669)),
                                                fontWeight = FontWeight.Medium
                                            )
                                        } else {
                                            Text(
                                                "⚠️ সিলেবাসে মেলেনি (আপাতত বাদ দেওয়া হয়েছে)",
                                                fontSize = 11.sp,
                                                color = amoledAccent(Color(0xFFD97706)),
                                                fontWeight = FontWeight.SemiBold
                                            )
                                        }
                                    }
                                    IconButton(onClick = {
                                        state = state.copy(
                                            topicGroups = state.topicGroups.map {
                                                if (it.rawTopicName == group.rawTopicName) it.copy(isExpanded = !it.isExpanded) else it
                                            }
                                        )
                                    }) {
                                        Icon(
                                            if (group.isExpanded) Icons.Default.KeyboardArrowUp else Icons.Default.KeyboardArrowDown,
                                            contentDescription = if (group.isExpanded) "সংকুচিত করুন" else "প্রসারিত করুন"
                                        )
                                    }
                                }

                                // Suggestions Box for Unmatched Topics
                                if (!group.isMatched) {
                                    Spacer(Modifier.height(8.dp))
                                    Surface(
                                        color = amoledSurface(Color(0xFFFEF9C3)),
                                        shape = RoundedCornerShape(8.dp),
                                        modifier = Modifier.fillMaxWidth()
                                    ) {
                                        Column(Modifier.padding(10.dp)) {
                                            Text(
                                                "💡 প্রস্তাবিত ম্যাচিং টপিকসমূহ (ট্যাপ করে যুক্ত করুন):",
                                                fontSize = 12.sp,
                                                fontWeight = FontWeight.Bold,
                                                color = Color(0xFF854D0E)
                                            )
                                            Spacer(Modifier.height(6.dp))
                                            if (group.suggestedTopics.isNotEmpty()) {
                                                LazyRow(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                                                    items(group.suggestedTopics) { sug ->
                                                        AssistChip(
                                                            onClick = {
                                                                state = state.copy(
                                                                    topicGroups = state.topicGroups.map { g ->
                                                                        if (g.rawTopicName == group.rawTopicName) {
                                                                            g.copy(
                                                                                isMatched = true,
                                                                                isIncluded = true,
                                                                                matchedSubject = sug.subjectTitle,
                                                                                matchedCategory = sug.categoryTitle,
                                                                                matchedSubcategory = sug.subcategoryTitle,
                                                                                matchedTopic = sug.topicTitle,
                                                                                matchedFullPath = sug.fullPath
                                                                            )
                                                                        } else g
                                                                    }
                                                                )
                                                            },
                                                            label = {
                                                                Text(
                                                                    "${sug.topicTitle} (${sug.subjectTitle.replace(Regex("^[0-9০-৯]+\\.\\s*"), "")})",
                                                                    fontSize = 11.sp
                                                                )
                                                            },
                                                            leadingIcon = {
                                                                Icon(Icons.Default.Add, null, modifier = Modifier.size(14.dp))
                                                            }
                                                        )
                                                    }
                                                }
                                            }
                                            Spacer(Modifier.height(6.dp))
                                            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                                                TextButton(
                                                    onClick = { topicSearchForGroup = group.rawTopicName },
                                                    contentPadding = PaddingValues(horizontal = 8.dp, vertical = 4.dp)
                                                ) {
                                                    Icon(Icons.Default.Search, null, modifier = Modifier.size(14.dp))
                                                    Spacer(Modifier.width(4.dp))
                                                    Text("সিলেবাস থেকে খুঁজুন", fontSize = 11.sp)
                                                }
                                                TextButton(
                                                    onClick = {
                                                        state = state.copy(
                                                            topicGroups = state.topicGroups.map { g ->
                                                                if (g.rawTopicName == group.rawTopicName) {
                                                                    g.copy(
                                                                        isMatched = true,
                                                                        isIncluded = true,
                                                                        matchedSubject = effectiveSubject,
                                                                        matchedCategory = "ব্যবহারকারী",
                                                                        matchedSubcategory = effectiveSubcategory,
                                                                        matchedTopic = group.rawTopicName,
                                                                        matchedFullPath = listOf(effectiveSubject, group.rawTopicName)
                                                                    )
                                                                } else g
                                                            }
                                                        )
                                                    },
                                                    contentPadding = PaddingValues(horizontal = 8.dp, vertical = 4.dp)
                                                ) {
                                                    Text("কাস্টম টপিক হিসেবে রাখুন", fontSize = 11.sp)
                                                }
                                            }
                                        }
                                    }
                                }

                                // Questions List Review
                                if (group.isExpanded) {
                                    Spacer(Modifier.height(10.dp))
                                    HorizontalDivider(color = Color.LightGray.copy(alpha = 0.5f))
                                    Spacer(Modifier.height(8.dp))
                                    Row(
                                        modifier = Modifier.fillMaxWidth(),
                                        horizontalArrangement = Arrangement.SpaceBetween,
                                        verticalAlignment = Alignment.CenterVertically
                                    ) {
                                        Text(
                                            "প্রশ্নগুলো প্রিভিউ (${group.questions.size}টি):",
                                            fontWeight = FontWeight.Bold,
                                            fontSize = 12.sp,
                                            color = Color.Gray
                                        )
                                        TextButton(onClick = {
                                            val allSelected = group.questions.all { it.isIncluded }
                                            state = state.copy(
                                                topicGroups = state.topicGroups.map { g ->
                                                    if (g.rawTopicName == group.rawTopicName) {
                                                        g.copy(questions = g.questions.map { it.copy(isIncluded = !allSelected) })
                                                    } else g
                                                }
                                            )
                                        }) {
                                            Text(
                                                if (group.questions.all { it.isIncluded }) "সব আনচেক করুন" else "সব চেক করুন",
                                                fontSize = 11.sp
                                            )
                                        }
                                    }
                                    Spacer(Modifier.height(6.dp))

                                    group.questions.forEachIndexed { qIdx, pq ->
                                        Column(
                                            modifier = Modifier
                                                .fillMaxWidth()
                                                .padding(vertical = 4.dp)
                                                .background(
                                                    amoledSurface(Color(0xFFF1F5F9)),
                                                    RoundedCornerShape(8.dp)
                                                )
                                                .padding(10.dp)
                                        ) {
                                            Row(verticalAlignment = Alignment.Top) {
                                                Checkbox(
                                                    checked = pq.isIncluded,
                                                    onCheckedChange = { isChecked ->
                                                        state = state.copy(
                                                            topicGroups = state.topicGroups.map { g ->
                                                                if (g.rawTopicName == group.rawTopicName) {
                                                                    val updated = g.questions.toMutableList()
                                                                    updated[qIdx] = pq.copy(isIncluded = isChecked)
                                                                    g.copy(questions = updated)
                                                                } else g
                                                            }
                                                        )
                                                    },
                                                    modifier = Modifier.size(24.dp).padding(end = 4.dp)
                                                )
                                                Spacer(Modifier.width(6.dp))
                                                Column(Modifier.weight(1f)) {
                                                    Text(
                                                        "${qIdx + 1}. ${pq.questionText}",
                                                        fontWeight = FontWeight.SemiBold,
                                                        fontSize = 13.sp,
                                                        color = amoledText(Color(0xFF0F172A))
                                                    )
                                                }
                                            }
                                            Spacer(Modifier.height(6.dp))

                                            // Options
                                            Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
                                                pq.options.forEachIndexed { optIdx, optText ->
                                                    val isCorrect = optIdx == pq.correctAnswer
                                                    Surface(
                                                        color = if (isCorrect) amoledSurface(Color(0xFFDCFCE7)) else amoledSurface(Color.White),
                                                        shape = RoundedCornerShape(6.dp),
                                                        border = if (isCorrect) BorderStroke(1.dp, Color(0xFF10B981)) else null,
                                                        modifier = Modifier.fillMaxWidth()
                                                    ) {
                                                        Row(
                                                            modifier = Modifier.padding(horizontal = 8.dp, vertical = 4.dp),
                                                            verticalAlignment = Alignment.CenterVertically
                                                        ) {
                                                            Text(
                                                                "${'A' + optIdx}) ",
                                                                fontWeight = if (isCorrect) FontWeight.Bold else FontWeight.Normal,
                                                                fontSize = 12.sp,
                                                                color = if (isCorrect) Color(0xFF15803D) else Color.Gray
                                                            )
                                                            Text(
                                                                optText,
                                                                fontWeight = if (isCorrect) FontWeight.Bold else FontWeight.Normal,
                                                                fontSize = 12.sp,
                                                                color = if (isCorrect) Color(0xFF15803D) else amoledText(Color(0xFF334155)),
                                                                modifier = Modifier.weight(1f)
                                                            )
                                                            if (isCorrect) {
                                                                Icon(
                                                                    Icons.Default.CheckCircle,
                                                                    null,
                                                                    tint = Color(0xFF16A34A),
                                                                    modifier = Modifier.size(14.dp)
                                                                )
                                                            }
                                                        }
                                                    }
                                                }
                                            }

                                            // Explanation
                                            if (pq.explanation.isNotBlank()) {
                                                Spacer(Modifier.height(6.dp))
                                                Surface(
                                                    color = amoledSurface(Color(0xFFEFF6FF)),
                                                    shape = RoundedCornerShape(6.dp),
                                                    modifier = Modifier.fillMaxWidth()
                                                ) {
                                                    Row(modifier = Modifier.padding(8.dp), verticalAlignment = Alignment.Top) {
                                                        Icon(
                                                            Icons.Default.Info,
                                                            null,
                                                            tint = Color(0xFF2563EB),
                                                            modifier = Modifier.size(14.dp).padding(top = 1.dp)
                                                        )
                                                        Spacer(Modifier.width(6.dp))
                                                        Text(
                                                            pq.explanation,
                                                            fontSize = 11.sp,
                                                            color = Color(0xFF1E40AF),
                                                            lineHeight = 16.sp
                                                        )
                                                    }
                                                }
                                            }

                                            // Badges
                                            Row(
                                                modifier = Modifier.padding(top = 6.dp),
                                                horizontalArrangement = Arrangement.spacedBy(6.dp)
                                            ) {
                                                if (pq.difficulty.isNotBlank()) {
                                                    Surface(
                                                        color = Color.LightGray.copy(alpha = 0.3f),
                                                        shape = RoundedCornerShape(4.dp)
                                                    ) {
                                                        Text(
                                                            "মান: ${pq.difficulty}",
                                                            fontSize = 10.sp,
                                                            modifier = Modifier.padding(horizontal = 6.dp, vertical = 2.dp)
                                                        )
                                                    }
                                                }
                                                if (pq.importance.isNotBlank()) {
                                                    Surface(
                                                        color = Color(0xFFFEF3C7),
                                                        shape = RoundedCornerShape(4.dp)
                                                    ) {
                                                        Text(
                                                            "গুরুত্ব: ${pq.importance}",
                                                            fontSize = 10.sp,
                                                            color = Color(0xFF92400E),
                                                            fontWeight = FontWeight.SemiBold,
                                                            modifier = Modifier.padding(horizontal = 6.dp, vertical = 2.dp)
                                                        )
                                                    }
                                                }
                                            }
                                        }
                                    }
                                }
                            }
                        }
                    }

                    // Bottom Action Card for Multi-Topic Mode
                    val totalSelectedQ = state.topicGroups.filter { it.isIncluded }.sumOf { g -> g.questions.count { it.isIncluded } }
                    val totalSelectedTopics = state.topicGroups.count { it.isIncluded && it.questions.any { q -> q.isIncluded } }

                    Card(
                        modifier = Modifier.fillMaxWidth(),
                        shape = RoundedCornerShape(14.dp),
                        colors = CardDefaults.cardColors(containerColor = amoledSurface(Color.White)),
                        elevation = CardDefaults.cardElevation(defaultElevation = 3.dp)
                    ) {
                        Column(Modifier.padding(16.dp)) {
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.SpaceBetween,
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Column {
                                    Text("নির্বাচিত প্রশ্নসমূহ:", fontSize = 12.sp, color = Color.Gray)
                                    Text(
                                        "$totalSelectedTopics টি টপিকের মোট $totalSelectedQ টি প্রশ্ন",
                                        fontWeight = FontWeight.Bold,
                                        fontSize = 16.sp,
                                        color = amoledText(Color(0xFF0F172A))
                                    )
                                }
                                Surface(
                                    shape = RoundedCornerShape(8.dp),
                                    color = Color(0xFFDCFCE7)
                                ) {
                                    Text(
                                        "ইউজার ডাটাবেজ",
                                        fontSize = 11.sp,
                                        fontWeight = FontWeight.Bold,
                                        color = Color(0xFF166534),
                                        modifier = Modifier.padding(horizontal = 8.dp, vertical = 4.dp)
                                    )
                                }
                            }
                            Spacer(Modifier.height(12.dp))
                            Button(
                                onClick = { showConfirmDialog = true },
                                modifier = Modifier.fillMaxWidth().height(52.dp),
                                enabled = totalSelectedQ > 0 && !state.isImporting,
                                shape = RoundedCornerShape(12.dp),
                                colors = ButtonDefaults.buttonColors(containerColor = amoledAccent(Color(0xFF6366F1)))
                            ) {
                                if (state.isImporting) {
                                    CircularProgressIndicator(modifier = Modifier.size(20.dp), strokeWidth = 2.dp, color = Color.White)
                                    Spacer(Modifier.width(10.dp))
                                    Text("ডাটাবেজে যুক্ত হচ্ছে...")
                                } else {
                                    Icon(Icons.AutoMirrored.Filled.PlaylistAddCheck, null)
                                    Spacer(Modifier.width(8.dp))
                                    Text("রিভিউ সম্পন্ন ও ডাটাবেজে যুক্ত করুন ($totalSelectedQ টি)", fontSize = 15.sp, fontWeight = FontWeight.Bold)
                                }
                            }
                        }
                    }
                } else {
                    // ── BRANCH 2: Fallback Single-Topic Selection (when CSV has no Topic column) ──
                    Card(
                        modifier = Modifier.fillMaxWidth(),
                        shape = RoundedCornerShape(14.dp),
                        colors = CardDefaults.cardColors(containerColor = amoledSurface(Color.White)),
                        elevation = CardDefaults.cardElevation(defaultElevation = 2.dp)
                    ) {
                        Column(Modifier.padding(16.dp)) {
                            Row(verticalAlignment = Alignment.CenterVertically) {
                                Icon(
                                    Icons.Default.AccountTree,
                                    contentDescription = null,
                                    tint = amoledAccent(Color(0xFF6366F1)),
                                    modifier = Modifier.size(22.dp)
                                )
                                Spacer(Modifier.width(8.dp))
                                Column {
                                    Text(
                                        "টপিক ও বিষয় নির্বাচন (Tree Hierarchy)",
                                        fontWeight = FontWeight.Bold,
                                        fontSize = 15.sp,
                                        color = amoledText(Color(0xFF1E293B))
                                    )
                                    Text(
                                        "গাছ (Tree) ক্রমানুসারে আপনার প্রশ্নের বিষয়, ক্যাটাগরি, সাব-ক্যাটাগরি ও টপিক নির্বাচন করুন।",
                                        fontSize = 11.sp,
                                        color = Color.Gray
                                    )
                                }
                            }

                            Spacer(Modifier.height(16.dp))

                            // Node 1: Subject
                            TreeSubjectNode(
                                selectedSubject = effectiveSubject,
                                subjectsList = allSubjects,
                                onSubjectSelect = { subj ->
                                    state = state.copy(selectedSubject = subj, customSubject = "", selectedSubcategory = "", selectedTopic = "")
                                }
                            )

                            Spacer(Modifier.height(12.dp))

                            val categoriesList = listOf("ব্যবহারকারী", "বিসিএস প্রিলি", "চাকরি ভিত্তিক", "প্রাথমিক শিক্ষক নিয়োগ")

                            // Node 2: Category (Default to 'ব্যবহারকারী' / User)
                            TreeCategoryNode(
                                selectedCategory = effectiveCategory,
                                categoriesList = categoriesList,
                                onCategorySelect = { cat ->
                                    state = state.copy(selectedCategory = cat, customCategory = "")
                                }
                            )

                            Spacer(Modifier.height(12.dp))

                            // Node 3: Subcategory (populated dynamically from Syllabus Tree)
                            TreeSubcategoryNode(
                                selectedSubcategory = effectiveSubcategory,
                                subcategoriesList = subcategoriesList,
                                onSubcategorySelect = { subcat ->
                                    state = state.copy(selectedSubcategory = subcat, customSubcategory = "", selectedTopic = "")
                                }
                            )

                            Spacer(Modifier.height(12.dp))

                            // Node 4: Topic (MANDATORY - populated dynamically from Syllabus Tree)
                            TreeTopicNode(
                                selectedTopic = effectiveTopic,
                                topicsList = topicsFromTree.distinct(),
                                isError = !isTopicValid,
                                onTopicSelect = { topic ->
                                    state = state.copy(selectedTopic = topic, customTopic = "")
                                }
                            )

                            if (!isTopicValid) {
                                Spacer(Modifier.height(6.dp))
                                Row(
                                    verticalAlignment = Alignment.CenterVertically,
                                    modifier = Modifier.padding(start = 28.dp)
                                ) {
                                    Icon(
                                        Icons.Default.Warning,
                                        contentDescription = null,
                                        tint = amoledAccent(Color(0xFFDC2626)),
                                        modifier = Modifier.size(14.dp)
                                    )
                                    Spacer(Modifier.width(4.dp))
                                    Text(
                                        "টপিক নির্বাচন করা বা নতুন টপিকের নাম লেখা বাধ্যতামূলক (Mandatory)",
                                        fontSize = 11.sp,
                                        color = amoledAccent(Color(0xFFDC2626)),
                                        fontWeight = FontWeight.SemiBold
                                    )
                                }
                            }

                            // Summary preview badge
                            Spacer(Modifier.height(14.dp))
                            Surface(
                                color = amoledSurface(Color(0xFFF1F5F9)),
                                shape = RoundedCornerShape(8.dp),
                                modifier = Modifier.fillMaxWidth()
                            ) {
                                Column(Modifier.padding(10.dp)) {
                                    Text(
                                        "📍 ট্রি লোকেশন:",
                                        fontSize = 11.sp,
                                        fontWeight = FontWeight.Bold,
                                        color = Color(0xFF475569)
                                    )
                                    Spacer(Modifier.height(2.dp))
                                    Text(
                                        "📚 $effectiveSubject ➔ 📁 $effectiveCategory" +
                                                (if (effectiveSubcategory.isNotBlank()) " ➔ 📂 $effectiveSubcategory" else "") +
                                                " ➔ 🎯 ${effectiveTopic.ifBlank { "(টপিক নির্বাচন করুন)" }}",
                                        fontSize = 12.sp,
                                        fontWeight = FontWeight.Medium,
                                        color = amoledText(Color(0xFF1E293B))
                                    )
                                }
                            }
                        }
                    }

                    // Preview of parsed questions
                    if (state.parsedQuestions.isNotEmpty()) {
                        Card(
                            modifier = Modifier.fillMaxWidth(),
                            shape = RoundedCornerShape(12.dp),
                            colors = CardDefaults.cardColors(containerColor = amoledSurface(Color.White))
                        ) {
                            Column(Modifier.padding(16.dp)) {
                                Text(
                                    "প্রশ্ন প্রিভিউ (প্রথম ৫টি)",
                                    fontWeight = FontWeight.Bold,
                                    fontSize = 14.sp
                                )
                                Spacer(Modifier.height(8.dp))

                                state.parsedQuestions.take(5).forEachIndexed { idx, pq ->
                                    Column(
                                        modifier = Modifier
                                            .fillMaxWidth()
                                            .padding(vertical = 4.dp)
                                            .background(
                                                amoledSurface(Color(0xFFF8FAFC)),
                                                RoundedCornerShape(8.dp)
                                            )
                                            .padding(10.dp)
                                    ) {
                                        Text(
                                            "${idx + 1}. ${pq.questionText}",
                                            fontWeight = FontWeight.Medium,
                                            fontSize = 13.sp,
                                            maxLines = 2,
                                            overflow = TextOverflow.Ellipsis
                                        )
                                        Spacer(Modifier.height(2.dp))
                                        Text(
                                            pq.options.mapIndexed { oi, opt ->
                                                "${'A' + oi}) $opt"
                                            }.joinToString("  |  "),
                                            fontSize = 11.sp,
                                            color = Color.Gray,
                                            maxLines = 1,
                                            overflow = TextOverflow.Ellipsis
                                        )
                                        Row(verticalAlignment = Alignment.CenterVertically) {
                                            Text(
                                                "✓ সঠিক: ${pq.correctAnswer + 1}",
                                                fontSize = 10.sp,
                                                color = amoledAccent(Color(0xFF059669)),
                                                fontWeight = FontWeight.Bold
                                            )
                                            if (pq.difficulty.isNotBlank()) {
                                                Text(
                                                    "  •  ${pq.difficulty}",
                                                    fontSize = 10.sp,
                                                    color = Color.Gray
                                                )
                                            }
                                        }
                                    }
                                }

                                if (state.parsedQuestions.size > 5) {
                                    Text(
                                        "... এবং আরও ${state.parsedQuestions.size - 5}টি প্রশ্ন",
                                        fontSize = 11.sp,
                                        color = Color.Gray,
                                        modifier = Modifier.padding(top = 4.dp)
                                    )
                                }
                            }
                        }
                    }

                    // Import Button for Single-Topic
                    Button(
                        onClick = { showConfirmDialog = true },
                        modifier = Modifier.fillMaxWidth().height(52.dp),
                        enabled = state.parsedQuestions.isNotEmpty() && !state.isImporting && isTopicValid,
                        shape = RoundedCornerShape(12.dp),
                        colors = ButtonDefaults.buttonColors(containerColor = amoledAccent(Color(0xFF6366F1)))
                    ) {
                        if (state.isImporting) {
                            CircularProgressIndicator(
                                modifier = Modifier.size(20.dp),
                                strokeWidth = 2.dp,
                                color = Color.White
                            )
                            Spacer(Modifier.width(10.dp))
                            Text("ডাটাবেজে যুক্ত হচ্ছে...")
                        } else {
                            Icon(Icons.Default.Download, null)
                            Spacer(Modifier.width(8.dp))
                            Text("ডাটাবেজে প্রশ্ন যুক্ত করুন (${state.parsedQuestions.size}টি)", fontSize = 15.sp)
                        }
                    }
                }

                // Result Card
                state.importResult?.let { result ->
                    Card(
                        modifier = Modifier.fillMaxWidth(),
                        shape = RoundedCornerShape(12.dp),
                        colors = CardDefaults.cardColors(
                            containerColor = if (state.importSuccess) amoledSurface(Color(0xFFF0FDF4)) else amoledSurface(Color(0xFFFEF2F2))
                        )
                    ) {
                        Row(
                            modifier = Modifier.padding(16.dp),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Icon(
                                if (state.importSuccess) Icons.Default.CheckCircle else Icons.Default.ErrorOutline,
                                null,
                                tint = if (state.importSuccess) amoledAccent(Color(0xFF059669)) else amoledAccent(Color(0xFFDC2626)),
                                modifier = Modifier.size(24.dp)
                            )
                            Spacer(Modifier.width(10.dp))
                            Column(Modifier.weight(1f)) {
                                Text(
                                    result,
                                    fontSize = 13.sp,
                                    fontWeight = FontWeight.Medium,
                                    color = if (state.importSuccess) amoledAccent(Color(0xFF166534)) else amoledAccent(Color(0xFF991B1B))
                                )
                            }
                        }
                    }

                    if (state.importSuccess) {
                        Button(
                            onClick = { viewModel.navigateTo(MainScreen.HOME) },
                            modifier = Modifier.fillMaxWidth(),
                            shape = RoundedCornerShape(12.dp),
                            colors = ButtonDefaults.buttonColors(containerColor = amoledAccent(Color(0xFF059669)))
                        ) {
                            Text("হোমে ফিরে যান", fontSize = 14.sp)
                        }
                    }
                }
            } else {
                // Loading state
                Card(
                    modifier = Modifier.fillMaxWidth(),
                    shape = RoundedCornerShape(12.dp)
                ) {
                    Row(
                        modifier = Modifier.padding(24.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        CircularProgressIndicator(modifier = Modifier.size(24.dp))
                        Spacer(Modifier.width(16.dp))
                        Text("CSV পার্স করা হচ্ছে...", fontSize = 14.sp)
                    }
                }
            }

            // ── Format Guide ──
            Card(
                modifier = Modifier.fillMaxWidth(),
                shape = RoundedCornerShape(12.dp),
                colors = CardDefaults.cardColors(containerColor = amoledSurface(Color(0xFFF0F5FF)))
            ) {
                Column(Modifier.padding(16.dp)) {
                    Text(
                        "প্রত্যাশিত CSV ফরম্যাট",
                        fontWeight = FontWeight.Bold,
                        fontSize = 13.sp,
                        color = amoledAccent(Color(0xFF1E40AF))
                    )
                    Spacer(Modifier.height(4.dp))
                    Text(
                        "১. টপিক-ভিত্তিক CSV ফরম্যাট (অটোম্যাপ ও টপিক অনুযায়ী রিভিউ):\n" +
                                "\"Topic\",\"Question\",\"Option 1\",\"Option 2\",\"Option 3\",\"Option 4\",\"Correct Answer\",\"Explanation\",\"Difficulty\",\"Importance\"\n" +
                                "• টপিক কলাম থাকলে সিলেবাসের সাথে স্বয়ংক্রিয়ভাবে ম্যাচ হবে।\n" +
                                "• কোনো টপিক না মিললে বাদ দেওয়া হবে এবং ম্যাচিং সাজেস্ট করা হবে।\n\n" +
                                "২. সাধারণ CSV ফরম্যাট (একক টপিক ম্যানুয়াল নির্বাচন):\n" +
                                "\"Question\",\"Option 1\",\"Option 2\",\"Option 3\",\"Option 4\",\"Correct Answer\",\"Explanation\",\"Difficulty\",\"Importance\"\n\n" +
                                "সঠিক উত্তর: 1-4 (অপশন নম্বর) অথবা A-D (অপশন বর্ণ) বা ক-ঘ\n" +
                                "Difficulty: Easy, Medium, Hard (ঐচ্ছিক)\n" +
                                "Importance: vvi, vi, i, n (ঐচ্ছিক)\n\n" +
                                "⚠️ প্রশ্নগুলো ব্যবহারকারী ডাটাবেজে যুক্ত হবে — মূল ডাটাবেজ অপরিবর্তিত থাকবে।\n" +
                                "ইম্পোর্ট করার পর প্রশ্ন ব্যাংক, এক্সাম ও সিলেবাস থেকে স্বাভাবিকভাবে ব্যবহার করা যাবে।",
                        fontSize = 11.sp,
                        color = amoledAccent(Color(0xFF1E40AF)).copy(alpha = 0.8f),
                        lineHeight = 18.sp
                    )
                }
            }

            OutlinedButton(
                onClick = { showDeleteUserDbDialog = true },
                modifier = Modifier.fillMaxWidth(),
                colors = ButtonDefaults.outlinedButtonColors(contentColor = amoledAccent(Color(0xFFEF4444))),
                shape = RoundedCornerShape(12.dp)
            ) {
                Icon(Icons.Default.DeleteForever, null, modifier = Modifier.size(18.dp))
                Spacer(Modifier.width(8.dp))
                Text("পূর্বে ইম্পোর্টকৃত ইউজার ডাটাবেজ মুছে ফেলুন", fontSize = 13.sp, fontWeight = FontWeight.Bold)
            }
        }
    }
}

// ── Tree Nodes UI Components ──

@Composable
private fun TreeSubjectNode(
    selectedSubject: String,
    subjectsList: List<String>,
    onSubjectSelect: (String) -> Unit
) {
    var expanded by remember { mutableStateOf(false) }

    Column {
        Row(verticalAlignment = Alignment.CenterVertically) {
            Text("├── ", color = amoledAccent(Color(0xFF6366F1)), fontWeight = FontWeight.Bold, fontSize = 14.sp)
            Text("📚 বিষয় (Subject)*", fontWeight = FontWeight.Bold, fontSize = 13.sp, color = amoledText(Color(0xFF1E293B)))
        }

        Spacer(Modifier.height(4.dp))

        Box(modifier = Modifier.padding(start = 24.dp).fillMaxWidth()) {
            OutlinedTextField(
                value = selectedSubject.ifBlank { "বিষয় নির্বাচন করুন" },
                onValueChange = {},
                readOnly = true,
                label = { Text("বিষয় নির্বাচন করুন") },
                trailingIcon = {
                    IconButton(onClick = { expanded = !expanded }) {
                        Icon(if (expanded) Icons.Default.ArrowDropUp else Icons.Default.ArrowDropDown, contentDescription = null)
                    }
                },
                modifier = Modifier.fillMaxWidth(),
                shape = RoundedCornerShape(10.dp)
            )

            Box(
                modifier = Modifier
                    .matchParentSize()
                    .clickable { expanded = !expanded }
            )

            DropdownMenu(
                expanded = expanded,
                onDismissRequest = { expanded = false }
            ) {
                subjectsList.forEach { subj ->
                    DropdownMenuItem(
                        text = { Text(subj, fontSize = 13.sp) },
                        onClick = {
                            onSubjectSelect(subj)
                            expanded = false
                        }
                    )
                }
            }
        }
    }
}

@Composable
private fun TreeCategoryNode(
    selectedCategory: String,
    categoriesList: List<String>,
    onCategorySelect: (String) -> Unit
) {
    var expanded by remember { mutableStateOf(false) }

    Column {
        Row(verticalAlignment = Alignment.CenterVertically) {
            Text("│   ├── ", color = amoledAccent(Color(0xFF6366F1)), fontWeight = FontWeight.Bold, fontSize = 14.sp)
            Text("📁 ক্যাটাগরি (Category)", fontWeight = FontWeight.Bold, fontSize = 13.sp, color = amoledText(Color(0xFF334155)))
        }

        Spacer(Modifier.height(4.dp))

        Box(modifier = Modifier.padding(start = 44.dp).fillMaxWidth()) {
            OutlinedTextField(
                value = selectedCategory.ifBlank { "ক্যাটাগরি নির্বাচন করুন" },
                onValueChange = {},
                readOnly = true,
                label = { Text("ক্যাটাগরি নির্বাচন করুন") },
                trailingIcon = {
                    IconButton(onClick = { expanded = !expanded }) {
                        Icon(if (expanded) Icons.Default.ArrowDropUp else Icons.Default.ArrowDropDown, contentDescription = null)
                    }
                },
                modifier = Modifier.fillMaxWidth(),
                shape = RoundedCornerShape(10.dp)
            )

            Box(
                modifier = Modifier
                    .matchParentSize()
                    .clickable { expanded = !expanded }
            )

            DropdownMenu(
                expanded = expanded,
                onDismissRequest = { expanded = false }
            ) {
                categoriesList.forEach { cat ->
                    DropdownMenuItem(
                        text = { Text(cat, fontSize = 13.sp) },
                        onClick = {
                            onCategorySelect(cat)
                            expanded = false
                        }
                    )
                }
            }
        }
    }
}

@Composable
private fun TreeSubcategoryNode(
    selectedSubcategory: String,
    subcategoriesList: List<String>,
    onSubcategorySelect: (String) -> Unit
) {
    var expanded by remember { mutableStateOf(false) }

    Column {
        Row(verticalAlignment = Alignment.CenterVertically) {
            Text("│   │   ├── ", color = amoledAccent(Color(0xFF6366F1)), fontWeight = FontWeight.Bold, fontSize = 14.sp)
            Text("📂 সাব-ক্যাটাগরি (Subcategory)", fontWeight = FontWeight.Bold, fontSize = 13.sp, color = Color(0xFF475569))
        }

        Spacer(Modifier.height(4.dp))

        Box(modifier = Modifier.padding(start = 64.dp).fillMaxWidth()) {
            OutlinedTextField(
                value = selectedSubcategory.ifBlank { if (subcategoriesList.isEmpty()) "সাধারণ (General)" else "সাব-ক্যাটাগরি নির্বাচন করুন" },
                onValueChange = {},
                readOnly = true,
                label = { Text("সাব-ক্যাটাগরি নির্বাচন করুন") },
                trailingIcon = {
                    IconButton(onClick = { expanded = !expanded }) {
                        Icon(if (expanded) Icons.Default.ArrowDropUp else Icons.Default.ArrowDropDown, contentDescription = null)
                    }
                },
                modifier = Modifier.fillMaxWidth(),
                shape = RoundedCornerShape(10.dp)
            )

            Box(
                modifier = Modifier
                    .matchParentSize()
                    .clickable { expanded = !expanded }
            )

            DropdownMenu(
                expanded = expanded,
                onDismissRequest = { expanded = false }
            ) {
                if (subcategoriesList.isEmpty()) {
                    DropdownMenuItem(
                        text = { Text("সাধারণ (General)", fontSize = 13.sp) },
                        onClick = {
                            onSubcategorySelect("সাধারণ (General)")
                            expanded = false
                        }
                    )
                } else {
                    subcategoriesList.forEach { subcat ->
                        DropdownMenuItem(
                            text = { Text(subcat, fontSize = 13.sp) },
                            onClick = {
                                onSubcategorySelect(subcat)
                                expanded = false
                            }
                        )
                    }
                }
            }
        }
    }
}

@Composable
private fun TreeTopicNode(
    selectedTopic: String,
    topicsList: List<String>,
    isError: Boolean,
    onTopicSelect: (String) -> Unit
) {
    var expanded by remember { mutableStateOf(false) }

    Column {
        Row(verticalAlignment = Alignment.CenterVertically) {
            Text("│   │   └── ", color = amoledAccent(Color(0xFF6366F1)), fontWeight = FontWeight.Bold, fontSize = 14.sp)
            Text("🎯 টপিক (Topic)*", fontWeight = FontWeight.Bold, fontSize = 13.sp, color = if (isError) amoledAccent(Color(0xFFDC2626)) else amoledText(Color(0xFF0F172A)))
            Spacer(Modifier.width(6.dp))
            Surface(
                color = if (isError) amoledSurface(Color(0xFFFEE2E2)) else amoledSurface(Color(0xFFDCFCE7)),
                shape = RoundedCornerShape(4.dp)
            ) {
                Text(
                    text = "আবশ্যিক / Mandatory",
                    fontSize = 9.sp,
                    fontWeight = FontWeight.Bold,
                    color = if (isError) amoledAccent(Color(0xFFDC2626)) else amoledAccent(Color(0xFF15803D)),
                    modifier = Modifier.padding(horizontal = 6.dp, vertical = 2.dp)
                )
            }
        }

        Spacer(Modifier.height(4.dp))

        Box(modifier = Modifier.padding(start = 64.dp).fillMaxWidth()) {
            OutlinedTextField(
                value = selectedTopic.ifBlank { if (topicsList.isEmpty()) "সাধারণ টপিক" else "টপিক নির্বাচন করুন" },
                onValueChange = {},
                readOnly = true,
                label = { Text("টপিক নির্বাচন করুন") },
                isError = isError,
                trailingIcon = {
                    IconButton(onClick = { expanded = !expanded }) {
                        Icon(if (expanded) Icons.Default.ArrowDropUp else Icons.Default.ArrowDropDown, contentDescription = null)
                    }
                },
                modifier = Modifier.fillMaxWidth(),
                shape = RoundedCornerShape(10.dp)
            )

            Box(
                modifier = Modifier
                    .matchParentSize()
                    .clickable { expanded = !expanded }
            )

            DropdownMenu(
                expanded = expanded,
                onDismissRequest = { expanded = false }
            ) {
                if (topicsList.isEmpty()) {
                    DropdownMenuItem(
                        text = { Text("সাধারণ টপিক", fontSize = 13.sp) },
                        onClick = {
                            onTopicSelect("সাধারণ টপিক")
                            expanded = false
                        }
                    )
                } else {
                    topicsList.forEach { t ->
                        DropdownMenuItem(
                            text = { Text(t, fontSize = 13.sp) },
                            onClick = {
                                onTopicSelect(t)
                                expanded = false
                            }
                        )
                    }
                }
            }
        }
    }
}

// ── Helper Functions for Syllabus Tree Traversal ──

private fun collectSubcategoriesFromNode(node: SyllabusNode): List<String> {
    if (node.children.isNullOrEmpty()) return emptyList()
    val list = mutableListOf<String>()
    node.children.forEach { child ->
        if (!child.isTopic) {
            list.add(child.title)
            list.addAll(collectSubcategoriesFromNode(child))
        }
    }
    return list
}

private fun collectLeafTopicsFromNode(node: SyllabusNode): List<String> {
    if (node.isTopic || node.children.isNullOrEmpty()) {
        return listOf(node.title)
    }
    return node.children.flatMap { collectLeafTopicsFromNode(it) }
}

private fun findSyllabusNodeByTitle(root: SyllabusNode, targetTitle: String): SyllabusNode? {
    if (root.title.trim().equals(targetTitle.trim(), ignoreCase = true)) return root
    root.children?.forEach { child ->
        val found = findSyllabusNodeByTitle(child, targetTitle)
        if (found != null) return found
    }
    return null
}

/**
 * Import parsed CSV questions into the user database.
 * Runs on IO thread — returns result message.
 */
private suspend fun importCsvQuestions(
    context: Context,
    questions: List<ParsedQuestion>,
    subject: String,
    category: String?,
    subcategory: String?,
    topic: String
): String {
    return withContext(Dispatchers.IO) {
        try {
            val db = isr.offlineproject.bcsguru.data.QuestionDatabase.getInstance(context)
            val models = questions.mapIndexed { idx, pq ->
                toQuestionModel(pq, subject, category, subcategory, topic, idx)
            }

            db.insertUserQuestions(models)

            "সফল: ${models.size}টি প্রশ্ন '$subject' বিষয়ে '$topic' টপিকে যুক্ত হয়েছে।\n" +
                    "এখন প্রশ্ন ব্যাংক 'ব্যবহারকারী' ক্যাটাগরিতে দেখতে পাবেন।"
        } catch (e: Exception) {
            "ব্যর্থ: ${e.message ?: "অজানা ত্রুটি"}"
        }
    }
}
