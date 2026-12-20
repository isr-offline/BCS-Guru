package isr.offlineproject.bcsguru.ui.screens

import androidx.compose.animation.*
import androidx.compose.foundation.*
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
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
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import isr.offlineproject.bcsguru.viewmodel.MainScreen
import isr.offlineproject.bcsguru.viewmodel.QuestionViewModel
import isr.offlineproject.bcsguru.viewmodel.WeakAreaInfo
import isr.offlineproject.bcsguru.ui.theme.amoledAccent
import isr.offlineproject.bcsguru.ui.theme.amoledSurface
import isr.offlineproject.bcsguru.ui.theme.amoledText

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun WeakAreaAnalysisScreen(viewModel: QuestionViewModel) {
    val stats by viewModel.statisticsState.collectAsState()
    val weakAreas = stats?.weakAreas ?: emptyList()

    Scaffold(
        topBar = {
            TopAppBar(
                title = { Text("দুর্বল বিষয় বিশ্লেষণ", fontWeight = FontWeight.Bold) },
                navigationIcon = {
                    IconButton(onClick = { viewModel.navigateTo(MainScreen.STATISTICS_ZONE) }) {
                        Icon(Icons.AutoMirrored.Filled.ArrowBack, "Back")
                    }
                },
                colors = TopAppBarDefaults.topAppBarColors(containerColor = amoledSurface(Color.White))
            )
        }
    ) { padding ->
        if (stats == null) {
            Box(Modifier.fillMaxSize().padding(padding), contentAlignment = Alignment.Center) {
                Column(horizontalAlignment = Alignment.CenterHorizontally) {
                    CircularProgressIndicator(color = amoledAccent(Color(0xFF6366F1)))
                    Spacer(Modifier.height(16.dp))
                    Text("বিশ্লেষণ করা হচ্ছে...", color = Color.Gray)
                }
            }
        } else if (weakAreas.isEmpty()) {
            Box(Modifier.fillMaxSize().padding(padding), contentAlignment = Alignment.Center) {
                Column(horizontalAlignment = Alignment.CenterHorizontally) {
                    Icon(Icons.Default.Celebration, null, modifier = Modifier.size(64.dp), tint = amoledText(Color(0xFF10B981)))
                    Spacer(Modifier.height(16.dp))
                    Text("দারুণ! আপনার কোন দুর্বল বিষয় নেই।", fontWeight = FontWeight.Bold)
                    Text("শুরু করতে আরো পরীক্ষা দিন।", color = Color.Gray)
                }
            }
        } else {
            LazyColumn(
                modifier = Modifier
                    .padding(padding)
                    .fillMaxSize()
                    .background(amoledSurface(Color(0xFFF8FAFC))),
                contentPadding = PaddingValues(16.dp),
                verticalArrangement = Arrangement.spacedBy(16.dp)
            ) {
                item {
                    Text(
                        "আপনার সবচেয়ে বেশি ভুল করা টপিকগুলো এখানে অগ্রাধিকার ভিত্তিতে সাজানো হয়েছে।",
                        fontSize = 14.sp,
                        color = Color.Gray,
                        modifier = Modifier.padding(bottom = 4.dp)
                    )
                }

                items(weakAreas) { info ->
                    WeakAreaDetailCard(
                        info = info,
                        onRecoverSprint = {
                            viewModel.startExam(
                                mode = "Weak Area Recovery",
                                topic = info.topic,
                                subject = info.subject,
                                count = 10
                            )
                        },
                        onRecoverMastery = {
                            viewModel.startExam(
                                mode = "Weak Area Recovery",
                                topic = info.topic,
                                subject = info.subject,
                                count = 0 // Full recovery
                            )
                        }
                    )
                }
            }
        }
    }
}

@Composable
fun WeakAreaDetailCard(info: WeakAreaInfo, onRecoverSprint: () -> Unit, onRecoverMastery: () -> Unit) {
    val priorityColor = when (info.priorityLabel) {
        "High" -> amoledAccent(Color(0xFFEF4444))
        "Medium" -> amoledAccent(Color(0xFFF59E0B))
        else -> amoledAccent(Color(0xFF3B82F6))
    }

    Card(
        modifier = Modifier.fillMaxWidth(),
        shape = RoundedCornerShape(24.dp),
        colors = CardDefaults.cardColors(containerColor = amoledSurface(Color.White)),
        elevation = CardDefaults.cardElevation(2.dp)
    ) {
        Column(Modifier.padding(20.dp)) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                Surface(
                    color = priorityColor.copy(alpha = 0.1f),
                    shape = RoundedCornerShape(8.dp)
                ) {
                    Text(
                        text = info.priorityLabel,
                        modifier = Modifier.padding(horizontal = 8.dp, vertical = 4.dp),
                        color = priorityColor,
                        style = MaterialTheme.typography.labelSmall,
                        fontWeight = FontWeight.Bold
                    )
                }
                Spacer(Modifier.width(12.dp))
                Column(Modifier.weight(1f)) {
                    Text(info.topic, fontWeight = FontWeight.ExtraBold, fontSize = 16.sp, color = amoledText(Color(0xFF1E293B)))
                    Text(info.subject, fontSize = 12.sp, color = Color.Gray)
                }
                Column(horizontalAlignment = Alignment.End) {
                    Text("${info.errorCount}", fontWeight = FontWeight.Black, fontSize = 18.sp, color = amoledText(Color(0xFFEF4444)))
Text("টি ভুল", fontSize = 10.sp, color = Color.Gray)
                }
            }

            Spacer(Modifier.height(16.dp))

            Column(verticalArrangement = Arrangement.spacedBy(16.dp)) {
                LinearProgressIndicator(
                    progress = { (info.priorityScore / 20f).toFloat().coerceIn(0.1f, 1f) },
                    modifier = Modifier.fillMaxWidth().height(8.dp).clip(CircleShape),
                    color = priorityColor,
                    trackColor = amoledSurface(Color(0xFFF1F5F9))
                )
                
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(12.dp)
                ) {
                    Button(
                        onClick = onRecoverSprint,
                        shape = RoundedCornerShape(12.dp),
                        colors = ButtonDefaults.buttonColors(containerColor = Color(0xFF1E293B)),
                        contentPadding = PaddingValues(horizontal = 12.dp, vertical = 0.dp),
                        modifier = Modifier.height(36.dp).weight(1f)
                    ) {
                        Icon(Icons.Default.Bolt, null, modifier = Modifier.size(16.dp))
                        Spacer(Modifier.width(8.dp))
                        Text("Sprint (10)", fontSize = 12.sp)
                    }
                    
                    Button(
                        onClick = onRecoverMastery,
                        shape = RoundedCornerShape(12.dp),
                        colors = ButtonDefaults.buttonColors(containerColor = priorityColor),
                        contentPadding = PaddingValues(horizontal = 12.dp, vertical = 0.dp),
                        modifier = Modifier.height(36.dp).weight(1f)
                    ) {
                        Icon(Icons.Default.AutoAwesome, null, modifier = Modifier.size(16.dp))
                        Spacer(Modifier.width(8.dp))
                        Text("Mastery (Full)", fontSize = 12.sp)
                    }
                }
            }
        }
    }
}
