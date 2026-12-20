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
import androidx.compose.material.icons.filled.Search
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import isr.offlineproject.bcsguru.model.Organization
import isr.offlineproject.bcsguru.viewmodel.MainScreen
import isr.offlineproject.bcsguru.viewmodel.QuestionViewModel
import isr.offlineproject.bcsguru.ui.theme.amoledAccent
import isr.offlineproject.bcsguru.ui.theme.amoledSurface
import isr.offlineproject.bcsguru.ui.theme.amoledText

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun OrganizationListScreen(viewModel: QuestionViewModel) {
    val uiState by viewModel.uiState.collectAsState()
    var searchQuery by remember { mutableStateOf("") }
    
    val filteredList = uiState.organizations.filter {
        it.title.contains(searchQuery, ignoreCase = true) || 
        it.fullName.contains(searchQuery, ignoreCase = true) ||
        it.category.contains(searchQuery, ignoreCase = true)
    }

    Scaffold(
        topBar = {
            Column(modifier = Modifier.background(MaterialTheme.colorScheme.surface)) {
                TopAppBar(
                    title = { Text("সংস্থা ও জোট", fontWeight = FontWeight.Black) },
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
                    placeholder = { Text("সংস্থা খুঁজুন (যেমন: জাতিসংঘ, সার্ক)") },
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
        LazyColumn(
            modifier = Modifier
                .fillMaxSize()
                .padding(paddingValues)
                .background(amoledSurface(Color(0xFFF8FAFC))),
            contentPadding = PaddingValues(16.dp),
            verticalArrangement = Arrangement.spacedBy(16.dp)
        ) {
            items(filteredList) { item ->
                OrganizationListItem(
                    item = item,
                    isSaved = uiState.savedOrganizationIds.contains(item.id),
                    isRead = uiState.readOrganizationIds.contains(item.id),
                    onClick = { viewModel.selectOrganization(item, if (filteredList.size < uiState.organizations.size) filteredList else null) }
                )
            }
            
            if (filteredList.isEmpty()) {
                item {
                    Box(Modifier.fillMaxWidth().padding(32.dp), contentAlignment = Alignment.Center) {
                        Text("কোনো সংস্থা পাওয়া যায়নি", color = Color.Gray)
                    }
                }
            }
        }
    }
}

@Composable
fun OrganizationListItem(
    item: Organization,
    isSaved: Boolean,
    isRead: Boolean,
    onClick: () -> Unit
) {
    val themeColor = Color(item.color)
    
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
                    item.icon, 
                    null, 
                    tint = themeColor, 
                    modifier = Modifier.size(28.dp)
                )
            }
            
            Spacer(Modifier.width(16.dp))
            
            Column(modifier = Modifier.weight(1f)) {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Text(
                        item.title,
                        fontWeight = FontWeight.Bold,
                        fontSize = 18.sp,
                        color = amoledText(Color(0xFF1E293B))
                    )
                    if (isRead) {
                        Spacer(Modifier.width(8.dp))
                        Box(Modifier.size(6.dp).background(amoledAccent(Color(0xFF10B981)), CircleShape))
                    }
                }
                Text(
                    item.category,
                    fontSize = 12.sp,
                    color = themeColor,
                    fontWeight = FontWeight.ExtraBold
                )
                Text(
                    "সদর দপ্তর: ${item.headquarters}",
                    fontSize = 13.sp,
                    color = Color.Gray,
                    maxLines = 1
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
