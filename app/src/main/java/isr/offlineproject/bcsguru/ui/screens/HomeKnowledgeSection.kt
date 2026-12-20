package isr.offlineproject.bcsguru.ui.screens

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.CompareArrows
import androidx.compose.material.icons.automirrored.filled.MenuBook
import androidx.compose.material.icons.filled.*
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalHapticFeedback
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import isr.offlineproject.bcsguru.data.parseSafeColor
import isr.offlineproject.bcsguru.model.*
import isr.offlineproject.bcsguru.ui.theme.amoledAccent
import isr.offlineproject.bcsguru.ui.theme.amoledText
import isr.offlineproject.bcsguru.ui.theme.t
import isr.offlineproject.bcsguru.utils.LocalHapticsEnabled
import isr.offlineproject.bcsguru.utils.performLightTick

@Composable
fun HistoryTimelineSection(
    events: List<HistoryEvent>,
    onEventClick: (HistoryEvent, List<HistoryEvent>) -> Unit,
    onSeeAllClick: (Int) -> Unit
) {
    val haptic = LocalHapticFeedback.current
    val hapticsEnabled = LocalHapticsEnabled.current
    if (events.isEmpty()) return

    var selectedCategory by rememberSaveable { mutableStateOf(HistoryCategory.NATIONAL) }
    val filteredEvents = remember(events, selectedCategory) {
        val list = events.filter { it.category == selectedCategory }
        if (list.isNotEmpty()) list.take(6) else events.take(6)
    }

    Column {
        Row(
            modifier = Modifier.fillMaxWidth().padding(bottom = 8.dp),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            SectionHeader(t("ইতিহাসের পাতা থেকে"), Icons.Default.AutoStories)
            TextButton(onClick = {
                haptic.performLightTick(hapticsEnabled)
                val tabIndex = if (selectedCategory == HistoryCategory.NATIONAL) 0 else 1
                onSeeAllClick(tabIndex)
            }) {
                Text(t("সবগুলো দেখুন"), fontWeight = FontWeight.Bold)
                Icon(Icons.Default.ChevronRight, null, modifier = Modifier.size(16.dp))
            }
        }

        Row(
            modifier = Modifier.fillMaxWidth().padding(bottom = 10.dp),
            horizontalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            FilterChip(
                selected = selectedCategory == HistoryCategory.NATIONAL,
                onClick = {
                    haptic.performLightTick(hapticsEnabled)
                    selectedCategory = HistoryCategory.NATIONAL
                },
                label = { Text("বাংলাদেশ", fontWeight = if (selectedCategory == HistoryCategory.NATIONAL) FontWeight.Bold else FontWeight.Normal) },
                leadingIcon = { Icon(Icons.Default.Flag, contentDescription = null, modifier = Modifier.size(14.dp)) },
                colors = FilterChipDefaults.filterChipColors(
                    selectedContainerColor = MaterialTheme.colorScheme.primaryContainer,
                    selectedLabelColor = MaterialTheme.colorScheme.onPrimaryContainer,
                    selectedLeadingIconColor = MaterialTheme.colorScheme.primary
                ),
                shape = RoundedCornerShape(12.dp)
            )
            FilterChip(
                selected = selectedCategory == HistoryCategory.INTERNATIONAL,
                onClick = {
                    haptic.performLightTick(hapticsEnabled)
                    selectedCategory = HistoryCategory.INTERNATIONAL
                },
                label = { Text("আন্তর্জাতিক", fontWeight = if (selectedCategory == HistoryCategory.INTERNATIONAL) FontWeight.Bold else FontWeight.Normal) },
                leadingIcon = { Icon(Icons.Default.Public, contentDescription = null, modifier = Modifier.size(14.dp)) },
                colors = FilterChipDefaults.filterChipColors(
                    selectedContainerColor = MaterialTheme.colorScheme.primaryContainer,
                    selectedLabelColor = MaterialTheme.colorScheme.onPrimaryContainer,
                    selectedLeadingIconColor = MaterialTheme.colorScheme.primary
                ),
                shape = RoundedCornerShape(12.dp)
            )
        }

        LazyRow(
            modifier = Modifier.fillMaxWidth(),
            contentPadding = PaddingValues(horizontal = 4.dp),
            horizontalArrangement = Arrangement.spacedBy(14.dp)
        ) {
            items(filteredEvents, key = { it.id }) { event ->
                HistoryEventCard(event) { onEventClick(event, filteredEvents) }
            }
        }
    }
}

@Composable
fun HistoryEventCard(event: HistoryEvent, onClick: () -> Unit) {
    val haptic = LocalHapticFeedback.current
    val hapticsEnabled = LocalHapticsEnabled.current
    val eventColor = remember(event.color) { Color(event.color) }

    Card(
        modifier = Modifier
            .width(220.dp)
            .height(130.dp)
            .clickable {
                haptic.performLightTick(hapticsEnabled)
                onClick()
            },
        shape = RoundedCornerShape(16.dp),
        colors = CardDefaults.cardColors(
            containerColor = MaterialTheme.colorScheme.surfaceContainer
        ),
        border = BorderStroke(1.dp, eventColor.copy(alpha = 0.25f)),
        elevation = CardDefaults.cardElevation(defaultElevation = 1.dp)
    ) {
        Column(
            modifier = Modifier
                .fillMaxSize()
                .padding(12.dp),
            verticalArrangement = Arrangement.SpaceBetween
        ) {
            // Top Row: Period Pill + Icon
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Surface(
                    color = eventColor.copy(alpha = 0.12f),
                    shape = RoundedCornerShape(6.dp)
                ) {
                    Text(
                        text = event.period,
                        fontSize = 10.sp,
                        fontWeight = FontWeight.Bold,
                        color = eventColor,
                        modifier = Modifier.padding(horizontal = 8.dp, vertical = 2.dp)
                    )
                }

                Surface(
                    shape = CircleShape,
                    color = eventColor.copy(alpha = 0.1f),
                    modifier = Modifier.size(28.dp)
                ) {
                    Box(contentAlignment = Alignment.Center) {
                        Icon(event.icon, null, tint = eventColor, modifier = Modifier.size(14.dp))
                    }
                }
            }

            // Title
            Text(
                text = event.title,
                fontWeight = FontWeight.Bold,
                fontSize = 14.sp,
                color = MaterialTheme.colorScheme.onSurface,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis
            )

            // Description
            Text(
                text = event.description,
                fontSize = 11.sp,
                lineHeight = 15.sp,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
                maxLines = 2,
                overflow = TextOverflow.Ellipsis
            )
        }
    }
}

@Composable
fun DidYouKnowSection(
    facts: List<DidYouKnow>,
    onFactClick: (DidYouKnow) -> Unit,
    onSeeAllClick: () -> Unit
) {
    val haptic = LocalHapticFeedback.current
    val hapticsEnabled = LocalHapticsEnabled.current
    if (facts.isEmpty()) return

    Column {
        Row(
            modifier = Modifier.fillMaxWidth().padding(bottom = 8.dp),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            SectionHeader(t("তুমি কি জানো?"), Icons.Default.Lightbulb)
            TextButton(onClick = {
                haptic.performLightTick(hapticsEnabled)
                onSeeAllClick()
            }) {
                Text(t("সবগুলো দেখুন"), fontWeight = FontWeight.Bold)
                Icon(Icons.Default.ChevronRight, null, modifier = Modifier.size(16.dp))
            }
        }

        LazyRow(
            modifier = Modifier.fillMaxWidth(),
            contentPadding = PaddingValues(horizontal = 4.dp),
            horizontalArrangement = Arrangement.spacedBy(14.dp)
        ) {
            items(facts, key = { it.id }) { fact ->
                DidYouKnowCard(fact) { onFactClick(fact) }
            }
        }
    }
}

@Composable
fun DidYouKnowCard(fact: DidYouKnow, onClick: () -> Unit) {
    val cardColor = remember(fact.color) { Color(fact.color) }
    val iconBrush = remember(cardColor) {
        Brush.linearGradient(listOf(cardColor.copy(alpha = 0.15f), cardColor.copy(alpha = 0.05f)))
    }
    ModernCard(
        color = cardColor,
        width = 290.dp,
        height = 160.dp,
        onClick = onClick
    ) {
        Row(verticalAlignment = Alignment.CenterVertically) {
            Box(
                modifier = Modifier
                    .size(36.dp)
                    .background(iconBrush, RoundedCornerShape(10.dp)),
                contentAlignment = Alignment.Center
            ) {
                Icon(fact.icon, null, tint = cardColor, modifier = Modifier.size(18.dp))
            }
            Spacer(Modifier.width(12.dp))
            Text(fact.category, fontSize = 11.sp, fontWeight = FontWeight.Bold, color = cardColor)
        }
        Spacer(Modifier.height(8.dp))
        Text(fact.title, fontWeight = FontWeight.Black, fontSize = 17.sp, color = MaterialTheme.colorScheme.onSurface, maxLines = 1)
        Text(fact.content, fontSize = 12.sp, color = MaterialTheme.colorScheme.onSurfaceVariant, lineHeight = 17.sp, maxLines = 3)
    }
}

@Composable
fun LiteraryWorksSection(
    works: List<LiteraryWork>,
    onWorkClick: (LiteraryWork) -> Unit,
    onSeeAllClick: () -> Unit
) {
    val haptic = LocalHapticFeedback.current
    val hapticsEnabled = LocalHapticsEnabled.current
    if (works.isEmpty()) return

    Column(modifier = Modifier.padding(top = 20.dp)) {
        Row(
            modifier = Modifier.fillMaxWidth().padding(bottom = 8.dp),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            SectionHeader(t("সাহিত্যকর্ম"), Icons.Default.AutoStories)
            TextButton(onClick = {
                haptic.performLightTick(hapticsEnabled)
                onSeeAllClick()
            }) {
                Text(t("সবগুলো দেখুন"), fontWeight = FontWeight.Bold)
                Icon(Icons.Default.ChevronRight, null, modifier = Modifier.size(16.dp))
            }
        }

        LazyRow(
            modifier = Modifier.fillMaxWidth(),
            contentPadding = PaddingValues(horizontal = 4.dp),
            horizontalArrangement = Arrangement.spacedBy(14.dp)
        ) {
            items(works, key = { it.id }) { work ->
                LiteraryWorkCard(work) { onWorkClick(work) }
            }
        }
    }
}

@Composable
fun LiteraryWorkCard(work: LiteraryWork, onClick: () -> Unit) {
    val color = amoledAccent(Color(0xFF6366F1))
    val iconBrush = remember(color) {
        Brush.linearGradient(listOf(color.copy(alpha = 0.15f), color.copy(alpha = 0.05f)))
    }
    ModernCard(color = color, width = 260.dp, height = 120.dp, onClick = onClick) {
        Row(verticalAlignment = Alignment.CenterVertically) {
            Box(
                modifier = Modifier
                    .size(48.dp)
                    .background(iconBrush, RoundedCornerShape(12.dp)),
                contentAlignment = Alignment.Center
            ) {
                Icon(Icons.AutoMirrored.Filled.MenuBook, null, tint = color, modifier = Modifier.size(24.dp))
            }
            Spacer(Modifier.width(14.dp))
            Column {
                Text(work.title, fontWeight = FontWeight.Bold, fontSize = 15.sp, color = MaterialTheme.colorScheme.onSurface, maxLines = 1, overflow = TextOverflow.Ellipsis)
                Spacer(Modifier.height(3.dp))
                Text(work.author, fontSize = 12.sp, color = MaterialTheme.colorScheme.onSurfaceVariant, maxLines = 1, overflow = TextOverflow.Ellipsis)
                Spacer(Modifier.height(4.dp))
                Surface(color = color.copy(alpha = 0.1f), shape = RoundedCornerShape(4.dp)) {
                    Text(text = work.genre, fontSize = 10.sp, color = color, modifier = Modifier.padding(horizontal = 6.dp, vertical = 2.dp), fontWeight = FontWeight.SemiBold)
                }
            }
        }
    }
}

@Composable
fun AuthorSection(
    authors: List<Author>,
    onAuthorClick: (Author) -> Unit,
    onSeeAllClick: () -> Unit
) {
    val haptic = LocalHapticFeedback.current
    val hapticsEnabled = LocalHapticsEnabled.current
    if (authors.isEmpty()) return

    Column {
        Row(
            modifier = Modifier.fillMaxWidth().padding(bottom = 8.dp),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            SectionHeader(t("কাহিনি ও সাহিত্যিক"), Icons.Default.Edit)
            TextButton(onClick = {
                haptic.performLightTick(hapticsEnabled)
                onSeeAllClick()
            }) {
                Text(t("সবগুলো দেখুন"), fontWeight = FontWeight.Bold)
                Icon(Icons.Default.ChevronRight, null, modifier = Modifier.size(16.dp))
            }
        }

        LazyRow(
            modifier = Modifier.fillMaxWidth(),
            contentPadding = PaddingValues(horizontal = 4.dp),
            horizontalArrangement = Arrangement.spacedBy(14.dp)
        ) {
            items(authors, key = { it.id }) { author ->
                AuthorCard(author) { onAuthorClick(author) }
            }
        }
    }
}

@Composable
fun AuthorCard(author: Author, onClick: () -> Unit) {
    val color = remember(author.color) { Color(author.color) }
    val iconBrush = remember(color) {
        Brush.linearGradient(listOf(color.copy(alpha = 0.15f), color.copy(alpha = 0.05f)))
    }
    ModernCard(color = color, width = 260.dp, height = 120.dp, onClick = onClick) {
        Row(verticalAlignment = Alignment.CenterVertically) {
            Box(
                modifier = Modifier
                    .size(48.dp)
                    .background(iconBrush, RoundedCornerShape(12.dp)),
                contentAlignment = Alignment.Center
            ) {
                Icon(author.icon, null, tint = color, modifier = Modifier.size(24.dp))
            }
            Spacer(Modifier.width(14.dp))
            Column(modifier = Modifier.weight(1f)) {
                Text(text = author.name, fontWeight = FontWeight.Bold, fontSize = 15.sp, color = MaterialTheme.colorScheme.onSurface, maxLines = 1)
                Text(text = author.period, fontSize = 11.sp, color = Color.Gray, maxLines = 1)
                if (author.works.isNotEmpty()) {
                    Spacer(Modifier.height(3.dp))
                    Text(text = "${author.works.size} টি কর্ম", fontSize = 10.sp, color = color, fontWeight = FontWeight.SemiBold)
                }
            }
        }
    }
}

@Composable
fun MathShortcutSection(
    shortcuts: List<MathShortcut>,
    onShortcutClick: (MathShortcut) -> Unit,
    onSeeAllClick: () -> Unit
) {
    val haptic = LocalHapticFeedback.current
    val hapticsEnabled = LocalHapticsEnabled.current
    if (shortcuts.isEmpty()) return

    Column {
        Row(
            modifier = Modifier.fillMaxWidth().padding(bottom = 8.dp),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            SectionHeader(t("গণিতের শর্টকাট"), Icons.Default.Calculate)
            TextButton(onClick = {
                haptic.performLightTick(hapticsEnabled)
                onSeeAllClick()
            }) {
                Text(t("সবগুলো দেখুন"), fontWeight = FontWeight.Bold)
                Icon(Icons.Default.ChevronRight, null, modifier = Modifier.size(16.dp))
            }
        }

        LazyRow(
            modifier = Modifier.fillMaxWidth(),
            contentPadding = PaddingValues(horizontal = 4.dp),
            horizontalArrangement = Arrangement.spacedBy(14.dp)
        ) {
            items(shortcuts, key = { it.id }) { shortcut ->
                MathShortcutCard(shortcut) { onShortcutClick(shortcut) }
            }
        }
    }
}

@Composable
fun MathShortcutCard(shortcut: MathShortcut, onClick: () -> Unit) {
    val color = remember(shortcut.color) { Color(shortcut.color) }
    val iconBrush = remember(color) {
        Brush.linearGradient(listOf(color.copy(alpha = 0.15f), color.copy(alpha = 0.05f)))
    }
    ModernCard(color = color, width = 260.dp, height = 120.dp, onClick = onClick) {
        Row(verticalAlignment = Alignment.CenterVertically) {
            Box(
                modifier = Modifier
                    .size(48.dp)
                    .background(iconBrush, RoundedCornerShape(12.dp)),
                contentAlignment = Alignment.Center
            ) {
                Icon(shortcut.icon, null, tint = color, modifier = Modifier.size(24.dp))
            }
            Spacer(Modifier.width(14.dp))
            Column(modifier = Modifier.weight(1f)) {
                Text(text = shortcut.title, fontWeight = FontWeight.Bold, fontSize = 15.sp, color = MaterialTheme.colorScheme.onSurface, maxLines = 1, overflow = TextOverflow.Ellipsis)
                Spacer(Modifier.height(3.dp))
                Text(text = shortcut.category, fontSize = 12.sp, color = Color.Gray, maxLines = 1, overflow = TextOverflow.Ellipsis)
            }
        }
    }
}

@Composable
fun WordSection(
    words: List<Word>,
    onWordClick: (Word) -> Unit,
    onSeeAllClick: () -> Unit
) {
    val haptic = LocalHapticFeedback.current
    val hapticsEnabled = LocalHapticsEnabled.current
    if (words.isEmpty()) return

    Column {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(bottom = 16.dp),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            SectionHeader(t("শব্দ শিখি মজা করে"), Icons.Default.Translate)
            TextButton(onClick = {
                haptic.performLightTick(hapticsEnabled)
                onSeeAllClick()
            }) {
                Text(t("সবগুলো দেখুন"), fontWeight = FontWeight.Bold)
                Icon(Icons.Default.ChevronRight, null, modifier = Modifier.size(16.dp))
            }
        }

        LazyRow(
            modifier = Modifier.fillMaxWidth(),
            contentPadding = PaddingValues(horizontal = 4.dp),
            horizontalArrangement = Arrangement.spacedBy(14.dp)
        ) {
            items(words, key = { it.id }) { word ->
                WordCard(word) { onWordClick(word) }
            }
        }
    }
}

@Composable
fun WordCard(word: Word, onClick: () -> Unit) {
    val color = remember(word.color) { Color(word.color) }
    val iconBrush = remember(color) {
        Brush.linearGradient(listOf(color.copy(alpha = 0.15f), color.copy(alpha = 0.05f)))
    }
    ModernCard(color = color, width = 260.dp, height = 120.dp, onClick = onClick) {
        Row(verticalAlignment = Alignment.CenterVertically) {
            Box(
                modifier = Modifier
                    .size(48.dp)
                    .background(iconBrush, RoundedCornerShape(12.dp)),
                contentAlignment = Alignment.Center
            ) {
                Text(text = word.word.take(1).uppercase(), fontSize = 22.sp, fontWeight = FontWeight.Bold, color = color)
            }
            Spacer(Modifier.width(14.dp))
            Column(modifier = Modifier.weight(1f)) {
                Text(text = word.word, fontWeight = FontWeight.Bold, fontSize = 17.sp, color = MaterialTheme.colorScheme.onSurface, maxLines = 1, overflow = TextOverflow.Ellipsis)
                Spacer(Modifier.height(2.dp))
                Text(text = word.meaning, fontSize = 13.sp, color = Color.Gray, maxLines = 1, overflow = TextOverflow.Ellipsis)
            }
        }
    }
}

@Composable
fun BanglaGrammarSection(
    rules: List<GrammarRule>,
    readIds: Set<String> = emptySet(),
    savedIds: Set<String> = emptySet(),
    onRuleClick: (GrammarRule) -> Unit,
    onSeeAllClick: () -> Unit
) {
    val haptic = LocalHapticFeedback.current
    val hapticsEnabled = LocalHapticsEnabled.current
    if (rules.isEmpty()) return

    Column {
        Row(
            modifier = Modifier.fillMaxWidth().padding(bottom = 8.dp),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            SectionHeader(t("বাংলা ব্যাকরণ কৌশল"), Icons.AutoMirrored.Filled.MenuBook)
            TextButton(onClick = {
                haptic.performLightTick(hapticsEnabled)
                onSeeAllClick()
            }) {
                Text(t("সবগুলো দেখুন"), fontWeight = FontWeight.Bold)
                Icon(Icons.Default.ChevronRight, null, modifier = Modifier.size(16.dp))
            }
        }

        LazyRow(
            modifier = Modifier.fillMaxWidth(),
            contentPadding = PaddingValues(horizontal = 4.dp),
            horizontalArrangement = Arrangement.spacedBy(14.dp)
        ) {
            items(rules, key = { it.id }) { rule ->
                GrammarRuleHomeCard(
                    rule = rule,
                    isRead = readIds.contains(rule.id),
                    isSaved = savedIds.contains(rule.id),
                    onClick = { onRuleClick(rule) }
                )
            }
        }
    }
}

@Composable
fun EnglishGrammarSection(
    rules: List<GrammarRule>,
    readIds: Set<String> = emptySet(),
    savedIds: Set<String> = emptySet(),
    onRuleClick: (GrammarRule) -> Unit,
    onSeeAllClick: () -> Unit
) {
    val haptic = LocalHapticFeedback.current
    val hapticsEnabled = LocalHapticsEnabled.current
    if (rules.isEmpty()) return

    Column {
        Row(
            modifier = Modifier.fillMaxWidth().padding(bottom = 8.dp),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            SectionHeader("English Grammar Tricks", Icons.Default.School)
            TextButton(onClick = {
                haptic.performLightTick(hapticsEnabled)
                onSeeAllClick()
            }) {
                Text("View All", fontWeight = FontWeight.Bold)
                Icon(Icons.Default.ChevronRight, null, modifier = Modifier.size(16.dp))
            }
        }

        LazyRow(
            modifier = Modifier.fillMaxWidth(),
            contentPadding = PaddingValues(horizontal = 4.dp),
            horizontalArrangement = Arrangement.spacedBy(14.dp)
        ) {
            items(rules, key = { it.id }) { rule ->
                GrammarRuleHomeCard(
                    rule = rule,
                    isRead = readIds.contains(rule.id),
                    isSaved = savedIds.contains(rule.id),
                    onClick = { onRuleClick(rule) }
                )
            }
        }
    }
}

@Composable
fun GrammarRuleHomeCard(
    rule: GrammarRule,
    isRead: Boolean = false,
    isSaved: Boolean = false,
    onClick: () -> Unit
) {
    val color = remember(rule.color) { Color(rule.color) }
    val iconBrush = remember(color) {
        Brush.linearGradient(listOf(color.copy(alpha = 0.15f), color.copy(alpha = 0.05f)))
    }
    ModernCard(color = color, width = 270.dp, height = 120.dp, onClick = onClick) {
        Row(verticalAlignment = Alignment.CenterVertically) {
            Box(
                modifier = Modifier
                    .size(44.dp)
                    .background(iconBrush, RoundedCornerShape(12.dp)),
                contentAlignment = Alignment.Center
            ) {
                Icon(rule.icon, null, tint = color, modifier = Modifier.size(22.dp))
            }
            Spacer(Modifier.width(14.dp))
            Column(modifier = Modifier.weight(1f)) {
                Text(text = rule.topic, fontWeight = FontWeight.Bold, fontSize = 15.sp, color = MaterialTheme.colorScheme.onSurface, maxLines = 1, overflow = TextOverflow.Ellipsis)
                Spacer(Modifier.height(3.dp))
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Text(text = rule.category, fontSize = 11.sp, fontWeight = FontWeight.Medium, color = MaterialTheme.colorScheme.onSurfaceVariant)
                    if (isRead) {
                        Spacer(Modifier.width(6.dp))
                        Icon(Icons.Default.CheckCircle, contentDescription = "Read", tint = amoledAccent(Color(0xFF10B981)), modifier = Modifier.size(13.dp))
                    }
                    if (isSaved) {
                        Spacer(Modifier.width(4.dp))
                        Icon(Icons.Default.Favorite, contentDescription = "Saved", tint = amoledAccent(Color(0xFFEF4444)), modifier = Modifier.size(13.dp))
                    }
                }
            }
        }
    }
}

@Composable
fun WarCrisisTreatySection(
    data: List<WarCrisisTreaty>,
    onItemClick: (WarCrisisTreaty) -> Unit,
    onSeeAllClick: () -> Unit
) {
    val haptic = LocalHapticFeedback.current
    val hapticsEnabled = LocalHapticsEnabled.current
    if (data.isEmpty()) return

    Column {
        Row(
            modifier = Modifier.fillMaxWidth().padding(bottom = 8.dp),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            SectionHeader(t("যুদ্ধ, চুক্তি ও সম্মেলন"), Icons.Default.Public)
            TextButton(onClick = {
                haptic.performLightTick(hapticsEnabled)
                onSeeAllClick()
            }) {
                Text(t("সবগুলো দেখুন"), fontWeight = FontWeight.Bold)
                Icon(Icons.Default.ChevronRight, null, modifier = Modifier.size(16.dp))
            }
        }

        LazyRow(
            modifier = Modifier.fillMaxWidth(),
            contentPadding = PaddingValues(horizontal = 4.dp),
            horizontalArrangement = Arrangement.spacedBy(14.dp)
        ) {
            items(data, key = { it.id }) { item ->
                WarCrisisTreatyCard(item) { onItemClick(item) }
            }
        }
    }
}

@Composable
fun WarCrisisTreatyCard(item: WarCrisisTreaty, onClick: () -> Unit) {
    ModernCard(color = Color(item.color), onClick = onClick) {
        IconBadge(icon = item.icon, color = Color(item.color), category = item.category)
        Text(item.title, fontWeight = FontWeight.Bold, fontSize = 14.sp, color = MaterialTheme.colorScheme.onSurface, maxLines = 1, overflow = TextOverflow.Ellipsis)
        CardMetaRow(icon = Icons.Default.Bolt, color = Color(item.color), text = item.period)
    }
}

@Composable
fun OrganizationSection(
    organizations: List<Organization>,
    onOrganizationClick: (Organization) -> Unit,
    onSeeAllClick: () -> Unit
) {
    val haptic = LocalHapticFeedback.current
    val hapticsEnabled = LocalHapticsEnabled.current
    if (organizations.isEmpty()) return

    Column {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(bottom = 8.dp),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            SectionHeader(t("সংস্থা ও জোট পরিচিতি"), Icons.Default.LocationOn)
            TextButton(onClick = {
                haptic.performLightTick(hapticsEnabled)
                onSeeAllClick()
            }) {
                Text(t("সবগুলো দেখুন"), fontWeight = FontWeight.Bold)
                Icon(Icons.Default.ChevronRight, null, modifier = Modifier.size(16.dp))
            }
        }

        LazyRow(
            modifier = Modifier.fillMaxWidth(),
            contentPadding = PaddingValues(horizontal = 4.dp),
            horizontalArrangement = Arrangement.spacedBy(14.dp)
        ) {
            items(organizations, key = { it.id }) { item ->
                OrganizationCard(item = item, onClick = { onOrganizationClick(item) })
            }
        }
    }
}

@Composable
fun OrganizationCard(item: Organization, onClick: () -> Unit) {
    ModernCard(color = Color(item.color), onClick = onClick) {
        IconBadge(icon = item.icon, color = Color(item.color), category = item.category)
        Text(item.title, fontWeight = FontWeight.Bold, fontSize = 14.sp, color = MaterialTheme.colorScheme.onSurface, maxLines = 1, overflow = TextOverflow.Ellipsis)
        CardMetaRow(icon = Icons.Default.LocationOn, color = Color(item.color), text = item.headquarters)
    }
}

@Composable
fun EquipmentSection(
    equipmentList: List<Equipment>,
    onEquipmentClick: (Equipment) -> Unit,
    onSeeAllClick: () -> Unit
) {
    val haptic = LocalHapticFeedback.current
    val hapticsEnabled = LocalHapticsEnabled.current
    if (equipmentList.isEmpty()) return

    Column {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(bottom = 8.dp),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            SectionHeader(t("যন্ত্র-সরঞ্জাম ও কৌশল"), Icons.Default.Build)
            TextButton(onClick = {
                haptic.performLightTick(hapticsEnabled)
                onSeeAllClick()
            }) {
                Text(t("সবগুলো দেখুন"), fontWeight = FontWeight.Bold)
                Icon(Icons.Default.ChevronRight, null, modifier = Modifier.size(16.dp))
            }
        }

        LazyRow(
            modifier = Modifier.fillMaxWidth(),
            contentPadding = PaddingValues(horizontal = 4.dp),
            horizontalArrangement = Arrangement.spacedBy(14.dp)
        ) {
            items(equipmentList, key = { it.id }) { item ->
                EquipmentCard(item = item, onClick = { onEquipmentClick(item) })
            }
        }
    }
}

@Composable
fun EquipmentCard(item: Equipment, onClick: () -> Unit) {
    ModernCard(color = Color(item.color), onClick = onClick) {
        IconBadge(icon = item.icon, color = Color(item.color), category = item.category)
        Text(item.title, fontWeight = FontWeight.Bold, fontSize = 14.sp, color = MaterialTheme.colorScheme.onSurface, maxLines = 1, overflow = TextOverflow.Ellipsis)
        CardMetaRow(icon = Icons.Default.Build, color = Color(item.color), text = item.developer)
    }
}

@Composable
fun ConfusedTermSection(
    terms: List<ConfusedTerm>,
    onTermClick: (ConfusedTerm) -> Unit,
    onSeeAllClick: () -> Unit
) {
    val haptic = LocalHapticFeedback.current
    val hapticsEnabled = LocalHapticsEnabled.current
    if (terms.isEmpty()) return

    Column {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(bottom = 8.dp),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            SectionHeader(t("পার্থক্য জেনে নিন"), Icons.AutoMirrored.Filled.CompareArrows)
            TextButton(onClick = {
                haptic.performLightTick(hapticsEnabled)
                onSeeAllClick()
            }) {
                Text(t("সবগুলো দেখুন"), fontWeight = FontWeight.Bold)
                Icon(Icons.Default.ChevronRight, null, modifier = Modifier.size(16.dp))
            }
        }

        LazyRow(
            modifier = Modifier.fillMaxWidth(),
            contentPadding = PaddingValues(horizontal = 4.dp),
            horizontalArrangement = Arrangement.spacedBy(14.dp)
        ) {
            items(terms, key = { it.id }) { item ->
                ConfusedTermCard(item = item, onClick = { onTermClick(item) })
            }
        }
    }
}

@Composable
fun ConfusedTermCard(item: ConfusedTerm, onClick: () -> Unit) {
    val themeColor = parseSafeColor(item.color)
    ModernCard(color = themeColor, onClick = onClick) {
        IconBadge(icon = Icons.AutoMirrored.Filled.CompareArrows, color = themeColor, category = item.category)
        Text(item.title, fontWeight = FontWeight.Bold, fontSize = 14.sp, color = MaterialTheme.colorScheme.onSurface, maxLines = 1, overflow = TextOverflow.Ellipsis)
        CardMetaRow(icon = Icons.Default.Info, color = themeColor, text = item.description)
    }
}

@Composable
fun AcronymsSection(
    acronyms: List<Acronym>,
    onAcronymClick: (Acronym) -> Unit,
    onSeeAllClick: () -> Unit
) {
    val haptic = LocalHapticFeedback.current
    val hapticsEnabled = LocalHapticsEnabled.current
    if (acronyms.isEmpty()) return

    Column {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(bottom = 8.dp),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            SectionHeader(t("গুরুত্বপূর্ণ পূর্ণরূপ"), Icons.Default.Translate)
            TextButton(onClick = {
                haptic.performLightTick(hapticsEnabled)
                onSeeAllClick()
            }) {
                Text(t("সবগুলো দেখুন"), fontWeight = FontWeight.Bold)
                Icon(Icons.Default.ChevronRight, null, modifier = Modifier.size(16.dp))
            }
        }

        LazyRow(
            modifier = Modifier.fillMaxWidth(),
            contentPadding = PaddingValues(horizontal = 4.dp),
            horizontalArrangement = Arrangement.spacedBy(14.dp)
        ) {
            items(acronyms, key = { it.id }) { item ->
                AcronymCard(item = item, onClick = { onAcronymClick(item) })
            }
        }
    }
}

@Composable
fun AcronymCard(item: Acronym, onClick: () -> Unit) {
    val themeColor = parseSafeColor(item.color)
    ModernCard(color = themeColor, onClick = onClick) {
        IconBadge(icon = Icons.Default.Description, color = themeColor, category = item.category)
        Text(item.acronym, fontWeight = FontWeight.Bold, fontSize = 14.sp, color = MaterialTheme.colorScheme.onSurface, maxLines = 1, overflow = TextOverflow.Ellipsis)
        CardMetaRow(icon = Icons.Default.Info, color = themeColor, text = item.fullForm)
    }
}
