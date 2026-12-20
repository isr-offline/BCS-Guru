package isr.offlineproject.bcsguru.ui.screens

import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.grid.GridCells
import androidx.compose.foundation.lazy.grid.LazyVerticalGrid
import androidx.compose.foundation.lazy.grid.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.ArrowBack
import androidx.compose.material.icons.automirrored.filled.*
import androidx.compose.material.icons.filled.Search
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import isr.offlineproject.bcsguru.data.DidYouKnowStore
import isr.offlineproject.bcsguru.viewmodel.MainScreen
import isr.offlineproject.bcsguru.viewmodel.QuestionViewModel
import isr.offlineproject.bcsguru.ui.theme.amoledText
import isr.offlineproject.bcsguru.ui.theme.amoledSurface

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun DidYouKnowListScreen(viewModel: QuestionViewModel) {
    var searchQuery by remember { mutableStateOf("") }
    val context = androidx.compose.ui.platform.LocalContext.current
    val allFacts = remember { DidYouKnowStore.getFullList(context) }
    val filteredFacts = remember(searchQuery) {
        if (searchQuery.isEmpty()) allFacts
        else allFacts.filter { it.title.contains(searchQuery, ignoreCase = true) || it.category.contains(searchQuery) }
    }

    Scaffold(
        topBar = {
            TopAppBar(
                title = { Text("তুমি কি জানো?", fontWeight = FontWeight.Bold) },
                navigationIcon = {
                    IconButton(onClick = { viewModel.navigateTo(MainScreen.HOME) }) {
                        Icon(Icons.AutoMirrored.Filled.ArrowBack, contentDescription = "Back")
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
                modifier = Modifier.fillMaxWidth().padding(vertical = 12.dp),
                placeholder = { Text("তথ্য খুঁজুন...") },
                leadingIcon = { Icon(Icons.Default.Search, contentDescription = null) },
                shape = RoundedCornerShape(16.dp),
                colors = OutlinedTextFieldDefaults.colors(
                    focusedBorderColor = MaterialTheme.colorScheme.primary,
                    unfocusedBorderColor = MaterialTheme.colorScheme.outlineVariant
                )
            )

            if (filteredFacts.isEmpty()) {
                Box(Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
                    Text("কোনো তথ্য খুঁজে পাওয়া যায়নি", color = Color.Gray)
                }
            } else {
                val uiState by viewModel.uiState.collectAsState()
                val scrollState = androidx.compose.foundation.lazy.grid.rememberLazyGridState(
                    initialFirstVisibleItemIndex = uiState.dykScrollIndex
                )

                LaunchedEffect(scrollState.firstVisibleItemIndex) {
                    viewModel.updateDykScrollIndex(scrollState.firstVisibleItemIndex)
                }

                LazyVerticalGrid(
                    columns = GridCells.Fixed(1),
                    state = scrollState,
                    verticalArrangement = Arrangement.spacedBy(12.dp),
                    contentPadding = PaddingValues(bottom = 24.dp)
                ) {
                    items(filteredFacts) { fact ->
                        DidYouKnowItem(fact) {
                            viewModel.selectDidYouKnow(fact, if (filteredFacts.size < allFacts.size) filteredFacts else null)
                        }
                    }
                }
            }
        }
    }
}

@Composable
fun DidYouKnowItem(fact: isr.offlineproject.bcsguru.model.DidYouKnow, onClick: () -> Unit) {
    Card(
        modifier = Modifier
            .fillMaxWidth()
            .clickable(onClick = onClick),
        shape = RoundedCornerShape(16.dp),
        colors = CardDefaults.cardColors(containerColor = amoledSurface(Color.White)),
        elevation = CardDefaults.cardElevation(1.dp)
    ) {
        Row(
            modifier = Modifier.padding(16.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            Box(
                modifier = Modifier
                    .size(48.dp)
                    .background(Color(fact.color).copy(alpha = 0.1f), RoundedCornerShape(12.dp)),
                contentAlignment = Alignment.Center
            ) {
                Icon(fact.icon, null, tint = Color(fact.color), modifier = Modifier.size(24.dp))
            }
            
            Spacer(Modifier.width(16.dp))
            
            Column {
                Text(fact.title, fontWeight = FontWeight.Bold, fontSize = 16.sp, color = amoledText(Color(0xFF1E293B)))
                Text(fact.category, fontSize = 12.sp, color = Color(fact.color), fontWeight = FontWeight.SemiBold)
            }
        }
    }
}
