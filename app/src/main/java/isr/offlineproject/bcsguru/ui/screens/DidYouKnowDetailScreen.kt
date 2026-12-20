package isr.offlineproject.bcsguru.ui.screens

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.ArrowBack
import androidx.compose.material.icons.filled.Info
import androidx.compose.material.icons.filled.Share
import androidx.compose.foundation.pager.HorizontalPager
import androidx.compose.foundation.pager.rememberPagerState
import androidx.compose.material.icons.filled.*
import androidx.compose.material.icons.automirrored.filled.*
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
import isr.offlineproject.bcsguru.ui.theme.amoledText

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun DidYouKnowDetailScreen(viewModel: QuestionViewModel) {
    val uiState by viewModel.uiState.collectAsState()
    val context = androidx.compose.ui.platform.LocalContext.current
    val allFacts = uiState.activeFilteredDidYouKnow ?: remember { isr.offlineproject.bcsguru.data.DidYouKnowStore.getFullList(context) }
    
    val initialFact = uiState.selectedDidYouKnow ?: return
    val initialIndex = allFacts.indexOfFirst { it.id == initialFact.id }.coerceAtLeast(0)
    
    val pagerState = rememberPagerState(initialPage = initialIndex) { allFacts.size }
    
    // Sync selection with pager
    LaunchedEffect(pagerState.currentPage) {
        viewModel.updateSelectedDidYouKnow(allFacts[pagerState.currentPage])
    }

    val currentFact = allFacts[pagerState.currentPage]
    val isSaved = uiState.savedDidYouKnowIds.contains(currentFact.id)
    val isRead = uiState.readDidYouKnowIds.contains(currentFact.id)

    Scaffold(
        topBar = {
            TopAppBar(
                title = { Text("তথ্য বিস্তারিত", fontWeight = FontWeight.Bold) },
                navigationIcon = {
                    IconButton(onClick = { viewModel.navigateBackFromDetail(MainScreen.DID_YOU_KNOW_LIST) }) {
                        Icon(Icons.AutoMirrored.Filled.ArrowBack, contentDescription = "Back")
                    }
                },
                actions = {
                    IconButton(onClick = { viewModel.toggleSavedDidYouKnow(currentFact.id) }) {
                        Icon(
                            if (isSaved) Icons.Default.Favorite else Icons.Default.FavoriteBorder,
                            contentDescription = "Favorite",
                            tint = if (isSaved) Color.Red else LocalContentColor.current
                        )
                    }
                    IconButton(onClick = { viewModel.toggleReadDidYouKnow(currentFact.id) }) {
                        Icon(
                            if (isRead) Icons.Default.CheckCircle else Icons.Default.RadioButtonUnchecked,
                            contentDescription = "Mark as Read",
                            tint = if (isRead) amoledText(Color(0xFF10B981)) else LocalContentColor.current
                        )
                    }
                    IconButton(onClick = { /* Share logic */ }) {
                        Icon(Icons.Default.Share, contentDescription = "Share")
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
            val fact = allFacts[pageIndex]
            DidYouKnowDetailContent(fact)
        }
    }
}

@Composable
fun DidYouKnowDetailContent(fact: isr.offlineproject.bcsguru.model.DidYouKnow) {
    Column(
        modifier = Modifier
            .fillMaxSize()
            .verticalScroll(rememberScrollState())
    ) {
        Box(
            modifier = Modifier
                .fillMaxWidth()
                .height(240.dp)
                .background(
                    Brush.verticalGradient(
                        listOf(Color(fact.color).copy(alpha = 0.8f), Color(fact.color))
                    )
                ),
            contentAlignment = Alignment.Center
        ) {
            Column(horizontalAlignment = Alignment.CenterHorizontally) {
                Surface(
                    shape = RoundedCornerShape(24.dp),
                    color = Color.White.copy(alpha = 0.2f),
                    modifier = Modifier.size(80.dp)
                ) {
                    Box(contentAlignment = Alignment.Center) {
                        Icon(fact.icon, null, tint = Color.White, modifier = Modifier.size(40.dp))
                    }
                }
                Spacer(Modifier.height(16.dp))
                Text(
                    fact.category,
                    color = Color.White,
                    fontWeight = FontWeight.Bold,
                    fontSize = 14.sp,
                    modifier = Modifier
                        .background(Color.Black.copy(alpha = 0.2f), RoundedCornerShape(20.dp))
                        .padding(horizontal = 16.dp, vertical = 4.dp)
                )
            }
        }

        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(24.dp)
        ) {
            Text(
                fact.title,
                fontWeight = FontWeight.Black,
                fontSize = 24.sp,
                color = amoledText(Color(0xFF1E293B)),
                textAlign = TextAlign.Start
            )
            
            Spacer(Modifier.height(16.dp))
            
            HorizontalDivider(color = Color.LightGray.copy(alpha = 0.5f))
            
            Spacer(Modifier.height(24.dp))
            
            Text(
                fact.content,
                fontSize = 18.sp,
                lineHeight = 28.sp,
                color = Color(0xFF475569)
            )
            
            Spacer(Modifier.height(40.dp))
            
            // Motivation Quote or Tip
            Card(
                colors = CardDefaults.cardColors(containerColor = Color(fact.color).copy(alpha = 0.05f)),
                shape = RoundedCornerShape(16.dp),
                modifier = Modifier.fillMaxWidth()
            ) {
                Row(modifier = Modifier.padding(16.dp), verticalAlignment = Alignment.CenterVertically) {
                    Icon(Icons.Default.Info, null, tint = Color(fact.color))
                    Spacer(Modifier.width(12.dp))
                    Text(
                        "এই তথ্যটি BCS প্রিলিমিনারি পরীক্ষার সাধারণ জ্ঞান অংশের জন্য গুরুত্বপূর্ণ হতে পারে।",
                        fontSize = 12.sp,
                        color = Color(0xFF64748B)
                    )
                }
            }
        }
    }
}
