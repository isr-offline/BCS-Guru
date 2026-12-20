package isr.offlineproject.bcsguru.ui.screens

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.*
import androidx.compose.material.icons.filled.*
import androidx.compose.material3.*
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalHapticFeedback
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import isr.offlineproject.bcsguru.model.PdfLibrarySubject
import isr.offlineproject.bcsguru.model.Question
import isr.offlineproject.bcsguru.ui.theme.amoledAccent
import isr.offlineproject.bcsguru.ui.theme.amoledSurface
import isr.offlineproject.bcsguru.ui.theme.amoledText
import isr.offlineproject.bcsguru.ui.theme.t
import isr.offlineproject.bcsguru.utils.LocalHapticsEnabled
import isr.offlineproject.bcsguru.utils.performLightTick
import isr.offlineproject.bcsguru.viewmodel.LibraryType
import isr.offlineproject.bcsguru.viewmodel.MainScreen
import isr.offlineproject.bcsguru.viewmodel.QuestionViewModel

@Composable
fun QuestionBankHomeSection(viewModel: QuestionViewModel) {
    val qbFeatures = listOf(
        FeatureData(t("বিসিএস"), t("১০ম-৫১তম বিসিএস"), Icons.AutoMirrored.Filled.LibraryBooks, amoledAccent(Color(0xFFF59E0B))) {
            viewModel.openSyllabusQuestionBank("বিসিএস")
        },
        FeatureData(t("প্রাইমারি"), t("শিক্ষক নিয়োগ"), Icons.Default.School, amoledAccent(Color(0xFF3B82F6))) {
            viewModel.openSyllabusQuestionBank("প্রাইমারি")
        },
        FeatureData(t("এনটিআরসিএ"), t("শিক্ষক নিবন্ধন"), Icons.AutoMirrored.Filled.Assignment, amoledAccent(Color(0xFF10B981))) {
            viewModel.openSyllabusQuestionBank("এনটিআরসিএ")
        },
        FeatureData(t("জব সলিউশন"), t("সকল নিয়োগ পরীক্ষা"), Icons.Default.Work, amoledAccent(Color(0xFF8B5CF6))) {
            viewModel.openSyllabusQuestionBank("জব সলিউশন")
        }
    )

    Column {
        SectionHeader(t("প্রশ্ন ব্যাংক"), Icons.AutoMirrored.Filled.MenuBook)
        Spacer(Modifier.height(8.dp))
        HorizontalFeatureList(qbFeatures)
    }
}

@Composable
fun ProBookHomeSection(
    viewModel: QuestionViewModel,
    proBookLibrary: List<PdfLibrarySubject>
) {
    val proFeatures = if (proBookLibrary.isNotEmpty()) {
        proBookLibrary.map { subject ->
            val icon = when {
                subject.subject.contains("প্রো") -> Icons.Default.AutoStories
                subject.subject.contains("নোট") -> Icons.AutoMirrored.Filled.MenuBook
                subject.subject.contains("সাজেশন") -> Icons.Default.TipsAndUpdates
                subject.subject.contains("অ্যাফেয়ার্স") || subject.subject.contains("জিকে") -> Icons.Default.Public
                subject.subject.contains("শর্টকাট") || subject.subject.contains("মডেল") -> Icons.Default.Calculate
                else -> Icons.Default.Book
            }
            val color = when {
                subject.subject.contains("প্রো") -> amoledAccent(Color(0xFFEC4899))
                subject.subject.contains("নোট") -> amoledAccent(Color(0xFF3B82F6))
                subject.subject.contains("সাজেশন") -> amoledAccent(Color(0xFF8B5CF6))
                subject.subject.contains("অ্যাফেয়ার্স") || subject.subject.contains("জিকে") -> amoledAccent(Color(0xFFF59E0B))
                subject.subject.contains("শর্টকাট") || subject.subject.contains("মডেল") -> amoledAccent(Color(0xFF10B981))
                else -> Color(0xFF64748B)
            }
            FeatureData(
                title = subject.subject,
                subtitle = "${subject.books.size} ${t("টি বই")}",
                icon = icon,
                color = color
            ) {
                viewModel.selectLibrarySubject(subject, LibraryType.PRO_BOOK)
            }
        } + FeatureData("More", t("সকল প্রো বই"), Icons.Default.Add, Color(0xFF64748B)) {
            viewModel.navigateToPdfLibrary(LibraryType.PRO_BOOK)
        }
    } else {
        listOf(
            FeatureData(t("প্রো গাইডস"), t("এক্সক্লুসিভ গাইড"), Icons.Default.AutoStories, amoledAccent(Color(0xFFEC4899))) {
                viewModel.navigateToPdfLibrary(LibraryType.PRO_BOOK)
            },
            FeatureData(t("সাজেশনস"), t("স্পেশাল সাজেশন"), Icons.Default.TipsAndUpdates, amoledAccent(Color(0xFF8B5CF6))) {
                viewModel.navigateToPdfLibrary(LibraryType.PRO_BOOK)
            },
            FeatureData("More", t("অন্যান্য বই"), Icons.Default.Add, Color(0xFF64748B)) {
                viewModel.navigateToPdfLibrary(LibraryType.PRO_BOOK)
            }
        )
    }

    Column {
        SectionHeader(t("প্রো বুক লাইব্রেরি"), Icons.Default.Star)
        Spacer(Modifier.height(8.dp))
        HorizontalFeatureList(proFeatures)
    }
}

@Composable
fun PdfLibraryHomeSection(
    viewModel: QuestionViewModel,
    globalPdfLibrary: List<PdfLibrarySubject>,
    userPdfLibrary: List<PdfLibrarySubject>
) {
    val banglaSub = globalPdfLibrary.find { it.subject.contains("বাংলা") }
    val englishSub = globalPdfLibrary.find { it.subject.contains("English") }
    val pdfFeatures = listOf(
        FeatureData(t("বাংলা"), t("বইয়ের তালিকা"), Icons.Default.PictureAsPdf, amoledAccent(Color(0xFF10B981))) {
            if (banglaSub != null) viewModel.selectLibrarySubject(banglaSub) else viewModel.navigateTo(MainScreen.PDF_LIBRARY)
        },
        FeatureData("English", t("বইয়ের তালিকা"), Icons.Default.PictureAsPdf, amoledAccent(Color(0xFF6366F1))) {
            if (englishSub != null) viewModel.selectLibrarySubject(englishSub) else viewModel.navigateTo(MainScreen.PDF_LIBRARY)
        },
        FeatureData("All Subjects", t("সব বিষয়"), Icons.Default.GridView, amoledAccent(Color(0xFFF59E0B))) { viewModel.navigateTo(MainScreen.PDF_LIBRARY) }
    )

    val userFeatures = if (userPdfLibrary.isNotEmpty()) {
        val userPdfs = userPdfLibrary.first()
        listOf(
            FeatureData(t("আমার পিডিএফ"), "${userPdfs.books.size} ${t("টি ফাইল")}", Icons.Default.PictureAsPdf, amoledAccent(Color(0xFFEC4899))) {
                viewModel.selectLibrarySubject(userPdfs, LibraryType.USER_PDF)
            }
        )
    } else emptyList()

    Column {
        SectionHeader(t("পিডিএফ বুক লাইব্রেরি (বিষয়ভিত্তিক)"), Icons.Default.PictureAsPdf)
        Spacer(Modifier.height(8.dp))
        HorizontalFeatureList(pdfFeatures)
        if (userFeatures.isNotEmpty()) {
            Spacer(Modifier.height(10.dp))
            HorizontalFeatureList(userFeatures)
        }
    }
}

@Composable
fun LibrariesHubSection(
    viewModel: QuestionViewModel,
    proBookLibrary: List<PdfLibrarySubject>,
    globalPdfLibrary: List<PdfLibrarySubject>,
    userPdfLibrary: List<PdfLibrarySubject>,
    isEnglish: Boolean = false
) {
    Column(modifier = Modifier.padding(horizontal = 16.dp)) {
        QuestionBankHomeSection(viewModel)
        Spacer(Modifier.height(14.dp))
        ProBookHomeSection(viewModel, proBookLibrary)
        Spacer(Modifier.height(14.dp))
        PdfLibraryHomeSection(viewModel, globalPdfLibrary, userPdfLibrary)
    }
}

@Composable
fun EssentialToolsSection(
    viewModel: QuestionViewModel,
    selectedToolCategory: Int,
    onSelectToolCategory: (Int) -> Unit,
    isEnglish: Boolean,
    problematicCount: Int,
    searchHistoryCount: Int
) {
    val haptic = LocalHapticFeedback.current
    val hapticsEnabled = LocalHapticsEnabled.current

    val toolCategories = listOf(
        Pair(t("সব টুলস"), Icons.Default.GridView),
        Pair(t("পরীক্ষা ও প্রস্তুতি"), Icons.Default.CameraAlt),
        Pair(t("তথ্য ও ক্যারিয়ার"), Icons.Default.Public),
        Pair(t("রেকর্ড ও ট্র্যাকিং"), Icons.Default.Analytics)
    )

    val examTools = listOf(
        FeatureData("Exams", t("পরীক্ষা"), Icons.Default.EmojiEvents, amoledAccent(Color(0xFFF59E0B))) { viewModel.navigateTo(MainScreen.EXAM_SELECTION) },
        FeatureData("Notes", t("নোটস"), Icons.Default.AutoStories, amoledAccent(Color(0xFF6366F1))) { viewModel.navigateTo(MainScreen.NOTES) },
        FeatureData("OMR Scan", t("OMR স্ক্যানার"), Icons.Default.CameraAlt, amoledAccent(Color(0xFF6366F1))) { viewModel.navigateTo(MainScreen.OMR_SCANNER) },
        FeatureData("OMR PDF", t("OMR শিট PDF"), Icons.Default.GridView, amoledAccent(Color(0xFF16A34A))) { viewModel.navigateTo(MainScreen.OMR_GENERATOR) },
        FeatureData("PDF Gen", t("পিডিএফ"), Icons.Default.PictureAsPdf, amoledAccent(Color(0xFFE11D48))) { viewModel.navigateTo(MainScreen.PDF_GENERATOR) },
        FeatureData("Practice", t("অনুশীলন"), Icons.Default.AppRegistration, amoledAccent(Color(0xFF06B6D4))) { viewModel.navigateTo(MainScreen.PRACTICE_SETUP) },
        FeatureData("Search", t("খুঁজুন"), Icons.Default.Search, amoledAccent(Color(0xFF06B6D4))) { viewModel.navigateTo(MainScreen.SEARCH) },
        FeatureData("Dictionary", t("অভিধান"), Icons.AutoMirrored.Filled.MenuBook, amoledAccent(Color(0xFF7C3AED))) { viewModel.navigateTo(MainScreen.DICTIONARY) }
    )

    val infoTools = listOf(
        FeatureData("Affairs", t("ঘটনা"), Icons.Default.Public, amoledAccent(Color(0xFFF43F5E))) { viewModel.navigateTo(MainScreen.CURRENT_AFFAIRS) },
        FeatureData("Maps", t("মানচিত্র"), Icons.Default.Map, amoledAccent(Color(0xFF10B981))) { viewModel.navigateTo(MainScreen.INTERACTIVE_MAP) },
        FeatureData("Circulars", t("চাকরি"), Icons.Default.CardTravel, amoledAccent(Color(0xFF8B5CF6))) { viewModel.navigateTo(MainScreen.JOB_CIRCULARS) }
    )

    val recordTools = listOf(
        FeatureData("Rankings", t("লিডারবোর্ড"), Icons.Default.EmojiEvents, amoledAccent(Color(0xFFFFD700))) { viewModel.navigateTo(MainScreen.LEADERBOARD) },
        FeatureData("Statistics", t("পরিসংখ্যান"), Icons.Default.Analytics, amoledAccent(Color(0xFF8B5CF6))) { viewModel.navigateTo(MainScreen.STATISTICS_ZONE) },
        FeatureData("Tracker", t("পরিসংখ্যান"), Icons.Default.BarChart, amoledAccent(Color(0xFF8B5CF6))) { viewModel.navigateTo(MainScreen.PREPARATION_TRACKER) },
        FeatureData("Plan", t("প্ল্যান"), Icons.AutoMirrored.Filled.EventNote, amoledAccent(Color(0xFF14B8A6))) { viewModel.navigateTo(MainScreen.ADVANCED_STUDY_PLAN) },
        FeatureData("History", t("ইতিহাস"), Icons.Default.Restore, Color(0xFF64748B)) { viewModel.navigateTo(MainScreen.HISTORY) },
        FeatureData("Saved", t("সংরক্ষিত"), Icons.Default.Bookmark, amoledAccent(Color(0xFFF59E0B))) { viewModel.navigateTo(MainScreen.SAVED_ITEMS) },
        FeatureData("Problematic", if (isEnglish) "Problematic $problematicCount" else "সমস্যা $problematicCount", Icons.Default.Report, amoledAccent(Color(0xFFEF4444))) { viewModel.navigateTo(MainScreen.PROBLEMATIC) },
        FeatureData("Search Hist", if (isEnglish) "Search $searchHistoryCount" else "সার্চ $searchHistoryCount", Icons.Default.History, amoledAccent(Color(0xFF8B5CF6))) { viewModel.navigateTo(MainScreen.SEARCH_HISTORY) },
        FeatureData("Database", t("ডেটাবেজ"), Icons.Default.Storage, amoledAccent(Color(0xFF6366F1))) { viewModel.navigateTo(MainScreen.DATABASE_MGMT) }
    )

    val displayedTools = when (selectedToolCategory) {
        1 -> examTools
        2 -> infoTools
        3 -> recordTools
        else -> examTools + infoTools + recordTools
    }

    var isExpanded by rememberSaveable { mutableStateOf(false) }

    Column(modifier = Modifier.padding(horizontal = 16.dp)) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .clickable {
                    haptic.performLightTick(hapticsEnabled)
                    isExpanded = !isExpanded
                },
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.SpaceBetween
        ) {
            Box(modifier = Modifier.weight(1f)) {
                SectionHeader(t("প্রয়োজনীয় টুলস ও ফিচার"), Icons.Default.Explore)
            }
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                if (!isExpanded) {
                    Surface(
                        color = MaterialTheme.colorScheme.secondaryContainer,
                        shape = RoundedCornerShape(8.dp)
                    ) {
                        Text(
                            text = "${displayedTools.size}টি",
                            style = MaterialTheme.typography.labelSmall,
                            fontWeight = FontWeight.Bold,
                            color = MaterialTheme.colorScheme.onSecondaryContainer,
                            modifier = Modifier.padding(horizontal = 8.dp, vertical = 4.dp)
                        )
                    }
                }
                FilledTonalIconButton(
                    onClick = {
                        haptic.performLightTick(hapticsEnabled)
                        isExpanded = !isExpanded
                    },
                    modifier = Modifier.size(34.dp),
                    shape = CircleShape
                ) {
                    Icon(
                        imageVector = if (isExpanded) Icons.Default.ExpandLess else Icons.Default.ExpandMore,
                        contentDescription = if (isExpanded) "Minimize" else "Expand",
                        modifier = Modifier.size(20.dp)
                    )
                }
            }
        }

        AnimatedVisibility(visible = isExpanded) {
            Column {
                Spacer(Modifier.height(6.dp))
                LazyRow(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(vertical = 4.dp),
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    itemsIndexed(toolCategories) { index, category ->
                        val isSelected = selectedToolCategory == index
                        FilterChip(
                            selected = isSelected,
                            onClick = {
                                haptic.performLightTick(hapticsEnabled)
                                onSelectToolCategory(index)
                            },
                            label = { Text(category.first, fontWeight = if (isSelected) FontWeight.Bold else FontWeight.Normal) },
                            leadingIcon = {
                                Icon(category.second, contentDescription = null, modifier = Modifier.size(16.dp))
                            },
                            colors = FilterChipDefaults.filterChipColors(
                                selectedContainerColor = MaterialTheme.colorScheme.primaryContainer,
                                selectedLabelColor = MaterialTheme.colorScheme.onPrimaryContainer,
                                selectedLeadingIconColor = MaterialTheme.colorScheme.primary
                            ),
                            shape = RoundedCornerShape(20.dp)
                        )
                    }
                }
                Spacer(Modifier.height(8.dp))
                val chunkedTools = remember(displayedTools) { displayedTools.chunked(4) }
                Column(
                    modifier = Modifier.fillMaxWidth(),
                    verticalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    chunkedTools.forEach { rowItems ->
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            rowItems.forEach { tool ->
                                CompactToolGridItem(
                                    tool = tool,
                                    modifier = Modifier.weight(1f)
                                )
                            }
                            repeat(4 - rowItems.size) {
                                Spacer(Modifier.weight(1f))
                            }
                        }
                    }
                }
            }
        }
        Spacer(Modifier.height(if (isExpanded) 16.dp else 4.dp))
    }
}

@Composable
fun CompactToolGridItem(
    tool: FeatureData,
    modifier: Modifier = Modifier
) {
    val haptic = LocalHapticFeedback.current
    val hapticsEnabled = LocalHapticsEnabled.current

    Card(
        onClick = {
            haptic.performLightTick(hapticsEnabled)
            tool.onClick()
        },
        modifier = modifier.height(84.dp),
        shape = RoundedCornerShape(16.dp),
        colors = CardDefaults.cardColors(
            containerColor = MaterialTheme.colorScheme.surfaceContainer
        ),
        border = androidx.compose.foundation.BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.35f)),
        elevation = CardDefaults.cardElevation(1.dp)
    ) {
        Column(
            modifier = Modifier
                .fillMaxSize()
                .padding(8.dp),
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.Center
        ) {
            Surface(
                modifier = Modifier.size(34.dp),
                shape = RoundedCornerShape(10.dp),
                color = tool.color.copy(alpha = 0.12f)
            ) {
                Box(contentAlignment = Alignment.Center) {
                    Icon(
                        tool.icon,
                        contentDescription = null,
                        tint = tool.color,
                        modifier = Modifier.size(19.dp)
                    )
                }
            }
            Spacer(Modifier.height(6.dp))
            Text(
                text = tool.title,
                style = MaterialTheme.typography.labelSmall,
                fontWeight = FontWeight.Bold,
                color = MaterialTheme.colorScheme.onSurface,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
                textAlign = androidx.compose.ui.text.style.TextAlign.Center
            )
        }
    }
}

@Composable
fun SearchHistorySection(
    questions: List<Question>,
    problematicIds: Set<String>,
    archivedSearchCount: Int = 0,
    archivedProblematicCount: Int = 0,
    onQuestionClick: (Question) -> Unit,
    onToggleProblematic: (Question) -> Unit,
    onSearchAgain: () -> Unit,
    onRestoreArchivedSearch: () -> Unit = {},
    onClearArchivedSearch: () -> Unit = {},
    onRestoreArchivedProblematic: () -> Unit = {},
    onClearArchivedProblematic: () -> Unit = {}
) {
    val haptic = LocalHapticFeedback.current
    val hapticsEnabled = LocalHapticsEnabled.current
    if (questions.isEmpty() && archivedSearchCount == 0 && archivedProblematicCount == 0) return

    Column(modifier = Modifier.padding(top = 20.dp)) {
        Row(
            modifier = Modifier.fillMaxWidth().padding(bottom = 12.dp),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                Icon(Icons.Default.History, null, tint = amoledAccent(Color(0xFF8B5CF6)), modifier = Modifier.size(24.dp))
                Spacer(Modifier.width(12.dp))
                Text(t("সার্চ ইতিহাস"), fontWeight = FontWeight.ExtraBold, fontSize = 20.sp, color = amoledText(Color(0xFF1E293B)))
            }
            TextButton(onClick = {
                haptic.performLightTick(hapticsEnabled)
                onSearchAgain()
            }) {
                Text(t("আবার খুঁজুন"), color = amoledAccent(Color(0xFF6366F1)), fontWeight = FontWeight.Bold)
            }
        }

        if (archivedSearchCount > 0 || archivedProblematicCount > 0) {
            Card(
                modifier = Modifier.fillMaxWidth().padding(bottom = 12.dp),
                shape = RoundedCornerShape(12.dp),
                colors = CardDefaults.cardColors(containerColor = amoledSurface(Color(0xFFFFF8E1))),
                elevation = CardDefaults.cardElevation(0.dp)
            ) {
                Column(Modifier.padding(12.dp)) {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Icon(Icons.Default.Archive, null, tint = amoledAccent(Color(0xFFF59E0B)), modifier = Modifier.size(18.dp))
                        Spacer(Modifier.width(8.dp))
                        Text(
                            t("আর্কাইভকৃত (৭ দিনের পুরনো)"),
                            fontSize = 12.sp,
                            fontWeight = FontWeight.Bold,
                            color = amoledAccent(Color(0xFF92400E))
                        )
                    }
                    Spacer(Modifier.height(8.dp))
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        if (archivedSearchCount > 0) {
                            Surface(
                                onClick = onRestoreArchivedSearch,
                                color = amoledSurface(Color(0xFFFEF3C7)),
                                shape = RoundedCornerShape(8.dp),
                                modifier = Modifier.weight(1f)
                            ) {
                                Row(Modifier.padding(horizontal = 8.dp, vertical = 6.dp), verticalAlignment = Alignment.CenterVertically) {
                                    Icon(Icons.Default.Restore, null, tint = amoledAccent(Color(0xFFD97706)), modifier = Modifier.size(14.dp))
                                    Spacer(Modifier.width(4.dp))
                                    Text("সার্চ: $archivedSearchCount", fontSize = 11.sp, color = amoledAccent(Color(0xFF92400E)), fontWeight = FontWeight.Bold)
                                }
                            }
                            Surface(
                                onClick = onClearArchivedSearch,
                                color = amoledSurface(Color(0xFFFEE2E2)),
                                shape = RoundedCornerShape(8.dp),
                                modifier = Modifier.weight(1f)
                            ) {
                                Row(Modifier.padding(horizontal = 8.dp, vertical = 6.dp), verticalAlignment = Alignment.CenterVertically) {
                                    Icon(Icons.Default.Delete, null, tint = amoledAccent(Color(0xFFDC2626)), modifier = Modifier.size(14.dp))
                                    Spacer(Modifier.width(4.dp))
                                    Text(t("মুছুন"), fontSize = 11.sp, color = amoledAccent(Color(0xFF991B1B)), fontWeight = FontWeight.Bold)
                                }
                            }
                        }
                        if (archivedProblematicCount > 0) {
                            Surface(
                                onClick = onRestoreArchivedProblematic,
                                color = amoledSurface(Color(0xFFFEF3C7)),
                                shape = RoundedCornerShape(8.dp),
                                modifier = Modifier.weight(1f)
                            ) {
                                Row(Modifier.padding(horizontal = 8.dp, vertical = 6.dp), verticalAlignment = Alignment.CenterVertically) {
                                    Icon(Icons.Default.Restore, null, tint = amoledAccent(Color(0xFFD97706)), modifier = Modifier.size(14.dp))
                                    Spacer(Modifier.width(4.dp))
                                    Text("সমস্যা: $archivedProblematicCount", fontSize = 11.sp, color = amoledAccent(Color(0xFF92400E)), fontWeight = FontWeight.Bold)
                                }
                            }
                            Surface(
                                onClick = onClearArchivedProblematic,
                                color = amoledSurface(Color(0xFFFEE2E2)),
                                shape = RoundedCornerShape(8.dp),
                                modifier = Modifier.weight(1f)
                            ) {
                                Row(Modifier.padding(horizontal = 8.dp, vertical = 6.dp), verticalAlignment = Alignment.CenterVertically) {
                                    Icon(Icons.Default.Delete, null, tint = amoledAccent(Color(0xFFDC2626)), modifier = Modifier.size(14.dp))
                                    Spacer(Modifier.width(4.dp))
                                    Text(t("মুছুন"), fontSize = 11.sp, color = amoledAccent(Color(0xFF991B1B)), fontWeight = FontWeight.Bold)
                                }
                            }
                        }
                    }
                }
            }
        }

        questions.take(8).forEach { question ->
            val isProblematic = problematicIds.contains(question.id)
            val subjectColor = when {
                question.subject.contains("বাংলা") -> amoledAccent(Color(0xFF10B981))
                question.subject.contains("English") -> amoledAccent(Color(0xFF6366F1))
                question.subject.contains("গণিত") -> amoledAccent(Color(0xFF8B5CF6))
                question.subject.contains("বিজ্ঞান") -> amoledAccent(Color(0xFF06B6D4))
                question.subject.contains("আন্তর্জাতিক") -> amoledAccent(Color(0xFFF43F5E))
                question.subject.contains("ভূগোল") -> amoledAccent(Color(0xFF14B8A6))
                question.subject.contains("কম্পিউটার") -> amoledAccent(Color(0xFF3B82F6))
                else -> Color(0xFF64748B)
            }

            Card(
                onClick = { onQuestionClick(question) },
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(bottom = 10.dp),
                shape = RoundedCornerShape(16.dp),
                colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceContainerLow),
                elevation = CardDefaults.cardElevation(1.dp)
            ) {
                Row(
                    modifier = Modifier.padding(12.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Box(
                        Modifier
                            .size(44.dp)
                            .background(subjectColor.copy(0.1f), RoundedCornerShape(12.dp)),
                        contentAlignment = Alignment.Center
                    ) {
                        Icon(
                            Icons.AutoMirrored.Filled.HelpOutline,
                            null,
                            tint = subjectColor,
                            modifier = Modifier.size(22.dp)
                        )
                    }

                    Spacer(Modifier.width(12.dp))

                    Column(Modifier.weight(1f)) {
                        Text(
                            question.question,
                            fontWeight = FontWeight.Bold,
                            fontSize = 13.sp,
                            color = amoledText(Color(0xFF1E293B)),
                            maxLines = 2,
                            overflow = TextOverflow.Ellipsis
                        )
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            modifier = Modifier.padding(top = 4.dp)
                        ) {
                            Surface(
                                color = subjectColor.copy(alpha = 0.1f),
                                shape = RoundedCornerShape(4.dp)
                            ) {
                                Text(
                                    question.subject,
                                    fontSize = 10.sp,
                                    color = subjectColor,
                                    fontWeight = FontWeight.Bold,
                                    modifier = Modifier.padding(horizontal = 6.dp, vertical = 2.dp)
                                )
                            }
                            if (question.topic != null) {
                                Spacer(Modifier.width(4.dp))
                                Text(
                                    question.topic,
                                    fontSize = 10.sp,
                                    color = Color.Gray,
                                    maxLines = 1
                                )
                            }
                            BanglaTag(question.question)
                        }
                    }

                    IconButton(
                        onClick = { onToggleProblematic(question) },
                        modifier = Modifier.size(36.dp)
                    ) {
                        Icon(
                            imageVector = Icons.Default.Report,
                            contentDescription = if (isProblematic) t("সমস্যাযুক্ত") else "সমস্যাযুক্ত হিসাবে চিহ্নিত করুন",
                            tint = if (isProblematic) amoledAccent(Color(0xFFEF4444)) else Color(0xFF9CA3AF),
                            modifier = Modifier.size(22.dp)
                        )
                    }
                }
            }
        }
    }
}

@Composable
fun ContinueReadingHomeCard(
    session: isr.offlineproject.bcsguru.viewmodel.ContinueReadingSession,
    onResume: () -> Unit,
    onDismiss: () -> Unit
) {
    val accent = amoledAccent(
        when (session.kind) {
            "BANK" -> Color(0xFFF59E0B)
            "BATCH" -> Color(0xFF7C3AED)
            else -> Color(0xFF6366F1)
        }
    )
    val badgeText = when (session.kind) {
        "BANK" -> t("প্রশ্ন ব্যাংক")
        "BATCH" -> t("ব্যাচ রিডিং")
        else -> t("টপিক")
    }
    val currentNum = (session.scrollIndex + 1).coerceAtLeast(1)
    val progressLabel = if (session.totalCount > 0) {
        "${t("প্রশ্ন")} ${currentNum.coerceAtMost(session.totalCount)} / ${session.totalCount}"
    } else {
        null
    }

    Card(
        onClick = onResume,
        modifier = Modifier.fillMaxWidth(),
        shape = RoundedCornerShape(18.dp),
        colors = CardDefaults.cardColors(
            containerColor = MaterialTheme.colorScheme.surfaceContainerHigh
        ),
        border = androidx.compose.foundation.BorderStroke(1.dp, accent.copy(alpha = 0.25f))
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 14.dp, vertical = 12.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            Box(
                modifier = Modifier
                    .size(44.dp)
                    .background(accent.copy(alpha = 0.14f), RoundedCornerShape(12.dp)),
                contentAlignment = Alignment.Center
            ) {
                Icon(
                    imageVector = if (session.kind == "BANK") Icons.AutoMirrored.Filled.LibraryBooks else Icons.AutoMirrored.Filled.MenuBook,
                    contentDescription = null,
                    tint = accent,
                    modifier = Modifier.size(22.dp)
                )
            }
            Spacer(Modifier.width(12.dp))
            Column(modifier = Modifier.weight(1f)) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    Text(
                        text = t("পড়া চালিয়ে যান"),
                        style = MaterialTheme.typography.labelMedium,
                        fontWeight = FontWeight.Bold,
                        color = accent
                    )
                    Surface(
                        shape = RoundedCornerShape(6.dp),
                        color = accent.copy(alpha = 0.12f)
                    ) {
                        Text(
                            text = badgeText,
                            style = MaterialTheme.typography.labelSmall,
                            color = accent,
                            modifier = Modifier.padding(horizontal = 6.dp, vertical = 2.dp)
                        )
                    }
                    if (progressLabel != null) {
                        Text(
                            text = "• $progressLabel",
                            style = MaterialTheme.typography.labelSmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                }
                Spacer(Modifier.height(3.dp))
                Text(
                    text = session.title,
                    style = MaterialTheme.typography.titleSmall,
                    fontWeight = FontWeight.Bold,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
                if (session.subtitle.isNotBlank()) {
                    Text(
                        text = session.subtitle,
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                }
            }
            Spacer(Modifier.width(8.dp))
            IconButton(
                onClick = onDismiss,
                modifier = Modifier.size(28.dp)
            ) {
                Icon(
                    imageVector = Icons.Default.Close,
                    contentDescription = t("বন্ধ করুন"),
                    tint = MaterialTheme.colorScheme.onSurfaceVariant,
                    modifier = Modifier.size(16.dp)
                )
            }
        }
    }
}
