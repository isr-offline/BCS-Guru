package isr.offlineproject.bcsguru.ui.screens

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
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
import androidx.compose.ui.draw.scale
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import isr.offlineproject.bcsguru.viewmodel.MainScreen
import isr.offlineproject.bcsguru.viewmodel.QuestionViewModel
import isr.offlineproject.bcsguru.model.RecommendedTopic
import isr.offlineproject.bcsguru.ui.theme.amoledAccent
import isr.offlineproject.bcsguru.ui.theme.amoledSurface
import isr.offlineproject.bcsguru.ui.theme.amoledText
import isr.offlineproject.bcsguru.ui.theme.t

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun AdvancedStudyPlanScreen(viewModel: QuestionViewModel) {
    val uiState by viewModel.uiState.collectAsState()
    val dailyGoal = uiState.userSettings.dailyGoal
    val todaySolved = viewModel.getTotalQuestionsSolvedToday()
    val progress = if (dailyGoal > 0) (todaySolved.toFloat() / dailyGoal).coerceIn(0f, 1f) else 0f

    Scaffold(
        topBar = {
            TopAppBar(
                title = { Text("অ্যাডভান্সড স্টাডি প্ল্যান", fontWeight = FontWeight.Bold) },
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
                .background(amoledSurface(Color(0xFFF8FAFC)))
                .verticalScroll(rememberScrollState())
                .padding(20.dp),
            verticalArrangement = Arrangement.spacedBy(20.dp)
        ) {
            // Main Progress Card
            Card(
                modifier = Modifier.fillMaxWidth(),
                shape = RoundedCornerShape(28.dp),
                colors = CardDefaults.cardColors(containerColor = amoledAccent(Color(0xFF6366F1)))
            ) {
                Column(Modifier.padding(24.dp), horizontalAlignment = Alignment.CenterHorizontally) {
                    Text("আজকের প্রগ্রেস", color = Color.White.copy(alpha = 0.8f))
                    Spacer(Modifier.height(16.dp))
                    
                    Box(contentAlignment = Alignment.Center) {
                        CircularProgressIndicator(
                            progress = { progress },
                            modifier = Modifier.size(160.dp),
                            strokeWidth = 14.dp,
                            color = Color.White,
                            trackColor = Color.White.copy(alpha = 0.2f)
                        )
                        Column(horizontalAlignment = Alignment.CenterHorizontally) {
                            Text("$todaySolved", fontSize = 40.sp, fontWeight = FontWeight.Black, color = Color.White)
                            Text("টার্গেট: $dailyGoal", color = Color.White.copy(alpha = 0.7f), fontSize = 14.sp)
                            val practicedToday = viewModel.getPracticedQuestionsToday()
                            val readToday = (todaySolved - practicedToday).coerceAtLeast(0)
                            Text(
                                "${t("পরীক্ষা")} $practicedToday · ${t("পড়া")} $readToday",
                                color = Color.White.copy(alpha = 0.6f),
                                fontSize = 12.sp,
                                modifier = Modifier.padding(top = 4.dp)
                            )
                        }
                    }
                    
                    Spacer(Modifier.height(24.dp))
                    Text(
                        if (progress >= 1f) "চমৎকার! আপনি আজকের লক্ষ্য পূরণ করেছেন" else "আর মাত্র ${dailyGoal - todaySolved}টি প্রশ্ন বাকি",
                        color = Color.White,
                        fontWeight = FontWeight.Bold
                    )
                }
            }

            // Syllabus Progress Card (New Smart Feature)
            SyllabusProgressCard(uiState.syllabusTotalQuestions, uiState.syllabusPracticedQuestions)


            // Today's Study Topics
            // Today's Study Topics (from Ajker Pora engine)
            val ajkerTopics = uiState.recommendedTopics
            if (ajkerTopics.isNotEmpty()) {
                Text("আজকের পড়ার বিষয়", fontWeight = FontWeight.Bold, fontSize = 18.sp)
                val completedToday = ajkerTopics.count { it.isCompleted }
                Text("$completedToday/${ajkerTopics.size} টপিক সম্পন্ন", fontSize = 13.sp, color = Color.Gray)
                Spacer(Modifier.height(8.dp))
                ajkerTopics.forEach { topic ->
                    StudyTopicCard(topic, viewModel)
                }
            }


            // Goal Settings
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text("লক্ষ্য নির্ধারণ", fontWeight = FontWeight.Bold, fontSize = 18.sp)
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Text("অটো ম্যানেজ", fontSize = 12.sp, color = if (uiState.userSettings.autoCalculateGoal) amoledText(Color(0xFF6366F1)) else Color.Gray)
                    Spacer(Modifier.width(8.dp))
                    Switch(
                        checked = uiState.userSettings.autoCalculateGoal,
                        onCheckedChange = { 
                            viewModel.updateSettings(uiState.userSettings.copy(autoCalculateGoal = it))
                            viewModel.refreshSyllabusProgress()
                        },
                        modifier = Modifier.scale(0.8f)
                    )
                }
            }
            
            if (uiState.userSettings.autoCalculateGoal) {
                Card(
                    modifier = Modifier.fillMaxWidth(),
                    shape = RoundedCornerShape(16.dp),
                    colors = CardDefaults.cardColors(containerColor = amoledAccent(Color(0xFF6366F1)).copy(alpha = 0.1f)),
                    border = androidx.compose.foundation.BorderStroke(1.dp, amoledAccent(Color(0xFF6366F1)).copy(alpha = 0.2f))
                ) {
                    Row(Modifier.padding(16.dp), verticalAlignment = Alignment.CenterVertically) {
                        Icon(Icons.Default.AutoGraph, null, tint = amoledText(Color(0xFF6366F1)))
Spacer(Modifier.width(12.dp))
                        Column {
                            Text("স্মার্ট গোল একটিভ আছে", fontWeight = FontWeight.Bold, color = amoledText(Color(0xFF6366F1)), fontSize = 14.sp)
                            Text("আপনার প্ল্যান অনুযায়ী প্রতিদিন ${uiState.smartSuggestedGoal}টি প্রশ্ন পড়া প্রয়োজন", fontSize = 12.sp)
                        }
                    }
                }
            } else {
                GoalOptionRow(viewModel, dailyGoal)
            }

            // Plan Duration Settings
            Text("স্টাডি প্ল্যান মেয়াদ", fontWeight = FontWeight.Bold, fontSize = 18.sp)
            PlanDurationRow(
                viewModel,
                uiState.userSettings.selectedPlanDays,
                isPlanBuilding = uiState.isPlanBuilding
            )

            // Smart Recommendations (data-driven)
            Text("স্মার্ট টিপস", fontWeight = FontWeight.Bold, fontSize = 18.sp)
            val accuracyMap = uiState.subjectAccuracyMap
            val weakSubjects = accuracyMap.filter { it.value < 60 }.keys.toList()
            val strongSubjects = accuracyMap.filter { it.value >= 80 }.keys.toList()
            if (weakSubjects.isNotEmpty()) {
                RecommendationCard("${weakSubjects.first()} বিভাগে আরও মনোযোগ দেওয়া প্রয়োজন (${accuracyMap[weakSubjects.first()]}%)।", amoledAccent(Color(0xFFEF4444)))
            }
            if (strongSubjects.isNotEmpty()) {
            }
            if (weakSubjects.isEmpty() && strongSubjects.isEmpty()) {
                RecommendationCard("আরও প্র্যাকটিস করলে স্মার্ট টিপস আপনার দুর্বলতা ও শক্তি চিহ্নিত করবে।", amoledAccent(Color(0xFF6366F1)))
            }

            // Subject-wise Progress (real data)
            Text("বিষয়ভিত্তিক অগ্রগতি", fontWeight = FontWeight.Bold, fontSize = 18.sp)
            if (accuracyMap.isNotEmpty()) {
                accuracyMap.entries.sortedByDescending { it.value }.forEach { (subject, accuracy) ->
                    val matchColor = when {
                        subject.contains("English") -> amoledAccent(Color(0xFF3B82F6))
                        subject.contains("বাংলা") -> amoledAccent(Color(0xFFEF4444))
                        subject.contains("বাংলাদেশ") -> amoledAccent(Color(0xFFF59E0B))
                        subject.contains("গণিত") -> amoledAccent(Color(0xFF8B5CF6))
                        subject.contains("বিজ্ঞান") -> amoledAccent(Color(0xFF10B981))
                        else -> amoledAccent(Color(0xFF6366F1))
                    }
                    FocusItem(subject, "${accuracy}%", matchColor)
                }
            } else {
                Text("এখনো কোনো পরীক্ষার ডেটা নেই।", fontSize = 13.sp, color = Color.Gray)
            }
            
            Spacer(Modifier.height(40.dp))
        }
    }
}

@Composable
fun PlanDurationRow(viewModel: QuestionViewModel, selectedDays: Int?, isPlanBuilding: Boolean = false) {
    val options = listOf(
        30 to "৩০ দিন",
        60 to "৬০ দিন",
        90 to "৯০ দিন",
        120 to "৪ মাস",
        180 to "৬ মাস",
        240 to "৮ মাস",
        365 to "১ বছর"
    )
    // Changing an existing plan regenerates the whole schedule — warn first so
    // the tap never silently resets the day-by-day layout.
    var pendingChange by remember { mutableStateOf<Int?>(null) }

    LazyRow(
        horizontalArrangement = Arrangement.spacedBy(8.dp),
        contentPadding = PaddingValues(bottom = if (isPlanBuilding) 4.dp else 8.dp)
    ) {
        items(options) { (days, label) ->
            FilterChip(
                selected = days == selectedDays,
                enabled = !isPlanBuilding,
                onClick = {
                    if (selectedDays != null && days != selectedDays) pendingChange = days
                    else viewModel.updateStudyPlan(days)
                },
                label = { Text(label) }
            )
        }
    }

    // Instant visual feedback that the new duration is being applied — without
    // this the plan change looks unresponsive while the rebuild runs.
    if (isPlanBuilding) {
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
                "প্ল্যান আপডেট হচ্ছে…",
                fontSize = 12.sp,
                color = amoledText(Color(0xFF64748B))
            )
        }
    }

    // ── Change-plan confirmation (the schedule is regenerated) ──
    val changeDays = pendingChange
    if (changeDays != null) {
        AlertDialog(
            onDismissRequest = { pendingChange = null },
            title = { Text("প্ল্যান পরিবর্তন করুন?") },
            text = {
                Text("মেয়াদ পরিবর্তন করলে পুরো সময়সূচি নতুন করে তৈরি হবে — আপনার অগ্রগতি ও শুরুর তারিখ রাখা হবে।")
            },
            confirmButton = {
                Button(
                    onClick = {
                        pendingChange = null
                        viewModel.updateStudyPlan(changeDays)
                    },
                    colors = ButtonDefaults.buttonColors(containerColor = amoledAccent(Color(0xFF6366F1)))
                ) {
                    Text("হ্যাঁ, পরিবর্তন করুন", color = Color.White)
                }
            },
            dismissButton = {
                TextButton(onClick = { pendingChange = null }) { Text("বাতিল") }
            }
        )
    }
}

@Composable
fun StudyTopicCard(topic: RecommendedTopic, viewModel: QuestionViewModel) {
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

    Card(
        modifier = Modifier
            .fillMaxWidth()
            .height(130.dp)
            .clickable { 
                viewModel.setLearningTopic(topic.topicPath)
                viewModel.navigateTo(MainScreen.LEARNING)
            },
        shape = RoundedCornerShape(20.dp),
        colors = CardDefaults.cardColors(
            containerColor = if (topic.isCompleted) amoledSurface(Color(0xFFF1F5F9)) else Color.White
        ),
        elevation = CardDefaults.cardElevation(if (topic.isCompleted) 0.dp else 2.dp),
        border = androidx.compose.foundation.BorderStroke(1.dp, if (topic.isCompleted) amoledAccent(Color(0xFF10B981)).copy(alpha = 0.3f) else color.copy(alpha = 0.1f))
    ) {
        Row(Modifier.fillMaxSize()) {
            // Subject Strip
            Box(
                Modifier
                    .width(6.dp)
                    .fillMaxHeight()
                    .background(color)
            )

            Column(Modifier.padding(14.dp).fillMaxSize()) {
                Row(Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically) {
                    Text(
                        topic.subject, 
                        style = MaterialTheme.typography.labelSmall, 
                        color = color, 
                        fontWeight = FontWeight.Bold, 
                        modifier = Modifier.weight(1f),
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                    PriorityBadge(topic.priority)
                    Spacer(Modifier.width(4.dp))
                    TopicStateBadge(topic)
                    Spacer(Modifier.width(4.dp))
                    BanglaTag(topic.subject)
                }
                
                Spacer(Modifier.height(4.dp))
                
                Text(
                    topicTitle, 
                    style = MaterialTheme.typography.titleMedium, 
                    fontWeight = FontWeight.Black, 
                    color = if (topic.isCompleted) Color.Gray else amoledText(Color(0xFF1E293B)), 
                    maxLines = 1, 
                    overflow = TextOverflow.Ellipsis,
                    modifier = Modifier.weight(1f)
                )
                
                Spacer(Modifier.height(4.dp))

                Row(
                    modifier = Modifier.fillMaxWidth(),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.SpaceBetween
                ) {
                    // Topic Progress Ring
                    Box(Modifier.size(32.dp), contentAlignment = Alignment.Center) {
                        CircularProgressIndicator(
                            progress = { topic.completionPercentage / 100f },
                            modifier = Modifier.fillMaxSize(),
                            strokeWidth = 3.dp,
                            color = color,
                            trackColor = color.copy(alpha = 0.1f)
                        )
                        Text("${topic.completionPercentage}%", fontSize = 9.sp, fontWeight = FontWeight.Bold, color = color)
                    }

                    Row(verticalAlignment = Alignment.CenterVertically) {
                        // Quick Test Button
                        IconButton(
                            onClick = {
                                viewModel.startExam(mode = "Practice", topic = topic.topicPath.last(), count = 10)
                            },
                            modifier = Modifier
                                .size(36.dp)
                                .background(color.copy(alpha = 0.1f), CircleShape)
                        ) {
                            Icon(Icons.Default.FlashOn, null, tint = color, modifier = Modifier.size(18.dp))
                        }
                        
                        Spacer(Modifier.width(8.dp))

                        // Completion Toggle
                        IconButton(
                            onClick = {
                                viewModel.toggleAjkerPoraCompletion(topic.topicPath)
                            },
                            modifier = Modifier
                                .size(36.dp)
                                .background(if (topic.isCompleted) amoledAccent(Color(0xFF10B981)) else Color.Transparent, CircleShape)
                                .then(if (!topic.isCompleted) Modifier.border(1.dp, Color.LightGray, CircleShape) else Modifier)
                        ) {
                            Icon(
                                if (topic.isCompleted) Icons.Default.Check else Icons.Default.Check,
                                null,
                                tint = if (topic.isCompleted) Color.White else Color.LightGray,
                                modifier = Modifier.size(18.dp)
                            )
                        }
                    }
                }
            }
        }
    }
}

@Composable
fun GoalOptionRow(viewModel: QuestionViewModel, currentGoal: Int) {
    Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
        listOf(50, 100, 200, 300, 500, 1000).forEach { goal ->
            val selected = goal == currentGoal
            FilterChip(
                selected = selected,
                onClick = { 
                    val settings = viewModel.uiState.value.userSettings.copy(dailyGoal = goal)
                    viewModel.updateSettings(settings)
                },
                label = { Text("$goal প্রশ্ন") },
                modifier = Modifier.weight(1f)
            )
        }
    }
}

@Composable
fun RecommendationCard(text: String, color: Color) {
    Card(
        modifier = Modifier.fillMaxWidth(),
        shape = RoundedCornerShape(16.dp),
        colors = CardDefaults.cardColors(containerColor = color.copy(alpha = 0.05f)),
        border = androidx.compose.foundation.BorderStroke(1.dp, color.copy(alpha = 0.2f))
    ) {
        Row(Modifier.padding(16.dp), verticalAlignment = Alignment.CenterVertically) {
            Icon(Icons.Default.Lightbulb, null, tint = color)
            Spacer(Modifier.width(12.dp))
            Text(text, fontSize = 14.sp, color = Color.DarkGray)
        }
    }
}

@Composable
fun FocusItem(subject: String, status: String, color: Color) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(12.dp))
            .background(amoledSurface(Color.White))
            .padding(16.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        Box(Modifier.size(8.dp).background(color, RoundedCornerShape(4.dp)))
        Spacer(Modifier.width(12.dp))
        Text(subject, Modifier.weight(1f), fontWeight = FontWeight.Medium)
        Text(status, color = Color.Gray, fontSize = 12.sp)
    }
}

@Composable
fun SyllabusProgressCard(total: Int, practiced: Int) {
    val progress = if (total > 0) practiced.toFloat() / total else 0f
    val percentage = (progress * 100).toInt()
    
    Card(
        modifier = Modifier.fillMaxWidth(),
        shape = RoundedCornerShape(24.dp),
        colors = CardDefaults.cardColors(containerColor = amoledSurface(Color.White)),
        elevation = CardDefaults.cardElevation(2.dp)
    ) {
        Column(Modifier.padding(20.dp)) {
            Row(horizontalArrangement = Arrangement.SpaceBetween, modifier = Modifier.fillMaxWidth()) {
                Column {
                    Text("পূর্ণাঙ্গ সিলেবাস প্রগ্রেস", fontWeight = FontWeight.Bold)
                    Text("সম্পূর্ণ সিলেবাস সম্পন্ন করতে আপনার লক্ষ্য", fontSize = 12.sp, color = Color.Gray)
                }
                Box(
                    Modifier.background(amoledAccent(Color(0xFF10B981)).copy(0.1f), RoundedCornerShape(8.dp)).padding(horizontal = 8.dp, vertical = 4.dp)
                ) {
                    Text("$percentage%", color = amoledAccent(Color(0xFF10B981)), fontWeight = FontWeight.Bold, fontSize = 14.sp)
                }
            }
            Spacer(Modifier.height(16.dp))
            LinearProgressIndicator(
                progress = { progress },
                modifier = Modifier.fillMaxWidth().height(8.dp).clip(RoundedCornerShape(4.dp)),
                color = amoledAccent(Color(0xFF10B981)),
                trackColor = amoledSurface(Color(0xFFF1F5F9))
            )
            Spacer(Modifier.height(12.dp))
            Row(horizontalArrangement = Arrangement.SpaceBetween, modifier = Modifier.fillMaxWidth()) {
                Text("পড়া হয়েছে: $practiced", fontSize = 12.sp, color = Color.Gray)
                Text("বাকি: ${total - practiced}", fontSize = 12.sp, color = Color.Gray)
            }
        }
    }
}
