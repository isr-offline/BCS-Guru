package isr.offlineproject.bcsguru.ui.screens

import android.content.Context
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.grid.GridCells
import androidx.compose.foundation.lazy.grid.LazyVerticalGrid
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardActions
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.automirrored.filled.MenuBook
import androidx.compose.material.icons.filled.*
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.focus.FocusRequester
import androidx.compose.ui.focus.focusRequester
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import isr.offlineproject.bcsguru.service.StudyPlanEngine.bn
import isr.offlineproject.bcsguru.ui.theme.amoledAccent
import isr.offlineproject.bcsguru.ui.theme.amoledSurface
import isr.offlineproject.bcsguru.ui.theme.t
import isr.offlineproject.bcsguru.utils.BanglaSearchUtils
import isr.offlineproject.bcsguru.utils.OfflineDictionary
import isr.offlineproject.bcsguru.viewmodel.MainScreen
import isr.offlineproject.bcsguru.viewmodel.QuestionViewModel
import isr.offlineproject.bcsguru.viewmodel.SearchFilters
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.delay
import kotlinx.coroutines.withContext

private data class NoteSearchHit(
    val id: String,
    val category: String,
    val title: String,
    val subtitle: String,
    val accent: Color,
    val onClick: () -> Unit
)

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun SearchScreen(viewModel: QuestionViewModel) {
    val context = LocalContext.current
    val uiState by viewModel.uiState.collectAsState()
    var searchQuery by rememberSaveable { mutableStateOf("") }
    var selectedCategoryTab by rememberSaveable { mutableIntStateOf(0) } // 0=All, 1=Questions, 2=Notes, 3=Dictionary
    var showFilterSheet by remember { mutableStateOf(false) }
    val focusRequester = remember { FocusRequester() }

    val prefs = remember(context) {
        context.applicationContext.getSharedPreferences("question_search_prefs", Context.MODE_PRIVATE)
    }
    var recentQueries by remember {
        mutableStateOf(
            (prefs.getString("recent_queries", "") ?: "")
                .split("|~|")
                .map { it.trim() }
                .filter { it.isNotEmpty() }
        )
    }

    fun saveRecentQuery(q: String) {
        val clean = q.trim()
        if (clean.length < 2) return
        val updated = (listOf(clean) + recentQueries.filterNot { it.equals(clean, ignoreCase = true) }).take(8)
        recentQueries = updated
        prefs.edit().putString("recent_queries", updated.joinToString("|~|")).apply()
    }

    val subjects = listOf(
        "All", "বাংলা", "ইংরেজি", "গণিত", "বিজ্ঞান",
        "বাংলাদেশ", "আন্তর্জাতিক", "ভূগোল", "নৈতিকতা",
        "মানসিক দক্ষতা", "কম্পিউটার", "সমাজবিজ্ঞান"
    )
    val examSources = listOf("বিসিএস", "প্রাইমারি", "এনটিআরসিএ")
    val scopes = listOf(
        "all" to "সবখানে",
        "question" to "প্রশ্ন",
        "options" to "অপশন",
        "explanation" to "ব্যাখ্যা"
    )
    val difficulties = listOf("Easy", "Medium", "Hard")
    val importances = listOf("Important", "Most Important")
    val popularChips = listOf("চর্যাপদ", "সংবিধান", "মুক্তিযুদ্ধ", "Persistence", "সমাস", "কম্পিউটার")

    // Open filter sheet automatically if launched from HomeScreen's Tune icon, else auto-focus input.
    LaunchedEffect(Unit) {
        if (uiState.searchFilters.openFilterSheetOnEntry) {
            selectedCategoryTab = 1
            showFilterSheet = true
            viewModel.updateSearchFilters(uiState.searchFilters.copy(openFilterSheetOnEntry = false))
        } else {
            delay(80)
            try { focusRequester.requestFocus() } catch (_: Exception) {}
        }
    }

    // Live debounced search for Questions
    LaunchedEffect(searchQuery, uiState.searchFilters, selectedCategoryTab) {
        if (selectedCategoryTab == 0 || selectedCategoryTab == 1) {
            if (searchQuery.isNotBlank()) delay(160)
            viewModel.searchQuestions(searchQuery)
        }
    }

    // Live debounced search for Notes + Dictionary
    var noteHits by remember { mutableStateOf<List<NoteSearchHit>>(emptyList()) }
    var dictHits by remember { mutableStateOf<List<Pair<String, String>>>(emptyList()) }

    LaunchedEffect(searchQuery, selectedCategoryTab, uiState.homeBanglaGrammarRules, uiState.homeEnglishGrammarRules, uiState.homeAuthors, uiState.homeLiteraryWorks) {
        val q = searchQuery.trim()
        if (q.isEmpty()) {
            noteHits = emptyList()
            dictHits = emptyList()
            return@LaunchedEffect
        }
        delay(140)
        val wantNotes = selectedCategoryTab == 0 || selectedCategoryTab == 2
        val wantDict = selectedCategoryTab == 0 || selectedCategoryTab == 3

        if (wantDict) {
            dictHits = withContext(Dispatchers.Default) {
                OfflineDictionary.searchContains(q, maxResults = if (selectedCategoryTab == 3) 40 else 8)
            }
        } else {
            dictHits = emptyList()
        }

        if (wantNotes) {
            noteHits = withContext(Dispatchers.Default) {
                val normQ = BanglaSearchUtils.normalize(q)
                val qLower = q.lowercase()
                fun matches(vararg fields: String): Boolean {
                    for (f in fields) {
                        if (f.isBlank()) continue
                        if (f.lowercase().contains(qLower)) return true
                        if (normQ.isNotEmpty() && BanglaSearchUtils.normalize(f).contains(normQ)) return true
                    }
                    return false
                }

                val hits = ArrayList<NoteSearchHit>()
                uiState.homeBanglaGrammarRules.forEach { r ->
                    if (matches(r.topic, r.rule, r.explanation, r.technique)) {
                        hits.add(NoteSearchHit("bg_${r.id}", "বাংলা ব্যাকরণ", r.topic, r.rule, Color(0xFFEF4444)) {
                            viewModel.selectGrammarRule(r, false, uiState.homeBanglaGrammarRules)
                        })
                    }
                }
                uiState.homeEnglishGrammarRules.forEach { r ->
                    if (matches(r.topic, r.rule, r.explanation, r.technique)) {
                        hits.add(NoteSearchHit("eg_${r.id}", "ইংরেজি ব্যাকরণ", r.topic, r.rule, Color(0xFF3B82F6)) {
                            viewModel.selectGrammarRule(r, true, uiState.homeEnglishGrammarRules)
                        })
                    }
                }
                uiState.homeAuthors.forEach { a ->
                    if (matches(a.name, a.period, a.profession, a.description, a.achievement)) {
                        hits.add(NoteSearchHit("au_${a.id}", "লেখক পরিচিতি", a.name, "${a.period} · ${a.profession}", Color(0xFF8B5CF6)) {
                            viewModel.selectAuthor(a, uiState.homeAuthors)
                        })
                    }
                }
                uiState.homeLiteraryWorks.forEach { w ->
                    if (matches(w.title, w.author, w.genre, w.background)) {
                        hits.add(NoteSearchHit("lw_${w.id}", "সাহিত্যকর্ম", w.title, "${w.author} · ${w.genre}", Color(0xFFEC4899)) {
                            viewModel.selectLiteraryWork(w, uiState.homeLiteraryWorks)
                        })
                    }
                }
                uiState.homeWords.forEach { w ->
                    if (matches(w.word, w.meaning, w.synonyms, w.antonyms)) {
                        hits.add(NoteSearchHit("wd_${w.id}", "শব্দভাণ্ডার", w.word, w.meaning, Color(0xFF14B8A6)) {
                            viewModel.selectWord(w, uiState.homeWords)
                        })
                    }
                }
                val historyList = uiState.historyEvents.ifEmpty { uiState.homeHistoryEvents }
                historyList.forEach { e ->
                    if (matches(e.title, e.period, e.description)) {
                        hits.add(NoteSearchHit("hs_${e.id}", "ইতিহাস", e.title, e.period, Color(0xFFF59E0B)) {
                            viewModel.selectHistoryEvent(e, historyList)
                        })
                    }
                }
                uiState.homeWarCrisisTreaties.forEach { w ->
                    if (matches(w.title, w.period, w.description, w.content)) {
                        hits.add(NoteSearchHit("wr_${w.id}", "যুদ্ধ ও চুক্তি", w.title, w.period, Color(0xFFF43F5E)) {
                            viewModel.selectWarCrisisTreaty(w, uiState.homeWarCrisisTreaties)
                        })
                    }
                }
                uiState.homeOrganizations.forEach { o ->
                    if (matches(o.title, o.fullName, o.headquarters)) {
                        hits.add(NoteSearchHit("or_${o.id}", "আন্তর্জাতিক সংস্থা", o.title, o.fullName, Color(0xFF06B6D4)) {
                            viewModel.selectOrganization(o, uiState.homeOrganizations)
                        })
                    }
                }
                uiState.homeEquipmentList.forEach { eq ->
                    if (matches(eq.title, eq.subtitle, eq.origin, eq.category)) {
                        hits.add(NoteSearchHit("eq_${eq.id}", "সরঞ্জাম ও আবিষ্কার", eq.title, eq.subtitle, Color(0xFF6366F1)) {
                            viewModel.selectEquipment(eq, uiState.homeEquipmentList)
                        })
                    }
                }
                uiState.homeConfusedTerms.forEach { c ->
                    if (matches(c.title, c.term1, c.term2, c.description)) {
                        hits.add(NoteSearchHit("cf_${c.id}", "Confused Terms", c.title, c.description, Color(0xFF10B981)) {
                            viewModel.selectConfusedTerm(c, uiState.homeConfusedTerms)
                        })
                    }
                }
                uiState.homeAcronyms.forEach { ac ->
                    if (matches(ac.acronym, ac.fullForm, ac.description)) {
                        hits.add(NoteSearchHit("ac_${ac.id}", "Acronyms", ac.acronym, ac.fullForm, Color(0xFF0EA5E9)) {
                            viewModel.selectAcronym(ac, uiState.homeAcronyms)
                        })
                    }
                }
                uiState.homeMathShortcuts.forEach { m ->
                    if (matches(m.title, m.category, m.formula, m.exampleProblem)) {
                        hits.add(NoteSearchHit("ms_${m.id}", "গণিত শর্টকাট", m.title, m.formula, Color(0xFF8B5CF6)) {
                            viewModel.selectMathShortcut(m, uiState.homeMathShortcuts)
                        })
                    }
                }
                uiState.homeDidYouKnowFacts.forEach { d ->
                    if (matches(d.title, d.content, d.category)) {
                        hits.add(NoteSearchHit("dk_${d.id}", "জানতেন কি?", d.title, d.content, Color(0xFFF59E0B)) {
                            viewModel.selectDidYouKnow(d, uiState.homeDidYouKnowFacts)
                        })
                    }
                }
                hits.take(if (selectedCategoryTab == 2) 60 else 10)
            }
        } else {
            noteHits = emptyList()
        }
    }

    val filters = uiState.searchFilters
    val hasActiveFilter = filters.selectedSubject != null ||
        filters.selectedDifficulty != null ||
        filters.selectedImportance != null ||
        filters.selectedExamSource != null ||
        filters.bookmarkedOnly ||
        filters.searchScope != "all"

    Scaffold(
        topBar = {
            TopAppBar(
                title = { Text(t("অ্যাডভান্সড অনুসন্ধান"), fontWeight = FontWeight.Bold) },
                navigationIcon = {
                    IconButton(onClick = { viewModel.navigateTo(MainScreen.HOME) }) {
                        Icon(Icons.AutoMirrored.Filled.ArrowBack, contentDescription = "Back")
                    }
                },
                actions = {
                    if (hasActiveFilter || searchQuery.isNotEmpty()) {
                        IconButton(onClick = {
                            viewModel.updateSearchFilters(SearchFilters())
                            searchQuery = ""
                            viewModel.searchQuestions("")
                        }) {
                            Icon(Icons.Default.Refresh, "Reset")
                        }
                    }
                },
                colors = TopAppBarDefaults.topAppBarColors(containerColor = amoledSurface(Color.White))
            )
        },
        containerColor = amoledSurface(Color(0xFFF8FAFC))
    ) { paddingValues ->
        Column(modifier = Modifier.padding(paddingValues).fillMaxSize()) {

            // Search Input Card
            Card(
                modifier = Modifier.fillMaxWidth().padding(horizontal = 16.dp, vertical = 10.dp),
                shape = RoundedCornerShape(18.dp),
                colors = CardDefaults.cardColors(containerColor = amoledSurface(Color.White)),
                elevation = CardDefaults.cardElevation(2.dp)
            ) {
                OutlinedTextField(
                    value = searchQuery,
                    onValueChange = { searchQuery = it },
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(8.dp)
                        .focusRequester(focusRequester),
                    placeholder = { Text(t("প্রশ্ন, নোটস বা অভিধান লিখুন...")) },
                    leadingIcon = { Icon(Icons.Default.Search, null, tint = MaterialTheme.colorScheme.primary) },
                    trailingIcon = {
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            if (searchQuery.isNotEmpty()) {
                                IconButton(onClick = { searchQuery = "" }) {
                                    Icon(Icons.Default.Close, "Clear", modifier = Modifier.size(18.dp))
                                }
                            }
                            if (selectedCategoryTab == 0 || selectedCategoryTab == 1) {
                                IconButton(
                                    onClick = { showFilterSheet = true },
                                    colors = IconButtonDefaults.iconButtonColors(
                                        containerColor = if (hasActiveFilter) MaterialTheme.colorScheme.primaryContainer else Color.Transparent,
                                        contentColor = if (hasActiveFilter) MaterialTheme.colorScheme.primary else Color.Gray
                                    )
                                ) {
                                    Icon(Icons.Default.Tune, "Filters")
                                }
                            }
                        }
                    },
                    singleLine = true,
                    keyboardOptions = KeyboardOptions(imeAction = ImeAction.Search),
                    keyboardActions = KeyboardActions(onSearch = {
                        saveRecentQuery(searchQuery)
                        viewModel.searchQuestions(searchQuery)
                    }),
                    shape = RoundedCornerShape(14.dp),
                    colors = OutlinedTextFieldDefaults.colors(
                        focusedBorderColor = MaterialTheme.colorScheme.primary,
                        unfocusedBorderColor = amoledSurface(Color(0xFFE2E8F0))
                    )
                )
            }

            // Category Tabs: সব | প্রশ্ন | নোটস | অভিধান
            val categoryTabs = listOf(
                0 to "সব",
                1 to "প্রশ্ন",
                2 to "নোটস",
                3 to "অভিধান"
            )
            LazyRow(
                modifier = Modifier.fillMaxWidth().padding(horizontal = 16.dp),
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                items(categoryTabs) { (tabIdx, tabLabel) ->
                    val selected = selectedCategoryTab == tabIdx
                    FilterChip(
                        selected = selected,
                        onClick = { selectedCategoryTab = tabIdx },
                        label = {
                            Text(
                                t(tabLabel),
                                fontWeight = if (selected) FontWeight.Bold else FontWeight.Medium
                            )
                        },
                        colors = FilterChipDefaults.filterChipColors(
                            selectedContainerColor = MaterialTheme.colorScheme.primaryContainer,
                            selectedLabelColor = MaterialTheme.colorScheme.onPrimaryContainer
                        ),
                        shape = CircleShape
                    )
                }
            }

            // Question-specific Filters (shown for All & Questions)
            if (selectedCategoryTab == 0 || selectedCategoryTab == 1) {
                LazyRow(
                    modifier = Modifier.fillMaxWidth().padding(horizontal = 16.dp),
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    items(scopes) { (scopeKey, scopeLabel) ->
                        val selected = filters.searchScope == scopeKey
                        FilterChip(
                            selected = selected,
                            onClick = { viewModel.updateSearchFilters(filters.copy(searchScope = scopeKey)) },
                            label = { Text(t(scopeLabel), fontSize = 11.5.sp) },
                            shape = CircleShape
                        )
                    }
                }

                LazyRow(
                    modifier = Modifier.fillMaxWidth().padding(horizontal = 16.dp),
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                    contentPadding = PaddingValues(bottom = 6.dp)
                ) {
                    item {
                        FilterChip(
                            selected = filters.selectedSubject != null,
                            onClick = { showFilterSheet = true },
                            label = { Text(filters.selectedSubject ?: t("বিষয়")) },
                            trailingIcon = { Icon(Icons.Default.FilterList, null, Modifier.size(16.dp)) }
                        )
                    }
                    item {
                        FilterChip(
                            selected = filters.bookmarkedOnly,
                            onClick = { viewModel.updateSearchFilters(filters.copy(bookmarkedOnly = !filters.bookmarkedOnly)) },
                            leadingIcon = { Icon(Icons.Default.Bookmark, null, Modifier.size(15.dp)) },
                            label = { Text(t("সংরক্ষিত")) }
                        )
                    }
                    items(examSources) { src ->
                        val selected = filters.selectedExamSource == src
                        FilterChip(
                            selected = selected,
                            onClick = {
                                viewModel.updateSearchFilters(
                                    filters.copy(selectedExamSource = if (selected) null else src)
                                )
                            },
                            label = { Text(t(src)) }
                        )
                    }
                    items(difficulties) { diff ->
                        FilterChip(
                            selected = filters.selectedDifficulty == diff,
                            onClick = {
                                val newDiff = if (filters.selectedDifficulty == diff) null else diff
                                viewModel.updateSearchFilters(filters.copy(selectedDifficulty = newDiff))
                            },
                            label = { Text(diff) }
                        )
                    }
                    items(importances) { imp ->
                        FilterChip(
                            selected = filters.selectedImportance == imp,
                            onClick = {
                                val newImp = if (filters.selectedImportance == imp) null else imp
                                viewModel.updateSearchFilters(filters.copy(selectedImportance = newImp))
                            },
                            label = { Text(imp) }
                        )
                    }
                }
            }

            val showQuestions = selectedCategoryTab == 0 || selectedCategoryTab == 1
            val showNotes = selectedCategoryTab == 0 || selectedCategoryTab == 2
            val showDict = selectedCategoryTab == 0 || selectedCategoryTab == 3
            val visibleQuestions = if (showQuestions) uiState.searchResults else emptyList()
            val visibleNotes = if (showNotes) noteHits else emptyList()
            val visibleDict = if (showDict) dictHits else emptyList()

            if (searchQuery.isBlank() && !hasActiveFilter) {
                LazyColumn(
                    modifier = Modifier.weight(1f).padding(horizontal = 16.dp),
                    verticalArrangement = Arrangement.spacedBy(16.dp),
                    contentPadding = PaddingValues(vertical = 8.dp)
                ) {
                    if (recentQueries.isNotEmpty()) {
                        item {
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.SpaceBetween,
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Text(t("সাম্প্রতিক অনুসন্ধান"), fontWeight = FontWeight.Bold, fontSize = 14.sp)
                                TextButton(onClick = {
                                    recentQueries = emptyList()
                                    prefs.edit().remove("recent_queries").apply()
                                }) { Text(t("মুছুন"), fontSize = 12.sp) }
                            }
                            LazyRow(
                                horizontalArrangement = Arrangement.spacedBy(8.dp)
                            ) {
                                items(recentQueries) { q ->
                                    AssistChip(
                                        onClick = { searchQuery = q },
                                        leadingIcon = { Icon(Icons.Default.History, null, Modifier.size(15.dp)) },
                                        label = { Text(q) }
                                    )
                                }
                            }
                        }
                    }

                    item {
                        Text(t("জনপ্রিয় অনুসন্ধান"), fontWeight = FontWeight.Bold, fontSize = 14.sp)
                        Spacer(Modifier.height(8.dp))
                        LazyRow(
                            horizontalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            items(popularChips) { topic ->
                                SuggestionChip(
                                    onClick = { searchQuery = topic },
                                    icon = { Icon(Icons.Default.TrendingUp, null, Modifier.size(15.dp)) },
                                    label = { Text(topic) }
                                )
                            }
                        }
                    }
                }
            } else if (visibleQuestions.isEmpty() && visibleNotes.isEmpty() && visibleDict.isEmpty()) {
                Box(Modifier.weight(1f).fillMaxWidth(), contentAlignment = Alignment.Center) {
                    Column(horizontalAlignment = Alignment.CenterHorizontally) {
                        Icon(Icons.Default.Search, null, modifier = Modifier.size(64.dp), tint = Color.LightGray)
                        Spacer(Modifier.height(16.dp))
                        Text(t("কোনো ফলাফল পাওয়া যায়নি"), color = Color.Gray, fontWeight = FontWeight.Medium)
                    }
                }
            } else {
                LazyColumn(
                    modifier = Modifier.weight(1f).padding(horizontal = 16.dp),
                    contentPadding = PaddingValues(bottom = 24.dp),
                    verticalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    // 1. Dictionary Hits
                    if (visibleDict.isNotEmpty()) {
                        item(key = "hdr_dict") {
                            Row(
                                modifier = Modifier.fillMaxWidth().padding(top = 4.dp),
                                horizontalArrangement = Arrangement.SpaceBetween,
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Text(
                                    "${t("অভিধান")} (${bn(visibleDict.size)})",
                                    style = MaterialTheme.typography.titleSmall,
                                    fontWeight = FontWeight.Bold,
                                    color = MaterialTheme.colorScheme.tertiary
                                )
                                TextButton(onClick = { viewModel.navigateTo(MainScreen.DICTIONARY) }) {
                                    Text(t("সব দেখুন"), fontSize = 12.sp)
                                }
                            }
                        }
                        items(visibleDict, key = { "dict_${it.first}" }) { (word, meaning) ->
                            Card(
                                onClick = {
                                    if (searchQuery.isNotBlank()) saveRecentQuery(searchQuery)
                                    viewModel.navigateTo(MainScreen.DICTIONARY)
                                },
                                shape = RoundedCornerShape(14.dp),
                                colors = CardDefaults.cardColors(containerColor = amoledSurface(Color.White)),
                                border = BorderStroke(1.dp, MaterialTheme.colorScheme.tertiary.copy(alpha = 0.25f))
                            ) {
                                Row(
                                    modifier = Modifier.fillMaxWidth().padding(12.dp),
                                    verticalAlignment = Alignment.CenterVertically
                                ) {
                                    Surface(
                                        shape = RoundedCornerShape(10.dp),
                                        color = MaterialTheme.colorScheme.tertiaryContainer,
                                        modifier = Modifier.size(38.dp)
                                    ) {
                                        Box(contentAlignment = Alignment.Center) {
                                            Icon(
                                                Icons.AutoMirrored.Filled.MenuBook,
                                                null,
                                                tint = MaterialTheme.colorScheme.onTertiaryContainer,
                                                modifier = Modifier.size(19.dp)
                                            )
                                        }
                                    }
                                    Spacer(Modifier.width(12.dp))
                                    Column(Modifier.weight(1f)) {
                                        Text(
                                            word.replaceFirstChar { it.uppercase() },
                                            fontWeight = FontWeight.Bold,
                                            fontSize = 15.sp,
                                            color = MaterialTheme.colorScheme.onSurface
                                        )
                                        Text(
                                            meaning,
                                            fontSize = 13.sp,
                                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                                            maxLines = 2,
                                            overflow = TextOverflow.Ellipsis
                                        )
                                    }
                                }
                            }
                        }
                    }

                    // 2. Notes Hits
                    if (visibleNotes.isNotEmpty()) {
                        item(key = "hdr_notes") {
                            Row(
                                modifier = Modifier.fillMaxWidth().padding(top = 6.dp),
                                horizontalArrangement = Arrangement.SpaceBetween,
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Text(
                                    "${t("নোটস ও জ্ঞানভাণ্ডার")} (${bn(visibleNotes.size)})",
                                    style = MaterialTheme.typography.titleSmall,
                                    fontWeight = FontWeight.Bold,
                                    color = MaterialTheme.colorScheme.secondary
                                )
                                TextButton(onClick = { viewModel.navigateTo(MainScreen.NOTES) }) {
                                    Text(t("নোটস খুলুন"), fontSize = 12.sp)
                                }
                            }
                        }
                        items(visibleNotes, key = { it.id }) { hit ->
                            val hitAccent = amoledAccent(hit.accent)
                            Card(
                                onClick = {
                                    if (searchQuery.isNotBlank()) saveRecentQuery(searchQuery)
                                    hit.onClick()
                                },
                                shape = RoundedCornerShape(14.dp),
                                colors = CardDefaults.cardColors(containerColor = amoledSurface(Color.White)),
                                border = BorderStroke(1.dp, hitAccent.copy(alpha = 0.25f))
                            ) {
                                Row(
                                    modifier = Modifier.fillMaxWidth().padding(12.dp),
                                    verticalAlignment = Alignment.CenterVertically
                                ) {
                                    Surface(
                                        shape = RoundedCornerShape(10.dp),
                                        color = hitAccent.copy(alpha = 0.14f),
                                        modifier = Modifier.size(38.dp)
                                    ) {
                                        Box(contentAlignment = Alignment.Center) {
                                            Icon(Icons.Default.AutoStories, null, tint = hitAccent, modifier = Modifier.size(19.dp))
                                        }
                                    }
                                    Spacer(Modifier.width(12.dp))
                                    Column(Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(2.dp)) {
                                        Surface(
                                            color = hitAccent.copy(alpha = 0.12f),
                                            shape = RoundedCornerShape(6.dp)
                                        ) {
                                            Text(
                                                hit.category,
                                                fontSize = 10.sp,
                                                fontWeight = FontWeight.Bold,
                                                color = hitAccent,
                                                modifier = Modifier.padding(horizontal = 6.dp, vertical = 2.dp)
                                            )
                                        }
                                        Text(
                                            hit.title,
                                            fontWeight = FontWeight.Bold,
                                            fontSize = 14.5.sp,
                                            color = MaterialTheme.colorScheme.onSurface,
                                            maxLines = 1,
                                            overflow = TextOverflow.Ellipsis
                                        )
                                        if (hit.subtitle.isNotBlank()) {
                                            Text(
                                                hit.subtitle,
                                                fontSize = 12.sp,
                                                color = MaterialTheme.colorScheme.onSurfaceVariant,
                                                maxLines = 2,
                                                overflow = TextOverflow.Ellipsis
                                            )
                                        }
                                    }
                                    Icon(Icons.Default.ChevronRight, null, tint = MaterialTheme.colorScheme.onSurfaceVariant, modifier = Modifier.size(18.dp))
                                }
                            }
                        }
                    }

                    // 3. Question Hits
                    if (visibleQuestions.isNotEmpty()) {
                        item(key = "hdr_questions") {
                            Text(
                                text = "${t("প্রশ্ন")}: ${bn(visibleQuestions.size)}টি",
                                style = MaterialTheme.typography.titleSmall,
                                fontWeight = FontWeight.Bold,
                                color = MaterialTheme.colorScheme.primary,
                                modifier = Modifier.padding(top = 6.dp)
                            )
                        }
                        items(visibleQuestions, key = { "q_${it.id}" }) { question ->
                            Surface(
                                onClick = {
                                    if (searchQuery.isNotBlank()) saveRecentQuery(searchQuery)
                                    viewModel.navigateToQuestionDetail(question)
                                },
                                color = Color.Transparent,
                                shape = RoundedCornerShape(12.dp)
                            ) {
                                SearchQuestionItem(question)
                            }
                        }
                    }
                }
            }
        }
    }

    if (showFilterSheet) {
        ModalBottomSheet(onDismissRequest = { showFilterSheet = false }) {
            Column(Modifier.padding(16.dp).fillMaxWidth().navigationBarsPadding()) {
                Text(t("বিষয় নির্বাচন করুন"), fontWeight = FontWeight.Bold, fontSize = 18.sp)
                Spacer(Modifier.height(16.dp))
                LazyVerticalGrid(
                    columns = GridCells.Fixed(2),
                    modifier = Modifier.heightIn(max = 400.dp),
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                    verticalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    items(subjects.size) { index ->
                        val subject = subjects[index]
                        val isSelected = (filters.selectedSubject == subject) || (subject == "All" && filters.selectedSubject == null)
                        Surface(
                            onClick = {
                                viewModel.updateSearchFilters(filters.copy(selectedSubject = if (subject == "All") null else subject))
                                showFilterSheet = false
                            },
                            shape = RoundedCornerShape(8.dp),
                            color = if (isSelected) MaterialTheme.colorScheme.primaryContainer else amoledSurface(Color(0xFFF1F5F9)),
                            border = if (isSelected) BorderStroke(2.dp, MaterialTheme.colorScheme.primary) else null
                        ) {
                            Text(
                                subject,
                                modifier = Modifier.padding(12.dp),
                                textAlign = TextAlign.Center,
                                fontWeight = if (isSelected) FontWeight.Bold else FontWeight.Normal
                            )
                        }
                    }
                }
            }
        }
    }
}
