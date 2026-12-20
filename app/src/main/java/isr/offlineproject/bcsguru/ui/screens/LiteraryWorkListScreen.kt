package isr.offlineproject.bcsguru.ui.screens

import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.*
import androidx.compose.material.icons.automirrored.filled.*
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import isr.offlineproject.bcsguru.model.LiteraryWork
import isr.offlineproject.bcsguru.viewmodel.QuestionViewModel
import isr.offlineproject.bcsguru.ui.theme.amoledAccent
import isr.offlineproject.bcsguru.ui.theme.amoledSurface
import isr.offlineproject.bcsguru.ui.theme.amoledText

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun LiteraryWorkListScreen(viewModel: QuestionViewModel) {
    val uiState by viewModel.uiState.collectAsState()
    val works = uiState.literaryWorks
    var searchQuery by remember { mutableStateOf("") }
    var selectedFilter by remember { mutableStateOf("সবগুলো") }
    val filters = listOf("সবগুলো", "পঠিত", "সংরক্ষিত")

    val allAuthors = remember(works) { works.map { it.author }.distinct().sorted() }
    val activeAuthorFilters = remember { mutableStateListOf<String>() }

    val authorSuggestions = remember(searchQuery, allAuthors, activeAuthorFilters.toList()) {
        if (searchQuery.isBlank() || searchQuery.trim().length < 2) emptyList()
        else allAuthors.filter {
            it.contains(searchQuery.trim(), ignoreCase = true) && !activeAuthorFilters.contains(it)
        }.take(5)
    }

    val filteredWorks = works.filter { work ->
        val matchesAuthor = activeAuthorFilters.isEmpty() || activeAuthorFilters.contains(work.author)
        val query = searchQuery.trim()
        val matchesSearch = if (query.isBlank()) true else {
            work.title.contains(query, ignoreCase = true) || 
            work.author.contains(query, ignoreCase = true) ||
            work.genre.contains(query, ignoreCase = true)
        }
        val matchesFilter = when (selectedFilter) {
            "পঠিত" -> uiState.readLiteraryWorkIds.contains(work.id)
            "সংরক্ষিত" -> uiState.savedLiteraryWorkIds.contains(work.id)
            else -> true
        }
        matchesAuthor && matchesSearch && matchesFilter
    }

    Scaffold(
        topBar = {
            TopAppBar(
                title = { 
                    Column {
                        Text("সাহিত্যকর্ম", fontWeight = FontWeight.Bold, fontSize = 18.sp)
                        Text("${filteredWorks.size} টি সাহিত্যকর্ম", fontSize = 12.sp, color = Color(0xFF64748B))
                    }
                },
                navigationIcon = {
                    IconButton(onClick = { viewModel.navigateTo(isr.offlineproject.bcsguru.viewmodel.MainScreen.HOME) }) {
                        Icon(Icons.AutoMirrored.Filled.ArrowBack, contentDescription = "Back")
                    }
                },
                actions = {
                    if (activeAuthorFilters.isNotEmpty() || searchQuery.isNotEmpty() || selectedFilter != "সবগুলো") {
                        TextButton(onClick = {
                            searchQuery = ""
                            activeAuthorFilters.clear()
                            selectedFilter = "সবগুলো"
                        }) {
                            Text("রিসেট", fontWeight = FontWeight.Bold, fontSize = 13.sp)
                        }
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
        Column(
            modifier = Modifier
                .fillMaxSize()
                .padding(padding)
        ) {
            // Search Bar
            OutlinedTextField(
                value = searchQuery,
                onValueChange = { searchQuery = it },
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 16.dp, vertical = 8.dp),
                placeholder = { Text("সাহিত্যকর্ম বা লেখকের নাম খুঁজুন...") },
                leadingIcon = { Icon(Icons.Default.Search, null, tint = Color.Gray) },
                trailingIcon = {
                    if (searchQuery.isNotEmpty()) {
                        IconButton(onClick = { searchQuery = "" }) {
                            Icon(Icons.Default.Close, contentDescription = "Clear", tint = Color.Gray)
                        }
                    }
                },
                shape = RoundedCornerShape(12.dp),
                colors = OutlinedTextFieldDefaults.colors(
                    unfocusedBorderColor = Color.Transparent,
                    focusedBorderColor = amoledAccent(Color(0xFF6366F1)),
                    unfocusedContainerColor = Color.White,
                    focusedContainerColor = Color.White
                ),
                singleLine = true
            )

            // Search Author Quick-Add Suggestions
            if (authorSuggestions.isNotEmpty()) {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 16.dp, vertical = 4.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text(
                        "লেখক ফিল্টারে যোগ:",
                        fontSize = 12.sp,
                        fontWeight = FontWeight.Bold,
                        color = amoledAccent(Color(0xFF6366F1)),
                        modifier = Modifier.padding(end = 6.dp)
                    )
                    LazyRow(
                        horizontalArrangement = Arrangement.spacedBy(6.dp)
                    ) {
                        items(authorSuggestions) { author ->
                            SuggestionChip(
                                onClick = {
                                    if (!activeAuthorFilters.contains(author)) {
                                        activeAuthorFilters.add(author)
                                    }
                                    searchQuery = ""
                                },
                                label = { Text("+ $author", fontSize = 12.sp) }
                            )
                        }
                    }
                }
            }

            // Active Pinned Author Filters
            if (activeAuthorFilters.isNotEmpty()) {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 16.dp, vertical = 4.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text(
                        "লেখক ফিল্টার:",
                        fontSize = 12.sp,
                        fontWeight = FontWeight.Bold,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                        modifier = Modifier.padding(end = 6.dp)
                    )
                    LazyRow(
                        horizontalArrangement = Arrangement.spacedBy(6.dp),
                        modifier = Modifier.weight(1f)
                    ) {
                        items(activeAuthorFilters) { authorName ->
                            FilterChip(
                                selected = true,
                                onClick = { activeAuthorFilters.remove(authorName) },
                                label = { Text(authorName, fontSize = 12.sp, fontWeight = FontWeight.Bold) },
                                trailingIcon = {
                                    Icon(Icons.Default.Close, contentDescription = "Remove", modifier = Modifier.size(14.dp))
                                },
                                colors = FilterChipDefaults.filterChipColors(
                                    selectedContainerColor = amoledAccent(Color(0xFF6366F1)),
                                    selectedLabelColor = Color.White
                                )
                            )
                        }
                    }
                    TextButton(
                        onClick = { activeAuthorFilters.clear() },
                        contentPadding = PaddingValues(horizontal = 4.dp)
                    ) {
                        Text("মুছুন", fontSize = 11.sp, color = MaterialTheme.colorScheme.error)
                    }
                }
            }

            // Status Filter Chips
            LazyRow(
                contentPadding = PaddingValues(horizontal = 16.dp),
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                items(filters) { filter ->
                    FilterChip(
                        selected = selectedFilter == filter,
                        onClick = { selectedFilter = filter },
                        label = { Text(filter) },
                        colors = FilterChipDefaults.filterChipColors(
                            selectedContainerColor = amoledAccent(Color(0xFF6366F1)),
                            selectedLabelColor = Color.White
                        )
                    )
                }

                // Popular authors quick chips
                val popularAuthors = listOf("রবীন্দ্রনাথ ঠাকুর", "কাজী নজরুল ইসলাম", "বঙ্কিমচন্দ্র চট্টোপাধ্যায়", "শরৎচন্দ্র চট্টোপাধ্যায়", "মাইকেল মধুসূদন দত্ত", "জসীম উদ্দীন", "জীবনানন্দ দাশ")
                items(popularAuthors) { author ->
                    val isSelected = activeAuthorFilters.contains(author)
                    FilterChip(
                        selected = isSelected,
                        onClick = {
                            if (isSelected) activeAuthorFilters.remove(author)
                            else activeAuthorFilters.add(author)
                        },
                        label = { Text(author, fontSize = 12.sp) },
                        leadingIcon = if (isSelected) {
                            { Icon(Icons.Default.Check, contentDescription = null, modifier = Modifier.size(14.dp)) }
                        } else null,
                        colors = FilterChipDefaults.filterChipColors(
                            selectedContainerColor = MaterialTheme.colorScheme.primaryContainer,
                            selectedLabelColor = MaterialTheme.colorScheme.onPrimaryContainer
                        )
                    )
                }
            }

            Spacer(Modifier.height(8.dp))

            // Work List
            if (filteredWorks.isEmpty()) {
                Box(Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
                    Text("কোনো সাহিত্যকর্ম পাওয়া যায়নি", color = Color.Gray)
                }
            } else {
                LazyColumn(
                    contentPadding = PaddingValues(16.dp),
                    verticalArrangement = Arrangement.spacedBy(12.dp)
                ) {
                    itemsIndexed(filteredWorks) { index, work ->
                        LiteraryWorkCardItem(
                            work = work,
                            isRead = uiState.readLiteraryWorkIds.contains(work.id),
                            isSaved = uiState.savedLiteraryWorkIds.contains(work.id),
                            onClick = { viewModel.selectLiteraryWork(work, filteredWorks) },
                            onToggleSaved = { viewModel.toggleSavedLiteraryWork(work.id) }
                        )
                        
                        // Report scroll position when reaching the end
                        if (index == filteredWorks.lastIndex) {
                            LaunchedEffect(index) {
                                // optional: update scroll index if we want persistence
                            }
                        }
                    }
                }
            }
        }
    }
}

@Composable
fun LiteraryWorkCardItem(
    work: LiteraryWork,
    isRead: Boolean,
    isSaved: Boolean,
    onClick: () -> Unit,
    onToggleSaved: () -> Unit
) {
    Card(
        modifier = Modifier
            .fillMaxWidth()
            .clickable(onClick = onClick),
        shape = RoundedCornerShape(16.dp),
        colors = CardDefaults.cardColors(containerColor = amoledSurface(Color.White)),
        elevation = CardDefaults.cardElevation(2.dp)
    ) {
        Row(Modifier.padding(16.dp), verticalAlignment = Alignment.Top) {
            // Icon Background
            Box(
                modifier = Modifier
                    .size(48.dp)
                    .clip(CircleShape)
                    .background(amoledSurface(Color(0xFFEEF2FF))),
                contentAlignment = Alignment.Center
            ) {
                Icon(Icons.AutoMirrored.Filled.MenuBook, contentDescription = null, tint = amoledText(Color(0xFF6366F1)))
            }
            
            Spacer(Modifier.width(16.dp))
            
            Column(Modifier.weight(1f)) {
                Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = Alignment.Top) {
                    Text(
                        text = work.title,
                        fontWeight = FontWeight.Bold,
                        fontSize = 16.sp,
                        color = amoledText(Color(0xFF1E293B)),
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                        modifier = Modifier.weight(1f)
                    )
                    IconButton(
                        onClick = onToggleSaved,
                        modifier = Modifier.size(24.dp).padding(start = 8.dp)
                    ) {
                        Icon(
                            imageVector = if (isSaved) Icons.Default.Bookmark else Icons.Default.BookmarkBorder,
                            contentDescription = "Save",
                            tint = if (isSaved) amoledText(Color(0xFFF59E0B)) else Color.Gray,
                            modifier = Modifier.size(20.dp)
                        )
                    }
                }
                
                Text(
                    text = work.author,
                    fontSize = 14.sp,
                    color = Color.Gray,
                    modifier = Modifier.padding(top = 2.dp)
                )
                
                Spacer(Modifier.height(8.dp))
                
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Surface(
                        color = amoledSurface(Color(0xFFF1F5F9)),
                        shape = RoundedCornerShape(4.dp)
                    ) {
                        Text(
                            text = work.genre,
                            fontSize = 11.sp,
                            color = Color(0xFF64748B),
                            modifier = Modifier.padding(horizontal = 6.dp, vertical = 2.dp)
                        )
                    }
                    
                    Spacer(Modifier.width(8.dp))
                    
                    Surface(
                        color = amoledSurface(Color(0xFFF1F5F9)),
                        shape = RoundedCornerShape(4.dp)
                    ) {
                        Text(
                            text = work.publicationYear,
                            fontSize = 11.sp,
                            color = Color(0xFF64748B),
                            modifier = Modifier.padding(horizontal = 6.dp, vertical = 2.dp)
                        )
                    }
                    
                    if (isRead) {
                        Spacer(Modifier.weight(1f))
                        Icon(Icons.Default.CheckCircle, null, tint = amoledText(Color(0xFF10B981)), modifier = Modifier.size(16.dp))
                        Spacer(Modifier.width(4.dp))
                        Text("পঠিত", fontSize = 12.sp, color = amoledAccent(Color(0xFF10B981)), fontWeight = FontWeight.Medium)
                    }
                }
            }
        }
    }
}
