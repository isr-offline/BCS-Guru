package isr.offlineproject.bcsguru.ui.screens

import androidx.compose.animation.*
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.*
import androidx.compose.material.icons.automirrored.filled.*
import androidx.compose.material.icons.filled.Close
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import isr.offlineproject.bcsguru.ui.components.MathTextRenderer
import isr.offlineproject.bcsguru.viewmodel.MultiplayerViewModel
import isr.offlineproject.bcsguru.viewmodel.MultiplayerState
import isr.offlineproject.bcsguru.utils.rememberShuffledIndices
import isr.offlineproject.bcsguru.ui.screens.QuestionImage
import isr.offlineproject.bcsguru.ui.theme.amoledAccent
import isr.offlineproject.bcsguru.ui.theme.amoledText

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun MultiplayerBattleScreen(
    viewModel: MultiplayerViewModel,
    onExit: () -> Unit,
    shuffleOptions: Boolean = true
) {
    val uiState by viewModel.uiState.collectAsState()
    val questions = uiState.questions
    val currentIndex = uiState.currentQuestionIndex

    if (questions.isEmpty()) {
        Box(Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
            CircularProgressIndicator()
        }
        return
    }

    if (uiState.state == MultiplayerState.FINISHED) {
        MultiplayerResultView(
            winner = uiState.winner ?: "ড্র",
            myScore = uiState.myScore,
            myCorrect = uiState.myCorrectAnswers,
            myWrong = uiState.myWrongAnswers,
            oppScore = uiState.opponentScore,
            gainedXp = uiState.gainedXp,
            totalQuestions = questions.size,
            onExit = onExit
        )
        return
    }

    val question = questions.getOrElse(currentIndex) { questions.last() }
    val selectedOptionIdx = uiState.selectedAnswers[currentIndex]

    Scaffold(
        topBar = {
            TopAppBar(
                title = { Text("মাল্টিপ্লেয়ার ব্যাটেল") },
                navigationIcon = {
                    IconButton(onClick = onExit) {
                        Icon(Icons.Default.Close, contentDescription = "প্রস্থান")
                    }
                },
                actions = {
                    Text(
                        "${currentIndex + 1}/${questions.size}",
                        Modifier.padding(end = 16.dp),
                        style = MaterialTheme.typography.titleMedium
                    )
                }
            )
        },
        bottomBar = {
            if (!uiState.isFinished) {
                BottomAppBar(
                    containerColor = MaterialTheme.colorScheme.surface,
                    contentPadding = PaddingValues(horizontal = 16.dp)
                ) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        IconButton(
                            onClick = { viewModel.goToPreviousQuestion() },
                            enabled = currentIndex > 0
                        ) {
                            Icon(Icons.AutoMirrored.Filled.ArrowBack, contentDescription = "পূর্ববর্তী")
                        }
                        
                        Button(
                            onClick = { viewModel.skipQuestion() },
                            colors = ButtonDefaults.buttonColors(
                                containerColor = MaterialTheme.colorScheme.secondaryContainer,
                                contentColor = MaterialTheme.colorScheme.onSecondaryContainer
                            )
                        ) {
                            Text("স্কিপ")
                        }

                        if (currentIndex < questions.size - 1) {
                            IconButton(
                                onClick = { viewModel.goToNextQuestion() }
                            ) {
                                Icon(Icons.AutoMirrored.Filled.ArrowForward, contentDescription = "পরবর্তী")
                            }
                        } else {
                            Button(
                                onClick = { viewModel.finalizeBattle() },
                                colors = ButtonDefaults.buttonColors(containerColor = MaterialTheme.colorScheme.primary)
                            ) {
                                Text("শেষ করুন")
                            }
                        }
                    }
                }
            }
        }
    ) { paddingValues ->
        Column(
            modifier = Modifier
                .fillMaxSize()
                .padding(paddingValues)
                .padding(16.dp)
                .verticalScroll(rememberScrollState())
        ) {
            // Battle Header (Timer & Scores)
            Card(
                modifier = Modifier.fillMaxWidth().padding(bottom = 16.dp),
                shape = RoundedCornerShape(24.dp),
                colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.5f))
            ) {
                Column(Modifier.padding(16.dp), horizontalAlignment = Alignment.CenterHorizontally) {
                    BattleTimer(
                        remainingSeconds = uiState.remainingTimeSeconds,
                        totalSeconds = uiState.timeLimitSeconds
                    )
                    Spacer(Modifier.height(16.dp))
                    BattleScoreBar(
                        myScore = uiState.myScore,
                        oppScore = uiState.opponentScore,
                        myProgress = uiState.selectedAnswers.size.toFloat() / questions.size,
                        oppProgress = uiState.opponentProgress.toFloat() / questions.size,
                        negativeMarking = uiState.negativeMarkingEnabled
                    )
                }
            }

            Spacer(Modifier.height(24.dp))

            if (!uiState.isFinished && currentIndex < questions.size) {
                // Question Text
                MathTextRenderer(
                    text = question.question,
                    textStyle = MaterialTheme.typography.headlineSmall,
                    fontWeight = FontWeight.Bold
                )
                
                QuestionImage(imageUrl = question.questionImg)

                Spacer(Modifier.height(24.dp))

                // Options
                val shuffledIndices = rememberShuffledIndices(question.id, question.options, shuffleOptions)
                Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
                    shuffledIndices.forEach { originalIndex ->
                        val option = question.options[originalIndex]
                        val isSelected = selectedOptionIdx == originalIndex
                        
                        val optionImg = when (originalIndex) {
                            0 -> question.opt1Img
                            1 -> question.opt2Img
                            2 -> question.opt3Img
                            else -> question.opt4Img
                        }
                        
                        OptionItem(
                            text = option,
                            imageUrl = optionImg,
                            isSelected = isSelected,
                            isCorrect = if (selectedOptionIdx != null) originalIndex == question.correctAnswer else null,
                            onClick = {
                                viewModel.submitAnswer(currentIndex, originalIndex)
                            }
                        )
                    }
                }
            } else if (uiState.isFinished) {
                // Waiting for Opponent UI
                Column(
                    modifier = Modifier.fillMaxWidth().padding(top = 48.dp),
                    horizontalAlignment = Alignment.CenterHorizontally,
                    verticalArrangement = Arrangement.Center
                ) {
                    CircularProgressIndicator(
                        modifier = Modifier.size(80.dp),
                        strokeWidth = 8.dp,
                        color = MaterialTheme.colorScheme.primary,
                        trackColor = MaterialTheme.colorScheme.primary.copy(alpha = 0.2f)
                    )
                    Spacer(Modifier.height(32.dp))
                    Text(
                        "ব্যাটেল সারসংক্ষেপ",
                        style = MaterialTheme.typography.headlineSmall,
                        fontWeight = FontWeight.Black,
                        color = MaterialTheme.colorScheme.primary
                    )
                    Spacer(Modifier.height(12.dp))
                    Text(
                        "আপনি সব প্রশ্ন শেষ করেছেন!",
                        style = MaterialTheme.typography.titleMedium,
                        color = MaterialTheme.colorScheme.onSurface
                    )
                    Text(
                        "প্রতিপক্ষ শেষ করার অপেক্ষায়...",
                        style = MaterialTheme.typography.bodyLarge,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
            }
        }
    }
}

@Composable
fun BattleTimer(remainingSeconds: Int, totalSeconds: Int) {
    val progress = remainingSeconds.toFloat() / totalSeconds
    val color = when {
        progress > 0.5f -> amoledAccent(Color(0xFF10B981)) // Green
        progress > 0.2f -> amoledAccent(Color(0xFFF59E0B)) // Amber
        else -> amoledAccent(Color(0xFFF43F5E)) // Red
    }

    Column(horizontalAlignment = Alignment.CenterHorizontally) {
        Box(contentAlignment = Alignment.Center) {
            CircularProgressIndicator(
                progress = { progress },
                modifier = Modifier.size(80.dp),
                strokeWidth = 8.dp,
                color = color,
                trackColor = color.copy(alpha = 0.2f),
                strokeCap = androidx.compose.ui.graphics.StrokeCap.Round
            )
            Column(horizontalAlignment = Alignment.CenterHorizontally) {
                val minutes = remainingSeconds / 60
                val seconds = remainingSeconds % 60
                Text(
                    text = String.format("%02d:%02d", minutes, seconds),
                    style = MaterialTheme.typography.titleLarge,
                    fontWeight = FontWeight.ExtraBold,
                    color = if (remainingSeconds <= 10) amoledText(Color(0xFFF43F5E)) else MaterialTheme.colorScheme.onSurface
                )
            }
        }
    }
}

@Composable
fun BattleScoreBar(myScore: Double, oppScore: Double, myProgress: Float, oppProgress: Float, negativeMarking: Boolean) {
    val myScoreStr = if (myScore % 1.0 == 0.0) myScore.toInt().toString() else "%.1f".format(myScore)
    val oppScoreStr = if (oppScore % 1.0 == 0.0) oppScore.toInt().toString() else "%.1f".format(oppScore)

    Column(modifier = Modifier.fillMaxWidth()) {
        Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = Alignment.CenterVertically) {
            Column {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Text("আপনি", style = MaterialTheme.typography.labelSmall, color = amoledText(Color(0xFF6366F1)))
if (negativeMarking) {
                        Text(" (নেগ)", style = MaterialTheme.typography.labelSmall, color = amoledText(Color(0xFFF43F5E)), modifier = Modifier.padding(start = 4.dp))
                    }
                }
                Text(myScoreStr, style = MaterialTheme.typography.headlineSmall, fontWeight = FontWeight.ExtraBold, color = amoledAccent(Color(0xFF6366F1)))
            }
            Column(horizontalAlignment = Alignment.End) {
                Text("প্রতিপক্ষ", style = MaterialTheme.typography.labelSmall, color = amoledAccent(Color(0xFFF43F5E)))
                Text(oppScoreStr, style = MaterialTheme.typography.headlineSmall, fontWeight = FontWeight.ExtraBold, color = amoledAccent(Color(0xFFF43F5E)))
            }
        }
        Spacer(Modifier.height(8.dp))
        Box(
            modifier = Modifier
                .fillMaxWidth()
                .height(16.dp)
                .clip(RoundedCornerShape(8.dp))
                .background(MaterialTheme.colorScheme.surfaceVariant)
        ) {
            // Opponent Progress
            Box(
                Modifier
                    .fillMaxWidth(oppProgress)
                    .fillMaxHeight()
                    .background(amoledAccent(Color(0xFFF43F5E)).copy(alpha = 0.4f))
            )
            // My Progress
            Box(
                Modifier
                    .fillMaxWidth(myProgress)
                    .fillMaxHeight()
                    .background(amoledAccent(Color(0xFF6366F1)))
            )
        }
    }
}

@Composable
fun MultiplayerResultView(
    winner: String,
    myScore: Double,
    myCorrect: Int,
    myWrong: Int,
    oppScore: Double,
    gainedXp: Int,
    totalQuestions: Int,
    onExit: () -> Unit
) {
    val animatedXp by androidx.compose.animation.core.animateIntAsState(
        targetValue = gainedXp,
        animationSpec = androidx.compose.animation.core.tween(durationMillis = 2000),
        label = "XP Animation"
    )

    Surface(
        color = MaterialTheme.colorScheme.background,
        modifier = Modifier.fillMaxSize()
    ) {
        Column(
            modifier = Modifier
                .fillMaxSize()
                .padding(24.dp)
                .verticalScroll(rememberScrollState()),
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.spacedBy(24.dp)
        ) {
            Spacer(Modifier.height(16.dp))
            
            // Celebration/Status Icon
            Box(
                Modifier
                    .size(120.dp)
                    .clip(RoundedCornerShape(32.dp))
                    .background(
                        if (myScore >= oppScore) amoledAccent(Color(0xFF10B981)).copy(alpha = 0.1f)
                        else amoledAccent(Color(0xFFF43F5E)).copy(alpha = 0.1f)
                    ),
                contentAlignment = Alignment.Center
            ) {
                Text(if (myScore > oppScore) "🏆" else if (myScore == oppScore) "🤝" else "💀", fontSize = 64.sp)
            }
            
            Text(
                text = winner,
                style = MaterialTheme.typography.displaySmall,
                fontWeight = FontWeight.ExtraBold,
                color = if (myScore > oppScore) amoledAccent(Color(0xFF10B981)) else if (myScore == oppScore) amoledAccent(Color(0xFF6366F1)) else amoledAccent(Color(0xFFF43F5E)),
                textAlign = androidx.compose.ui.text.style.TextAlign.Center
            )

            // XP Gained Card
            Card(
                modifier = Modifier.fillMaxWidth(),
                shape = RoundedCornerShape(24.dp),
                colors = CardDefaults.cardColors(containerColor = amoledAccent(Color(0xFF6366F1))),
                elevation = CardDefaults.cardElevation(defaultElevation = 8.dp)
            ) {
                Column(
                    Modifier.padding(24.dp),
                    horizontalAlignment = Alignment.CenterHorizontally
                ) {
                    Text("অর্জিত এক্সপি", style = MaterialTheme.typography.labelLarge, color = Color.White.copy(alpha = 0.8f))
                    Text(
                        "+$animatedXp",
                        style = MaterialTheme.typography.displayMedium,
                        fontWeight = FontWeight.Black,
                        color = Color.White
                    )
                    LinearProgressIndicator(
                        progress = { animatedXp.toFloat() / gainedXp.coerceAtLeast(1) },
                        modifier = Modifier.fillMaxWidth().height(8.dp).clip(RoundedCornerShape(4.dp)),
                        color = Color.White,
                        trackColor = Color.White.copy(alpha = 0.2f)
                    )
                }
            }

            // Score Comparison
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(16.dp)
            ) {
                ScoreCard("আপনি", myScore, amoledAccent(Color(0xFF6366F1)), Modifier.weight(1f))
                ScoreCard("প্রতিপক্ষ", oppScore, amoledAccent(Color(0xFFF43F5E)), Modifier.weight(1f))
            }

            // Detailed Stats Card
            Card(
                modifier = Modifier.fillMaxWidth(),
                shape = RoundedCornerShape(24.dp),
                colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.5f))
            ) {
                Column(Modifier.padding(20.dp)) {
                    Text("ব্যাটেল পরিসংখ্যান", style = MaterialTheme.typography.labelMedium, fontWeight = FontWeight.Bold)
                    Spacer(Modifier.height(16.dp))
                    
                    StatItem("সঠিক উত্তর", "$myCorrect", amoledAccent(Color(0xFF10B981)))
                    StatItem("ভুল/স্কিপ", "$myWrong", amoledAccent(Color(0xFFF43F5E)))
                    StatItem("নির্ভুলতা", "${if (totalQuestions > 0) (myCorrect * 100 / totalQuestions) else 0}%", amoledAccent(Color(0xFF6366F1)))
                    
                    val bonus = if (myScore > oppScore) "+50 BP" else if (myScore == oppScore) "+20 BP" else "0 BP"
                    StatItem("জয়ী বোনাস", bonus, amoledAccent(Color(0xFFF59E0B)))
                }
            }

            Spacer(Modifier.weight(1f))
            
            Button(
                onClick = onExit,
                modifier = Modifier.fillMaxWidth().height(64.dp),
                shape = RoundedCornerShape(20.dp),
                colors = ButtonDefaults.buttonColors(containerColor = MaterialTheme.colorScheme.primary),
                elevation = ButtonDefaults.buttonElevation(defaultElevation = 4.dp)
            ) {
                Text("লবিতে ফিরে যান", fontSize = 18.sp, fontWeight = FontWeight.Black)
            }
            Spacer(Modifier.height(16.dp))
        }
    }
}

@Composable
fun StatItem(label: String, value: String, valueColor: Color) {
    Row(
        modifier = Modifier.fillMaxWidth().padding(vertical = 8.dp),
        horizontalArrangement = Arrangement.SpaceBetween,
        verticalAlignment = Alignment.CenterVertically
    ) {
        Text(label, style = MaterialTheme.typography.bodyLarge)
        Text(value, style = MaterialTheme.typography.titleLarge, fontWeight = FontWeight.Bold, color = valueColor)
    }
}



@Composable
fun ScoreCard(label: String, score: Double, color: Color, modifier: Modifier = Modifier) {
    val scoreStr = if (score % 1.0 == 0.0) score.toInt().toString() else "%.1f".format(score)
    Card(
        modifier = modifier,
        colors = CardDefaults.cardColors(containerColor = color.copy(alpha = 0.1f)),
        shape = RoundedCornerShape(24.dp),
        border = androidx.compose.foundation.BorderStroke(2.dp, color.copy(alpha = 0.3f))
    ) {
        Column(
            modifier = Modifier.padding(16.dp),
            horizontalAlignment = Alignment.CenterHorizontally
        ) {
            Text(label, style = MaterialTheme.typography.labelSmall, color = color, fontWeight = FontWeight.Bold)
            Text(scoreStr, style = MaterialTheme.typography.displaySmall, fontWeight = FontWeight.ExtraBold, color = color)
        }
    }
}
