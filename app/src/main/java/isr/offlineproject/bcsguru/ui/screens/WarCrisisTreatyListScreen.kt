package isr.offlineproject.bcsguru.ui.screens

import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.*
import androidx.compose.material.icons.filled.Bookmark
import androidx.compose.material.icons.filled.Search
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import isr.offlineproject.bcsguru.model.WarCrisisTreaty
import isr.offlineproject.bcsguru.viewmodel.MainScreen
import isr.offlineproject.bcsguru.viewmodel.QuestionViewModel
import isr.offlineproject.bcsguru.ui.theme.amoledSurface
import isr.offlineproject.bcsguru.ui.theme.amoledText

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun WarCrisisTreatyListScreen(viewModel: QuestionViewModel) {
    val uiState by viewModel.uiState.collectAsState()
    var searchQuery by remember { mutableStateOf("") }
    
    val filteredList = uiState.warCrisisTreaties.filter {
        it.title.contains(searchQuery, ignoreCase = true) || 
        it.category.contains(searchQuery, ignoreCase = true)
    }

    Scaffold(
        topBar = {
            Column(modifier = Modifier.background(MaterialTheme.colorScheme.surface)) {
                TopAppBar(
                    title = { Text("ঘটনাপঞ্জি (Timeline)", fontWeight = FontWeight.Black) },
                    navigationIcon = {
                        IconButton(onClick = { viewModel.navigateTo(MainScreen.HOME) }) {
                            Icon(Icons.AutoMirrored.Filled.ArrowBack, contentDescription = "Back")
                        }
                    }
                )
                OutlinedTextField(
                    value = searchQuery,
                    onValueChange = { searchQuery = it },
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 16.dp, vertical = 8.dp),
                    placeholder = { Text("খুঁজুন (যেমন: যুদ্ধ, চুক্তি)") },
                    leadingIcon = { Icon(Icons.Default.Search, null) },
                    shape = RoundedCornerShape(16.dp),
                    colors = OutlinedTextFieldDefaults.colors(
                        focusedContainerColor = Color.White,
                        unfocusedContainerColor = Color.White,
                        unfocusedBorderColor = Color.LightGray.copy(alpha = 0.5f)
                    )
                )
                Spacer(Modifier.height(8.dp))
            }
        }
    ) { paddingValues ->
        Box(modifier = Modifier.fillMaxSize().padding(paddingValues).background(amoledSurface(Color(0xFFF8FAFC)))) {
            // Background Timeline Axis (Continuous Line)
            if (filteredList.isNotEmpty()) {
                Box(
                    modifier = Modifier
                        .padding(start = 39.dp) // Aligned with the node center
                        .fillMaxHeight()
                        .width(2.dp)
                        .background(Color.LightGray.copy(alpha = 0.3f))
                )
            }

            LazyColumn(
                modifier = Modifier.fillMaxSize(),
                contentPadding = PaddingValues(bottom = 32.dp, top = 16.dp),
                verticalArrangement = Arrangement.spacedBy(0.dp) // Spacing handled inside items
            ) {
                itemsIndexed(filteredList) { index, item ->
                    WarCrisisTreatyTimelineItem(
                        item = item,
                        isFirst = index == 0,
                        isLast = index == filteredList.lastIndex,
                        isSaved = uiState.savedWarCrisisTreatyIds.contains(item.id),
                        isRead = uiState.readWarCrisisTreatyIds.contains(item.id),
                        onClick = { viewModel.selectWarCrisisTreaty(item, if (filteredList.size < uiState.warCrisisTreaties.size) filteredList else null) }
                    )
                }
            }
            
            if (filteredList.isEmpty()) {
                Box(Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
                    Text("কোনো তথ্য পাওয়া যায়নি", color = Color.Gray)
                }
            }
        }
    }
}

@Composable
fun WarCrisisTreatyTimelineItem(
    item: WarCrisisTreaty,
    isFirst: Boolean,
    isLast: Boolean,
    isSaved: Boolean,
    isRead: Boolean,
    onClick: () -> Unit
) {
    val themeColor = Color(item.color)
    
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .padding(horizontal = 16.dp),
        verticalAlignment = Alignment.Top
    ) {
        // Visual Timeline Node
        Column(
            horizontalAlignment = Alignment.CenterHorizontally,
            modifier = Modifier.width(48.dp)
        ) {
            Box(
                modifier = Modifier
                    .size(24.dp)
                    .background(themeColor.copy(alpha = 0.1f), CircleShape)
                    .padding(4.dp),
                contentAlignment = Alignment.Center
            ) {
                Box(
                    modifier = Modifier
                        .size(10.dp)
                        .background(if (isRead) themeColor else Color.White, CircleShape)
                        .then(if (!isRead) Modifier.background(amoledSurface(Color.White), CircleShape).padding(2.dp).background(themeColor, CircleShape) else Modifier)
                )
            }
            
            if (!isLast) {
                Box(
                    modifier = Modifier
                        .width(2.dp)
                        .height(110.dp) // Adjusted to Card height + spacing
                        .background(Color.LightGray.copy(alpha = 0.3f))
                )
            }
        }

        Spacer(Modifier.width(8.dp))

        // Event Card
        Card(
            modifier = Modifier
                .weight(1f)
                .padding(bottom = 24.dp)
                .clickable(onClick = onClick),
            shape = RoundedCornerShape(24.dp),
            colors = CardDefaults.cardColors(containerColor = amoledSurface(Color.White)),
            elevation = CardDefaults.cardElevation(defaultElevation = 2.dp)
        ) {
            Row(
                modifier = Modifier.padding(16.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                Column(modifier = Modifier.weight(1f)) {
                    Surface(
                        color = themeColor.copy(alpha = 0.1f),
                        shape = RoundedCornerShape(8.dp)
                    ) {
                        Text(
                            text = item.category.uppercase(),
                            fontSize = 10.sp,
                            fontWeight = FontWeight.ExtraBold,
                            color = themeColor,
                            modifier = Modifier.padding(horizontal = 8.dp, vertical = 4.dp)
                        )
                    }
                    Spacer(Modifier.height(8.dp))
                    Text(
                        item.title,
                        fontWeight = FontWeight.Bold,
                        fontSize = 17.sp,
                        color = amoledText(Color(0xFF1E293B))
                    )
                    Text(
                        item.period,
                        fontSize = 12.sp,
                        color = Color.Gray,
                        fontWeight = FontWeight.Medium
                    )
                }
                
                Box(
                    modifier = Modifier
                        .size(44.dp)
                        .background(themeColor.copy(alpha = 0.05f), RoundedCornerShape(12.dp)),
                    contentAlignment = Alignment.Center
                ) {
                    Icon(
                        item.icon,
                        null,
                        tint = themeColor,
                        modifier = Modifier.size(22.dp)
                    )
                }
            }
        }
    }
}
