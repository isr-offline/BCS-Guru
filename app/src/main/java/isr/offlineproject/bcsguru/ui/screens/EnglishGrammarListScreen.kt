package isr.offlineproject.bcsguru.ui.screens

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.grid.GridCells
import androidx.compose.foundation.lazy.grid.LazyVerticalGrid
import androidx.compose.foundation.lazy.grid.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.*
import androidx.compose.material.icons.automirrored.filled.*
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import isr.offlineproject.bcsguru.viewmodel.MainScreen
import isr.offlineproject.bcsguru.viewmodel.QuestionViewModel
import isr.offlineproject.bcsguru.ui.theme.amoledAccent
import isr.offlineproject.bcsguru.ui.theme.t

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun EnglishGrammarListScreen(viewModel: QuestionViewModel) {
    val uiState by viewModel.uiState.collectAsState()
    val rules = uiState.englishGrammarRules
    var searchQuery by remember { mutableStateOf("") }
    var selectedCategory by remember { mutableStateOf<String?>(null) }

    val categoryCounts = remember(rules) {
        rules.groupingBy { it.category }.eachCount().toSortedMap()
    }
    val categories = categoryCounts.keys.toList()

    val filteredRules = remember(rules, searchQuery, selectedCategory) {
        rules.filter { rule ->
            val matchesCategory = selectedCategory == null || rule.category == selectedCategory
            val matchesSearch = searchQuery.isBlank() ||
                rule.topic.contains(searchQuery, ignoreCase = true) ||
                rule.rule.contains(searchQuery, ignoreCase = true) ||
                rule.category.contains(searchQuery, ignoreCase = true)
            matchesCategory && matchesSearch
        }
    }

    // Computed inline (not remember-keyed on `rules`) so the chips refresh
    // immediately when read/saved sets change after returning from the detail screen.
    val readCount = rules.count { uiState.readEnglishGrammarIds.contains(it.id) }
    val savedCount = rules.count { uiState.savedEnglishGrammarIds.contains(it.id) }

    Scaffold(
        topBar = {
            TopAppBar(
                title = {
                    Column {
                        Text("English Grammar & Literature", fontWeight = FontWeight.Bold, fontSize = 18.sp)
                        Text(
                            "Rules, tricks & shortcuts",
                            fontSize = 12.sp,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                },
                navigationIcon = {
                    IconButton(onClick = { viewModel.navigateTo(MainScreen.HOME) }) {
                        Icon(Icons.AutoMirrored.Filled.ArrowBack, contentDescription = "Back")
                    }
                }
            )
        }
    ) { paddingValues ->
        Column(
            modifier = Modifier
                .fillMaxSize()
                .padding(paddingValues)
                .background(MaterialTheme.colorScheme.background)
        ) {
            // ── Search Bar ──
            OutlinedTextField(
                value = searchQuery,
                onValueChange = { searchQuery = it },
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(start = 16.dp, end = 16.dp, top = 8.dp),
                placeholder = { Text("Search grammar topics...") },
                leadingIcon = { Icon(Icons.Default.Search, contentDescription = null) },
                trailingIcon = {
                    if (searchQuery.isNotEmpty()) {
                        IconButton(onClick = { searchQuery = "" }) {
                            Icon(Icons.Default.Close, contentDescription = "Clear", modifier = Modifier.size(18.dp))
                        }
                    }
                },
                shape = RoundedCornerShape(16.dp),
                singleLine = true
            )

            // ── Stats Row ──
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 16.dp, vertical = 12.dp),
                horizontalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                GrammarStatChip(
                    value = "${rules.size}",
                    label = "Total Rules",
                    icon = Icons.Default.School,
                    color = amoledAccent(Color(0xFF2563EB)),
                    modifier = Modifier.weight(1f)
                )
                GrammarStatChip(
                    value = "$readCount",
                    label = "Read",
                    icon = Icons.Default.CheckCircle,
                    color = amoledAccent(Color(0xFF059669)),
                    modifier = Modifier.weight(1f)
                )
                GrammarStatChip(
                    value = "$savedCount",
                    label = "Saved",
                    icon = Icons.Default.Bookmark,
                    color = amoledAccent(Color(0xFFDC2626)),
                    modifier = Modifier.weight(1f)
                )
            }

            // ── Category Filter Chips ──
            LazyRow(
                modifier = Modifier.fillMaxWidth(),
                contentPadding = PaddingValues(horizontal = 16.dp),
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                item {
                    FilterChip(
                        selected = selectedCategory == null,
                        onClick = { selectedCategory = null },
                        label = { Text("All", fontWeight = FontWeight.Medium) },
                        leadingIcon = {
                            Icon(Icons.Default.FilterList, contentDescription = null, modifier = Modifier.size(16.dp))
                        }
                    )
                }
                items(categories.size) { i ->
                    val cat = categories[i]
                    val count = categoryCounts[cat] ?: 0
                    FilterChip(
                        selected = selectedCategory == cat,
                        onClick = { selectedCategory = if (selectedCategory == cat) null else cat },
                        label = { Text("$cat ($count)", fontWeight = FontWeight.Medium) }
                    )
                }
            }

            Spacer(Modifier.height(12.dp))

            val scrollState = androidx.compose.foundation.lazy.grid.rememberLazyGridState(
                initialFirstVisibleItemIndex = uiState.englishGrammarScrollIndex
            )

            LaunchedEffect(scrollState.firstVisibleItemIndex) {
                viewModel.updateEnglishGrammarScrollIndex(scrollState.firstVisibleItemIndex)
            }

            if (filteredRules.isEmpty()) {
                Box(Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
                    Column(horizontalAlignment = Alignment.CenterHorizontally) {
                        Icon(
                            Icons.Default.SearchOff,
                            null,
                            tint = MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = 0.5f),
                            modifier = Modifier.size(48.dp)
                        )
                        Spacer(Modifier.height(8.dp))
                        Text(
                            "No topics found",
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                }
            } else {
                LazyVerticalGrid(
                    columns = GridCells.Fixed(1),
                    state = scrollState,
                    contentPadding = PaddingValues(start = 16.dp, end = 16.dp, bottom = 24.dp),
                    verticalArrangement = Arrangement.spacedBy(12.dp)
                ) {
                    items(filteredRules) { rule ->
                        GrammarRuleSectionItem(
                            rule = rule,
                            isRead = uiState.readEnglishGrammarIds.contains(rule.id),
                            isSaved = uiState.savedEnglishGrammarIds.contains(rule.id),
                            onClick = { viewModel.selectGrammarRule(rule, true, if (filteredRules.size < rules.size) filteredRules else null) }
                        )
                    }
                }
            }
        }
    }
}
