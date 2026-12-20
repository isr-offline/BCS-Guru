package isr.offlineproject.bcsguru.ui.screens

import android.content.Intent
import android.net.Uri
import android.widget.Toast
import androidx.activity.compose.BackHandler
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.automirrored.filled.OpenInNew
import androidx.compose.material.icons.filled.*
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import isr.offlineproject.bcsguru.repository.JobCircular
import isr.offlineproject.bcsguru.repository.JobCircularsRepository
import isr.offlineproject.bcsguru.repository.SmartJobSearchMatcher
import isr.offlineproject.bcsguru.service.StudyPlanEngine.bn
import isr.offlineproject.bcsguru.ui.theme.amoledAccent
import isr.offlineproject.bcsguru.ui.theme.amoledText
import isr.offlineproject.bcsguru.ui.theme.t
import isr.offlineproject.bcsguru.viewmodel.MainScreen
import isr.offlineproject.bcsguru.viewmodel.QuestionViewModel
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale

private data class JobGroupSummary(
    val company: String,
    val shortCode: String,
    val items: List<JobCircular>,
    val totalVacancy: Int,
    val hasNew: Boolean,
    val bestScore: Int
)

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun JobCircularsScreen(viewModel: QuestionViewModel) {
    val context = LocalContext.current
    val scope = rememberCoroutineScope()
    val repo = remember(context) { JobCircularsRepository(context) }

    val initialSnapshot = remember(repo) { repo.loadCached() }
    var circulars by remember { mutableStateOf(initialSnapshot.circulars) }
    var lastSyncedAt by remember { mutableLongStateOf(initialSnapshot.lastSyncedAt) }
    var isFromCache by remember { mutableStateOf(initialSnapshot.isFromCache) }
    var isSyncing by remember { mutableStateOf(false) }
    var syncProgress by remember { mutableStateOf<Pair<Int, Int>?>(null) }
    var syncError by remember { mutableStateOf<String?>(null) }

    var searchQuery by remember { mutableStateOf("") }
    var selectedFilter by remember { mutableIntStateOf(0) } // 0=All, 1=New, 2=Bookmarked
    var bookmarkedIds by remember(repo) { mutableStateOf(repo.loadBookmarkedIds()) }
    var selectedGroupCompany by rememberSaveable { mutableStateOf<String?>(null) }

    fun syncNow(keyword: String = "") {
        if (isSyncing) return
        isSyncing = true
        syncProgress = null
        syncError = null
        scope.launch {
            val result = repo.fetchFromTeletalk(
                orgId = 1,
                keyword = keyword,
                onProgress = { fetched, total -> syncProgress = fetched to total }
            )
            isSyncing = false
            syncProgress = null
            result.onSuccess { snapshot ->
                circulars = snapshot.circulars
                lastSyncedAt = snapshot.lastSyncedAt
                isFromCache = false
                syncError = null
            }.onFailure {
                isFromCache = true
                syncError = "অফলাইন ক্যাশ থেকে দেখানো হচ্ছে"
            }
        }
    }

    // Offline-first: cached circulars render immediately; stale or incomplete (< 25) cache refreshes in background.
    LaunchedEffect(Unit) {
        if (repo.isCacheStale(lastSyncedAt) || circulars.size <= 20) {
            syncNow()
        }
    }

    val indexedCirculars by produceState(
        initialValue = emptyList<SmartJobSearchMatcher.IndexedCircular>(),
        key1 = circulars
    ) {
        value = withContext(Dispatchers.Default) {
            SmartJobSearchMatcher.index(circulars)
        }
    }

    var groupedCirculars by remember { mutableStateOf<List<JobGroupSummary>>(emptyList()) }
    LaunchedEffect(indexedCirculars, searchQuery, selectedFilter, bookmarkedIds) {
        val q = searchQuery.trim()
        if (q.isNotEmpty()) {
            delay(100)
        }
        groupedCirculars = withContext(Dispatchers.Default) {
            val prepared = if (q.isEmpty()) null else SmartJobSearchMatcher.prepareQuery(q)
            val scoredFiltered = indexedCirculars.mapNotNull { indexed ->
                val c = indexed.circular
                val matchesFilter = when (selectedFilter) {
                    1 -> c.isNew
                    2 -> c.id in bookmarkedIds
                    else -> true
                }
                if (!matchesFilter) return@mapNotNull null
                val matchScore = if (prepared == null) 100 else SmartJobSearchMatcher.scoreIndexed(indexed, prepared)
                if (matchScore <= 0) null else (c to matchScore)
            }

            scoredFiltered
                .groupBy { it.first.company.ifBlank { "অন্যান্য প্রতিষ্ঠান" } }
                .map { (company, pairs) ->
                    val sortedInside = pairs.sortedWith(
                        compareByDescending<Pair<JobCircular, Int>> { if (prepared == null) 0 else it.second }
                            .thenByDescending { parseVacancyCount(it.first.vacancy) }
                            .thenByDescending { it.first.isNew }
                            .thenByDescending { it.first.id }
                    ).map { it.first }
                    val bestScore = pairs.maxOf { it.second }
                    val totalVacancy = sortedInside.sumOf { parseVacancyCount(it.vacancy) }
                    val shortCode = sortedInside.firstOrNull { it.shortCode.isNotBlank() }?.shortCode.orEmpty()
                    val hasNew = sortedInside.any { it.isNew }
                    JobGroupSummary(
                        company = company,
                        shortCode = shortCode,
                        items = sortedInside,
                        totalVacancy = totalVacancy,
                        hasNew = hasNew,
                        bestScore = bestScore
                    )
                }
                .sortedWith(
                    compareByDescending<JobGroupSummary> { if (prepared == null) 0 else it.bestScore }
                        .thenByDescending { it.totalVacancy }
                        .thenByDescending { it.items.size }
                )
        }
    }

    fun openExternalUrl(url: String) {
        val target = url.ifBlank { "https://alljobs.teletalk.com.bd/jobs?orgid=1&keyword=" }
        try {
            context.startActivity(Intent(Intent.ACTION_VIEW, Uri.parse(target)))
        } catch (_: Exception) {
            Toast.makeText(context, "লিংক খোলা যায়নি", Toast.LENGTH_SHORT).show()
        }
    }

    // If a group is selected, show the dedicated Job Group Screen with all vacancies inside that group
    val activeGroupName = selectedGroupCompany
    if (activeGroupName != null) {
        BackHandler { selectedGroupCompany = null }
        val allGroupItems = remember(circulars, activeGroupName) {
            circulars
                .filter { it.company.ifBlank { "অন্যান্য প্রতিষ্ঠান" } == activeGroupName }
                .sortedWith(
                    compareByDescending<JobCircular> { parseVacancyCount(it.vacancy) }
                        .thenByDescending { it.isNew }
                        .thenByDescending { it.id }
                )
        }
        JobGroupDetailScreen(
            company = activeGroupName,
            items = allGroupItems,
            bookmarkedIds = bookmarkedIds,
            onBack = { selectedGroupCompany = null },
            onToggleBookmark = { id -> bookmarkedIds = repo.toggleBookmark(id) },
            onApply = { url -> openExternalUrl(url) },
            onDetails = { url -> openExternalUrl(url) }
        )
        return
    }

    Scaffold(
        topBar = {
            TopAppBar(
                title = {
                    Column {
                        Text(t("চাকরির বিজ্ঞপ্তি"), fontWeight = FontWeight.Bold)
                        val countLabel = syncProgress?.let { (f, tot) ->
                            "লোড হচ্ছে: ${bn(f)}/${bn(tot)}"
                        } ?: "Alljobs Teletalk · ${bn(circulars.size)}টি পদ (${bn(groupedCirculars.size)} প্রতিষ্ঠান)"
                        Text(
                            countLabel,
                            style = MaterialTheme.typography.labelSmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                },
                navigationIcon = {
                    IconButton(onClick = { viewModel.navigateTo(MainScreen.HOME) }) {
                        Icon(Icons.AutoMirrored.Filled.ArrowBack, "Back")
                    }
                },
                actions = {
                    IconButton(onClick = { openExternalUrl("https://alljobs.teletalk.com.bd/jobs?orgid=1&keyword=") }) {
                        Icon(Icons.AutoMirrored.Filled.OpenInNew, "Open Alljobs")
                    }
                    IconButton(onClick = { syncNow(searchQuery) }, enabled = !isSyncing) {
                        if (isSyncing) {
                            CircularProgressIndicator(modifier = Modifier.size(20.dp), strokeWidth = 2.dp)
                        } else {
                            Icon(Icons.Default.Refresh, "Refresh")
                        }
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
            // Offline / Sync status banner
            val syncLabel = remember(lastSyncedAt, isFromCache, syncError, syncProgress) {
                val timeStr = if (lastSyncedAt > 0L) {
                    SimpleDateFormat("dd MMM, hh:mm a", Locale("bn", "BD")).format(Date(lastSyncedAt))
                } else "ক্যাশ"
                when {
                    syncProgress != null -> "সকল বিজ্ঞপ্তি আনা হচ্ছে (${bn(syncProgress!!.first)}/${bn(syncProgress!!.second)})..."
                    syncError != null -> "$syncError ($timeStr)"
                    !isFromCache && lastSyncedAt > 0L -> "লাইভ আপডেট: $timeStr"
                    lastSyncedAt > 0L -> "অফলাইন ক্যাশ · সর্বশেষ: $timeStr"
                    else -> "অফলাইন মোড · রিফ্রেশ করে লাইভ আনুন"
                }
            }
            Surface(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 16.dp, vertical = 6.dp),
                shape = RoundedCornerShape(12.dp),
                color = if (syncError != null) MaterialTheme.colorScheme.secondaryContainer
                else MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.55f)
            ) {
                Row(
                    modifier = Modifier.padding(horizontal = 12.dp, vertical = 8.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.SpaceBetween
                ) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                        modifier = Modifier.weight(1f)
                    ) {
                        Icon(
                            if (syncError != null) Icons.Default.CloudOff else Icons.Default.CloudDone,
                            contentDescription = null,
                            modifier = Modifier.size(16.dp),
                            tint = MaterialTheme.colorScheme.primary
                        )
                        Text(
                            text = syncLabel,
                            style = MaterialTheme.typography.labelSmall,
                            color = MaterialTheme.colorScheme.onSurface,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                    }
                    if (syncError != null && !isSyncing) {
                        TextButton(
                            onClick = { syncNow(searchQuery) },
                            contentPadding = PaddingValues(horizontal = 8.dp, vertical = 0.dp),
                            modifier = Modifier.height(28.dp)
                        ) {
                            Text(t("আবার চেষ্টা"), fontSize = 11.sp, fontWeight = FontWeight.Bold)
                        }
                    }
                }
            }

            // Smart Bilingual Search Bar (works 100% offline)
            OutlinedTextField(
                value = searchQuery,
                onValueChange = { searchQuery = it },
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 16.dp, vertical = 4.dp),
                placeholder = { Text(t("খুঁজুন (যেমন: petrobangla, nsi, bank, স্বাস্থ্য...)"), fontSize = 13.sp) },
                leadingIcon = { Icon(Icons.Default.Search, null, modifier = Modifier.size(20.dp)) },
                trailingIcon = {
                    if (searchQuery.isNotEmpty()) {
                        IconButton(onClick = { searchQuery = "" }) {
                            Icon(Icons.Default.Close, "Clear", modifier = Modifier.size(18.dp))
                        }
                    }
                },
                singleLine = true,
                shape = RoundedCornerShape(14.dp)
            )

            // Filter Chips
            val newCount = remember(circulars) { circulars.count { it.isNew } }
            val savedCount = remember(circulars, bookmarkedIds) { circulars.count { it.id in bookmarkedIds } }
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .horizontalScroll(rememberScrollState())
                    .padding(horizontal = 16.dp, vertical = 6.dp),
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                FilterChip(
                    selected = selectedFilter == 0,
                    onClick = { selectedFilter = 0 },
                    label = { Text("${t("সব")} (${bn(circulars.size)})") }
                )
                FilterChip(
                    selected = selectedFilter == 1,
                    onClick = { selectedFilter = 1 },
                    label = { Text("${t("নতুন")} (${bn(newCount)})") }
                )
                FilterChip(
                    selected = selectedFilter == 2,
                    onClick = { selectedFilter = 2 },
                    label = { Text("${t("সংরক্ষিত")} (${bn(savedCount)})") }
                )
            }

            if (groupedCirculars.isEmpty()) {
                Box(modifier = Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
                    Column(horizontalAlignment = Alignment.CenterHorizontally, verticalArrangement = Arrangement.spacedBy(8.dp)) {
                        Icon(Icons.Default.WorkOff, null, modifier = Modifier.size(44.dp), tint = MaterialTheme.colorScheme.onSurfaceVariant)
                        Text(t("কোনো বিজ্ঞপ্তি পাওয়া যায়নি"), color = MaterialTheme.colorScheme.onSurfaceVariant)
                        if (searchQuery.isNotBlank()) {
                            OutlinedButton(onClick = { syncNow(searchQuery) }) {
                                Icon(Icons.Default.CloudDownload, null, modifier = Modifier.size(16.dp))
                                Spacer(Modifier.width(6.dp))
                                Text(t("অনলাইনে খুঁজুন"))
                            }
                        }
                    }
                }
            } else {
                LazyColumn(
                    modifier = Modifier.fillMaxSize(),
                    contentPadding = PaddingValues(start = 16.dp, end = 16.dp, top = 6.dp, bottom = 24.dp),
                    verticalArrangement = Arrangement.spacedBy(12.dp)
                ) {
                    items(groupedCirculars, key = { it.company }) { group ->
                        JobGroupCard(
                            group = group,
                            onClick = { selectedGroupCompany = group.company }
                        )
                    }
                }
            }
        }
    }
}

@Composable
private fun JobGroupCard(
    group: JobGroupSummary,
    onClick: () -> Unit
) {
    val accent = if (group.hasNew) amoledAccent(Color(0xFF10B981)) else amoledAccent(Color(0xFF6366F1))
    Card(
        modifier = Modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(18.dp))
            .clickable(onClick = onClick),
        shape = RoundedCornerShape(18.dp),
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceContainerLow),
        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.45f)),
        elevation = CardDefaults.cardElevation(1.dp)
    ) {
        Column(modifier = Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween
            ) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                    modifier = Modifier.weight(1f)
                ) {
                    Surface(
                        color = accent.copy(alpha = 0.14f),
                        shape = RoundedCornerShape(8.dp)
                    ) {
                        Text(
                            text = group.shortCode.ifBlank { "GOVT" },
                            style = MaterialTheme.typography.labelSmall,
                            fontWeight = FontWeight.ExtraBold,
                            color = amoledText(accent),
                            modifier = Modifier.padding(horizontal = 8.dp, vertical = 4.dp),
                            maxLines = 1
                        )
                    }
                    if (group.hasNew) {
                        Surface(
                            color = Color(0xFF10B981).copy(alpha = 0.15f),
                            shape = RoundedCornerShape(6.dp)
                        ) {
                            Text(
                                text = "নতুন",
                                style = MaterialTheme.typography.labelSmall,
                                fontWeight = FontWeight.Bold,
                                color = amoledText(Color(0xFF059669)),
                                modifier = Modifier.padding(horizontal = 6.dp, vertical = 2.dp)
                            )
                        }
                    }
                }
                Row(horizontalArrangement = Arrangement.spacedBy(6.dp), verticalAlignment = Alignment.CenterVertically) {
                    if (group.totalVacancy > 0) {
                        Surface(
                            color = amoledAccent(Color(0xFF10B981)).copy(alpha = 0.14f),
                            shape = RoundedCornerShape(8.dp)
                        ) {
                            Text(
                                text = "শূন্যপদ: ${bn(group.totalVacancy)}",
                                style = MaterialTheme.typography.labelSmall,
                                fontWeight = FontWeight.Bold,
                                color = amoledText(Color(0xFF059669)),
                                modifier = Modifier.padding(horizontal = 8.dp, vertical = 4.dp)
                            )
                        }
                    }
                    Surface(
                        color = MaterialTheme.colorScheme.primaryContainer,
                        shape = RoundedCornerShape(8.dp)
                    ) {
                        Text(
                            text = "${bn(group.items.size)}টি পদ",
                            style = MaterialTheme.typography.labelSmall,
                            fontWeight = FontWeight.Bold,
                            color = MaterialTheme.colorScheme.onPrimaryContainer,
                            modifier = Modifier.padding(horizontal = 8.dp, vertical = 4.dp)
                        )
                    }
                }
            }

            Text(
                text = group.company,
                fontSize = 16.sp,
                fontWeight = FontWeight.ExtraBold,
                color = MaterialTheme.colorScheme.onSurface,
                maxLines = 2,
                overflow = TextOverflow.Ellipsis
            )

            // Preview top 3 highest-vacancy posts in this group
            Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
                group.items.take(3).forEach { post ->
                    val vac = parseVacancyCount(post.vacancy)
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Text(
                            text = "• ${post.position}",
                            fontSize = 12.5.sp,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis,
                            modifier = Modifier.weight(1f)
                        )
                        if (vac > 0) {
                            Spacer(Modifier.width(8.dp))
                            Text(
                                text = "${bn(vac)}টি",
                                fontSize = 11.5.sp,
                                fontWeight = FontWeight.Bold,
                                color = MaterialTheme.colorScheme.primary
                            )
                        }
                    }
                }
                if (group.items.size > 3) {
                    Text(
                        text = "+ আরও ${bn(group.items.size - 3)}টি পদ...",
                        fontSize = 11.5.sp,
                        fontWeight = FontWeight.SemiBold,
                        color = MaterialTheme.colorScheme.primary
                    )
                }
            }

            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                val nearestDeadline = group.items.firstOrNull()?.deadline.orEmpty()
                Text(
                    text = if (nearestDeadline.isNotBlank()) "শেষ তারিখ: $nearestDeadline" else "",
                    fontSize = 11.5.sp,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
                Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(4.dp)) {
                    Text(
                        text = t("সব পদ দেখুন"),
                        fontSize = 12.sp,
                        fontWeight = FontWeight.Bold,
                        color = MaterialTheme.colorScheme.primary
                    )
                    Icon(
                        Icons.Default.ChevronRight,
                        contentDescription = null,
                        tint = MaterialTheme.colorScheme.primary,
                        modifier = Modifier.size(18.dp)
                    )
                }
            }
        }
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun JobGroupDetailScreen(
    company: String,
    items: List<JobCircular>,
    bookmarkedIds: Set<Long>,
    onBack: () -> Unit,
    onToggleBookmark: (Long) -> Unit,
    onApply: (String) -> Unit,
    onDetails: (String) -> Unit
) {
    var innerQuery by remember { mutableStateOf("") }
    val totalVacancy = remember(items) { items.sumOf { parseVacancyCount(it.vacancy) } }
    val indexedItems by produceState(
        initialValue = emptyList<SmartJobSearchMatcher.IndexedCircular>(),
        key1 = items
    ) {
        value = withContext(Dispatchers.Default) {
            SmartJobSearchMatcher.index(items)
        }
    }
    var filteredItems by remember(items) { mutableStateOf(items) }
    LaunchedEffect(indexedItems, innerQuery) {
        val q = innerQuery.trim()
        if (q.isEmpty()) {
            filteredItems = items
        } else {
            delay(80)
            filteredItems = withContext(Dispatchers.Default) {
                val prepared = SmartJobSearchMatcher.prepareQuery(q)
                indexedItems.mapNotNull { indexed ->
                    val s = SmartJobSearchMatcher.scoreIndexed(indexed, prepared)
                    if (s > 0) indexed.circular to s else null
                }.sortedWith(
                    compareByDescending<Pair<JobCircular, Int>> { it.second }
                        .thenByDescending { parseVacancyCount(it.first.vacancy) }
                ).map { it.first }
            }
        }
    }

    Scaffold(
        topBar = {
            TopAppBar(
                title = {
                    Column {
                        Text(
                            company,
                            fontWeight = FontWeight.Bold,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                        val subtitle = buildString {
                            append("${bn(items.size)}টি পদ")
                            if (totalVacancy > 0) append(" · মোট শূন্যপদ: ${bn(totalVacancy)}")
                        }
                        Text(
                            subtitle,
                            style = MaterialTheme.typography.labelSmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                },
                navigationIcon = {
                    IconButton(onClick = onBack) {
                        Icon(Icons.AutoMirrored.Filled.ArrowBack, "Back")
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
            if (items.size > 4) {
                OutlinedTextField(
                    value = innerQuery,
                    onValueChange = { innerQuery = it },
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 16.dp, vertical = 6.dp),
                    placeholder = { Text(t("এই প্রতিষ্ঠানের পদ খুঁজুন..."), fontSize = 13.sp) },
                    leadingIcon = { Icon(Icons.Default.Search, null, modifier = Modifier.size(20.dp)) },
                    trailingIcon = {
                        if (innerQuery.isNotEmpty()) {
                            IconButton(onClick = { innerQuery = "" }) {
                                Icon(Icons.Default.Close, "Clear", modifier = Modifier.size(18.dp))
                            }
                        }
                    },
                    singleLine = true,
                    shape = RoundedCornerShape(14.dp)
                )
            }

            LazyColumn(
                modifier = Modifier.fillMaxSize(),
                contentPadding = PaddingValues(16.dp),
                verticalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                items(filteredItems, key = { "${it.id}_${it.position}" }) { circular ->
                    CircularCard(
                        circular = circular,
                        isBookmarked = circular.id in bookmarkedIds,
                        onToggleBookmark = { onToggleBookmark(circular.id) },
                        onApply = { onApply(circular.applyUrl.ifBlank { circular.detailUrl }) },
                        onDetails = { onDetails(circular.detailUrl) }
                    )
                }
            }
        }
    }
}

private fun parseVacancyCount(vacancy: String): Int {
    if (vacancy.isBlank()) return 0
    val ascii = buildString {
        for (ch in vacancy) {
            when (ch) {
                in '০'..'৯' -> append('0' + (ch - '০'))
                in '0'..'9' -> append(ch)
            }
        }
    }
    return ascii.toIntOrNull() ?: 0
}

@Composable
fun CircularCard(
    circular: JobCircular,
    isBookmarked: Boolean = false,
    onToggleBookmark: () -> Unit = {},
    onApply: () -> Unit = {},
    onDetails: () -> Unit = {}
) {
    val accent = if (circular.isNew) amoledAccent(Color(0xFF10B981)) else amoledAccent(Color(0xFF6366F1))
    Card(
        modifier = Modifier.fillMaxWidth(),
        shape = RoundedCornerShape(18.dp),
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceContainerLow),
        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.45f)),
        elevation = CardDefaults.cardElevation(1.dp)
    ) {
        Column(modifier = Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween
            ) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                    modifier = Modifier.weight(1f)
                ) {
                    Surface(
                        color = accent.copy(alpha = 0.14f),
                        shape = RoundedCornerShape(8.dp)
                    ) {
                        Text(
                            text = circular.shortCode.ifBlank { "GOVT" },
                            style = MaterialTheme.typography.labelSmall,
                            fontWeight = FontWeight.ExtraBold,
                            color = amoledText(accent),
                            modifier = Modifier.padding(horizontal = 8.dp, vertical = 4.dp),
                            maxLines = 1
                        )
                    }
                    if (circular.isNew) {
                        Surface(
                            color = Color(0xFF10B981).copy(alpha = 0.15f),
                            shape = RoundedCornerShape(6.dp)
                        ) {
                            Text(
                                text = "নতুন",
                                style = MaterialTheme.typography.labelSmall,
                                fontWeight = FontWeight.Bold,
                                color = amoledText(Color(0xFF059669)),
                                modifier = Modifier.padding(horizontal = 6.dp, vertical = 2.dp)
                            )
                        }
                    }
                }
                IconButton(
                    onClick = onToggleBookmark,
                    modifier = Modifier.size(32.dp)
                ) {
                    Icon(
                        imageVector = if (isBookmarked) Icons.Default.Bookmark else Icons.Default.BookmarkBorder,
                        contentDescription = "Bookmark",
                        tint = if (isBookmarked) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.onSurfaceVariant,
                        modifier = Modifier.size(20.dp)
                    )
                }
            }

            Column(verticalArrangement = Arrangement.spacedBy(3.dp)) {
                Text(
                    text = circular.position,
                    fontSize = 16.sp,
                    fontWeight = FontWeight.ExtraBold,
                    color = MaterialTheme.colorScheme.onSurface,
                    maxLines = 2,
                    overflow = TextOverflow.Ellipsis
                )
                if (circular.positionEn.isNotBlank()) {
                    Text(
                        text = circular.positionEn,
                        fontSize = 12.sp,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                }
                Text(
                    text = circular.company,
                    fontSize = 13.sp,
                    color = MaterialTheme.colorScheme.primary,
                    fontWeight = FontWeight.SemiBold,
                    maxLines = 2,
                    overflow = TextOverflow.Ellipsis
                )
            }

            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(8.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                if (circular.vacancy.isNotBlank()) {
                    Surface(
                        color = MaterialTheme.colorScheme.secondaryContainer.copy(alpha = 0.65f),
                        shape = RoundedCornerShape(8.dp)
                    ) {
                        Text(
                            text = "পদ: ${circular.vacancy}",
                            style = MaterialTheme.typography.labelSmall,
                            fontWeight = FontWeight.SemiBold,
                            color = MaterialTheme.colorScheme.onSecondaryContainer,
                            modifier = Modifier.padding(horizontal = 8.dp, vertical = 4.dp)
                        )
                    }
                }
                Surface(
                    color = Color(0xFFEF4444).copy(alpha = 0.1f),
                    shape = RoundedCornerShape(8.dp)
                ) {
                    Text(
                        text = "শেষ তারিখ: ${circular.deadline}",
                        style = MaterialTheme.typography.labelSmall,
                        fontWeight = FontWeight.SemiBold,
                        color = amoledText(Color(0xFFDC2626)),
                        modifier = Modifier.padding(horizontal = 8.dp, vertical = 4.dp)
                    )
                }
            }

            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                OutlinedButton(
                    onClick = onDetails,
                    modifier = Modifier.weight(1f).height(38.dp),
                    shape = RoundedCornerShape(10.dp),
                    contentPadding = PaddingValues(horizontal = 10.dp)
                ) {
                    Icon(Icons.Default.Info, null, modifier = Modifier.size(15.dp))
                    Spacer(Modifier.width(5.dp))
                    Text("বিস্তারিত", fontSize = 12.sp)
                }
                Button(
                    onClick = onApply,
                    modifier = Modifier.weight(1f).height(38.dp),
                    shape = RoundedCornerShape(10.dp),
                    contentPadding = PaddingValues(horizontal = 10.dp)
                ) {
                    Icon(Icons.AutoMirrored.Filled.OpenInNew, null, modifier = Modifier.size(15.dp))
                    Spacer(Modifier.width(5.dp))
                    Text("আবেদন করুন", fontSize = 12.sp)
                }
            }
        }
    }
}
