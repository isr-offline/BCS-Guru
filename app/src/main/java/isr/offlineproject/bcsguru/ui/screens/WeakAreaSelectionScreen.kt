package isr.offlineproject.bcsguru.ui.screens

import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.*
import androidx.compose.material.icons.filled.Analytics
import androidx.compose.material.icons.filled.Bolt
import androidx.compose.material.icons.filled.Healing
import androidx.compose.material.icons.filled.Speed
import androidx.compose.material3.*
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import isr.offlineproject.bcsguru.viewmodel.MainScreen
import isr.offlineproject.bcsguru.viewmodel.QuestionViewModel
import isr.offlineproject.bcsguru.ui.theme.amoledAccent
import isr.offlineproject.bcsguru.ui.theme.amoledSurface
import isr.offlineproject.bcsguru.ui.theme.amoledText

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun WeakAreaSelectionScreen(viewModel: QuestionViewModel) {
    Scaffold(
        topBar = {
            TopAppBar(
                title = { Text("দুর্বলতা নিরাময় কেন্দ্র", fontWeight = FontWeight.Bold) },
                navigationIcon = {
                    IconButton(onClick = { viewModel.navigateTo(MainScreen.HOME) }) {
                        Icon(Icons.AutoMirrored.Filled.ArrowBack, "Back")
                    }
                },
                colors = TopAppBarDefaults.topAppBarColors(containerColor = amoledSurface(Color.White))
            )
        },
        containerColor = amoledSurface(Color(0xFFF8FAFC))
    ) { padding ->
        Column(
            modifier = Modifier
                .padding(padding)
                .fillMaxSize()
                .padding(16.dp),
            verticalArrangement = Arrangement.spacedBy(16.dp),
            horizontalAlignment = Alignment.CenterHorizontally
        ) {
            
            Text(
                "আপনার প্রয়োজন অনুযায়ী অপশন বেছে নিন",
                fontSize = 16.sp,
                color = Color.Gray,
                modifier = Modifier.padding(bottom = 8.dp)
            )

            // Option 1: Quick Recovery (Direct Test)
            SelectionCard(
                title = "Quick Recovery",
                subtitle = "তাৎক্ষণিক এক্সাম দিয়ে দুর্বলতা কাটান",
                icon = Icons.Default.Bolt,
                color = amoledAccent(Color(0xFFEF4444)),
                onClick = { viewModel.startExam("Weak Area Recovery", count = 20) }
            )

            // Option 2: Detailed Analysis
            SelectionCard(
                title = "Weak Area Analysis",
                subtitle = "বিস্তারিত বিশ্লেষণ এবং টপিক-ভিত্তিক সমাধান",
                icon = Icons.Default.Analytics,
                color = amoledAccent(Color(0xFF6366F1)),
                onClick = { viewModel.navigateTo(MainScreen.WEAK_AREA_ANALYSIS) }
            )
        }
    }
}

@Composable
fun SelectionCard(
    title: String,
    subtitle: String,
    icon: ImageVector,
    color: Color,
    onClick: () -> Unit
) {
    Card(
        modifier = Modifier
            .fillMaxWidth()
            .height(140.dp)
            .clickable { onClick() },
        shape = RoundedCornerShape(24.dp),
        colors = CardDefaults.cardColors(containerColor = amoledSurface(Color.White)),
        elevation = CardDefaults.cardElevation(4.dp)
    ) {
        Row(
            modifier = Modifier
                .fillMaxSize()
                .padding(24.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            Box(
                modifier = Modifier
                    .size(64.dp)
                    .clip(RoundedCornerShape(16.dp))
                    .background(color.copy(alpha = 0.1f)),
                contentAlignment = Alignment.Center
            ) {
                Icon(icon, null, tint = color, modifier = Modifier.size(32.dp))
            }
            
            Spacer(Modifier.width(20.dp))
            
            Column {
                Text(title, fontWeight = FontWeight.Black, fontSize = 20.sp, color = amoledText(Color(0xFF1E293B)))
                Spacer(Modifier.height(4.dp))
                Text(subtitle, fontSize = 14.sp, color = Color.Gray, lineHeight = 20.sp)
            }
        }
    }
}
