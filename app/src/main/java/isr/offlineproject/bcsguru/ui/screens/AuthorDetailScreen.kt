package isr.offlineproject.bcsguru.ui.screens

import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.pager.HorizontalPager
import androidx.compose.foundation.pager.rememberPagerState
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.*
import androidx.compose.material.icons.automirrored.filled.*
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import isr.offlineproject.bcsguru.data.LiteraryWorksStore
import isr.offlineproject.bcsguru.model.Author
import isr.offlineproject.bcsguru.model.LiteraryWork
import isr.offlineproject.bcsguru.viewmodel.MainScreen
import isr.offlineproject.bcsguru.viewmodel.QuestionViewModel
import isr.offlineproject.bcsguru.ui.theme.amoledAccent
import isr.offlineproject.bcsguru.ui.theme.amoledSurface
import isr.offlineproject.bcsguru.ui.theme.amoledText

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun AuthorDetailScreen(viewModel: QuestionViewModel, initialAuthor: Author) {
    val uiState by viewModel.uiState.collectAsState()
    val context = androidx.compose.ui.platform.LocalContext.current
    val allAuthors = uiState.activeFilteredAuthors ?: remember { isr.offlineproject.bcsguru.data.AuthorStore.getAuthors(context) }
    
    val initialIndex = allAuthors.indexOfFirst { it.id == initialAuthor.id }.coerceAtLeast(0)
    val pagerState = rememberPagerState(initialPage = initialIndex) { allAuthors.size }

    // Sync selection with pager
    LaunchedEffect(pagerState.currentPage) {
        viewModel.updateSelectedAuthor(allAuthors[pagerState.currentPage])
    }

    val currentAuthor = allAuthors[pagerState.currentPage]
    val isSaved = uiState.savedAuthorIds.contains(currentAuthor.id)
    val isRead = uiState.readAuthorIds.contains(currentAuthor.id)

    Scaffold(
        topBar = {
            TopAppBar(
                title = { Text(currentAuthor.name, fontWeight = FontWeight.Bold) },
                navigationIcon = {
                    IconButton(onClick = { viewModel.navigateBackFromDetail(MainScreen.AUTHOR_LIST) }) {
                        Icon(Icons.AutoMirrored.Filled.ArrowBack, contentDescription = "Back")
                    }
                },
                actions = {
                    IconButton(onClick = { viewModel.toggleSavedAuthor(currentAuthor.id) }) {
                        Icon(
                            if (isSaved) Icons.Default.Favorite else Icons.Default.FavoriteBorder,
                            contentDescription = "Favorite",
                            tint = if (isSaved) Color.Red else LocalContentColor.current
                        )
                    }
                    IconButton(onClick = { viewModel.toggleReadAuthor(currentAuthor.id) }) {
                        Icon(
                            if (isRead) Icons.Default.CheckCircle else Icons.Default.RadioButtonUnchecked,
                            contentDescription = "Mark as Read",
                            tint = if (isRead) amoledText(Color(0xFF10B981)) else LocalContentColor.current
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
            val author = allAuthors[pageIndex]
            AuthorDetailContent(
                author = author,
                // Open the matching সাহিত্যকর্ম detail, paging within this author's books.
                onOpenWork = { work, authorWorks -> viewModel.selectLiteraryWork(work, authorWorks) }
            )
        }
    }
}

@Composable
fun AuthorDetailContent(
    author: Author,
    onOpenWork: (LiteraryWork, List<LiteraryWork>) -> Unit = { _, _ -> }
) {
    val context = LocalContext.current

    // Books listed on this page that also have a full সাহিত্যকর্ম detail page.
    // `workLinks` maps each listed work to its detail entry; `linkedWorks` is the same set
    // in page order, used as the pager list so swiping stays inside this author's works.
    val (workLinks, linkedWorks) = remember(author.id, author.works.size) {
        val links = author.works
            .mapNotNull { work ->
                LiteraryWorksStore.findByTitle(context, work.name, author.name)?.let { work to it }
            }
            .toMap()
        links to author.works.mapNotNull { links[it] }
    }

    LazyColumn(
        modifier = Modifier
            .fillMaxSize()
            .background(amoledSurface(Color(0xFFF8FAFC))), // Light background
        contentPadding = PaddingValues(bottom = 24.dp)
    ) {
        item {
            // Header Profile Section
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .background(amoledSurface(Color.White))
                    .padding(24.dp),
                horizontalAlignment = Alignment.CenterHorizontally
            ) {
                Box(
                    modifier = Modifier
                        .size(100.dp)
                        .background(Color(author.color).copy(alpha = 0.1f), CircleShape),
                    contentAlignment = Alignment.Center
                ) {
                    Icon(
                        imageVector = author.icon,
                        contentDescription = null,
                        tint = Color(author.color),
                        modifier = Modifier.size(50.dp)
                    )
                }
                
                Spacer(Modifier.height(16.dp))
                
                Text(
                    text = author.name,
                    fontSize = 24.sp,
                    fontWeight = FontWeight.Bold,
                    color = amoledText(Color(0xFF1E293B))
                )
                
                Text(
                    text = if (author.profession.isNotBlank()) "${author.profession} • ${author.period}" else author.period,
                    fontSize = 14.sp,
                    color = Color.Gray,
                    modifier = Modifier.padding(top = 4.dp)
                )
                
                if (author.achievement.isNotBlank()) {
                    Spacer(Modifier.height(8.dp))
                    Box(
                        modifier = Modifier
                            .background(Color(author.color).copy(alpha = 0.15f), RoundedCornerShape(16.dp))
                            .padding(horizontal = 12.dp, vertical = 6.dp)
                    ) {
                        Text(
                            text = "🏆 ${author.achievement}",
                            fontSize = 13.sp,
                            fontWeight = FontWeight.SemiBold,
                            color = Color(author.color)
                        )
                    }
                }
                
                Spacer(Modifier.height(24.dp))
                
                Text(
                    text = author.description,
                    fontSize = 15.sp,
                    color = Color(0xFF475569),
                    textAlign = TextAlign.Center,
                    lineHeight = 22.sp
                )
            }
        }
        
        if (author.works.isNotEmpty()) {
            item {
                Column(modifier = Modifier.padding(start = 24.dp, end = 24.dp, top = 24.dp, bottom = 12.dp)) {
                    Text(
                        text = "উল্লেখযোগ্য সাহিত্যকর্ম",
                        fontSize = 18.sp,
                        fontWeight = FontWeight.Bold,
                        color = amoledText(Color(0xFF1E293B))
                    )
                    if (linkedWorks.isNotEmpty()) {
                        Text(
                            text = "${linkedWorks.size}টির পূর্ণাঙ্গ বিবরণ আছে — কার্ডে ট্যাপ করুন",
                            fontSize = 12.sp,
                            color = Color(0xFF64748B)
                        )
                    }
                }
            }
            
            items(author.works, key = { "${author.id}:${it.name}:${it.type}" }) { work ->
                val linkedWork = workLinks[work]
                Card(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 16.dp, vertical = 6.dp)
                        .then(
                            if (linkedWork != null) {
                                Modifier.clickable { onOpenWork(linkedWork, linkedWorks) }
                            } else {
                                Modifier
                            }
                        ),
                    shape = RoundedCornerShape(12.dp),
                    colors = CardDefaults.cardColors(containerColor = amoledSurface(Color.White)),
                    elevation = CardDefaults.cardElevation(defaultElevation = 0.dp)
                ) {
                    Column(
                        modifier = Modifier.padding(16.dp)
                    ) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Text(
                                text = work.name,
                                fontWeight = FontWeight.Bold,
                                fontSize = 16.sp,
                                color = amoledText(Color(0xFF1E293B)),
                                modifier = Modifier.weight(1f)
                            )
                            Box(
                                modifier = Modifier
                                    .background(
                                        Color(author.color).copy(alpha = 0.1f), 
                                        RoundedCornerShape(8.dp)
                                    )
                                    .padding(horizontal = 10.dp, vertical = 4.dp)
                            ) {
                                Text(
                                    text = work.type,
                                    fontSize = 12.sp,
                                    fontWeight = FontWeight.SemiBold,
                                    color = Color(author.color)
                                )
                            }
                            if (linkedWork != null) {
                                Spacer(Modifier.width(6.dp))
                                Icon(
                                    Icons.AutoMirrored.Filled.ArrowForward,
                                    contentDescription = "সাহিত্যকর্মের বিস্তারিত",
                                    tint = Color(author.color),
                                    modifier = Modifier.size(18.dp)
                                )
                            }
                        }
                        
                        Spacer(Modifier.height(8.dp))
                        
                        Text(
                            text = work.detail,
                            fontSize = 14.sp,
                            color = Color(0xFF475569),
                            lineHeight = 20.sp
                        )

                        // Extra exam-oriented paragraph (characters, themes, why it matters).
                        if (work.literaryInfo.isNotBlank()) {
                            Spacer(Modifier.height(10.dp))
                            Column(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .background(
                                        Color(author.color).copy(alpha = 0.06f),
                                        RoundedCornerShape(10.dp)
                                    )
                                    .padding(horizontal = 12.dp, vertical = 10.dp)
                            ) {
                                Row(verticalAlignment = Alignment.CenterVertically) {
                                    Icon(
                                        Icons.Default.Lightbulb,
                                        contentDescription = null,
                                        tint = Color(author.color),
                                        modifier = Modifier.size(14.dp)
                                    )
                                    Spacer(Modifier.width(6.dp))
                                    Text(
                                        text = "পরীক্ষার জন্য গুরুত্বপূর্ণ",
                                        fontSize = 12.sp,
                                        fontWeight = FontWeight.Bold,
                                        color = Color(author.color)
                                    )
                                }
                                Spacer(Modifier.height(6.dp))
                                Text(
                                    text = work.literaryInfo,
                                    fontSize = 13.sp,
                                    color = Color(0xFF475569),
                                    lineHeight = 19.sp
                                )
                            }
                        }

                        if (linkedWork != null) {
                            Spacer(Modifier.height(10.dp))
                            Row(verticalAlignment = Alignment.CenterVertically) {
                                Icon(
                                    Icons.AutoMirrored.Filled.MenuBook,
                                    contentDescription = null,
                                    tint = Color(author.color),
                                    modifier = Modifier.size(14.dp)
                                )
                                Spacer(Modifier.width(6.dp))
                                Text(
                                    text = "বিস্তারিত দেখুন",
                                    fontSize = 12.sp,
                                    fontWeight = FontWeight.SemiBold,
                                    color = Color(author.color)
                                )
                            }
                        }
                    }
                }
            }
        } else {
            item {
                Box(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(32.dp),
                    contentAlignment = Alignment.Center
                ) {
                    Text(
                        "কোনো সাহিত্যকর্মের তথ্য যোগ করা হয়নি", 
                        color = Color.Gray,
                        fontSize = 14.sp
                    )
                }
            }
        }
    }
}
