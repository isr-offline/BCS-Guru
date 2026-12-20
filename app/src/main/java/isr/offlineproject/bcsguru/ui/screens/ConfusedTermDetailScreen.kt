package isr.offlineproject.bcsguru.ui.screens

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.pager.HorizontalPager
import androidx.compose.foundation.pager.rememberPagerState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.*
import androidx.compose.material.icons.filled.Bookmark
import androidx.compose.material.icons.filled.BookmarkBorder
import androidx.compose.material.icons.filled.Info
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import isr.offlineproject.bcsguru.model.ConfusedTerm
import isr.offlineproject.bcsguru.model.ComparisonRow
import isr.offlineproject.bcsguru.viewmodel.MainScreen
import isr.offlineproject.bcsguru.viewmodel.QuestionViewModel
import isr.offlineproject.bcsguru.ui.theme.amoledAccent
import isr.offlineproject.bcsguru.ui.theme.amoledSurface
import isr.offlineproject.bcsguru.ui.theme.amoledText

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun ConfusedTermDetailScreen(viewModel: QuestionViewModel) {
    val uiState by viewModel.uiState.collectAsState()
    val terms = uiState.activeFilteredConfusedTerms ?: uiState.confusedTerms
    val selectedTerm = uiState.selectedConfusedTerm ?: return

    val initialPage = terms.indexOfFirst { it.id == selectedTerm.id }.coerceAtLeast(0)
    val pagerState = rememberPagerState(initialPage = initialPage) { terms.size }

    // Sync ViewModel state when page changes
    LaunchedEffect(pagerState.currentPage) {
        viewModel.updateSelectedConfusedTerm(terms[pagerState.currentPage])
    }

    Scaffold(
        topBar = {
            TopAppBar(
                title = { Text("বিস্তারিত তুলনা", fontWeight = FontWeight.Black) },
                navigationIcon = {
                    IconButton(onClick = { viewModel.navigateBackFromDetail(MainScreen.CONFUSED_TERM_LIST) }) {
                        Icon(Icons.AutoMirrored.Filled.ArrowBack, contentDescription = "Back")
                    }
                },
                actions = {
                    val isSaved = uiState.savedConfusedTermIds.contains(terms[pagerState.currentPage].id)
                    IconButton(onClick = { viewModel.toggleSavedConfusedTerm(terms[pagerState.currentPage].id) }) {
                        Icon(
                            if (isSaved) Icons.Default.Bookmark else Icons.Default.BookmarkBorder,
                            contentDescription = "Save",
                            tint = if (isSaved) amoledText(Color(0xFF6366F1)) else LocalContentColor.current
                        )
                    }
                }
            )
        }
    ) { paddingValues ->
        HorizontalPager(
            state = pagerState,
            modifier = Modifier
                .fillMaxSize()
                .padding(paddingValues)
        ) { page ->
            ConfusedTermContent(terms[page])
        }
    }
}

@Composable
fun ConfusedTermContent(term: ConfusedTerm) {
    val themeColor = isr.offlineproject.bcsguru.data.parseSafeColor(term.color)

    LazyColumn(
        modifier = Modifier
            .fillMaxSize()
            .background(amoledSurface(Color(0xFFF8FAFC))),
        contentPadding = PaddingValues(16.dp),
        verticalArrangement = Arrangement.spacedBy(16.dp)
    ) {
        // Header Card
        item {
            Card(
                modifier = Modifier.fillMaxWidth(),
                shape = RoundedCornerShape(24.dp),
                colors = CardDefaults.cardColors(containerColor = themeColor),
                elevation = CardDefaults.cardElevation(4.dp)
            ) {
                Column(
                    modifier = Modifier.padding(24.dp),
                    horizontalAlignment = Alignment.CenterHorizontally
                ) {
                    Surface(
                        color = Color.White.copy(alpha = 0.2f),
                        shape = CircleShape,
                        modifier = Modifier.padding(bottom = 12.dp)
                    ) {
                        Text(
                            text = term.category,
                            modifier = Modifier.padding(horizontal = 12.dp, vertical = 4.dp),
                            color = Color.White,
                            fontSize = 12.sp,
                            fontWeight = FontWeight.Bold
                        )
                    }
                    Text(
                        text = term.title,
                        color = Color.White,
                        fontSize = 22.sp,
                        fontWeight = FontWeight.Black,
                        textAlign = TextAlign.Center
                    )
                }
            }
        }

        // Info Card
        item {
            Card(
                modifier = Modifier.fillMaxWidth(),
                shape = RoundedCornerShape(24.dp),
                colors = CardDefaults.cardColors(containerColor = amoledSurface(Color.White)),
                elevation = CardDefaults.cardElevation(2.dp)
            ) {
                Row(
                    modifier = Modifier.padding(20.dp),
                    verticalAlignment = Alignment.Top
                ) {
                    Icon(
                        Icons.Default.Info,
                        null,
                        tint = themeColor,
                        modifier = Modifier.size(24.dp)
                    )
                    Spacer(Modifier.width(16.dp))
                    Text(
                        text = term.info,
                        fontSize = 15.sp,
                        lineHeight = 22.sp,
                        color = Color(0xFF475569)
                    )
                }
            }
        }

        // Comparison Table Header
        item {
            Text(
                "তুলনামূলক পার্থক্য",
                fontWeight = FontWeight.Black,
                fontSize = 18.sp,
                color = amoledText(Color(0xFF1E293B)),
                modifier = Modifier.padding(top = 8.dp)
            )
        }

        // The Table
        item {
            ComparisonTable(term, themeColor)
        }
        
        item { Spacer(Modifier.height(32.dp)) }
    }
}

@Composable
fun ComparisonTable(term: ConfusedTerm, themeColor: Color) {
    Card(
        modifier = Modifier.fillMaxWidth(),
        shape = RoundedCornerShape(20.dp),
        colors = CardDefaults.cardColors(containerColor = amoledSurface(Color.White)),
        elevation = CardDefaults.cardElevation(1.dp)
    ) {
        Column {
            // Table Header Row
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .background(themeColor.copy(alpha = 0.05f))
                    .padding(16.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                Box(Modifier.weight(0.8f)) {
                    Text("বৈশিষ্ট্য", fontWeight = FontWeight.Bold, color = themeColor, fontSize = 13.sp)
                }
                Box(Modifier.weight(1f)) {
                    Text(term.term1, fontWeight = FontWeight.Black, textAlign = TextAlign.Center, modifier = Modifier.fillMaxWidth(), fontSize = 14.sp)
                }
                Box(Modifier.weight(1f)) {
                    Text(term.term2, fontWeight = FontWeight.Black, textAlign = TextAlign.Center, modifier = Modifier.fillMaxWidth(), fontSize = 14.sp)
                }
            }
            
            HorizontalDivider(color = Color.LightGray.copy(alpha = 0.3f))
            
            // Grid Content
            term.comparisons.forEachIndexed { index, row ->
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 16.dp, vertical = 20.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Box(Modifier.weight(0.8f)) {
                        Text(row.property, fontWeight = FontWeight.Bold, color = Color(0xFF64748B), fontSize = 13.sp)
                    }
                    Box(Modifier.weight(1f).padding(horizontal = 4.dp)) {
                        Text(row.val1, fontSize = 14.sp, textAlign = TextAlign.Center, modifier = Modifier.fillMaxWidth(), color = amoledText(Color(0xFF334155)))
                    }
                    Box(Modifier.weight(1f).padding(horizontal = 4.dp)) {
                        Text(row.val2, fontSize = 14.sp, textAlign = TextAlign.Center, modifier = Modifier.fillMaxWidth(), color = amoledText(Color(0xFF334155)))
                    }
                }
                if (index < term.comparisons.size - 1) {
                    HorizontalDivider(modifier = Modifier.padding(horizontal = 16.dp), color = Color.LightGray.copy(alpha = 0.2f))
                }
            }
        }
    }
}
