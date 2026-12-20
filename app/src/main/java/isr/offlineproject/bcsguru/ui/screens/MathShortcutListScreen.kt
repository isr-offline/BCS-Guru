package isr.offlineproject.bcsguru.ui.screens

import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.grid.GridCells
import androidx.compose.foundation.lazy.grid.LazyVerticalGrid
import androidx.compose.foundation.lazy.grid.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.automirrored.filled.ArrowForward
import androidx.compose.material.icons.filled.*
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import isr.offlineproject.bcsguru.data.MathProgressStore
import isr.offlineproject.bcsguru.data.MathShortcutProgress
import isr.offlineproject.bcsguru.data.MathShortcutStore
import isr.offlineproject.bcsguru.data.toBengaliDigits
import isr.offlineproject.bcsguru.model.MathShortcut
import isr.offlineproject.bcsguru.viewmodel.MainScreen
import isr.offlineproject.bcsguru.viewmodel.QuestionViewModel
import isr.offlineproject.bcsguru.ui.components.DraftPadFab
import isr.offlineproject.bcsguru.ui.components.DraftPadOverlay
import isr.offlineproject.bcsguru.ui.components.rememberDraftPadState
import isr.offlineproject.bcsguru.ui.theme.amoledAccent
import isr.offlineproject.bcsguru.ui.theme.amoledSurface
import isr.offlineproject.bcsguru.ui.theme.amoledText

/**
 * Math shortcuts browser.
 *
 * Layout note: the hero banner, category chips and result count live *inside* the
 * grid as scrollable header items, so the list owns the whole screen as soon as the
 * user starts scrolling — only the (compact) search field stays pinned. A draft-pad
 * FAB opens a finger-writing overlay for rough work.
 */
@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun MathShortcutListScreen(viewModel: QuestionViewModel) {
    var searchQuery by remember { mutableStateOf("") }
    var selectedCategory by remember { mutableStateOf("সব") }
    var showDraftPad by remember { mutableStateOf(false) }
    val draftPadState = rememberDraftPadState()
    val context = LocalContext.current

    val allShortcuts = remember { MathShortcutStore.getShortcuts(context) }
    val categories = remember(allShortcuts) {
        listOf("সব") + allShortcuts.map { it.category }.distinct().sorted()
    }
    val categoryCounts = remember(allShortcuts) {
        mapOf("সব" to allShortcuts.size) + allShortcuts.groupingBy { it.category }.eachCount()
    }

    // Practice results are re-read every time the screen is opened, so returning from
    // a practice session shows the updated per-topic accuracy and weak-topic hint.
    val progress = remember { MathProgressStore.load(context) }
    val weakestCategory = remember(progress, allShortcuts) {
        MathProgressStore.weakestCategory(progress, allShortcuts)
    }

    val filteredShortcuts = remember(allShortcuts, searchQuery, selectedCategory) {
        val query = searchQuery.trim()
        if (query.isEmpty() && selectedCategory == "সব") {
            allShortcuts
        } else {
            allShortcuts.filter { shortcut ->
                val matchesCategory = selectedCategory == "সব" || shortcut.category == selectedCategory
                if (!matchesCategory) return@filter false
                if (query.isEmpty()) return@filter true
                shortcut.title.contains(query, ignoreCase = true) ||
                    shortcut.category.contains(query, ignoreCase = true) ||
                    shortcut.formula.contains(query, ignoreCase = true)
            }
        }
    }

    val initialScrollIndex = remember { viewModel.uiState.value.mathShortcutScrollIndex }
    val scrollState = androidx.compose.foundation.lazy.grid.rememberLazyGridState(
        initialFirstVisibleItemIndex = initialScrollIndex
    )
    DisposableEffect(scrollState) {
        onDispose {
            viewModel.updateMathShortcutScrollIndex(scrollState.firstVisibleItemIndex)
        }
    }

    Scaffold(
        topBar = {
            TopAppBar(
                title = { Text("গণিতের শর্টকাট", fontWeight = FontWeight.Bold) },
                navigationIcon = {
                    IconButton(onClick = { viewModel.navigateTo(MainScreen.HOME) }) {
                        Icon(Icons.AutoMirrored.Filled.ArrowBack, contentDescription = "Back")
                    }
                },
                actions = {
                    IconButton(onClick = { viewModel.navigateTo(MainScreen.MATH_PRACTICE) }) {
                        Icon(
                            Icons.Default.FitnessCenter,
                            contentDescription = "অনুশীলন মোড",
                            tint = amoledAccent(Color(0xFF3B82F6))
                        )
                    }
                },
                colors = TopAppBarDefaults.topAppBarColors(containerColor = MaterialTheme.colorScheme.background)
            )
        },
        floatingActionButton = {
            if (!showDraftPad) {
                DraftPadFab(
                    onClick = { showDraftPad = true },
                    hasDraft = draftPadState.hasDraft
                )
            }
        }
    ) { padding ->
        Box(modifier = Modifier.fillMaxSize()) {
            Column(
                modifier = Modifier
                    .padding(padding)
                    .fillMaxSize()
                    .background(amoledSurface(Color(0xFFF8FAFC)))
            ) {
                // Pinned: search stays reachable while the rest scrolls away.
                OutlinedTextField(
                    value = searchQuery,
                    onValueChange = { searchQuery = it },
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 16.dp, vertical = 4.dp),
                    placeholder = { Text("খুঁজুন (যেমন: লাভ-ক্ষতি, জ্যামিতি)", fontSize = 14.sp) },
                    leadingIcon = { Icon(Icons.Default.Search, contentDescription = null) },
                    trailingIcon = {
                        if (searchQuery.isNotEmpty()) {
                            IconButton(onClick = { searchQuery = "" }) {
                                Icon(Icons.Default.Close, contentDescription = "মুছুন")
                            }
                        }
                    },
                    shape = RoundedCornerShape(12.dp),
                    colors = OutlinedTextFieldDefaults.colors(
                        unfocusedContainerColor = Color.White,
                        focusedContainerColor = Color.White,
                        unfocusedBorderColor = Color(0xFFE2E8F0),
                        focusedBorderColor = amoledAccent(Color(0xFF3B82F6))
                    ),
                    singleLine = true
                )

                LazyVerticalGrid(
                    columns = GridCells.Fixed(1),
                    state = scrollState,
                    contentPadding = PaddingValues(start = 16.dp, end = 16.dp, top = 4.dp, bottom = 96.dp),
                    verticalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    item(key = "hero") {
                        MathPracticeHeroBanner(
                            shortcutCount = allShortcuts.size,
                            categoryCount = categories.size - 1,
                            onStartPractice = { viewModel.navigateTo(MainScreen.MATH_PRACTICE) }
                        )
                    }

                    item(key = "chips") {
                        CategoryChipRow(
                            categories = categories,
                            selected = selectedCategory,
                            onSelected = { selectedCategory = it },
                            counts = categoryCounts,
                            contentPadding = PaddingValues(horizontal = 0.dp)
                        )
                    }

                    if (weakestCategory != null && weakestCategory != selectedCategory) {
                        item(key = "weak") {
                            WeakTopicHint(
                                category = weakestCategory,
                                accuracy = MathProgressStore
                                    .byCategory(progress, allShortcuts)[weakestCategory]?.accuracy,
                                onPractice = { viewModel.startMathPracticeFor(weakestCategory) }
                            )
                        }
                    }

                    item(key = "count") {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Text(
                                text = if (selectedCategory == "সব") {
                                    "${filteredShortcuts.size}টি শর্টকাট"
                                } else {
                                    "$selectedCategory · ${filteredShortcuts.size}টি শর্টকাট"
                                },
                                fontSize = 12.sp,
                                color = Color.Gray
                            )
                        }
                    }

                    if (filteredShortcuts.isEmpty()) {
                        item(key = "empty") { EmptyShortcutState(searchQuery) }
                    }

                    items(
                        items = filteredShortcuts,
                        key = { it.id },
                        contentType = { "shortcut" }
                    ) { shortcut ->
                        MathShortcutItemCard(
                            shortcut = shortcut,
                            progress = progress[shortcut.id]
                        ) {
                            viewModel.selectMathShortcut(
                                shortcut,
                                if (filteredShortcuts.size < allShortcuts.size) filteredShortcuts else null
                            )
                        }
                    }
                }
            }

            DraftPadOverlay(
                state = draftPadState,
                visible = showDraftPad,
                onDismiss = { showDraftPad = false }
            )
        }
    }
}

/** Compact one-row banner — the entry point to practice mode. */
@Composable
private fun MathPracticeHeroBanner(
    shortcutCount: Int,
    categoryCount: Int,
    onStartPractice: () -> Unit
) {
    Box(
        modifier = Modifier
            .fillMaxWidth()
            .background(
                Brush.linearGradient(listOf(Color(0xFF3B82F6), Color(0xFF6366F1))),
                RoundedCornerShape(16.dp)
            )
            .clickable(onClick = onStartPractice)
            .padding(horizontal = 14.dp, vertical = 12.dp)
    ) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            verticalAlignment = Alignment.CenterVertically
        ) {
            Icon(
                Icons.Default.Calculate,
                contentDescription = null,
                tint = Color.White.copy(alpha = 0.9f),
                modifier = Modifier.size(30.dp)
            )
            Spacer(Modifier.width(12.dp))
            Column(modifier = Modifier.weight(1f)) {
                Text(
                    "বাস্তব সমস্যা সমাধান",
                    fontWeight = FontWeight.Bold,
                    fontSize = 15.sp,
                    color = Color.White
                )
                Text(
                    "${shortcutCount}টি শর্টকাট · ${categoryCount}টি বিষয়",
                    fontSize = 11.sp,
                    color = Color.White.copy(alpha = 0.85f)
                )
            }
            Surface(shape = RoundedCornerShape(20.dp), color = Color.White.copy(alpha = 0.22f)) {
                Row(
                    modifier = Modifier.padding(horizontal = 10.dp, vertical = 6.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Icon(Icons.Default.PlayArrow, null, tint = Color.White, modifier = Modifier.size(16.dp))
                    Spacer(Modifier.width(2.dp))
                    Text("শুরু", color = Color.White, fontWeight = FontWeight.SemiBold, fontSize = 12.sp)
                }
            }
        }
    }
}

/** Practice shortcut towards the topic the user has been getting wrong. */
@Composable
private fun WeakTopicHint(category: String, accuracy: Int?, onPractice: () -> Unit) {
    val bn: (Number) -> String = { toBengaliDigits(it) }
    Card(
        modifier = Modifier
            .fillMaxWidth()
            .clickable(onClick = onPractice),
        shape = RoundedCornerShape(12.dp),
        colors = CardDefaults.cardColors(containerColor = Color(0xFFFFF7ED))
    ) {
        Row(
            modifier = Modifier.padding(horizontal = 12.dp, vertical = 10.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            Icon(
                Icons.Default.TrendingDown,
                contentDescription = null,
                tint = Color(0xFFEA580C),
                modifier = Modifier.size(18.dp)
            )
            Spacer(Modifier.width(10.dp))
            Column(modifier = Modifier.weight(1f)) {
                Text(
                    "দুর্বল বিষয়: $category",
                    fontSize = 13.sp,
                    fontWeight = FontWeight.SemiBold,
                    color = Color(0xFF9A3412)
                )
                Text(
                    if (accuracy != null) "নির্ভুলতা ${bn(accuracy)}% — অনুশীলন করুন" else "অনুশীলন করুন",
                    fontSize = 11.sp,
                    color = Color(0xFFB45309)
                )
            }
            Icon(
                Icons.Default.ChevronRight,
                contentDescription = null,
                tint = Color(0xFFF97316),
                modifier = Modifier.size(18.dp)
            )
        }
    }
}

@Composable
private fun EmptyShortcutState(query: String) {
    Column(
        modifier = Modifier
            .fillMaxWidth()
            .padding(vertical = 32.dp),
        horizontalAlignment = Alignment.CenterHorizontally
    ) {
        Icon(
            Icons.Default.SearchOff,
            contentDescription = null,
            tint = Color(0xFFCBD5E1),
            modifier = Modifier.size(40.dp)
        )
        Spacer(Modifier.height(10.dp))
        Text(
            if (query.isBlank()) "এই বিষয়ে এখনো শর্টকাট নেই" else "\"$query\" এর জন্য কিছু পাওয়া যায়নি",
            fontSize = 14.sp,
            color = Color(0xFF64748B)
        )
    }
}

/** The user's own accuracy on a shortcut, colour-coded so weak topics stand out. */
@Composable
private fun ProgressPill(progress: MathShortcutProgress) {
    val bn: (Number) -> String = { toBengaliDigits(it) }
    val color = when {
        progress.accuracy >= 80 -> Color(0xFF10B981)
        progress.accuracy >= 50 -> Color(0xFFF59E0B)
        else -> Color(0xFFEF4444)
    }
    Column(horizontalAlignment = Alignment.CenterHorizontally) {
        Text(
            "${bn(progress.accuracy)}%",
            fontSize = 13.sp,
            fontWeight = FontWeight.Bold,
            color = color
        )
        Text(
            "${bn(progress.correct)}/${bn(progress.attempted)}",
            fontSize = 10.sp,
            color = Color(0xFF94A3B8)
        )
    }
}

/**
 * Denser list card: same information in noticeably less vertical space, plus the
 * user's own accuracy on this shortcut once they have practised it.
 */
@Composable
fun MathShortcutItemCard(
    shortcut: MathShortcut,
    progress: MathShortcutProgress? = null,
    onClick: () -> Unit
) {
    Card(
        modifier = Modifier
            .fillMaxWidth()
            .clickable(onClick = onClick),
        shape = RoundedCornerShape(14.dp),
        colors = CardDefaults.cardColors(containerColor = amoledSurface(Color.White)),
        elevation = CardDefaults.cardElevation(defaultElevation = 1.dp)
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 12.dp, vertical = 10.dp)
        ) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                Box(
                    modifier = Modifier
                        .size(44.dp)
                        .background(Color(shortcut.color).copy(alpha = 0.12f), RoundedCornerShape(11.dp)),
                    contentAlignment = Alignment.Center
                ) {
                    Icon(
                        imageVector = shortcut.icon,
                        contentDescription = null,
                        tint = Color(shortcut.color),
                        modifier = Modifier.size(23.dp)
                    )
                }

                Spacer(Modifier.width(12.dp))

                Column(modifier = Modifier.weight(1f)) {
                    Text(
                        text = shortcut.title,
                        fontWeight = FontWeight.Bold,
                        fontSize = 15.sp,
                        color = amoledText(Color(0xFF1E293B)),
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                    Spacer(Modifier.height(2.dp))
                    Text(
                        text = shortcut.category,
                        fontSize = 12.sp,
                        color = Color.Gray,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                }

                if (progress != null && progress.hasAttempts) {
                    ProgressPill(progress = progress)
                    Spacer(Modifier.width(10.dp))
                }

                Icon(
                    imageVector = Icons.AutoMirrored.Filled.ArrowForward,
                    contentDescription = null,
                    tint = Color(0xFFCBD5E1),
                    modifier = Modifier.size(18.dp)
                )
            }

            Spacer(Modifier.height(8.dp))

            Surface(
                shape = RoundedCornerShape(8.dp),
                color = Color(shortcut.color).copy(alpha = 0.07f)
            ) {
                Text(
                    text = shortcut.formula,
                    modifier = Modifier.padding(horizontal = 10.dp, vertical = 5.dp),
                    fontSize = 12.sp,
                    color = amoledText(Color(0xFF475569)),
                    maxLines = 2,
                    overflow = TextOverflow.Ellipsis,
                    lineHeight = 17.sp
                )
            }
        }
    }
}
