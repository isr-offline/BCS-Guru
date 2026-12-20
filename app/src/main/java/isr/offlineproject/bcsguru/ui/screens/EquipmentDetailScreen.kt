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
fun EquipmentDetailScreen(viewModel: QuestionViewModel) {
    val uiState by viewModel.uiState.collectAsState()
    val equipmentList = uiState.activeFilteredEquipment ?: uiState.equipmentList
    val initialItem = uiState.selectedEquipment ?: return
    
    val initialPage = equipmentList.indexOfFirst { it.id == initialItem.id }.coerceAtLeast(0)
    val pagerState = rememberPagerState(initialPage = initialPage) { equipmentList.size }
    
    // Sync external state when swiping
    LaunchedEffect(pagerState.currentPage) {
        viewModel.updateSelectedEquipment(equipmentList[pagerState.currentPage])
    }

    val item = equipmentList[pagerState.currentPage]
    val isSaved = uiState.savedEquipmentIds.contains(item.id)
    val isRead = uiState.readEquipmentIds.contains(item.id)
    val themeColor = Color(item.color)

    Scaffold(
        topBar = {
            TopAppBar(
                title = { Text(item.category, fontWeight = FontWeight.Bold) },
                navigationIcon = {
                    IconButton(onClick = { viewModel.navigateBackFromDetail(MainScreen.EQUIPMENT_LIST) }) {
                        Icon(Icons.AutoMirrored.Filled.ArrowBack, "Back")
                    }
                },
                actions = {
                    IconButton(onClick = { viewModel.toggleSavedEquipment(item.id) }) {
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
            @Suppress("SpellCheckingInspection")
            Surface(
                modifier = Modifier.fillMaxWidth(),
                shadowElevation = 16.dp,
                color = MaterialTheme.colorScheme.surface
            ) {
                Button(
                    onClick = { 
                        viewModel.toggleReadEquipment(item.id) 
                        viewModel.navigateTo(MainScreen.EQUIPMENT_LIST)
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
                    @Suppress("SpellCheckingInspection")
                    Spacer(Modifier.width(12.dp))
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
            val pageItem = equipmentList[page]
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
                            fontSize = 28.sp,
                            fontWeight = FontWeight.Black,
                            textAlign = TextAlign.Center
                        )
                        Text(
                            pageItem.subtitle,
                            color = Color.White.copy(alpha = 0.9f),
                            fontSize = 16.sp,
                            fontWeight = FontWeight.Bold,
                            textAlign = TextAlign.Center
                        )
                    }
                }

                // Stats row (Origin, Developer)
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .offset(y = (-40).dp)
                        .padding(horizontal = 16.dp),
                    horizontalArrangement = Arrangement.spacedBy(12.dp)
                ) {
                    StatCard("উৎপত্তি", pageItem.origin, Icons.Default.Public, pageThemeColor, Modifier.weight(1f))
                    StatCard("প্রস্তুতকারক", pageItem.developer.split(" ").first(), Icons.Default.Build, pageThemeColor, Modifier.weight(1f))
                }

                // Main Content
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

                    // Technical Specifications
                    if (pageItem.specs.isNotEmpty()) {
                        @Suppress("SpellCheckingInspection")
                        Text(
                            "প্রযুক্তিগত বৈশিষ্ট্য (Specs)",
                            fontWeight = FontWeight.Black,
                            fontSize = 20.sp,
                            color = amoledText(Color(0xFF1E293B)),
                            modifier = Modifier.padding(horizontal = 8.dp, vertical = 12.dp)
                        )
                        
                        pageItem.specs.forEach { (key, value) ->
                            SpecItem(key, value, pageThemeColor)
                            Spacer(Modifier.height(8.dp))
                        }
                    }

                    Spacer(Modifier.height(24.dp))

                    // Key Facts (Information you should know)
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
                    }

                    Spacer(Modifier.height(24.dp))

                    // Usage Section
                    if (pageItem.usage.isNotEmpty()) {
                        Card(
                            modifier = Modifier.fillMaxWidth(),
                            shape = RoundedCornerShape(24.dp),
                            colors = CardDefaults.cardColors(containerColor = pageThemeColor.copy(alpha = 0.05f)),
                            border = androidx.compose.foundation.BorderStroke(1.dp, pageThemeColor.copy(alpha = 0.1f))
                        ) {
                            Column(Modifier.padding(24.dp)) {
                                Row(verticalAlignment = Alignment.CenterVertically) {
                                    Icon(Icons.Default.Star, null, tint = pageThemeColor)
                                    Spacer(Modifier.width(12.dp))
                                    @Suppress("SpellCheckingInspection")
                                    Text(
                                        "কৌশলগত গুরুত্ব ও ব্যবহার",
                                        fontWeight = FontWeight.Black,
                                        fontSize = 18.sp,
                                        color = amoledText(Color(0xFF1E293B))
                                    )
                                }
                                Spacer(Modifier.height(12.dp))
                                Text(
                                    pageItem.usage,
                                    fontSize = 15.sp,
                                    color = Color(0xFF475569),
                                    lineHeight = 24.sp
                                )
                            }
                        }
                    }

                    Spacer(Modifier.height(32.dp))
                }
            }
        }
    }
}

@Composable
fun SpecItem(key: String, value: String, color: Color) {
    Surface(
        modifier = Modifier.fillMaxWidth(),
        shape = RoundedCornerShape(12.dp),
        color = Color.White,
        border = androidx.compose.foundation.BorderStroke(1.dp, Color.LightGray.copy(alpha = 0.5f))
    ) {
        Row(
            modifier = Modifier.padding(16.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            Text(key, fontWeight = FontWeight.Bold, color = Color.Gray, fontSize = 14.sp)
            Spacer(Modifier.weight(1f))
            Text(value, fontWeight = FontWeight.Black, color = color, fontSize = 14.sp)
        }
    }
}
