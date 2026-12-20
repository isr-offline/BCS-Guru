package isr.offlineproject.bcsguru.ui.screens

import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.grid.GridCells
import androidx.compose.foundation.lazy.grid.LazyVerticalGrid
import androidx.compose.foundation.lazy.grid.items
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
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import isr.offlineproject.bcsguru.model.GrammarRule
import isr.offlineproject.bcsguru.viewmodel.MainScreen
import isr.offlineproject.bcsguru.viewmodel.QuestionViewModel
import isr.offlineproject.bcsguru.ui.theme.amoledAccent
import isr.offlineproject.bcsguru.ui.theme.amoledSurface
import isr.offlineproject.bcsguru.ui.theme.amoledText
import isr.offlineproject.bcsguru.ui.theme.t

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun BanglaGrammarListScreen(viewModel: QuestionViewModel) {
    val uiState by viewModel.uiState.collectAsState()
    val rules = uiState.banglaGrammarRules
    var searchQuery by remember { mutableStateOf("") }
    var selectedCategory by remember { mutableStateOf<String?>(null) }

    // Category chips with counts, derived from the (now clean) data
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
    val readCount = rules.count { uiState.readBanglaGrammarIds.contains(it.id) }
    val savedCount = rules.count { uiState.savedBanglaGrammarIds.contains(it.id) }

    Scaffold(
        topBar = {
            TopAppBar(
                title = {
                    Column {
                        Text(t("বাংলা ব্যাকরণ ও সাহিত্য"), fontWeight = FontWeight.Bold, fontSize = 18.sp)
                        Text(
                            t("ব্যাকরণের নিয়ম ও কৌশল"),
                            fontSize = 12.sp,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                },
                navigationIcon = {
                    IconButton(onClick = { viewModel.navigateTo(MainScreen.HOME) }) {
                        Icon(Icons.AutoMirrored.Filled.ArrowBack, contentDescription = t("পেছনে যান"))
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
                placeholder = { Text(t("ব্যাকরণ টপিক খুঁজুন...")) },
                leadingIcon = { Icon(Icons.Default.Search, contentDescription = null) },
                trailingIcon = {
                    if (searchQuery.isNotEmpty()) {
                        IconButton(onClick = { searchQuery = "" }) {
                            Icon(Icons.Default.Close, contentDescription = t("মুছুন"), modifier = Modifier.size(18.dp))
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
                    label = t("মোট নিয়ম"),
                    icon = Icons.Default.MenuBook,
                    color = amoledAccent(Color(0xFF059669)),
                    modifier = Modifier.weight(1f)
                )
                GrammarStatChip(
                    value = "$readCount",
                    label = t("পড়া হয়েছে"),
                    icon = Icons.Default.CheckCircle,
                    color = amoledAccent(Color(0xFF2563EB)),
                    modifier = Modifier.weight(1f)
                )
                GrammarStatChip(
                    value = "$savedCount",
                    label = t("সংরক্ষিত"),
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
                        label = { Text(t("সবগুলো"), fontWeight = FontWeight.Medium) },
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
                initialFirstVisibleItemIndex = uiState.banglaGrammarScrollIndex
            )

            LaunchedEffect(scrollState.firstVisibleItemIndex) {
                viewModel.updateBanglaGrammarScrollIndex(scrollState.firstVisibleItemIndex)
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
                            t("কোনো টপিক খুঁজে পাওয়া যায়নি"),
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
                            isRead = uiState.readBanglaGrammarIds.contains(rule.id),
                            isSaved = uiState.savedBanglaGrammarIds.contains(rule.id),
                            onClick = { viewModel.selectGrammarRule(rule, false, if (filteredRules.size < rules.size) filteredRules else null) }
                        )
                    }
                }
            }
        }
    }
}

@Composable
fun GrammarStatChip(
    value: String,
    label: String,
    icon: androidx.compose.ui.graphics.vector.ImageVector,
    color: Color,
    modifier: Modifier = Modifier
) {
    Card(
        modifier = modifier,
        shape = RoundedCornerShape(16.dp),
        colors = CardDefaults.cardColors(
            containerColor = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.6f)
        )
    ) {
        Row(
            modifier = Modifier.padding(horizontal = 12.dp, vertical = 10.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            Box(
                modifier = Modifier
                    .size(32.dp)
                    .background(color.copy(alpha = 0.15f), RoundedCornerShape(10.dp)),
                contentAlignment = Alignment.Center
            ) {
                Icon(icon, null, tint = color, modifier = Modifier.size(16.dp))
            }
            Spacer(Modifier.width(8.dp))
            Column {
                Text(value, fontSize = 15.sp, fontWeight = FontWeight.Black, color = MaterialTheme.colorScheme.onSurface)
                Text(
                    label,
                    fontSize = 10.sp,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
            }
        }
    }
}

@Composable
fun GrammarRuleSectionItem(
    rule: GrammarRule,
    isRead: Boolean,
    isSaved: Boolean,
    onClick: () -> Unit
) {
    val ruleColor = Color(rule.color)

    Card(
        modifier = Modifier
            .fillMaxWidth()
            .clickable(onClick = onClick),
        shape = RoundedCornerShape(18.dp),
        elevation = CardDefaults.cardElevation(defaultElevation = 1.dp),
        colors = CardDefaults.cardColors(
            containerColor = if (isRead) amoledSurface(Color(0xFFF0FDF4)) else MaterialTheme.colorScheme.surface
        )
    ) {
        Row(
            modifier = Modifier
                .padding(14.dp)
                .fillMaxWidth(),
            verticalAlignment = Alignment.CenterVertically
        ) {
            // Gradient icon tile
            Box(
                modifier = Modifier
                    .size(52.dp)
                    .background(
                        Brush.linearGradient(
                            listOf(ruleColor.copy(alpha = 0.9f), ruleColor.copy(alpha = 0.55f))
                        ),
                        RoundedCornerShape(14.dp)
                    ),
                contentAlignment = Alignment.Center
            ) {
                Icon(
                    imageVector = rule.icon,
                    contentDescription = null,
                    tint = Color.White,
                    modifier = Modifier.size(24.dp)
                )
            }

            Spacer(modifier = Modifier.width(14.dp))

            Column(modifier = Modifier.weight(1f)) {
                Text(
                    text = rule.topic,
                    fontSize = 15.5.sp,
                    fontWeight = FontWeight.Bold,
                    color = MaterialTheme.colorScheme.onSurface,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
                Spacer(modifier = Modifier.height(4.dp))
                // Rule preview
                Text(
                    text = rule.rule,
                    fontSize = 12.5.sp,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    maxLines = 2,
                    overflow = TextOverflow.Ellipsis
                )
                Spacer(modifier = Modifier.height(6.dp))
                // Category chip + read badge
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Surface(
                        shape = RoundedCornerShape(6.dp),
                        color = ruleColor.copy(alpha = 0.12f)
                    ) {
                        Text(
                            text = rule.category,
                            modifier = Modifier.padding(horizontal = 8.dp, vertical = 2.dp),
                            fontSize = 11.sp,
                            fontWeight = FontWeight.Bold,
                            color = ruleColor
                        )
                    }
                    Spacer(Modifier.width(8.dp))
                    if (isRead) {
                        Icon(
                            Icons.Default.CheckCircle,
                            contentDescription = t("পড়া হয়েছে"),
                            tint = amoledText(Color(0xFF059669)),
                            modifier = Modifier.size(14.dp)
                        )
                    }
                }
            }

            Spacer(modifier = Modifier.width(6.dp))

            Column(horizontalAlignment = Alignment.CenterHorizontally) {
                if (isSaved) {
                    Icon(
                        imageVector = Icons.Default.Bookmark,
                        contentDescription = t("সংরক্ষিত"),
                        tint = amoledText(Color(0xFFDC2626)),
                        modifier = Modifier.size(18.dp)
                    )
                    Spacer(Modifier.height(4.dp))
                }
                Icon(
                    imageVector = if (isRead) Icons.Default.CheckCircle else Icons.AutoMirrored.Filled.KeyboardArrowRight,
                    contentDescription = null,
                    tint = if (isRead) amoledText(Color(0xFF059669)) else MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = 0.6f),
                    modifier = Modifier.size(20.dp)
                )
            }
        }
    }
}
