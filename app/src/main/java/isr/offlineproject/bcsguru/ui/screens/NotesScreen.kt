package isr.offlineproject.bcsguru.ui.screens

import androidx.activity.compose.BackHandler
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.automirrored.filled.MenuBook
import androidx.compose.material.icons.filled.*
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalHapticFeedback
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import isr.offlineproject.bcsguru.ui.theme.t
import isr.offlineproject.bcsguru.utils.LocalHapticsEnabled
import isr.offlineproject.bcsguru.utils.performLightTick
import isr.offlineproject.bcsguru.viewmodel.MainScreen
import isr.offlineproject.bcsguru.viewmodel.QuestionViewModel

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun NotesScreen(viewModel: QuestionViewModel) {
    val uiState by viewModel.uiState.collectAsState()
    val hapticsEnabled = LocalHapticsEnabled.current
    val haptic = LocalHapticFeedback.current
    var selectedTopicCategory by rememberSaveable { mutableIntStateOf(0) }

    BackHandler(enabled = true) {
        viewModel.navigateTo(MainScreen.HOME)
    }

    val topicCategories = listOf(
        Pair(t("সব"), Icons.Default.GridView),
        Pair(t("ভাষা ও সাহিত্য"), Icons.AutoMirrored.Filled.MenuBook),
        Pair(t("সাধারণ জ্ঞান ও বিশ্ব"), Icons.Default.Public),
        Pair(t("বিজ্ঞান ও গণিত"), Icons.Default.Calculate)
    )

    Scaffold(
        topBar = {
            TopAppBar(
                title = {
                    Text(
                        text = t("বিষয়ভিত্তিক জ্ঞানভাণ্ডার"),
                        fontWeight = FontWeight.Bold
                    )
                },
                navigationIcon = {
                    IconButton(onClick = { viewModel.navigateTo(MainScreen.HOME) }) {
                        Icon(Icons.AutoMirrored.Filled.ArrowBack, contentDescription = "Back")
                    }
                },
                colors = TopAppBarDefaults.topAppBarColors(
                    containerColor = MaterialTheme.colorScheme.surface
                )
            )
        }
    ) { padding ->
        LazyColumn(
            modifier = Modifier
                .fillMaxSize()
                .padding(padding)
                .background(MaterialTheme.colorScheme.background),
            contentPadding = PaddingValues(vertical = 12.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            item(key = "notes_header") {
                Column(modifier = Modifier.padding(horizontal = 16.dp)) {
                    LazyRow(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        itemsIndexed(topicCategories) { index, category ->
                            val isSelected = selectedTopicCategory == index
                            FilterChip(
                                selected = isSelected,
                                onClick = {
                                    haptic.performLightTick(hapticsEnabled)
                                    selectedTopicCategory = index
                                },
                                label = {
                                    Text(
                                        category.first,
                                        fontWeight = if (isSelected) FontWeight.Bold else FontWeight.Normal
                                    )
                                },
                                leadingIcon = {
                                    Icon(category.second, contentDescription = null, modifier = Modifier.size(16.dp))
                                },
                                colors = FilterChipDefaults.filterChipColors(
                                    selectedContainerColor = MaterialTheme.colorScheme.primaryContainer,
                                    selectedLabelColor = MaterialTheme.colorScheme.onPrimaryContainer,
                                    selectedLeadingIconColor = MaterialTheme.colorScheme.primary
                                ),
                                shape = RoundedCornerShape(14.dp)
                            )
                        }
                    }

                    Spacer(Modifier.height(10.dp))
                    // Dopamin Feed Entry Banner
                    Surface(
                        modifier = Modifier
                            .fillMaxWidth()
                            .clip(RoundedCornerShape(18.dp))
                            .clickable {
                                haptic.performLightTick(hapticsEnabled)
                                viewModel.navigateTo(MainScreen.DOPAMIN)
                            },
                        color = MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.35f),
                        border = BorderStroke(1.dp, MaterialTheme.colorScheme.primary.copy(alpha = 0.25f)),
                        shape = RoundedCornerShape(18.dp)
                    ) {
                        Row(
                            modifier = Modifier.padding(horizontal = 16.dp, vertical = 12.dp),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Surface(
                                shape = CircleShape,
                                color = MaterialTheme.colorScheme.primary,
                                modifier = Modifier.size(38.dp)
                            ) {
                                Box(contentAlignment = Alignment.Center) {
                                    Icon(
                                        Icons.Default.Bolt,
                                        contentDescription = null,
                                        tint = Color.White,
                                        modifier = Modifier.size(20.dp)
                                    )
                                }
                            }
                            Spacer(Modifier.width(12.dp))
                            Column(modifier = Modifier.weight(1f)) {
                                Row(verticalAlignment = Alignment.CenterVertically) {
                                    Text(
                                        "ডোপামিন ফিড",
                                        fontWeight = FontWeight.Bold,
                                        fontSize = 14.sp,
                                        color = MaterialTheme.colorScheme.onSurface
                                    )
                                    Spacer(Modifier.width(6.dp))
                                    Surface(
                                        color = MaterialTheme.colorScheme.primary,
                                        shape = RoundedCornerShape(6.dp)
                                    ) {
                                        Text(
                                            "সোশ্যাল ফিড",
                                            fontSize = 9.sp,
                                            fontWeight = FontWeight.Bold,
                                            color = Color.White,
                                            modifier = Modifier.padding(horizontal = 6.dp, vertical = 2.dp)
                                        )
                                    }
                                }
                                Text(
                                    "সোশ্যাল মিডিয়ার মতো অন্তহীন স্ক্রোলিংয়ে বিসিএস প্রস্তুতি",
                                    fontSize = 11.sp,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant
                                )
                            }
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

            // Language & Literature Group
            if (selectedTopicCategory == 0 || selectedTopicCategory == 1) {
                item(key = "notes_bangla_grammar") {
                    Column(modifier = Modifier.padding(horizontal = 16.dp)) {
                        BanglaGrammarSection(
                            rules = uiState.homeBanglaGrammarRules,
                            readIds = uiState.readBanglaGrammarIds,
                            savedIds = uiState.savedBanglaGrammarIds,
                            onRuleClick = { viewModel.selectGrammarRule(it, false, uiState.homeBanglaGrammarRules) },
                            onSeeAllClick = { viewModel.navigateTo(MainScreen.BANGLA_GRAMMAR_LIST) }
                        )
                    }
                }

                item(key = "notes_div_english") { HomeShelfDivider() }

                item(key = "notes_english_grammar") {
                    Column(modifier = Modifier.padding(horizontal = 16.dp)) {
                        EnglishGrammarSection(
                            rules = uiState.homeEnglishGrammarRules,
                            readIds = uiState.readEnglishGrammarIds,
                            savedIds = uiState.savedEnglishGrammarIds,
                            onRuleClick = { viewModel.selectGrammarRule(it, true, uiState.homeEnglishGrammarRules) },
                            onSeeAllClick = { viewModel.navigateTo(MainScreen.ENGLISH_GRAMMAR_LIST) }
                        )
                    }
                }

                item(key = "notes_div_authors") { HomeShelfDivider() }

                item(key = "notes_authors") {
                    Column(modifier = Modifier.padding(horizontal = 16.dp)) {
                        AuthorSection(
                            authors = uiState.homeAuthors,
                            onAuthorClick = { viewModel.selectAuthor(it, uiState.homeAuthors) },
                            onSeeAllClick = { viewModel.navigateToAuthorList() }
                        )
                    }
                }

                item(key = "notes_div_literary") { HomeShelfDivider() }

                item(key = "notes_literary_works") {
                    Column(modifier = Modifier.padding(horizontal = 16.dp)) {
                        LiteraryWorksSection(
                            works = uiState.homeLiteraryWorks,
                            onWorkClick = { viewModel.selectLiteraryWork(it, uiState.homeLiteraryWorks) },
                            onSeeAllClick = { viewModel.navigateToLiteraryWorksList() }
                        )
                    }
                }

                item(key = "notes_div_words") { HomeShelfDivider() }

                item(key = "notes_words") {
                    Column(modifier = Modifier.padding(horizontal = 16.dp)) {
                        WordSection(
                            words = uiState.homeWords,
                            onWordClick = { viewModel.selectWord(it, uiState.homeWords) },
                            onSeeAllClick = { viewModel.navigateToWordList() }
                        )
                    }
                }
            }

            // General Knowledge & World Group
            if (selectedTopicCategory == 0 || selectedTopicCategory == 2) {
                if (selectedTopicCategory == 0) {
                    item(key = "notes_div_history_group") { HomeShelfDivider() }
                }

                item(key = "notes_history_timeline") {
                    Column(modifier = Modifier.padding(horizontal = 16.dp)) {
                        HistoryTimelineSection(
                            events = uiState.historyEvents.ifEmpty { uiState.homeHistoryEvents },
                            onEventClick = { event, list -> viewModel.selectHistoryEvent(event, list) },
                            onSeeAllClick = { tabIndex -> viewModel.navigateToHistoryDiscovery(tabIndex) }
                        )
                    }
                }

                item(key = "notes_div_war") { HomeShelfDivider() }

                item(key = "notes_war_crisis") {
                    Column(modifier = Modifier.padding(horizontal = 16.dp)) {
                        WarCrisisTreatySection(
                            data = uiState.homeWarCrisisTreaties,
                            onItemClick = { viewModel.selectWarCrisisTreaty(it, uiState.homeWarCrisisTreaties) },
                            onSeeAllClick = { viewModel.navigateToWarCrisisTreatyList() }
                        )
                    }
                }

                item(key = "notes_div_org") { HomeShelfDivider() }

                item(key = "notes_organization") {
                    Column(modifier = Modifier.padding(horizontal = 16.dp)) {
                        OrganizationSection(
                            organizations = uiState.homeOrganizations,
                            onOrganizationClick = { viewModel.selectOrganization(it, uiState.homeOrganizations) },
                            onSeeAllClick = { viewModel.navigateToOrganizationList() }
                        )
                    }
                }

                item(key = "notes_div_equipment") { HomeShelfDivider() }

                item(key = "notes_equipment") {
                    Column(modifier = Modifier.padding(horizontal = 16.dp)) {
                        EquipmentSection(
                            equipmentList = uiState.homeEquipmentList,
                            onEquipmentClick = { viewModel.selectEquipment(it, uiState.homeEquipmentList) },
                            onSeeAllClick = { viewModel.navigateToEquipmentList() }
                        )
                    }
                }

                item(key = "notes_div_confused") { HomeShelfDivider() }

                item(key = "notes_confused_terms") {
                    Column(modifier = Modifier.padding(horizontal = 16.dp)) {
                        ConfusedTermSection(
                            terms = uiState.homeConfusedTerms,
                            onTermClick = { viewModel.selectConfusedTerm(it, uiState.homeConfusedTerms) },
                            onSeeAllClick = { viewModel.navigateToConfusedTerms() }
                        )
                    }
                }

                item(key = "notes_div_acronyms") { HomeShelfDivider() }

                item(key = "notes_acronyms") {
                    Column(modifier = Modifier.padding(horizontal = 16.dp)) {
                        AcronymsSection(
                            acronyms = uiState.homeAcronyms,
                            onAcronymClick = { viewModel.selectAcronym(it, uiState.homeAcronyms) },
                            onSeeAllClick = { viewModel.navigateToAcronyms() }
                        )
                    }
                }
            }

            // Science & Math Group
            if (selectedTopicCategory == 0 || selectedTopicCategory == 3) {
                if (selectedTopicCategory == 0) {
                    item(key = "notes_div_math_group") { HomeShelfDivider() }
                }

                item(key = "notes_math_shortcuts") {
                    Column(modifier = Modifier.padding(horizontal = 16.dp)) {
                        MathShortcutSection(
                            shortcuts = uiState.homeMathShortcuts,
                            onShortcutClick = { viewModel.selectMathShortcut(it, uiState.homeMathShortcuts) },
                            onSeeAllClick = { viewModel.navigateToMathShortcutList() }
                        )
                    }
                }

                item(key = "notes_div_did_you_know") { HomeShelfDivider() }

                item(key = "notes_did_you_know") {
                    Column(modifier = Modifier.padding(horizontal = 16.dp)) {
                        DidYouKnowSection(
                            facts = uiState.homeDidYouKnowFacts,
                            onFactClick = { viewModel.selectDidYouKnow(it, uiState.homeDidYouKnowFacts) },
                            onSeeAllClick = { viewModel.navigateToDidYouKnowList() }
                        )
                    }
                }
            }
        }
    }
}
