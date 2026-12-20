package isr.offlineproject.bcsguru.ui.screens

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.grid.GridCells
import androidx.compose.foundation.lazy.grid.LazyVerticalGrid
import androidx.compose.foundation.lazy.grid.items
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.*
import androidx.compose.material.icons.automirrored.filled.TextSnippet
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.automirrored.filled.MenuBook
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import isr.offlineproject.bcsguru.ui.theme.LocalAppLanguage
import isr.offlineproject.bcsguru.ui.theme.t
import isr.offlineproject.bcsguru.utils.DictionaryBookmarks
import isr.offlineproject.bcsguru.utils.OfflineDictionary
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch
import isr.offlineproject.bcsguru.ui.theme.amoledAccent
import isr.offlineproject.bcsguru.ui.theme.amoledSurface
import isr.offlineproject.bcsguru.ui.theme.amoledText

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun DictionarySearchScreen(viewModel: isr.offlineproject.bcsguru.viewmodel.QuestionViewModel) {
    val context = LocalContext.current
    val isEnglish = LocalAppLanguage.current == "English"
    var searchQuery by remember { mutableStateOf("") }
    var selectedTab by remember { mutableStateOf(0) } // 0: Search, 1: Bookmarks
    var showResults by remember { mutableStateOf(false) }
    var exactMeaning by remember { mutableStateOf<String?>(null) }
    var autocompleteSuggestions by remember { mutableStateOf<List<Pair<String, String>>>(emptyList()) }
    var showAutocomplete by remember { mutableStateOf(false) }
    val scope = rememberCoroutineScope()
    var isBookmarkUpdated by remember { mutableStateOf(0) } // trigger for bookmark refresh

    // Refresh bookmarks when tab changes or bookmark is toggled
    val bookmarkedWords = remember(selectedTab, isBookmarkUpdated) {
        if (selectedTab == 1) DictionaryBookmarks.getAll(context) else emptyList()
    }

    Scaffold(
        topBar = {
            TopAppBar(
                title = {
                    Column {
                        Text(t("📖 ইংরেজি → বাংলা অভিধান"), fontWeight = FontWeight.Bold, fontSize = 16.sp)
                        Text(
                            if (isEnglish) "${OfflineDictionary.wordCount()} words · fully offline" else "অভিধানে ${OfflineDictionary.wordCount()}টি শব্দ · সম্পূর্ণ অফলাইন",
                            fontSize = 10.sp,
                            color = Color(0xFF94A3B8)
                        )
                    }
                },
                navigationIcon = {
                    IconButton(onClick = { viewModel.navigateTo(isr.offlineproject.bcsguru.viewmodel.MainScreen.HOME) }) {
                        Icon(Icons.AutoMirrored.Filled.ArrowBack, contentDescription = "Back")
                    }
                },
                colors = TopAppBarDefaults.topAppBarColors(
                    containerColor = MaterialTheme.colorScheme.surface,
                    titleContentColor = MaterialTheme.colorScheme.onSurface
                )
            )
        }
    ) { paddingValues ->
        Column(
            modifier = Modifier
                .fillMaxSize()
                .padding(paddingValues)
                .background(MaterialTheme.colorScheme.background)
        ) {
            // ── Tab Row: Search | Bookmarks ──
            TabRow(
                selectedTabIndex = selectedTab,
                containerColor = MaterialTheme.colorScheme.surface,
                contentColor = MaterialTheme.colorScheme.primary
            ) {
                Tab(
                    selected = selectedTab == 0,
                    onClick = { selectedTab = 0 },
                    text = {
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            Icon(Icons.Default.Search, null, modifier = Modifier.size(18.dp))
                            Spacer(Modifier.width(6.dp))
                            Text(t("শব্দ খুঁজুন"), fontWeight = FontWeight.Bold)
                        }
                    }
                )
                Tab(
                    selected = selectedTab == 1,
                    onClick = { selectedTab = 1 },
                    text = {
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            Icon(Icons.Default.Bookmark, null, modifier = Modifier.size(18.dp))
                            Spacer(Modifier.width(6.dp))
                            Text(if (isEnglish) "Saved (${DictionaryBookmarks.count(context)})" else "সংরক্ষিত (${DictionaryBookmarks.count(context)})", fontWeight = FontWeight.Bold)
                        }
                    }
                )
            }

            when (selectedTab) {
                // ── TAB 0: SEARCH ──
                0 -> {
                    // Search bar
                    Box(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(16.dp)
                    ) {
                        OutlinedTextField(
                            value = searchQuery,
                            onValueChange = { query ->
                                searchQuery = query
                                exactMeaning = null
                                showResults = false

                                if (query.length >= 2) {
                                    scope.launch {
                                        delay(150) // debounce
                                        autocompleteSuggestions = OfflineDictionary.searchByPrefix(query, 8)
                                        showAutocomplete = autocompleteSuggestions.isNotEmpty()
                                    }
                                } else {
                                    autocompleteSuggestions = emptyList()
                                    showAutocomplete = false
                                }
                            },
                            modifier = Modifier.fillMaxWidth(),
                            placeholder = { Text(t("ইংরেজি শব্দ লিখুন..."), fontSize = 14.sp) },
                            leadingIcon = { Icon(Icons.Default.Search, null, tint = amoledText(Color(0xFF6366F1))) },
                            trailingIcon = {
                                if (searchQuery.isNotEmpty()) {
                                    IconButton(onClick = {
                                        searchQuery = ""
                                        exactMeaning = null
                                        showResults = false
                                        autocompleteSuggestions = emptyList()
                                        showAutocomplete = false
                                    }) {
                                        Icon(Icons.Default.Close, null, tint = Color(0xFF94A3B8))
                                    }
                                }
                            },
                            shape = RoundedCornerShape(16.dp),
                            singleLine = true,

                        )
                    }

                    // Autocomplete dropdown
                    AnimatedVisibility(
                        visible = showAutocomplete && autocompleteSuggestions.isNotEmpty(),
                        enter = fadeIn(),
                        exit = fadeOut()
                    ) {
                        Card(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(horizontal = 16.dp),
                            shape = RoundedCornerShape(12.dp),
                            elevation = CardDefaults.cardElevation(4.dp),
                            colors = CardDefaults.cardColors(containerColor = amoledSurface(Color.White))
                        ) {
                            Column {
                                autocompleteSuggestions.forEach { (word, meaning) ->
                                    Surface(
                                        onClick = {
                                            searchQuery = word
                                            showAutocomplete = false
                                            exactMeaning = meaning
                                            showResults = true
                                        },
                                        modifier = Modifier.fillMaxWidth()
                                    ) {
                                        Row(
                                            modifier = Modifier
                                                .fillMaxWidth()
                                                .padding(horizontal = 16.dp, vertical = 12.dp),
                                            verticalAlignment = Alignment.CenterVertically
                                        ) {
                                            Icon(
                                                Icons.AutoMirrored.Filled.TextSnippet,
                                                null,
                                                tint = Color(0xFF94A3B8),
                                                modifier = Modifier.size(18.dp)
                                            )
                                            Spacer(Modifier.width(12.dp))
                                            Column(Modifier.weight(1f)) {
                                                Text(
                                                    word,
                                                    fontWeight = FontWeight.SemiBold,
                                                    fontSize = 14.sp,
                                                    color = amoledText(Color(0xFF1E293B))
                                                )
                                                Text(
                                                    meaning,
                                                    fontSize = 12.sp,
                                                    color = Color(0xFF64748B),
                                                    maxLines = 1,
                                                    overflow = TextOverflow.Ellipsis
                                                )
                                            }
                                        }
                                    }
                                }
                            }
                        }
                    }

                    // Exact meaning result
                    if (showResults && searchQuery.isNotBlank()) {
                        val word = searchQuery.trim().lowercase()
                        val meaning = exactMeaning ?: OfflineDictionary.lookup(word)
                        val isSaved = DictionaryBookmarks.isBookmarked(context, word)
                        val displayWord = word.replaceFirstChar { it.uppercase() }

                        Card(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(horizontal = 16.dp),
                            shape = RoundedCornerShape(20.dp),
                            colors = CardDefaults.cardColors(containerColor = amoledSurface(Color.White)),
                            elevation = CardDefaults.cardElevation(3.dp),
                            border = androidx.compose.foundation.BorderStroke(
                                1.dp,
                                if (meaning != null) amoledAccent(Color(0xFF6366F1)).copy(alpha = 0.2f) else amoledSurface(Color(0xFFFECACA))
                            )
                        ) {
                            Column(modifier = Modifier.padding(20.dp)) {
                                // Word header
                                Row(
                                    modifier = Modifier.fillMaxWidth(),
                                    verticalAlignment = Alignment.CenterVertically
                                ) {
                                    Box(
                                        modifier = Modifier
                                            .size(48.dp)
                                            .background(
                                                Brush.linearGradient(
                                                    listOf(amoledAccent(Color(0xFF6366F1)).copy(alpha = 0.15f), amoledAccent(Color(0xFF8B5CF6)).copy(alpha = 0.08f))
                                                ),
                                                RoundedCornerShape(14.dp)
                                            ),
                                        contentAlignment = Alignment.Center
                                    ) {
                                        Icon(
                                            Icons.Default.Translate,
                                            null,
                                            tint = amoledText(Color(0xFF6366F1)), modifier =  Modifier.size(24.dp)
                                        )
                                    }
                                    Spacer(Modifier.width(16.dp))
                                    Column(Modifier.weight(1f)) {
                                        Text(
                                            displayWord,
                                            fontWeight = FontWeight.Black,
                                            fontSize = 24.sp,
                                            color = amoledText(Color(0xFF1E293B))
                                        )
                                        if (meaning != null) {
                                            Text(
                                                "→ $meaning",
                                                fontSize = 16.sp,
                                                color = Color(0xFF475569),
                                                fontWeight = FontWeight.Medium
                                            )
                                        } else {
                                            Text(
                                                t("অর্থ পাওয়া যায়নি"),
                                                fontSize = 14.sp,
                                                color = amoledText(Color(0xFFDC2626)),
                                        )
                                        }
                                    }
                                    // Bookmark button
                                    IconButton(
                                        onClick = {
                                            if (meaning != null) {
                                                DictionaryBookmarks.toggle(context, word, meaning)
                                                isBookmarkUpdated++
                                            }
                                        },
                                        modifier = Modifier
                                            .size(44.dp)
                                            .background(
                                                if (isSaved) amoledSurface(Color(0xFFFEF2F2)) else amoledSurface(Color(0xFFF8FAFC)),
                                                CircleShape
                                            )
                                    ) {
                                        Icon(
                                            if (isSaved) Icons.Default.Favorite else Icons.Default.FavoriteBorder,
                                            if (isSaved) "Remove bookmark" else "Add bookmark",
                                            tint = if (isSaved) amoledAccent(Color(0xFFEF4444)) else amoledSurface(Color(0xFFCBD5E1)),
                                            modifier = Modifier.size(22.dp)
                                        )
                                    }
                                }

                                if (meaning != null) {
                                    Spacer(Modifier.height(16.dp))
                                    // Usage hint
                                    Surface(
                                        color = amoledSurface(Color(0xFFEEF2FF)),
                                        shape = RoundedCornerShape(10.dp)
                                    ) {
                                        Row(
                                            modifier = Modifier.fillMaxWidth().padding(12.dp),
                                            verticalAlignment = Alignment.CenterVertically
                                        ) {
                                            Icon(
                                                Icons.Default.Info,
                                                null,
                                                tint = amoledAccent(Color(0xFF6366F1)),
                                                modifier = Modifier.size(16.dp)
                                            )
                                            Spacer(Modifier.width(8.dp))
                                            Text(
                                                t("শব্দটি সংরক্ষণ করুন যাতে পরে দেখতে পারেন"),
                                                fontSize = 12.sp,
                                                color = amoledAccent(Color(0xFF4F46E5))
                                            )
                                        }
                                    }
                                }
                            }
                        }
                    } else if (showResults && searchQuery.isNotBlank()) {
                        // Empty result
                        Card(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(horizontal = 16.dp),
                            shape = RoundedCornerShape(12.dp),
                            colors = CardDefaults.cardColors(containerColor = amoledSurface(Color(0xFFFFF5F5)))
                        ) {
                            Column(
                                modifier = Modifier.fillMaxWidth().padding(24.dp),
                                horizontalAlignment = Alignment.CenterHorizontally
                            ) {
                                Icon(
                                    Icons.Default.FindInPage,
                                    null,
                                    tint = amoledAccent(Color(0xFFFCA5A5)),
                                    modifier = Modifier.size(36.dp)
                                )
                                Spacer(Modifier.height(8.dp))
                                Text(
                                    if (isEnglish) "No meaning found for \"$searchQuery\"" else "\"$searchQuery\" এর জন্য কোনো অর্থ পাওয়া যায়নি",
                                    fontSize = 13.sp,
                                    color = amoledAccent(Color(0xFFEF4444)),
                                    textAlign = TextAlign.Center
                                )
                            }
                        }
                    }

                    // Initial state — no search yet
                    if (!showResults && searchQuery.isBlank()) {
                        Column(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(32.dp),
                            horizontalAlignment = Alignment.CenterHorizontally
                        ) {
                            Spacer(Modifier.height(32.dp))
                            Icon(
                                Icons.AutoMirrored.Filled.MenuBook,
                                null,
                                tint = amoledText(Color(0xFFE2E8F0)),
                                modifier = Modifier.size(64.dp)
                            )
                            Spacer(Modifier.height(16.dp))
                            Text(
                                t("যেকোনো ইংরেজি শব্দ লিখুন"),
                                fontWeight = FontWeight.SemiBold,
                                fontSize = 16.sp,
                                color = Color(0xFF94A3B8)
                            )
                            Text(
                                t("অর্থ, ব্যবহার ও সংরক্ষণের জন্য"),
                                fontSize = 13.sp,
                                color = amoledText(Color(0xFFCBD5E1))
                            )
                            Spacer(Modifier.height(24.dp))
                            // Quick examples
                            Text(
                                t("উদাহরণ: education, freedom, knowledge"),
                                fontSize = 11.sp,
                                color = amoledText(Color(0xFFCBD5E1))
                            )
                        }
                    }
                }

                // ── TAB 1: BOOKMARKS ──
                1 -> {
                    if (bookmarkedWords.isEmpty()) {
                        // Empty state
                        Column(
                            modifier = Modifier
                                .fillMaxSize()
                                .padding(48.dp),
                            horizontalAlignment = Alignment.CenterHorizontally,
                            verticalArrangement = Arrangement.Center
                        ) {
                            Icon(
                                Icons.Default.BookmarkBorder,
                                null,
                                tint = amoledText(Color(0xFFE2E8F0)),
                                modifier = Modifier.size(56.dp)
                            )
                            Spacer(Modifier.height(12.dp))
                            Text(
                                t("কোনো শব্দ সংরক্ষিত নেই"),
                                fontWeight = FontWeight.Bold,
                                fontSize = 16.sp,
                                color = Color(0xFF94A3B8)
                            )
                            Text(
                                t("শব্দ খুঁজে পছন্দের শব্দ সংরক্ষণ করুন"),
                                fontSize = 12.sp,
                                color = amoledText(Color(0xFFCBD5E1))
                            )
                        }
                    } else {
                        // Clear all button
                        if (bookmarkedWords.isNotEmpty()) {
                            Row(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .padding(horizontal = 16.dp, vertical = 8.dp),
                                horizontalArrangement = Arrangement.SpaceBetween,
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Text(
                                    if (isEnglish) "${bookmarkedWords.size} words saved" else "${bookmarkedWords.size} টি শব্দ সংরক্ষিত",
                                    fontSize = 12.sp,
                                    color = Color(0xFF64748B),
                                    fontWeight = FontWeight.Medium
                                )
                                TextButton(
                                    onClick = {
                                        DictionaryBookmarks.clearAll(context)
                                        isBookmarkUpdated++
                                    }
                                ) {
                                    Icon(Icons.Default.DeleteSweep, null, modifier = Modifier.size(16.dp))
                                    Spacer(Modifier.width(4.dp))
                                    Text(t("সব মুছুন"), fontSize = 12.sp, color = amoledAccent(Color(0xFFEF4444)))
                                }
                            }
                        }

                        LazyColumn(
                            contentPadding = PaddingValues(horizontal = 16.dp, vertical = 8.dp),
                            verticalArrangement = Arrangement.spacedBy(6.dp),
                            modifier = Modifier.fillMaxSize()
                        ) {
                            items(bookmarkedWords, key = { it.first }) { (word, meaning) ->
                                BookmarkedWordRow(
                                    word = word,
                                    meaning = meaning,
                                    onRemove = {
                                        DictionaryBookmarks.remove(context, word)
                                        isBookmarkUpdated++
                                    },
                                    onSearch = {
                                        searchQuery = word
                                        exactMeaning = meaning
                                        showResults = true
                                        selectedTab = 0
                                    }
                                )
                            }
                            // Bottom spacer
                            item { Spacer(Modifier.height(80.dp)) }
                        }
                    }
                }
            }

            // Footer
            Spacer(Modifier.height(8.dp))
            Text(
                text = if (isEnglish) "${OfflineDictionary.wordCount()}+ words · fully offline · GPL-3.0" else "অভিধানে ${OfflineDictionary.wordCount()}+ শব্দ · সম্পূর্ণ অফলাইন · GPL-3.0",
                fontSize = 9.sp,
                color = amoledText(Color(0xFFCBD5E1)),
                textAlign = TextAlign.Center,
                modifier = Modifier.fillMaxWidth()
            )
            Spacer(Modifier.height(8.dp))
        }
    }
}

@Composable
private fun BookmarkedWordRow(
    word: String,
    meaning: String,
    onRemove: () -> Unit,
    onSearch: () -> Unit
) {
    Card(
        modifier = Modifier.fillMaxWidth(),
        shape = RoundedCornerShape(12.dp),
        colors = CardDefaults.cardColors(containerColor = amoledSurface(Color.White)),
        elevation = CardDefaults.cardElevation(1.dp),
        border = androidx.compose.foundation.BorderStroke(1.dp, amoledSurface(Color(0xFFF1F5F9)))
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 14.dp, vertical = 10.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            // Heart icon (filled)
            Icon(
                Icons.Default.Favorite,
                null,
                tint = amoledAccent(Color(0xFFEF4444)),
                modifier = Modifier.size(18.dp)
            )
            Spacer(Modifier.width(12.dp))
            Column(Modifier.weight(1f)) {
                Text(
                    word.replaceFirstChar { it.uppercase() },
                    fontWeight = FontWeight.SemiBold,
                    fontSize = 14.sp,
                    color = amoledText(Color(0xFF1E293B))
                )
                Text(
                    "→ $meaning",
                    fontSize = 12.sp,
                    color = Color(0xFF64748B),
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
            }
            // View button
            IconButton(
                onClick = onSearch,
                modifier = Modifier
                    .size(32.dp)
                    .background(amoledSurface(Color(0xFFF1F5F9)), CircleShape)
            ) {
                Icon(
                    Icons.Default.Visibility,
                    null,
                    tint = Color(0xFF64748B),
                    modifier = Modifier.size(16.dp)
                )
            }
            Spacer(Modifier.width(4.dp))
            // Remove button
            IconButton(
                onClick = onRemove,
                modifier = Modifier
                    .size(32.dp)
                    .background(amoledSurface(Color(0xFFFEF2F2)), CircleShape)
            ) {
                Icon(
                    Icons.Default.Close,
                    null,
                    tint = amoledAccent(Color(0xFFEF4444)),
                    modifier = Modifier.size(16.dp)
                )
            }
        }
    }
}
