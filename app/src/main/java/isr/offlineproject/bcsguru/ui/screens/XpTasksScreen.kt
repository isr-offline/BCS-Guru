package isr.offlineproject.bcsguru.ui.screens

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.*
import androidx.compose.material.icons.filled.CheckCircle
import androidx.compose.material.icons.filled.EmojiEvents
import androidx.compose.material.icons.filled.Flag
import androidx.compose.material.icons.filled.Info
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import isr.offlineproject.bcsguru.viewmodel.MainScreen
import isr.offlineproject.bcsguru.viewmodel.QuestionViewModel
import isr.offlineproject.bcsguru.viewmodel.XpTask
import isr.offlineproject.bcsguru.ui.theme.t
import isr.offlineproject.bcsguru.ui.theme.amoledAccent
import isr.offlineproject.bcsguru.ui.theme.amoledSurface
import isr.offlineproject.bcsguru.ui.theme.amoledText

/** Category order shown on the challenge screen (others are hidden). */
private val categoryOrder = listOf("daily", "streak", "xp", "global", "subject", "score", "exam", "dose", "accuracy")

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun XpTasksScreen(viewModel: QuestionViewModel) {
    val uiState by viewModel.uiState.collectAsState()
    // Recompute whenever any progress-affecting state changes, so tasks update
    // live after exams, reads, doses and plan-day completions.
    val tasks = remember(uiState) { viewModel.getXpTasks() }
    val completedCount = tasks.count { it.current >= it.target }
    val totalTasks = tasks.size
    val xpEarned = tasks.filter { it.current >= it.target }.sumOf { it.rewardXp }
    val nextTask = tasks.firstOrNull { it.current < it.target }
    val grouped = categoryOrder.mapNotNull { cat ->
        val list = tasks.filter { it.category == cat }
        if (list.isEmpty()) null else cat to list
    }

    Scaffold(
        topBar = {
            TopAppBar(
                title = { Text(t("টাস্ক চ্যালেঞ্জ"), fontWeight = FontWeight.Bold) },
                navigationIcon = {
                    IconButton(onClick = { viewModel.navigateTo(MainScreen.HOME) }) {
                        Icon(Icons.AutoMirrored.Filled.ArrowBack, null)
                    }
                },
                colors = TopAppBarDefaults.topAppBarColors(
                    containerColor = MaterialTheme.colorScheme.surface,
                    titleContentColor = MaterialTheme.colorScheme.onSurface
                )
            )
        }
    ) { padding ->
        LazyColumn(
            modifier = Modifier.padding(padding),
            contentPadding = PaddingValues(bottom = 24.dp)
        ) {
            item { ProgressHeader(completedCount, totalTasks, xpEarned, nextTask) }
            item { ChallengeBanner() }
            grouped.forEach { (cat, list) ->
                item { CategoryHeader(cat, list) }
                items(list, key = { it.key }) { task ->
                    XpTaskItem(task)
                }
            }
        }
    }
}

@Composable
private fun ProgressHeader(completed: Int, total: Int, xpEarned: Int, next: XpTask?) {
    Card(
        modifier = Modifier
            .fillMaxWidth()
            .padding(16.dp),
        shape = RoundedCornerShape(24.dp),
        colors = CardDefaults.cardColors(containerColor = Color.Transparent)
    ) {
        Box(
            Modifier
                .fillMaxWidth()
                .background(
                    Brush.linearGradient(listOf(Color(0xFF4338CA), Color(0xFF7C3AED), Color(0xFFA855F7)))
                )
                .padding(20.dp)
        ) {
            Column {
                Text(
                    t("আপনার অগ্রগতি"),
                    color = Color.White.copy(alpha = 0.85f),
                    fontSize = 13.sp,
                    fontWeight = FontWeight.SemiBold
                )
                Spacer(Modifier.height(4.dp))
                Row(verticalAlignment = Alignment.Bottom) {
                    Text("$completed", fontSize = 40.sp, fontWeight = FontWeight.Black, color = Color.White)
                    Text("/$total", fontSize = 18.sp, color = Color.White.copy(alpha = 0.7f), modifier = Modifier.padding(bottom = 6.dp))
                    Spacer(Modifier.weight(1f))
                    Column(horizontalAlignment = Alignment.End) {
                        Text(t("টাস্ক থেকে মোট XP"), fontSize = 11.sp, color = Color.White.copy(alpha = 0.7f))
                        Text("+$xpEarned XP", fontSize = 22.sp, fontWeight = FontWeight.Black, color = Color(0xFFFDE68A))
                    }
                }
                Spacer(Modifier.height(10.dp))
                LinearProgressIndicator(
                    progress = { if (total > 0) completed / total.toFloat() else 0f },
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(8.dp),
                    color = Color.White,
                    trackColor = Color.White.copy(alpha = 0.25f),
                    strokeCap = StrokeCap.Round
                )
                if (next != null) {
                    Spacer(Modifier.height(14.dp))
                    Surface(
                        color = Color.White.copy(alpha = 0.12f),
                        shape = RoundedCornerShape(12.dp)
                    ) {
                        Row(
                            Modifier.padding(horizontal = 12.dp, vertical = 8.dp),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Icon(Icons.Default.Flag, null, tint = Color(0xFFFDE68A), modifier = Modifier.size(16.dp))
                            Spacer(Modifier.width(8.dp))
                            Text(
                                "${t("পরবর্তী টার্গেট")}: ${next.title}",
                                color = Color.White,
                                fontSize = 12.sp,
                                fontWeight = FontWeight.SemiBold
                            )
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun ChallengeBanner() {
    Surface(
        modifier = Modifier
            .fillMaxWidth()
            .padding(horizontal = 16.dp),
        color = amoledSurface(Color(0xFFF0F9FF)),
        shape = RoundedCornerShape(14.dp),
        border = BorderStroke(1.dp, amoledAccent(Color(0xFF38BDF8)))
    ) {
        Row(Modifier.padding(12.dp), verticalAlignment = Alignment.CenterVertically) {
            Icon(Icons.Default.Info, null, tint = amoledAccent(Color(0xFF0284C7)), modifier = Modifier.size(18.dp))
            Spacer(Modifier.width(10.dp))
            Text(
                t("প্রতিটি টাস্ক সম্পন্ন করলে সাথে সাথে XP পাবেন। ⭐ চিহ্নিত মাইলস্টোন টাস্কে থাকবে বিশেষ কনফেত্তি উদযাপন!"),
                fontSize = 12.sp,
                color = amoledText(Color(0xFF0C4A6E))
            )
        }
    }
}

@Composable
private fun CategoryHeader(category: String, tasks: List<XpTask>) {
    val done = tasks.count { it.current >= it.target }
    val label = t(
        when (category) {
            "daily" -> "দৈনিক লক্ষ্য"
            "streak" -> "স্ট্রিক"
            "xp" -> "এক্সপি"
            "global" -> "প্রশ্ন সমাধান"
            "subject" -> "বিষয় দক্ষতা"
            "score" -> "স্কোর"
            "exam" -> "পরীক্ষা"
            "dose" -> "ডোজ"
            else -> "নির্ভুলতা"
        }
    )
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .padding(start = 16.dp, end = 16.dp, top = 20.dp, bottom = 8.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        Text(
            label,
            fontWeight = FontWeight.Black,
            fontSize = 16.sp,
            color = amoledText(Color(0xFF1E293B))
        )
        Spacer(Modifier.weight(1f))
        Text(
            "$done/${tasks.size}",
            fontSize = 12.sp,
            fontWeight = FontWeight.SemiBold,
            color = MaterialTheme.colorScheme.primary
        )
    }
}

@Composable
fun XpTaskItem(task: XpTask) {
    val isCompleted = task.current >= task.target
    val progress = (task.current.toFloat() / task.target.toFloat()).coerceIn(0f, 1f)

    Card(
        modifier = Modifier
            .fillMaxWidth()
            .padding(horizontal = 16.dp),
        shape = RoundedCornerShape(16.dp),
        colors = CardDefaults.cardColors(
            containerColor = if (isCompleted) amoledSurface(Color(0xFFF0FDF4)) else MaterialTheme.colorScheme.surface
        ),
        elevation = CardDefaults.cardElevation(if (isCompleted) 0.dp else 1.dp),
        border = if (isCompleted) BorderStroke(1.dp, amoledAccent(Color(0xFFBBF7D0))) else null
    ) {
        Row(Modifier.padding(14.dp), verticalAlignment = Alignment.CenterVertically) {
            // Leading badge: check (done), trophy (⭐ milestone), number otherwise
            Surface(
                modifier = Modifier.size(40.dp),
                shape = CircleShape,
                color = when {
                    isCompleted -> amoledSurface(Color(0xFFDCFCE7))
                    task.isMilestone -> amoledSurface(Color(0xFFFEF9C3))
                    else -> amoledSurface(Color(0xFFF1F5F9))
                }
            ) {
                Box(contentAlignment = Alignment.Center) {
                    when {
                        isCompleted -> Icon(Icons.Default.CheckCircle, null, tint = amoledText(Color(0xFF16A34A)), modifier = Modifier.size(22.dp))
                        task.isMilestone -> Icon(Icons.Default.EmojiEvents, null, tint = amoledText(Color(0xFFCA8A04)), modifier = Modifier.size(20.dp))
                        else -> Text("${task.id}", fontWeight = FontWeight.Bold, color = Color.Gray, fontSize = 13.sp)
                    }
                }
            }
            Spacer(Modifier.width(14.dp))
            Column(Modifier.weight(1f)) {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Text(
                        task.title,
                        fontWeight = FontWeight.Bold,
                        color = if (isCompleted) amoledText(Color(0xFF16A34A)) else amoledText(Color(0xFF1E293B)),
                        fontSize = 14.sp,
                        modifier = Modifier.weight(1f, fill = false)
                    )
                    if (task.isMilestone && !isCompleted) {
                        Spacer(Modifier.width(6.dp))
                        Text("⭐", fontSize = 13.sp)
                    }
                    if (task.tier.isNotEmpty() && !isCompleted) {
                        Spacer(Modifier.width(6.dp))
                        TierChip(task.tier)
                    }
                }
                Spacer(Modifier.height(2.dp))
                Text(task.description, fontSize = 12.sp, color = Color.Gray)
                if (isCompleted) {
                    Spacer(Modifier.height(6.dp))
                    Text(
                        if (task.rewardXp > 0) "${t("সম্পন্ন")} · +${task.rewardXp} XP" else t("সম্পন্ন"),
                        fontSize = 11.sp,
                        fontWeight = FontWeight.Bold,
                        color = amoledText(Color(0xFF16A34A))
                    )
                } else {
                    Spacer(Modifier.height(8.dp))
                    LinearProgressIndicator(
                        progress = { progress },
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(4.dp),
                        color = amoledAccent(Color(0xFF6366F1)),
                        trackColor = amoledSurface(Color(0xFFF1F5F9)),
                        strokeCap = StrokeCap.Round
                    )
                    Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                        Text("${task.current}/${task.target}", fontSize = 10.sp, color = Color.Gray)
                        if (task.rewardXp > 0) {
                            Text(
                                "+${task.rewardXp} XP",
                                fontSize = 10.sp,
                                fontWeight = FontWeight.Bold,
                                color = amoledAccent(Color(0xFF6366F1))
                            )
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun TierChip(tier: String) {
    val bg = when (tier) {
        "Beginner" -> Color(0xFFDCFCE7)
        "Intermediate" -> Color(0xFFDBEAFE)
        "Advanced" -> Color(0xFFEDE9FE)
        "Expert" -> Color(0xFFFFEDD5)
        else -> Color(0xFFFFE4E6)
    }
    val fg = when (tier) {
        "Beginner" -> Color(0xFF15803D)
        "Intermediate" -> Color(0xFF1D4ED8)
        "Advanced" -> Color(0xFF6D28D9)
        "Expert" -> Color(0xFFC2410C)
        else -> Color(0xFFBE123C)
    }
    Surface(color = bg, shape = RoundedCornerShape(6.dp)) {
        Text(
            tier,
            modifier = Modifier.padding(horizontal = 6.dp, vertical = 2.dp),
            fontSize = 9.sp,
            fontWeight = FontWeight.Bold,
            color = fg
        )
    }
}
