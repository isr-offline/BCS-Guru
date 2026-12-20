package isr.offlineproject.bcsguru.ui.screens

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.MenuBook
import androidx.compose.material.icons.filled.*
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.luminance
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalHapticFeedback
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import isr.offlineproject.bcsguru.utils.OfflineDictionary
import isr.offlineproject.bcsguru.model.DailyDose
import isr.offlineproject.bcsguru.model.DoseType
import isr.offlineproject.bcsguru.model.QuizResult
import isr.offlineproject.bcsguru.model.RecommendedTopic
import isr.offlineproject.bcsguru.model.TopicPriority
import isr.offlineproject.bcsguru.service.StudyPlanEngine.bn
import isr.offlineproject.bcsguru.ui.theme.amoledAccent
import isr.offlineproject.bcsguru.ui.theme.amoledSurface
import isr.offlineproject.bcsguru.ui.theme.amoledText
import isr.offlineproject.bcsguru.ui.theme.t
import isr.offlineproject.bcsguru.utils.LocalHapticsEnabled
import isr.offlineproject.bcsguru.utils.performActionTick
import isr.offlineproject.bcsguru.utils.performLightTick
import isr.offlineproject.bcsguru.viewmodel.MainScreen
import isr.offlineproject.bcsguru.viewmodel.QuestionViewModel

@Composable
fun DailyDoseSection(
    doses: List<DailyDose>,
    completedIds: Set<String>,
    onRefresh: (DoseType) -> Unit,
    onToggleCompletion: (String) -> Unit
) {
    val haptic = LocalHapticFeedback.current
    val hapticsEnabled = LocalHapticsEnabled.current
    if (doses.isEmpty()) return
    var isExpanded by remember { mutableStateOf(false) }

    Card(
        modifier = Modifier.fillMaxWidth(),
        shape = RoundedCornerShape(20.dp),
        colors = CardDefaults.cardColors(
            containerColor = MaterialTheme.colorScheme.surfaceContainer
        ),
        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.35f)),
        elevation = CardDefaults.cardElevation(1.dp)
    ) {
        Column(
            modifier = Modifier.padding(16.dp)
        ) {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .clickable {
                        haptic.performLightTick(hapticsEnabled)
                        isExpanded = !isExpanded
                    },
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween
            ) {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Surface(
                        modifier = Modifier.size(44.dp),
                        shape = RoundedCornerShape(12.dp),
                        color = MaterialTheme.colorScheme.primaryContainer
                    ) {
                        Box(contentAlignment = Alignment.Center) {
                            Icon(
                                Icons.Default.Healing,
                                null,
                                tint = MaterialTheme.colorScheme.onPrimaryContainer,
                                modifier = Modifier.size(24.dp)
                            )
                        }
                    }
                    Spacer(Modifier.width(14.dp))
                    Column {
                        Text(
                            t("ডেইলি ডোজ"),
                            style = MaterialTheme.typography.titleMedium,
                            fontWeight = FontWeight.Bold,
                            color = MaterialTheme.colorScheme.onSurface
                        )
                        Text(
                            "${doses.size}টি নতুন তথ্য আপনার জন্য",
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                }
                FilledTonalIconButton(
                    onClick = { isExpanded = !isExpanded },
                    modifier = Modifier.size(36.dp),
                    shape = CircleShape
                ) {
                    Icon(
                        if (isExpanded) Icons.Default.ExpandLess else Icons.Default.ExpandMore,
                        contentDescription = if (isExpanded) "Collapse" else "Expand"
                    )
                }
            }

            if (isExpanded) {
                Spacer(Modifier.height(18.dp))
                Column(verticalArrangement = Arrangement.spacedBy(14.dp)) {
                    doses.forEach { dose ->
                        val color = when(dose.type) {
                            DoseType.SPELLING -> amoledAccent(Color(0xFF10B981))
                            DoseType.VOCABULARY -> amoledAccent(Color(0xFF6366F1))
                            DoseType.TIP -> amoledAccent(Color(0xFFF59E0B))
                            DoseType.FACT_GK -> amoledAccent(Color(0xFFF43F5E))
                            DoseType.MATH_TIP -> amoledAccent(Color(0xFF8B5CF6))
                            else -> Color(0xFF64748B)
                        }

                        val icon = when(dose.type) {
                            DoseType.SPELLING -> Icons.Default.Spellcheck
                            DoseType.VOCABULARY -> Icons.Default.Translate
                            DoseType.TIP -> Icons.Default.Lightbulb
                            DoseType.FACT_GK -> Icons.Default.Public
                            DoseType.MATH_TIP -> Icons.Default.Calculate
                            else -> Icons.Default.AutoStories
                        }

                        val isCompleted = completedIds.contains(dose.id)

                        Card(
                            modifier = Modifier.fillMaxWidth(),
                            shape = RoundedCornerShape(18.dp),
                            colors = CardDefaults.cardColors(
                                containerColor = if (isCompleted) MaterialTheme.colorScheme.surfaceContainerLow.copy(alpha = 0.5f) else MaterialTheme.colorScheme.surfaceContainerLow
                            ),
                            elevation = CardDefaults.cardElevation(if (isCompleted) 0.dp else 1.dp)
                        ) {
                            Column(modifier = Modifier.padding(16.dp)) {
                                Row(verticalAlignment = Alignment.CenterVertically) {
                                    Icon(icon, null, tint = color, modifier = Modifier.size(18.dp))
                                    Spacer(Modifier.width(8.dp))
                                    Text(
                                        dose.type.getDisplayName(),
                                        fontWeight = FontWeight.Bold,
                                        color = color,
                                        fontSize = 12.sp
                                    )
                                    Spacer(Modifier.weight(1f))
                                    IconButton(onClick = {
                                        haptic.performActionTick(hapticsEnabled)
                                        onRefresh(dose.type)
                                    }, modifier = Modifier.size(28.dp)) {
                                        Icon(Icons.Default.Refresh, null, tint = color.copy(alpha = 0.6f), modifier = Modifier.size(18.dp))
                                    }
                                }
                                Text(
                                    dose.content,
                                    style = MaterialTheme.typography.titleMedium,
                                    fontWeight = FontWeight.Black,
                                    color = if (isCompleted) Color.Gray else amoledText(Color(0xFF1E293B))
                                )
                                if (dose.subContent != null) {
                                    Text(
                                        dose.subContent,
                                        style = MaterialTheme.typography.bodySmall,
                                        color = Color.Gray,
                                        modifier = Modifier.padding(top = 4.dp)
                                    )
                                }
                                if (dose.explanation != null && dose.explanation.isNotBlank()) {
                                    Spacer(Modifier.height(8.dp))
                                    Text(
                                        text = dose.explanation,
                                        style = MaterialTheme.typography.bodySmall.copy(fontStyle = androidx.compose.ui.text.font.FontStyle.Italic),
                                        color = Color(0xFF64748B),
                                        modifier = Modifier
                                            .background(amoledSurface(Color(0xFFF1F5F9)), RoundedCornerShape(8.dp))
                                            .padding(8.dp)
                                            .fillMaxWidth()
                                    )
                                }

                                Spacer(Modifier.height(16.dp))

                                if (isCompleted) {
                                    Row(
                                        Modifier.fillMaxWidth(),
                                        horizontalArrangement = Arrangement.Center,
                                        verticalAlignment = Alignment.CenterVertically
                                    ) {
                                        Icon(Icons.Default.CheckCircle, null, tint = amoledText(Color(0xFF10B981)), modifier = Modifier.size(16.dp))
                                        Spacer(Modifier.width(8.dp))
                                        Text("পড়া শেষ! +৫০ XP", color = amoledText(Color(0xFF10B981)), fontSize = 13.sp, fontWeight = FontWeight.Bold)
                                    }
                                } else {
                                    Button(
                                        onClick = {
                                            haptic.performActionTick(hapticsEnabled)
                                            onToggleCompletion(dose.id)
                                        },
                                        modifier = Modifier.fillMaxWidth().height(42.dp),
                                        colors = ButtonDefaults.buttonColors(containerColor = color.copy(alpha = 0.12f)),
                                        shape = RoundedCornerShape(12.dp),
                                        elevation = null
                                    ) {
                                        Text("পড়া শেষ করুন (+৫০ XP)", color = color, fontSize = 13.sp, fontWeight = FontWeight.Black)
                                    }
                                }
                            }
                        }
                    }
                }
            }
        }
    }
}

@Composable
fun WordOfTheDayCard(onClick: () -> Unit = {}) {
    val haptic = LocalHapticFeedback.current
    val hapticsEnabled = LocalHapticsEnabled.current

    val wordEntry = remember(OfflineDictionary.wordCount()) {
        val cal = java.util.Calendar.getInstance()
        val year = cal.get(java.util.Calendar.YEAR)
        val dayOfYear = cal.get(java.util.Calendar.DAY_OF_YEAR)
        OfflineDictionary.getDailyWord(year, dayOfYear) ?: ("Knowledge" to "জ্ঞান")
    }

    val (word, meaning) = wordEntry

    Card(
        modifier = Modifier.fillMaxWidth(),
        shape = RoundedCornerShape(20.dp),
        colors = CardDefaults.cardColors(
            containerColor = MaterialTheme.colorScheme.surfaceContainerHigh
        ),
        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.35f)),
        elevation = CardDefaults.cardElevation(1.dp),
        onClick = {
            haptic.performLightTick(hapticsEnabled)
            onClick()
        }
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(16.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            Surface(
                modifier = Modifier.size(46.dp),
                shape = RoundedCornerShape(12.dp),
                color = MaterialTheme.colorScheme.tertiaryContainer
            ) {
                Box(contentAlignment = Alignment.Center) {
                    Icon(
                        Icons.AutoMirrored.Filled.MenuBook,
                        contentDescription = null,
                        tint = MaterialTheme.colorScheme.onTertiaryContainer,
                        modifier = Modifier.size(24.dp)
                    )
                }
            }

            Spacer(Modifier.width(14.dp))

            Column(Modifier.weight(1f)) {
                Surface(
                    color = MaterialTheme.colorScheme.tertiary.copy(alpha = 0.12f),
                    shape = RoundedCornerShape(6.dp)
                ) {
                    Text(
                        text = t("Word of the Day"),
                        style = MaterialTheme.typography.labelSmall,
                        fontWeight = FontWeight.Bold,
                        color = MaterialTheme.colorScheme.tertiary,
                        modifier = Modifier.padding(horizontal = 7.dp, vertical = 2.dp)
                    )
                }

                Spacer(Modifier.height(4.dp))

                Text(
                    text = word.replaceFirstChar { it.uppercase() },
                    style = MaterialTheme.typography.titleMedium,
                    fontWeight = FontWeight.ExtraBold,
                    color = MaterialTheme.colorScheme.onSurface,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )

                Spacer(Modifier.height(2.dp))

                Text(
                    text = meaning,
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    maxLines = 2,
                    overflow = TextOverflow.Ellipsis
                )
            }

            Icon(
                Icons.Default.ChevronRight,
                contentDescription = null,
                tint = MaterialTheme.colorScheme.onSurfaceVariant,
                modifier = Modifier.size(20.dp)
            )
        }
    }
}

@Composable
fun CompactDailyDoseCard(
    doseCount: Int,
    modifier: Modifier = Modifier,
    onClick: () -> Unit
) {
    val haptic = LocalHapticFeedback.current
    val hapticsEnabled = LocalHapticsEnabled.current

    Card(
        modifier = modifier.height(105.dp),
        shape = RoundedCornerShape(18.dp),
        colors = CardDefaults.cardColors(
            containerColor = MaterialTheme.colorScheme.surfaceContainer
        ),
        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.35f)),
        elevation = CardDefaults.cardElevation(1.dp),
        onClick = {
            haptic.performLightTick(hapticsEnabled)
            onClick()
        }
    ) {
        Column(
            modifier = Modifier
                .padding(13.dp)
                .fillMaxSize(),
            verticalArrangement = Arrangement.SpaceBetween
        ) {
            Surface(
                color = MaterialTheme.colorScheme.primary.copy(alpha = 0.12f),
                shape = RoundedCornerShape(6.dp)
            ) {
                Row(
                    modifier = Modifier.padding(horizontal = 6.dp, vertical = 2.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(4.dp)
                ) {
                    Icon(
                        imageVector = Icons.Default.Healing,
                        contentDescription = null,
                        tint = MaterialTheme.colorScheme.primary,
                        modifier = Modifier.size(13.dp)
                    )
                    Text(
                        text = t("ডেইলি ডোজ"),
                        style = MaterialTheme.typography.labelSmall,
                        fontWeight = FontWeight.Bold,
                        color = MaterialTheme.colorScheme.primary
                    )
                }
            }

            Column {
                Text(
                    text = if (doseCount > 0) "${doseCount}টি নতুন তথ্য" else t("ডেইলি ডোজ"),
                    style = MaterialTheme.typography.titleSmall,
                    fontWeight = FontWeight.Bold,
                    color = MaterialTheme.colorScheme.onSurface,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
                Spacer(Modifier.height(2.dp))
                Text(
                    text = "+৫০ XP অর্জন করুন",
                    style = MaterialTheme.typography.bodySmall,
                    color = Color(0xFF10B981),
                    fontWeight = FontWeight.Bold
                )
            }
        }
    }
}

@Composable
fun CompactWordOfTheDayCard(
    modifier: Modifier = Modifier,
    onClick: () -> Unit = {}
) {
    val haptic = LocalHapticFeedback.current
    val hapticsEnabled = LocalHapticsEnabled.current

    val wordEntry = remember(OfflineDictionary.wordCount()) {
        val cal = java.util.Calendar.getInstance()
        val year = cal.get(java.util.Calendar.YEAR)
        val dayOfYear = cal.get(java.util.Calendar.DAY_OF_YEAR)
        OfflineDictionary.getDailyWord(year, dayOfYear) ?: ("Knowledge" to "জ্ঞান")
    }

    val (word, meaning) = wordEntry

    Card(
        modifier = modifier.height(105.dp),
        shape = RoundedCornerShape(18.dp),
        colors = CardDefaults.cardColors(
            containerColor = MaterialTheme.colorScheme.surfaceContainer
        ),
        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.35f)),
        elevation = CardDefaults.cardElevation(1.dp),
        onClick = {
            haptic.performLightTick(hapticsEnabled)
            onClick()
        }
    ) {
        Column(
            modifier = Modifier
                .padding(13.dp)
                .fillMaxSize(),
            verticalArrangement = Arrangement.SpaceBetween
        ) {
            Surface(
                color = MaterialTheme.colorScheme.tertiary.copy(alpha = 0.12f),
                shape = RoundedCornerShape(6.dp)
            ) {
                Row(
                    modifier = Modifier.padding(horizontal = 6.dp, vertical = 2.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(4.dp)
                ) {
                    Icon(
                        imageVector = Icons.AutoMirrored.Filled.MenuBook,
                        contentDescription = null,
                        tint = MaterialTheme.colorScheme.tertiary,
                        modifier = Modifier.size(13.dp)
                    )
                    Text(
                        text = t("Word of the Day"),
                        style = MaterialTheme.typography.labelSmall,
                        fontWeight = FontWeight.Bold,
                        color = MaterialTheme.colorScheme.tertiary
                    )
                }
            }

            Column {
                Text(
                    text = word.replaceFirstChar { it.uppercase() },
                    style = MaterialTheme.typography.titleSmall,
                    fontWeight = FontWeight.Bold,
                    color = MaterialTheme.colorScheme.onSurface,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
                Spacer(Modifier.height(2.dp))
                Text(
                    text = meaning,
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
            }
        }
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun AjkerPoraSection(
    viewModel: QuestionViewModel,
    recommendedTopics: List<RecommendedTopic>,
    completedCount: Int,
    totalCount: Int,
    studyDayNumber: Int,
    planDays: Int?,
    onTopicClick: (List<String>) -> Unit,
    onToggleCompletion: (List<String>) -> Unit
) {
    val haptic = LocalHapticFeedback.current
    val hapticsEnabled = LocalHapticsEnabled.current

    val uiState by viewModel.uiState.collectAsState()
    var selectedFilter by remember { mutableStateOf<TopicPriority?>(null) }
    var showCustomizerSheet by remember { mutableStateOf(false) }
    var hideCompleted by rememberSaveable { mutableStateOf(false) }
    var incompleteFirst by rememberSaveable { mutableStateOf(true) }
    var focusSubjects by remember { mutableStateOf(emptySet<String>()) }
    val priorities = remember { listOf(TopicPriority.HIGH, TopicPriority.MEDIUM, TopicPriority.LOW) }

    val filtered = remember(recommendedTopics, selectedFilter, hideCompleted, incompleteFirst, focusSubjects) {
        recommendedTopics
            .asSequence()
            .filter { selectedFilter == null || it.priority == selectedFilter }
            .filter { !hideCompleted || !it.isCompleted }
            .filter { focusSubjects.isEmpty() || focusSubjects.any { fs -> it.subject.contains(fs, ignoreCase = true) } }
            .toList()
            .let { list ->
                if (incompleteFirst) list.sortedBy { it.isCompleted } else list
            }
    }

    Column(modifier = Modifier.fillMaxWidth()) {
        Row(
            modifier = Modifier.fillMaxWidth().padding(bottom = 10.dp),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                modifier = Modifier.weight(1f)
            ) {
                Box(
                    modifier = Modifier
                        .width(3.dp)
                        .height(14.dp)
                        .clip(RoundedCornerShape(1.5.dp))
                        .background(MaterialTheme.colorScheme.primary)
                )
                Spacer(Modifier.width(8.dp))
                Column {
                    Text(
                        text = t("দৈনিক পড়ার বিষয়সমূহ"),
                        style = MaterialTheme.typography.titleSmall,
                        fontWeight = FontWeight.Bold,
                        color = MaterialTheme.colorScheme.onSurface
                    )
                    if (planDays != null || focusSubjects.isNotEmpty() || uiState.userSettings.studyPlanBank != null) {
                        val meta = buildList {
                            if (planDays != null) add("দিন ${bn(studyDayNumber)}/${bn(planDays)}")
                            uiState.userSettings.studyPlanBank?.let { add(it) }
                            if (focusSubjects.isNotEmpty()) add("${bn(focusSubjects.size)} বিষয়")
                        }.joinToString(" · ")
                        Text(
                            text = meta,
                            style = MaterialTheme.typography.labelSmall,
                            fontSize = 10.sp,
                            color = MaterialTheme.colorScheme.primary
                        )
                    }
                }
            }

            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(6.dp)
            ) {
                val extraCount = remember(recommendedTopics) {
                    recommendedTopics.count { it.adaptState == isr.offlineproject.bcsguru.model.TopicAdaptState.EXTRA }
                }
                if (extraCount > 0) {
                    Surface(
                        color = Color(0xFF10B981).copy(alpha = 0.12f),
                        shape = RoundedCornerShape(8.dp)
                    ) {
                        Text(
                            "🚀 +$extraCount",
                            modifier = Modifier.padding(horizontal = 7.dp, vertical = 4.dp),
                            fontSize = 11.sp,
                            fontWeight = FontWeight.Bold,
                            color = Color(0xFF10B981)
                        )
                    }
                }

                Surface(
                    color = MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.5f),
                    shape = RoundedCornerShape(10.dp)
                ) {
                    Row(Modifier.padding(horizontal = 8.dp, vertical = 4.dp), verticalAlignment = Alignment.CenterVertically) {
                        val progress = if (totalCount > 0) completedCount.toFloat() / totalCount else 0f
                        Box(Modifier.size(16.dp), contentAlignment = Alignment.Center) {
                            CircularProgressIndicator(
                                progress = { progress },
                                modifier = Modifier.fillMaxSize(),
                                strokeWidth = 2.dp,
                                color = MaterialTheme.colorScheme.primary,
                                trackColor = MaterialTheme.colorScheme.primary.copy(alpha = 0.15f)
                            )
                        }
                        Spacer(Modifier.width(6.dp))
                        Text(
                            "$completedCount/$totalCount",
                            style = MaterialTheme.typography.labelSmall,
                            fontWeight = FontWeight.Bold,
                            color = MaterialTheme.colorScheme.primary
                        )
                    }
                }
            }
        }

        // Priority Filter Chips
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .horizontalScroll(rememberScrollState())
                .padding(bottom = 10.dp),
            horizontalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            FilterChip(
                selected = selectedFilter == null,
                onClick = {
                    haptic.performLightTick(hapticsEnabled)
                    selectedFilter = null
                },
                label = {
                    Text(
                        "${t("সব")} (${recommendedTopics.size})",
                        style = MaterialTheme.typography.labelSmall,
                        fontWeight = if (selectedFilter == null) FontWeight.Bold else FontWeight.Medium
                    )
                },
                shape = RoundedCornerShape(12.dp),
                colors = FilterChipDefaults.filterChipColors(
                    selectedContainerColor = MaterialTheme.colorScheme.primaryContainer,
                    selectedLabelColor = MaterialTheme.colorScheme.onPrimaryContainer
                )
            )
            priorities.forEach { priority ->
                val pColor = priorityColor(priority)
                val count = recommendedTopics.count { it.priority == priority }
                val isSelected = selectedFilter == priority
                FilterChip(
                    selected = isSelected,
                    onClick = {
                        haptic.performLightTick(hapticsEnabled)
                        selectedFilter = if (isSelected) null else priority
                    },
                    leadingIcon = {
                        PriorityMeterIcon(priority = priority)
                    },
                    label = {
                        Text(
                            "${t(priority.label)} ($count)",
                            style = MaterialTheme.typography.labelSmall,
                            fontWeight = if (isSelected) FontWeight.Bold else FontWeight.Medium
                        )
                    },
                    shape = RoundedCornerShape(12.dp),
                    border = FilterChipDefaults.filterChipBorder(
                        enabled = true,
                        selected = isSelected,
                        borderColor = MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.5f),
                        selectedBorderColor = pColor.copy(alpha = 0.5f)
                    ),
                    colors = FilterChipDefaults.filterChipColors(
                        selectedContainerColor = pColor.copy(alpha = 0.14f),
                        selectedLabelColor = pColor
                    )
                )
            }
        }

        // Horizontal Topic Cards
        if (filtered.isEmpty()) {
            Surface(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(bottom = 8.dp),
                shape = RoundedCornerShape(16.dp),
                color = MaterialTheme.colorScheme.surfaceContainerLow,
                border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.45f))
            ) {
                Row(
                    modifier = Modifier.padding(14.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.SpaceBetween
                ) {
                    Text(
                        text = if (recommendedTopics.isEmpty()) t("আজকের পড়ার প্ল্যান তৈরি করুন") else t("ফিল্টারে কোনো টপিক নেই"),
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                        modifier = Modifier.weight(1f)
                    )
                    TextButton(onClick = { showCustomizerSheet = true }) {
                        Text(t("কাস্টমাইজ"), fontWeight = FontWeight.Bold)
                    }
                }
            }
        } else {
            LazyRow(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(bottom = 8.dp),
                contentPadding = PaddingValues(horizontal = 4.dp),
                horizontalArrangement = Arrangement.spacedBy(14.dp)
            ) {
                items(filtered, key = { it.topicPath.joinToString("/") }) { topic ->
                    AjkerPoraCard(
                        topic = topic,
                        onClick = { onTopicClick(topic.topicPath) },
                        onToggleCompletion = { onToggleCompletion(topic.topicPath) },
                        onQuickTest = {
                            viewModel.startExam(mode = "Practice", topic = topic.topicPath.last(), count = 10)
                        }
                    )
                }
            }
        }
        Spacer(Modifier.height(16.dp))
    }

    if (showCustomizerSheet) {
        var draftDays by remember(planDays) { mutableIntStateOf((planDays ?: 30).coerceIn(7, 365)) }
        var draftAutoGoal by remember(uiState.userSettings.autoCalculateGoal) { mutableStateOf(uiState.userSettings.autoCalculateGoal) }
        var draftDailyGoal by remember(uiState.userSettings.dailyGoal) { mutableIntStateOf(uiState.userSettings.dailyGoal.coerceIn(10, 300)) }
        var draftBank by remember(uiState.userSettings.studyPlanBank) { mutableStateOf(uiState.userSettings.studyPlanBank) }
        var draftFocusSubjects by remember(focusSubjects) { mutableStateOf(focusSubjects) }
        var draftHideCompleted by remember(hideCompleted) { mutableStateOf(hideCompleted) }
        var draftIncompleteFirst by remember(incompleteFirst) { mutableStateOf(incompleteFirst) }

        val subjectChoices = remember(recommendedTopics) {
            (listOf("বাংলা", "ইংরেজি", "গণিত", "বিজ্ঞান", "বাংলাদেশ", "আন্তর্জাতিক", "ভূগোল", "কম্পিউটার", "নৈতিকতা", "মানসিক দক্ষতা") +
                recommendedTopics.map { it.subject }).distinct()
        }
        val bankChoices = listOf(
            null to "সব (সিলেবাস)",
            "বিসিএস" to "বিসিএস",
            "প্রাইমারি" to "প্রাইমারি",
            "এনটিআরসিএ" to "এনটিআরসিএ"
        )
        val dayPresets = listOf(15, 30, 60, 90, 180)

        ModalBottomSheet(
            onDismissRequest = { showCustomizerSheet = false },
            containerColor = MaterialTheme.colorScheme.surface
        ) {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .verticalScroll(rememberScrollState())
                    .padding(horizontal = 18.dp)
                    .padding(bottom = 24.dp)
                    .navigationBarsPadding(),
                verticalArrangement = Arrangement.spacedBy(14.dp)
            ) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Column {
                        Text(t("স্টাডি প্ল্যান কাস্টমাইজার"), style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.Bold)
                        Text(t("আপনার গতি ও লক্ষ্য অনুযায়ী দৈনিক পড়া সাজান"), style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                    }
                    TextButton(onClick = {
                        showCustomizerSheet = false
                        viewModel.navigateTo(MainScreen.ADVANCED_STUDY_PLAN)
                    }) {
                        Text(t("সম্পূর্ণ প্ল্যান"), fontWeight = FontWeight.Bold)
                    }
                }

                HorizontalDivider()

                // 1. Plan Duration
                Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                    Text(t("প্ল্যানের মেয়াদ"), style = MaterialTheme.typography.titleSmall, fontWeight = FontWeight.Bold)
                    Text("${bn(draftDays)} ${t("দিন")}", fontWeight = FontWeight.Bold, color = MaterialTheme.colorScheme.primary)
                }
                Row(
                    modifier = Modifier.fillMaxWidth().horizontalScroll(rememberScrollState()),
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    dayPresets.forEach { d ->
                        FilterChip(
                            selected = draftDays == d,
                            onClick = { draftDays = d },
                            label = { Text("${bn(d)} ${t("দিন")}", fontSize = 12.sp) },
                            shape = RoundedCornerShape(10.dp)
                        )
                    }
                }
                Slider(
                    value = draftDays.toFloat(),
                    onValueChange = { draftDays = it.toInt().coerceIn(7, 365) },
                    valueRange = 7f..365f
                )

                // 2. Daily Question Goal
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Column(modifier = Modifier.weight(1f)) {
                        Text(t("স্মার্ট অটো-লক্ষ্য"), style = MaterialTheme.typography.titleSmall, fontWeight = FontWeight.Bold)
                        Text(
                            if (draftAutoGoal) "${t("প্রস্তাবিত")}: ${bn(uiState.smartSuggestedGoal)} ${t("প্রশ্ন/দিন")}"
                            else "${t("কাস্টম লক্ষ্য")}: ${bn(draftDailyGoal)} ${t("প্রশ্ন/দিন")}",
                            style = MaterialTheme.typography.labelSmall,
                            color = MaterialTheme.colorScheme.primary
                        )
                    }
                    Switch(checked = draftAutoGoal, onCheckedChange = { draftAutoGoal = it })
                }
                if (!draftAutoGoal) {
                    Slider(
                        value = draftDailyGoal.toFloat(),
                        onValueChange = { draftDailyGoal = ((it.toInt() + 5) / 10 * 10).coerceIn(10, 300) },
                        valueRange = 10f..300f,
                        steps = 28
                    )
                }

                HorizontalDivider()

                // 3. Target Bank
                Text(t("টার্গেট প্রশ্ন ব্যাংক"), style = MaterialTheme.typography.titleSmall, fontWeight = FontWeight.Bold)
                Row(
                    modifier = Modifier.fillMaxWidth().horizontalScroll(rememberScrollState()),
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    bankChoices.forEach { (bankKey, bankLabel) ->
                        FilterChip(
                            selected = draftBank == bankKey,
                            onClick = { draftBank = bankKey },
                            label = { Text(t(bankLabel), fontSize = 12.sp) },
                            shape = RoundedCornerShape(10.dp)
                        )
                    }
                }

                // 4. Focus Subjects
                Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = Alignment.CenterVertically) {
                    Text(t("অগ্রাধিকার বিষয়"), style = MaterialTheme.typography.titleSmall, fontWeight = FontWeight.Bold)
                    if (draftFocusSubjects.isNotEmpty()) {
                        TextButton(onClick = { draftFocusSubjects = emptySet() }) {
                            Text(t("সব দেখান"), fontSize = 12.sp)
                        }
                    }
                }
                Row(
                    modifier = Modifier.fillMaxWidth().horizontalScroll(rememberScrollState()),
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    subjectChoices.forEach { subj ->
                        val selected = subj in draftFocusSubjects
                        FilterChip(
                            selected = selected,
                            onClick = {
                                draftFocusSubjects = if (selected) draftFocusSubjects - subj else draftFocusSubjects + subj
                            },
                            label = { Text(subj, fontSize = 12.sp) },
                            shape = RoundedCornerShape(10.dp)
                        )
                    }
                }

                // 5. Display Toggles
                Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = Alignment.CenterVertically) {
                    Text(t("সম্পন্ন টপিক লুকান"), style = MaterialTheme.typography.bodyMedium)
                    Switch(checked = draftHideCompleted, onCheckedChange = { draftHideCompleted = it })
                }
                Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = Alignment.CenterVertically) {
                    Text(t("অসমাপ্ত টপিক আগে দেখান"), style = MaterialTheme.typography.bodyMedium)
                    Switch(checked = draftIncompleteFirst, onCheckedChange = { draftIncompleteFirst = it })
                }

                // 6. Action Row
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    OutlinedButton(
                        onClick = {
                            focusSubjects = emptySet()
                            hideCompleted = false
                            incompleteFirst = true
                            showCustomizerSheet = false
                        },
                        modifier = Modifier.weight(1f),
                        shape = RoundedCornerShape(12.dp)
                    ) {
                        Text(t("রিসেট"))
                    }
                    Button(
                        onClick = {
                            haptic.performActionTick(hapticsEnabled)
                            focusSubjects = draftFocusSubjects
                            hideCompleted = draftHideCompleted
                            incompleteFirst = draftIncompleteFirst
                            viewModel.updateSettings(
                                uiState.userSettings.copy(
                                    autoCalculateGoal = draftAutoGoal,
                                    dailyGoal = draftDailyGoal
                                )
                            )
                            if (draftBank != uiState.userSettings.studyPlanBank) {
                                viewModel.setPlanBank(draftBank)
                            }
                            if (draftDays != planDays) {
                                viewModel.updateStudyPlan(draftDays)
                            } else {
                                viewModel.refreshSyllabusProgress()
                            }
                            showCustomizerSheet = false
                        },
                        modifier = Modifier.weight(1.5f),
                        shape = RoundedCornerShape(12.dp)
                    ) {
                        Icon(Icons.Default.Check, null, modifier = Modifier.size(18.dp))
                        Spacer(Modifier.width(6.dp))
                        Text(t("প্রয়োগ করুন"), fontWeight = FontWeight.Bold)
                    }
                }
            }
        }
    }
}

@Composable
fun priorityColor(priority: TopicPriority): Color = when (priority) {
    TopicPriority.HIGH -> amoledAccent(Color(0xFFEF4444))
    TopicPriority.MEDIUM -> amoledAccent(Color(0xFFF59E0B))
    TopicPriority.LOW -> amoledAccent(Color(0xFF10B981))
}

@Composable
fun PriorityMeterIcon(
    priority: TopicPriority,
    modifier: Modifier = Modifier
) {
    val activeColor = priorityColor(priority)
    val inactiveColor = activeColor.copy(alpha = 0.22f)
    val activeBars = when (priority) {
        TopicPriority.HIGH -> 3
        TopicPriority.MEDIUM -> 2
        TopicPriority.LOW -> 1
    }
    Row(
        modifier = modifier,
        verticalAlignment = Alignment.Bottom,
        horizontalArrangement = Arrangement.spacedBy(2.dp)
    ) {
        val heights = listOf(5.dp, 8.dp, 11.dp)
        heights.forEachIndexed { index, barHeight ->
            Box(
                modifier = Modifier
                    .width(2.5.dp)
                    .height(barHeight)
                    .clip(RoundedCornerShape(1.5.dp))
                    .background(if (index < activeBars) activeColor else inactiveColor)
            )
        }
    }
}

@Composable
fun PriorityBadge(
    priority: TopicPriority,
    showLabel: Boolean = false
) {
    val color = priorityColor(priority)
    Surface(
        color = color.copy(alpha = 0.12f),
        shape = RoundedCornerShape(6.dp),
        border = BorderStroke(0.5.dp, color.copy(alpha = 0.28f))
    ) {
        Row(
            modifier = Modifier.padding(horizontal = 6.dp, vertical = 3.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(4.dp)
        ) {
            PriorityMeterIcon(priority = priority)
            if (showLabel) {
                Text(
                    text = t(priority.label),
                    style = MaterialTheme.typography.labelSmall,
                    fontSize = 10.sp,
                    fontWeight = FontWeight.Bold,
                    color = color
                )
            }
        }
    }
}

@Composable
fun AjkerPoraCard(
    topic: RecommendedTopic,
    onClick: () -> Unit,
    onToggleCompletion: () -> Unit,
    onQuickTest: () -> Unit
) {
    val topicTitle = topic.topicPath.last()

    val color = when {
        topic.subject.contains("English") -> amoledAccent(Color(0xFF3B82F6))
        topic.subject.contains("বাংলা") -> amoledAccent(Color(0xFFEF4444))
        topic.subject.contains("গণিত") -> amoledAccent(Color(0xFF8B5CF6))
        topic.subject.contains("বিজ্ঞান") -> amoledAccent(Color(0xFF10B981))
        topic.subject.contains("বাংলাদেশ") -> amoledAccent(Color(0xFFF59E0B))
        topic.subject.contains("আন্তর্জাতিক") -> amoledAccent(Color(0xFFF43F5E))
        topic.subject.contains("ভূগোল") -> amoledAccent(Color(0xFF14B8A6))
        topic.subject.contains("কম্পিউটার") -> amoledAccent(Color(0xFF06B6D4))
        topic.subject.contains("মানসিক") -> amoledAccent(Color(0xFFEC4899))
        topic.subject.contains("নৈতিকতা") -> Color(0xFF64748B)
        else -> amoledAccent(Color(0xFF6366F1))
    }

    val haptic = LocalHapticFeedback.current
    val hapticsEnabled = LocalHapticsEnabled.current
    val isDarkBg = MaterialTheme.colorScheme.background.luminance() < 0.5f
    val isAmoledBg = MaterialTheme.colorScheme.background == Color.Black
    val cardContainerColor = when {
        isAmoledBg -> Color(0xFF0A0F18)
        isDarkBg -> Color(0xFF121B2B)
        topic.isCompleted -> Color(0xFFF1F7FF)
        else -> Color(0xFFF5F9FF)
    }
    val inactiveCheckBg = if (isDarkBg) Color(0xFF1E293B) else Color(0xFFE4EEFF)

    Card(
        modifier = Modifier
            .width(220.dp)
            .height(150.dp),
        shape = RoundedCornerShape(20.dp),
        colors = CardDefaults.cardColors(
            containerColor = cardContainerColor
        ),
        elevation = CardDefaults.cardElevation(if (topic.isCompleted) 0.dp else 2.dp),
        border = BorderStroke(
            1.dp,
            if (topic.isCompleted) Color(0xFF10B981).copy(alpha = 0.45f) else Color(0xFF93C5FD).copy(alpha = 0.45f)
        ),
        onClick = {
            haptic.performLightTick(hapticsEnabled)
            onClick()
        }
    ) {
        Column(
            modifier = Modifier
                .padding(horizontal = 14.dp, vertical = 12.dp)
                .fillMaxSize(),
            verticalArrangement = Arrangement.SpaceBetween
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween
            ) {
                Surface(
                    modifier = Modifier.weight(1f, fill = false),
                    color = color.copy(alpha = 0.13f),
                    shape = RoundedCornerShape(8.dp)
                ) {
                    Text(
                        text = topic.subject,
                        style = MaterialTheme.typography.labelSmall,
                        color = color,
                        fontWeight = FontWeight.Bold,
                        modifier = Modifier.padding(horizontal = 7.dp, vertical = 3.dp),
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                }
                Spacer(Modifier.width(6.dp))
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(5.dp)
                ) {
                    PriorityBadge(topic.priority)
                    TopicStateBadge(topic)
                }
            }

            Column(verticalArrangement = Arrangement.spacedBy(2.dp)) {
                Text(
                    text = topicTitle,
                    style = MaterialTheme.typography.titleSmall,
                    fontSize = 14.5.sp,
                    fontWeight = FontWeight.Bold,
                    color = if (topic.isCompleted) MaterialTheme.colorScheme.onSurfaceVariant else MaterialTheme.colorScheme.onSurface,
                    maxLines = 2,
                    overflow = TextOverflow.Ellipsis,
                    lineHeight = 19.sp
                )
                val subBreadcrumb = topic.topicPath.drop(1).dropLast(1).lastOrNull()
                if (!subBreadcrumb.isNullOrBlank()) {
                    Text(
                        text = subBreadcrumb,
                        style = MaterialTheme.typography.labelSmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                }
            }

            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween
            ) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    Box(Modifier.size(28.dp), contentAlignment = Alignment.Center) {
                        CircularProgressIndicator(
                            progress = { topic.completionPercentage / 100f },
                            modifier = Modifier.fillMaxSize(),
                            strokeWidth = 2.5.dp,
                            color = if (topic.isCompleted) Color(0xFF10B981) else color,
                            trackColor = color.copy(alpha = 0.15f)
                        )
                        Text(
                            "${topic.completionPercentage}%",
                            fontSize = 8.sp,
                            fontWeight = FontWeight.Bold,
                            color = if (topic.isCompleted) Color(0xFF10B981) else color
                        )
                    }
                    Column {
                        Text(
                            text = if (topic.isCompleted) t("সম্পন্ন") else t("পড়ুন"),
                            style = MaterialTheme.typography.labelSmall,
                            fontWeight = FontWeight.SemiBold,
                            color = if (topic.isCompleted) Color(0xFF10B981) else MaterialTheme.colorScheme.onSurfaceVariant
                        )
                        if (topic.questionCount > 0) {
                            Text(
                                text = "${bn(topic.questionCount)} ${t("প্রশ্ন")}",
                                style = MaterialTheme.typography.labelSmall,
                                fontSize = 10.sp,
                                color = MaterialTheme.colorScheme.primary
                            )
                        }
                    }
                }

                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    FilledTonalIconButton(
                        onClick = {
                            haptic.performActionTick(hapticsEnabled)
                            onQuickTest()
                        },
                        modifier = Modifier.size(30.dp),
                        shape = CircleShape,
                        colors = IconButtonDefaults.filledTonalIconButtonColors(
                            containerColor = color.copy(alpha = 0.13f),
                            contentColor = color
                        )
                    ) {
                        Icon(Icons.Default.FlashOn, null, modifier = Modifier.size(15.dp))
                    }

                    FilledTonalIconButton(
                        onClick = {
                            haptic.performActionTick(hapticsEnabled)
                            onToggleCompletion()
                        },
                        modifier = Modifier.size(30.dp),
                        shape = CircleShape,
                        colors = IconButtonDefaults.filledTonalIconButtonColors(
                            containerColor = if (topic.isCompleted) Color(0xFF10B981) else inactiveCheckBg,
                            contentColor = if (topic.isCompleted) Color.White else MaterialTheme.colorScheme.primary
                        )
                    ) {
                        Icon(
                            if (topic.isCompleted) Icons.Default.Check else Icons.Default.CheckCircleOutline,
                            null,
                            modifier = Modifier.size(15.dp)
                        )
                    }
                }
            }
        }
    }
}

@Composable
fun RecentResultsSection(
    results: List<QuizResult>,
    onSeeAll: () -> Unit,
    onItemClick: (QuizResult) -> Unit = {}
) {
    val haptic = LocalHapticFeedback.current
    val hapticsEnabled = LocalHapticsEnabled.current
    if (results.isEmpty()) return

    Column {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(bottom = 8.dp),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            SectionHeader(t("সাম্প্রতিক ফলাফল"), Icons.Default.History)
            TextButton(onClick = {
                haptic.performLightTick(hapticsEnabled)
                onSeeAll()
            }) {
                Text(t("সব দেখুন"), fontWeight = FontWeight.Bold)
                Icon(Icons.Default.ChevronRight, null, modifier = Modifier.size(16.dp))
            }
        }

        val topResults = remember(results) { results.take(8) }
        LazyRow(
            modifier = Modifier.fillMaxWidth(),
            contentPadding = PaddingValues(horizontal = 4.dp),
            horizontalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            items(topResults, key = { it.id }) { result ->
                RecentResultCard(result, onClick = { onItemClick(result) })
            }
        }
    }
}

@Composable
fun TtsEngineInstallPrompt(
    isEnglish: Boolean,
    onDownload: () -> Unit,
    onDismiss: () -> Unit
) {
    val haptic = LocalHapticFeedback.current
    val hapticsEnabled = LocalHapticsEnabled.current
    Card(
        modifier = Modifier.fillMaxWidth(),
        shape = RoundedCornerShape(22.dp),
        colors = CardDefaults.cardColors(containerColor = Color.Transparent),
        elevation = CardDefaults.cardElevation(1.dp)
    ) {
        Box(
            modifier = Modifier.background(
                Brush.horizontalGradient(
                    listOf(amoledAccent(Color(0xFF8B5CF6)), amoledAccent(Color(0xFF6366F1)))
                )
            )
        ) {
            Row(Modifier.padding(18.dp), verticalAlignment = Alignment.CenterVertically) {
                Box(
                    Modifier
                        .size(46.dp)
                        .background(amoledSurface(Color.White).copy(alpha = 0.2f), RoundedCornerShape(14.dp)),
                    contentAlignment = Alignment.Center
                ) {
                    Icon(Icons.Default.RecordVoiceOver, null, tint = Color.White)
                }
                Spacer(Modifier.width(14.dp))
                Column(Modifier.weight(1f)) {
                    Text(
                        if (isEnglish) "Install the Bengali voice engine" else "বাংলা ভয়েস ইঞ্জিন ইনস্টল করুন",
                        fontWeight = FontWeight.Bold,
                        color = Color.White,
                        fontSize = 14.sp
                    )
                    Spacer(Modifier.height(4.dp))
                    Text(
                        if (isEnglish)
                            "Add the offline Bengali female voice so explanations can be read aloud — even without internet."
                        else
                            "অফলাইন বাংলা নারী কণ্ঠ যোগ করুন — ব্যাখ্যা পড়ে শোনানো যাবে, ইন্টারনেট ছাড়াই।",
                        fontSize = 12.sp,
                        color = Color.White.copy(alpha = 0.9f)
                    )
                    Spacer(Modifier.height(10.dp))
                    Button(
                        onClick = {
                            haptic.performActionTick(hapticsEnabled)
                            onDownload()
                        },
                        colors = ButtonDefaults.buttonColors(containerColor = Color.White),
                        shape = RoundedCornerShape(10.dp),
                        contentPadding = PaddingValues(horizontal = 14.dp, vertical = 6.dp)
                    ) {
                        Icon(
                            Icons.Default.CloudDownload,
                            null,
                            tint = amoledAccent(Color(0xFF6366F1)),
                            modifier = Modifier.size(16.dp)
                        )
                        Spacer(Modifier.width(6.dp))
                        Text(
                            if (isEnglish) "Download" else "ডাউনলোড",
                            color = amoledAccent(Color(0xFF4F46E5)),
                            fontWeight = FontWeight.Bold,
                            fontSize = 12.sp
                        )
                    }
                }
                IconButton(onClick = {
                    haptic.performLightTick(hapticsEnabled)
                    onDismiss()
                }) {
                    Icon(Icons.Default.Close, null, tint = Color.White.copy(alpha = 0.8f))
                }
            }
        }
    }
}
