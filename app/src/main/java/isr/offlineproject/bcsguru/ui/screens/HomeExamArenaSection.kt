package isr.offlineproject.bcsguru.ui.screens

import androidx.compose.animation.core.Spring
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.spring
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowForward
import androidx.compose.material.icons.automirrored.filled.FactCheck
import androidx.compose.material.icons.filled.*
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.platform.LocalHapticFeedback
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import isr.offlineproject.bcsguru.model.SyllabusNode
import isr.offlineproject.bcsguru.utils.LocalHapticsEnabled
import isr.offlineproject.bcsguru.utils.performActionTick
import isr.offlineproject.bcsguru.utils.performLightTick
import isr.offlineproject.bcsguru.viewmodel.MainScreen
import isr.offlineproject.bcsguru.ui.theme.amoledAccent
import isr.offlineproject.bcsguru.ui.theme.amoledDivider
import isr.offlineproject.bcsguru.ui.theme.amoledSurface
import isr.offlineproject.bcsguru.ui.theme.amoledText
import isr.offlineproject.bcsguru.ui.theme.t
import isr.offlineproject.bcsguru.viewmodel.QuestionViewModel

@Composable
fun StudyStartersSection(viewModel: QuestionViewModel) {
    val haptic = LocalHapticFeedback.current
    val hapticsEnabled = LocalHapticsEnabled.current

    Column(modifier = Modifier.padding(horizontal = 16.dp)) {
        Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(10.dp)) {
            FeatureCard("Real BCS", t("২০০ প্রশ্ন"), Icons.Default.EmojiEvents, amoledAccent(Color(0xFFF59E0B)), Modifier.weight(1f)) { viewModel.startExam("Real", count = 200) }
            FeatureCard("Smart Study", t("সিলেবাস ও নোট"), Icons.Default.AutoStories, amoledAccent(Color(0xFFEC4899)), Modifier.weight(1f)) { viewModel.navigateTo(MainScreen.SYLLABUS) }
        }
        Spacer(Modifier.height(10.dp))
        Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(10.dp)) {
            FeatureCard("Live Test", "১০০টি প্রশ্ন (আজকের বিষয়)", Icons.Default.FlashOn, amoledAccent(Color(0xFF6366F1)), Modifier.weight(1f)) { viewModel.startExam("Live") }
            FeatureCard("Model Test", t("ফুল পরীক্ষা"), Icons.AutoMirrored.Filled.FactCheck, amoledAccent(Color(0xFF10B981)), Modifier.weight(1f)) { viewModel.startExam("Model", count = 200) }
        }
        Spacer(Modifier.height(10.dp))
        Card(
            modifier = Modifier.fillMaxWidth(),
            shape = RoundedCornerShape(18.dp),
            colors = CardDefaults.cardColors(
                containerColor = MaterialTheme.colorScheme.surfaceContainer
            ),
            border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.35f)),
            elevation = CardDefaults.cardElevation(1.dp),
            onClick = {
                haptic.performLightTick(hapticsEnabled)
                viewModel.navigateTo(MainScreen.MULTIPLAYER_SETUP)
            }
        ) {
            Row(
                modifier = Modifier.padding(horizontal = 14.dp, vertical = 12.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween
            ) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    modifier = Modifier.weight(1f)
                ) {
                    Surface(
                        modifier = Modifier.size(38.dp),
                        shape = RoundedCornerShape(10.dp),
                        color = MaterialTheme.colorScheme.tertiaryContainer
                    ) {
                        Box(contentAlignment = Alignment.Center) {
                            Icon(
                                Icons.Default.Groups,
                                null,
                                tint = MaterialTheme.colorScheme.onTertiaryContainer,
                                modifier = Modifier.size(20.dp)
                            )
                        }
                    }
                    Spacer(Modifier.width(12.dp))
                    Column {
                        Text(
                            text = t("১ vs ১ অফলাইন যুদ্ধ (LAN/Hotspot)"),
                            style = MaterialTheme.typography.titleSmall,
                            fontWeight = FontWeight.Bold,
                            color = MaterialTheme.colorScheme.onSurface
                        )
                        Text(
                            text = t("বন্ধুদের সাথে অফলাইনে কুইজ খেলুন"),
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                }
                Surface(
                    color = MaterialTheme.colorScheme.primary,
                    shape = RoundedCornerShape(8.dp)
                ) {
                    Text(
                        text = t("লবি খুলুন"),
                        style = MaterialTheme.typography.labelSmall,
                        fontWeight = FontWeight.Bold,
                        color = MaterialTheme.colorScheme.onPrimary,
                        modifier = Modifier.padding(horizontal = 10.dp, vertical = 5.dp)
                    )
                }
            }
        }
    }
}

@Composable
fun HomeQuickTests(viewModel: QuestionViewModel) {
    val haptic = LocalHapticFeedback.current
    val hapticsEnabled = LocalHapticsEnabled.current
    val stats by viewModel.statisticsState.collectAsState()
    val topWeakTopics = remember(stats?.weakAreas) {
        stats?.weakAreas?.take(2) ?: emptyList()
    }

    Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(10.dp)) {
        FeatureCard(
            "Quick Sprint",
            t("১০টি প্রশ্ন"),
            Icons.Default.Speed,
            amoledAccent(Color(0xFF8B5CF6)),
            Modifier.weight(1f).height(125.dp)
        ) { viewModel.startExam("Quick Sprint", count = 10) }

        Card(
            modifier = Modifier.weight(1f).height(125.dp),
            shape = RoundedCornerShape(18.dp),
            colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceContainer),
            elevation = CardDefaults.cardElevation(1.dp),
            border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.35f))
        ) {
            Column(
                modifier = Modifier.padding(12.dp).fillMaxSize(),
                verticalArrangement = Arrangement.SpaceBetween
            ) {
                // Header
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Surface(
                        modifier = Modifier.size(34.dp),
                        shape = RoundedCornerShape(10.dp),
                        color = amoledAccent(Color(0xFFEF4444)).copy(alpha = 0.12f)
                    ) {
                        Box(contentAlignment = Alignment.Center) {
                            Icon(Icons.Default.Psychology, null, tint = amoledAccent(Color(0xFFEF4444)), modifier = Modifier.size(18.dp))
                        }
                    }
                    Spacer(Modifier.width(8.dp))
                    Column {
                        Text(
                            "Weak Area",
                            fontWeight = FontWeight.Bold,
                            fontSize = 13.sp,
                            color = MaterialTheme.colorScheme.onSurface
                        )
                        Text(
                            "Recovery",
                            fontSize = 10.sp,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                }

                // Action
                Button(
                    onClick = {
                        haptic.performLightTick(hapticsEnabled)
                        viewModel.navigateTo(MainScreen.WEAK_AREA_SELECTION)
                    },
                    modifier = Modifier.fillMaxWidth().height(32.dp),
                    contentPadding = PaddingValues(horizontal = 8.dp, vertical = 0.dp),
                    colors = ButtonDefaults.buttonColors(
                        containerColor = amoledAccent(Color(0xFFEF4444)).copy(alpha = 0.12f),
                        contentColor = amoledAccent(Color(0xFFEF4444))
                    ),
                    elevation = ButtonDefaults.buttonElevation(0.dp),
                    shape = RoundedCornerShape(8.dp)
                ) {
                    Text("Analyze & Recover", fontSize = 11.sp, fontWeight = FontWeight.Bold)
                    Spacer(Modifier.width(4.dp))
                    Icon(Icons.AutoMirrored.Filled.ArrowForward, null, modifier = Modifier.size(12.dp))
                }
            }
        }
    }
}

@Composable
fun PostExamHintFloating(
    message: String,
    onDismiss: () -> Unit,
    onAnalyze: () -> Unit,
    modifier: Modifier = Modifier
) {
    var visible by remember { mutableStateOf(false) }

    val bounceScale by animateFloatAsState(
        targetValue = if (visible) 1f else 0.7f,
        animationSpec = spring(
            dampingRatio = 0.6f,
            stiffness = Spring.StiffnessLow
        ),
        label = "bounce"
    )

    val slideOffset by animateFloatAsState(
        targetValue = if (visible) 0f else -24f,
        animationSpec = spring(
            dampingRatio = 0.7f,
            stiffness = Spring.StiffnessMedium
        ),
        label = "slide"
    )

    LaunchedEffect(Unit) {
        visible = true
    }

    Column(
        horizontalAlignment = Alignment.CenterHorizontally,
        modifier = modifier
            .graphicsLayer {
                scaleX = bounceScale
                scaleY = bounceScale
                translationY = slideOffset.dp.toPx()
            }
    ) {
        Card(
            modifier = Modifier.widthIn(max = 320.dp),
            shape = RoundedCornerShape(16.dp),
            colors = CardDefaults.cardColors(containerColor = amoledSurface(Color(0xFFFFF7ED))),
            elevation = CardDefaults.cardElevation(2.dp),
            border = BorderStroke(1.dp, amoledAccent(Color(0xFFF59E0B)).copy(alpha = 0.4f))
        ) {
            Column(Modifier.padding(14.dp)) {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Box(
                        modifier = Modifier
                            .size(38.dp)
                            .background(amoledAccent(Color(0xFFF59E0B)).copy(alpha = 0.2f), RoundedCornerShape(10.dp)),
                        contentAlignment = Alignment.Center
                    ) {
                        Icon(
                            Icons.Default.Psychology,
                            contentDescription = null,
                            tint = amoledAccent(Color(0xFFF59E0B)),
                            modifier = Modifier.size(22.dp)
                        )
                    }
                    Spacer(Modifier.width(12.dp))
                    Column(Modifier.weight(1f)) {
                        Text(
                            message,
                            fontSize = 13.sp,
                            fontWeight = FontWeight.Bold,
                            color = amoledAccent(Color(0xFF92400E)),
                            maxLines = 2
                        )
                        Text(
                            t("প্রথম পরীক্ষা শেষ! এখন আপনার দুর্বল জায়গা জানুন"),
                            fontSize = 10.5.sp,
                            color = amoledAccent(Color(0xFFA16207)),
                            maxLines = 1
                        )
                    }
                    IconButton(
                        onClick = onDismiss,
                        modifier = Modifier.size(28.dp)
                    ) {
                        Icon(
                            Icons.Default.Close,
                            contentDescription = "Dismiss",
                            tint = amoledAccent(Color(0xFFA16207)),
                            modifier = Modifier.size(18.dp)
                        )
                    }
                }

                Spacer(Modifier.height(10.dp))

                Button(
                    onClick = onAnalyze,
                    modifier = Modifier.fillMaxWidth().height(38.dp),
                    shape = RoundedCornerShape(10.dp),
                    colors = ButtonDefaults.buttonColors(containerColor = amoledAccent(Color(0xFFF59E0B))),
                    contentPadding = PaddingValues(0.dp)
                ) {
                    Icon(
                        Icons.Default.Psychology,
                        contentDescription = null,
                        modifier = Modifier.size(16.dp)
                    )
                    Spacer(Modifier.width(6.dp))
                    Text(
                        t("দুর্বল জায়গা দেখুন"),
                        fontSize = 13.sp,
                        fontWeight = FontWeight.Bold,
                        color = Color.White
                    )
                }
            }
        }

        val hintArrowColor = amoledSurface(Color(0xFFFFF7ED))
        androidx.compose.foundation.Canvas(
            modifier = Modifier
                .size(24.dp, 12.dp)
                .offset(y = (-1).dp)
        ) {
            val w = size.width
            val h = size.height
            val arrowPath = Path().apply {
                moveTo(0f, 0f)
                lineTo(w / 2, h)
                lineTo(w, 0f)
                close()
            }
            drawPath(arrowPath, color = hintArrowColor)
        }
    }
}

@Composable
fun HomeTestCustomizer(
    syllabus: List<SyllabusNode>,
    onStartExam: (subject: String?, path: List<String>?, count: Int, questionFilter: String) -> Unit
) {
    val haptic = LocalHapticFeedback.current
    val hapticsEnabled = LocalHapticsEnabled.current

    var selectedSubject by remember { mutableStateOf<SyllabusNode?>(null) }
    var selectedCategory by remember { mutableStateOf<SyllabusNode?>(null) }
    var selectedSubcategory by remember { mutableStateOf<SyllabusNode?>(null) }
    var selectedTopic by remember { mutableStateOf<SyllabusNode?>(null) }
    var selectedQuestionFilter by remember { mutableStateOf("All") }

    var questionCount by remember { mutableStateOf(20f) }
    val filterOptions = remember { listOf("All", "Practiced", "Unpracticed") }

    Card(
        modifier = Modifier.fillMaxWidth(),
        shape = RoundedCornerShape(22.dp),
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceContainerLow),
        elevation = CardDefaults.cardElevation(1.dp),
        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.35f))
    ) {
        Column(Modifier.padding(20.dp), verticalArrangement = Arrangement.spacedBy(16.dp)) {
            val subjectOptions = remember(syllabus) { syllabus.map { it.title } }
            CustomDropdown(
                label = t("বিষয়"),
                options = subjectOptions,
                selected = selectedSubject?.title ?: "সব বিষয়",
                onSelect = { title ->
                    selectedSubject = syllabus.find { it.title == title }
                    selectedCategory = null
                    selectedSubcategory = null
                    selectedTopic = null
                },
                onClear = {
                    selectedSubject = null
                    selectedCategory = null
                    selectedSubcategory = null
                    selectedTopic = null
                }
            )

            selectedSubject?.children?.let { categories ->
                if (categories.isNotEmpty()) {
                    val categoryOptions = remember(categories) { categories.map { it.title } }
                    CustomDropdown(
                        label = t("ক্যাটাগরি"),
                        options = categoryOptions,
                        selected = selectedCategory?.title ?: t("সব ক্যাটাগরি"),
                        onSelect = { title ->
                            selectedCategory = categories.find { it.title == title }
                            selectedSubcategory = null
                            selectedTopic = null
                        },
                        onClear = {
                            selectedCategory = null
                            selectedSubcategory = null
                            selectedTopic = null
                        }
                    )
                }
            }

            selectedCategory?.children?.let { subcats ->
                if (subcats.isNotEmpty()) {
                    val subcatOptions = remember(subcats) { subcats.map { it.title } }
                    CustomDropdown(
                        label = t("সাব-ক্যাটাগরি"),
                        options = subcatOptions,
                        selected = selectedSubcategory?.title ?: t("সব সাব-ক্যাটাগরি"),
                        onSelect = { title ->
                            selectedSubcategory = subcats.find { it.title == title }
                            selectedTopic = null
                        },
                        onClear = {
                            selectedSubcategory = null
                            selectedTopic = null
                        }
                    )
                }
            }

            selectedSubcategory?.children?.let { topics ->
                if (topics.isNotEmpty()) {
                    val topicOptions = remember(topics) { topics.map { it.title } }
                    CustomDropdown(
                        label = t("টপিক"),
                        options = topicOptions,
                        selected = selectedTopic?.title ?: t("সব টপিক"),
                        onSelect = { title ->
                            selectedTopic = topics.find { it.title == title }
                        },
                        onClear = {
                            selectedTopic = null
                        }
                    )
                }
            }

            HorizontalDivider(color = amoledDivider(Color(0xFFF1F5F9)))

            Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                Text(t("প্রশ্নের সংখ্যা"), fontSize = 12.sp, color = Color.Gray, fontWeight = FontWeight.Bold)
                Text("${questionCount.toInt()}টি", fontSize = 14.sp, fontWeight = FontWeight.Black, color = amoledAccent(Color(0xFF6366F1)))
            }
            Slider(
                value = questionCount,
                onValueChange = { questionCount = it },
                valueRange = 10f..100f,
                steps = 8,
                colors = SliderDefaults.colors(thumbColor = amoledAccent(Color(0xFF6366F1)), activeTrackColor = Color(0xFF6366F1))
            )

            HorizontalDivider(color = amoledDivider(Color(0xFFF1F5F9)))

            Column(Modifier.fillMaxWidth(), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                Text(t("প্রশ্নের ধরণ"), fontSize = 12.sp, color = Color.Gray, fontWeight = FontWeight.Bold)
                Row(
                    Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    filterOptions.forEach { filter ->
                        val label = when(filter) {
                            "All" -> t("সব")
                            "Practiced" -> t("পড়া হয়েছে")
                            "Unpracticed" -> t("বাকি আছে")
                            else -> filter
                        }
                        Surface(
                            onClick = {
                                haptic.performLightTick(hapticsEnabled)
                                selectedQuestionFilter = filter
                            },
                            shape = RoundedCornerShape(12.dp),
                            color = if (selectedQuestionFilter == filter) amoledAccent(Color(0xFF6366F1)).copy(0.12f) else amoledSurface(Color(0xFFF8FAFC)),
                            border = BorderStroke(
                                1.dp,
                                if (selectedQuestionFilter == filter) amoledAccent(Color(0xFF6366F1)) else amoledSurface(Color(0xFFE2E8F0))
                            ),
                            modifier = Modifier.weight(1f)
                        ) {
                            Text(
                                label,
                                modifier = Modifier.padding(vertical = 8.dp),
                                textAlign = androidx.compose.ui.text.style.TextAlign.Center,
                                fontSize = 12.sp,
                                fontWeight = if (selectedQuestionFilter == filter) FontWeight.Bold else FontWeight.Medium,
                                color = if (selectedQuestionFilter == filter) amoledAccent(Color(0xFF6366F1)) else Color.DarkGray
                            )
                        }
                    }
                }
            }

            Spacer(Modifier.height(4.dp))

            Button(
                onClick = {
                    haptic.performActionTick(hapticsEnabled)
                    val path: List<String> = listOfNotNull(
                        selectedSubject?.title,
                        selectedCategory?.title,
                        selectedSubcategory?.title,
                        selectedTopic?.title
                    )
                    onStartExam(
                        selectedSubject?.title,
                        if (path.isEmpty()) null else path,
                        questionCount.toInt(),
                        selectedQuestionFilter
                    )
                },
                modifier = Modifier.fillMaxWidth().height(52.dp),
                colors = ButtonDefaults.buttonColors(containerColor = Color.Transparent),
                contentPadding = PaddingValues(0.dp),
                shape = RoundedCornerShape(16.dp),
                elevation = ButtonDefaults.buttonElevation(defaultElevation = 2.dp)
            ) {
                Box(
                    modifier = Modifier
                        .fillMaxSize()
                        .background(Brush.horizontalGradient(listOf(amoledAccent(Color(0xFF6366F1)), amoledAccent(Color(0xFF8B5CF6))))),
                    contentAlignment = Alignment.Center
                ) {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Icon(Icons.Default.Bolt, null, tint = Color.White, modifier = Modifier.size(20.dp))
                        Spacer(Modifier.width(8.dp))
                        Text(t("ইনস্ট্যান্ট টেস্ট শুরু করুন"), color = Color.White, fontSize = 15.sp, fontWeight = FontWeight.Black)
                    }
                }
            }
        }
    }
}
