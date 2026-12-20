package isr.offlineproject.bcsguru.ui.screens

import androidx.compose.foundation.background
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.MilitaryTech
import isr.offlineproject.bcsguru.viewmodel.MainScreen
import isr.offlineproject.bcsguru.viewmodel.QuestionViewModel
import isr.offlineproject.bcsguru.ui.theme.t
import isr.offlineproject.bcsguru.ui.theme.amoledAccent
import isr.offlineproject.bcsguru.ui.theme.amoledText

@Composable
fun ResultScreen(viewModel: QuestionViewModel) {
    val uiState by viewModel.uiState.collectAsState()
    val score = uiState.score
    val total = uiState.questions.size
    val answeredCount = uiState.currentSelectedAnswers.size
    
    // In Real mode, score might be correct - (wrong * 0.5)
    // For counting purely correct/wrong:
    var actualCorrect = 0
    var actualWrong = 0
    uiState.questions.forEach { q ->
        val ans = uiState.currentSelectedAnswers[q.id]
        if (ans != null) {
            if (ans == q.correctAnswer) actualCorrect++
            else actualWrong++
        }
    }

    val percentage = if (total > 0) ((score / total.toDouble()) * 100).toInt() else 0
    val scoreDisplay = if (score % 1.0 == 0.0) score.toInt().toString() else score.toString()

    Column(
        modifier = Modifier
            .fillMaxSize()
            .background(MaterialTheme.colorScheme.background)
            .verticalScroll(rememberScrollState())
            .padding(24.dp),
        horizontalAlignment = Alignment.CenterHorizontally
    ) {
        Text(
            text = t("পরীক্ষা সম্পন্ন!"),
            style = MaterialTheme.typography.headlineMedium,
            fontWeight = FontWeight.ExtraBold,
            color = MaterialTheme.colorScheme.onBackground
        )
        
        Spacer(Modifier.height(48.dp))

        Box(
            modifier = Modifier
                .size(200.dp)
                .background(MaterialTheme.colorScheme.surface, CircleShape)
                .padding(8.dp),
            contentAlignment = Alignment.Center
        ) {
            CircularProgressIndicator(
                progress = { percentage.toFloat() / 100f },
                modifier = Modifier.fillMaxSize(),
                strokeWidth = 12.dp,
                color = when {
                    percentage >= 80 -> amoledAccent(Color(0xFF10B981))
                    percentage >= 50 -> amoledAccent(Color(0xFFF59E0B))
                    else -> amoledAccent(Color(0xFFEF4444))
                },
                trackColor = MaterialTheme.colorScheme.surfaceVariant
            )
            Column(horizontalAlignment = Alignment.CenterHorizontally) {
                Text(
                    "$scoreDisplay/$total",
                    fontSize = 32.sp,
                    fontWeight = FontWeight.Black,
                    color = MaterialTheme.colorScheme.onSurface
                )
                Text(
                    "$percentage%",
                    fontSize = 18.sp,
                    fontWeight = FontWeight.Bold,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
            }
        }

        Spacer(Modifier.height(32.dp))
        
        // XP Earned Card
        val xpEarned = uiState.currentSessionXp
        Card(
            modifier = Modifier.fillMaxWidth().padding(horizontal = 8.dp),
            shape = RoundedCornerShape(20.dp),
            colors = CardDefaults.cardColors(containerColor = amoledAccent(Color(0xFF6366F1))),
            elevation = CardDefaults.cardElevation(8.dp)
        ) {
            Row(
                modifier = Modifier.padding(16.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                Surface(
                    modifier = Modifier.size(48.dp),
                    shape = CircleShape,
                    color = Color.White.copy(alpha = 0.2f)
                ) {
                    Box(contentAlignment = Alignment.Center) {
                        Icon(Icons.Default.MilitaryTech, null, tint = amoledAccent(Color(0xFFFFD700)), modifier = Modifier.size(28.dp))
                    }
                }
                Spacer(Modifier.width(16.dp))
                Column {
                    Text("এক্সপি অর্জন!", color = Color.White.copy(alpha = 0.8f), fontSize = 12.sp, fontWeight = FontWeight.Medium)
                    Text("+$xpEarned XP যুক্ত হয়েছে", color = Color.White, fontSize = 20.sp, fontWeight = FontWeight.Black)
                }
            }
        }

        Spacer(Modifier.height(32.dp))

        Card(
            modifier = Modifier.fillMaxWidth(),
            shape = RoundedCornerShape(24.dp),
            colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
            elevation = CardDefaults.cardElevation(4.dp)
        ) {
            Column(Modifier.padding(24.dp)) {
                Text("বিস্তারিত ফলাফল", style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.Bold, color = MaterialTheme.colorScheme.primary)
                Spacer(Modifier.height(16.dp))
                
                DetailRow(t("মোট প্রশ্ন"), total.toString())
                DetailRow(t("উত্তর দিয়েছেন"), answeredCount.toString(), color = MaterialTheme.colorScheme.primary)
                DetailRow(t("সঠিক উত্তর"), actualCorrect.toString(), color = amoledAccent(Color(0xFF10B981)))
                DetailRow(t("ভুল উত্তর"), actualWrong.toString(), color = amoledAccent(Color(0xFFEF4444)))
                DetailRow(t("বাকি রেখেছেন"), (total - answeredCount).toString(), color = Color.Gray)
                
                HorizontalDivider(Modifier.padding(vertical = 12.dp))
                
                Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = Alignment.CenterVertically) {
                    Column {
                        Text("মোট মার্কস", style = MaterialTheme.typography.labelMedium, color = MaterialTheme.colorScheme.onSurfaceVariant)
                        if (uiState.examMode == "Real") {
                            Text("($actualCorrect - $actualWrong × 0.5)", style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = 0.7f))
                        }
                    }
                    Text(scoreDisplay, style = MaterialTheme.typography.headlineSmall, fontWeight = FontWeight.Black, color = amoledText(Color(0xFF6366F1)))
                }
            }
        }

        Spacer(Modifier.height(32.dp))

        Button(
            onClick = { viewModel.navigateTo(MainScreen.HISTORY_DETAIL) },
            modifier = Modifier.fillMaxWidth().height(56.dp),
            shape = RoundedCornerShape(12.dp),
            colors = ButtonDefaults.buttonColors(containerColor = MaterialTheme.colorScheme.secondary)
        ) {
            val label = if (uiState.examMode in listOf("Model", "Live", "Real")) t("উত্তরপত্র দেখুন") else t("ফলাফল বিশ্লেষণ")
            Text(label, fontWeight = FontWeight.Bold)
        }

        Spacer(Modifier.height(16.dp))

        OutlinedButton(
            onClick = { viewModel.navigateTo(MainScreen.HOME) },
            modifier = Modifier.fillMaxWidth().height(56.dp),
            shape = RoundedCornerShape(12.dp)
        ) {
            Text("হোমে ফিরে যান", fontWeight = FontWeight.Bold)
        }
    }
}

@Composable
fun ResultStat(label: String, value: String, color: Color) {
    Column(horizontalAlignment = Alignment.CenterHorizontally) {
        Text(label, fontSize = 12.sp, color = MaterialTheme.colorScheme.onSurfaceVariant)

        Text(value, fontSize = 20.sp, fontWeight = FontWeight.Bold, color = color)
    }
}
