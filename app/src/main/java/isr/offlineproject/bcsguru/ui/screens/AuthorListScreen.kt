package isr.offlineproject.bcsguru.ui.screens

import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.lazy.grid.GridCells
import androidx.compose.foundation.lazy.grid.LazyVerticalGrid
import androidx.compose.foundation.lazy.grid.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.*
import androidx.compose.material.icons.filled.*
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import isr.offlineproject.bcsguru.data.AuthorStore
import isr.offlineproject.bcsguru.model.Author
import isr.offlineproject.bcsguru.viewmodel.MainScreen
import isr.offlineproject.bcsguru.viewmodel.QuestionViewModel
import isr.offlineproject.bcsguru.ui.theme.amoledSurface
import isr.offlineproject.bcsguru.ui.theme.amoledText

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun AuthorListScreen(viewModel: QuestionViewModel) {
    val uiState by viewModel.uiState.collectAsState()
    var searchQuery by remember { mutableStateOf("") }
    var selectedCategoryFilter by rememberSaveable { mutableStateOf("সব") }
    val activeAuthorFilters = remember { mutableStateListOf<String>() }

    val context = androidx.compose.ui.platform.LocalContext.current
    val allAuthors = remember { AuthorStore.getAuthors(context) }
    val savedAuthorIds = uiState.savedAuthorIds

    fun getEraCategory(author: Author): String {
        val period = author.period
        return when {
            period.contains("খ্রিস্টীয়") || period.contains("প্রাচীন") || period.contains("মধ্যযুগ") ||
            author.profession.contains("সিদ্ধাচার্য") || author.profession.contains("পদাবলি") || author.profession.contains("মঙ্গলকাব্য") -> "প্রাচীন ও মধ্যযুগ"
            period.contains("১৯") || period.contains("১৮") -> "আধুনিক যুগ"
            else -> "আধুনিক যুগ"
        }
    }

    // Matching authors for search quick-add to filter
    val authorSearchSuggestions = remember(searchQuery, allAuthors, activeAuthorFilters.toList()) {
        if (searchQuery.isBlank() || searchQuery.trim().length < 2) emptyList()
        else allAuthors.filter {
            it.name.contains(searchQuery.trim(), ignoreCase = true) && !activeAuthorFilters.contains(it.name)
        }.take(5)
    }

    val filteredAuthors = remember(searchQuery, selectedCategoryFilter, activeAuthorFilters.toList(), savedAuthorIds) {
        allAuthors.filter { author ->
            val matchesAuthorChips = activeAuthorFilters.isEmpty() || activeAuthorFilters.contains(author.name)

            val matchesCategory = when (selectedCategoryFilter) {
                "সব" -> true
                "সংরক্ষিত" -> savedAuthorIds.contains(author.id)
                "প্রাচীন ও মধ্যযুগ" -> getEraCategory(author) == "প্রাচীন ও মধ্যযুগ"
                "আধুনিক যুগ" -> getEraCategory(author) == "আধুনিক যুগ"
                "কবি" -> author.profession.contains("কবি", ignoreCase = true)
                "ঔপন্যাসিক ও কথাশিল্পী" -> author.profession.contains("ঔপন্যাসিক", ignoreCase = true) || author.profession.contains("কথাশিল্পী", ignoreCase = true) || author.profession.contains("গল্পকার", ignoreCase = true)
                "নাট্যকার" -> author.profession.contains("নাট্যকার", ignoreCase = true)
                else -> true
            }

            val query = searchQuery.trim()
            val matchesSearch = if (query.isBlank()) true else {
                author.name.contains(query, ignoreCase = true) ||
                author.period.contains(query, ignoreCase = true) ||
                author.profession.contains(query, ignoreCase = true) ||
                author.achievement.contains(query, ignoreCase = true) ||
                author.works.any { it.name.contains(query, ignoreCase = true) || it.detail.contains(query, ignoreCase = true) }
            }

            matchesAuthorChips && matchesCategory && matchesSearch
        }
    }

    val categoryFilters = listOf(
        Pair("সব", allAuthors.size),
        Pair("সংরক্ষিত", allAuthors.count { savedAuthorIds.contains(it.id) }),
        Pair("প্রাচীন ও মধ্যযুগ", allAuthors.count { getEraCategory(it) == "প্রাচীন ও মধ্যযুগ" }),
        Pair("আধুনিক যুগ", allAuthors.count { getEraCategory(it) == "আধুনিক যুগ" }),
        Pair("কবি", allAuthors.count { it.profession.contains("কবি", ignoreCase = true) }),
        Pair("ঔপন্যাসিক ও কথাশিল্পী", allAuthors.count { it.profession.contains("ঔপন্যাসিক", ignoreCase = true) || it.profession.contains("কথাশিল্পী", ignoreCase = true) || it.profession.contains("গল্পকার", ignoreCase = true) }),
        Pair("নাট্যকার", allAuthors.count { it.profession.contains("নাট্যকার", ignoreCase = true) })
    )

    Scaffold(
        topBar = {
            TopAppBar(
                title = { 
                    Column {
                        Text("কাহিনি ও সাহিত্যিক", fontWeight = FontWeight.Bold, fontSize = 18.sp)
                        Text("${filteredAuthors.size} জন সাহিত্যিক", fontSize = 12.sp, color = MaterialTheme.colorScheme.onSurfaceVariant)
                    }
                },
                navigationIcon = {
                    IconButton(onClick = { viewModel.navigateTo(MainScreen.HOME) }) {
                        Icon(Icons.AutoMirrored.Filled.ArrowBack, contentDescription = "Back")
                    }
                },
                actions = {
                    if (activeAuthorFilters.isNotEmpty() || searchQuery.isNotEmpty() || selectedCategoryFilter != "সব") {
                        TextButton(onClick = {
                            searchQuery = ""
                            activeAuthorFilters.clear()
                            selectedCategoryFilter = "সব"
                        }) {
                            Text("রিসেট", fontWeight = FontWeight.Bold, fontSize = 13.sp)
                        }
                    }
                },
                colors = TopAppBarDefaults.topAppBarColors(containerColor = MaterialTheme.colorScheme.background)
            )
        }
    ) { padding ->
        Column(
            modifier = Modifier
                .fillMaxSize()
                .padding(padding)
                .padding(horizontal = 16.dp)
        ) {
            // Search Bar
            OutlinedTextField(
                value = searchQuery,
                onValueChange = { searchQuery = it },
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(vertical = 8.dp),
                placeholder = { Text("সাহিত্যিক, সময়কাল বা সাহিত্যকর্ম খুঁজুন...") },
                leadingIcon = { Icon(Icons.Default.Search, contentDescription = null) },
                trailingIcon = {
                    if (searchQuery.isNotEmpty()) {
                        IconButton(onClick = { searchQuery = "" }) {
                            Icon(Icons.Default.Close, contentDescription = "Clear")
                        }
                    }
                },
                shape = RoundedCornerShape(16.dp),
                colors = OutlinedTextFieldDefaults.colors(
                    focusedBorderColor = MaterialTheme.colorScheme.primary,
                    unfocusedBorderColor = MaterialTheme.colorScheme.outlineVariant
                ),
                singleLine = true
            )

            // Search Author Quick-Add Suggestions
            if (authorSearchSuggestions.isNotEmpty()) {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(vertical = 4.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text(
                        "ফিল্টারে যোগ করুন:",
                        fontSize = 12.sp,
                        fontWeight = FontWeight.Bold,
                        color = MaterialTheme.colorScheme.primary,
                        modifier = Modifier.padding(end = 6.dp)
                    )
                    LazyRow(
                        horizontalArrangement = Arrangement.spacedBy(6.dp)
                    ) {
                        items(authorSearchSuggestions) { suggestion ->
                            SuggestionChip(
                                onClick = {
                                    if (!activeAuthorFilters.contains(suggestion.name)) {
                                        activeAuthorFilters.add(suggestion.name)
                                    }
                                    searchQuery = ""
                                },
                                label = { Text("+ ${suggestion.name}", fontSize = 12.sp) }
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
                        .padding(vertical = 4.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text(
                        "নির্বাচিত ফিল্টার:",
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
                                    selectedContainerColor = MaterialTheme.colorScheme.primaryContainer,
                                    selectedLabelColor = MaterialTheme.colorScheme.onPrimaryContainer
                                )
                            )
                        }
                    }
                    TextButton(
                        onClick = { activeAuthorFilters.clear() },
                        contentPadding = PaddingValues(horizontal = 4.dp)
                    ) {
                        Text("সব মুছুন", fontSize = 11.sp, color = MaterialTheme.colorScheme.error)
                    }
                }
            }

            // Category & Era Filters Row
            LazyRow(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(vertical = 6.dp),
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                items(categoryFilters) { (catName, count) ->
                    val isSelected = selectedCategoryFilter == catName
                    FilterChip(
                        selected = isSelected,
                        onClick = { selectedCategoryFilter = catName },
                        label = { Text("$catName ($count)", fontSize = 12.sp, fontWeight = if (isSelected) FontWeight.Bold else FontWeight.Normal) },
                        leadingIcon = if (catName == "সংরক্ষিত") {
                            { Icon(Icons.Default.Bookmark, contentDescription = null, modifier = Modifier.size(14.dp)) }
                        } else null,
                        colors = FilterChipDefaults.filterChipColors(
                            selectedContainerColor = MaterialTheme.colorScheme.secondaryContainer,
                            selectedLabelColor = MaterialTheme.colorScheme.onSecondaryContainer
                        )
                    )
                }
            }

            Spacer(Modifier.height(6.dp))

            if (filteredAuthors.isEmpty()) {
                Box(Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
                    Column(horizontalAlignment = Alignment.CenterHorizontally) {
                        Icon(
                            Icons.Default.SearchOff,
                            contentDescription = null,
                            modifier = Modifier.size(48.dp),
                            tint = Color.Gray.copy(alpha = 0.5f)
                        )
                        Spacer(Modifier.height(8.dp))
                        Text("কোনো সাহিত্যিক খুঁজে পাওয়া যায়নি", color = Color.Gray)
                        if (activeAuthorFilters.isNotEmpty() || searchQuery.isNotEmpty() || selectedCategoryFilter != "সব") {
                            Spacer(Modifier.height(8.dp))
                            OutlinedButton(onClick = {
                                searchQuery = ""
                                activeAuthorFilters.clear()
                                selectedCategoryFilter = "সব"
                            }) {
                                Text("সব ফিল্টার সাফ করুন")
                            }
                        }
                    }
                }
            } else {
                val scrollState = androidx.compose.foundation.lazy.grid.rememberLazyGridState(
                    initialFirstVisibleItemIndex = uiState.authorScrollIndex
                )
                
                LaunchedEffect(scrollState.firstVisibleItemIndex) {
                    viewModel.updateAuthorScrollIndex(scrollState.firstVisibleItemIndex)
                }

                LazyVerticalGrid(
                    columns = GridCells.Fixed(1),
                    state = scrollState,
                    verticalArrangement = Arrangement.spacedBy(12.dp),
                    contentPadding = PaddingValues(bottom = 24.dp)
                ) {
                    items(filteredAuthors, key = { it.id }) { author ->
                        val isSaved = savedAuthorIds.contains(author.id)
                        val isFilterActive = activeAuthorFilters.contains(author.name)
                        AuthorItemCard(
                            author = author,
                            isSaved = isSaved,
                            isFilterActive = isFilterActive,
                            searchQuery = searchQuery,
                            onToggleSave = { viewModel.toggleSavedAuthor(author.id) },
                            onToggleFilter = {
                                if (isFilterActive) activeAuthorFilters.remove(author.name)
                                else activeAuthorFilters.add(author.name)
                            },
                            onClick = {
                                viewModel.selectAuthor(author, filteredAuthors)
                            }
                        )
                    }
                }
            }
        }
    }
}

@Composable
fun AuthorItemCard(
    author: Author,
    isSaved: Boolean,
    isFilterActive: Boolean,
    searchQuery: String,
    onToggleSave: () -> Unit,
    onToggleFilter: () -> Unit,
    onClick: () -> Unit
) {
    val themeColor = Color(author.color)

    // Check if any specific work was matched by search query
    val matchedWork = remember(searchQuery, author.works) {
        if (searchQuery.isBlank() || searchQuery.trim().length < 2) null
        else author.works.firstOrNull { 
            it.name.contains(searchQuery.trim(), ignoreCase = true) || 
            it.detail.contains(searchQuery.trim(), ignoreCase = true) 
        }
    }

    Card(
        modifier = Modifier
            .fillMaxWidth()
            .clickable(onClick = onClick),
        shape = RoundedCornerShape(16.dp),
        colors = CardDefaults.cardColors(containerColor = amoledSurface(Color.White)),
        elevation = CardDefaults.cardElevation(1.dp)
    ) {
        Column(modifier = Modifier.padding(16.dp)) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                Box(
                    modifier = Modifier
                        .size(48.dp)
                        .background(themeColor.copy(alpha = 0.1f), RoundedCornerShape(12.dp)),
                    contentAlignment = Alignment.Center
                ) {
                    Icon(author.icon, null, tint = themeColor, modifier = Modifier.size(24.dp))
                }
                
                Spacer(Modifier.width(14.dp))
                
                Column(modifier = Modifier.weight(1f)) {
                    Text(author.name, fontWeight = FontWeight.Bold, fontSize = 16.sp, color = amoledText(Color(0xFF1E293B)))
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Text(author.period, fontSize = 12.sp, color = Color.Gray)
                        if (author.profession.isNotBlank()) {
                            Text(" • ", fontSize = 12.sp, color = Color.Gray)
                            Text(author.profession, fontSize = 12.sp, color = Color.Gray, maxLines = 1, overflow = TextOverflow.Ellipsis)
                        }
                    }
                }

                // Filter pin icon button
                IconButton(
                    onClick = onToggleFilter,
                    modifier = Modifier.size(36.dp)
                ) {
                    Icon(
                        imageVector = Icons.Default.FilterAlt,
                        contentDescription = "Filter by this author",
                        tint = if (isFilterActive) MaterialTheme.colorScheme.primary else Color.Gray.copy(alpha = 0.4f),
                        modifier = Modifier.size(20.dp)
                    )
                }

                // Bookmark icon button
                IconButton(
                    onClick = onToggleSave,
                    modifier = Modifier.size(36.dp)
                ) {
                    Icon(
                        imageVector = if (isSaved) Icons.Default.Bookmark else Icons.Default.BookmarkBorder,
                        contentDescription = "Save Author",
                        tint = if (isSaved) themeColor else Color.Gray.copy(alpha = 0.6f),
                        modifier = Modifier.size(20.dp)
                    )
                }
            }

            // Matched Work Indicator
            if (matchedWork != null) {
                Spacer(Modifier.height(8.dp))
                Surface(
                    color = MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.5f),
                    shape = RoundedCornerShape(8.dp),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Row(
                        modifier = Modifier.padding(horizontal = 8.dp, vertical = 4.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Icon(Icons.AutoMirrored.Filled.MenuBook, contentDescription = null, modifier = Modifier.size(12.dp), tint = MaterialTheme.colorScheme.primary)
                        Spacer(Modifier.width(6.dp))
                        Text(
                            text = "রচনাবলী: ${matchedWork.name} (${matchedWork.type})",
                            fontSize = 11.sp,
                            fontWeight = FontWeight.Medium,
                            color = MaterialTheme.colorScheme.onPrimaryContainer
                        )
                    }
                }
            }

            if (author.works.isNotEmpty()) {
                Spacer(Modifier.height(8.dp))
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Box(
                        modifier = Modifier
                            .background(amoledSurface(Color(0xFFF1F5F9)), RoundedCornerShape(12.dp))
                            .padding(horizontal = 8.dp, vertical = 4.dp)
                    ) {
                        Text(
                            text = "${author.works.size} টি সাহিত্যকর্ম",
                            fontSize = 11.sp,
                            fontWeight = FontWeight.SemiBold,
                            color = Color(0xFF64748B)
                        )
                    }

                    if (author.achievement.isNotBlank()) {
                        Text(
                            text = author.achievement,
                            fontSize = 11.sp,
                            color = themeColor,
                            fontWeight = FontWeight.Medium,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                    }
                }
            }
        }
    }
}
