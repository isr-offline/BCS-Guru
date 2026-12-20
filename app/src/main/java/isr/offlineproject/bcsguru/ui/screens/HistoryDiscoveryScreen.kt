package isr.offlineproject.bcsguru.ui.screens

import androidx.compose.foundation.BorderStroke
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
import androidx.compose.material.icons.filled.ChevronRight
import androidx.compose.material.icons.filled.Search
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalHapticFeedback
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import isr.offlineproject.bcsguru.data.HistoryStore
import isr.offlineproject.bcsguru.model.HistoryCategory
import isr.offlineproject.bcsguru.viewmodel.MainScreen
import isr.offlineproject.bcsguru.viewmodel.QuestionViewModel
import androidx.compose.material3.TabRowDefaults.tabIndicatorOffset
import isr.offlineproject.bcsguru.utils.LocalHapticsEnabled
import isr.offlineproject.bcsguru.utils.performLightTick

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun HistoryDiscoveryScreen(viewModel: QuestionViewModel) {
    val uiState by viewModel.uiState.collectAsState()
    var searchQuery by remember { mutableStateOf("") }
    val selectedTabIndex = uiState.historyDiscoveryTabIndex
    
    val context = androidx.compose.ui.platform.LocalContext.current
    val allEvents = remember { HistoryStore.getFullList(context) }
    
    val currentCategory = if (selectedTabIndex == 0) HistoryCategory.NATIONAL else HistoryCategory.INTERNATIONAL
    
    val filteredEvents = remember(searchQuery, selectedTabIndex) {
        allEvents.filter { it.category == currentCategory }
            .filter { 
                if (searchQuery.isEmpty()) true 
                else it.title.contains(searchQuery, ignoreCase = true) || it.period.contains(searchQuery) 
            }
    }

    Scaffold(
        topBar = {
            TopAppBar(
                title = { Text("ইতিহাসের পাতা থেকে", fontWeight = FontWeight.Bold) },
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
        ) {
            // Tab Selection
            TabRow(
                selectedTabIndex = selectedTabIndex,
                containerColor = MaterialTheme.colorScheme.background,
                contentColor = MaterialTheme.colorScheme.primary,
                indicator = { tabPositions ->
                    TabRowDefaults.SecondaryIndicator(
                        Modifier.tabIndicatorOffset(tabPositions[selectedTabIndex]),
                        color = MaterialTheme.colorScheme.primary
                    )
                }
            ) {
                Tab(
                    selected = selectedTabIndex == 0,
                    onClick = { viewModel.setHistoryDiscoveryTabIndex(0) },
                    text = { Text("বাংলাদেশ (National)", fontWeight = FontWeight.Bold) }
                )
                Tab(
                    selected = selectedTabIndex == 1,
                    onClick = { viewModel.setHistoryDiscoveryTabIndex(1) },
                    text = { Text("আন্তর্জাতিক (International)", fontWeight = FontWeight.Bold) }
                )
            }

            Column(modifier = Modifier.padding(horizontal = 16.dp)) {
                // Search Bar
                OutlinedTextField(
                    value = searchQuery,
                    onValueChange = { searchQuery = it },
                    modifier = Modifier.fillMaxWidth().padding(vertical = 12.dp),
                    placeholder = { Text("ইতিহাসের ঘটনা খুঁজুন...") },
                    leadingIcon = { Icon(Icons.Default.Search, contentDescription = null) },
                    shape = RoundedCornerShape(16.dp),
                    colors = OutlinedTextFieldDefaults.colors(
                        focusedBorderColor = MaterialTheme.colorScheme.primary,
                        unfocusedBorderColor = MaterialTheme.colorScheme.outlineVariant
                    )
                )

                if (filteredEvents.isEmpty()) {
                    Box(Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
                        Text("কোনো ঘটনা খুঁজে পাওয়া যায়নি", color = Color.Gray)
                    }
                } else {
                    val scrollState = androidx.compose.foundation.lazy.grid.rememberLazyGridState(
                        initialFirstVisibleItemIndex = uiState.historyScrollIndex
                    )

                    LaunchedEffect(scrollState.firstVisibleItemIndex) {
                        viewModel.updateHistoryScrollIndex(scrollState.firstVisibleItemIndex)
                    }

                    LazyVerticalGrid(
                        columns = GridCells.Fixed(1),
                        state = scrollState,
                        verticalArrangement = Arrangement.spacedBy(16.dp),
                        contentPadding = PaddingValues(bottom = 24.dp),
                        modifier = Modifier.fillMaxSize()
                    ) {
                        items(filteredEvents) { event ->
                            HistoryEventGridItem(event) {
                                viewModel.selectHistoryEvent(event, filteredEvents)
                            }
                        }
                    }
                }
            }
        }
    }
}

@Composable
fun HistoryEventGridItem(event: isr.offlineproject.bcsguru.model.HistoryEvent, onClick: () -> Unit) {
    val haptic = LocalHapticFeedback.current
    val hapticsEnabled = LocalHapticsEnabled.current
    val eventColor = remember(event.color) { Color(event.color) }

    Card(
        modifier = Modifier
            .fillMaxWidth()
            .clickable {
                haptic.performLightTick(hapticsEnabled)
                onClick()
            },
        shape = RoundedCornerShape(16.dp),
        colors = CardDefaults.cardColors(
            containerColor = MaterialTheme.colorScheme.surfaceContainer
        ),
        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.35f)),
        elevation = CardDefaults.cardElevation(1.dp)
    ) {
        Row(
            modifier = Modifier
                .padding(14.dp)
                .fillMaxWidth(),
            verticalAlignment = Alignment.CenterVertically
        ) {
            Surface(
                modifier = Modifier.size(46.dp),
                shape = RoundedCornerShape(14.dp),
                color = eventColor.copy(alpha = 0.12f)
            ) {
                Box(contentAlignment = Alignment.Center) {
                    Icon(event.icon, null, tint = eventColor, modifier = Modifier.size(22.dp))
                }
            }

            Spacer(Modifier.width(14.dp))

            Column(modifier = Modifier.weight(1f)) {
                Surface(
                    color = eventColor.copy(alpha = 0.1f),
                    shape = RoundedCornerShape(6.dp)
                ) {
                    Text(
                        text = event.period,
                        fontSize = 10.sp,
                        fontWeight = FontWeight.Bold,
                        color = eventColor,
                        modifier = Modifier.padding(horizontal = 6.dp, vertical = 2.dp)
                    )
                }
                Spacer(Modifier.height(4.dp))
                Text(
                    text = event.title,
                    fontWeight = FontWeight.Bold,
                    fontSize = 15.sp,
                    color = MaterialTheme.colorScheme.onSurface,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
                Text(
                    text = event.description,
                    fontSize = 12.sp,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
            }

            Spacer(Modifier.width(8.dp))

            Icon(
                Icons.Default.ChevronRight,
                contentDescription = null,
                tint = MaterialTheme.colorScheme.onSurfaceVariant,
                modifier = Modifier.size(20.dp)
            )
        }
    }
}
