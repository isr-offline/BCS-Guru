package isr.offlineproject.bcsguru.ui.screens

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.foundation.pager.HorizontalPager
import androidx.compose.foundation.pager.rememberPagerState
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.*
import androidx.compose.material.icons.filled.*
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import isr.offlineproject.bcsguru.model.CurrentAffair
import isr.offlineproject.bcsguru.model.FlowchartStep
import isr.offlineproject.bcsguru.model.TimelineEvent
import isr.offlineproject.bcsguru.viewmodel.MainScreen
import isr.offlineproject.bcsguru.viewmodel.QuestionViewModel
import isr.offlineproject.bcsguru.ui.theme.amoledAccent
import isr.offlineproject.bcsguru.ui.theme.amoledText

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun CurrentAffairsDetailScreen(viewModel: QuestionViewModel, initialAffair: CurrentAffair) {
    val uiState by viewModel.uiState.collectAsState()
    val allAffairs = uiState.currentAffairs
    
    val initialIndex = allAffairs.indexOfFirst { it.id == initialAffair.id }.coerceAtLeast(0)
    val pagerState = rememberPagerState(initialPage = initialIndex) { allAffairs.size }

    // Sync selection with pager
    LaunchedEffect(pagerState.currentPage) {
        viewModel.updateSelectedCurrentAffair(allAffairs[pagerState.currentPage])
    }

    val currentAffair = allAffairs[pagerState.currentPage]
    val isSaved = uiState.savedCurrentAffairIds.contains(currentAffair.id)
    val isRead = uiState.readCurrentAffairIds.contains(currentAffair.id)

    Scaffold(
        topBar = {
            TopAppBar(
                title = { Text("বিস্তারিত তথ্য", fontWeight = FontWeight.Bold) },
                navigationIcon = {
                    IconButton(onClick = { viewModel.navigateToCurrentAffairsList() }) {
                        Icon(Icons.AutoMirrored.Filled.ArrowBack, contentDescription = "Back")
                    }
                },
                actions = {
                    IconButton(onClick = { viewModel.toggleSavedCurrentAffair(currentAffair.id) }) {
                        Icon(
                            if (isSaved) Icons.Default.Favorite else Icons.Default.FavoriteBorder,
                            contentDescription = "Favorite",
                            tint = if (isSaved) Color.Red else LocalContentColor.current
                        )
                    }
                    IconButton(onClick = { viewModel.toggleReadCurrentAffair(currentAffair.id) }) {
                        Icon(
                            if (isRead) Icons.Default.CheckCircle else Icons.Default.RadioButtonUnchecked,
                            contentDescription = "Mark as Read",
                            tint = if (isRead) amoledText(Color(0xFF10B981)) else LocalContentColor.current
                        )
                    }
                }
            )
        }
    ) { padding ->
        HorizontalPager(
            state = pagerState,
            modifier = Modifier.fillMaxSize().padding(padding)
        ) { pageIndex ->
            val affair = allAffairs[pageIndex]
            CurrentAffairDetailContent(affair)
        }
    }
}

@Composable
fun CurrentAffairDetailContent(affair: CurrentAffair) {
    Column(
        modifier = Modifier
            .fillMaxSize()
            .background(MaterialTheme.colorScheme.background)
            .verticalScroll(rememberScrollState())
    ) {
        // Header Section
        Box(
            modifier = Modifier
                .fillMaxWidth()
                .background(Color(affair.color).copy(alpha = 0.05f))
                .padding(24.dp)
        ) {
            Column(horizontalAlignment = Alignment.CenterHorizontally) {
                Surface(
                    shape = RoundedCornerShape(8.dp),
                    color = Color(affair.color).copy(alpha = 0.1f)
                ) {
                    Text(
                        text = affair.category,
                        modifier = Modifier.padding(horizontal = 12.dp, vertical = 6.dp),
                        fontSize = 12.sp,
                        color = Color(affair.color),
                        fontWeight = FontWeight.Bold
                    )
                }
                
                Spacer(Modifier.height(16.dp))
                
                Text(
                    text = affair.title,
                    fontSize = 22.sp,
                    fontWeight = FontWeight.Bold,
                    color = MaterialTheme.colorScheme.onSurface,
                    textAlign = TextAlign.Center,
                    lineHeight = 30.sp
                )
                
                Spacer(Modifier.height(8.dp))
                
                Text(
                    text = affair.date,
                    fontSize = 14.sp,
                    color = MaterialTheme.colorScheme.secondary
                )
            }
        }

        Column(modifier = Modifier.padding(16.dp)) {
            // Details Section
            SectionHeader(title = "মূল আলোচনা", icon = Icons.Default.Description, color = Color(affair.color))
            Card(
                modifier = Modifier.fillMaxWidth().padding(vertical = 8.dp),
                shape = RoundedCornerShape(12.dp),
                colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
                elevation = CardDefaults.cardElevation(1.dp)
            ) {
                Text(
                    text = affair.details,
                    modifier = Modifier.padding(16.dp),
                    fontSize = 15.sp,
                    lineHeight = 24.sp,
                    color = MaterialTheme.colorScheme.onSurface
                )
            }

            Spacer(Modifier.height(24.dp))

            // Flowchart Section
            if (affair.flowchart.isNotEmpty()) {
                SectionHeader(title = "ধাপসমূহ (Flowchart)", icon = Icons.Default.Timeline, color = Color(affair.color))
                Spacer(Modifier.height(8.dp))
                affair.flowchart.forEachIndexed { index, step ->
                    FlowStepItem(step, index == affair.flowchart.size - 1, Color(affair.color))
                }
            }

            Spacer(Modifier.height(24.dp))

            // Timeline Section
            if (affair.timeline.isNotEmpty()) {
                SectionHeader(title = "ঘটনাপ্রবাহ (Timeline)", icon = Icons.Default.Event, color = Color(affair.color))
                Spacer(Modifier.height(16.dp))
                affair.timeline.forEach { event ->
                    TimelineEventItem(event, Color(affair.color))
                }
            }
            
            Spacer(Modifier.height(32.dp))
        }
    }
}

@Composable
fun SectionHeader(title: String, icon: androidx.compose.ui.graphics.vector.ImageVector, color: Color) {
    Row(verticalAlignment = Alignment.CenterVertically) {
        Icon(icon, null, tint = color, modifier = Modifier.size(20.dp))
        Spacer(Modifier.width(8.dp))
        Text(
            text = title,
            fontSize = 18.sp,
            fontWeight = FontWeight.Bold,
            color = MaterialTheme.colorScheme.onSurface
        )
    }
}

@Composable
fun FlowStepItem(step: FlowchartStep, isLast: Boolean, color: Color) {
    Row(modifier = Modifier.fillMaxWidth()) {
        Column(horizontalAlignment = Alignment.CenterHorizontally) {
            Surface(
                shape = CircleShape,
                color = color,
                modifier = Modifier.size(12.dp)
            ) {}
            if (!isLast) {
                Box(
                    modifier = Modifier
                        .width(2.dp)
                        .height(60.dp)
                        .background(color.copy(alpha = 0.3f))
                )
            }
        }
        Spacer(Modifier.width(16.dp))
        Column(modifier = Modifier.padding(bottom = 24.dp)) {
            Text(
                text = step.step,
                fontSize = 16.sp,
                fontWeight = FontWeight.Bold,
                color = color
            )
            Spacer(Modifier.height(4.dp))
            Text(
                text = step.description,
                fontSize = 14.sp,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
                lineHeight = 20.sp
            )
        }
    }
}

@Composable
fun TimelineEventItem(event: TimelineEvent, color: Color) {
    Card(
        modifier = Modifier.fillMaxWidth().padding(bottom = 12.dp),
        shape = RoundedCornerShape(12.dp),
        colors = CardDefaults.cardColors(containerColor = color.copy(alpha = 0.05f)),
        border = androidx.compose.foundation.BorderStroke(1.dp, color.copy(alpha = 0.1f))
    ) {
        Row(modifier = Modifier.padding(16.dp)) {
            Column(modifier = Modifier.weight(1f)) {
                Text(
                    text = event.time,
                    fontSize = 13.sp,
                    fontWeight = FontWeight.Bold,
                    color = color
                )
                Spacer(Modifier.height(4.dp))
                Text(
                    text = event.title,
                    fontSize = 16.sp,
                    fontWeight = FontWeight.Bold,
                    color = MaterialTheme.colorScheme.onSurface
                )
                if (event.detail.isNotEmpty()) {
                    Spacer(Modifier.height(4.dp))
                    Text(
                        text = event.detail,
                        fontSize = 14.sp,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                        lineHeight = 20.sp
                    )
                }
            }
        }
    }
}
