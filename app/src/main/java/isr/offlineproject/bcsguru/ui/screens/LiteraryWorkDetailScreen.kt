package isr.offlineproject.bcsguru.ui.screens

import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.pager.HorizontalPager
import androidx.compose.foundation.pager.rememberPagerState
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.*
import androidx.compose.material.icons.filled.*
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import isr.offlineproject.bcsguru.data.AuthorStore
import isr.offlineproject.bcsguru.model.Author
import isr.offlineproject.bcsguru.model.LiteraryWork
import isr.offlineproject.bcsguru.viewmodel.MainScreen
import isr.offlineproject.bcsguru.viewmodel.QuestionViewModel
import isr.offlineproject.bcsguru.ui.theme.amoledAccent
import isr.offlineproject.bcsguru.ui.theme.amoledSurface
import isr.offlineproject.bcsguru.ui.theme.amoledText

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun LiteraryWorkDetailScreen(viewModel: QuestionViewModel) {
    val uiState by viewModel.uiState.collectAsState()
    val works = uiState.activeFilteredLiteraryWorks ?: uiState.literaryWorks
    val selectedWork = uiState.selectedLiteraryWork ?: return

    val initialPage = works.indexOfFirst { it.id == selectedWork.id }.coerceAtLeast(0)
    val pagerState = rememberPagerState(initialPage = initialPage) { works.size }

    // Sync ViewModel state when page changes
    LaunchedEffect(pagerState.currentPage) {
        if (pagerState.currentPage in works.indices) {
            val currentWork = works[pagerState.currentPage]
            viewModel.updateSelectedLiteraryWork(currentWork)
            viewModel.toggleReadLiteraryWork(currentWork.id)
        }
    }

    val currentWork = if (pagerState.currentPage in works.indices) works[pagerState.currentPage] else selectedWork
    val isSaved = uiState.savedLiteraryWorkIds.contains(currentWork.id)

    Scaffold(
        topBar = {
            TopAppBar(
                title = {
                    Column {
                        Text("সাহিত্যকর্মের বিস্তারিত", fontWeight = FontWeight.Bold, fontSize = 16.sp)
                        Text(
                            "${pagerState.currentPage + 1} / ${works.size}",
                            fontSize = 12.sp,
                            color = Color(0xFF64748B)
                        )
                    }
                },
                navigationIcon = {
                    IconButton(onClick = { viewModel.navigateBackFromDetail(MainScreen.LITERARY_WORK_LIST) }) {
                        Icon(Icons.AutoMirrored.Filled.ArrowBack, contentDescription = "Back")
                    }
                },
                actions = {
                    IconButton(onClick = { viewModel.toggleSavedLiteraryWork(currentWork.id) }) {
                        Icon(
                            imageVector = if (isSaved) Icons.Default.Bookmark else Icons.Default.BookmarkBorder,
                            contentDescription = "Save",
                            tint = if (isSaved) amoledText(Color(0xFFF59E0B)) else Color.Gray
                        )
                    }
                },
                colors = TopAppBarDefaults.topAppBarColors(
                    containerColor = amoledSurface(Color.White),
                    titleContentColor = Color(0xFF1E293B)
                )
            )
        },
        containerColor = amoledSurface(Color(0xFFF8FAFC))
    ) { padding ->
        HorizontalPager(
            state = pagerState,
            modifier = Modifier
                .fillMaxSize()
                .padding(padding)
        ) { page ->
            LiteraryWorkContent(
                work = works[page],
                // Link the work back to its author's profile page.
                onOpenAuthor = { author -> viewModel.selectAuthor(author) }
            )
        }
    }
}

@Composable
fun LiteraryWorkContent(
    work: LiteraryWork,
    onOpenAuthor: (Author) -> Unit = {}
) {
    val context = LocalContext.current
    // The work's `author` string may be spelled slightly differently from author.json;
    // AuthorStore resolves it with Unicode/ligature-tolerant matching.
    val author = remember(work.author) { AuthorStore.findAuthorByName(context, work.author) }

    LazyColumn(
        modifier = Modifier
            .fillMaxSize()
            .background(amoledSurface(Color(0xFFF8FAFC))),
        contentPadding = PaddingValues(16.dp),
        verticalArrangement = Arrangement.spacedBy(20.dp)
    ) {
        // Header Card
        item {
            Card(
                modifier = Modifier.fillMaxWidth(),
                colors = CardDefaults.cardColors(containerColor = amoledSurface(Color.White)),
                elevation = CardDefaults.cardElevation(2.dp),
                shape = RoundedCornerShape(20.dp)
            ) {
                Column(Modifier.padding(24.dp), horizontalAlignment = Alignment.CenterHorizontally) {
                    Surface(
                        color = amoledSurface(Color(0xFFEEF2FF)),
                        shape = RoundedCornerShape(16.dp),
                        modifier = Modifier.size(72.dp)
                    ) {
                        Box(contentAlignment = Alignment.Center) {
                            Icon(Icons.Default.AutoStories, null, tint = amoledText(Color(0xFF6366F1)), modifier = Modifier.size(36.dp))
                        }
                    }

                    Spacer(Modifier.height(16.dp))
                    Text(
                        text = work.title,
                        fontSize = 24.sp,
                        fontWeight = FontWeight.Black,
                        color = amoledText(Color(0xFF1E293B))
                    )
                    if (author != null) {
                        Spacer(Modifier.height(8.dp))
                        Surface(
                            color = amoledSurface(Color(0xFFEEF2FF)),
                            shape = RoundedCornerShape(20.dp),
                            modifier = Modifier.clickable { onOpenAuthor(author) }
                        ) {
                            Row(
                                modifier = Modifier.padding(horizontal = 14.dp, vertical = 7.dp),
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Icon(
                                    Icons.Default.Person,
                                    contentDescription = null,
                                    tint = amoledText(Color(0xFF6366F1)),
                                    modifier = Modifier.size(16.dp)
                                )
                                Spacer(Modifier.width(6.dp))
                                Text(
                                    text = work.author,
                                    fontSize = 15.sp,
                                    fontWeight = FontWeight.SemiBold,
                                    color = amoledText(Color(0xFF4F46E5))
                                )
                                Spacer(Modifier.width(6.dp))
                                Icon(
                                    Icons.AutoMirrored.Filled.ArrowForward,
                                    contentDescription = null,
                                    tint = amoledText(Color(0xFF6366F1)),
                                    modifier = Modifier.size(14.dp)
                                )
                            }
                        }
                        Text(
                            text = "লেখকের প্রোফাইল দেখুন",
                            fontSize = 11.sp,
                            color = Color(0xFF94A3B8),
                            modifier = Modifier.padding(top = 4.dp)
                        )
                    } else {
                        Text(
                            text = work.author,
                            fontSize = 16.sp,
                            color = Color(0xFF64748B),
                            modifier = Modifier.padding(top = 4.dp)
                        )
                    }

                    Spacer(Modifier.height(16.dp))
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.Center
                    ) {
                        DetailChip(icon = Icons.Default.Category, label = work.genre)
                        Spacer(Modifier.width(12.dp))
                        DetailChip(icon = Icons.Default.CalendarToday, label = work.publicationYear)
                    }
                }
            }
        }

        // Background Section
        if (work.background.isNotBlank()) {
            item {
                SectionCard(title = "প্রেক্ষাপট", icon = Icons.Default.Info) {
                    Text(
                        text = work.background,
                        fontSize = 15.sp,
                        color = amoledText(Color(0xFF334155)),
                        lineHeight = 24.sp
                    )
                }
            }
        }

        // Summary Section
        if (work.summary.isNotBlank()) {
            item {
                SectionCard(title = "সারাংশ", icon = Icons.AutoMirrored.Filled.MenuBook) {
                    Text(
                        text = work.summary,
                        fontSize = 15.sp,
                        color = amoledText(Color(0xFF334155)),
                        lineHeight = 24.sp
                    )
                }
            }
        }

        // Theme & Tone Section
        if (work.themeAndTone.isNotBlank()) {
            item {
                SectionCard(title = "মূলভাব ও সুর", icon = Icons.Default.MusicNote) {
                    Text(
                        text = work.themeAndTone,
                        fontSize = 15.sp,
                        color = amoledText(Color(0xFF334155)),
                        lineHeight = 24.sp
                    )
                }
            }
        }

        // Characters Section
        if (work.characters.isNotEmpty()) {
            item {
                SectionCard(title = "চরিত্রসমূহ", icon = Icons.Default.People) {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .horizontalScroll(rememberScrollState()),
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        work.characters.forEach { char ->
                            Surface(
                                color = amoledSurface(Color(0xFFF1F5F9)),
                                shape = RoundedCornerShape(8.dp)
                            ) {
                                Text(
                                    text = char,
                                    fontSize = 14.sp,
                                    color = Color(0xFF475569),
                                    modifier = Modifier.padding(horizontal = 12.dp, vertical = 6.dp)
                                )
                            }
                        }
                    }
                }
            }
        }

        // Quotations Section
        if (work.quotations.isNotEmpty()) {
            item {
                SectionCard(title = "গুরুত্বপূর্ণ উদ্ধৃতি", icon = Icons.Default.FormatQuote) {
                    Column(verticalArrangement = Arrangement.spacedBy(16.dp)) {
                        work.quotations.forEach { quote ->
                            Row(verticalAlignment = Alignment.Top) {
                                Icon(
                                    Icons.Default.FormatQuote,
                                    contentDescription = null,
                                    tint = amoledText(Color(0xFFCBD5E1)),
                                    modifier = Modifier.size(24.dp).padding(top = 4.dp)
                                )
                                Spacer(Modifier.width(8.dp))
                                Text(
                                    text = quote,
                                    fontSize = 15.sp,
                                    fontStyle = FontStyle.Italic,
                                    color = Color(0xFF475569),
                                    lineHeight = 24.sp
                                )
                            }
                        }
                    }
                }
            }
        }

        item { Spacer(Modifier.height(40.dp)) }
    }
}

@Composable
fun DetailChip(icon: androidx.compose.ui.graphics.vector.ImageVector, label: String) {
    Surface(
        color = amoledSurface(Color(0xFFF1F5F9)),
        shape = RoundedCornerShape(8.dp)
    ) {
        Row(
            modifier = Modifier.padding(horizontal = 12.dp, vertical = 6.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            Icon(icon, contentDescription = null, tint = Color(0xFF64748B), modifier = Modifier.size(16.dp))
            Spacer(Modifier.width(6.dp))
            Text(label, fontSize = 13.sp, color = Color(0xFF475569), fontWeight = FontWeight.Medium)
        }
    }
}

@Composable
fun SectionCard(
    title: String,
    icon: androidx.compose.ui.graphics.vector.ImageVector,
    content: @Composable () -> Unit
) {
    Card(
        modifier = Modifier.fillMaxWidth(),
        colors = CardDefaults.cardColors(containerColor = amoledSurface(Color.White)),
        elevation = CardDefaults.cardElevation(2.dp),
        shape = RoundedCornerShape(16.dp)
    ) {
        Column(Modifier.padding(20.dp)) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                Icon(icon, contentDescription = null, tint = amoledText(Color(0xFF6366F1)), modifier = Modifier.size(20.dp))
                Spacer(Modifier.width(8.dp))
                Text(
                    text = title,
                    fontSize = 16.sp,
                    fontWeight = FontWeight.Bold,
                    color = amoledText(Color(0xFF1E293B))
                )
            }
            Spacer(Modifier.height(16.dp))
            content()
        }
    }
}
