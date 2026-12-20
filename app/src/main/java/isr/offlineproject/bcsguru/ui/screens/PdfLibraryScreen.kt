package isr.offlineproject.bcsguru.ui.screens

import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.grid.GridCells
import androidx.compose.foundation.lazy.grid.LazyVerticalGrid
import androidx.compose.foundation.lazy.grid.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.*
import androidx.compose.material.icons.filled.Book
import androidx.compose.material3.*
import androidx.compose.runtime.Composable
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import isr.offlineproject.bcsguru.model.PdfLibrarySubject
import isr.offlineproject.bcsguru.viewmodel.MainScreen
import isr.offlineproject.bcsguru.viewmodel.QuestionViewModel
import isr.offlineproject.bcsguru.ui.theme.amoledAccent
import isr.offlineproject.bcsguru.ui.theme.amoledText
import isr.offlineproject.bcsguru.ui.theme.amoledSurface

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun PdfLibraryScreen(viewModel: QuestionViewModel) {
    val uiState by viewModel.uiState.collectAsState()
    val (library, title) = when (uiState.currentLibraryType) {
        isr.offlineproject.bcsguru.viewmodel.LibraryType.GLOBAL -> uiState.globalPdfLibrary to "PDF বুক লাইব্রেরি"
        isr.offlineproject.bcsguru.viewmodel.LibraryType.QUESTION_BANK -> uiState.questionBankLibrary to "প্রশ্ন ব্যাংক লাইব্রেরি"
        isr.offlineproject.bcsguru.viewmodel.LibraryType.PRO_BOOK -> uiState.proBookLibrary to "প্রো বুক লাইব্রেরি"
        isr.offlineproject.bcsguru.viewmodel.LibraryType.USER_PDF -> uiState.userPdfLibrary to "আমার পিডিএফ"
    }
    
    Scaffold(
        topBar = {
            TopAppBar(
                title = { Text(title) },
                navigationIcon = {
                    IconButton(onClick = { viewModel.navigateTo(MainScreen.HOME) }) {
                        Icon(Icons.AutoMirrored.Filled.ArrowBack, contentDescription = "Back")
                    }
                }
            )
        }
    ) { padding ->
        if (library.isEmpty()) {
            Box(
                modifier = Modifier
                    .fillMaxSize()
                    .padding(padding),
                contentAlignment = Alignment.Center
            ) {
                Text(
                    text = "কোনো বই পাওয়া যায়নি",
                    color = Color.Gray,
                    fontSize = 14.sp
                )
            }
        } else {
            LazyVerticalGrid(
                columns = GridCells.Fixed(2),
                contentPadding = PaddingValues(16.dp),
                horizontalArrangement = Arrangement.spacedBy(16.dp),
                verticalArrangement = Arrangement.spacedBy(16.dp),
                modifier = Modifier
                    .fillMaxSize()
                    .padding(padding)
                    .background(MaterialTheme.colorScheme.background)
            ) {
                items(library) { subject ->
                    PdfSubjectCard(subject) {
                        viewModel.selectLibrarySubject(subject)
                    }
                }
            }
        }
    }
}

@Composable
fun PdfSubjectCard(subject: PdfLibrarySubject, onClick: () -> Unit) {
    val subjectColor = when {
        subject.subject.contains("বাংলা") -> amoledAccent(Color(0xFF10B981))
        subject.subject.contains("English") -> amoledAccent(Color(0xFF6366F1))
        subject.subject.contains("বাংলাদেশ") -> amoledAccent(Color(0xFFF59E0B))
        subject.subject.contains("আন্তর্জাতিক") -> amoledAccent(Color(0xFF3B82F6))
        subject.subject.contains("বিজ্ঞান") -> amoledAccent(Color(0xFFEC4899))
        subject.subject.contains("কম্পিউটার") -> amoledAccent(Color(0xFF8B5CF6))
        subject.subject.contains("গণিত") -> amoledAccent(Color(0xFFF43F5E))
        subject.subject.contains("মানসিক") -> amoledAccent(Color(0xFF06B6D4))
        subject.subject.contains("ভূগোল") -> amoledAccent(Color(0xFF14B8A6))
        subject.subject.contains("নৈতিকতা") -> Color(0xFF64748B)
        subject.subject.contains("প্রো") -> amoledAccent(Color(0xFFEC4899))
        subject.subject.contains("নোট") -> amoledAccent(Color(0xFF3B82F6))
        subject.subject.contains("সাজেশন") -> amoledAccent(Color(0xFF8B5CF6))
        subject.subject.contains("অ্যাফেয়ার্স") || subject.subject.contains("জিকে") -> amoledAccent(Color(0xFFF59E0B))
        subject.subject.contains("শর্টকাট") || subject.subject.contains("মডেল") -> amoledAccent(Color(0xFF10B981))
        else -> Color(0xFF64748B)
    }

    Card(
        onClick = onClick,
        modifier = Modifier.height(160.dp),
        shape = RoundedCornerShape(24.dp),
        colors = CardDefaults.cardColors(containerColor = amoledSurface(Color.White)),
        elevation = CardDefaults.cardElevation(2.dp)
    ) {
        Column(
            modifier = Modifier.padding(16.dp).fillMaxSize(),
            verticalArrangement = Arrangement.Center,
            horizontalAlignment = Alignment.CenterHorizontally
        ) {
            Surface(
                color = subjectColor.copy(alpha = 0.1f),
                shape = RoundedCornerShape(16.dp),
                modifier = Modifier.size(56.dp)
            ) {
                Box(contentAlignment = Alignment.Center) {
                    Icon(Icons.Default.Book, null, tint = subjectColor, modifier = Modifier.size(28.dp))
                }
            }
            Spacer(Modifier.height(12.dp))
            Text(
                subject.subject, 
                fontWeight = FontWeight.Bold, 
                fontSize = 14.sp, 
                color = amoledText(Color(0xFF1E293B)),
                textAlign = TextAlign.Center,
                maxLines = 2,
                lineHeight = 18.sp
            )
            Text(
                "${subject.books.size}টি বই", 
                fontSize = 11.sp, 
                color = Color.Gray,
                fontWeight = FontWeight.Medium
            )
        }
    }
}
