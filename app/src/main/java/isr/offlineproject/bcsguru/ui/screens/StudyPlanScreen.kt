package isr.offlineproject.bcsguru.ui.screens

import androidx.compose.animation.Crossfade
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.tween
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.automirrored.filled.EventNote
import androidx.compose.material.icons.automirrored.filled.MenuBook
import androidx.compose.material.icons.automirrored.filled.OpenInNew
import androidx.compose.material.icons.automirrored.filled.TrendingUp
import androidx.compose.material.icons.filled.CheckCircle
import androidx.compose.material.icons.filled.ExpandLess
import androidx.compose.material.icons.filled.ExpandMore
import androidx.compose.material.icons.filled.Flag
import androidx.compose.material.icons.filled.FlashOn
import androidx.compose.material.icons.filled.Lightbulb
import androidx.compose.material.icons.filled.PlayCircle
import androidx.compose.material.icons.filled.Quiz
import androidx.compose.material.icons.filled.Refresh
import androidx.compose.material.icons.filled.Shuffle
import androidx.compose.material.icons.filled.Speed
import androidx.compose.material.icons.filled.Whatshot
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextDecoration
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.platform.LocalHapticFeedback
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import isr.offlineproject.bcsguru.utils.LocalHapticsEnabled
import isr.offlineproject.bcsguru.utils.performActionTick
import isr.offlineproject.bcsguru.utils.performLightTick
import isr.offlineproject.bcsguru.model.PreparationAnalysis
import isr.offlineproject.bcsguru.model.QuestionTargetProgress
import isr.offlineproject.bcsguru.model.StudyPhase
import isr.offlineproject.bcsguru.model.UnreadAnalysis
import isr.offlineproject.bcsguru.model.StudyPlan
import isr.offlineproject.bcsguru.model.StudyPlanDay
import isr.offlineproject.bcsguru.service.StudyPlanEngine
import isr.offlineproject.bcsguru.ui.theme.LocalAppLanguage
import isr.offlineproject.bcsguru.ui.theme.amoledAccent
import isr.offlineproject.bcsguru.ui.theme.amoledDivider
import isr.offlineproject.bcsguru.ui.theme.amoledSurface
import isr.offlineproject.bcsguru.ui.theme.amoledText
import isr.offlineproject.bcsguru.ui.theme.t
import isr.offlineproject.bcsguru.viewmodel.MainScreen
import isr.offlineproject.bcsguru.viewmodel.QuestionViewModel
import java.text.SimpleDateFormat
import java.util.Locale

private val BN_MONTHS = listOf(
    "জানুয়ারি", "ফেব্রুয়ারি", "মার্চ", "এপ্রিল", "মে", "জুন",
    "জুলাই", "আগস্ট", "সেপ্টেম্বর", "অক্টোবর", "নভেম্বর", "ডিসেম্বর"
)

internal fun bnDate(date: String): String {
    val parts = date.split("-")
    if (parts.size != 3) return date
    val day = parts[2].toIntOrNull() ?: return date
    val month = parts[1].toIntOrNull() ?: return date
    if (month !in 1..12) return date
    return "${StudyPlanEngine.bn(day)} ${BN_MONTHS[month - 1]}"
}

private fun enDate(date: String): String = try {
    val sdf = SimpleDateFormat("yyyy-MM-dd", Locale.US)
    SimpleDateFormat("d MMM", Locale.ENGLISH).format(sdf.parse(date)!!)
} catch (e: Exception) {
    date
}

internal fun phaseColor(phase: StudyPhase): Color = when (phase) {
    StudyPhase.FOUNDATION -> Color(0xFF6366F1)
    StudyPhase.CORE -> Color(0xFF10B981)
    StudyPhase.REVISION -> Color(0xFFF59E0B)
    StudyPhase.MOCK -> Color(0xFFA855F7)
}

internal fun phaseIcon(phase: StudyPhase): ImageVector = when (phase) {
    StudyPhase.FOUNDATION -> Icons.AutoMirrored.Filled.MenuBook
    StudyPhase.CORE -> Icons.Default.PlayCircle
    StudyPhase.REVISION -> Icons.Default.Refresh
    StudyPhase.MOCK -> Icons.Default.Quiz
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun StudyPlanScreen(viewModel: QuestionViewModel) {
    val uiState by viewModel.uiState.collectAsState()
    val plan = uiState.studyPlan
    val analysis = uiState.preparationAnalysis
    val settings = uiState.userSettings
    val isEnglish = LocalAppLanguage.current == "English"
    val haptic = LocalHapticFeedback.current
    val hapticsEnabled = LocalHapticsEnabled.current

    // Rebuild the plan on entry so it always reflects the latest progress
    // (completed topics vanish from future days, targets re-derive).
    LaunchedEffect(Unit) {
        if (settings.selectedPlanDays != null) viewModel.buildStudyPlan()
    }

    val todayStr = remember { SimpleDateFormat("yyyy-MM-dd", Locale.US).format(java.util.Date()) }

    // ── ব্যাংক কভারেজ ──
    // % of the selected bank's exam sets the user has actually covered (read /
    // completed) out of the bank's total. Done-only on purpose: the plan engine
    // schedules EVERY remaining exam set, so "scheduled" would read ~100% from
    // day one and the ring would never move. Completion grows as sets are read.
    val planBank = settings.studyPlanBank ?: "BCS"
    val bankTotal by produceState(initialValue = 0, key1 = planBank) {
        value = kotlinx.coroutines.withContext(kotlinx.coroutines.Dispatchers.IO) {
            viewModel.bankTreeSize(planBank)
        }
    }
    val bankCovered = remember(plan, uiState.completedSyllabusPaths, uiState.readTopicPaths) {
        // All three bank roots for a "সব" (all banks) plan.
        val roots = when (planBank) {
            "BCS" -> listOf("বিসিএস প্রিলিমিনারি")
            "প্রাইমারি" -> listOf("প্রাইমারি")
            "সব" -> listOf("বিসিএস প্রিলিমিনারি", "প্রাইমারি", "এনটিআরসিএ")
            else -> listOf("এনটিআরসিএ")
        }
        (uiState.completedSyllabusPaths + uiState.readTopicPaths)
            .mapNotNull { p ->
                val parts = p.split(" > ")
                if (parts.size >= 2 && parts[0] in roots) parts[1] else null
            }.toSet().size
    }

    // The current plan day — drives the "today's topics" first-glance card.
    val todayDay = plan?.days?.firstOrNull { it.isToday }
    // Per-topic "X/Y প্রশ্ন পড়া" progress for the today card — read counts are
    // TODAY-scoped (dated read log, same source as the day's solved counter), so
    // the topic rows and the overall counter always agree. Computed off the main
    // thread so the ID-only DB lookups never jank the screen; recomputed when
    // the plan day changes or today's read log updates.
    val todayReadProgress by produceState(
        initialValue = emptyMap<List<String>, Pair<Int, Int>>(),
        key1 = todayDay,
        key2 = uiState.readQuestionCountByDate
    ) {
        value = kotlinx.coroutines.withContext(kotlinx.coroutines.Dispatchers.IO) {
            // Both streams — today's reading topics AND its bank exam sets.
            todayDay?.allPaths?.associateWith { viewModel.getTopicReadProgress(it) } ?: emptyMap()
        }
    }
    // Confirm dialogs for activating a plan and changing its length.
    var pendingStartPlan by remember { mutableStateOf(false) }
    var pendingPlanChange by remember { mutableStateOf<Int?>(null) }
    var pendingResetPlan by remember { mutableStateOf(false) }

    CompositionLocalProvider(LocalHapticsEnabled provides settings.hapticFeedback) {
    Scaffold(
        containerColor = amoledSurface(Color(0xFFF1F5F9)),
        topBar = {
            TopAppBar(
                title = { Text(t("স্মার্ট স্টাডি প্ল্যান"), fontWeight = FontWeight.Bold) },
                navigationIcon = {
                    IconButton(onClick = {
                        haptic.performLightTick(hapticsEnabled)
                        viewModel.navigateTo(MainScreen.HOME)
                    }) {
                        Icon(Icons.AutoMirrored.Filled.ArrowBack, "Back")
                    }
                },
                colors = TopAppBarDefaults.topAppBarColors(
                    containerColor = amoledSurface(Color.White)
                )
            )
        }
    ) { paddingValues ->
        LazyColumn(
            modifier = Modifier
                .padding(paddingValues)
                .fillMaxSize(),
            contentPadding = PaddingValues(16.dp),
            verticalArrangement = Arrangement.spacedBy(14.dp)
        ) {
            // ── Today's topics at first glance ──
            // The most actionable card on the planner: everything the user has to
            // read TODAY sits at the very top, so no scrolling is needed to know
            // where to start. Each topic row jumps straight into its questions.
            if (todayDay != null) {
                item {
                    TodayTopicsCard(
                        day = todayDay,
                        isEnglish = isEnglish,
                        completedPaths = uiState.completedSyllabusPaths,
                        readPaths = uiState.readTopicPaths,
                        questionProgress = uiState.todayQuestionProgress,
                        readProgress = todayReadProgress,
                        onOpenQuestions = { viewModel.setLearningTopic(it) },
                        onReadAllShuffled = {
                            viewModel.loadBatchTopicsReading(
                                paths = todayDay.topicPaths,
                                shuffle = true,
                                shuffleOptions = true
                            )
                        }
                    )
                }
            }

            // ── Today's question bank ──
            // Solve today's scheduled bank exam sets straight from the planner —
            // no need to jump away to practice. Days without a scheduled set
            // (they come roughly every ~3 days in a long plan) skip this card.
            if (todayDay != null && todayDay.hasExamSets() && !todayDay.isRevisionDay) {
                item {
                    val todayBankProgress by produceState(
                        initialValue = emptyMap<List<String>, Pair<Int, Int>>(),
                        key1 = todayDay,
                        key2 = uiState.readQuestionCountByDate
                    ) {
                        value = kotlinx.coroutines.withContext(kotlinx.coroutines.Dispatchers.IO) {
                            todayDay.examSetPaths.orEmpty().associateWith { viewModel.getTopicReadProgress(it) }
                        }
                    }
                    TodayQuestionBankCard(
                        paths = todayDay.examSetPaths.orEmpty(),
                        progress = todayBankProgress,
                        bank = settings.studyPlanBank ?: "BCS",
                        onSolveTopic = { path ->
                            // Solve that exact exam set — the category resolves
                            // from the path's bank root, so সব plans hit the
                            // right bank (BCS/প্রাইমারি/এনটিআরসিএ) too. When the
                            // root doesn't resolve, fall back to the path-based
                            // exam (never pass a raw bank key as a category).
                            val category = if (path.size >= 2) viewModel.bankCategoryForPath(path) else null
                            if (category != null) {
                                viewModel.startExam(
                                    mode = "Practice",
                                    category = category,
                                    examName = path.last(),
                                    count = 10
                                )
                            } else {
                                viewModel.startExam(mode = "Practice", path = path, count = 10)
                            }
                        },
                        onLiveTest = { viewModel.startExam("Live") },
                        onOpenBank = { viewModel.openPlanQuestionBank() }
                    )
                }
            }

            // First-ever build (or cold-start cache miss): show an animated
            // loading card so the wait feels alive instead of a blank screen.
            if (plan == null && settings.selectedPlanDays != null) {
                item { PlanBuildLoadingCard() }
            } else {
                item {
                    PlanHeroCard(
                        plan = plan,
                        analysis = analysis,
                        bankCovered = bankCovered,
                        bankTotal = bankTotal,
                        onStart = { pendingStartPlan = true }
                    )
                }
            }

            // Slim "refreshing" bar while the cached/stale plan is rebuilt in
            // the background — the existing plan stays fully interactive.
            if (plan != null && uiState.isPlanBuilding) {
                item {
                    Row(
                        modifier = Modifier.fillMaxWidth().padding(horizontal = 4.dp, vertical = 2.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        CircularProgressIndicator(
                            modifier = Modifier.size(14.dp),
                            strokeWidth = 2.dp,
                            color = amoledAccent(Color(0xFF6366F1))
                        )
                        Spacer(Modifier.width(8.dp))
                        Text(
                            t("প্ল্যান আপডেট হচ্ছে…"),
                            fontSize = 12.sp,
                            color = amoledText(Color(0xFF64748B))
                        )
                    }
                }
            }

            item {
                PlanDurationCard(
                    selectedDays = settings.selectedPlanDays,
                    onSelect = { days ->
                        if (settings.selectedPlanDays != null && days != settings.selectedPlanDays) {
                            pendingPlanChange = days
                        } else {
                            viewModel.updateStudyPlan(days)
                        }
                    }
                )
            }

            // ── Question bank selector ──
            // The plan is always built around a real question bank (বিসিএস /
            // প্রাইমারি / এনটিআরসিএ); a null saved bank defaults to BCS.
            item {
                PlanBankCard(
                    selectedBank = settings.studyPlanBank ?: "BCS",
                    onSelect = { viewModel.setPlanBank(it) }
                )
            }

            if (plan != null && analysis != null) {
                item { PaceCard(analysis = analysis) }
                item {
                    PlanStreakCard(
                        analysis = analysis,
                        questionStreak = uiState.questionStreak,
                        questionBestStreak = uiState.questionBestStreak
                    )
                }
                item { AnalyzerCard(analysis = analysis) }
                item { UnreadAnalyzerCard(analysis = uiState.unreadAnalysis) }
                item { AdviceCard(advice = analysis.advice) }
                item {
                    NextFocusCard(
                        topics = analysis.nextFocusTopics,
                        onOpenTopic = { viewModel.setLearningTopic(it) }
                    )
                }
                item { PlannerGuideCard() }

                // ── Reset plan (resets plan stats, keeps original stats) ──
                item {
                    PlanResetCard(
                        onReset = { pendingResetPlan = true }
                    )
                }

                item {
                    Row(
                        modifier = Modifier.fillMaxWidth().padding(top = 6.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Icon(Icons.AutoMirrored.Filled.EventNote, null, tint = amoledAccent(Color(0xFF6366F1)), modifier = Modifier.size(20.dp))
                        Spacer(Modifier.width(8.dp))
                        Text(
                            t("দিনভিত্তিক পরিকল্পনা"),
                            fontWeight = FontWeight.Bold,
                            fontSize = 18.sp,
                            color = amoledText(Color(0xFF1E293B))
                        )
                    }
                }

                items(plan.days, key = { it.dayNumber }) { day ->
                    DayRow(
                        day = day,
                        isEnglish = isEnglish,
                        today = todayStr,
                        completedPaths = uiState.completedSyllabusPaths,
                        readPaths = uiState.readTopicPaths,
                        questionProgress = uiState.todayQuestionProgress,
                        onOpenQuestions = { viewModel.setLearningTopic(it) }
                    )
                }
            }
        }
    }
    }

    // ── Activate-plan confirmation ──
    if (pendingStartPlan) {
        AlertDialog(
            onDismissRequest = { pendingStartPlan = false },
            title = { Text(t("প্ল্যান শুরু করবেন?")) },
            text = {
                Text(t("৩০ দিনের প্ল্যান তৈরি হবে — এটি আপনার অগ্রগতি অনুযায়ী রিয়েল-টাইমে অ্যাডাপ্টিভ থাকবে।"))
            },
            confirmButton = {
                Button(
                    onClick = {
                        haptic.performActionTick(hapticsEnabled)
                        pendingStartPlan = false
                        viewModel.updateStudyPlan(30)
                    },
                    colors = ButtonDefaults.buttonColors(containerColor = amoledAccent(Color(0xFF6366F1)))
                ) {
                    Text(t("হ্যাঁ, শুরু করুন"), color = Color.White)
                }
            },
            dismissButton = {
                TextButton(onClick = {
                    haptic.performLightTick(hapticsEnabled)
                    pendingStartPlan = false
                }) { Text(t("বাতিল")) }
            }
        )
    }

    // ── Change-plan confirmation ──
    val changeDays = pendingPlanChange
    if (changeDays != null) {
        AlertDialog(
            onDismissRequest = { pendingPlanChange = null },
            title = { Text(t("প্ল্যান পরিবর্তন করুন?")) },
            text = {
                Text(t("মেয়াদ পরিবর্তন করলে পুরো সময়সূচি নতুন করে তৈরি হবে — আপনার অগ্রগতি ও শুরুর তারিখ রাখা হবে।"))
            },
            confirmButton = {
                Button(
                    onClick = {
                        haptic.performActionTick(hapticsEnabled)
                        pendingPlanChange = null
                        viewModel.updateStudyPlan(changeDays)
                    },
                    colors = ButtonDefaults.buttonColors(containerColor = amoledAccent(Color(0xFF6366F1)))
                ) {
                    Text(t("হ্যাঁ, পরিবর্তন করুন"), color = Color.White)
                }
            },
            dismissButton = {
                TextButton(onClick = {
                    haptic.performLightTick(hapticsEnabled)
                    pendingPlanChange = null
                }) { Text(t("বাতিল")) }
            }
        )
    }

    // ── Reset-plan confirmation ──
    if (pendingResetPlan) {
        AlertDialog(
            onDismissRequest = { pendingResetPlan = false },
            title = { Text(t("প্ল্যান রিসেট করবেন?")) },
            text = {
                Text(t("প্ল্যানের পরিসংখ্যান (স্ট্রিক, সম্পন্ন দিন, প্রশ্ন-টার্গেট) মুছে যাবে — আপনার মূল পরিসংখ্যান (এক্সপি, পরীক্ষার ইতিহাস, প্রোফাইল) থাকবে।"))
            },
            confirmButton = {
                Button(
                    onClick = {
                        haptic.performActionTick(hapticsEnabled)
                        pendingResetPlan = false
                        viewModel.resetPlan()
                    },
                    colors = ButtonDefaults.buttonColors(containerColor = amoledAccent(Color(0xFFEF4444)))
                ) {
                    Text(t("হ্যাঁ, রিসেট করুন"), color = Color.White)
                }
            },
            dismissButton = {
                TextButton(onClick = {
                    haptic.performLightTick(hapticsEnabled)
                    pendingResetPlan = false
                }) { Text(t("বাতিল")) }
            }
        )
    }
}

// ═══════════════════ LOADING ═══════════════════

private val PLAN_BUILD_TIPS = listOf(
    "টিপস: প্রতিদিন অন্তত ১০০টি প্রশ্ন সমাধান করুন",
    "টিপস: প্রতি ২৫ মিনিট পড়ার পর ৫ মিনিট বিরতি নিন",
    "টিপস: দুর্বল বিভাগে বেশি সময় দিলে দ্রুত উন্নতি হবে",
    "টিপস: রিভিশনের দিন আগের টপিকগুলো ঝালিয়ে নিন"
)

/**
 * Animated "building your plan" card shown while the first plan (or a cold-start
 * cache miss) is computed: a pulsing logo, an indeterminate progress bar,
 * rotating study tips and skeleton day-rows keep the wait alive.
 */
@Composable
private fun PlanBuildLoadingCard() {
    val pulse = rememberInfiniteTransition(label = "planBuildPulse")
    val scale by pulse.animateFloat(
        initialValue = 0.9f,
        targetValue = 1.1f,
        animationSpec = infiniteRepeatable(tween(650), RepeatMode.Reverse),
        label = "planBuildScale"
    )
    val skeletonAlpha by pulse.animateFloat(
        initialValue = 0.35f,
        targetValue = 0.75f,
        animationSpec = infiniteRepeatable(tween(850), RepeatMode.Reverse),
        label = "planBuildSkeleton"
    )
    var tipIndex by remember { mutableIntStateOf(0) }
    LaunchedEffect(Unit) {
        while (true) {
            kotlinx.coroutines.delay(2800)
            tipIndex = (tipIndex + 1) % PLAN_BUILD_TIPS.size
        }
    }

    Card(
        modifier = Modifier.fillMaxWidth(),
        shape = RoundedCornerShape(26.dp),
        colors = CardDefaults.cardColors(containerColor = amoledSurface(Color.White)),
        elevation = CardDefaults.cardElevation(3.dp)
    ) {
        Column(
            Modifier.fillMaxWidth().padding(24.dp),
            horizontalAlignment = Alignment.CenterHorizontally
        ) {
            // Pulsing logo
            Box(
                modifier = Modifier
                    .size(72.dp)
                    .graphicsLayer {
                        scaleX = scale
                        scaleY = scale
                    }
                    .clip(CircleShape)
                    .background(amoledAccent(Color(0xFF6366F1))),
                contentAlignment = Alignment.Center
            ) {
                Icon(Icons.Default.Flag, null, tint = Color.White, modifier = Modifier.size(34.dp))
            }
            Spacer(Modifier.height(16.dp))
            Text(
                t("আপনার স্মার্ট প্ল্যান তৈরি হচ্ছে…"),
                fontWeight = FontWeight.Bold,
                fontSize = 17.sp,
                color = amoledText(Color(0xFF1E293B))
            )
            Spacer(Modifier.height(6.dp))
            Text(
                t("আপনার অগ্রগতি বিশ্লেষণ করে দিনভিত্তিক পরিকল্পনা সাজানো হচ্ছে"),
                fontSize = 13.sp,
                color = amoledText(Color(0xFF64748B)),
                textAlign = androidx.compose.ui.text.style.TextAlign.Center
            )
            Spacer(Modifier.height(18.dp))
            LinearProgressIndicator(
                modifier = Modifier.fillMaxWidth().height(6.dp).clip(RoundedCornerShape(3.dp)),
                color = amoledAccent(Color(0xFF6366F1)),
                trackColor = amoledSurface(Color(0xFFE2E8F0))
            )
            Spacer(Modifier.height(16.dp))
            // Rotating study tip
            Crossfade(targetState = tipIndex, label = "planBuildTip") { idx ->
                Text(
                    t(PLAN_BUILD_TIPS[idx]),
                    fontSize = 12.sp,
                    color = amoledAccent(Color(0xFF6366F1)),
                    textAlign = androidx.compose.ui.text.style.TextAlign.Center,
                    modifier = Modifier.fillMaxWidth()
                )
            }
            Spacer(Modifier.height(18.dp))
            // Skeleton day rows
            Column(Modifier.fillMaxWidth(), verticalArrangement = Arrangement.spacedBy(10.dp)) {
                repeat(3) { i ->
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(56.dp)
                            .clip(RoundedCornerShape(14.dp))
                            .background(amoledSurface(Color(0xFFF1F5F9)).copy(alpha = skeletonAlpha)),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Box(
                            Modifier
                                .padding(start = 14.dp)
                                .size(36.dp)
                                .clip(CircleShape)
                                .background(amoledSurface(Color(0xFFE2E8F0)))
                        )
                        Spacer(Modifier.width(12.dp))
                        Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                            Box(
                                Modifier
                                    .width(if (i == 1) 140.dp else 110.dp)
                                    .height(12.dp)
                                    .clip(RoundedCornerShape(6.dp))
                                    .background(amoledSurface(Color(0xFFE2E8F0)))
                            )
                            Box(
                                Modifier
                                    .width(if (i == 0) 90.dp else 130.dp)
                                    .height(10.dp)
                                    .clip(RoundedCornerShape(5.dp))
                                    .background(amoledSurface(Color(0xFFE2E8F0)))
                            )
                        }
                    }
                }
            }
        }
    }
}

// ═══════════════════ TODAY'S TOPICS ═══════════════════

/**
 * "আজকের পড়ার টপিক" — the very first card on the planner: everything the user
 * needs to do TODAY (topics still to read, question-target progress, phase),
 * each row tappable straight into that topic's questions. A bold gradient hero
 * so it is unmistakable the moment the planner opens.
 */
@Composable
private fun TodayTopicsCard(
    day: StudyPlanDay,
    isEnglish: Boolean,
    completedPaths: Set<String>,
    readPaths: Set<String>,
    questionProgress: QuestionTargetProgress? = null,
    readProgress: Map<List<String>, Pair<Int, Int>> = emptyMap(),
    onOpenQuestions: (List<String>) -> Unit = {},
    onReadAllShuffled: () -> Unit = {}
) {
    val haptic = LocalHapticFeedback.current
    val hapticsEnabled = LocalHapticsEnabled.current
    val doneCount = day.completedTopicCount(completedPaths, readPaths)
    val remaining = (day.topicCount - doneCount).coerceAtLeast(0)
    // Only celebrate when the day actually HAD topics and every one is now read
    // — a sparse plan can leave today empty without the user reading anything.
    val allFinished = !day.isRevisionDay && day.topicCount > 0 && remaining == 0
    val white = Color.White
    // Theme-aware: AMOLED renders the gradient + accents monochrome (like every
    // other accent in the app); light & regular-dark themes keep the hues.
    val gradient = Brush.linearGradient(
        listOf(amoledAccent(Color(0xFF4F46E5)), amoledAccent(Color(0xFF7C3AED)))
    )
    val successGreen = amoledAccent(Color(0xFF4ADE80))
    val successSoft = amoledAccent(Color(0xFFBBF7D0))

    Card(
        modifier = Modifier.fillMaxWidth(),
        shape = RoundedCornerShape(24.dp),
        elevation = CardDefaults.cardElevation(4.dp)
    ) {
        Box(Modifier.background(gradient)) {
            Column(Modifier.padding(20.dp), verticalArrangement = Arrangement.spacedBy(12.dp)) {
                // ── Header: title + "আজ" chip ──
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Icon(Icons.AutoMirrored.Filled.MenuBook, null, tint = white, modifier = Modifier.size(20.dp))
                    Spacer(Modifier.width(8.dp))
                    Text(
                        t("আজকের পড়ার টপিক"),
                        fontWeight = FontWeight.Bold,
                        fontSize = 16.sp,
                        color = white,
                        modifier = Modifier.weight(1f)
                    )
                    Surface(shape = RoundedCornerShape(8.dp), color = white.copy(alpha = 0.22f)) {
                        Text(
                            t("আজ"),
                            modifier = Modifier.padding(horizontal = 9.dp, vertical = 3.dp),
                            fontSize = 10.sp,
                            fontWeight = FontWeight.Black,
                            color = white
                        )
                    }
                }

                // ── Date + phase (with revision chip) ──
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Text(
                        if (isEnglish) enDate(day.date) else bnDate(day.date),
                        fontSize = 12.sp,
                        color = white.copy(alpha = 0.85f)
                    )
                    Text("  ·  ", color = white.copy(alpha = 0.5f))
                    Icon(phaseIcon(day.phase), null, tint = white.copy(alpha = 0.9f), modifier = Modifier.size(13.dp))
                    Spacer(Modifier.width(4.dp))
                    Text(
                        t(day.phase.label),
                        fontSize = 12.sp,
                        fontWeight = FontWeight.Medium,
                        color = white.copy(alpha = 0.9f)
                    )
                    if (day.isRevisionDay) {
                        Spacer(Modifier.width(8.dp))
                        Surface(shape = RoundedCornerShape(6.dp), color = amoledAccent(Color(0xFFFBBF24)).copy(alpha = 0.28f)) {
                            Text(
                                t("রিভিশন"),
                                modifier = Modifier.padding(horizontal = 7.dp, vertical = 2.dp),
                                fontSize = 9.sp,
                                fontWeight = FontWeight.Bold,
                                color = amoledAccent(Color(0xFFFDE68A))
                            )
                        }
                    }
                }

                // ── Progress: topics read + live question counter ──
                if (day.topicCount > 0) {
                    LinearProgressIndicator(
                        progress = { doneCount.toFloat() / day.topicCount },
                        modifier = Modifier.fillMaxWidth().height(8.dp).clip(RoundedCornerShape(4.dp)),
                        color = white,
                        trackColor = white.copy(alpha = 0.25f)
                    )
                }
                Row(verticalAlignment = Alignment.CenterVertically) {
                    if (day.topicCount > 0) {
                        Text(
                            "${StudyPlanEngine.bn(doneCount)}/${StudyPlanEngine.bn(day.topicCount)}${t(" টি টপিক")}",
                            fontSize = 11.sp,
                            fontWeight = FontWeight.Bold,
                            color = white
                        )
                    }
                    Spacer(Modifier.weight(1f))
                    if (questionProgress != null && questionProgress.target > 0) {
                        Icon(Icons.Default.Quiz, null, tint = white.copy(alpha = 0.85f), modifier = Modifier.size(12.dp))
                        Spacer(Modifier.width(4.dp))
                        Text(
                            "${StudyPlanEngine.bn(questionProgress.solved)}/${StudyPlanEngine.bn(questionProgress.target)}${t(" টি প্রশ্ন")}",
                            fontSize = 11.sp,
                            fontWeight = FontWeight.Bold,
                            color = if (questionProgress.solved >= questionProgress.target) successGreen else white
                        )
                        if (questionProgress.extra > 0) {
                            Spacer(Modifier.width(4.dp))
                            Surface(shape = RoundedCornerShape(6.dp), color = successGreen.copy(alpha = 0.25f)) {
                                Text(
                                    "🚀 +${StudyPlanEngine.bn(questionProgress.extra)}",
                                    modifier = Modifier.padding(horizontal = 5.dp, vertical = 1.dp),
                                    fontSize = 9.sp,
                                    fontWeight = FontWeight.Black,
                                    color = successSoft
                                )
                            }
                        }
                    }
                }
                // Read vs practice split — chips placed below the topic/question summary row
                // so they never overlap the question count text. read + practiced always
                // equals solved exactly (no double counting).
                if (questionProgress != null &&
                    (questionProgress.practiced > 0 || questionProgress.read > 0)
                ) {
                    Spacer(Modifier.height(6.dp))
                    Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                        Surface(shape = RoundedCornerShape(8.dp), color = white.copy(alpha = 0.16f)) {
                            Row(
                                Modifier.padding(horizontal = 8.dp, vertical = 3.dp),
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Icon(
                                    Icons.AutoMirrored.Filled.MenuBook,
                                    null,
                                    tint = white.copy(alpha = 0.9f),
                                    modifier = Modifier.size(11.dp)
                                )
                                Spacer(Modifier.width(4.dp))
                                Text(
                                    "${t("পড়া")} ${StudyPlanEngine.bn(questionProgress.read)}",
                                    fontSize = 10.sp,
                                    fontWeight = FontWeight.Bold,
                                    color = white
                                )
                            }
                        }
                        Surface(shape = RoundedCornerShape(8.dp), color = white.copy(alpha = 0.16f)) {
                            Row(
                                Modifier.padding(horizontal = 8.dp, vertical = 3.dp),
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Icon(
                                    Icons.Default.Quiz,
                                    null,
                                    tint = white.copy(alpha = 0.9f),
                                    modifier = Modifier.size(11.dp)
                                )
                                Spacer(Modifier.width(4.dp))
                                Text(
                                    "${t("পরীক্ষা")} ${StudyPlanEngine.bn(questionProgress.practiced)}",
                                    fontSize = 10.sp,
                                    fontWeight = FontWeight.Bold,
                                    color = white
                                )
                            }
                        }
                    }
                }

                // ── Topics to read (or the revision-day message) ──
                if (day.isRevisionDay) {
                    Row(
                        modifier = Modifier.fillMaxWidth()
                            .clip(RoundedCornerShape(14.dp))
                            .background(white.copy(alpha = 0.14f))
                            .padding(horizontal = 12.dp, vertical = 10.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Icon(Icons.Default.Refresh, null, tint = white, modifier = Modifier.size(18.dp))
                        Spacer(Modifier.width(10.dp))
                        Text(
                            t("আজ রিভিশন দিন — নতুন টপিক নেই, আগের পড়া ঝালিয়ে নিন।"),
                            fontSize = 12.sp,
                            color = white,
                            lineHeight = 17.sp
                        )
                    }
                } else if (day.topicPaths.isNotEmpty()) {
                    day.topicPaths.forEach { path ->
                        val key = path.joinToString(" > ")
                        val isDone = completedPaths.contains(key) || readPaths.contains(key)
                        val (qRead, qTotal) = readProgress[path] ?: (0 to 0)
                        Row(
                            modifier = Modifier.fillMaxWidth()
                                .clip(RoundedCornerShape(14.dp))
                                .background(white.copy(alpha = if (isDone) 0.08f else 0.16f))
                                .clickable {
                                    haptic.performLightTick(hapticsEnabled)
                                    onOpenQuestions(path)
                                }
                                .padding(horizontal = 12.dp, vertical = 10.dp),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Icon(
                                if (isDone) Icons.Default.CheckCircle else Icons.Default.PlayCircle,
                                null,
                                tint = if (isDone) successGreen else white,
                                modifier = Modifier.size(18.dp)
                            )
                            Spacer(Modifier.width(10.dp))
                            Column(Modifier.weight(1f)) {
                                Text(
                                    path.lastOrNull() ?: "",
                                    fontSize = 13.sp,
                                    fontWeight = FontWeight.SemiBold,
                                    color = if (isDone) white.copy(alpha = 0.6f) else white,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis,
                                    textDecoration = if (isDone) TextDecoration.LineThrough else TextDecoration.None
                                )
                                if (path.size > 1) {
                                    Text(
                                        path.dropLast(1).joinToString(" > "),
                                        fontSize = 9.sp,
                                        color = white.copy(alpha = 0.6f),
                                        maxLines = 1,
                                        overflow = TextOverflow.Ellipsis
                                    )
                                }
                                // Read-question progress for THIS topic: how many of
                                // its questions the user has read so far.
                                if (qTotal > 0) {
                                    Spacer(Modifier.height(2.dp))
                                    Text(
                                        "${StudyPlanEngine.bn(qRead)}/${StudyPlanEngine.bn(qTotal)}${t(" টি প্রশ্ন পড়া")}",
                                        fontSize = 9.sp,
                                        fontWeight = FontWeight.SemiBold,
                                        color = if (qRead >= qTotal) successSoft else white.copy(alpha = 0.75f)
                                    )
                                }
                            }
                            BanglaTag(path.lastOrNull() ?: "")
                            Spacer(Modifier.width(4.dp))
                            if (isDone) {
                                Text(
                                    t("পড়া হয়েছে"),
                                    fontSize = 10.sp,
                                    fontWeight = FontWeight.Bold,
                                    color = successGreen
                                )
                            } else {
                                Surface(shape = RoundedCornerShape(8.dp), color = white.copy(alpha = 0.22f)) {
                                    Row(
                                        Modifier.padding(horizontal = 10.dp, vertical = 5.dp),
                                        verticalAlignment = Alignment.CenterVertically
                                    ) {
                                        Text(
                                            t("পড়ুন"),
                                            fontSize = 11.sp,
                                            fontWeight = FontWeight.Bold,
                                            color = white
                                        )
                                        Spacer(Modifier.width(4.dp))
                                        Icon(Icons.Default.Quiz, null, tint = white, modifier = Modifier.size(12.dp))
                                    }
                                }
                            }
                        }
                    }
                }

                // ── Read all today's topics together (shuffled) ──
                if (!day.isRevisionDay && day.topicPaths.isNotEmpty()) {
                    Surface(
                        onClick = {
                            haptic.performLightTick(hapticsEnabled)
                            onReadAllShuffled()
                        },
                        modifier = Modifier.fillMaxWidth(),
                        shape = RoundedCornerShape(14.dp),
                        color = white.copy(alpha = 0.22f),
                        border = BorderStroke(1.dp, white.copy(alpha = 0.35f))
                    ) {
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(horizontal = 14.dp, vertical = 11.dp),
                            horizontalArrangement = Arrangement.Center,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Icon(
                                Icons.Default.Shuffle,
                                contentDescription = null,
                                tint = white,
                                modifier = Modifier.size(16.dp)
                            )
                            Spacer(Modifier.width(8.dp))
                            Text(
                                t("সব টপিক একসাথে পড়ুন (শাফেল)"),
                                fontSize = 13.sp,
                                fontWeight = FontWeight.Bold,
                                color = white
                            )
                        }
                    }
                }

                // ── Footer: remaining hint or all-done celebration ──
                if (allFinished) {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Text("🎉", fontSize = 12.sp)
                        Spacer(Modifier.width(6.dp))
                        Text(
                            t("আজকের সব টপিক পড়া শেষ!"),
                            fontSize = 12.sp,
                            fontWeight = FontWeight.Bold,
                            color = successSoft
                        )
                    }
                } else if (day.topicCount == 0 && !day.isRevisionDay) {
                    // Sparse plan / all today's topics already done: be honest
                    // instead of claiming "all read" when nothing was assigned.
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Icon(Icons.Default.CheckCircle, null, tint = white.copy(alpha = 0.7f), modifier = Modifier.size(15.dp))
                        Spacer(Modifier.width(8.dp))
                        Text(
                            t("আজকের জন্য কোনো টপিক নির্ধারিত নেই"),
                            fontSize = 12.sp,
                            color = white.copy(alpha = 0.85f)
                        )
                    }
                } else if (day.topicCount > 0 && !day.isRevisionDay) {
                    Row(verticalAlignment = Alignment.Top) {
                        Text("💡", fontSize = 11.sp)
                        Spacer(Modifier.width(6.dp))
                        Text(
                            "${StudyPlanEngine.bn(remaining)}${t(" বাকি")} — " +
                                t("পড়া শেষ করুন অথবা ৯৫%+ লাইভ পরীক্ষা দিয়ে দিন সম্পন্ন করুন"),
                            fontSize = 11.sp,
                            color = white.copy(alpha = 0.85f),
                            lineHeight = 16.sp
                        )
                    }
                }
            }
        }
    }
}

// ═══════════════════ HERO ═══════════════════

@Composable
private fun PlanHeroCard(
    plan: StudyPlan?,
    analysis: PreparationAnalysis?,
    bankCovered: Int = 0,
    bankTotal: Int = 0,
    onStart: () -> Unit
) {
    val haptic = LocalHapticFeedback.current
    val hapticsEnabled = LocalHapticsEnabled.current
    Card(
        modifier = Modifier.fillMaxWidth(),
        shape = RoundedCornerShape(26.dp),
        colors = CardDefaults.cardColors(containerColor = amoledSurface(Color.White)),
        elevation = CardDefaults.cardElevation(3.dp)
    ) {
        Column(Modifier.padding(22.dp), verticalArrangement = Arrangement.spacedBy(18.dp)) {
            if (plan == null || analysis == null) {
                // ── No plan yet: CTA ──
                Column(horizontalAlignment = Alignment.CenterHorizontally, modifier = Modifier.fillMaxWidth()) {
                    Box(
                        modifier = Modifier.size(64.dp).clip(CircleShape).background(amoledAccent(Color(0xFFEEF2FF))),
                        contentAlignment = Alignment.Center
                    ) {
                        Icon(Icons.Default.Flag, null, tint = amoledAccent(Color(0xFF6366F1)), modifier = Modifier.size(30.dp))
                    }
                    Spacer(Modifier.height(14.dp))
                    Text(
                        t("আপনার স্মার্ট স্টাডি প্ল্যান তৈরি করুন"),
                        fontWeight = FontWeight.Bold,
                        fontSize = 17.sp,
                        color = amoledText(Color(0xFF1E293B)),
                        textAlign = androidx.compose.ui.text.style.TextAlign.Center
                    )
                    Spacer(Modifier.height(4.dp))
                    Text(
                        t("আপনার অগ্রগতি অনুযায়ী এটি রিয়েল-টাইমে তৈরি হবে — বাকি টপিক, দুর্বল বিভাগ ও সময় অনুযায়ী।"),
                        fontSize = 13.sp,
                        color = amoledText(Color(0xFF64748B)),
                        textAlign = androidx.compose.ui.text.style.TextAlign.Center
                    )
                    Spacer(Modifier.height(14.dp))
                    Button(
                        onClick = {
                            haptic.performActionTick(hapticsEnabled)
                            onStart()
                        },
                        colors = ButtonDefaults.buttonColors(containerColor = amoledAccent(Color(0xFF6366F1)))
                    ) {
                        Icon(Icons.Default.Flag, null, modifier = Modifier.size(18.dp))
                        Spacer(Modifier.width(8.dp))
                        Text(t("৩০ দিনের প্ল্যান শুরু করুন"))
                    }
                }
            } else {
                // ── Active plan hero ──
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    // Readiness ring
                    Box(contentAlignment = Alignment.Center) {
                        CircularProgressIndicator(
                            progress = { analysis.readinessPercent / 100f },
                            modifier = Modifier.size(110.dp),
                            strokeWidth = 10.dp,
                            color = amoledAccent(Color(0xFF6366F1)),
                            trackColor = amoledSurface(Color(0xFFE2E8F0))
                        )
                        Column(horizontalAlignment = Alignment.CenterHorizontally) {
                            Text(
                                "${StudyPlanEngine.bn(analysis.readinessPercent)}%",
                                fontSize = 24.sp,
                                fontWeight = FontWeight.Black,
                                color = amoledText(Color(0xFF1E293B))
                            )
                            Text(t("সিলেবাস সম্পন্ন"), fontSize = 10.sp, color = amoledText(Color(0xFF64748B)))
                        }
                    }
                    Spacer(Modifier.width(18.dp))
                    Column(Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(10.dp)) {
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            Text(
                                "${t("দিন")} ${StudyPlanEngine.bn(analysis.dayNumber)} / ${StudyPlanEngine.bn(plan.planDays)}",
                                fontWeight = FontWeight.Bold,
                                fontSize = 16.sp,
                                color = amoledText(Color(0xFF1E293B))
                            )
                        }
                        // Plan progress bar
                        LinearProgressIndicator(
                            progress = { analysis.planProgressPercent / 100f },
                            modifier = Modifier.fillMaxWidth().height(8.dp).clip(RoundedCornerShape(4.dp)),
                            color = if (analysis.onTrack) amoledAccent(Color(0xFF10B981)) else amoledAccent(Color(0xFFF59E0B)),
                            trackColor = amoledSurface(Color(0xFFE2E8F0))
                        )
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            Icon(
                                if (analysis.onTrack) Icons.Default.CheckCircle else Icons.Default.Whatshot,
                                null,
                                tint = if (analysis.onTrack) amoledAccent(Color(0xFF10B981)) else amoledAccent(Color(0xFFF59E0B)),
                                modifier = Modifier.size(16.dp)
                            )
                            Spacer(Modifier.width(6.dp))
                            Text(
                                t(if (analysis.onTrack) "পরিকল্পনা এগোচ্ছে" else "পিছিয়ে আছেন — গতি বাড়ান"),
                                fontSize = 13.sp,
                                fontWeight = FontWeight.Medium,
                                color = if (analysis.onTrack) amoledAccent(Color(0xFF10B981)) else amoledAccent(Color(0xFFD97706))
                            )
                        }
                    }
                }

                Spacer(Modifier.height(6.dp))
                // Stats strip — the 4th stat is the bank coverage ring: what % of
                // the selected bank's exam sets the plan has engaged so far.
                Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                    HeroStat(
                        value = StudyPlanEngine.bn(plan.topicsLeft()),
                        label = t("বাকি টপিক"),
                        icon = Icons.AutoMirrored.Filled.MenuBook,
                        color = amoledAccent(Color(0xFF6366F1)),
                        modifier = Modifier.weight(1f)
                    )
                    HeroStat(
                        // Show TODAY's question target (the plan's per-day
                        // average can differ from the adaptive per-day target).
                        value = StudyPlanEngine.bn(
                            plan.days.firstOrNull { it.isToday }?.questionTarget
                                ?: plan.perDayQuestionTarget
                        ),
                        label = t("দৈনিক প্রশ্ন"),
                        icon = Icons.Default.Quiz,
                        color = amoledAccent(Color(0xFF10B981)),
                        modifier = Modifier.weight(1f)
                    )
                    HeroStat(
                        value = StudyPlanEngine.bn(plan.days.count { it.phase == StudyPhase.REVISION || it.phase == StudyPhase.MOCK }),
                        label = t("রিভিশন দিন"),
                        icon = Icons.Default.Refresh,
                        color = amoledAccent(Color(0xFFF59E0B)),
                        modifier = Modifier.weight(1f)
                    )
                    // Only show the bank ring once the total is known (avoids a
                    // 0% flash while the memoized tree size loads on IO).
                    if (bankTotal > 0) {
                        BankCoverageStat(
                            covered = bankCovered,
                            total = bankTotal,
                            modifier = Modifier.weight(1f)
                        )
                    }
                }
            }
        }
    }
}

@Composable
private fun HeroStat(value: String, label: String, icon: ImageVector, color: Color, modifier: Modifier = Modifier) {
    Column(
        modifier = modifier
            .clip(RoundedCornerShape(14.dp))
            .background(amoledSurface(Color(0xFFF8FAFC)))
            .padding(vertical = 10.dp, horizontal = 6.dp),
        horizontalAlignment = Alignment.CenterHorizontally
    ) {
        Icon(icon, null, tint = color, modifier = Modifier.size(18.dp))
        Spacer(Modifier.height(4.dp))
        Text(value, fontSize = 15.sp, fontWeight = FontWeight.Bold, color = amoledText(Color(0xFF1E293B)))
        Text(label, fontSize = 9.sp, color = amoledText(Color(0xFF64748B)), maxLines = 1, overflow = TextOverflow.Ellipsis)
    }
}

/**
 * "ব্যাংক কভারেজ" — a mini ring showing what fraction of the selected bank's
 * exam sets the plan has engaged (scheduled + already read/completed) out of
 * the bank's total, with a "X/Y সেট" readout underneath.
 */
@Composable
private fun BankCoverageStat(covered: Int, total: Int, modifier: Modifier = Modifier) {
    val pct = if (total > 0) (covered * 100f / total).toInt().coerceIn(0, 100) else 0
    val violet = amoledAccent(Color(0xFF8B5CF6))
    Column(
        modifier = modifier
            .clip(RoundedCornerShape(14.dp))
            .background(amoledSurface(Color(0xFFF8FAFC)))
            .padding(vertical = 8.dp, horizontal = 6.dp),
        horizontalAlignment = Alignment.CenterHorizontally
    ) {
        Box(contentAlignment = Alignment.Center) {
            CircularProgressIndicator(
                progress = { if (total > 0) covered.toFloat() / total else 0f },
                modifier = Modifier.size(34.dp),
                strokeWidth = 4.dp,
                color = violet,
                trackColor = amoledSurface(Color(0xFFE2E8F0))
            )
            Text(
                "${StudyPlanEngine.bn(pct)}%",
                fontSize = 8.sp,
                fontWeight = FontWeight.Black,
                color = amoledText(Color(0xFF1E293B))
            )
        }
        Spacer(Modifier.height(4.dp))
        Text(
            "${StudyPlanEngine.bn(covered)}/${StudyPlanEngine.bn(total)}",
            fontSize = 12.sp,
            fontWeight = FontWeight.Bold,
            color = amoledText(Color(0xFF1E293B))
        )
        Text(
            t("ব্যাংক কভারেজ"),
            fontSize = 8.sp,
            color = amoledText(Color(0xFF64748B)),
            maxLines = 1,
            overflow = TextOverflow.Ellipsis
        )
    }
}

// ═══════════════════ QUESTION BANK SELECTOR ═══════════════════

/**
 * Question bank the plan is built around. "সব" schedules the whole syllabus;
 * a bank (বিসিএস / প্রাইমারি / এনটিআরসিএ) rebuilds the plan around that bank's
 * real exam sets — daily question targets come from that bank's question pool.
 */
@Composable
private fun PlanBankCard(selectedBank: String?, onSelect: (String?) -> Unit) {
    val haptic = LocalHapticFeedback.current
    val hapticsEnabled = LocalHapticsEnabled.current
    // The plan's exam-set stream comes from the selected bank — or ALL banks
    // combined (সব) when the user wants to read every question bank.
    val banks = listOf(
        "BCS" to t("বিসিএস"),
        "প্রাইমারি" to t("প্রাইমারি"),
        "এনটিআরসিএ" to t("এনটিআরসিএ"),
        "সব" to t("সব")
    )
    Card(
        modifier = Modifier.fillMaxWidth(),
        shape = RoundedCornerShape(20.dp),
        colors = CardDefaults.cardColors(containerColor = amoledSurface(Color.White)),
        elevation = CardDefaults.cardElevation(1.dp)
    ) {
        Column(Modifier.padding(18.dp), verticalArrangement = Arrangement.spacedBy(12.dp)) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                Icon(Icons.Default.Quiz, null, tint = amoledAccent(Color(0xFF8B5CF6)), modifier = Modifier.size(20.dp))
                Spacer(Modifier.width(8.dp))
                Text(
                    t("প্রশ্ন ব্যাংক"),
                    fontWeight = FontWeight.Bold,
                    fontSize = 15.sp,
                    color = amoledText(Color(0xFF1E293B))
                )
            }
            ChipFlowRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                banks.forEach { (bank, label) ->
                    val selected = selectedBank == bank
                    val color = amoledAccent(Color(0xFF8B5CF6))
                    Surface(
                        onClick = {
                            haptic.performActionTick(hapticsEnabled)
                            onSelect(bank)
                        },
                        shape = RoundedCornerShape(12.dp),
                        color = if (selected) color.copy(alpha = 0.14f) else amoledSurface(Color(0xFFF1F5F9)),
                        border = if (selected) androidx.compose.foundation.BorderStroke(1.5.dp, color) else null
                    ) {
                        Text(
                            label,
                            modifier = Modifier.padding(horizontal = 14.dp, vertical = 8.dp),
                            fontSize = 13.sp,
                            fontWeight = if (selected) FontWeight.Bold else FontWeight.Medium,
                            color = if (selected) color else amoledText(Color(0xFF475569))
                        )
                    }
                }
            }
            Text(
                t("ব্যাংক বাছাই করলে প্ল্যান সেই ব্যাংকের সেট নিয়ে তৈরি হবে; \"সব\" বাছাই করলে তিনটি ব্যাংকের সব সেটই প্ল্যানে আসবে।"),
                fontSize = 11.sp,
                color = amoledText(Color(0xFF94A3B8))
            )
        }
    }
}

// ═══════════════════ RESET PLAN ═══════════════════

@Composable
private fun PlanResetCard(onReset: () -> Unit) {
    val haptic = LocalHapticFeedback.current
    val hapticsEnabled = LocalHapticsEnabled.current
    Card(
        modifier = Modifier.fillMaxWidth(),
        shape = RoundedCornerShape(20.dp),
        colors = CardDefaults.cardColors(containerColor = amoledSurface(Color(0xFFFFF5F5))),
        elevation = CardDefaults.cardElevation(1.dp),
        border = androidx.compose.foundation.BorderStroke(1.dp, amoledAccent(Color(0xFFFCA5A5)).copy(alpha = 0.5f))
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .clickable(onClick = {
                    haptic.performActionTick(hapticsEnabled)
                    onReset()
                })
                .padding(16.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            Icon(Icons.Default.Refresh, null, tint = amoledAccent(Color(0xFFEF4444)), modifier = Modifier.size(20.dp))
            Spacer(Modifier.width(10.dp))
            Column(Modifier.weight(1f)) {
                Text(
                    t("প্ল্যান রিসেট"),
                    fontWeight = FontWeight.Bold,
                    fontSize = 14.sp,
                    color = amoledText(Color(0xFFB91C1C))
                )
                Text(
                    t("প্ল্যানের পরিসংখ্যান মুছে নতুন করে শুরু করুন — মূল পরিসংখ্যান থাকবে।"),
                    fontSize = 11.sp,
                    color = amoledText(Color(0xFF9F1239)),
                    lineHeight = 15.sp
                )
            }
            Icon(Icons.Default.Flag, null, tint = amoledAccent(Color(0xFFEF4444)), modifier = Modifier.size(16.dp))
        }
    }
}

// ═══════════════════ DURATION SELECTOR ═══════════════════

@Composable
private fun PlanDurationCard(selectedDays: Int?, onSelect: (Int) -> Unit) {
    val haptic = LocalHapticFeedback.current
    val hapticsEnabled = LocalHapticsEnabled.current
    Card(
        modifier = Modifier.fillMaxWidth(),
        shape = RoundedCornerShape(20.dp),
        colors = CardDefaults.cardColors(containerColor = amoledSurface(Color.White)),
        elevation = CardDefaults.cardElevation(1.dp)
    ) {
        Column(Modifier.padding(18.dp), verticalArrangement = Arrangement.spacedBy(12.dp)) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                Icon(Icons.Default.Speed, null, tint = amoledAccent(Color(0xFF6366F1)), modifier = Modifier.size(20.dp))
                Spacer(Modifier.width(8.dp))
                Text(
                    t("প্ল্যানের দৈর্ঘ্য"),
                    fontWeight = FontWeight.Bold,
                    fontSize = 15.sp,
                    color = amoledText(Color(0xFF1E293B))
                )
            }
            ChipFlowRow(
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                StudyPlanEngine.supportedPlanDays().forEach { days ->
                    val selected = selectedDays == days
                    val color = amoledAccent(Color(0xFF6366F1))
                    Surface(
                        onClick = {
                            haptic.performActionTick(hapticsEnabled)
                            onSelect(days)
                        },
                        shape = RoundedCornerShape(12.dp),
                        color = if (selected) color.copy(alpha = 0.14f) else amoledSurface(Color(0xFFF1F5F9)),
                        border = if (selected) androidx.compose.foundation.BorderStroke(1.5.dp, color) else null
                    ) {                            Text(
                                "${StudyPlanEngine.bn(days)}${t(" দিন")}",
                                modifier = Modifier.padding(horizontal = 14.dp, vertical = 8.dp),
                            fontSize = 13.sp,
                            fontWeight = if (selected) FontWeight.Bold else FontWeight.Medium,
                            color = if (selected) color else amoledText(Color(0xFF475569))
                        )
                    }
                }
            }
            Text(
                t("বাছাই করলেই প্ল্যান পুনর্গঠিত হবে — আপনার সর্বশেষ অগ্রগতি অনুযায়ী।"),
                fontSize = 11.sp,
                color = amoledText(Color(0xFF94A3B8))
            )
        }
    }
}

@Composable
private fun ChipFlowRow(
    horizontalArrangement: Arrangement.Horizontal = Arrangement.Start,
    content: @Composable () -> Unit
) {
    // Horizontally scrolling row of chips — wraps to scrolling when overflowing.
    Row(
        modifier = Modifier.fillMaxWidth().horizontalScroll(androidx.compose.foundation.rememberScrollState()),
        horizontalArrangement = horizontalArrangement,
        verticalAlignment = Alignment.CenterVertically
    ) { content() }
}

// ═══════════════════ PACE (ADAPTIVE) ═══════════════════

@Composable
private fun PaceCard(analysis: PreparationAnalysis) {
    val currentRate = analysis.currentProgressRate
    val requiredRate = analysis.requiredProgressRate
    val behind = currentRate > 0f && requiredRate > 0f && currentRate < requiredRate
    val irregular = analysis.missedDays > 0 || analysis.isIrregular
    val accent = if (irregular) amoledAccent(Color(0xFFF59E0B)) else amoledAccent(Color(0xFF10B981))

    Card(
        modifier = Modifier.fillMaxWidth(),
        shape = RoundedCornerShape(20.dp),
        colors = CardDefaults.cardColors(
            containerColor = if (irregular) amoledSurface(Color(0xFFFFFBEB)) else amoledSurface(Color.White)
        ),
        elevation = CardDefaults.cardElevation(1.dp)
    ) {
        Column(Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                Icon(
                    if (irregular) Icons.Default.Whatshot else Icons.AutoMirrored.Filled.TrendingUp,
                    null,
                    tint = accent,
                    modifier = Modifier.size(20.dp)
                )
                Spacer(Modifier.width(8.dp))
                Text(t("প্রগতির গতি"), fontWeight = FontWeight.Bold, fontSize = 15.sp, color = amoledText(Color(0xFF1E293B)))
            }

            Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                PaceStat(
                    value = String.format(Locale.US, "%.1f", currentRate),
                    label = t("বর্তমান গতি"),
                    color = accent,
                    modifier = Modifier.weight(1f)
                )
                PaceStat(
                    value = String.format(Locale.US, "%.1f", requiredRate),
                    label = t("প্রয়োজনীয় গতি"),
                    color = if (behind) amoledAccent(Color(0xFFEF4444)) else amoledAccent(Color(0xFF10B981)),
                    modifier = Modifier.weight(1f)
                )
            }

            if (requiredRate > 0f) {
                LinearProgressIndicator(
                    progress = { (currentRate / requiredRate).coerceIn(0f, 1f) },
                    modifier = Modifier.fillMaxWidth().height(8.dp).clip(RoundedCornerShape(4.dp)),
                    color = accent,
                    trackColor = amoledSurface(Color(0xFFE2E8F0))
                )
                Text(
                    t("টপিক/দিন"),
                    fontSize = 10.sp,
                    color = amoledText(Color(0xFF94A3B8))
                )
            }

            if (analysis.missedDays > 0) {
                Row(verticalAlignment = Alignment.Top) {
                    Text("⚠️", fontSize = 12.sp)
                    Spacer(Modifier.width(6.dp))
                    Text(
                        t("কয়েক দিন মিস করেছেন — প্ল্যান অ্যাডাপ্টিভ হয়েছে। আজ") + " " +
                            StudyPlanEngine.bn(analysis.catchUpDailyTopics) + " " + t("টপিক লক্ষ্য রাখুন।"),
                        fontSize = 12.sp,
                        color = amoledText(Color(0xFF92400E)),
                        lineHeight = 17.sp
                    )
                }
            } else if (behind) {
                Row(verticalAlignment = Alignment.Top) {
                    Text("⚠️", fontSize = 12.sp)
                    Spacer(Modifier.width(6.dp))
                    Text(
                        t("গতি কমে গেছে — অ্যাডাপ্টিভ টার্গেট: আজ") + " " +
                            StudyPlanEngine.bn(analysis.catchUpDailyTopics) + " " + t("টপিক।"),
                        fontSize = 12.sp,
                        color = amoledText(Color(0xFF92400E)),
                        lineHeight = 17.sp
                    )
                }
            }
        }
    }
}

@Composable
private fun PaceStat(value: String, label: String, color: Color, modifier: Modifier = Modifier) {
    Column(
        modifier = modifier
            .clip(RoundedCornerShape(12.dp))
            .background(amoledSurface(Color(0xFFF8FAFC)))
            .padding(vertical = 8.dp),
        horizontalAlignment = Alignment.CenterHorizontally
    ) {
        Text(value, fontSize = 15.sp, fontWeight = FontWeight.Black, color = color)
        Text(label, fontSize = 10.sp, color = amoledText(Color(0xFF64748B)))
    }
}

// ═══════════════════ PLAN-DAY STREAK ═══════════════════

@Composable
private fun PlanStreakCard(
    analysis: PreparationAnalysis,
    questionStreak: Int,
    questionBestStreak: Int
) {
    if (analysis.bestPlanDayStreak == 0 && questionBestStreak == 0) return
    Card(
        modifier = Modifier.fillMaxWidth(),
        shape = RoundedCornerShape(20.dp),
        colors = CardDefaults.cardColors(containerColor = amoledSurface(Color.White)),
        elevation = CardDefaults.cardElevation(1.dp)
    ) {
        Column(Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                Icon(Icons.Default.Whatshot, null, tint = amoledAccent(Color(0xFFF59E0B)), modifier = Modifier.size(20.dp))
                Spacer(Modifier.width(8.dp))
                Text(t("প্ল্যান স্ট্রিক"), fontWeight = FontWeight.Bold, fontSize = 15.sp, color = amoledText(Color(0xFF1E293B)))
            }
            Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                PaceStat(
                    value = StudyPlanEngine.bn(analysis.planDayStreak) + t(" দিন"),
                    label = t("বর্তমান"),
                    color = amoledAccent(Color(0xFFF59E0B)),
                    modifier = Modifier.weight(1f)
                )
                PaceStat(
                    value = StudyPlanEngine.bn(analysis.bestPlanDayStreak) + t(" দিন"),
                    label = t("সেরা"),
                    color = amoledAccent(Color(0xFF10B981)),
                    modifier = Modifier.weight(1f)
                )
            }
            Text(
                t("রিওয়ার্ড: প্রতি দিন +২০ XP · ৭ দিন +৫০ · ৩০ দিন +১৫০ · ৬০ দিন +৩০০ · ১০০ দিন +৫০০"),
                fontSize = 11.sp,
                color = amoledText(Color(0xFF64748B)),
                lineHeight = 16.sp
            )

            // ── Separate question-target streak ──
            HorizontalDivider(color = amoledSurface(Color(0xFFE2E8F0)))
            Row(verticalAlignment = Alignment.CenterVertically) {
                Icon(Icons.Default.Quiz, null, tint = amoledAccent(Color(0xFF8B5CF6)), modifier = Modifier.size(20.dp))
                Spacer(Modifier.width(8.dp))
                Text(t("প্রশ্ন-সমাধান স্ট্রিক"), fontWeight = FontWeight.Bold, fontSize = 15.sp, color = amoledText(Color(0xFF1E293B)))
            }
            Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                PaceStat(
                    value = StudyPlanEngine.bn(questionStreak) + t(" দিন"),
                    label = t("বর্তমান"),
                    color = amoledAccent(Color(0xFF8B5CF6)),
                    modifier = Modifier.weight(1f)
                )
                PaceStat(
                    value = StudyPlanEngine.bn(questionBestStreak) + t(" দিন"),
                    label = t("সেরা"),
                    color = amoledAccent(Color(0xFF10B981)),
                    modifier = Modifier.weight(1f)
                )
            }
            Text(
                t("প্রতিদিনের প্রশ্ন টার্গেট পূরণ করলে স্ট্রিক বাড়ে — ৭ দিন +৫০ · ৩০ দিন +১৫০ · ৬০ দিন +৩০০ · ১০০ দিন +৫০০ XP"),
                fontSize = 11.sp,
                color = amoledText(Color(0xFF64748B)),
                lineHeight = 16.sp
            )
        }
    }
}

// ═══════════════════ SMART PLANNER GUIDE ═══════════════════

@Composable
private fun PlannerGuideCard() {
    val haptic = LocalHapticFeedback.current
    val hapticsEnabled = LocalHapticsEnabled.current
    var expanded by remember { mutableStateOf(false) }
    Card(
        modifier = Modifier.fillMaxWidth(),
        shape = RoundedCornerShape(20.dp),
        colors = CardDefaults.cardColors(containerColor = amoledSurface(Color(0xFFEEF2FF))),
        elevation = CardDefaults.cardElevation(1.dp)
    ) {
        Column(Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
            val interactionSource = remember { MutableInteractionSource() }
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .clip(RoundedCornerShape(10.dp))
                    .clickable(interactionSource = interactionSource, indication = null) {
                        haptic.performLightTick(hapticsEnabled)
                        expanded = !expanded
                    },
                verticalAlignment = Alignment.CenterVertically
            ) {
                Icon(Icons.Default.Lightbulb, null, tint = amoledAccent(Color(0xFF6366F1)), modifier = Modifier.size(20.dp))
                Spacer(Modifier.width(8.dp))
                Text(
                    t("স্মার্ট প্ল্যানার গাইড"),
                    fontWeight = FontWeight.Bold,
                    fontSize = 15.sp,
                    color = amoledText(Color(0xFF312E81)),
                    modifier = Modifier.weight(1f)
                )
                Icon(
                    if (expanded) Icons.Default.ExpandLess else Icons.Default.ExpandMore,
                    null,
                    tint = amoledAccent(Color(0xFF6366F1))
                )
            }
            if (expanded) {
                listOf(
                    t("প্রতিদিন প্ল্যান আপনার সর্বশেষ অগ্রগতি থেকে নতুন করে তৈরি হয় — সম্পন্ন টপিক ভবিষ্যতের দিন থেকে সরে যায়।"),
                    t("কোনো দিন মিস করলে প্ল্যান অ্যাডাপ্টিভ হয় — পরের দিনগুলোর টার্গেট বেড়ে যায়।"),
                    t("দুর্বল বিভাগে বেশি ওজন দেওয়া হয় — প্ল্যান আপনাকে সেখানেই বেশি সময় দিতে গাইড করে।"),
                    t("প্রতি ৭ দিনে একটি রিভিশন দিন — নতুন টপিক নয়, শুধু আগের পড়া ঝালানো।"),
                    t("পর্ব: ভিত্তি → মূল → রিভিশন → মডেল টেস্ট। টানা দিন সম্পন্ন করলে XP রিওয়ার্ড মেলে।")
                ).forEach { line ->
                    Row(verticalAlignment = Alignment.Top) {
                        Text("•", color = amoledAccent(Color(0xFF6366F1)), fontWeight = FontWeight.Bold)
                        Spacer(Modifier.width(8.dp))
                        Text(line, fontSize = 12.sp, color = amoledText(Color(0xFF3730A3)), lineHeight = 18.sp)
                    }
                }
            }
        }
    }
}

// ═══════════════════ ANALYZER ═══════════════════

@Composable
private fun AnalyzerCard(analysis: PreparationAnalysis) {
    Card(
        modifier = Modifier.fillMaxWidth(),
        shape = RoundedCornerShape(20.dp),
        colors = CardDefaults.cardColors(containerColor = amoledSurface(Color.White)),
        elevation = CardDefaults.cardElevation(1.dp)
    ) {
        Column(Modifier.padding(18.dp), verticalArrangement = Arrangement.spacedBy(14.dp)) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                Icon(Icons.AutoMirrored.Filled.TrendingUp, null, tint = amoledAccent(Color(0xFF6366F1)), modifier = Modifier.size(20.dp))
                Spacer(Modifier.width(8.dp))
                Text(t("প্রস্তুতি বিশ্লেষণ"), fontWeight = FontWeight.Bold, fontSize = 15.sp, color = amoledText(Color(0xFF1E293B)))
            }

            if (analysis.weakSubjects.isEmpty() && analysis.strongSubjects.isEmpty() && analysis.untouchedSubjects.isEmpty()) {
                Text(
                    t("পর্যাপ্ত পরীক্ষার ডেটা নেই — অনুশীলন শুরু করলে বিশ্লেষণ স্বয়ংক্রিয়ভাবে চালু হবে।"),
                    fontSize = 12.sp,
                    color = amoledText(Color(0xFF64748B))
                )
            } else {
                if (analysis.weakSubjects.isNotEmpty()) {
                    AnalyzerRow(
                        label = t("দুর্বল বিভাগ"),
                        items = analysis.weakSubjects.map { (s, acc) -> "$s (${StudyPlanEngine.bn(acc)}%)" },
                        color = Color(0xFFEF4444)
                    )
                }
                if (analysis.strongSubjects.isNotEmpty()) {
                    AnalyzerRow(
                        label = t("শক্তিশালী বিভাগ"),
                        items = analysis.strongSubjects.map { (s, acc) -> "$s (${StudyPlanEngine.bn(acc)}%)" },
                        color = Color(0xFF10B981)
                    )
                }
                if (analysis.untouchedSubjects.isNotEmpty()) {
                    AnalyzerRow(
                        label = t("শুরু হয়নি"),
                        items = analysis.untouchedSubjects,
                        color = Color(0xFF94A3B8)
                    )
                }
            }
        }
    }
}

@Composable
private fun AnalyzerRow(label: String, items: List<String>, color: Color) {
    Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
        Text(label, fontSize = 12.sp, fontWeight = FontWeight.Bold, color = color)
        ChipFlowRow(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
            items.take(4).forEach { item ->
                Surface(
                    shape = RoundedCornerShape(10.dp),
                    color = color.copy(alpha = 0.1f)
                ) {
                    Row(
                        Modifier.padding(horizontal = 10.dp, vertical = 5.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Text(item, fontSize = 11.sp, fontWeight = FontWeight.Medium, color = color, maxLines = 1)
                        BanglaTag(item)
                    }
                }
            }
        }
    }
}

// ═══════════════════ UNREAD ANALYZER ═══════════════════

/**
 * "পড়া বাকি" analyzer: everything still left to read (today's planned topics
 * + the past-days backlog) with the effort involved and a concrete completion
 * process — tips + ordered steps. Green when the backlog fits in today's
 * capacity, amber when the user is behind.
 */
@Composable
private fun UnreadAnalyzerCard(analysis: UnreadAnalysis) {
    // Cold start: the default (not-yet-analyzed) state has no tips — hide
    // instead of showing a false "all read" celebration until the first refresh.
    if (analysis.totalUnreadTopics == 0 && analysis.completionTips.isEmpty()) return
    val accent = if (analysis.canCompleteToday) Color(0xFF059669) else Color(0xFFD97706)
    Card(
        modifier = Modifier.fillMaxWidth(),
        shape = RoundedCornerShape(20.dp),
        colors = CardDefaults.cardColors(containerColor = amoledSurface(
            if (analysis.canCompleteToday) Color(0xFFECFDF5) else Color(0xFFFFFBEB)
        )),
        elevation = CardDefaults.cardElevation(1.dp)
    ) {
        Column(Modifier.padding(18.dp), verticalArrangement = Arrangement.spacedBy(12.dp)) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                Icon(Icons.AutoMirrored.Filled.MenuBook, null, tint = amoledAccent(accent), modifier = Modifier.size(20.dp))
                Spacer(Modifier.width(8.dp))
                Text(
                    t("পড়া বাকি বিশ্লেষণ"),
                    fontWeight = FontWeight.Bold,
                    fontSize = 15.sp,
                    color = amoledText(Color(0xFF1E293B))
                )
                Spacer(Modifier.weight(1f))
                Surface(shape = RoundedCornerShape(10.dp), color = amoledAccent(accent).copy(alpha = 0.12f)) {
                    Text(
                        if (analysis.canCompleteToday)
                            "✓ " + t("আজই শেষ করা সম্ভব")
                        else if (analysis.carryoverDaysBehind > 0)
                            "${StudyPlanEngine.bn(analysis.carryoverDaysBehind)}${t(" দিনের ব্যাকলগ")}"
                        else
                            t("আজ অনেক টপিক বাকি"),
                        modifier = Modifier.padding(horizontal = 8.dp, vertical = 4.dp),
                        fontSize = 10.sp,
                        fontWeight = FontWeight.Bold,
                        color = amoledAccent(accent)
                    )
                }
            }

            if (analysis.totalUnreadTopics == 0) {
                Text(
                    "🎉 " + t("সব পড়া শেষ! এখন শুধু রিভিশন ও পরীক্ষা"),
                    fontSize = 13.sp,
                    fontWeight = FontWeight.Medium,
                    color = amoledAccent(Color(0xFF047857))
                )
            } else {
                // Stat chips: total left, today, backlog, estimated minutes.
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    UnreadStat(StudyPlanEngine.bn(analysis.totalUnreadTopics), t("মোট বাকি"), accent)
                    UnreadStat(StudyPlanEngine.bn(analysis.todayUnreadTopics), t("আজ"), accent)
                    UnreadStat(StudyPlanEngine.bn(analysis.carryoverTopics), t("ব্যাকলগ"), accent)
                    UnreadStat(StudyPlanEngine.bn(analysis.estimatedMinutes), t("মিনিট"), accent)
                }

                if (analysis.completionTips.isNotEmpty()) {
                    Text(t("টিপস"), fontSize = 12.sp, fontWeight = FontWeight.Bold, color = amoledText(Color(0xFF92400E)))
                    analysis.completionTips.take(3).forEach { tip ->
                        Row(verticalAlignment = Alignment.Top) {
                            Text("💡", fontSize = 11.sp)
                            Spacer(Modifier.width(6.dp))
                            Text(
                                tip,
                                fontSize = 12.sp,
                                color = amoledText(Color(0xFF78350F)),
                                lineHeight = 18.sp,
                                modifier = Modifier.weight(1f)
                            )
                        }
                    }
                }

                if (analysis.processSteps.isNotEmpty()) {
                    Text(t("প্রক্রিয়া"), fontSize = 12.sp, fontWeight = FontWeight.Bold, color = amoledText(Color(0xFF065F46)))
                    analysis.processSteps.take(4).forEachIndexed { idx, step ->
                        Row(verticalAlignment = Alignment.Top) {
                            Box(
                                modifier = Modifier
                                    .size(20.dp)
                                    .clip(CircleShape)
                                    .background(amoledAccent(accent).copy(alpha = 0.14f)),
                                contentAlignment = Alignment.Center
                            ) {
                                Text(
                                    StudyPlanEngine.bn(idx + 1),
                                    fontSize = 10.sp,
                                    fontWeight = FontWeight.Black,
                                    color = amoledAccent(accent)
                                )
                            }
                            Spacer(Modifier.width(8.dp))
                            Text(
                                step,
                                fontSize = 12.sp,
                                color = amoledText(Color(0xFF1E293B)),
                                lineHeight = 18.sp,
                                modifier = Modifier.weight(1f)
                            )
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun RowScope.UnreadStat(value: String, label: String, accent: Color) {
    Column(
        modifier = Modifier
            .weight(1f)
            .clip(RoundedCornerShape(12.dp))
            .background(Color.White.copy(alpha = 0.7f))
            .padding(vertical = 8.dp),
        horizontalAlignment = Alignment.CenterHorizontally
    ) {
        Text(value, fontSize = 15.sp, fontWeight = FontWeight.Black, color = amoledText(Color(0xFF1E293B)))
        Text(label, fontSize = 9.5.sp, color = amoledText(Color(0xFF64748B)))
    }
}

// ═══════════════════ ADVICE ═══════════════════

@Composable
private fun AdviceCard(advice: List<String>) {
    if (advice.isEmpty()) return
    Card(
        modifier = Modifier.fillMaxWidth(),
        shape = RoundedCornerShape(20.dp),
        colors = CardDefaults.cardColors(containerColor = amoledSurface(Color(0xFFFFF7ED))),
        elevation = CardDefaults.cardElevation(1.dp)
    ) {
        Column(Modifier.padding(18.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                Icon(Icons.Default.Lightbulb, null, tint = amoledAccent(Color(0xFFD97706)), modifier = Modifier.size(20.dp))
                Spacer(Modifier.width(8.dp))
                Text(t("পরামর্শ"), fontWeight = FontWeight.Bold, fontSize = 15.sp, color = amoledText(Color(0xFF92400E)))
            }
            advice.take(5).forEach { line ->
                Row(verticalAlignment = Alignment.Top) {
                    Text("•", color = amoledAccent(Color(0xFFD97706)), fontWeight = FontWeight.Bold)
                    Spacer(Modifier.width(8.dp))
                    Text(
                        line,
                        fontSize = 13.sp,
                        color = amoledText(Color(0xFF78350F)),
                        lineHeight = 19.sp
                    )
                    BanglaTag(line)
                }
            }
        }
    }
}

// ═══════════════════ NEXT FOCUS ═══════════════════

@Composable
private fun NextFocusCard(topics: List<List<String>>, onOpenTopic: (List<String>) -> Unit = {}) {
    val haptic = LocalHapticFeedback.current
    val hapticsEnabled = LocalHapticsEnabled.current
    if (topics.isEmpty()) return
    Card(
        modifier = Modifier.fillMaxWidth(),
        shape = RoundedCornerShape(20.dp),
        colors = CardDefaults.cardColors(containerColor = amoledSurface(Color.White)),
        elevation = CardDefaults.cardElevation(1.dp)
    ) {
        Column(Modifier.padding(18.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                Icon(Icons.Default.Flag, null, tint = amoledAccent(Color(0xFF10B981)), modifier = Modifier.size(20.dp))
                Spacer(Modifier.width(8.dp))
                Text(t("পরবর্তী ফোকাস টপিক"), fontWeight = FontWeight.Bold, fontSize = 15.sp, color = amoledText(Color(0xFF1E293B)))
            }
            topics.take(5).forEach { path ->
                Row(
                    modifier = Modifier.fillMaxWidth()
                        .clip(RoundedCornerShape(12.dp))
                        .background(amoledSurface(Color(0xFFF8FAFC)))
                        .padding(horizontal = 12.dp, vertical = 9.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Box(
                        modifier = Modifier.size(26.dp).clip(CircleShape).background(amoledAccent(Color(0xFFD1FAE5))),
                        contentAlignment = Alignment.Center
                    ) {
                        Icon(Icons.AutoMirrored.Filled.MenuBook, null, tint = amoledAccent(Color(0xFF059669)), modifier = Modifier.size(14.dp))
                    }
                    Spacer(Modifier.width(10.dp))
                    Column(Modifier.weight(1f)) {
                        Text(
                            path.lastOrNull() ?: "",
                            fontSize = 13.sp,
                            fontWeight = FontWeight.Medium,
                            color = amoledText(Color(0xFF1E293B)),
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                        Text(
                            (path.dropLast(1).joinToString(" > ")),
                            fontSize = 10.sp,
                            color = amoledText(Color(0xFF94A3B8)),
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                    }
                    BanglaTag(path.lastOrNull() ?: "")
                    Spacer(Modifier.width(2.dp))
                    // Jump to this topic's questions.
                    IconButton(
                        onClick = {
                            haptic.performLightTick(hapticsEnabled)
                            onOpenTopic(path)
                        },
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
        }
    }
}

// ═══════════════════ TODAY'S QUESTION BANK ═══════════════════

/**
 * "আজকের প্রশ্ন ব্যাংক" — reads & solves the questions of today's planned
 * topics straight from the planner. Each row shows the topic's read progress
 * and a one-tap practice exam; the header opens the full question bank and the
 * footer runs the Live test on today's topics.
 */
@Composable
private fun TodayQuestionBankCard(
    paths: List<List<String>>,
    progress: Map<List<String>, Pair<Int, Int>>,
    bank: String? = null,
    onSolveTopic: (List<String>) -> Unit,
    onLiveTest: () -> Unit,
    onOpenBank: () -> Unit
) {
    val haptic = LocalHapticFeedback.current
    val hapticsEnabled = LocalHapticsEnabled.current
    Card(
        modifier = Modifier.fillMaxWidth(),
        shape = RoundedCornerShape(20.dp),
        colors = CardDefaults.cardColors(containerColor = amoledSurface(Color.White)),
        elevation = CardDefaults.cardElevation(1.dp),
        border = androidx.compose.foundation.BorderStroke(
            1.dp, amoledAccent(Color(0xFF6366F1)).copy(alpha = 0.25f)
        )
    ) {
        Column(Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
            // ── Header: title + open-question-bank action ──
            Row(verticalAlignment = Alignment.CenterVertically) {
                Icon(Icons.Default.Quiz, null, tint = amoledAccent(Color(0xFF6366F1)), modifier = Modifier.size(20.dp))
                Spacer(Modifier.width(8.dp))
                Column(Modifier.weight(1f)) {
                    Text(
                        t("আজকের প্রশ্ন ব্যাংক"),
                        fontWeight = FontWeight.Bold,
                        fontSize = 15.sp,
                        color = amoledText(Color(0xFF1E293B))
                    )
                    Text(
                        t("আজকের টপিকের প্রশ্ন পড়ুন ও সমাধান করুন"),
                        fontSize = 11.sp,
                        color = amoledText(Color(0xFF64748B))
                    )
                }
                IconButton(onClick = {
                    haptic.performLightTick(hapticsEnabled)
                    onOpenBank()
                }, modifier = Modifier.size(34.dp)) {
                    Icon(
                        Icons.AutoMirrored.Filled.OpenInNew,
                        t("প্রশ্ন ব্যাংক"),
                        tint = amoledAccent(Color(0xFF6366F1)),
                        modifier = Modifier.size(18.dp)
                    )
                }
            }

            HorizontalDivider(color = amoledDivider(Color(0xFFE2E8F0)).copy(alpha = 0.6f))

            // ── Per-topic rows: read progress + one-tap practice ──
            paths.forEach { path ->
                val (qRead, qTotal) = progress[path] ?: (0 to 0)
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .clip(RoundedCornerShape(12.dp))
                        .background(amoledSurface(Color(0xFFF1F5F9)))
                        .clickable(enabled = qTotal > 0) {
                            haptic.performActionTick(hapticsEnabled)
                            onSolveTopic(path)
                        }
                        .padding(start = 12.dp, end = 6.dp, top = 8.dp, bottom = 8.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Column(Modifier.weight(1f)) {
                        Text(
                            path.lastOrNull() ?: "",
                            fontSize = 13.sp,
                            fontWeight = FontWeight.SemiBold,
                            color = amoledText(Color(0xFF334155)),
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                        Text(
                            if (qTotal > 0)
                                "${StudyPlanEngine.bn(qRead)}/${StudyPlanEngine.bn(qTotal)}${t(" টি প্রশ্ন পড়া")}"
                            else
                                t("প্রশ্ন পড়া"),
                            fontSize = 10.sp,
                            color = amoledText(Color(0xFF64748B))
                        )
                    }
                    Surface(
                        shape = RoundedCornerShape(8.dp),
                        color = if (qTotal > 0) amoledAccent(Color(0xFF6366F1))
                        else amoledAccent(Color(0xFF6366F1)).copy(alpha = 0.35f)
                    ) {
                        Row(
                            Modifier.padding(horizontal = 10.dp, vertical = 6.dp),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Text(
                                t("সমাধান"),
                                fontSize = 11.sp,
                                fontWeight = FontWeight.Bold,
                                color = Color.White
                            )
                            Spacer(Modifier.width(4.dp))
                            Icon(Icons.Default.FlashOn, null, tint = Color.White, modifier = Modifier.size(12.dp))
                        }
                    }
                }
            }

            // ── Footer: Live test covering all of today's topics ──
            OutlinedButton(
                onClick = {
                    haptic.performActionTick(hapticsEnabled)
                    onLiveTest()
                },
                modifier = Modifier.fillMaxWidth(),
                shape = RoundedCornerShape(10.dp),
                border = androidx.compose.foundation.BorderStroke(
                    1.dp, amoledAccent(Color(0xFF6366F1)).copy(alpha = 0.4f)
                ),
                colors = ButtonDefaults.outlinedButtonColors(
                    contentColor = amoledAccent(Color(0xFF6366F1))
                )
            ) {
                Icon(Icons.Default.FlashOn, null, modifier = Modifier.size(16.dp))
                Spacer(Modifier.width(6.dp))
                Text(t("আজকের বিষয়ে লাইভ পরীক্ষা (১০০)"), fontSize = 12.sp, fontWeight = FontWeight.Bold)
            }
        }
    }
}

// ═══════════════════ DAY ROW ═══════════════════

@Composable
private fun DayRow(
    day: StudyPlanDay,
    isEnglish: Boolean,
    today: String,
    completedPaths: Set<String>,
    readPaths: Set<String>,
    questionProgress: isr.offlineproject.bcsguru.model.QuestionTargetProgress? = null,
    onOpenQuestions: (List<String>) -> Unit = {}
) {
    val haptic = LocalHapticFeedback.current
    val hapticsEnabled = LocalHapticsEnabled.current
    val phaseColor = phaseColor(day.phase)
    val phaseLabel = t(day.phase.label)
    // Progress counts BOTH streams: the day's reading topics and its bank sets.
    val doneCount = day.completedItemCount(completedPaths, readPaths)
    val totalItems = day.allPaths.size
    // A non-revision day whose items are all finished (possibly now empty after
    // the plan anchored it as complete) counts as done.
    val allDone = if (day.isRevisionDay) false
        else (totalItems > 0 && doneCount >= totalItems) ||
             (totalItems == 0 && day.date <= today)
    val accent = if (day.isToday) amoledAccent(Color(0xFF6366F1)) else phaseColor
    var expanded by remember(day.dayNumber) { mutableStateOf(false) }

    Card(
        modifier = Modifier
            .fillMaxWidth()
            .then(
                if (day.isToday) Modifier.border(1.5.dp, amoledAccent(Color(0xFF6366F1)), RoundedCornerShape(18.dp)) else Modifier
            ),
        shape = RoundedCornerShape(18.dp),
        colors = CardDefaults.cardColors(
            containerColor = if (day.isToday) amoledSurface(Color(0xFFEEF2FF)) else amoledSurface(Color.White)
        ),
        elevation = CardDefaults.cardElevation(if (day.isToday) 2.dp else 1.dp)
    ) {
        Column(Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically
            ) {
                // Day number badge
                Box(
                    modifier = Modifier.size(38.dp).clip(CircleShape).background(accent.copy(alpha = 0.14f)),
                    contentAlignment = Alignment.Center
                ) {
                    Text(
                        StudyPlanEngine.bn(day.dayNumber),
                        fontWeight = FontWeight.Bold,
                        fontSize = 14.sp,
                        color = accent
                    )
                }
                Spacer(Modifier.width(12.dp))
                Column(Modifier.weight(1f)) {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Text(
                            if (isEnglish) enDate(day.date) else bnDate(day.date),
                            fontSize = 13.sp,
                            fontWeight = if (day.isToday) FontWeight.Bold else FontWeight.Medium,
                            color = amoledText(Color(0xFF334155))
                        )
                        if (day.isToday) {
                            Spacer(Modifier.width(6.dp))
                            Surface(shape = RoundedCornerShape(6.dp), color = amoledAccent(Color(0xFF6366F1)).copy(alpha = 0.16f)) {
                                Text(
                                    t("আজ"),
                                    modifier = Modifier.padding(horizontal = 6.dp, vertical = 2.dp),
                                    fontSize = 9.sp,
                                    fontWeight = FontWeight.Bold,
                                    color = amoledAccent(Color(0xFF6366F1))
                                )
                            }
                        }
                    }
                    Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                        Icon(phaseIcon(day.phase), null, tint = phaseColor, modifier = Modifier.size(13.dp))
                        Text(phaseLabel, fontSize = 11.sp, color = phaseColor, fontWeight = FontWeight.Medium)
                        if (day.isRevisionDay) {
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
                    }
                }
                // Right: status + stats
                Column(horizontalAlignment = Alignment.End) {
                    if (allDone) {
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            Icon(Icons.Default.CheckCircle, null, tint = amoledAccent(Color(0xFF10B981)), modifier = Modifier.size(15.dp))
                            Spacer(Modifier.width(4.dp))
                            Text(t("সম্পন্ন"), fontSize = 11.sp, fontWeight = FontWeight.Bold, color = amoledAccent(Color(0xFF10B981)))
                        }
                    } else if (doneCount > 0) {
                        Text(
                            "${StudyPlanEngine.bn(doneCount)}/${StudyPlanEngine.bn(day.topicCount)}",
                            fontSize = 11.sp,
                            fontWeight = FontWeight.Bold,
                            color = amoledAccent(Color(0xFFF59E0B))
                        )
                    }
                    // "বাকি N" chip on today's row: how many of today's items
                    // (topics + sets) are still unread (drives the auto-completion
                    // 90% rule).
                    if (day.isToday && !allDone && totalItems > doneCount) {
                        Surface(
                            shape = RoundedCornerShape(6.dp),
                            color = amoledAccent(Color(0xFFF59E0B)).copy(alpha = 0.14f)
                        ) {
                            Text(
                                "${StudyPlanEngine.bn(totalItems - doneCount)}${t(" বাকি")}",
                                modifier = Modifier.padding(horizontal = 6.dp, vertical = 2.dp),
                                fontSize = 9.sp,
                                fontWeight = FontWeight.Bold,
                                color = amoledAccent(Color(0xFFD97706))
                            )
                        }
                    }
                    Text(
                        if (day.isRevisionDay) t("রিভিশন দিন")
                        else {
                            val topics = "${StudyPlanEngine.bn(day.topicCount)}${t(" টি টপিক")}"
                            val sets = if (day.hasExamSets())
                                " · ${StudyPlanEngine.bn(day.examSetPaths.orEmpty().size)}${t("টি সেট")}" else ""
                            "$topics$sets · ${StudyPlanEngine.bn(day.questionTarget)}${t(" টি প্রশ্ন")}"
                        },
                        fontSize = 11.sp,
                        color = amoledText(Color(0xFF64748B))
                    )
                    // Live question counter: solved vs target, with the extra-credit
                    // badge when the user solved beyond today's plan target.
                    if (day.isToday && questionProgress != null && questionProgress.target > 0) {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(4.dp)
                        ) {
                            Icon(
                                Icons.Default.Quiz,
                                null,
                                tint = amoledAccent(Color(0xFF10B981)),
                                modifier = Modifier.size(11.dp)
                            )
                            Text(
                                "${StudyPlanEngine.bn(questionProgress.solved)}/${StudyPlanEngine.bn(questionProgress.target)}",
                                fontSize = 10.sp,
                                fontWeight = FontWeight.Bold,
                                color = if (questionProgress.solved >= questionProgress.target)
                                    amoledAccent(Color(0xFF10B981)) else amoledText(Color(0xFF94A3B8))
                            )
                            if (questionProgress.extra > 0) {
                                Surface(
                                    shape = RoundedCornerShape(6.dp),
                                    color = amoledSurface(Color(0xFFD1FAE5))
                                ) {
                                    Text(
                                        "🚀 +${StudyPlanEngine.bn(questionProgress.extra)}",
                                        modifier = Modifier.padding(horizontal = 5.dp, vertical = 1.dp),
                                        fontSize = 9.sp,
                                        fontWeight = FontWeight.Black,
                                        color = amoledText(Color(0xFF047857))
                                    )
                                }
                            }
                        }
                        // Split: how much came from exams vs Learning-mode reading.
                        if (questionProgress.practiced > 0 || questionProgress.read > 0) {
                            Text(
                                "${t("পরীক্ষা")} ${StudyPlanEngine.bn(questionProgress.practiced)} · ${t("পড়া")} ${StudyPlanEngine.bn(questionProgress.read)}",
                                fontSize = 9.sp,
                                color = amoledText(Color(0xFF94A3B8))
                            )
                        }
                    }
                }
            }

            if (expanded && totalItems > 0) {
                Spacer(Modifier.height(2.dp))
                HorizontalDivider(color = amoledSurface(Color(0xFFE2E8F0)))
                // Reading stream (syllabus topics) then practice stream (bank
                // sets) — sets carry a small "পরীক্ষা সেট" chip so both streams
                // read clearly at a glance.
                val allItems: List<Pair<List<String>, Boolean>> =
                    day.topicPaths.orEmpty().map { it to false } +
                        day.examSetPaths.orEmpty().map { it to true }
                allItems.forEach { (path, isSet) ->
                    val key = path.joinToString(" > ")
                    val isDone = completedPaths.contains(key) || readPaths.contains(key)
                    Row(
                        modifier = Modifier.fillMaxWidth().padding(top = 6.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Icon(
                            when {
                                isDone -> Icons.Default.CheckCircle
                                isSet -> Icons.Default.FlashOn
                                else -> Icons.Default.PlayCircle
                            },
                            null,
                            tint = if (isDone) amoledAccent(Color(0xFF10B981))
                            else if (isSet) amoledAccent(Color(0xFF6366F1)) else amoledAccent(Color(0xFF94A3B8)),
                            modifier = Modifier.size(16.dp)
                        )
                        Spacer(Modifier.width(8.dp))
                        Column(Modifier.weight(1f)) {
                            Row(verticalAlignment = Alignment.CenterVertically) {
                                Text(
                                    path.lastOrNull() ?: "",
                                    fontSize = 12.sp,
                                    color = if (isDone) amoledText(Color(0xFF94A3B8)) else amoledText(Color(0xFF334155)),
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis,
                                    modifier = Modifier.weight(1f, fill = false)
                                )
                                if (isSet) {
                                    Spacer(Modifier.width(6.dp))
                                    Surface(
                                        shape = RoundedCornerShape(6.dp),
                                        color = amoledAccent(Color(0xFF6366F1)).copy(alpha = 0.14f)
                                    ) {
                                        Text(
                                            t("পরীক্ষা সেট"),
                                            modifier = Modifier.padding(horizontal = 5.dp, vertical = 1.dp),
                                            fontSize = 8.sp,
                                            fontWeight = FontWeight.Bold,
                                            color = amoledAccent(Color(0xFF6366F1))
                                        )
                                    }
                                }
                            }
                            if (isSet) {
                                Text(
                                    t("কুইজ ব্যাংক অনুশীলন"),
                                    fontSize = 9.sp,
                                    color = amoledText(Color(0xFFCBD5E1)),
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis
                                )
                            } else if (path.size > 2) {
                                Text(
                                    path.dropLast(1).drop(1).joinToString(" > "),
                                    fontSize = 9.sp,
                                    color = amoledText(Color(0xFFCBD5E1)),
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis
                                )
                            }
                        }
                        BanglaTag(path.lastOrNull() ?: "")
                        Spacer(Modifier.width(2.dp))
                        // Jump to this item's questions (syllabus/smart-study).
                        IconButton(
                            onClick = {
                                haptic.performLightTick(hapticsEnabled)
                                onOpenQuestions(path)
                            },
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
            }

            // Tap target
            val interactionSource = remember { MutableInteractionSource() }
            Box(
                Modifier
                    .fillMaxWidth()
                    .clip(RoundedCornerShape(10.dp))
                    .clickable(interactionSource = interactionSource, indication = null) {
                        haptic.performLightTick(hapticsEnabled)
                        expanded = !expanded
                    }
                    .padding(top = 2.dp),
                contentAlignment = Alignment.Center
            ) {
                Text(
                    if (expanded) t("সংক্ষিপ্ত করুন") else t("বিস্তারিত দেখুন"),
                    fontSize = 10.sp,
                    color = amoledAccent(Color(0xFF6366F1)),
                    fontWeight = FontWeight.Medium
                )
            }

            // Days auto-complete now (read ≥90% of the day's questions or pass a
            // Live exam with ≥95%) — there is no manual "mark day complete"
            // button anymore.
        }
    }
}
