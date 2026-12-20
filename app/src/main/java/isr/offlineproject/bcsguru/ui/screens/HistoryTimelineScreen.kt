package isr.offlineproject.bcsguru.ui.screens

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.ArrowBack
import androidx.compose.foundation.pager.HorizontalPager
import androidx.compose.foundation.pager.rememberPagerState
import androidx.compose.material.icons.filled.*
import androidx.compose.material.icons.automirrored.filled.*
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import isr.offlineproject.bcsguru.viewmodel.MainScreen
import isr.offlineproject.bcsguru.viewmodel.QuestionViewModel

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun HistoryTimelineScreen(viewModel: QuestionViewModel) {
    val uiState by viewModel.uiState.collectAsState()
    val context = androidx.compose.ui.platform.LocalContext.current
    val initialEvent = uiState.selectedHistoryEvent ?: return
    val allEvents = remember(initialEvent, uiState.activeFilteredHistoryEvents) {
        val baseList = uiState.activeFilteredHistoryEvents ?: isr.offlineproject.bcsguru.data.HistoryStore.getFullList(context)
        // Strictly isolate Bangladesh (NATIONAL) and International (INTERNATIONAL)
        val categoryFiltered = baseList.filter { it.category == initialEvent.category }
        if (categoryFiltered.isNotEmpty()) categoryFiltered else listOf(initialEvent)
    }
    
    val initialIndex = allEvents.indexOfFirst { it.id == initialEvent.id }.coerceAtLeast(0)
    val pagerState = rememberPagerState(initialPage = initialIndex) { allEvents.size }

    // Sync selection with pager
    LaunchedEffect(pagerState.currentPage) {
        viewModel.updateSelectedHistoryEvent(allEvents[pagerState.currentPage])
    }

    val currentEvent = allEvents[pagerState.currentPage]
    val isSaved = uiState.savedHistoryEventIds.contains(currentEvent.id)
    val isRead = uiState.readHistoryEventIds.contains(currentEvent.id)

    Scaffold(
        topBar = {
            TopAppBar(
                title = { 
                    Column {
                        Text(currentEvent.title, fontWeight = FontWeight.Bold, fontSize = 18.sp)
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            Surface(
                                color = Color(currentEvent.color).copy(alpha = 0.15f),
                                shape = RoundedCornerShape(4.dp)
                            ) {
                                Text(
                                    text = if (currentEvent.category == isr.offlineproject.bcsguru.model.HistoryCategory.NATIONAL) "বাংলাদেশ" else "আন্তর্জাতিক",
                                    fontSize = 11.sp,
                                    color = Color(currentEvent.color),
                                    fontWeight = FontWeight.Bold,
                                    modifier = Modifier.padding(horizontal = 6.dp, vertical = 2.dp)
                                )
                            }
                            Spacer(Modifier.width(6.dp))
                            Text(currentEvent.period, fontSize = 12.sp, color = Color(currentEvent.color), fontWeight = FontWeight.Bold)
                        }
                    }
                },
                navigationIcon = {
                    IconButton(onClick = { 
                        if (uiState.detailBackTarget != null) {
                            viewModel.navigateBackFromDetail(MainScreen.HISTORY_DISCOVERY)
                        } else {
                            val tabIndex = if (currentEvent.category == isr.offlineproject.bcsguru.model.HistoryCategory.NATIONAL) 0 else 1
                            viewModel.navigateToHistoryDiscovery(tabIndex)
                        }
                    }) {
                        Icon(Icons.AutoMirrored.Filled.ArrowBack, contentDescription = "Back")
                    }
                },
                actions = {
                    IconButton(onClick = { viewModel.toggleSavedHistoryEvent(currentEvent.id) }) {
                        Icon(
                            if (isSaved) Icons.Default.Favorite else Icons.Default.FavoriteBorder,
                            contentDescription = "Favorite",
                            tint = if (isSaved) Color.Red else LocalContentColor.current
                        )
                    }
                    IconButton(onClick = { viewModel.toggleReadHistoryEvent(currentEvent.id) }) {
                        Icon(
                            if (isRead) Icons.Default.CheckCircle else Icons.Default.RadioButtonUnchecked,
                            contentDescription = "Mark as Read",
                            tint = if (isRead) Color(0xFF10B981) else LocalContentColor.current
                        )
                    }
                },
                colors = TopAppBarDefaults.topAppBarColors(containerColor = MaterialTheme.colorScheme.background)
            )
        }
    ) { padding ->
        HorizontalPager(
            state = pagerState,
            modifier = Modifier.fillMaxSize().padding(padding)
        ) { pageIndex ->
            val event = allEvents[pageIndex]
            HistoryTimelineContent(event)
        }
    }
}

@Composable
fun HistoryTimelineContent(event: isr.offlineproject.bcsguru.model.HistoryEvent) {
    Column(
        modifier = Modifier
            .fillMaxSize()
            .verticalScroll(rememberScrollState())
            .padding(24.dp)
    ) {
        // ── Background / context passage — shown BEFORE the timeline ──
        if (event.background.isNotBlank()) {
            Text(
                "পটভূমি (Background)",
                fontWeight = FontWeight.Bold,
                fontSize = 14.sp,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )
            Spacer(Modifier.height(12.dp))
            Card(
                modifier = Modifier.fillMaxWidth(),
                shape = RoundedCornerShape(16.dp),
                colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceContainer),
                border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.35f)),
                elevation = CardDefaults.cardElevation(1.dp)
            ) {
                Row(Modifier.height(IntrinsicSize.Min)) {
                    // Theme-colored accent strip on the left
                    Box(
                        Modifier
                            .width(5.dp)
                            .fillMaxHeight()
                            .background(Color(event.color))
                    )
                    Column(Modifier.padding(16.dp)) {
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            Text("📜", fontSize = 15.sp)
                            Spacer(Modifier.width(8.dp))
                            Text(
                                event.title,
                                fontWeight = FontWeight.Bold,
                                fontSize = 15.sp,
                                color = MaterialTheme.colorScheme.onSurface
                            )
                        }
                        Spacer(Modifier.height(10.dp))
                        Text(
                            event.background,
                            fontSize = 14.sp,
                            lineHeight = 22.sp,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                }
            }
            Spacer(Modifier.height(28.dp))
        }

        Text(
            "ঘটনাক্রম (Timeline)", 
            fontWeight = FontWeight.Bold, 
            fontSize = 14.sp, 
            color = MaterialTheme.colorScheme.onSurfaceVariant,
            modifier = Modifier.padding(bottom = 24.dp)
        )

        // Modern Vertical Timeline
        Column {
            event.incidents.forEachIndexed { index, incident ->
                ModernTimelineItem(
                    incident = incident,
                    isFirst = index == 0,
                    isLast = index == event.incidents.lastIndex,
                    themeColor = Color(event.color)
                )
            }
        }
        
        Spacer(Modifier.height(40.dp))
    }
}

@Composable
fun ModernTimelineItem(
    incident: isr.offlineproject.bcsguru.model.TimelineIncident,
    isFirst: Boolean,
    isLast: Boolean,
    themeColor: Color
) {
    Row(modifier = Modifier.fillMaxWidth()) {
        // Timeline Visual Axis
        Column(
            horizontalAlignment = Alignment.CenterHorizontally,
            modifier = Modifier.width(40.dp)
        ) {
            // Top Line
            Box(
                modifier = Modifier
                    .width(2.dp)
                    .height(12.dp)
                    .background(if (isFirst) Color.Transparent else MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.5f))
            )
            // Node
            Box(
                modifier = Modifier
                    .size(12.dp)
                    .border(2.dp, themeColor, CircleShape)
                    .background(MaterialTheme.colorScheme.surface, CircleShape),
                contentAlignment = Alignment.Center
            ) {
                Box(modifier = Modifier.size(4.dp).background(themeColor, CircleShape))
            }
            // Bottom Line
            Box(
                modifier = Modifier
                    .width(2.dp)
                    .weight(1f)
                    .background(if (isLast) Color.Transparent else MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.5f))
            )
        }

        // Content
        Column(modifier = Modifier.padding(bottom = 24.dp, start = 8.dp)) {
            Text(
                incident.time, 
                fontSize = 12.sp, 
                fontWeight = FontWeight.Bold, 
                color = themeColor
            )
            Text(
                incident.title, 
                fontWeight = FontWeight.Bold, 
                fontSize = 15.sp, 
                color = MaterialTheme.colorScheme.onSurface
            )
            Text(
                incident.detail, 
                fontSize = 13.sp, 
                color = MaterialTheme.colorScheme.onSurfaceVariant,
                lineHeight = 18.sp
            )
        }
    }
}
