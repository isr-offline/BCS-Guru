package isr.offlineproject.bcsguru.ui.screens

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.*
import androidx.compose.material.icons.filled.*
import androidx.compose.foundation.pager.HorizontalPager
import androidx.compose.foundation.pager.rememberPagerState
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
import isr.offlineproject.bcsguru.ui.theme.amoledAccent
import isr.offlineproject.bcsguru.ui.theme.amoledSurface
import isr.offlineproject.bcsguru.ui.theme.amoledText

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun OrganizationDetailScreen(viewModel: QuestionViewModel) {
    val uiState by viewModel.uiState.collectAsState()
    val organizations = uiState.activeFilteredOrganizations ?: uiState.organizations
    val initialItem = uiState.selectedOrganization ?: return
    
    val initialPage = organizations.indexOfFirst { it.id == initialItem.id }.coerceAtLeast(0)
    val pagerState = rememberPagerState(initialPage = initialPage) { organizations.size }
    
    // Sync external state when swiping
    LaunchedEffect(pagerState.currentPage) {
        viewModel.updateSelectedOrganization(organizations[pagerState.currentPage])
    }

    val item = organizations[pagerState.currentPage]
    val isSaved = uiState.savedOrganizationIds.contains(item.id)
    val isRead = uiState.readOrganizationIds.contains(item.id)
    val themeColor = Color(item.color)

    Scaffold(
        topBar = {
            TopAppBar(
                title = { Text(item.category, fontWeight = FontWeight.Bold) },
                navigationIcon = {
                    IconButton(onClick = { viewModel.navigateBackFromDetail(MainScreen.ORGANIZATION_LIST) }) {
                        @Suppress("SpellCheckingInspection")
                        Icon(Icons.AutoMirrored.Filled.ArrowBack, "Back")
                    }
                },
                actions = {
                    IconButton(onClick = { viewModel.toggleSavedOrganization(item.id) }) {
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
                        viewModel.toggleReadOrganization(item.id) 
                        viewModel.navigateTo(MainScreen.ORGANIZATION_LIST)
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
                    @Suppress("SpellCheckingInspection")
                    Text(
                        if (isRead) "পড়া শেষ হয়েছে" else "পড়া শেষ করেছি",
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
            val pageItem = organizations[page]
            val scrollState = rememberScrollState()
            val pageThemeColor = Color(pageItem.color)
            
            Column(
                modifier = Modifier
                    .fillMaxSize()
                    .verticalScroll(scrollState)
                    .background(amoledSurface(Color(0xFFF8FAFC)))
            ) {
                // Hero Section
                Box(
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(280.dp)
                        .background(
                            Brush.verticalGradient(
                                listOf(pageThemeColor, pageThemeColor.copy(alpha = 0.7f))
                            )
                        ),
                    contentAlignment = Alignment.Center
                ) {
                    Column(
                        horizontalAlignment = Alignment.CenterHorizontally,
                        modifier = Modifier.padding(24.dp)
                    ) {
                        Surface(
                            modifier = Modifier.size(100.dp),
                            shape = RoundedCornerShape(32.dp),
                            color = Color.White.copy(alpha = 0.2f),
                            border = androidx.compose.foundation.BorderStroke(1.dp, Color.White.copy(alpha = 0.3f))
                        ) {
                            Box(contentAlignment = Alignment.Center) {
                                Icon(pageItem.icon, null, tint = Color.White, modifier = Modifier.size(56.dp))
                            }
                        }
                        Spacer(Modifier.height(20.dp))
                        Text(
                            pageItem.title,
                            color = Color.White,
                            fontSize = 32.sp,
                            fontWeight = FontWeight.Black,
                            textAlign = TextAlign.Center
                        )
                        Text(
                            pageItem.fullName,
                            color = Color.White.copy(alpha = 0.9f),
                            fontSize = 14.sp,
                            fontWeight = FontWeight.Bold,
                            textAlign = TextAlign.Center
                        )
                    }
                }

                // Stats Infographic Row
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .offset(y = (-40).dp)
                        .padding(horizontal = 16.dp),
                    horizontalArrangement = Arrangement.spacedBy(12.dp)
                ) {
                    @Suppress("SpellCheckingInspection")
                    StatCard("প্রতিষ্ঠা", pageItem.established, Icons.Default.Event, pageThemeColor, Modifier.weight(1f))
                    @Suppress("SpellCheckingInspection")
                    StatCard("সদর দপ্তর", pageItem.headquarters.split(",").first(), Icons.Default.LocationOn, pageThemeColor, Modifier.weight(1f))
                    @Suppress("SpellCheckingInspection")
                    StatCard("সদস্য", pageItem.members, Icons.Default.Groups, pageThemeColor, Modifier.weight(1f))
                }

                // Content Section
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 16.dp)
                        .offset(y = (-20).dp)
                ) {
                    // Description Card
                    Card(
                        modifier = Modifier.fillMaxWidth(),
                        shape = RoundedCornerShape(24.dp),
                        colors = CardDefaults.cardColors(containerColor = amoledSurface(Color.White)),
                        elevation = CardDefaults.cardElevation(defaultElevation = 2.dp)
                    ) {
                        Column(Modifier.padding(24.dp)) {
                            @Suppress("SpellCheckingInspection")
                            Text(
                                "পরিচয় ও পটভূমি",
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

                    Spacer(Modifier.height(24.dp))

                    // Information you should know (Key Facts) Section
                    if (pageItem.keyFacts.isNotEmpty()) {
                        @Suppress("SpellCheckingInspection")
                        Text(
                            "আপনার যা জানা থাকা প্রয়োজন",
                            fontWeight = FontWeight.Black,
                            fontSize = 20.sp,
                            color = amoledText(Color(0xFF1E293B)),
                            modifier = Modifier.padding(horizontal = 8.dp, vertical = 12.dp)
                        )
                        
                        pageItem.keyFacts.forEach { fact ->
                            InfoSectionItem(fact, pageThemeColor)
                            Spacer(Modifier.height(12.dp))
                        }
                        
                        Spacer(Modifier.height(12.dp))
                    }

                    // Objectives Section
                    if (pageItem.objectives.isNotEmpty()) {
                        @Suppress("SpellCheckingInspection")
                        Text(
                            "প্রধান লক্ষ্য ও উদ্দেশ্যসমূহ",
                            fontWeight = FontWeight.Black,
                            fontSize = 20.sp,
                            color = amoledText(Color(0xFF1E293B)),
                            modifier = Modifier.padding(horizontal = 8.dp, vertical = 12.dp)
                        )
                        
                        pageItem.objectives.forEach { objective ->
                            ObjectiveItem(objective, pageThemeColor)
                            Spacer(Modifier.height(12.dp))
                        }
                    }

                    Spacer(Modifier.height(32.dp))
                }
            }
        }
    }
}

@Composable
fun StatCard(label: String, value: String, icon: androidx.compose.ui.graphics.vector.ImageVector, color: Color, modifier: Modifier) {
    Card(
        modifier = modifier,
        shape = RoundedCornerShape(20.dp),
        colors = CardDefaults.cardColors(containerColor = amoledSurface(Color.White)),
        elevation = CardDefaults.cardElevation(4.dp)
    ) {
        Column(
            modifier = Modifier.padding(16.dp),
            horizontalAlignment = Alignment.CenterHorizontally
        ) {
            Icon(icon, null, tint = color, modifier = Modifier.size(24.dp))
            Spacer(Modifier.height(8.dp))
            Text(label, fontSize = 10.sp, color = Color.Gray, fontWeight = FontWeight.Bold)
            Text(
                value, 
                fontSize = 12.sp, 
                color = color, 
                fontWeight = FontWeight.Black,
                textAlign = TextAlign.Center,
                maxLines = 1
            )
        }
    }
}

@Composable
fun ObjectiveItem(text: String, color: Color) {
    Surface(
        modifier = Modifier.fillMaxWidth(),
        shape = RoundedCornerShape(16.dp),
        color = Color.White,
        border = androidx.compose.foundation.BorderStroke(1.dp, color.copy(alpha = 0.1f))
    ) {
        Row(Modifier.padding(16.dp), verticalAlignment = Alignment.CenterVertically) {
            Icon(Icons.Default.CheckCircle, null, tint = color, modifier = Modifier.size(20.dp))
            Spacer(Modifier.width(12.dp))
            Text(
                text,
                fontSize = 15.sp,
                color = Color(0xFF475569),
                lineHeight = 22.sp
            )
        }
    }
}
@Composable
fun InfoSectionItem(text: String, color: Color) {
    Surface(
        modifier = Modifier.fillMaxWidth(),
        shape = RoundedCornerShape(16.dp),
        color = color.copy(alpha = 0.05f),
        border = androidx.compose.foundation.BorderStroke(1.dp, color.copy(alpha = 0.1f))
    ) {
        Row(Modifier.padding(16.dp), verticalAlignment = Alignment.CenterVertically) {
            Icon(Icons.Default.Lightbulb, null, tint = color, modifier = Modifier.size(20.dp))
            Spacer(Modifier.width(12.dp))
            Text(
                text,
                fontSize = 15.sp,
                color = Color(0xFF475569),
                lineHeight = 22.sp,
                fontWeight = FontWeight.Medium
            )
        }
    }
}
