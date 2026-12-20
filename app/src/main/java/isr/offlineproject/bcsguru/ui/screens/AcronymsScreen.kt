package isr.offlineproject.bcsguru.ui.screens

import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.*
import androidx.compose.material.icons.filled.Bookmark
import androidx.compose.material.icons.filled.Description
import androidx.compose.material.icons.filled.Search
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import isr.offlineproject.bcsguru.model.Acronym
import isr.offlineproject.bcsguru.viewmodel.MainScreen
import isr.offlineproject.bcsguru.viewmodel.QuestionViewModel
import isr.offlineproject.bcsguru.ui.theme.amoledAccent
import isr.offlineproject.bcsguru.ui.theme.amoledSurface
import isr.offlineproject.bcsguru.ui.theme.amoledText

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun AcronymsScreen(viewModel: QuestionViewModel) {
    val uiState by viewModel.uiState.collectAsState()
    var searchQuery by remember { mutableStateOf("") }
    var selectedCategory by remember { mutableStateOf("All") }
    
    val categories = remember(uiState.acronyms) {
        listOf("All") + uiState.acronyms.map { it.category }.distinct().sorted()
    }
    
    val filteredList = uiState.acronyms.filter {
        (selectedCategory == "All" || it.category == selectedCategory) &&
        (it.acronym.contains(searchQuery, ignoreCase = true) || 
         it.fullForm.contains(searchQuery, ignoreCase = true) ||
         it.description.contains(searchQuery, ignoreCase = true) ||
         it.category.contains(searchQuery, ignoreCase = true))
    }

    Scaffold(
        topBar = {
            Column(modifier = Modifier.background(MaterialTheme.colorScheme.surface)) {
                TopAppBar(
                    title = { Text("গুরুত্বপূর্ণ পূর্ণরূপ", fontWeight = FontWeight.Black) },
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
                    placeholder = { Text("খুঁজুন (যেমন: NATO, BRICS)") },
                    leadingIcon = { Icon(Icons.Default.Search, null) },
                    shape = RoundedCornerShape(16.dp),
                    colors = OutlinedTextFieldDefaults.colors(
                        focusedContainerColor = Color.White,
                        unfocusedContainerColor = Color.White,
                        unfocusedBorderColor = Color.LightGray.copy(alpha = 0.5f)
                    )
                )
                
                // Category Filter
                ScrollableTabRow(
                    selectedTabIndex = categories.indexOf(selectedCategory),
                    edgePadding = 16.dp,
                    containerColor = Color.Transparent,
                    divider = {},
                    indicator = {}
                ) {
                    categories.forEach { category ->
                        val isSelected = selectedCategory == category
                        Tab(
                            selected = isSelected,
                            onClick = { selectedCategory = category },
                            modifier = Modifier.padding(horizontal = 4.dp, vertical = 8.dp)
                        ) {
                            Surface(
                                color = if (isSelected) MaterialTheme.colorScheme.primary else Color.White,
                                shape = RoundedCornerShape(20.dp),
                                border = androidx.compose.foundation.BorderStroke(
                                    1.dp, 
                                    if (isSelected) Color.Transparent else Color.LightGray
                                )
                            ) {
                                val displayText = if (category == "All") "সবগুলো" else category
                                Text(
                                    text = displayText,
                                    modifier = Modifier.padding(horizontal = 16.dp, vertical = 8.dp),
                                    color = if (isSelected) Color.White else Color.Gray,
                                    fontWeight = FontWeight.Bold,
                                    fontSize = 14.sp
                                )
                            }
                        }
                    }
                }
                Spacer(Modifier.height(8.dp))
            }
        }
    ) { paddingValues ->
        LazyColumn(
            modifier = Modifier
                .fillMaxSize()
                .padding(paddingValues)
                .background(amoledSurface(Color(0xFFF8FAFC))),
            contentPadding = PaddingValues(16.dp),
            verticalArrangement = Arrangement.spacedBy(16.dp)
        ) {
            items(filteredList) { item ->
                AcronymListItem(
                    item = item,
                    isSaved = uiState.savedAcronymIds.contains(item.id),
                    isRead = uiState.readAcronymIds.contains(item.id),
                    onClick = { viewModel.selectAcronym(item, if (filteredList.size < uiState.acronyms.size) filteredList else null) }
                )
            }
            
            if (filteredList.isEmpty()) {
                item {
                    Box(Modifier.fillMaxWidth().padding(32.dp), contentAlignment = Alignment.Center) {
                        Text("কোনো পূর্ণরূপ পাওয়া যায়নি", color = Color.Gray)
                    }
                }
            }
        }
    }
}

@Composable
fun AcronymListItem(
    item: Acronym,
    isSaved: Boolean,
    isRead: Boolean,
    onClick: () -> Unit
) {
    val themeColor = isr.offlineproject.bcsguru.data.parseSafeColor(item.color)
    
    Card(
        modifier = Modifier
            .fillMaxWidth()
            .clickable(onClick = onClick),
        shape = RoundedCornerShape(24.dp),
        colors = CardDefaults.cardColors(containerColor = amoledSurface(Color.White)),
        elevation = CardDefaults.cardElevation(2.dp)
    ) {
        Row(
            modifier = Modifier.padding(16.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            Box(
                modifier = Modifier
                    .size(52.dp)
                    .background(themeColor.copy(alpha = 0.1f), RoundedCornerShape(16.dp)),
                contentAlignment = Alignment.Center
            ) {
                Icon(
                    Icons.Default.Description, 
                    null, 
                    tint = themeColor, 
                    modifier = Modifier.size(28.dp)
                )
            }
            
            Spacer(Modifier.width(16.dp))
            
            Column(modifier = Modifier.weight(1f)) {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Text(
                        item.acronym,
                        fontWeight = FontWeight.Bold,
                        fontSize = 17.sp,
                        color = amoledText(Color(0xFF1E293B))
                    )
                    if (isRead) {
                        Spacer(Modifier.width(8.dp))
                        Box(Modifier.size(6.dp).background(amoledAccent(Color(0xFF10B981)), CircleShape))
                    }
                }
                Text(
                    item.fullForm,
                    fontSize = 13.sp,
                    color = Color.DarkGray,
                    fontWeight = FontWeight.Medium,
                    maxLines = 1
                )
                Spacer(Modifier.height(2.dp))
                Text(
                    item.category,
                    fontSize = 11.sp,
                    color = themeColor,
                    fontWeight = FontWeight.ExtraBold
                )
            }
            
            if (isSaved) {
                Icon(
                    Icons.Default.Bookmark,
                    null,
                    tint = themeColor,
                    modifier = Modifier.size(20.dp)
                )
            }
        }
    }
}
