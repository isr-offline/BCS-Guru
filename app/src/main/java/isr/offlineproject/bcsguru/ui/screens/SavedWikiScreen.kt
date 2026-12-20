package isr.offlineproject.bcsguru.ui.screens

import android.widget.Toast
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.filled.AutoStories
import androidx.compose.material.icons.filled.Bookmark
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import isr.offlineproject.bcsguru.data.FreeAiSearch
import isr.offlineproject.bcsguru.data.SavedWikiArticleStore
import isr.offlineproject.bcsguru.data.SavedWikiEntry
import isr.offlineproject.bcsguru.data.WikiAnswerCache
import isr.offlineproject.bcsguru.ui.theme.amoledAccent
import isr.offlineproject.bcsguru.ui.theme.amoledSurface
import isr.offlineproject.bcsguru.viewmodel.MainScreen
import isr.offlineproject.bcsguru.viewmodel.QuestionViewModel
import kotlinx.coroutines.launch

/**
 * Lists every Wikipedia answer the user has permanently saved from the search
 * sheet. Tapping a card re-opens the search sheet for that question — the saved
 * answer loads instantly from the cache.
 */
@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun SavedWikiScreen(viewModel: QuestionViewModel) {
    val context = LocalContext.current
    val scope = rememberCoroutineScope()

    var entries by remember { mutableStateOf<List<SavedWikiEntry>>(emptyList()) }
    var savedArticles by remember {
        mutableStateOf<List<SavedWikiArticleStore.SavedArticle>>(emptyList())
    }
    var loading by remember { mutableStateOf(true) }
    var openEntry by remember { mutableStateOf<SavedWikiEntry?>(null) }

    remember { WikiAnswerCache.init(context) }
    remember { SavedWikiArticleStore.init(context) }

    fun load() {
        scope.launch {
            loading = true
            entries = WikiAnswerCache.savedEntries()
            savedArticles = SavedWikiArticleStore.all()
            loading = false
        }
    }

    LaunchedEffect(Unit) { load() }

    fun unsave(entry: SavedWikiEntry) {
        scope.launch {
            WikiAnswerCache.remove(entry.key)
            entries = entries.filter { it.key != entry.key }
            Toast.makeText(context, "সংরক্ষণ সরানো হয়েছে", Toast.LENGTH_SHORT).show()
        }
    }

    fun unsaveArticle(article: SavedWikiArticleStore.SavedArticle) {
        scope.launch {
            SavedWikiArticleStore.remove(article.key)
            savedArticles = savedArticles.filter { it.key != article.key }
            Toast.makeText(context, "সংরক্ষণ সরানো হয়েছে", Toast.LENGTH_SHORT).show()
        }
    }

    Scaffold(
        topBar = {
            TopAppBar(
                title = {
                    Column {
                        Text("সংরক্ষিত উইকিপিডিয়া", fontWeight = FontWeight.Bold)
                        Text(
                            when {
                                loading -> "লোড হচ্ছে..."
                                entries.isEmpty() && savedArticles.isEmpty() -> "কোনো কিছু নেই"
                                else -> {
                                    val parts = mutableListOf<String>()
                                    if (entries.isNotEmpty()) parts.add("উত্তর ${entries.size}")
                                    if (savedArticles.isNotEmpty()) parts.add("আর্টিকেল ${savedArticles.size}")
                                    parts.joinToString(" · ")
                                }
                            },
                            fontSize = 11.sp,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                },
                navigationIcon = {
                    IconButton(onClick = { viewModel.navigateTo(MainScreen.HOME) }) {
                        Icon(Icons.AutoMirrored.Filled.ArrowBack, "Back")
                    }
                }
            )
        }
    ) { padding ->
        Box(
            modifier = Modifier
                .fillMaxSize()
                .padding(padding)
                .background(MaterialTheme.colorScheme.background)
        ) {
            when {
                loading -> {
                    Box(Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
                        CircularProgressIndicator(color = amoledAccent(Color(0xFF6366F1)))
                    }
                }

                entries.isEmpty() && savedArticles.isEmpty() -> EmptySaved(
                    Icons.Default.AutoStories,
                    "এখনো কোনো উইকিপিডিয়া উত্তর বা আর্টিকেল সংরক্ষণ করা হয়নি"
                )

                else -> LazyColumn(
                    modifier = Modifier.fillMaxSize(),
                    contentPadding = PaddingValues(16.dp),
                    verticalArrangement = Arrangement.spacedBy(12.dp)
                ) {
                    // ── Saved full articles (from the wiki reader) ──
                    if (savedArticles.isNotEmpty()) {
                        item {
                            SectionTitle("সংরক্ষিত আর্টিকেল", "${savedArticles.size}টি")
                        }
                        items(savedArticles, key = { "art_${it.key}" }) { saved ->
                            SavedArticleCard(
                                saved = saved,
                                onClick = {
                                    viewModel.openSavedWikiArticle(saved.topic, saved.article)
                                },
                                onRemove = { unsaveArticle(saved) }
                            )
                        }
                    }

                    // ── Saved answers (from the search sheet) ──
                    if (entries.isNotEmpty()) {
                        item {
                            SectionTitle("সংরক্ষিত উত্তর", "${entries.size}টি")
                        }
                        items(entries, key = { "ans_${it.key}" }) { entry ->
                            SavedWikiCard(
                                entry = entry,
                                onClick = { openEntry = entry },
                                onRemove = { unsave(entry) }
                            )
                        }
                    }
                }
            }
        }
    }

    openEntry?.let { entry ->
        SearchWebSheet(
            query = entry.query,
            onDismiss = {
                openEntry = null
                load()   // refresh in case the user un-saved inside the sheet
            },
            questionId = entry.key
                .takeIf { it.startsWith("question:") }
                ?.removePrefix("question:")
        )
    }
}

@Composable
private fun SavedWikiCard(
    entry: SavedWikiEntry,
    onClick: () -> Unit,
    onRemove: () -> Unit
) {
    Card(
        onClick = onClick,
        modifier = Modifier.fillMaxWidth(),
        shape = RoundedCornerShape(16.dp),
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
        elevation = CardDefaults.cardElevation(2.dp),
        border = androidx.compose.foundation.BorderStroke(1.dp, amoledSurface(Color(0xFFEEEEEE)))
    ) {
        Column(modifier = Modifier.padding(16.dp)) {
            // ── Article title + unsave ──
            Row(verticalAlignment = Alignment.CenterVertically) {
                Icon(
                    Icons.Default.AutoStories,
                    null,
                    modifier = Modifier.size(18.dp),
                    tint = amoledAccent(Color(0xFF6366F1))
                )
                Spacer(Modifier.width(8.dp))
                Text(
                    entry.answer.title,
                    modifier = Modifier.weight(1f),
                    fontSize = 15.sp,
                    fontWeight = FontWeight.Bold,
                    color = MaterialTheme.colorScheme.onSurface,
                    maxLines = 2,
                    overflow = TextOverflow.Ellipsis
                )
                IconButton(onClick = onRemove, modifier = Modifier.size(32.dp)) {
                    Icon(
                        Icons.Default.Bookmark,
                        "সংরক্ষণ সরান",
                        modifier = Modifier.size(18.dp),
                        tint = amoledAccent(Color(0xFF10B981))
                    )
                }
            }

            // ── Question text (hidden when unknown, e.g. old question-keyed saves) ──
            if (entry.query.isNotBlank()) {
                Spacer(Modifier.height(6.dp))
                Text(
                    "প্রশ্ন: ${entry.query}",
                    fontSize = 12.5.sp,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    maxLines = 2,
                    overflow = TextOverflow.Ellipsis
                )
            }

            // ── Source badge ──
            Spacer(Modifier.height(10.dp))
            Surface(
                shape = RoundedCornerShape(50),
                color = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.6f)
            ) {
                Text(
                    "${entry.answer.sourceName} · " +
                        (if (entry.answer.sourceLanguage == "bn") "বাংলা" else "English"),
                    fontSize = 11.sp,
                    fontWeight = FontWeight.Medium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    modifier = Modifier.padding(horizontal = 10.dp, vertical = 4.dp)
                )
            }

            // ── Summary preview ──
            Spacer(Modifier.height(8.dp))
            Text(
                entry.answer.summary,
                fontSize = 13.5.sp,
                lineHeight = 20.sp,
                color = MaterialTheme.colorScheme.onSurface.copy(alpha = 0.85f),
                maxLines = 3,
                overflow = TextOverflow.Ellipsis
            )
        }
    }
}

@Composable
private fun SectionTitle(title: String, subtitle: String) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .padding(top = 4.dp, bottom = 2.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        Text(
            title,
            fontSize = 16.sp,
            fontWeight = FontWeight.Bold,
            color = MaterialTheme.colorScheme.onSurface
        )
        Spacer(Modifier.width(8.dp))
        Surface(
            shape = RoundedCornerShape(50),
            color = amoledAccent(Color(0xFF6366F1)).copy(alpha = 0.15f)
        ) {
            Text(
                subtitle,
                fontSize = 11.sp,
                fontWeight = FontWeight.Medium,
                color = amoledAccent(Color(0xFF6366F1)),
                modifier = Modifier.padding(horizontal = 8.dp, vertical = 2.dp)
            )
        }
    }
}

@Composable
private fun SavedArticleCard(
    saved: SavedWikiArticleStore.SavedArticle,
    onClick: () -> Unit,
    onRemove: () -> Unit
) {
    Card(
        onClick = onClick,
        modifier = Modifier.fillMaxWidth(),
        shape = RoundedCornerShape(16.dp),
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
        elevation = CardDefaults.cardElevation(2.dp),
        border = androidx.compose.foundation.BorderStroke(1.dp, amoledSurface(Color(0xFFEEEEEE)))
    ) {
        Column(modifier = Modifier.padding(16.dp)) {
            // ── Article title + unsave ──
            Row(verticalAlignment = Alignment.CenterVertically) {
                Icon(
                    Icons.Default.AutoStories,
                    null,
                    modifier = Modifier.size(18.dp),
                    tint = amoledAccent(Color(0xFF6366F1))
                )
                Spacer(Modifier.width(8.dp))
                Text(
                    saved.article.title,
                    modifier = Modifier.weight(1f),
                    fontSize = 15.sp,
                    fontWeight = FontWeight.Bold,
                    color = MaterialTheme.colorScheme.onSurface,
                    maxLines = 2,
                    overflow = TextOverflow.Ellipsis
                )
                IconButton(onClick = onRemove, modifier = Modifier.size(32.dp)) {
                    Icon(
                        Icons.Default.Bookmark,
                        "সংরক্ষণ সরান",
                        modifier = Modifier.size(18.dp),
                        tint = amoledAccent(Color(0xFF10B981))
                    )
                }
            }

            // ── Topic line ──
            if (saved.topic.isNotBlank()) {
                Spacer(Modifier.height(6.dp))
                Text(
                    "টপিক: ${saved.topic}",
                    fontSize = 12.5.sp,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    maxLines = 2,
                    overflow = TextOverflow.Ellipsis
                )
            }

            // ── Source badge ──
            Spacer(Modifier.height(10.dp))
            Surface(
                shape = RoundedCornerShape(50),
                color = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.6f)
            ) {
                Text(
                    "${saved.article.sourceName} · " +
                        (if (saved.article.language == "bn") "বাংলা" else "English"),
                    fontSize = 11.sp,
                    fontWeight = FontWeight.Medium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    modifier = Modifier.padding(horizontal = 10.dp, vertical = 4.dp)
                )
            }

            // ── Content preview ──
            Spacer(Modifier.height(8.dp))
            Text(
                FreeAiSearch.stripSectionMarkers(saved.article.content)
                    .trim()
                    .replace(Regex("\\n{2,}"), "\n"),
                fontSize = 13.5.sp,
                lineHeight = 20.sp,
                color = MaterialTheme.colorScheme.onSurface.copy(alpha = 0.85f),
                maxLines = 3,
                overflow = TextOverflow.Ellipsis
            )
        }
    }
}
