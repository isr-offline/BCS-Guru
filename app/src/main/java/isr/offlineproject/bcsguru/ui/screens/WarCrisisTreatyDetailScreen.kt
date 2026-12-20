package isr.offlineproject.bcsguru.ui.screens

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.*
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
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import isr.offlineproject.bcsguru.viewmodel.MainScreen
import isr.offlineproject.bcsguru.viewmodel.QuestionViewModel

import androidx.compose.foundation.pager.HorizontalPager
import androidx.compose.foundation.pager.rememberPagerState
import isr.offlineproject.bcsguru.ui.theme.amoledAccent
import isr.offlineproject.bcsguru.ui.theme.amoledSurface
import isr.offlineproject.bcsguru.ui.theme.amoledText

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun WarCrisisTreatyDetailScreen(viewModel: QuestionViewModel) {
    val uiState by viewModel.uiState.collectAsState()
    val warCrisisTreaties = uiState.activeFilteredWarCrisisTreaties ?: uiState.warCrisisTreaties
    val initialItem = uiState.selectedWarCrisisTreaty ?: return
    
    val initialPage = warCrisisTreaties.indexOfFirst { it.id == initialItem.id }.coerceAtLeast(0)
    val pagerState = rememberPagerState(initialPage = initialPage) { warCrisisTreaties.size }
    
    // Sync external state when swiping
    LaunchedEffect(pagerState.currentPage) {
        viewModel.updateSelectedWarCrisisTreaty(warCrisisTreaties[pagerState.currentPage])
    }

    val item = warCrisisTreaties[pagerState.currentPage]
    val isSaved = uiState.savedWarCrisisTreatyIds.contains(item.id)
    val isRead = uiState.readWarCrisisTreatyIds.contains(item.id)
    val themeColor = Color(item.color)

    Scaffold(
        topBar = {
            TopAppBar(
                title = { Text(item.category, fontWeight = FontWeight.Bold) },
                navigationIcon = {
                    IconButton(onClick = { viewModel.navigateBackFromDetail(MainScreen.WAR_CRISIS_TREATY_LIST) }) {
                        Icon(Icons.AutoMirrored.Filled.ArrowBack, "Back")
                    }
                },
                actions = {
                    IconButton(onClick = { viewModel.toggleSavedWarCrisisTreaty(item.id) }) {
                        Icon(
                            imageVector = if (isSaved) Icons.Default.Bookmark else Icons.Default.BookmarkBorder,
                            contentDescription = "Save",
                            tint = if (isSaved) themeColor else MaterialTheme.colorScheme.onSurface
                        )
                    }
                }
            )
        },
        bottomBar = {
            Surface(
                modifier = Modifier.fillMaxWidth(),
                shadowElevation = 16.dp,
                color = MaterialTheme.colorScheme.surface
            ) {
                Button(
                    onClick = { 
                        viewModel.toggleReadWarCrisisTreaty(item.id) 
                        viewModel.navigateTo(MainScreen.WAR_CRISIS_TREATY_LIST)
                    },
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(16.dp)
                        .height(56.dp),
                    shape = RoundedCornerShape(16.dp),
                    colors = ButtonDefaults.buttonColors(
                        containerColor = if (isRead) amoledAccent(Color(0xFF10B981)) else themeColor
                    )
                ) {
                    Icon(if (isRead) Icons.Default.CheckCircle else Icons.Default.Done, null)
                    Spacer(Modifier.width(12.dp))
                    Text(
                        if (isRead) "সম্পন্ন করা হয়েছে" else "পড়া শেষ করেছি",
                        fontWeight = FontWeight.Bold,
                        fontSize = 16.sp
                    )
                }
            }
        }
    ) { paddingValues ->
        HorizontalPager(
            state = pagerState,
            modifier = Modifier
                .fillMaxSize()
                .padding(paddingValues)
        ) { page ->
            val pageItem = warCrisisTreaties[page]
            val scrollState = rememberScrollState()
            val pageThemeColor = Color(pageItem.color)
            
            Column(
                modifier = Modifier
                    .fillMaxSize()
                    .verticalScroll(scrollState)
                    .background(amoledSurface(Color(0xFFF8FAFC)))
            ) {
                // Premium Hero Header
                Box(
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(260.dp)
                        .background(
                            Brush.verticalGradient(
                                listOf(pageThemeColor, pageThemeColor.copy(alpha = 0.6f))
                            )
                        ),
                    contentAlignment = Alignment.Center
                ) {
                    Column(
                        horizontalAlignment = Alignment.CenterHorizontally,
                        modifier = Modifier.padding(24.dp)
                    ) {
                        Surface(
                            modifier = Modifier.size(90.dp),
                            shape = RoundedCornerShape(28.dp),
                            color = Color.White.copy(alpha = 0.2f),
                            border = androidx.compose.foundation.BorderStroke(1.dp, Color.White.copy(alpha = 0.3f))
                        ) {
                            Box(contentAlignment = Alignment.Center) {
                                Icon(pageItem.icon, null, tint = Color.White, modifier = Modifier.size(50.dp))
                            }
                        }
                        Spacer(Modifier.height(20.dp))
                        Text(
                            pageItem.title,
                            color = Color.White,
                            fontSize = 28.sp,
                            fontWeight = FontWeight.Black,
                            textAlign = TextAlign.Center
                        )
                        Text(
                            pageItem.period,
                            color = Color.White.copy(alpha = 0.9f),
                            fontSize = 18.sp,
                            fontWeight = FontWeight.Bold
                        )
                    }
                }

                // Overview Infographic Card
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .offset(y = (-30).dp)
                        .padding(horizontal = 16.dp)
                ) {
                    Card(
                        modifier = Modifier.fillMaxWidth(),
                        shape = RoundedCornerShape(32.dp),
                        colors = CardDefaults.cardColors(containerColor = amoledSurface(Color.White)),
                        elevation = CardDefaults.cardElevation(defaultElevation = 4.dp)
                    ) {
                        Column(Modifier.padding(24.dp)) {
                            Row(verticalAlignment = Alignment.CenterVertically) {
                                Box(
                                    modifier = Modifier
                                        .size(4.dp, 20.dp)
                                        .background(pageThemeColor, RoundedCornerShape(2.dp))
                                )
                                Spacer(Modifier.width(10.dp))
                                Text(
                                    "সংক্ষিপ্ত ব্রিফিং",
                                    fontWeight = FontWeight.Bold,
                                    fontSize = 16.sp,
                                    color = pageThemeColor
                                )
                            }
                            Spacer(Modifier.height(12.dp))
                            Text(
                                pageItem.description,
                                fontSize = 17.sp,
                                color = amoledText(Color(0xFF1E293B)),
                                lineHeight = 26.sp,
                                fontWeight = FontWeight.Medium
                            )
                            
                            Spacer(Modifier.height(24.dp))
                            
                            // Action/Type Badge
                            Row(horizontalArrangement = Arrangement.spacedBy(12.dp)) {
                                InfoBadge("শ্রেণী", pageItem.category, pageThemeColor)
                                InfoBadge("সময়কাল", pageItem.period, Color(0xFF64748B))
                            }
                        }
                    }
                    
                    Spacer(Modifier.height(24.dp))

                    // Detail Analysis Card
                    Card(
                        modifier = Modifier.fillMaxWidth(),
                        shape = RoundedCornerShape(32.dp),
                        colors = CardDefaults.cardColors(containerColor = amoledSurface(Color.White)),
                        elevation = CardDefaults.cardElevation(defaultElevation = 2.dp)
                    ) {
                        Column(Modifier.padding(24.dp)) {
                            Text(
                                "মূল আলোচনা",
                                fontWeight = FontWeight.Black,
                                fontSize = 20.sp,
                                color = amoledText(Color(0xFF1E293B))
                            )
                            Spacer(Modifier.height(16.dp))
                            Text(
                                pageItem.content,
                                fontSize = 16.sp,
                                color = Color(0xFF475569),
                                lineHeight = 28.sp
                            )
                        }
                    }

                    Spacer(Modifier.height(32.dp))

                    // Event Timeline Section
                    if (pageItem.incidents.isNotEmpty()) {
                        Text(
                            "গুরুত্বপূর্ণ ঘটনাক্রম (Milestones)",
                            fontWeight = FontWeight.Black,
                            fontSize = 20.sp,
                            color = amoledText(Color(0xFF1E293B)),
                            modifier = Modifier.padding(horizontal = 8.dp, vertical = 16.dp)
                        )
                        
                        Column(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(8.dp)
                        ) {
                            pageItem.incidents.forEachIndexed { index, incident ->
                                MilestoneItem(
                                    time = incident.time,
                                    title = incident.title,
                                    detail = incident.detail,
                                    isFirst = index == 0,
                                    isLast = index == pageItem.incidents.lastIndex,
                                    themeColor = pageThemeColor
                                )
                            }
                        }
                    }

                    Spacer(Modifier.height(40.dp))
                }
            }
        }
    }
}

@Composable
fun InfoBadge(label: String, value: String, color: Color) {
    Surface(
        color = color.copy(alpha = 0.05f),
        shape = RoundedCornerShape(12.dp),
        border = androidx.compose.foundation.BorderStroke(1.dp, color.copy(alpha = 0.1f))
    ) {
        Column(Modifier.padding(horizontal = 16.dp, vertical = 8.dp)) {
            Text(label, fontSize = 10.sp, color = color.copy(alpha = 0.6f), fontWeight = FontWeight.Bold)
            Text(value, fontSize = 13.sp, color = color, fontWeight = FontWeight.Black)
        }
    }
}

@Composable
fun MilestoneItem(
    time: String,
    title: String,
    detail: String,
    isFirst: Boolean,
    isLast: Boolean,
    themeColor: Color
) {
    Row(modifier = Modifier.fillMaxWidth()) {
        Column(
            horizontalAlignment = Alignment.CenterHorizontally,
            modifier = Modifier.width(40.dp)
        ) {
            Box(
                modifier = Modifier
                    .width(2.dp)
                    .height(16.dp)
                    .background(if (isFirst) Color.Transparent else Color.LightGray.copy(alpha = 0.5f))
            )
            Box(
                modifier = Modifier
                    .size(16.dp)
                    .border(3.dp, themeColor, CircleShape)
                    .background(amoledSurface(Color.White), CircleShape),
                contentAlignment = Alignment.Center
            ) {
                Box(modifier = Modifier.size(6.dp).background(themeColor, CircleShape))
            }
            Box(
                modifier = Modifier
                    .width(2.dp)
                    .weight(1f)
                    .background(if (isLast) Color.Transparent else Color.LightGray.copy(alpha = 0.5f))
            )
        }

        Column(modifier = Modifier.padding(bottom = 32.dp, start = 12.dp)) {
            Text(
                time,
                fontSize = 12.sp,
                fontWeight = FontWeight.Bold,
                color = themeColor,
                modifier = Modifier
                    .background(themeColor.copy(alpha = 0.08f), RoundedCornerShape(4.dp))
                    .padding(horizontal = 8.dp, vertical = 2.dp)
            )
            Spacer(Modifier.height(6.dp))
            Text(
                title,
                fontWeight = FontWeight.Black,
                fontSize = 18.sp,
                color = amoledText(Color(0xFF1E293B))
            )
            Spacer(Modifier.height(4.dp))
            Text(
                detail,
                fontSize = 14.sp,
                color = Color(0xFF64748B),
                lineHeight = 22.sp
            )
        }
    }
}
