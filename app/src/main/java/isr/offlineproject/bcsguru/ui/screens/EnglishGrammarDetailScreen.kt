package isr.offlineproject.bcsguru.ui.screens

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.pager.HorizontalPager
import androidx.compose.foundation.pager.rememberPagerState
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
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
import isr.offlineproject.bcsguru.viewmodel.MainScreen
import isr.offlineproject.bcsguru.viewmodel.QuestionViewModel

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun EnglishGrammarDetailScreen(viewModel: QuestionViewModel) {
    val uiState by viewModel.uiState.collectAsState()
    val rules = uiState.activeFilteredEnglishGrammarRules ?: uiState.englishGrammarRules
    val initialRule = uiState.selectedGrammarRule ?: return

    val initialIndex = rules.indexOfFirst { it.id == initialRule.id }.coerceAtLeast(0)
    val pagerState = rememberPagerState(initialPage = initialIndex) { rules.size }

    LaunchedEffect(pagerState.currentPage) {
        viewModel.updateSelectedGrammarRule(rules[pagerState.currentPage])
    }

    Scaffold(
        topBar = {
            TopAppBar(
                title = { Text("Grammar Techniques", fontWeight = FontWeight.Bold) },
                navigationIcon = {
                    IconButton(onClick = { viewModel.navigateBackFromDetail(MainScreen.ENGLISH_GRAMMAR_LIST) }) {
                        Icon(Icons.AutoMirrored.Filled.ArrowBack, contentDescription = "Back")
                    }
                }
            )
        }
    ) { paddingValues ->
        HorizontalPager(
            state = pagerState,
            modifier = Modifier
                .fillMaxSize()
                .padding(paddingValues),
            beyondViewportPageCount = 0 // Performance: only render visible page
        ) { page ->
            GrammarRuleDetailItem(
                rule = rules[page],
                isSaved = uiState.savedEnglishGrammarIds.contains(rules[page].id),
                isRead = uiState.readEnglishGrammarIds.contains(rules[page].id),
                onToggleSave = { viewModel.toggleSavedEnglishGrammar(rules[page].id) },
                onToggleRead = { viewModel.toggleReadEnglishGrammar(rules[page].id) }
            )
        }
    }
}
