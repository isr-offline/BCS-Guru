package isr.offlineproject.bcsguru.ui.screens

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.automirrored.filled.MenuBook
import androidx.compose.material.icons.filled.ArrowDropDown
import androidx.compose.material.icons.filled.ArrowDropUp
import androidx.compose.material.icons.filled.Label
import androidx.compose.material.icons.filled.PlayArrow
import androidx.compose.material.icons.filled.Timer
import androidx.compose.material.icons.filled.Tune
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.shadow
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import isr.offlineproject.bcsguru.service.StudyPlanEngine
import isr.offlineproject.bcsguru.viewmodel.MainScreen
import isr.offlineproject.bcsguru.viewmodel.PracticeConfig
import isr.offlineproject.bcsguru.viewmodel.QuestionViewModel
import isr.offlineproject.bcsguru.ui.theme.amoledAccent
import isr.offlineproject.bcsguru.ui.theme.amoledSurface
import isr.offlineproject.bcsguru.ui.theme.amoledText
import isr.offlineproject.bcsguru.ui.theme.t

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun PracticeSetupScreen(viewModel: QuestionViewModel) {
    val uiState by viewModel.uiState.collectAsState()
    val isEnglish = uiState.userSettings.language == "English"
    val config = uiState.practiceConfig
    val subjects = listOf("All", "বাংলা ভাষা ও সাহিত্য", "English Language & Literature", "বাংলাদেশ বিষয়াবলী", "আন্তর্জাতিক বিষয়াবলী", "সাধারণ বিজ্ঞান", "কম্পিউটার ও তথ্যপ্রযুক্তি", "গাণিতিক যুক্তি", "মানসিক দক্ষতা", "ভূগোল (বাংলাদেশ ও বিশ্ব), পরিবেশ ও দুর্যোগ ব্যবস্থাপনা", "নৈতিকতা, মূল্যবোধ ও সুশাসন")

    var selectedSubject by remember { mutableStateOf(config.subject) }
    var questionCount by remember { mutableStateOf(config.questionCount.toFloat()) }
    var timeLimit by remember { mutableStateOf(config.timeLimit.toFloat()) }
    var expanded by remember { mutableStateOf(false) }

    val subjectLabel = if (selectedSubject == "All") {
        if (isEnglish) "All Subjects" else t("সব বিষয়")
    } else selectedSubject

    // Topic selection (conditional on the subject)
    val selectedSubjectNode = uiState.syllabusTree.find { it.title == selectedSubject }
    var selectedTopic by remember(selectedSubject) { mutableStateOf("All Topics") }
    val subjectChildren = selectedSubjectNode?.children
    val topics = if (subjectChildren != null) {
        listOf("All Topics") + subjectChildren.flatMap { subNode ->
            if (subNode.isTopic) listOf(subNode.title)
            else subNode.children?.map { it.title } ?: emptyList()
        }
    } else emptyList()

    Scaffold(
        topBar = {
            TopAppBar(
                title = { Text(t("প্র্যাকটিস সেটআপ"), fontWeight = FontWeight.Bold) },
                navigationIcon = {
                    IconButton(onClick = { viewModel.navigateTo(MainScreen.HOME) }) {
                        Icon(Icons.AutoMirrored.Filled.ArrowBack, "Back")
                    }
                }
            )
        }
    ) { paddingValues ->
        Column(
            modifier = Modifier
                .padding(paddingValues)
                .fillMaxSize()
                .background(MaterialTheme.colorScheme.background)
                .verticalScroll(rememberScrollState())
                .padding(start = 20.dp, end = 20.dp, top = 8.dp, bottom = 24.dp),
            verticalArrangement = Arrangement.spacedBy(14.dp)
        ) {
            // ── Hero header — live session summary ──
            PracticeHero(
                isEnglish = isEnglish,
                subject = subjectLabel,
                count = questionCount.toInt(),
                minutes = timeLimit.toInt()
            )

            // ── Subject selector ──
            Box {
                SelectorField(
                    icon = Icons.AutoMirrored.Filled.MenuBook,
                    iconTint = amoledAccent(Color(0xFF06B6D4)),
                    label = t("বিষয়"),
                    value = subjectLabel,
                    expanded = expanded,
                    onToggle = { expanded = !expanded }
                )
                DropdownMenu(
                    expanded = expanded,
                    onDismissRequest = { expanded = false }
                ) {
                    subjects.forEach { subject ->
                        DropdownMenuItem(
                            text = {
                                Text(
                                    if (subject == "All") (if (isEnglish) "All Subjects" else t("সব বিষয়")) else subject,
                                    fontWeight = if (subject == selectedSubject) FontWeight.Bold else FontWeight.Normal
                                )
                            },
                            trailingIcon = {
                                if (subject == selectedSubject) {
                                    Icon(Icons.Default.Label, null, tint = amoledAccent(Color(0xFF06B6D4)), modifier = Modifier.size(18.dp))
                                }
                            },
                            onClick = {
                                selectedSubject = subject
                                selectedTopic = "All Topics"
                                expanded = false
                            }
                        )
                    }
                }
            }

            // ── Topic selector (only when a real subject is picked) ──
            if (subjectChildren != null && selectedSubject != "All") {
                var topicExpanded by remember { mutableStateOf(false) }
                Box {
                    SelectorField(
                        icon = Icons.Default.Label,
                        iconTint = amoledAccent(Color(0xFF8B5CF6)),
                        label = t("টপিক"),
                        value = if (selectedTopic == "All Topics") (if (isEnglish) "All Topics" else t("সব টপিক")) else selectedTopic,
                        expanded = topicExpanded,
                        onToggle = { topicExpanded = !topicExpanded }
                    )
                    DropdownMenu(
                        expanded = topicExpanded,
                        onDismissRequest = { topicExpanded = false }
                    ) {
                        topics.forEach { topic ->
                            DropdownMenuItem(
                                text = {
                                    Text(
                                        if (topic == "All Topics") (if (isEnglish) "All Topics" else t("সব টপিক")) else topic,
                                        fontWeight = if (topic == selectedTopic) FontWeight.Bold else FontWeight.Normal
                                    )
                                },
                                onClick = {
                                    selectedTopic = topic
                                    topicExpanded = false
                                }
                            )
                        }
                    }
                }
            }

            // ── Question count ──
            SliderCard(
                isEnglish = isEnglish,
                icon = Icons.Default.Tune,
                iconTint = amoledAccent(Color(0xFF6366F1)),
                title = t("প্রশ্নের সংখ্যা"),
                value = questionCount.toInt(),
                unit = t(" টি"),
                valueRange = 10f..100f,
                steps = 8,
                presets = listOf(10, 20, 30, 50, 100),
                onValueChange = { questionCount = it }
            )

            // ── Time limit ──
            SliderCard(
                isEnglish = isEnglish,
                icon = Icons.Default.Timer,
                iconTint = amoledAccent(Color(0xFFF59E0B)),
                title = t("সময়সীমা (মিনিট)"),
                value = timeLimit.toInt(),
                unit = " " + t("মিনিট"),
                valueRange = 5f..60f,
                steps = 10,
                presets = listOf(10, 20, 30, 45, 60),
                onValueChange = { timeLimit = it }
            )

            Spacer(Modifier.height(4.dp))

            // ── CTA ──
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .height(58.dp)
                    .shadow(8.dp, RoundedCornerShape(18.dp))
                    .clip(RoundedCornerShape(18.dp))
                    .background(Brush.horizontalGradient(listOf(Color(0xFF059669), Color(0xFF10B981), Color(0xFF14B8A6))))
                    .clickable {
                        val finalTopic = if (selectedTopic == "All Topics") null else selectedTopic
                        viewModel.updatePracticeConfig(PracticeConfig(selectedSubject, questionCount.toInt(), timeLimit.toInt()))
                        viewModel.startExam("Practice", if (selectedSubject == "All") null else selectedSubject, topic = finalTopic, count = questionCount.toInt())
                    },
                contentAlignment = Alignment.Center
            ) {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Icon(Icons.Default.PlayArrow, null, tint = Color.White, modifier = Modifier.size(24.dp))
                    Spacer(Modifier.width(8.dp))
                    Text(t("শুরু করুন"), color = Color.White, fontSize = 18.sp, fontWeight = FontWeight.ExtraBold)
                }
            }
        }
    }
}

/** Gradient hero banner that doubles as a live session summary. */
@Composable
private fun PracticeHero(isEnglish: Boolean, subject: String, count: Int, minutes: Int) {
    Card(
        modifier = Modifier.fillMaxWidth(),
        shape = RoundedCornerShape(24.dp),
        colors = CardDefaults.cardColors(containerColor = Color.Transparent)
    ) {
        Box(
            Modifier
                .fillMaxWidth()
                .background(
                    Brush.linearGradient(listOf(Color(0xFF0E7490), Color(0xFF06B6D4), Color(0xFF10B981)))
                )
                .padding(20.dp)
        ) {
            Column {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Box(
                        Modifier
                            .size(52.dp)
                            .clip(RoundedCornerShape(16.dp))
                            .background(Color.White.copy(alpha = 0.18f)),
                        contentAlignment = Alignment.Center
                    ) {
                        Icon(Icons.Default.PlayArrow, null, tint = Color.White, modifier = Modifier.size(30.dp))
                    }
                    Spacer(Modifier.width(14.dp))
                    Column {
                        Text(
                            if (isEnglish) "Practice" else "প্র্যাকটিস",
                            color = Color.White,
                            fontSize = 22.sp,
                            fontWeight = FontWeight.Black
                        )
                        Text(
                            t("আপনার প্রস্তুতি পরীক্ষা করুন"),
                            color = Color.White.copy(alpha = 0.85f),
                            fontSize = 13.sp
                        )
                    }
                }
                Spacer(Modifier.height(16.dp))
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    // Subject chip takes the flexible space and ellipsizes so long
                    // subject names never push the count/time chips off-screen.
                    HeroChip(
                        subject,
                        icon = Icons.AutoMirrored.Filled.MenuBook,
                        modifier = Modifier.weight(1f, fill = false)
                    )
                    HeroChip(if (isEnglish) "$count Questions" else "${StudyPlanEngine.bn(count)} ${t("প্রশ্ন")}", icon = Icons.Default.Tune)
                    HeroChip(if (isEnglish) "$minutes min" else "${StudyPlanEngine.bn(minutes)} ${t("মিনিট")}", icon = Icons.Default.Timer)
                }
            }
        }
    }
}

@Composable
private fun HeroChip(text: String, icon: ImageVector, modifier: Modifier = Modifier) {
    Surface(
        modifier = modifier,
        color = Color.White.copy(alpha = 0.16f),
        shape = RoundedCornerShape(10.dp)
    ) {
        Row(
            Modifier.padding(horizontal = 10.dp, vertical = 6.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            Icon(icon, null, tint = Color.White, modifier = Modifier.size(13.dp))
            Spacer(Modifier.width(5.dp))
            Text(
                text,
                color = Color.White,
                fontSize = 11.sp,
                fontWeight = FontWeight.SemiBold,
                maxLines = 1,
                overflow = androidx.compose.ui.text.style.TextOverflow.Ellipsis
            )
        }
    }
}

/** Modern tappable selector card used for subject & topic. */
@Composable
private fun SelectorField(
    icon: ImageVector,
    iconTint: Color,
    label: String,
    value: String,
    expanded: Boolean,
    onToggle: () -> Unit,
    modifier: Modifier = Modifier
) {
    Card(
        onClick = onToggle,
        modifier = modifier.fillMaxWidth(),
        shape = RoundedCornerShape(16.dp),
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
        elevation = CardDefaults.cardElevation(1.dp)
    ) {
        Row(Modifier.padding(14.dp), verticalAlignment = Alignment.CenterVertically) {
            Box(
                Modifier
                    .size(40.dp)
                    .clip(RoundedCornerShape(12.dp))
                    .background(iconTint.copy(alpha = 0.14f)),
                contentAlignment = Alignment.Center
            ) {
                Icon(icon, null, tint = iconTint, modifier = Modifier.size(20.dp))
            }
            Spacer(Modifier.width(12.dp))
            Column(Modifier.weight(1f)) {
                Text(label, fontSize = 12.sp, color = Color.Gray)
                Text(
                    value,
                    fontWeight = FontWeight.Bold,
                    fontSize = 15.sp,
                    color = amoledText(Color(0xFF1E293B)),
                    maxLines = 1
                )
            }
            Icon(
                if (expanded) Icons.Default.ArrowDropUp else Icons.Default.ArrowDropDown,
                null,
                tint = Color.Gray
            )
        }
    }
}

/** Styled slider card with quick preset chips. */
@Composable
private fun SliderCard(
    isEnglish: Boolean,
    icon: ImageVector,
    iconTint: Color,
    title: String,
    value: Int,
    unit: String,
    valueRange: ClosedFloatingPointRange<Float>,
    steps: Int,
    presets: List<Int>,
    onValueChange: (Float) -> Unit
) {
    Card(
        modifier = Modifier.fillMaxWidth(),
        shape = RoundedCornerShape(16.dp),
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
        elevation = CardDefaults.cardElevation(1.dp)
    ) {
        Column(Modifier.padding(16.dp)) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Box(
                        Modifier
                            .size(36.dp)
                            .clip(RoundedCornerShape(11.dp))
                            .background(iconTint.copy(alpha = 0.14f)),
                        contentAlignment = Alignment.Center
                    ) {
                        Icon(icon, null, tint = iconTint, modifier = Modifier.size(18.dp))
                    }
                    Spacer(Modifier.width(10.dp))
                    Text(title, fontWeight = FontWeight.Bold, fontSize = 15.sp, color = amoledText(Color(0xFF1E293B)))
                }
                Text(
                    if (isEnglish) "$value$unit" else "${StudyPlanEngine.bn(value)}$unit",
                    fontWeight = FontWeight.ExtraBold,
                    fontSize = 18.sp,
                    color = iconTint
                )
            }
            Spacer(Modifier.height(6.dp))
            Slider(
                value = value.toFloat(),
                onValueChange = onValueChange,
                valueRange = valueRange,
                steps = steps,
                colors = SliderDefaults.colors(
                    thumbColor = iconTint,
                    activeTrackColor = iconTint,
                    inactiveTrackColor = MaterialTheme.colorScheme.surfaceVariant
                )
            )
            Spacer(Modifier.height(2.dp))
            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                presets.forEach { preset ->
                    val selected = value == preset
                    Surface(
                        onClick = { onValueChange(preset.toFloat()) },
                        shape = RoundedCornerShape(10.dp),
                        color = if (selected) iconTint.copy(alpha = 0.14f) else amoledSurface(Color(0xFFF1F5F9)),
                        border = if (selected) BorderStroke(1.dp, iconTint) else null
                    ) {
                        Text(
                            if (isEnglish) "$preset" else StudyPlanEngine.bn(preset),
                            Modifier.padding(horizontal = 12.dp, vertical = 6.dp),
                            fontSize = 12.sp,
                            fontWeight = FontWeight.Bold,
                            color = if (selected) iconTint else Color.Gray
                        )
                    }
                }
            }
        }
    }
}
