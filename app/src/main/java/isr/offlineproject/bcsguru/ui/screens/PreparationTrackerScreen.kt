package isr.offlineproject.bcsguru.ui.screens

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.*
import androidx.compose.material.icons.filled.*
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.expandVertically
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.shrinkVertically
import isr.offlineproject.bcsguru.model.CalendarEvent
import isr.offlineproject.bcsguru.model.PreparationAnalysis
import isr.offlineproject.bcsguru.model.StudyPhase
import isr.offlineproject.bcsguru.model.StudyPlan
import isr.offlineproject.bcsguru.model.StudyPlanDay
import isr.offlineproject.bcsguru.repository.CalendarEventStore
import isr.offlineproject.bcsguru.service.AlarmHelper
import isr.offlineproject.bcsguru.service.StudyPlanEngine
import isr.offlineproject.bcsguru.viewmodel.MainScreen
import isr.offlineproject.bcsguru.viewmodel.QuestionViewModel
import java.text.SimpleDateFormat
import java.util.*
import isr.offlineproject.bcsguru.ui.theme.t
import isr.offlineproject.bcsguru.ui.theme.LocalAppLanguage
import isr.offlineproject.bcsguru.ui.theme.amoledAccent
import isr.offlineproject.bcsguru.ui.theme.amoledSurface
import isr.offlineproject.bcsguru.ui.theme.amoledText

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun PreparationTrackerScreen(
    viewModel: QuestionViewModel,
    initialDateKey: String? = null,
    onInitialDateConsumed: () -> Unit = {}
) {
    val uiState by viewModel.uiState.collectAsState()
    val isEnglish = uiState.userSettings.language == "English"
    val streak = viewModel.getStreak()
    val accuracy = viewModel.getOverallAccuracy()
    val subjectStats = viewModel.getSubjectStats()
    val weeklyProgress = viewModel.getWeeklyProgress()
    val examHistory = uiState.examHistory

    // Ensure the smart study plan is fresh when this screen opens.
    LaunchedEffect(Unit) {
        if (uiState.userSettings.selectedPlanDays != null) viewModel.buildStudyPlan()
    }
    val todayStr = remember { SimpleDateFormat("yyyy-MM-dd", Locale.US).format(Date()) }

    Scaffold(
        topBar = {
            TopAppBar(
                title = { Text("প্রিপারেশন ট্র্যাকার", fontWeight = FontWeight.Bold) },
                navigationIcon = {
                    IconButton(onClick = { viewModel.navigateTo(MainScreen.HOME) }) {
                        Icon(Icons.AutoMirrored.Filled.ArrowBack, "Back")
                    }
                },
                colors = TopAppBarDefaults.topAppBarColors(containerColor = amoledSurface(Color.White))
            )
        }
    ) { padding ->
        Column(
            modifier = Modifier
                .padding(padding)
                .fillMaxSize()
                .background(amoledSurface(Color(0xFFF8FAFC)))
                .verticalScroll(rememberScrollState())
                .padding(16.dp),
            verticalArrangement = Arrangement.spacedBy(16.dp)
        ) {
            // Summary Dashboard
            Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(12.dp)) {
                TrackerStatCard("স্ট্রিক", "$streak দিন", Icons.Default.Whatshot, amoledAccent(Color(0xFFF97316)), Modifier.weight(1f))
                TrackerStatCard("সঠিকতা", "$accuracy%", Icons.Default.CheckCircle, amoledAccent(Color(0xFF10B981)), Modifier.weight(1f))
            }

            // Reading dashboard — derived from the dated study-activity feed
            val readingStreak = viewModel.getReadingStreak()
            val todayReadingMinutes = viewModel.getTodayReadingMinutes()
            Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(12.dp)) {
                TrackerStatCard(
                    t("পড়ার ধারা"),
                    "$readingStreak" + t(" দিন"),
                    Icons.Default.MenuBook,
                    amoledAccent(Color(0xFF6366F1)),
                    Modifier.weight(1f)
                )
                TrackerStatCard(
                    t("আজকের পড়া"),
                    "$todayReadingMinutes" + t(" মিনিট"),
                    Icons.Default.Timer,
                    amoledAccent(Color(0xFF14B8A6)),
                    Modifier.weight(1f)
                )
            }

            // Question-target streak (separate from the plan-day streak)
            Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(12.dp)) {
                TrackerStatCard(
                    t("প্রশ্ন স্ট্রিক"),
                    StudyPlanEngine.bn(uiState.questionStreak) + t(" দিন"),
                    Icons.Default.Quiz,
                    amoledAccent(Color(0xFF8B5CF6)),
                    Modifier.weight(1f)
                )
                TrackerStatCard(
                    t("সেরা প্রশ্ন স্ট্রিক"),
                    StudyPlanEngine.bn(uiState.questionBestStreak) + t(" দিন"),
                    Icons.Default.EmojiEvents,
                    amoledAccent(Color(0xFFD97706)),
                    Modifier.weight(1f)
                )
            }

            // ── Today's Plan (from the smart study plan) ──
            TodayPlanCard(
                plan = uiState.studyPlan,
                analysis = uiState.preparationAnalysis,
                today = todayStr,
                completedPaths = uiState.completedSyllabusPaths,
                readPaths = uiState.readTopicPaths,
                questionProgress = uiState.todayQuestionProgress,
                onOpenTopic = { viewModel.setLearningTopic(it) },
                onOpenPlan = { viewModel.navigateTo(MainScreen.ADVANCED_STUDY_PLAN) }
            )

            // Weekly Progress Chart (Simplified)
            Card(
                modifier = Modifier.fillMaxWidth(),
                shape = RoundedCornerShape(20.dp),
                colors = CardDefaults.cardColors(containerColor = amoledSurface(Color.White)),
                elevation = CardDefaults.cardElevation(2.dp)
            ) {
                Column(Modifier.padding(20.dp)) {
                    Text("সাপ্তাহিক অগ্রগতি", fontWeight = FontWeight.Bold, fontSize = 16.sp)
                    Spacer(Modifier.height(20.dp))
                    Row(
                        Modifier.height(100.dp).fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.Bottom
                    ) {
                        weeklyProgress.values.forEachIndexed { index, count ->
                            val maxCount = weeklyProgress.values.maxOrNull() ?: 0
                            val heightFactor = if (maxCount > 0) count.toFloat() / maxCount else 0f
                            Box(
                                Modifier
                                    .width(30.dp)
                                    .fillMaxHeight(heightFactor.coerceIn(0.1f, 1f))
                                    .background(if (index == weeklyProgress.todayIndex) amoledAccent(Color(0xFF6366F1)) else amoledSurface(Color(0xFFE2E8F0)), RoundedCornerShape(topStart = 4.dp, topEnd = 4.dp))
                            )
                        }
                    }
                    Row(Modifier.fillMaxWidth().padding(top = 8.dp), horizontalArrangement = Arrangement.SpaceBetween) {
                        listOf(t("শনি"), t("রবি"), t("সোম"), t("মঙ্গল"), t("বুধ"), t("বৃহঃ"), t("শুক্র")).forEach { 
                            Text(it, fontSize = 10.sp, color = Color.Gray)
                        }
                    }
                }
            }

            // Syllabus Progress (Pora Hoyeche)
            val completedPaths = viewModel.uiState.collectAsState().value.completedSyllabusPaths
            val totalTopics = 150 // Mock total topics for now
            val syllabusPct = if (totalTopics > 0) (completedPaths.size * 100 / totalTopics).coerceAtMost(100) else 0

            Text("সিলেবাস স্ট্যাটাস (পড়া হয়েছে)", fontWeight = FontWeight.Bold, fontSize = 18.sp, modifier = Modifier.padding(top = 8.dp))
            
            Card(
                modifier = Modifier.fillMaxWidth(),
                shape = RoundedCornerShape(20.dp),
                colors = CardDefaults.cardColors(containerColor = amoledSurface(Color(0xFFEFF6FF))),
                elevation = CardDefaults.cardElevation(0.dp)
            ) {
                Row(Modifier.padding(20.dp), verticalAlignment = Alignment.CenterVertically) {
                    Box(Modifier.size(60.dp), contentAlignment = Alignment.Center) {
                        CircularProgressIndicator(
                            progress = { syllabusPct / 100f },
                            modifier = Modifier.fillMaxSize(),
                            color = amoledAccent(Color(0xFF3B82F6)),
                            strokeWidth = 6.dp,
                            trackColor = amoledSurface(Color(0xFFDBEAFE))
                        )
                        Text("$syllabusPct%", fontWeight = FontWeight.Bold, fontSize = 14.sp)
                    }
                    Spacer(Modifier.width(20.dp))
                    Column {
                        Text(t("মোট পড়া শেষ"), fontWeight = FontWeight.Bold)
                        Text(if (isEnglish) "${completedPaths.size} topics completed" else "${completedPaths.size}টি টপিক শেষ হয়েছে", color = amoledText(Color(0xFF1D4ED8)), fontSize = 14.sp)
                    }
                }
            }

            // ── Week at a Glance (above the calendar) ──
            WeekAtAGlanceCard(
                examHistory = examHistory,
                studyActivities = uiState.studyActivities,
                questionReadCountByDate = uiState.readQuestionCountByDate
            )

            // ── Study Heatmap (scrollable — up to 6 months) ──
            StudyHeatmap(
                examHistory = examHistory,
                studyActivities = uiState.studyActivities,
                questionReadCountByDate = uiState.readQuestionCountByDate,
                initialDateKey = initialDateKey,
                onInitialDateConsumed = onInitialDateConsumed
            )

            // Subject-wise Breakdown
            Text(t("বিষয়ভিত্তিক পরিসংখ্যান (অনুশীলন)"), fontWeight = FontWeight.Bold, fontSize = 18.sp, modifier = Modifier.padding(top = 8.dp))
            
            subjectStats.forEach { (subject, stats) ->
                val (correct, total) = stats
                val subAccuracy = if (total > 0) (correct * 100 / total).toInt() else 0
                val correctDisplay = if (correct % 1.0 == 0.0) correct.toInt().toString() else "%.1f".format(correct)
                
                Card(
                    modifier = Modifier.fillMaxWidth(),
                    shape = RoundedCornerShape(16.dp),
                    colors = CardDefaults.cardColors(containerColor = amoledSurface(Color.White)),
                    border = androidx.compose.foundation.BorderStroke(1.dp, amoledSurface(Color(0xFFE2E8F0)))
                ) {
                    Column(Modifier.padding(16.dp)) {
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            Row(Modifier.weight(1f), verticalAlignment = Alignment.CenterVertically) {
                                Text(subject, fontWeight = FontWeight.Bold)
                                BanglaTag(subject)
                            }
                            Text("$subAccuracy%", color = if (subAccuracy > 70) amoledText(Color(0xFF10B981)) else amoledText(Color(0xFFEF4444)), fontWeight = FontWeight.Black)
                        }
                        Spacer(Modifier.height(8.dp))
                        LinearProgressIndicator(
                            progress = { subAccuracy / 100f },
                            modifier = Modifier.fillMaxWidth().height(8.dp).clip(RoundedCornerShape(4.dp)),
                            color = if (subAccuracy > 70) amoledAccent(Color(0xFF10B981)) else amoledAccent(Color(0xFF6366F1)),
                            trackColor = amoledSurface(Color(0xFFF1F5F9))
                        )
                        Text(if (isEnglish) "$correctDisplay/$total correct" else "$correctDisplay/$total প্রশ্ন সঠিক", fontSize = 12.sp, color = Color.Gray, modifier = Modifier.padding(top = 4.dp))
                    }
                }
            }
        }
    }
}

/**
 * Today's Plan card — surfaces the smart study plan's current day on the
 * tracker dashboard: phase, topics with live completion marks, today's
 * question target, an on-track indicator, and a one-tap "mark day complete".
 * Tapping the header opens the full plan screen.
 */
@Composable
private fun TodayPlanCard(
    plan: StudyPlan?,
    analysis: PreparationAnalysis?,
    today: String,
    completedPaths: Set<String>,
    readPaths: Set<String>,
    onOpenPlan: () -> Unit,
    questionProgress: isr.offlineproject.bcsguru.model.QuestionTargetProgress? = null,
    onOpenTopic: (List<String>) -> Unit = {}
) {
    val todayDay = plan?.days?.firstOrNull { it.date == today }
    val accent = amoledAccent(Color(0xFF6366F1))

    Card(
        modifier = Modifier.fillMaxWidth(),
        shape = RoundedCornerShape(20.dp),
        colors = CardDefaults.cardColors(containerColor = amoledSurface(Color.White)),
        elevation = CardDefaults.cardElevation(2.dp)
    ) {
        Column(Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
            // Header
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically
            ) {
                Icon(Icons.Default.EventNote, null, tint = accent, modifier = Modifier.size(20.dp))
                Spacer(Modifier.width(8.dp))
                Text(
                    t("আজকের প্ল্যান"),
                    fontWeight = FontWeight.Bold,
                    fontSize = 16.sp,
                    modifier = Modifier.weight(1f)
                )
                TextButton(onClick = onOpenPlan) {
                    Text(t("পরিকল্পনা দেখুন"), fontSize = 12.sp, color = accent)
                }
            }

            when {
                plan == null -> {
                    // No plan yet — prompt to start one.
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Text(
                            t("আজকের প্ল্যান তৈরি করতে একটি স্টাডি প্ল্যান শুরু করুন"),
                            fontSize = 13.sp,
                            color = amoledText(Color(0xFF64748B)),
                            modifier = Modifier.weight(1f)
                        )
                        Button(
                            onClick = onOpenPlan,
                            colors = ButtonDefaults.buttonColors(containerColor = accent)
                        ) {
                            Text(t("প্ল্যান শুরু করুন"), fontSize = 12.sp, color = Color.White)
                        }
                    }
                }
                today < plan.startDate -> {
                    // Plan starts in the future.
                    Text(
                        t("প্ল্যান শুরু হবে") + " " + bnDate(plan.startDate),
                        fontSize = 13.sp,
                        color = amoledText(Color(0xFF64748B))
                    )
                }
                todayDay == null -> {
                    Text(
                        t("আজকের জন্য কোনো পরিকল্পনা নেই — প্ল্যানটি শেষ হয়ে গেছে।"),
                        fontSize = 13.sp,
                        color = amoledText(Color(0xFF64748B))
                    )
                }
                else -> {
                    // Phase + day info
                    Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                        Icon(phaseIcon(todayDay.phase), null, tint = phaseColor(todayDay.phase), modifier = Modifier.size(14.dp))
                        Text(
                            t(todayDay.phase.label),
                            fontSize = 11.sp,
                            fontWeight = FontWeight.Bold,
                            color = phaseColor(todayDay.phase)
                        )
                        if (todayDay.isRevisionDay) {
                            Surface(shape = RoundedCornerShape(6.dp), color = amoledAccent(Color(0xFFF59E0B)).copy(alpha = 0.14f)) {
                                Text(
                                    t("রিভিশন"),
                                    modifier = Modifier.padding(horizontal = 6.dp, vertical = 2.dp),
                                    fontSize = 9.sp,
                                    fontWeight = FontWeight.Bold,
                                    color = amoledAccent(Color(0xFFD97706))
                                )
                            }
                        }
                        Spacer(Modifier.weight(1f))
                        Text(
                            "${t("দিন")} ${StudyPlanEngine.bn(todayDay.dayNumber)} / ${StudyPlanEngine.bn(plan.planDays)}",
                            fontSize = 12.sp,
                            fontWeight = FontWeight.Bold,
                            color = amoledText(Color(0xFF334155))
                        )
                    }

                    // Stats: topics + question target
                    Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                        MiniPlanStat(
                            value = StudyPlanEngine.bn(todayDay.topicCount),
                            label = t("টপিক"),
                            color = amoledAccent(Color(0xFF6366F1)),
                            modifier = Modifier.weight(1f)
                        )
                        MiniPlanStat(
                            value = StudyPlanEngine.bn(todayDay.questionTarget),
                            label = t("প্রশ্ন"),
                            color = amoledAccent(Color(0xFF10B981)),
                            modifier = Modifier.weight(1f)
                        )
                        MiniPlanStat(
                            value = StudyPlanEngine.bn(analysis?.readinessPercent ?: 0) + "%",
                            label = t("প্রস্তুতি"),
                            color = amoledAccent(Color(0xFFF59E0B)),
                            modifier = Modifier.weight(1f)
                        )
                    }

                    // Live question counter: solved vs target, with the extra-credit
                    // badge when the user solved beyond today's plan target.
                    if (questionProgress != null && questionProgress.target > 0) {
                        Row(Modifier.fillMaxWidth().padding(top = 2.dp), verticalAlignment = Alignment.CenterVertically) {
                            Icon(
                                Icons.Default.Quiz,
                                null,
                                tint = amoledAccent(Color(0xFF10B981)),
                                modifier = Modifier.size(14.dp)
                            )
                            Spacer(Modifier.width(6.dp))
                            Text(
                                "${t("প্রশ্ন সমাধান")}: ${StudyPlanEngine.bn(questionProgress.solved)}/${StudyPlanEngine.bn(questionProgress.target)}",
                                fontSize = 12.sp,
                                fontWeight = FontWeight.Bold,
                                color = if (questionProgress.solved >= questionProgress.target)
                                    amoledAccent(Color(0xFF10B981)) else amoledText(Color(0xFF475569))
                            )
                            if (questionProgress.extra > 0) {
                                Spacer(Modifier.width(8.dp))
                                Surface(
                                    shape = RoundedCornerShape(6.dp),
                                    color = amoledAccent(Color(0xFFD1FAE5))
                                ) {
                                    Text(
                                        "🚀 +${StudyPlanEngine.bn(questionProgress.extra)} ${t("প্রশ্ন")}",
                                        modifier = Modifier.padding(horizontal = 6.dp, vertical = 2.dp),
                                        fontSize = 10.sp,
                                        fontWeight = FontWeight.Black,
                                        color = amoledText(Color(0xFF047857))
                                    )
                                }
                            }
                        }
                        // Split: how much came from finished exams vs reading.
                        if (questionProgress.practiced > 0 || questionProgress.read > 0) {
                            Text(
                                "${t("পরীক্ষা")} ${StudyPlanEngine.bn(questionProgress.practiced)} · ${t("পড়া")} ${StudyPlanEngine.bn(questionProgress.read)}",
                                fontSize = 11.sp,
                                color = amoledText(Color(0xFF94A3B8)),
                                modifier = Modifier.padding(top = 2.dp)
                            )
                        }
                    }

                    // Today's topics with live completion marks
                    if (todayDay.topicCount > 0) {
                        todayDay.topicPaths.take(5).forEach { path ->
                            val key = path.joinToString(" > ")
                            val isDone = completedPaths.contains(key) || readPaths.contains(key)
                            Row(
                                modifier = Modifier.fillMaxWidth().padding(top = 2.dp),
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Icon(
                                    if (isDone) Icons.Default.CheckCircle else Icons.Default.PlayCircle,
                                    null,
                                    tint = if (isDone) amoledAccent(Color(0xFF10B981)) else amoledText(Color(0xFF94A3B8)),
                                    modifier = Modifier.size(15.dp)
                                )
                                Spacer(Modifier.width(8.dp))
                                Text(
                                    path.lastOrNull() ?: "",
                                    fontSize = 12.sp,
                                    color = if (isDone) amoledText(Color(0xFF94A3B8)) else amoledText(Color(0xFF334155)),
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis,
                                    modifier = Modifier.weight(1f)
                                )
                                BanglaTag(path.lastOrNull() ?: "")
                                Spacer(Modifier.width(2.dp))
                                // Jump to this topic's questions (syllabus/smart-study).
                                IconButton(
                                    onClick = { onOpenTopic(path) },
                                    modifier = Modifier.size(26.dp)
                                ) {
                                    Icon(
                                        Icons.Default.Quiz,
                                        t("প্রশ্ন"),
                                        tint = amoledAccent(Color(0xFF6366F1)),
                                        modifier = Modifier.size(14.dp)
                                    )
                                }
                            }
                        }
                        val doneCount = todayDay.completedTopicCount(completedPaths, readPaths)
                        val allDone = doneCount >= todayDay.topicCount
                        if (todayDay.topicCount > 5) {
                            Text(
                                t("আরও কিছু টপিক..."),
                                fontSize = 11.sp,
                                color = amoledText(Color(0xFF94A3B8))
                            )
                        }

                        // Days auto-complete (read ≥90% of the day's questions or
                        // pass a Live exam with ≥95%) — no manual button anymore.
                    } else if (todayDay.isRevisionDay) {
                        Text(
                            t("আজ রিভিশন দিন — নতুন টপিক নেই, আগের পড়া ঝালিয়ে নিন।"),
                            fontSize = 12.sp,
                            color = amoledText(Color(0xFF64748B))
                        )
                    } else {
                        // All of today's plan topics are done — the day is complete.
                        Row(Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically) {
                            Icon(Icons.Default.CheckCircle, null, tint = amoledAccent(Color(0xFF10B981)), modifier = Modifier.size(16.dp))
                            Spacer(Modifier.width(6.dp))
                            Text(
                                t("আজকের প্ল্যান সম্পন্ন! 🎉"),
                                fontSize = 13.sp,
                                fontWeight = FontWeight.Bold,
                                color = amoledAccent(Color(0xFF10B981))
                            )
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun MiniPlanStat(value: String, label: String, color: Color, modifier: Modifier = Modifier) {
    Column(
        modifier = modifier
            .clip(RoundedCornerShape(12.dp))
            .background(amoledSurface(Color(0xFFF8FAFC)))
            .padding(vertical = 8.dp),
        horizontalAlignment = Alignment.CenterHorizontally
    ) {
        Text(value, fontSize = 15.sp, fontWeight = FontWeight.Bold, color = color)
        Text(label, fontSize = 10.sp, color = amoledText(Color(0xFF64748B)))
    }
}



/**
 * Week-at-a-glance card shown above the study calendar: total questions,
 * sprint sessions and topics read over the last 7 days (ending today — the
 * same window [QuestionViewModel.getWeeklyProgress] uses), plus a small
 * legend of activity types matching the day-detail sheet colors.
 */
@Composable
private fun WeekAtAGlanceCard(
    examHistory: List<isr.offlineproject.bcsguru.model.QuizResult>,
    studyActivities: List<isr.offlineproject.bcsguru.model.StudyActivity> = emptyList(),
    questionReadCountByDate: Map<String, Int> = emptyMap()
) {
    val weekData = remember(examHistory, studyActivities, questionReadCountByDate) {
        val sdf = SimpleDateFormat("yyyy-MM-dd", Locale.getDefault())
        val cal = Calendar.getInstance()
        val today = sdf.format(cal.time)
        cal.add(Calendar.DAY_OF_YEAR, -6)
        val weekStart = sdf.format(cal.time)
        fun inWeek(dateTime: String): Boolean {
            val day = dateTime.substringBefore(' ')
            return day >= weekStart && day <= today
        }
        // Questions = completed exam totals + abandoned practice sessions' answered
        // counts (SPRINT excluded — it has its own stat), so this card agrees with
        // the heatmap just below it.
        val questions = examHistory.filter { inWeek(it.date) }.sumOf { it.total } +
            studyActivities.filter { it.type == "PRACTICE" && inWeek(it.date) }.sumOf { it.count }
        val sprints = studyActivities.count { it.type == "SPRINT" && inWeek(it.date) }
        val topicsRead = studyActivities.count { it.type == "READING" && inWeek(it.date) }
        // Exact per-day questions read (dated log — no batching).
        val questionsRead = questionReadCountByDate.entries
            .filter { inWeek("${it.key} 00:00") }.sumOf { it.value }
        WeekStats(questions, sprints, topicsRead, questionsRead)
    }
    val (questions, sprints, topicsRead, questionsRead) = weekData

    Card(
        modifier = Modifier.fillMaxWidth(),
        shape = RoundedCornerShape(20.dp),
        colors = CardDefaults.cardColors(containerColor = amoledSurface(Color.White)),
        elevation = CardDefaults.cardElevation(2.dp)
    ) {
        Column(Modifier.padding(16.dp)) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                Icon(
                    Icons.Default.BarChart,
                    null,
                    tint = amoledAccent(Color(0xFF6366F1)),
                    modifier = Modifier.size(18.dp)
                )
                Spacer(Modifier.width(8.dp))
                Text(t("এই সপ্তাহে এক নজরে"), fontWeight = FontWeight.Bold, fontSize = 16.sp)
            }
            Spacer(Modifier.height(14.dp))
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                WeekStatBlock(
                    icon = Icons.Default.Quiz,
                    color = amoledAccent(Color(0xFF6366F1)),
                    value = "$questions",
                    label = t("প্রশ্ন"),
                    modifier = Modifier.weight(1f)
                )
                WeekStatBlock(
                    icon = Icons.Default.Bolt,
                    color = amoledAccent(Color(0xFFF59E0B)),
                    value = "$sprints",
                    label = t("স্প্রিন্ট"),
                    modifier = Modifier.weight(1f)
                )
                WeekStatBlock(
                    icon = Icons.Default.MenuBook,
                    color = amoledAccent(Color(0xFF10B981)),
                    value = "$topicsRead",
                    label = t("বিষয় পড়া"),
                    modifier = Modifier.weight(1f)
                )
                WeekStatBlock(
                    icon = Icons.Default.CheckCircle,
                    color = amoledAccent(Color(0xFF8B5CF6)),
                    value = "$questionsRead",
                    label = t("প্রশ্ন পড়া"),
                    modifier = Modifier.weight(1f)
                )
            }
            Spacer(Modifier.height(12.dp))
            // ── Daily bar chart with metric toggle: reading minutes / questions / sprints ──
            val isEnglish = LocalAppLanguage.current == "English"
            var chartMode by remember { mutableStateOf(0) } // 0=reading min, 1=questions, 2=sprints
            val dailyBars = remember(examHistory, studyActivities) {
                val sdf = SimpleDateFormat("yyyy-MM-dd", Locale.getDefault())
                val dayFmt = SimpleDateFormat("EEE", Locale.US)
                val cal = Calendar.getInstance()
                // (weekday, readingMin, questions, sprints)
                val days = mutableListOf<WeeklyBar>()
                repeat(7) {
                    val dateKey = sdf.format(cal.time)
                    val dayReads = studyActivities.filter { it.type == "READING" && it.date.startsWith(dateKey) }
                    // Real session minutes when recorded; legacy 0-duration records
                    // fall back to the fixed per-item estimate.
                    val readingMin = dayReads.sumOf { it.durationMinutes } +
                        dayReads.count { it.durationMinutes <= 0 } * QuestionViewModel.READING_MINUTES_PER_ITEM
                    // Questions = completed exam totals + abandoned practice counts
                    // (same semantics as the card's stat blocks / heatmap below).
                    val questions = examHistory.filter { it.date.startsWith(dateKey) }.sumOf { it.total } +
                        studyActivities.filter { it.type == "PRACTICE" && it.date.startsWith(dateKey) }.sumOf { it.count }
                    val sprints = studyActivities.count { it.type == "SPRINT" && it.date.startsWith(dateKey) }
                    days.add(WeeklyBar(dayFmt.format(cal.time), readingMin, questions, sprints))
                    cal.add(Calendar.DAY_OF_YEAR, -1)
                }
                days.reversed()
            }
            val weekdayLabels = mapOf(
                "Sat" to (if (isEnglish) "Sat" else "শনি"),
                "Sun" to (if (isEnglish) "Sun" else "রবি"),
                "Mon" to (if (isEnglish) "Mon" else "সোম"),
                "Tue" to (if (isEnglish) "Tue" else "মঙ্গল"),
                "Wed" to (if (isEnglish) "Wed" else "বুধ"),
                "Thu" to (if (isEnglish) "Thu" else "বৃহঃ"),
                "Fri" to (if (isEnglish) "Fri" else "শুক্র")
            )
            val chartValues: List<Int> = when (chartMode) {
                1 -> dailyBars.map { it.questions }
                2 -> dailyBars.map { it.sprints }
                else -> dailyBars.map { it.readingMin }
            }
            val maxValue = chartValues.maxOrNull()?.coerceAtLeast(1) ?: 1
            val chartTitle = when (chartMode) {
                1 -> t("এই সপ্তাহের প্রশ্ন")
                2 -> t("এই সপ্তাহের স্প্রিন্ট")
                else -> t("এই সপ্তাহের পড়া (মিনিট)")
            }
            val chartIcon: ImageVector = when (chartMode) {
                1 -> Icons.Default.Quiz
                2 -> Icons.Default.Bolt
                else -> Icons.Default.MenuBook
            }
            val chartColor = when (chartMode) {
                1 -> amoledAccent(Color(0xFF6366F1))
                2 -> amoledAccent(Color(0xFFF59E0B))
                else -> amoledAccent(Color(0xFF14B8A6))
            }
            val chartTotal = chartValues.sum()

            // Metric toggle pills
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(6.dp)
            ) {
                listOf(0 to t("পড়া"), 1 to t("প্রশ্ন"), 2 to t("স্প্রিন্ট")).forEach { (mode, label) ->
                    val selected = chartMode == mode
                    Surface(
                        shape = RoundedCornerShape(10.dp),
                        color = if (selected) amoledAccent(Color(0xFF6366F1)).copy(alpha = 0.14f) else amoledSurface(Color(0xFFF1F5F9)),
                        border = if (selected) androidx.compose.foundation.BorderStroke(1.dp, amoledAccent(Color(0xFF6366F1))) else null,
                        onClick = { chartMode = mode },
                        modifier = Modifier.weight(1f)
                    ) {
                        Text(
                            label,
                            fontSize = 12.sp,
                            fontWeight = if (selected) FontWeight.Bold else FontWeight.Medium,
                            color = if (selected) amoledAccent(Color(0xFF6366F1)) else amoledText(Color(0xFF64748B)),
                            textAlign = TextAlign.Center,
                            modifier = Modifier.padding(vertical = 7.dp)
                        )
                    }
                }
            }
            Spacer(Modifier.height(12.dp))

            Row(verticalAlignment = Alignment.CenterVertically) {
                Icon(chartIcon, null, tint = chartColor, modifier = Modifier.size(14.dp))
                Spacer(Modifier.width(6.dp))
                Text(
                    chartTitle,
                    fontSize = 12.sp,
                    fontWeight = FontWeight.SemiBold,
                    color = amoledText(Color(0xFF475569))
                )
                Spacer(Modifier.weight(1f))
                Text(
                    when (chartMode) {
                        1 -> "$chartTotal" + t("টি প্রশ্ন / সপ্তাহ")
                        2 -> "$chartTotal" + t("টি স্প্রিন্ট / সপ্তাহ")
                        else -> "$chartTotal" + t(" মিনিট / সপ্তাহ")
                    },
                    fontSize = 10.sp,
                    color = Color(0xFF94A3B8)
                )
            }
            Spacer(Modifier.height(10.dp))
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .height(96.dp),
                horizontalArrangement = Arrangement.spacedBy(6.dp),
                verticalAlignment = Alignment.Bottom
            ) {
                dailyBars.forEachIndexed { index, bar ->
                    val value = chartValues[index]
                    val weekday = bar.weekday
                    val isToday = index == dailyBars.lastIndex
                    val factor = if (maxValue > 0) value.toFloat() / maxValue else 0f
                    val barHeight = if (value > 0) (factor * 52f).coerceAtLeast(4f) else 3f
                    Column(
                        modifier = Modifier
                            .weight(1f)
                            .fillMaxHeight(),
                        horizontalAlignment = Alignment.CenterHorizontally,
                        verticalArrangement = Arrangement.Bottom
                    ) {
                        Text(
                            if (value > 0) "$value" else "·",
                            fontSize = 9.sp,
                            fontWeight = if (value > 0) FontWeight.SemiBold else FontWeight.Normal,
                            color = if (value > 0) amoledText(Color(0xFF64748B)) else Color(0xFFCBD5E1)
                        )
                        Spacer(Modifier.height(2.dp))
                        Box(
                            Modifier
                                .fillMaxWidth()
                                .height(barHeight.dp)
                                .background(
                                    if (isToday) chartColor
                                    else if (value > 0) chartColor.copy(alpha = 0.45f)
                                    else amoledSurface(Color(0xFFE2E8F0)),
                                    RoundedCornerShape(topStart = 4.dp, topEnd = 4.dp)
                                )
                        )
                        Spacer(Modifier.height(4.dp))
                        Text(
                            weekdayLabels[weekday] ?: weekday,
                            fontSize = 10.sp,
                            fontWeight = if (isToday) FontWeight.Bold else FontWeight.Normal,
                            color = if (isToday) amoledText(Color(0xFF0F172A)) else Color(0xFF94A3B8)
                        )
                    }
                }
            }
            Spacer(Modifier.height(12.dp))
            // Activity-type legend (colors match the calendar day-detail sheet)
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(14.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                WeekLegendDot(amoledAccent(Color(0xFF6366F1)), t("পড়া হয়েছে"))
                WeekLegendDot(amoledAccent(Color(0xFFF59E0B)), t("স্প্রিন্ট"))
                WeekLegendDot(amoledAccent(Color(0xFF10B981)), t("প্র্যাকটিস"))
            }
        }
    }
}

/** Aggregated last-7-day stats for the week-at-a-glance card. */
private data class WeekStats(
    val questions: Int,
    val sprints: Int,
    val topicsRead: Int,
    val questionsRead: Int
)

@Composable
private fun WeekStatBlock(
    icon: ImageVector,
    color: Color,
    value: String,
    label: String,
    modifier: Modifier = Modifier
) {
    Column(
        modifier = modifier
            .background(amoledSurface(Color(0xFFF8FAFC)), RoundedCornerShape(14.dp))
            .padding(vertical = 12.dp, horizontal = 8.dp),
        horizontalAlignment = Alignment.CenterHorizontally
    ) {
        Icon(icon, null, tint = color, modifier = Modifier.size(20.dp))
        Spacer(Modifier.height(6.dp))
        Text(value, fontSize = 18.sp, fontWeight = FontWeight.Bold, color = amoledText(Color(0xFF0F172A)))
        Text(label, fontSize = 10.sp, color = Color(0xFF64748B), maxLines = 1)
    }
}

@Composable
private fun WeekLegendDot(color: Color, label: String) {
    Row(verticalAlignment = Alignment.CenterVertically) {
        Box(Modifier.size(8.dp).background(color, CircleShape))
        Spacer(Modifier.width(5.dp))
        Text(label, fontSize = 11.sp, color = Color(0xFF64748B))
    }
}

@Composable
fun TrackerStatCard(label: String, value: String, icon: ImageVector, color: Color, modifier: Modifier = Modifier) {
    Card(
        modifier = modifier,
        shape = RoundedCornerShape(20.dp),
        colors = CardDefaults.cardColors(containerColor = amoledSurface(Color.White)),
        elevation = CardDefaults.cardElevation(2.dp)
    ) {
        Column(Modifier.padding(16.dp)) {
            Icon(icon, null, tint = color, modifier = Modifier.size(24.dp))
            Spacer(Modifier.height(12.dp))
            Text(label, fontSize = 12.sp, color = Color.Gray)
            Text(value, fontSize = 20.sp, fontWeight = FontWeight.Bold)
        }
    }
}

// ── Study Heatmap (Scrollable, up to 6 months) ──
// Colors each day based on questions practiced from exam history.
// Thresholds: green=50+, yellow=20-49, red=1-19, gray=0, very-light-gray=future
@Composable
private fun heatmapColors(): Map<String, Color> = mapOf(
    "future" to amoledSurface(Color(0xFFF8FAFC)),
    "none" to amoledSurface(Color(0xFFF1F5F9)),
    "low" to amoledSurface(Color(0xFFFECACA)),    // 1-19 (red)
    "medium" to amoledSurface(Color(0xFFFDE68A)), // 20-49 (yellow)
    "high" to amoledAccent(Color(0xFF6EE7B7))    // 50+ (green)
)

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun StudyHeatmap(
    examHistory: List<isr.offlineproject.bcsguru.model.QuizResult>,
    studyActivities: List<isr.offlineproject.bcsguru.model.StudyActivity> = emptyList(),
    questionReadCountByDate: Map<String, Int> = emptyMap(),
    initialDateKey: String? = null,
    onInitialDateConsumed: () -> Unit = {}
) {
    val context = LocalContext.current
    val isEnglish = LocalAppLanguage.current == "English"
    // Track which month we're viewing: 0 = current month, positive = older,
    // negative = newer (forward navigation up to December 2036).
    var monthOffset by remember { mutableIntStateOf(0) }
    val maxMonthsBack = 11 // up to a year of history
    val todayCalForRange = remember { Calendar.getInstance() }
    val maxMonthsForward = remember {
        // Months from now until December 2036 (inclusive)
        (2036 - todayCalForRange.get(Calendar.YEAR)) * 12 + (11 - todayCalForRange.get(Calendar.MONTH))
    }

    // ── User-created calendar events & reminders ──
    // Loaded lazily via LaunchedEffect (off-composition) to avoid file IO on the
    // main thread during composition; refreshEvents() re-triggers the load.
    val eventStore = remember { CalendarEventStore(context) }
    var events by remember { mutableStateOf(emptyList<CalendarEvent>()) }
    var eventsVersion by remember { mutableIntStateOf(0) }
    LaunchedEffect(eventsVersion) {
        events = eventStore.getEvents()
    }
    fun refreshEvents() {
        eventsVersion++
    }

    // Build daily counts from exam history + dated study activities
    // (abandoned practice/sprint sessions and syllabus/note reading) + the
    // exact per-day question-read log.
    val dailyCounts = remember(examHistory, studyActivities, questionReadCountByDate) {
        val sdf = SimpleDateFormat("yyyy-MM-dd HH:mm:ss", Locale.getDefault())
        val dateOnlyFmt = SimpleDateFormat("yyyy-MM-dd", Locale.getDefault())
        val counts = mutableMapOf<String, Int>()
        for (result in examHistory) {
            try {
                val date = sdf.parse(result.date) ?: continue
                val dateKey = dateOnlyFmt.format(date)
                counts[dateKey] = (counts[dateKey] ?: 0) + result.total
            } catch (_: Exception) { }
        }
        for (activity in studyActivities) {
            // QUESTION_READ is counted below from the dated log — skip it here
            // so the same questions aren't double-counted.
            if (activity.type == "QUESTION_READ") continue
            try {
                val date = sdf.parse(activity.date) ?: continue
                val dateKey = dateOnlyFmt.format(date)
                // A reading counts as 1 activity; practice/sprint uses answered count.
                counts[dateKey] = (counts[dateKey] ?: 0) + maxOf(activity.count, 1)
            } catch (_: Exception) { }
        }
        // Exact questions read per day (dated log — replaces the old batch-of-10).
        questionReadCountByDate.forEach { (dateKey, count) ->
            counts[dateKey] = (counts[dateKey] ?: 0) + count
        }
        counts
    }

    // Build per-subject breakdown per day: dateKey -> Map<subject, totalQuestions>
    val dailySubjectBreakdown = remember(examHistory) {
        val sdf = SimpleDateFormat("yyyy-MM-dd HH:mm:ss", Locale.getDefault())
        val dateOnlyFmt = SimpleDateFormat("yyyy-MM-dd", Locale.getDefault())
        val breakdown = mutableMapOf<String, MutableMap<String, Int>>()
        for (result in examHistory) {
            try {
                val date = sdf.parse(result.date) ?: continue
                val dateKey = dateOnlyFmt.format(date)
                val subjects = breakdown.getOrPut(dateKey) { mutableMapOf() }
                subjects[result.subject] = (subjects[result.subject] ?: 0) + result.total
            } catch (_: Exception) { }
        }
        breakdown
    }

    // ── Cell tap bottom sheet state ──
    var selectedDateKey by remember { mutableStateOf<String?>(null) }
    var showDayDetailSheet by remember { mutableStateOf(false) }
    var showAddEventDialog by remember { mutableStateOf(false) }
    var showMonthPicker by remember { mutableStateOf(false) }

    val dayFmt = remember { SimpleDateFormat("yyyy-MM-dd", Locale.getDefault()) }
    val todayCal = remember { Calendar.getInstance() }
    val todayStr = remember { dayFmt.format(todayCal.time) }

    // Deep-link from a calendar-event notification: jump to the requested date
    // and open its day-detail sheet.
    LaunchedEffect(initialDateKey) {
        val key = initialDateKey
        if (key != null && key.isNotBlank()) {
            try {
                val parsed = dayFmt.parse(key) ?: return@LaunchedEffect
                val target = Calendar.getInstance().apply { time = parsed }
                val now = Calendar.getInstance()
                val diff = (target.get(Calendar.YEAR) - now.get(Calendar.YEAR)) * 12 +
                    (target.get(Calendar.MONTH) - now.get(Calendar.MONTH))
                monthOffset = (-diff).coerceIn(-maxMonthsForward, maxMonthsBack)
                selectedDateKey = key
                showDayDetailSheet = true
            } catch (_: Exception) { }
            // Consume the deep-link so it doesn't re-fire on the next visit.
            onInitialDateConsumed()
        }
    }

    // Anchor of the visible month: first day of (current month - monthOffset)
    val monthAnchor = remember(monthOffset) {
        Calendar.getInstance().apply {
            add(Calendar.MONTH, -monthOffset)
            set(Calendar.DAY_OF_MONTH, 1)
            set(Calendar.HOUR_OF_DAY, 0)
            set(Calendar.MINUTE, 0)
            set(Calendar.SECOND, 0)
            set(Calendar.MILLISECOND, 0)
        }
    }
    val visibleMonth = monthAnchor.get(Calendar.MONTH)

    // Full month + year title for the header
    val monthTitleText = remember(monthOffset) {
        val months = if (isEnglish) listOf("January", "February", "March", "April", "May", "June", "July", "August", "September", "October", "November", "December")
        else listOf("জানুয়ারি", "ফেব্রুয়ারি", "মার্চ", "এপ্রিল", "মে", "জুন", "জুলাই", "আগস্ট", "সেপ্টেম্বর", "অক্টোবর", "নভেম্বর", "ডিসেম্বর")
        val m = months.getOrElse(monthAnchor.get(Calendar.MONTH)) { "" }
        val y = monthAnchor.get(Calendar.YEAR)
        "$m $y"
    }

    // Build a proper month grid: rows are weeks (Mon..Sun), each cell holds its
    // day number in the correct weekday column. Out-of-month cells stay blank.
    val gridWeeks = remember(monthOffset, dailyCounts, events) {
        val weeks = mutableListOf<List<DayCell>>()
        val first = monthAnchor.clone() as Calendar
        // Back up to the Monday of the week containing the 1st
        val start = first.clone() as Calendar
        while (start.get(Calendar.DAY_OF_WEEK) != Calendar.MONDAY) {
            start.add(Calendar.DAY_OF_YEAR, -1)
        }
        val c = start.clone() as Calendar
        // 6 weeks always fit any month (Feb starting Sunday needs 5)
        repeat(6) {
            val week = mutableListOf<DayCell>()
            repeat(7) {
                val dateKey = dayFmt.format(c.time)
                val inMonth = c.get(Calendar.MONTH) == visibleMonth
                val count = if (inMonth) (dailyCounts[dateKey] ?: 0) else 0
                val isToday = dateKey == todayStr
                val isFuture = dateKey > todayStr
                val dayNum = if (inMonth) c.get(Calendar.DAY_OF_MONTH) else 0
                val hasEvent = inMonth && events.any { it.dateKey == dateKey }
                val readCount = if (inMonth) (questionReadCountByDate[dateKey] ?: 0) else 0
                week.add(DayCell(if (inMonth) dateKey else "", count, isToday, isFuture, dayNum, hasEvent, readCount))
                c.add(Calendar.DAY_OF_YEAR, 1)
            }
            weeks.add(week)
        }
        weeks
    }

    // Hardcoded Bengali month abbreviations
    val bengaliMonths = if (isEnglish) listOf("Jan", "Feb", "Mar", "Apr", "May", "Jun", "Jul", "Aug", "Sep", "Oct", "Nov", "Dec") else listOf("জানু", "ফেব্রু", "মার্চ", "এপ্রিল", "মে", "জুন", "জুলাই", "আগস্ট", "সেপ্টে", "অক্টো", "নভে", "ডিসে")

    // Aggregate subject totals for the visible month only
    val monthSubjectTotals = remember(monthOffset, dailySubjectBreakdown) {
        val c = monthAnchor.clone() as Calendar
        val totals = mutableMapOf<String, Int>()
        val daysInMonth = monthAnchor.getActualMaximum(Calendar.DAY_OF_MONTH)
        repeat(daysInMonth) {
            val dateKey = dayFmt.format(c.time)
            dailySubjectBreakdown[dateKey]?.forEach { (subject, count) ->
                totals[subject] = (totals[subject] ?: 0) + count
            }
            c.add(Calendar.DAY_OF_YEAR, 1)
        }
        totals.toList().sortedByDescending { it.second }
    }
    val monthTotalQuestions = remember(monthSubjectTotals) {
        monthSubjectTotals.sumOf { it.second }
    }

    Card(
        modifier = Modifier.fillMaxWidth(),
        shape = RoundedCornerShape(20.dp),
        colors = CardDefaults.cardColors(containerColor = amoledSurface(Color.White)),
        elevation = CardDefaults.cardElevation(2.dp)
    ) {
        Column(Modifier.padding(16.dp)) {

            // Title bar with month navigation
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    // Modern calendar-book icon chip
                    Box(
                        modifier = Modifier
                            .size(34.dp)
                            .clip(RoundedCornerShape(10.dp))
                            .background(
                                Brush.linearGradient(listOf(Color(0xFF6366F1), Color(0xFF8B5CF6)))
                            ),
                        contentAlignment = Alignment.Center
                    ) {
                        Icon(
                            Icons.Default.CalendarMonth,
                            null,
                            tint = Color.White,
                            modifier = Modifier.size(19.dp)
                        )
                    }
                    Spacer(Modifier.width(10.dp))
                    Text(
                        t("অধ্যয়ন ক্যালেন্ডার"),
                        fontWeight = FontWeight.Bold,
                        fontSize = 16.sp
                    )
                }
                Row(verticalAlignment = Alignment.CenterVertically) {
                    IconButton(
                        onClick = { if (monthOffset < maxMonthsBack) monthOffset++ },
                        enabled = monthOffset < maxMonthsBack,
                        modifier = Modifier.size(32.dp)
                    ) {
                        Icon(Icons.AutoMirrored.Filled.ArrowBack, t("পূর্ববর্তী"), modifier = Modifier.size(20.dp))
                    }
                    Text(
                        monthTitleText,
                        fontSize = 13.sp,
                        fontWeight = FontWeight.SemiBold,
                        color = Color(0xFF64748B),
                        modifier = Modifier
                            .clip(RoundedCornerShape(8.dp))
                            .clickable { showMonthPicker = true }
                            .padding(horizontal = 8.dp, vertical = 4.dp)
                    )
                    IconButton(
                        onClick = { if (monthOffset > -maxMonthsForward) monthOffset-- },
                        enabled = monthOffset > -maxMonthsForward,
                        modifier = Modifier.size(32.dp)
                    ) {
                        Icon(Icons.AutoMirrored.Filled.ArrowForward, t("পরবর্তী"), modifier = Modifier.size(20.dp))
                    }
                }
            }
            // ── Month summary strip: questions, reads, sprints, reading minutes ──
            val monthStats = remember(monthOffset, dailyCounts, questionReadCountByDate, studyActivities) {
                val fmt = SimpleDateFormat("yyyy-MM-dd", Locale.getDefault())
                val c0 = monthAnchor.clone() as Calendar
                val keys = (0 until monthAnchor.getActualMaximum(Calendar.DAY_OF_MONTH)).map {
                    val k = fmt.format(c0.time)
                    c0.add(Calendar.DAY_OF_YEAR, 1)
                    k
                }.toSet()
                val solved = keys.sumOf { (dailyCounts[it] ?: 0) - (questionReadCountByDate[it] ?: 0) }
                val reads = keys.sumOf { questionReadCountByDate[it] ?: 0 }
                val sprints = studyActivities.count { it.type == "SPRINT" && it.date.substringBefore(' ') in keys }
                val readingMin = studyActivities
                    .filter { it.type == "READING" && it.date.substringBefore(' ') in keys }
                    .sumOf { it.durationMinutes + if (it.durationMinutes <= 0) QuestionViewModel.READING_MINUTES_PER_ITEM else 0 }
                MonthStats(solved, reads, sprints, readingMin)
            }
            Spacer(Modifier.height(12.dp))
            Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                MiniPlanStat(StudyPlanEngine.bn(monthStats.questions), t("প্রশ্ন"), amoledAccent(Color(0xFF6366F1)), Modifier.weight(1f))
                MiniPlanStat("📖 " + StudyPlanEngine.bn(monthStats.reads), t("পড়া"), amoledAccent(Color(0xFF8B5CF6)), Modifier.weight(1f))
                MiniPlanStat(StudyPlanEngine.bn(monthStats.sprints), t("স্প্রিন্ট"), amoledAccent(Color(0xFFF59E0B)), Modifier.weight(1f))
                MiniPlanStat(StudyPlanEngine.bn(monthStats.readingMin), t("মিনিট"), amoledAccent(Color(0xFF10B981)), Modifier.weight(1f))
            }
            Spacer(Modifier.height(12.dp))

            // ── Upcoming events & reminders strip ──
            val upcomingEvents = remember(events, todayStr) {
                eventStore.getUpcoming(todayStr, limit = 4)
            }
            if (upcomingEvents.isNotEmpty()) {
                Spacer(Modifier.height(10.dp))
                Text(
                    t("আসন্ন"),
                    fontSize = 11.sp,
                    fontWeight = FontWeight.SemiBold,
                    color = Color(0xFF64748B),
                    modifier = Modifier.padding(start = 2.dp)
                )
                Spacer(Modifier.height(6.dp))
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .horizontalScroll(rememberScrollState()),
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    upcomingEvents.forEach { ev ->
                        val evCal = remember(ev.id) {
                            try {
                                val parsed = SimpleDateFormat("yyyy-MM-dd", Locale.getDefault()).parse(ev.dateKey)
                                val c = Calendar.getInstance().apply { time = parsed }
                                c
                            } catch (_: Exception) { Calendar.getInstance() }
                        }
                        val evLabel = "${evCal.get(Calendar.DAY_OF_MONTH)} ${bengaliMonths.getOrElse(evCal.get(Calendar.MONTH)) { "" }} • ${ev.time}"
                        Surface(
                            shape = RoundedCornerShape(10.dp),
                            color = amoledSurface(Color(0xFFEEF2FF)),
                            border = androidx.compose.foundation.BorderStroke(1.dp, amoledSurface(Color(0xFFC7D2FE))),
                            onClick = {
                                selectedDateKey = ev.dateKey
                                val now = Calendar.getInstance()
                                val diff = (evCal.get(Calendar.YEAR) - now.get(Calendar.YEAR)) * 12 +
                                    (evCal.get(Calendar.MONTH) - now.get(Calendar.MONTH))
                                monthOffset = (-diff).coerceIn(-maxMonthsForward, maxMonthsBack)
                                showDayDetailSheet = true
                            }
                        ) {
                            Row(Modifier.padding(horizontal = 10.dp, vertical = 8.dp), verticalAlignment = Alignment.CenterVertically) {
                                Box(Modifier.size(6.dp).background(amoledAccent(Color(0xFF6366F1)), CircleShape))
                                Spacer(Modifier.width(6.dp))
                                Column {
                                    Text(ev.title, fontSize = 12.sp, fontWeight = FontWeight.Medium, color = amoledText(Color(0xFF312E81)), maxLines = 1, overflow = TextOverflow.Ellipsis)
                                    Text(evLabel, fontSize = 10.sp, color = Color(0xFF6366F1))
                                }
                            }
                        }
                    }
                }
            }

            // ── Window subject breakdown card ──
            AnimatedVisibility(
                visible = monthSubjectTotals.isNotEmpty(),
                enter = expandVertically(expandFrom = Alignment.Top) + fadeIn(),
                exit = shrinkVertically(shrinkTowards = Alignment.Top) + fadeOut()
            ) {
                Column(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(top = 4.dp, bottom = 12.dp)
                            .background(amoledSurface(Color(0xFFF8FAFC)), RoundedCornerShape(10.dp))
                            .border(1.dp, amoledSurface(Color(0xFFE2E8F0)), RoundedCornerShape(10.dp))
                            .padding(12.dp)
                ) {
                    Row(Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically) {
                        Icon(
                            Icons.Default.BarChart,
                            null,
                            tint = amoledAccent(Color(0xFF6366F1)),
                            modifier = Modifier.size(16.dp)
                        )
                        Spacer(Modifier.width(6.dp))
                        Text(
                            t("এই মাসে বিষয়ভিত্তিক অনুশীলন"),
                            fontSize = 12.sp,
                            fontWeight = FontWeight.SemiBold,
                            color = amoledText(Color(0xFF1E293B))
                        )
                        Spacer(Modifier.weight(1f))
                        Text(
                            if (isEnglish) "Total $monthTotalQuestions" else "মোট ${monthTotalQuestions}টি",
                            fontSize = 11.sp,
                            color = Color(0xFF64748B),
                            fontWeight = FontWeight.Medium
                        )
                    }
                    Spacer(Modifier.height(8.dp))

                    // Assign a color per subject index
                    val subjectColors = listOf(
                        amoledAccent(Color(0xFF6366F1)), // indigo
                        amoledAccent(Color(0xFF10B981)), // emerald
                        amoledAccent(Color(0xFFF59E0B)), // amber
                        amoledAccent(Color(0xFFEF4444)), // red
                        amoledAccent(Color(0xFF8B5CF6)), // violet
                        amoledAccent(Color(0xFFEC4899)), // pink
                        amoledAccent(Color(0xFF14B8A6)), // teal
                        amoledAccent(Color(0xFFF97316)), // orange
                        amoledAccent(Color(0xFF06B6D4)), // cyan
                        amoledAccent(Color(0xFF84CC16)), // lime
                    )
                    val topSubjects = monthSubjectTotals.take(8)
                    topSubjects.forEachIndexed { idx, (subject, count) ->
                        val pct = if (monthTotalQuestions > 0) count * 100f / monthTotalQuestions else 0f
                        val barColor = subjectColors.getOrElse(idx) { Color(0xFF94A3B8) }
                        Row(
                            Modifier.fillMaxWidth().padding(vertical = 3.dp),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Row(
                                modifier = Modifier.width(86.dp),
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Text(
                                    subject,
                                    fontSize = 11.sp,
                                    color = Color(0xFF475569),
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis,
                                    modifier = Modifier.weight(1f)
                                )
                                BanglaTag(subject)
                            }
                            Box(
                                modifier = Modifier
                                    .weight(1f)
                                    .height(10.dp)
                                    .background(amoledSurface(Color(0xFFF1F5F9)), RoundedCornerShape(5.dp))
                                    .then(
                                        Modifier.clip(RoundedCornerShape(5.dp))
                                    )
                            ) {
                                Box(
                                    modifier = Modifier
                                        .fillMaxHeight()
                                        .fillMaxWidth(pct / 100f)
                                        .background(barColor, RoundedCornerShape(5.dp))
                                )
                            }
                            Spacer(Modifier.width(8.dp))
                            Text(
                                "$count" + t(" টি"),
                                fontSize = 11.sp,
                                fontWeight = FontWeight.Medium,
                                color = Color(0xFF64748B),
                                modifier = Modifier.width(36.dp),
                                textAlign = TextAlign.End
                            )
                        }
                    }

                    if (monthSubjectTotals.size > 8) {
                        Spacer(Modifier.height(4.dp))
                        Text(
                            if (isEnglish) "+ ${monthSubjectTotals.size - 8} more subjects" else "+ আরও ${monthSubjectTotals.size - 8}টি বিষয়",
                            fontSize = 10.sp,
                            color = Color(0xFF94A3B8),
                            modifier = Modifier.padding(start = 2.dp)
                        )
                    }
                }
            }

            Spacer(Modifier.height(4.dp))

            // Day-of-week header + proper week grid
            val dayNames = listOf(t("সোম"), t("মঙ্গল"), t("বুধ"), t("বৃহঃ"), t("শুক্র"), t("শনি"), t("রবি"))
            Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
                // Header row (day names)
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(4.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    dayNames.forEach { day ->
                        Text(
                            day,
                            fontSize = 10.sp,
                            color = Color(0xFF94A3B8),
                            fontWeight = FontWeight.SemiBold,
                            textAlign = TextAlign.Center,
                            modifier = Modifier.weight(1f)
                        )
                    }
                }

                // Each week is a row; day numbers land in the correct weekday column
                gridWeeks.forEach { week ->
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(4.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        week.forEach { cell ->
                            val bgColor = when {
                                cell.dayNumber == 0 -> Color.Transparent // out-of-month padding cell
                                cell.isFuture -> heatmapColors()["future"] ?: amoledSurface(Color(0xFFF1F5F9))
                                cell.count >= 50 -> heatmapColors()["high"] ?: amoledAccent(Color(0xFF22C55E))
                                cell.count >= 20 -> heatmapColors()["medium"] ?: amoledAccent(Color(0xFFEAB308))
                                cell.count >= 1 -> heatmapColors()["low"] ?: amoledAccent(Color(0xFFEF4444))
                                else -> heatmapColors()["none"] ?: amoledSurface(Color(0xFFE2E8F0))
                            }
                            val isSelected = cell.dateKey.isNotEmpty() && cell.dateKey == selectedDateKey

                            Box(
                                modifier = Modifier
                                    .weight(1f)
                                    .aspectRatio(1f)
                                    .background(bgColor, RoundedCornerShape(6.dp))
                                    .then(
                                        if (cell.isToday) Modifier.border(1.5.dp, amoledAccent(Color(0xFF6366F1)), RoundedCornerShape(6.dp))
                                        else Modifier
                                    )
                                    .then(
                                        if (isSelected) Modifier.border(2.dp, amoledAccent(Color(0xFF6366F1)), RoundedCornerShape(6.dp))
                                        else Modifier
                                    )
                                    .then(
                                        if (cell.dateKey.isNotEmpty()) {
                                            Modifier.clickable {
                                                selectedDateKey = cell.dateKey
                                                showDayDetailSheet = true
                                            }
                                        } else Modifier
                                    ),
                                contentAlignment = Alignment.Center
                            ) {
                                if (cell.dayNumber > 0) {
                                    Text(
                                        cell.dayNumber.toString(),
                                        fontSize = 12.sp,
                                        fontWeight = if (cell.count > 0) FontWeight.Bold else FontWeight.Normal,
                                        color = if (cell.isFuture) Color(0xFF94A3B8)
                                                else if (cell.count >= 20) Color(0xFF1E293B)
                                                else Color(0xFF64748B),
                                        textAlign = TextAlign.Center
                                    )
                                }
                                if (cell.hasEvent) {
                                    Box(
                                        Modifier
                                            .align(Alignment.TopEnd)
                                            .padding(top = 3.dp, end = 3.dp)
                                            .size(5.dp)
                                            .background(amoledAccent(Color(0xFF6366F1)), CircleShape)
                                    )
                                }
                                // Questions-read badge: reading intensity visible
                                // without tapping the day.
                                if (cell.readCount > 0) {
                                    Text(
                                        "📖 " + StudyPlanEngine.bn(cell.readCount),
                                        fontSize = 7.sp,
                                        fontWeight = FontWeight.Black,
                                        color = Color(0xFF6D28D9),
                                        textAlign = TextAlign.Center,
                                        maxLines = 1,
                                        modifier = Modifier
                                            .align(Alignment.BottomCenter)
                                            .padding(bottom = 2.dp, start = 1.dp, end = 1.dp)
                                    )
                                }
                            }
                        }
                    }
                }
            }

            // Legend
            Spacer(Modifier.height(12.dp))
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.End,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text(t("কম"), fontSize = 10.sp, color = Color(0xFF94A3B8), modifier = Modifier.padding(end = 4.dp))
                listOf("none" to amoledSurface(Color(0xFFF1F5F9)), "low" to amoledSurface(Color(0xFFFECACA)), "medium" to amoledSurface(Color(0xFFFDE68A)), "high" to amoledAccent(Color(0xFF6EE7B7))).forEach { (_, c) ->
                    Box(Modifier.size(10.dp).background(c, RoundedCornerShape(2.dp)))
                    Spacer(Modifier.width(3.dp))
                }
                Text(t("বেশি"), fontSize = 10.sp, color = Color(0xFF94A3B8), modifier = Modifier.padding(start = 4.dp))

                Spacer(Modifier.width(16.dp))
                Box(Modifier.size(10.dp).border(1.5.dp, amoledAccent(Color(0xFF6366F1)), RoundedCornerShape(2.dp)).background(Color.Transparent))
                Spacer(Modifier.width(3.dp))
                Text(t("আজ"), fontSize = 10.sp, color = Color(0xFF94A3B8))

                Spacer(Modifier.width(16.dp))
                Box(Modifier.size(6.dp).background(amoledAccent(Color(0xFF6366F1)), CircleShape))
                Spacer(Modifier.width(3.dp))
                Text(t("ঘটনা/রিমাইন্ডার"), fontSize = 10.sp, color = Color(0xFF94A3B8))
            }
        }
    }

    // ── Day detail bottom sheet ──
    if (showDayDetailSheet && selectedDateKey != null) {
        val sdf = remember { SimpleDateFormat("yyyy-MM-dd HH:mm:ss", Locale.getDefault()) }
        val dateOnlyFmt = remember { SimpleDateFormat("yyyy-MM-dd", Locale.getDefault()) }

        val dayEntries = remember(selectedDateKey, examHistory) {
            examHistory.filter { result ->
                try {
                    val parsed = sdf.parse(result.date)
                    parsed != null && dateOnlyFmt.format(parsed) == selectedDateKey
                } catch (_: Exception) { false }
            }
        }

        val totalQuestions = dayEntries.sumOf { it.total }
        val totalCorrect = dayEntries.sumOf { it.score.toInt() }
        val questionsReadThatDay = questionReadCountByDate[selectedDateKey] ?: 0
        val (dayDateStr, dayWeekdayStr) = remember(selectedDateKey) {
            try {
                val parsed = dateOnlyFmt.parse(selectedDateKey!!)
                if (parsed != null) {
                    val cal = Calendar.getInstance().apply { time = parsed }
                    val dateStr =
                        "${cal.get(Calendar.DAY_OF_MONTH)} ${bengaliMonths.getOrElse(cal.get(Calendar.MONTH)) { "" }} ${cal.get(Calendar.YEAR)}"
                    val names = if (isEnglish)
                        listOf("Sunday", "Monday", "Tuesday", "Wednesday", "Thursday", "Friday", "Saturday")
                    else
                        listOf("রবিবার", "সোমবার", "মঙ্গলবার", "বুধবার", "বৃহস্পতিবার", "শুক্রবার", "শনিবার")
                    dateStr to names.getOrElse(cal.get(Calendar.DAY_OF_WEEK) - 1) { "" }
                } else "" to ""
            } catch (_: Exception) { "" to "" }
        }
        val isTodayDate = selectedDateKey == dateOnlyFmt.format(Date())
        val summaryLine = if (isEnglish)
            "${StudyPlanEngine.bn(dayEntries.size)} exams  •  ${StudyPlanEngine.bn(totalQuestions)} questions  •  ${StudyPlanEngine.bn(totalCorrect)}/${StudyPlanEngine.bn(totalQuestions)} correct" +
                if (questionsReadThatDay > 0) "  •  ${StudyPlanEngine.bn(questionsReadThatDay)} questions read" else ""
        else
            "${StudyPlanEngine.bn(dayEntries.size)}টি পরীক্ষা  •  মোট ${StudyPlanEngine.bn(totalQuestions)}টি প্রশ্ন  •  ${StudyPlanEngine.bn(totalCorrect)}/${StudyPlanEngine.bn(totalQuestions)} সঠিক" +
                if (questionsReadThatDay > 0) "  •  ${StudyPlanEngine.bn(questionsReadThatDay)}টি প্রশ্ন পড়া" else ""

        ModalBottomSheet(
            onDismissRequest = {
                showDayDetailSheet = false
                selectedDateKey = null
            },
            shape = RoundedCornerShape(topStart = 24.dp, topEnd = 24.dp),
            containerColor = amoledSurface(Color.White)
        ) {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 20.dp)
                    .padding(bottom = 32.dp)
                    .verticalScroll(rememberScrollState())
            ) {
                // ── Gradient hero header ──
                Box(
                    modifier = Modifier
                        .fillMaxWidth()
                        .clip(RoundedCornerShape(22.dp))
                        .background(
                            Brush.linearGradient(listOf(Color(0xFF6366F1), Color(0xFF8B5CF6)))
                        )
                ) {
                    // Decorative soft circles for depth
                    Box(
                        Modifier
                            .align(Alignment.TopEnd)
                            .padding(top = 12.dp, end = 64.dp)
                            .size(52.dp)
                            .background(Color.White.copy(alpha = 0.08f), CircleShape)
                    )
                    Box(
                        Modifier
                            .align(Alignment.BottomEnd)
                            .padding(bottom = 6.dp, end = 14.dp)
                            .size(38.dp)
                            .background(Color.White.copy(alpha = 0.06f), CircleShape)
                    )
                    Row(
                        Modifier.fillMaxWidth().padding(horizontal = 20.dp, vertical = 18.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Column(Modifier.weight(1f)) {
                            Row(verticalAlignment = Alignment.CenterVertically) {
                                if (isTodayDate) {
                                    Surface(
                                        shape = RoundedCornerShape(8.dp),
                                        color = Color.White.copy(alpha = 0.22f)
                                    ) {
                                        Text(
                                            t("আজ"),
                                            modifier = Modifier.padding(horizontal = 8.dp, vertical = 2.dp),
                                            fontSize = 10.sp,
                                            fontWeight = FontWeight.Bold,
                                            color = Color.White
                                        )
                                    }
                                    Spacer(Modifier.width(8.dp))
                                }
                                Text(
                                    dayWeekdayStr,
                                    fontSize = 13.sp,
                                    fontWeight = FontWeight.Medium,
                                    color = Color.White.copy(alpha = 0.85f)
                                )
                            }
                            Spacer(Modifier.height(4.dp))
                            Text(
                                dayDateStr,
                                fontSize = 24.sp,
                                fontWeight = FontWeight.Black,
                                color = Color.White
                            )
                            Spacer(Modifier.height(2.dp))
                            Text(
                                summaryLine,
                                fontSize = 12.sp,
                                color = Color.White.copy(alpha = 0.85f)
                            )
                        }
                        IconButton(
                            onClick = { showDayDetailSheet = false; selectedDateKey = null },
                            modifier = Modifier
                                .size(34.dp)
                                .background(Color.White.copy(alpha = 0.16f), CircleShape)
                        ) {
                            Icon(Icons.Default.Close, t("বন্ধ"), tint = Color.White, modifier = Modifier.size(18.dp))
                        }
                    }
                }

                Spacer(Modifier.height(14.dp))

                // ── Day summary pills ──
                val accuracyPct = if (totalQuestions > 0) (totalCorrect * 100 / totalQuestions) else 0
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    DayStatPill(t("পরীক্ষা"), StudyPlanEngine.bn(dayEntries.size), Color(0xFF6366F1))
                    DayStatPill(t("প্রশ্ন"), StudyPlanEngine.bn(totalQuestions), Color(0xFF8B5CF6))
                    DayStatPill(
                        t("সঠিক"),
                        "${StudyPlanEngine.bn(accuracyPct)}%",
                        if (accuracyPct >= 70) Color(0xFF10B981)
                        else if (accuracyPct >= 40) Color(0xFFF59E0B)
                        else Color(0xFFEF4444)
                    )
                    DayStatPill(t("পড়া"), StudyPlanEngine.bn(questionsReadThatDay), Color(0xFF14B8A6))
                }

                Spacer(Modifier.height(16.dp))

                if (dayEntries.isNotEmpty()) {
                    val subTotals = remember(dayEntries) {
                        dayEntries.groupBy { it.subject }
                            .mapValues { (_, entries) -> entries.sumOf { it.total } }
                            .toList().sortedByDescending { it.second }
                    }
                    Card(
                        shape = RoundedCornerShape(12.dp),
                        colors = CardDefaults.cardColors(containerColor = amoledSurface(Color(0xFFF8FAFC))),
                        elevation = CardDefaults.cardElevation(0.dp)
                    ) {
                        Column(Modifier.padding(12.dp)) {
                            Text(t("বিষয়ভিত্তিক বিভাজন"), fontSize = 12.sp, fontWeight = FontWeight.SemiBold, color = Color(0xFF475569))
                            Spacer(Modifier.height(6.dp))
                            subTotals.forEach { (subject, count) ->
                                val pct = if (totalQuestions > 0) count * 100f / totalQuestions else 0f
                                Row(Modifier.fillMaxWidth().padding(vertical = 2.dp), verticalAlignment = Alignment.CenterVertically) {
                                    Row(Modifier.weight(1f), verticalAlignment = Alignment.CenterVertically) {
                                        Text(subject, fontSize = 11.sp, color = amoledText(Color(0xFF334155)))
                                        BanglaTag(subject)
                                    }
                                    Spacer(Modifier.width(8.dp))
                                    Box(
                                        Modifier
                                            .width(54.dp)
                                            .height(7.dp)
                                            .clip(RoundedCornerShape(4.dp))
                                            .background(amoledSurface(Color(0xFFE2E8F0)))
                                    ) {
                                        Box(
                                            Modifier
                                                .fillMaxHeight()
                                                .fillMaxWidth((pct / 100f).coerceIn(0.02f, 1f))
                                                .background(
                                                    Brush.horizontalGradient(
                                                        listOf(Color(0xFF6366F1), Color(0xFF8B5CF6))
                                                    )
                                                )
                                        )
                                    }
                                    Spacer(Modifier.width(6.dp))
                                    Text(if (isEnglish) "$count" else "${count}টি", fontSize = 11.sp, color = Color(0xFF64748B), fontWeight = FontWeight.Medium)
                                }
                            }
                        }
                    }
                    Spacer(Modifier.height(16.dp))
                }

                // ── Events & reminders for this day ──
                val dayEvents = remember(selectedDateKey, events) {
                    selectedDateKey?.let { eventStore.getEventsForDate(it) } ?: emptyList()
                }
                Spacer(Modifier.height(20.dp))
                Row(Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically) {
                    Text(
                        t("ঘটনা ও রিমাইন্ডার"),
                        fontSize = 14.sp,
                        fontWeight = FontWeight.SemiBold,
                        color = amoledText(Color(0xFF0F172A)),
                        modifier = Modifier.weight(1f)
                    )
                    FilledTonalButton(
                        onClick = { showAddEventDialog = true },
                        contentPadding = PaddingValues(horizontal = 12.dp, vertical = 6.dp)
                    ) {
                        Icon(Icons.Default.Add, null, modifier = Modifier.size(16.dp))
                        Spacer(Modifier.width(4.dp))
                        Text(t("যোগ করুন"), fontSize = 12.sp)
                    }
                }
                Spacer(Modifier.height(8.dp))

                if (dayEvents.isEmpty()) {
                    Text(
                        t("এই দিনে কোনো ইভেন্ট নেই"),
                        fontSize = 12.sp,
                        color = Color(0xFF94A3B8)
                    )
                } else {
                    dayEvents.forEach { event ->
                        Card(
                            modifier = Modifier.fillMaxWidth().padding(vertical = 3.dp),
                            shape = RoundedCornerShape(12.dp),
                            colors = CardDefaults.cardColors(containerColor = amoledSurface(Color(0xFFF8FAFC))),
                            elevation = CardDefaults.cardElevation(0.dp)
                        ) {
                            Row(Modifier.padding(horizontal = 12.dp, vertical = 10.dp), verticalAlignment = Alignment.CenterVertically) {
                                Box(
                                    Modifier
                                        .size(8.dp)
                                        .background(
                                            if (event.type == "REMINDER") amoledAccent(Color(0xFF6366F1)) else amoledAccent(Color(0xFF94A3B8)),
                                            CircleShape
                                        )
                                )
                                Spacer(Modifier.width(10.dp))
                                Column(Modifier.weight(1f)) {
                                    Text(event.title, fontSize = 13.sp, fontWeight = FontWeight.Medium, color = amoledText(Color(0xFF0F172A)))
                                    Text(
                                        "${event.time} • " + if (event.type == "REMINDER") t("রিমাইন্ডার") else t("ইভেন্ট"),
                                        fontSize = 11.sp,
                                        color = Color(0xFF64748B)
                                    )
                                }
                                IconButton(
                                    onClick = {
                                        eventStore.deleteEvent(event.id)
                                        AlarmHelper.cancelCalendarEvent(context, event.id)
                                        refreshEvents()
                                    },
                                    modifier = Modifier.size(28.dp)
                                ) {
                                    Icon(Icons.Default.Delete, t("মুছুন"), tint = amoledAccent(Color(0xFFEF4444)), modifier = Modifier.size(16.dp))
                                }
                            }
                        }
                    }
                }

                Spacer(Modifier.height(20.dp))
                Text(t("পরীক্ষার বিবরণ"), fontSize = 14.sp, fontWeight = FontWeight.SemiBold, color = amoledText(Color(0xFF0F172A)))
                Spacer(Modifier.height(8.dp))

                dayEntries.forEach { entry ->
                    val accuracy = if (entry.total > 0) (entry.score.toInt() * 100 / entry.total) else 0
                    val modeLabel = when (entry.mode) {
                        "PRACTICE" -> t("প্র্যাকটিস"); "EXAM" -> t("পরীক্ষা"); "MODEL_TEST" -> t("মডেল টেস্ট"); "LIVE" -> t("লাইভ")
                        else -> entry.mode
                    }
                    val modeColor = when (entry.mode) {
                        "PRACTICE" -> amoledAccent(Color(0xFF10B981)); "EXAM" -> amoledAccent(Color(0xFF6366F1)); "MODEL_TEST" -> amoledAccent(Color(0xFFF59E0B)); "LIVE" -> amoledAccent(Color(0xFFEF4444))
                        else -> Color(0xFF94A3B8)
                    }
                    val timeStr = if (entry.timeTakenMillis > 0) {
                        val mins = entry.timeTakenMillis / 60000; val secs = (entry.timeTakenMillis % 60000) / 1000
                        if (mins > 0) (if (isEnglish) "${mins}m ${secs}s" else "${mins}মি ${secs}সে") else (if (isEnglish) "${secs}s" else "${secs}সে")
                    } else null

                    Card(
                        modifier = Modifier.fillMaxWidth().padding(vertical = 4.dp),
                        shape = RoundedCornerShape(12.dp),
                        colors = CardDefaults.cardColors(containerColor = amoledSurface(Color(0xFFFAFAFA))),
                        elevation = CardDefaults.cardElevation(1.dp)
                    ) {
                        Column(Modifier.padding(14.dp)) {
                            Row(Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically) {
                                Row(Modifier.weight(1f), verticalAlignment = Alignment.CenterVertically) {
                                    Text(entry.subject, fontSize = 14.sp, fontWeight = FontWeight.Medium, color = amoledText(Color(0xFF0F172A)))
                                    BanglaTag(entry.subject)
                                }
                                Surface(shape = RoundedCornerShape(6.dp), color = modeColor.copy(alpha = 0.15f)) {
                                    Text(modeLabel, fontSize = 10.sp, fontWeight = FontWeight.SemiBold, color = modeColor, modifier = Modifier.padding(horizontal = 8.dp, vertical = 3.dp))
                                }
                            }
                            Spacer(Modifier.height(8.dp))
                            Row(Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically) {
                                Box(Modifier.size(48.dp), contentAlignment = Alignment.Center) {
                                    CircularProgressIndicator(
                                        progress = { accuracy / 100f },
                                        modifier = Modifier.fillMaxSize(),
                                        color = if (accuracy >= 70) amoledAccent(Color(0xFF10B981)) else if (accuracy >= 40) amoledAccent(Color(0xFFF59E0B)) else amoledAccent(Color(0xFFEF4444)),
                                        strokeWidth = 4.dp, trackColor = amoledSurface(Color(0xFFF1F5F9))
                                    )
                                    Text("$accuracy%", fontSize = 12.sp, fontWeight = FontWeight.Bold, color = amoledText(Color(0xFF0F172A)))
                                }
                                Spacer(Modifier.width(16.dp))
                                Column {
                                    Text(if (isEnglish) "${entry.score.toInt()}/${entry.total} correct" else "${entry.score.toInt()}/${entry.total} সঠিক", fontSize = 13.sp, color = amoledText(Color(0xFF334155)))
                                    if (timeStr != null) Text(if (isEnglish) "Time: $timeStr" else "সময়: $timeStr", fontSize = 12.sp, color = Color(0xFF94A3B8), modifier = Modifier.padding(top = 2.dp))
                                    val wrong = entry.total - entry.score.toInt()
                                    if (wrong > 0) Text(if (isEnglish) "$wrong wrong" else "${wrong}টি ভুল", fontSize = 12.sp, color = amoledAccent(Color(0xFFEF4444)), modifier = Modifier.padding(top = 2.dp))
                                }
                            }
                        }
                    }
                }

                // ── Reading & abandoned-session activities for this day ──
                val dayActivities = remember(selectedDateKey, studyActivities) {
                    studyActivities.filter { a ->
                        try {
                            val parsed = sdf.parse(a.date)
                            parsed != null && dateOnlyFmt.format(parsed) == selectedDateKey
                        } catch (_: Exception) { false }
                    }
                }
                if (dayActivities.isNotEmpty()) {
                    Spacer(Modifier.height(16.dp))
                    Text(
                        t("পড়া ও সেশন কার্যকলাপ"),
                        fontSize = 13.sp,
                        fontWeight = FontWeight.SemiBold,
                        color = amoledText(Color(0xFF0F172A))
                    )
                    Spacer(Modifier.height(8.dp))
                    dayActivities.forEach { a ->
                        val (dotColor, prefix) = when (a.type) {
                            "READING" -> amoledAccent(Color(0xFF6366F1)) to t("পড়া হয়েছে")
                            "SPRINT" -> amoledAccent(Color(0xFFF59E0B)) to t("স্প্রিন্ট")
                            "QUESTION_READ" -> amoledAccent(Color(0xFF8B5CF6)) to t("প্রশ্ন পড়া")
                            else -> amoledAccent(Color(0xFF10B981)) to t("প্র্যাকটিস")
                        }
                        val detail = when (a.type) {
                            "READING" -> a.label + if (a.durationMinutes > 0)
                                " • ${a.durationMinutes}" + t(" মিনিট") else ""
                            "QUESTION_READ" -> StudyPlanEngine.bn(a.count) + t("টি প্রশ্ন")
                            else -> if (a.count > 0) "${a.label} • ${a.count}" + t("টি প্রশ্ন") else a.label
                        }
                        Card(
                            modifier = Modifier.fillMaxWidth().padding(vertical = 3.dp),
                            shape = RoundedCornerShape(12.dp),
                            colors = CardDefaults.cardColors(containerColor = amoledSurface(Color(0xFFF8FAFC))),
                            elevation = CardDefaults.cardElevation(0.dp)
                        ) {
                            Row(Modifier.padding(horizontal = 12.dp, vertical = 10.dp), verticalAlignment = Alignment.CenterVertically) {
                                Box(Modifier.size(8.dp).background(dotColor, CircleShape))
                                Spacer(Modifier.width(10.dp))
                                Column(Modifier.weight(1f)) {
                                    Text("$prefix: $detail", fontSize = 13.sp, fontWeight = FontWeight.Medium, color = amoledText(Color(0xFF0F172A)))
                                    Text(
                                        a.date.substringAfter(' ', ""),
                                        fontSize = 11.sp,
                                        color = Color(0xFF64748B)
                                    )
                                }
                            }
                        }
                    }
                }

                if (dayEntries.isEmpty() && dayActivities.isEmpty()) {
                    Box(Modifier.fillMaxWidth().padding(vertical = 32.dp), contentAlignment = Alignment.Center) {
                        Column(horizontalAlignment = Alignment.CenterHorizontally) {
                            Box(
                                modifier = Modifier
                                    .size(64.dp)
                                    .clip(CircleShape)
                                    .background(amoledAccent(Color(0xFF6366F1)).copy(alpha = 0.08f)),
                                contentAlignment = Alignment.Center
                            ) {
                                Icon(
                                    Icons.Default.CalendarMonth,
                                    null,
                                    tint = amoledText(Color(0xFF94A3B8)),
                                    modifier = Modifier.size(34.dp)
                                )
                            }
                            Spacer(Modifier.height(10.dp))
                            Text("এই দিনের জন্য কোনো রেকর্ড নেই", fontSize = 14.sp, color = Color(0xFF94A3B8))
                        }
                    }
                }
            }
        }
    }

    // ── Add reminder/event dialog ──
    if (showAddEventDialog && selectedDateKey != null) {
        AddCalendarEventDialog(
            dateKey = selectedDateKey!!,
            onDismiss = { showAddEventDialog = false },
            onSave = { event ->
                eventStore.saveEvent(event)
                if (event.reminderEnabled) AlarmHelper.scheduleCalendarEvent(context, event)
                refreshEvents()
            }
        )
    }

    // ── Month picker — jump to any month (2024 .. Dec 2036) ──
    if (showMonthPicker) {
        MonthPickerDialog(
            currentYear = monthAnchor.get(Calendar.YEAR),
            currentMonth = monthAnchor.get(Calendar.MONTH),
            maxYear = 2036,
            onPick = { year, month ->
                val now = Calendar.getInstance()
                val diff = (year - now.get(Calendar.YEAR)) * 12 + (month - now.get(Calendar.MONTH))
                monthOffset = (-diff).coerceIn(-maxMonthsForward, maxMonthsBack)
                showMonthPicker = false
            },
            onDismiss = { showMonthPicker = false }
        )
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
private fun AddCalendarEventDialog(
    dateKey: String,
    onDismiss: () -> Unit,
    onSave: (CalendarEvent) -> Unit
) {
    var title by remember { mutableStateOf("") }
    var isReminder by remember { mutableStateOf(true) }
    val timeState = rememberTimePickerState(initialHour = 20, initialMinute = 0, is24Hour = true)

    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text(t("নতুন রিমাইন্ডার / ইভেন্ট")) },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
                OutlinedTextField(
                    value = title,
                    onValueChange = { title = it },
                    label = { Text(t("শিরোনাম")) },
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth()
                )
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    FilterChip(
                        selected = isReminder,
                        onClick = { isReminder = true },
                        label = { Text(t("রিমাইন্ডার")) }
                    )
                    FilterChip(
                        selected = !isReminder,
                        onClick = { isReminder = false },
                        label = { Text(t("ইভেন্ট")) }
                    )
                }
                Text(t("সময়"), fontSize = 12.sp, color = Color(0xFF64748B))
                TimePicker(state = timeState)
            }
        },
        confirmButton = {
            TextButton(
                enabled = title.isNotBlank(),
                onClick = {
                    onSave(
                        CalendarEvent(
                            dateKey = dateKey,
                            time = "%02d:%02d".format(timeState.hour, timeState.minute),
                            title = title.trim(),
                            type = if (isReminder) "REMINDER" else "EVENT",
                            reminderEnabled = isReminder
                        )
                    )
                    onDismiss()
                }
            ) { Text(t("সংরক্ষণ")) }
        },
        dismissButton = { TextButton(onClick = onDismiss) { Text(t("বাতিল")) } }
    )
}

@Composable
private fun MonthPickerDialog(
    currentYear: Int,
    currentMonth: Int,
    maxYear: Int,
    onPick: (year: Int, month: Int) -> Unit,
    onDismiss: () -> Unit
) {
    var pickYear by remember(currentYear) { mutableIntStateOf(currentYear) }
    val months = if (LocalAppLanguage.current == "English")
        listOf("Jan", "Feb", "Mar", "Apr", "May", "Jun", "Jul", "Aug", "Sep", "Oct", "Nov", "Dec")
    else
        listOf("জানু", "ফেব্রু", "মার্চ", "এপ্রিল", "মে", "জুন", "জুলাই", "আগস্ট", "সেপ্টে", "অক্টো", "নভে", "ডিসে")

    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text(t("মাস নির্বাচন করুন")) },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                // Year stepper
                Row(verticalAlignment = Alignment.CenterVertically) {
                    IconButton(
                        onClick = { if (pickYear > 2024) pickYear-- },
                        enabled = pickYear > 2024
                    ) {
                        Icon(Icons.Default.KeyboardArrowLeft, null)
                    }
                    Text(
                        "$pickYear",
                        fontWeight = FontWeight.Bold,
                        textAlign = TextAlign.Center,
                        modifier = Modifier.weight(1f)
                    )
                    IconButton(
                        onClick = { if (pickYear < maxYear) pickYear++ },
                        enabled = pickYear < maxYear
                    ) {
                        Icon(Icons.Default.KeyboardArrowRight, null)
                    }
                }
                // 12-month grid (4 rows x 3)
                (0..3).forEach { row ->
                    Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        (0..2).forEach { col ->
                            val month = row * 3 + col
                            if (month < 12) {
                                val isCurrent = pickYear == currentYear && month == currentMonth
                                OutlinedButton(
                                    onClick = { onPick(pickYear, month) },
                                    modifier = Modifier.weight(1f),
                                    border = if (isCurrent) androidx.compose.foundation.BorderStroke(1.5.dp, amoledAccent(Color(0xFF6366F1))) else null,
                                    colors = ButtonDefaults.outlinedButtonColors(
                                        containerColor = if (isCurrent) amoledAccent(Color(0xFF6366F1)).copy(alpha = 0.15f) else Color.Transparent
                                    ),
                                    contentPadding = PaddingValues(vertical = 4.dp)
                                ) {
                                    Text(months[month], fontSize = 12.sp)
                                }
                            } else {
                                Spacer(Modifier.weight(1f))
                            }
                        }
                    }
                }
            }
        },
        confirmButton = {},
        dismissButton = { TextButton(onClick = onDismiss) { Text(t("বাতিল")) } }
    )
}

/** Aggregated stats for the visible calendar month. */
private data class MonthStats(
    val questions: Int,
    val reads: Int,
    val sprints: Int,
    val readingMin: Int
)

private data class WeeklyBar(
    val weekday: String,
    val readingMin: Int,
    val questions: Int,
    val sprints: Int
)

/**
 * Compact stat pill for the day-detail sheet: value on top, tinted label below.
 */
@Composable
private fun RowScope.DayStatPill(label: String, value: String, accent: Color) {
    Column(
        modifier = Modifier
            .weight(1f)
            .clip(RoundedCornerShape(14.dp))
            .background(accent.copy(alpha = 0.09f))
            .padding(vertical = 10.dp),
        horizontalAlignment = Alignment.CenterHorizontally
    ) {
        Text(value, fontSize = 16.sp, fontWeight = FontWeight.Black, color = amoledText(Color(0xFF0F172A)))
        Text(label, fontSize = 10.sp, fontWeight = FontWeight.Medium, color = accent)
    }
}

private data class DayCell(
    val dateKey: String,
    val count: Int,
    val isToday: Boolean,
    val isFuture: Boolean,
    val dayNumber: Int = 0, // 1-31 for real days, 0 for padding
    val hasEvent: Boolean = false,
    val readCount: Int = 0  // questions read this day (badge on the cell)
)
