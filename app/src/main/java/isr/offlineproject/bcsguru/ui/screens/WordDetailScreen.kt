package isr.offlineproject.bcsguru.ui.screens

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.pager.HorizontalPager
import androidx.compose.foundation.pager.rememberPagerState
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.*
import androidx.compose.material.icons.automirrored.filled.*
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import isr.offlineproject.bcsguru.model.Word
import isr.offlineproject.bcsguru.viewmodel.MainScreen
import isr.offlineproject.bcsguru.viewmodel.QuestionViewModel
import isr.offlineproject.bcsguru.ui.theme.amoledAccent
import isr.offlineproject.bcsguru.ui.theme.amoledText

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun WordDetailScreen(viewModel: QuestionViewModel, initialWord: Word) {
    val uiState by viewModel.uiState.collectAsState()
    val context = androidx.compose.ui.platform.LocalContext.current
    val allWords = uiState.activeFilteredWords ?: remember { isr.offlineproject.bcsguru.data.WordStore.getWords(context) }
    
    val initialIndex = allWords.indexOfFirst { it.id == initialWord.id }.coerceAtLeast(0)
    val pagerState = rememberPagerState(initialPage = initialIndex) { allWords.size }

    // Sync selection with pager
    LaunchedEffect(pagerState.currentPage) {
        viewModel.updateSelectedWord(allWords[pagerState.currentPage])
    }

    val currentWord = allWords[pagerState.currentPage]
    val isSaved = uiState.savedWordIds.contains(currentWord.id)
    val isRead = uiState.readWordIds.contains(currentWord.id)

    Scaffold(
        topBar = {
            TopAppBar(
                title = { Text("শব্দের বিস্তারিত", fontWeight = FontWeight.Bold) },
                navigationIcon = {
                    IconButton(onClick = { viewModel.navigateBackFromDetail(MainScreen.WORD_LIST) }) {
                        Icon(Icons.AutoMirrored.Filled.ArrowBack, contentDescription = "Back")
                    }
                },
                actions = {
                    IconButton(onClick = { viewModel.toggleSavedWord(currentWord.id) }) {
                        Icon(
                            if (isSaved) Icons.Default.Favorite else Icons.Default.FavoriteBorder,
                            contentDescription = "Favorite",
                            tint = if (isSaved) Color.Red else LocalContentColor.current
                        )
                    }
                    IconButton(onClick = { viewModel.toggleReadWord(currentWord.id) }) {
                        Icon(
                            if (isRead) Icons.Default.CheckCircle else Icons.Default.RadioButtonUnchecked,
                            contentDescription = "Mark as Read",
                            tint = if (isRead) amoledText(Color(0xFF10B981)) else LocalContentColor.current
                        )
                    }
                }
            )
        }
    ) { paddingValues ->
        HorizontalPager(
            state = pagerState,
            modifier = Modifier.fillMaxSize().padding(paddingValues)
        ) { pageIndex ->
            val word = allWords[pageIndex]
            WordDetailContent(word)
        }
    }
}

@Composable
fun WordDetailContent(word: Word) {
    LazyColumn(
        modifier = Modifier
            .fillMaxSize()
            .background(MaterialTheme.colorScheme.background)
    ) {
        item {
            WordHeader(word)
        }
        item {
            WordSection("অর্থ ও প্রতিশব্দ", word.meaning + "\n\nSynonyms: " + word.synonyms + "\nAntonyms: " + word.antonyms, Color(word.color))
        }
        item {
            WordSection("শব্দের পেছনের গল্প", word.story, Color(word.color))
        }
    }
}

@Composable
fun WordHeader(word: Word) {
    Box(
        modifier = Modifier
            .fillMaxWidth()
            .padding(16.dp)
            .background(Color(word.color).copy(alpha = 0.05f), RoundedCornerShape(24.dp))
            .padding(24.dp),
        contentAlignment = Alignment.Center
    ) {
        Column(horizontalAlignment = Alignment.CenterHorizontally) {
            Surface(
                shape = CircleShape,
                color = Color(word.color).copy(alpha = 0.1f),
                modifier = Modifier.size(80.dp),
                content = {
                    Box(contentAlignment = Alignment.Center) {
                        Text(
                            text = word.word.take(1).uppercase(),
                            fontSize = 40.sp,
                            fontWeight = FontWeight.Bold,
                            color = Color(word.color)
                        )
                    }
                }
            )
            Spacer(modifier = Modifier.height(16.dp))
            Text(
                text = word.word,
                fontSize = 28.sp,
                fontWeight = FontWeight.Bold,
                color = Color(word.color)
            )
            Text(
                text = word.meaning,
                fontSize = 18.sp,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )
        }
    }
}

@Composable
fun WordSection(title: String, content: String, themeColor: Color) {
    Card(
        modifier = Modifier
            .fillMaxWidth()
            .padding(horizontal = 16.dp, vertical = 8.dp),
        shape = RoundedCornerShape(16.dp),
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface)
    ) {
        Column(modifier = Modifier.padding(16.dp)) {
            Text(
                text = title,
                fontSize = 18.sp,
                fontWeight = FontWeight.Bold,
                color = themeColor
            )
            Spacer(modifier = Modifier.height(8.dp))
            Text(
                text = content,
                fontSize = 16.sp,
                lineHeight = 24.sp,
                color = MaterialTheme.colorScheme.onSurface
            )
        }
    }
}
