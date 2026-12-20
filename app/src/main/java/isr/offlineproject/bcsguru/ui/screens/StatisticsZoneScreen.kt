package isr.offlineproject.bcsguru.ui.screens

import androidx.compose.animation.*
import androidx.compose.foundation.*
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.BorderStroke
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
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import isr.offlineproject.bcsguru.ui.theme.t
import isr.offlineproject.bcsguru.viewmodel.MainScreen
import isr.offlineproject.bcsguru.viewmodel.QuestionViewModel
import isr.offlineproject.bcsguru.ui.theme.amoledAccent
import isr.offlineproject.bcsguru.ui.theme.amoledSurface
import isr.offlineproject.bcsguru.ui.theme.amoledText

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun StatisticsZoneScreen(viewModel: QuestionViewModel) {
    val uiState by viewModel.uiState.collectAsState()
    val stats by viewModel.statisticsState.collectAsState()
    
    // Data now comes from stats object, no main thread calculation
    val levelName = stats?.levelInfo?.first ?: "Loading"
    val xp = stats?.levelInfo?.second ?: 0
    val progress = stats?.levelInfo?.third ?: 0f
    val weeklyActivity = stats?.weeklyActivity ?: List(7) { 0 }
    val levelThresholds = stats?.levelThresholds ?: emptyList()

    Scaffold(
        topBar = {
            TopAppBar(
                title = { Text(t("পরিসংখ্যান জোন"), fontWeight = FontWeight.Bold) },
                navigationIcon = {
                    IconButton(onClick = { viewModel.navigateTo(MainScreen.HOME) }) {
                        Icon(Icons.AutoMirrored.Filled.ArrowBack, "Back")
                    }
                },
                colors = TopAppBarDefaults.topAppBarColors(containerColor = MaterialTheme.colorScheme.surfaceContainerLow)
            )
        }
    ) { padding ->
        val currentStats = stats
        if (currentStats == null) {
            Box(Modifier.fillMaxSize().padding(padding), contentAlignment = Alignment.Center) {
                Column(horizontalAlignment = Alignment.CenterHorizontally) {
                    CircularProgressIndicator(color = amoledAccent(Color(0xFF6366F1)))
                    Spacer(Modifier.height(16.dp))
                    Text(t("পরিসংখ্যান তৈরি করা হচ্ছে..."), color = Color.Gray)
                }
            }
        } else {
            LazyColumn(
                modifier = Modifier
                    .padding(padding)
                    .fillMaxSize()
                    .background(amoledSurface(Color(0xFFF8FAFC))),
                contentPadding = PaddingValues(16.dp),
                verticalArrangement = Arrangement.spacedBy(20.dp)
            ) {
                // 0. Level Progress
                item {
                    LevelProgressCard(levelName, xp, progress)
                }

                // 0b. Level Roadmap (Introduction Cards)
                item {
                    Text(t("লেভেল রোডম্যাপ"), fontWeight = FontWeight.ExtraBold, fontSize = 20.sp, color = amoledText(Color(0xFF1E293B)))
                }
                
                item {
                    val levels = levelThresholds
                    LazyRow(
                        horizontalArrangement = Arrangement.spacedBy(16.dp),
                        contentPadding = PaddingValues(bottom = 12.dp)
                    ) {
                        items(levels) { level ->
                            LevelIntroCard(level)
                        }
                    }
                }

                // 0c. 100 Task Challenge Promo
                item {
                    Card(
                        onClick = { viewModel.navigateTo(MainScreen.XP_TASKS) },
                        modifier = Modifier.fillMaxWidth(),
                        shape = RoundedCornerShape(24.dp),
                        colors = CardDefaults.cardColors(containerColor = amoledAccent(Color(0xFF6366F1)).copy(alpha = 0.1f)),
                        border = BorderStroke(1.dp, amoledAccent(Color(0xFF6366F1)).copy(alpha = 0.3f))
                    ) {
                        Row(
                            modifier = Modifier.padding(20.dp),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Surface(
                                modifier = Modifier.size(48.dp),
                                shape = CircleShape,
                                color = amoledAccent(Color(0xFF6366F1))
                            ) {
                                Box(contentAlignment = Alignment.Center) {
                                    Icon(Icons.Default.MilitaryTech, null, tint = Color.White)
                                }
                            }
                            Spacer(Modifier.width(16.dp))
                            Column(Modifier.weight(1f)) {
                                Text(t("১০০ টাস্ক চ্যালেঞ্জ"), fontWeight = FontWeight.ExtraBold, fontSize = 16.sp, color = amoledText(Color(0xFF1E293B)))
                                Text(t("আপনার এক্সপি বাড়াতে ১০০টি মাইলফলক সম্পন্ন করুন"), fontSize = 12.sp, color = Color.Gray)
                            }
                            Icon(Icons.Default.ChevronRight, null, tint = Color.Gray)
                        }
                    }
                }

                // 1. Overview Dashboard
                item {
                    Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
                        Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(12.dp)) {
                            StatsOverviewCard(
                                t("সাফল্যের হার"), 
                                "${currentStats.overallAccuracy}%", 
                                Icons.AutoMirrored.Filled.TrendingUp, 
                                amoledAccent(Color(0xFF10B981)), 
                                Modifier.weight(1f)
                            )
                            StatsOverviewCard(
                                t("স্ট্রিক"), 
                                "${currentStats.streak}" + t(" দিন"), 
                                Icons.Default.Whatshot, 
                                amoledAccent(Color(0xFFF97316)), 
                                Modifier.weight(1f)
                            )
                        }
                        Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(12.dp)) {
                            StatsOverviewCard(
                                t("গড় সময়"), 
                                "${currentStats.averageTime}" + t(" সে./প্রশ্ন"), 
                                Icons.Default.Timer, 
                                amoledAccent(Color(0xFF6366F1)), 
                                Modifier.weight(1f)
                            )
                            StatsOverviewCard(
                                t("সেরা স্কোর"), 
                                if (currentStats.bestScore % 1.0 == 0.0) currentStats.bestScore.toInt().toString() else "%.1f".format(currentStats.bestScore), 
                                Icons.Default.EmojiEvents, 
                                amoledAccent(Color(0xFFF59E0B)), 
                                Modifier.weight(1f)
                            )
                        }
                    }
                }

                // 2. Last Exam Insight
                uiState.examHistory.lastOrNull()?.let { result ->
                    item {
                        InsightCard(result)
                    }
                }

                // 3. Performance Trend
                item {
                    StatCard(t("পারফরম্যান্স ট্রেন্ড (শেষ ১০ পরীক্ষা)")) {
                        TrendChart(currentStats.performanceTrend)
                    }
                }

                // 3b. Weekly Activity
                item {
                    StatCard(t("সাপ্তাহিক এক্টিভিটি (শেষ ৭ দিন)")) {
                        WeeklyActivityChart(weeklyActivity)
                    }
                }

                // 4. Strength & Weakness
                item {
                    val strongest = currentStats.subjectStats.firstOrNull()?.subject
                    val weakest = currentStats.subjectStats.lastOrNull()?.subject
                    Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(12.dp)) {
                        AnalysisCard(
                            t("সবচেয়ে সবল বিষয়"), 
                            strongest ?: t("শুরু করুন"), 
                            Icons.Default.CheckCircle, 
                            amoledAccent(Color(0xFF10B981)), 
                            Modifier.weight(1f)
                        )
                        AnalysisCard(
                            t("দুর্বল বিষয়"), 
                            weakest ?: t("শুরু করুন"), 
                            Icons.Default.Warning, 
                            amoledAccent(Color(0xFFEF4444)), 
                            Modifier.weight(1f)
                        )
                    }
                }

                // 5. Top Weak Topics
                if (currentStats.weakAreas.isNotEmpty()) {
                    item {
                        StatCard(t("বেশি ভুল করা টপিক (Top 3)")) {
                            Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
                                currentStats.weakAreas.take(3).forEach { info ->
                                    Row(verticalAlignment = Alignment.CenterVertically) {
                                        Icon(Icons.Default.Circle, null, tint = amoledText(Color(0xFFEF4444)), modifier = Modifier.size(8.dp))
                                        Spacer(Modifier.width(12.dp))
                                        Text(info.topic, modifier = Modifier.weight(1f), fontSize = 14.sp, fontWeight = FontWeight.Medium)
                                        Text("${info.errorCount}" + t("টি ভুল"), fontSize = 12.sp, color = Color.Gray)
                                    }
                                }
                                
                                Spacer(Modifier.height(8.dp))
                                
                                Button(
                                    onClick = { viewModel.navigateTo(MainScreen.WEAK_AREA_ANALYSIS) },
                                    modifier = Modifier.fillMaxWidth(),
                                    shape = RoundedCornerShape(12.dp),
                                    colors = ButtonDefaults.buttonColors(containerColor = amoledSurface(Color(0xFFF8FAFC)), contentColor = amoledAccent(Color(0xFF6366F1))),
                                    border = BorderStroke(1.dp, amoledAccent(Color(0xFF6366F1)).copy(alpha = 0.3f)),
                                    contentPadding = PaddingValues(0.dp)
                                ) {
                                    Text(t("বিস্তারিত দেখুন"), fontSize = 13.sp, fontWeight = FontWeight.Bold)
                                    Spacer(Modifier.width(8.dp))
                                    Icon(Icons.Default.ChevronRight, null, modifier = Modifier.size(16.dp))
                                }
                            }
                        }
                    }
                }

                // 6. Question Coverage
                item {
                    StatCard(t("প্রশ্ন ব্যাংক কভারেজ")) {
                        Column {
                            val pct = if (currentStats.questionCoverage.second > 0) (currentStats.questionCoverage.first * 100 / currentStats.questionCoverage.second) else 0
                            Text("${currentStats.questionCoverage.first}" + t("টি প্রশ্ন ইতিমধ্যে সমাধান করেছেন (মোট ") + "${currentStats.questionCoverage.second}" + t("টি থেকে)"), fontSize = 13.sp, color = Color.Gray)
                            Spacer(Modifier.height(12.dp))
                            LinearProgressIndicator(
                                progress = { pct / 100f },
                                modifier = Modifier.fillMaxWidth().height(10.dp).clip(CircleShape),
                                color = amoledAccent(Color(0xFF6366F1)),
                                trackColor = amoledSurface(Color(0xFFE2E8F0))
                            )
                            Row(Modifier.fillMaxWidth().padding(top = 4.dp), horizontalArrangement = Arrangement.End) {
                                Text("$pct%", fontWeight = FontWeight.Bold, color = amoledText(Color(0xFF6366F1)))}
                        }
                    }
                }

                // 7. Mode Distribution
                item {
                    StatCard(t("পরীক্ষার মোড ডিস্ট্রিবিউশন")) {
                        val modeStats = viewModel.getModeStats()
                        Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceAround) {
                            ModeStatItem("Practice", modeStats["Practice"] ?: 0, amoledAccent(Color(0xFF3B82F6)))
                            ModeStatItem("Exam", modeStats["Exam"] ?: 0, amoledAccent(Color(0xFF8B5CF6)))
                            ModeStatItem("Real BCS", modeStats.filterKeys { it.contains("Real") }.values.sum(), amoledAccent(Color(0xFFE11D48)))
                        }
                    }
                }

                // 8. Subject-wise Analysis
                item {
                    Text(t("বিষয়ভিত্তিক সঠিকতা"), fontWeight = FontWeight.ExtraBold, fontSize = 20.sp, color = amoledText(Color(0xFF1E293B)))
                }

                currentStats.subjectStats.forEach { stat ->
                    item {
                        SubjectStatRow(stat.subject, stat.correct, stat.total)
                    }
                }
            }
        }
    }
}

@Composable
fun InsightCard(result: isr.offlineproject.bcsguru.model.QuizResult) {
    val accuracy = (result.score * 100 / result.total).toInt()
    Card(
        modifier = Modifier.fillMaxWidth(),
        shape = RoundedCornerShape(20.dp),
        colors = CardDefaults.cardColors(containerColor = amoledAccent(Color(0xFF6366F1))),
    ) {
        Row(Modifier.padding(20.dp), verticalAlignment = Alignment.CenterVertically) {
            Column(Modifier.weight(1f)) {
                Text(t("শেষ পরীক্ষার ইনসাইট"), color = Color.White.copy(0.8f), fontSize = 12.sp)
                Spacer(Modifier.height(4.dp))
                Text(
                    if (accuracy >= 80) t("দুর্দান্ত পারফরম্যান্স!") else if (accuracy >= 50) t("ভাল হচ্ছে, চালিয়ে যান") else t("আরো অনুশীলনের প্রয়োজন"),
                    color = Color.White,
                    fontWeight = FontWeight.Bold,
                    fontSize = 16.sp
                )
            }
            Surface(
                color = Color.White.copy(0.2f),
                shape = CircleShape
            ) {
                Text(
                    "$accuracy%",
                    modifier = Modifier.padding(horizontal = 12.dp, vertical = 6.dp),
                    color = Color.White,
                    fontWeight = FontWeight.Black
                )
            }
        }
    }
}

@Composable
fun StatsOverviewCard(label: String, value: String, icon: ImageVector, color: Color, modifier: Modifier = Modifier) {
    Card(
        modifier = modifier,
        shape = RoundedCornerShape(20.dp),
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceContainerLow),
        elevation = CardDefaults.cardElevation(2.dp)
    ) {
        Column(Modifier.padding(16.dp)) {
            Icon(icon, null, tint = color, modifier = Modifier.size(24.dp))
            Spacer(Modifier.height(12.dp))
            Text(label, fontSize = 12.sp, color = Color.Gray)
            Text(value, fontSize = 20.sp, fontWeight = FontWeight.Black, color = amoledText(Color(0xFF1E293B)))
        }
    }
}

@Composable
fun StatCard(title: String, content: @Composable ColumnScope.() -> Unit) {
    Card(
        modifier = Modifier.fillMaxWidth(),
        shape = RoundedCornerShape(20.dp),
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceContainerLow),
        elevation = CardDefaults.cardElevation(2.dp)
    ) {
        Column(Modifier.padding(20.dp)) {
            Text(title, fontWeight = FontWeight.Bold, fontSize = 16.sp, color = amoledText(Color(0xFF1E293B)))
            Spacer(Modifier.height(20.dp))
            content()
        }
    }
}

@Composable
fun TrendChart(data: List<Double>) {
    Row(
        Modifier
            .height(120.dp)
            .fillMaxWidth(),
        horizontalArrangement = Arrangement.spacedBy(8.dp),
        verticalAlignment = Alignment.Bottom
    ) {
        if (data.isEmpty()) {
            Box(Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
                Text(t("এখনো পর্যাপ্ত তথ্য নেই"), color = Color.LightGray, fontSize = 12.sp)
            }
        } else {
            data.forEachIndexed { index, value ->
                val heightFactor = (value / 100f).toFloat().coerceIn(0.1f, 1f)
                Box(
                    Modifier
                        .weight(1f)
                        .fillMaxHeight(heightFactor)
                        .background(
                            Brush.verticalGradient(
                                listOf(amoledAccent(Color(0xFF6366F1)), amoledAccent(Color(0xFF818CF8)).copy(alpha = 0.5f))
                            ),
                            RoundedCornerShape(topStart = 6.dp, topEnd = 6.dp)
                        )
                )
            }
        }
    }
}

@Composable
fun AnalysisCard(label: String, value: String, icon: ImageVector, color: Color, modifier: Modifier = Modifier) {
    Card(
        modifier = modifier,
        shape = RoundedCornerShape(20.dp),
        colors = CardDefaults.cardColors(containerColor = color.copy(alpha = 0.1f)),
        elevation = CardDefaults.cardElevation(0.dp)
    ) {
        Column(Modifier.padding(16.dp)) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                Icon(icon, null, tint = color, modifier = Modifier.size(16.dp))
                Spacer(Modifier.width(8.dp))
                Text(label, fontSize = 11.sp, color = color, fontWeight = FontWeight.Bold)
            }
            Spacer(Modifier.height(8.dp))
            Text(value, fontSize = 14.sp, fontWeight = FontWeight.ExtraBold, color = amoledText(Color(0xFF1E293B)))
        }
    }
}

@Composable
fun ModeStatItem(label: String, count: Int, color: Color) {
    Column(horizontalAlignment = Alignment.CenterHorizontally) {
        Box(
            modifier = Modifier
                .size(48.dp)
                .background(color.copy(alpha = 0.1f), CircleShape),
            contentAlignment = Alignment.Center
        ) {
            Text("$count", fontWeight = FontWeight.Black, color = color)
        }
        Spacer(Modifier.height(4.dp))
        Text(label, fontSize = 10.sp, color = Color.Gray)
    }
}

@Composable
fun SubjectStatRow(subject: String, correct: Double, total: Int) {
    val accuracy = if (total > 0) (correct * 100 / total).toInt() else 0
    val scoreDisplay = if (correct % 1.0 == 0.0) correct.toInt().toString() else "%.1f".format(correct)

    Card(
        modifier = Modifier.fillMaxWidth(),
        shape = RoundedCornerShape(16.dp),
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceContainerLow),
        border = BorderStroke(1.dp, amoledSurface(Color(0xFFE2E8F0)))
    ) {
        Column(Modifier.padding(16.dp)) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                Text(subject, fontWeight = FontWeight.Bold, modifier = Modifier.weight(1f), fontSize = 14.sp)
                Text("$accuracy%", color = if (accuracy > 70) amoledText(Color(0xFF10B981)) else amoledAccent(Color(0xFFEF4444)), fontWeight = FontWeight.Black)
            }
            Spacer(Modifier.height(8.dp))
            LinearProgressIndicator(
                progress = { accuracy / 100f },
                modifier = Modifier.fillMaxWidth().height(8.dp).clip(CircleShape),
                color = if (accuracy > 70) amoledAccent(Color(0xFF10B981)) else amoledAccent(Color(0xFF6366F1)),
                trackColor = amoledSurface(Color(0xFFF1F5F9))
            )
            Text("$scoreDisplay/$total" + t(" প্রশ্ন সঠিক"), fontSize = 11.sp, color = Color.Gray, modifier = Modifier.padding(top = 4.dp))
        }
    }
}

@Composable
fun LevelProgressCard(levelName: String, xp: Int, progress: Float) {
    Card(
        modifier = Modifier.fillMaxWidth(),
        shape = RoundedCornerShape(20.dp),
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceContainerLow),
        elevation = CardDefaults.cardElevation(4.dp)
    ) {
        Box(
            modifier = Modifier
                .background(
                    Brush.linearGradient(
                        colors = listOf(amoledAccent(Color(0xFF6366F1)), amoledAccent(Color(0xFF8B5CF6)))
                    )
                )
                .padding(20.dp)
        ) {
            Column {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Icon(
                        Icons.Default.MilitaryTech, 
                        null, 
                        tint = amoledAccent(Color(0xFFFFD700)), 
                        modifier = Modifier.size(32.dp)
                    )
                    Spacer(Modifier.width(12.dp))
                    Column {
                        Text(t("বর্তমান লেভেল"), color = Color.White.copy(0.7f), fontSize = 12.sp)
                        Text(levelName, color = Color.White, fontWeight = FontWeight.Black, fontSize = 20.sp)
                    }
                    Spacer(Modifier.weight(1f))
                    Text("$xp XP", color = Color.White, fontWeight = FontWeight.Bold)
                }
                Spacer(Modifier.height(16.dp))
                LinearProgressIndicator(
                    progress = { progress },
                    modifier = Modifier.fillMaxWidth().height(8.dp).clip(CircleShape),
                    color = amoledAccent(Color(0xFFFFD700)),
                    trackColor = Color.White.copy(0.2f)
                )
                Spacer(Modifier.height(8.dp))
                Text(
                    t("পরবর্তী লেভেলে যেতে আরো এক্সপি অর্জন করুন!"), 
                    color = Color.White.copy(0.8f), 
                    fontSize = 11.sp,
                    modifier = Modifier.fillMaxWidth()
                )
            }
        }
    }
}

@Composable
fun WeeklyActivityChart(data: List<Int>) {
    val max = data.maxOrNull() ?: 1
    Row(
        modifier = Modifier
            .height(150.dp)
            .fillMaxWidth(),
        horizontalArrangement = Arrangement.spacedBy(12.dp),
        verticalAlignment = Alignment.Bottom
    ) {
        data.forEachIndexed { index, value ->
            val heightFraction = if (max > 0) (value.toFloat() / max) else 0f
            val adjustedFraction = heightFraction.coerceAtLeast(0.05f)

            Column(
                modifier = Modifier.weight(1f),
                horizontalAlignment = Alignment.CenterHorizontally,
                verticalArrangement = Arrangement.Bottom
            ) {
                if (value > 0) {
                    Text(
                        text = "$value",
                        style = MaterialTheme.typography.labelSmall,
                        color = Color.Gray,
                        fontSize = 10.sp,
                        modifier = Modifier.padding(bottom = 4.dp)
                    )
                }
                
                Box(
                    modifier = Modifier
                        .fillMaxWidth()
                        .fillMaxHeight(adjustedFraction)
                        .clip(RoundedCornerShape(topStart = 4.dp, topEnd = 4.dp))
                        .background(
                            if (value == max && max > 0) amoledAccent(Color(0xFF6366F1)) else amoledSurface(Color(0xFFE0E7FF))
                        )
                )
                
                Spacer(Modifier.height(8.dp))
                
                val dayLabel = when(index) {
                    6 -> "Today"
                    5 -> "Yes"
                    else -> "-${6-index}d"
                }
                Text(
                    text = dayLabel,
                    style = MaterialTheme.typography.labelSmall,
                    color = Color.Gray,
                    fontSize = 9.sp,
                    maxLines = 1
                )
            }
        }
    }
}
@Composable
fun LevelIntroCard(level: isr.offlineproject.bcsguru.viewmodel.LevelInfo) {
    val levelColor = Color(android.graphics.Color.parseColor(level.color))
    
    Card(
        modifier = Modifier.width(240.dp).height(160.dp),
        shape = RoundedCornerShape(24.dp),
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceContainerLow),
        border = BorderStroke(1.dp, levelColor.copy(alpha = 0.2f)),
        elevation = CardDefaults.cardElevation(2.dp)
    ) {
        Column(Modifier.padding(20.dp), verticalArrangement = Arrangement.SpaceBetween) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                Surface(
                    color = levelColor.copy(alpha = 0.1f),
                    shape = CircleShape
                ) {
                    Icon(
                        Icons.Default.MilitaryTech, 
                        null, 
                        tint = levelColor, 
                        modifier = Modifier.padding(6.dp).size(20.dp)
                    )
                }
                Spacer(Modifier.width(12.dp))
                Text(level.name, fontWeight = FontWeight.Black, color = levelColor, fontSize = 16.sp)
            }
            
            Text(level.description, fontSize = 12.sp, color = Color.Gray, lineHeight = 18.sp)
            
            Row(verticalAlignment = Alignment.Bottom) {
                Text("${level.minXp}", fontWeight = FontWeight.Bold, fontSize = 14.sp)
                Text(t(" XP প্রয়োজন"), fontSize = 10.sp, color = Color.Gray, modifier = Modifier.padding(bottom = 2.dp, start = 4.dp))
            }
        }
    }
}
