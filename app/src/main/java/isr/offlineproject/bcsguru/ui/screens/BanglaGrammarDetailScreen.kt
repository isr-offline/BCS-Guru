package isr.offlineproject.bcsguru.ui.screens

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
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
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import isr.offlineproject.bcsguru.model.GrammarRule
import isr.offlineproject.bcsguru.viewmodel.MainScreen
import isr.offlineproject.bcsguru.viewmodel.QuestionViewModel
import kotlinx.coroutines.launch
import isr.offlineproject.bcsguru.ui.theme.amoledAccent
import isr.offlineproject.bcsguru.ui.theme.amoledText
import isr.offlineproject.bcsguru.ui.theme.t

// Pre-created color constants — avoids Color(long) allocation on every recomposition
private val savedRed = Color(0xFFDC2626)

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun BanglaGrammarDetailScreen(viewModel: QuestionViewModel) {
    val uiState by viewModel.uiState.collectAsState()
    val rules = uiState.activeFilteredGrammarRules ?: uiState.banglaGrammarRules
    val initialRule = uiState.selectedGrammarRule ?: return

    val initialIndex = rules.indexOfFirst { it.id == initialRule.id }.coerceAtLeast(0)
    val pagerState = rememberPagerState(initialPage = initialIndex) { rules.size }

    LaunchedEffect(pagerState.currentPage) {
        viewModel.updateSelectedGrammarRule(rules[pagerState.currentPage])
    }

    Scaffold(
        topBar = {
            TopAppBar(
                title = { Text(t("ব্যাকরণ ও সাহিত্য কৌশল"), fontWeight = FontWeight.Bold) },
                navigationIcon = {
                    IconButton(onClick = { viewModel.navigateBackFromDetail(MainScreen.BANGLA_GRAMMAR_LIST) }) {
                        Icon(Icons.AutoMirrored.Filled.ArrowBack, contentDescription = t("পেছনে যান"))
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
                isSaved = uiState.savedBanglaGrammarIds.contains(rules[page].id),
                isRead = uiState.readBanglaGrammarIds.contains(rules[page].id),
                onToggleSave = { viewModel.toggleSavedBanglaGrammar(rules[page].id) },
                onToggleRead = { viewModel.toggleReadBanglaGrammar(rules[page].id) }
            )
        }
    }
}

@Composable
fun GrammarRuleDetailItem(
    rule: GrammarRule,
    isSaved: Boolean,
    isRead: Boolean,
    onToggleSave: () -> Unit,
    onToggleRead: () -> Unit
) {
    val scrollState = rememberScrollState()
    val coroutineScope = rememberCoroutineScope()

    var explanationExpanded by remember { mutableStateOf(false) }
    var examplesExpanded by remember { mutableStateOf(true) }

    val ruleColor = Color(rule.color)
    val ruleColorDim = ruleColor.copy(alpha = 0.85f)

    // Static button colors — no animateColorAsState overhead
    val readColor = if (isRead) amoledAccent(ruleColorDim) else MaterialTheme.colorScheme.primary
    val savedTint = if (isSaved) amoledAccent(savedRed) else MaterialTheme.colorScheme.onSurfaceVariant

    Box(modifier = Modifier.fillMaxSize()) {
        Column(
            modifier = Modifier
                .fillMaxSize()
                .verticalScroll(scrollState)
                .padding(start = 20.dp, end = 20.dp, top = 20.dp, bottom = 100.dp)
        ) {
            // ── Topic Header ──
            Card(
                modifier = Modifier.fillMaxWidth(),
                shape = RoundedCornerShape(24.dp),
                elevation = CardDefaults.cardElevation(defaultElevation = 1.dp),
                colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface)
            ) {
                Box(
                    modifier = Modifier
                        .fillMaxWidth()
                        .background(
                            Brush.verticalGradient(
                                listOf(
                                    ruleColor.copy(alpha = 0.12f),
                                    MaterialTheme.colorScheme.surface
                                )
                            )
                        )
                ) {
                    Column(
                        modifier = Modifier.padding(22.dp),
                        horizontalAlignment = Alignment.CenterHorizontally
                    ) {
                        Box(
                            modifier = Modifier
                                .size(64.dp)
                                .background(
                                    Brush.linearGradient(
                                        listOf(ruleColor, ruleColorDim)
                                    ),
                                    RoundedCornerShape(18.dp)
                                ),
                            contentAlignment = Alignment.Center
                        ) {
                            Icon(
                                imageVector = rule.icon,
                                contentDescription = null,
                                tint = Color.White,
                                modifier = Modifier.size(30.dp)
                            )
                        }
                        Spacer(modifier = Modifier.height(14.dp))
                        Text(
                            text = rule.topic,
                            fontSize = 22.sp,
                            fontWeight = FontWeight.Black,
                            color = MaterialTheme.colorScheme.onSurface,
                            textAlign = TextAlign.Center
                        )
                        Spacer(modifier = Modifier.height(8.dp))
                        Surface(
                            shape = RoundedCornerShape(8.dp),
                            color = ruleColor.copy(alpha = 0.14f),
                            border = androidx.compose.foundation.BorderStroke(1.dp, ruleColor.copy(alpha = 0.3f))
                        ) {
                            Row(
                                modifier = Modifier.padding(horizontal = 12.dp, vertical = 4.dp),
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Icon(
                                    Icons.Default.Category,
                                    null,
                                    tint = ruleColor,
                                    modifier = Modifier.size(14.dp)
                                )
                                Spacer(modifier = Modifier.width(6.dp))
                                Text(
                                    text = rule.category,
                                    fontSize = 13.sp,
                                    fontWeight = FontWeight.Bold,
                                    color = ruleColor
                                )
                            }
                        }
                    }
                }
            }

            Spacer(modifier = Modifier.height(20.dp))

            // ── Rule Content (rule-color gradient card) ──
            DetailSectionHeader(
                label = t("মূল নিয়ম"),
                icon = Icons.AutoMirrored.Filled.Rule,
                color = amoledAccent(ruleColorDim)
            )
            Spacer(modifier = Modifier.height(8.dp))
            AccentCard(
                accent = amoledAccent(ruleColorDim),
                icon = Icons.AutoMirrored.Filled.Rule,
                content = rule.rule,
                contentColor = amoledText(Color(0xFF064E3B)),
                fontWeight = FontWeight.Normal
            )

            Spacer(modifier = Modifier.height(20.dp))

            // ── Technique / Shortcut ──
            DetailSectionHeader(
                label = t("মনে রাখার কৌশল"),
                icon = Icons.Default.Lightbulb,
                color = amoledAccent(Color(0xFF2563EB))
            )
            Spacer(modifier = Modifier.height(8.dp))
            AccentCard(
                accent = amoledAccent(Color(0xFF2563EB)),
                icon = Icons.Default.Lightbulb,
                content = rule.technique,
                contentColor = amoledText(Color(0xFF1E3A5F)),
                fontWeight = FontWeight.Medium
            )

            Spacer(modifier = Modifier.height(20.dp))

            // ── Explanation (Expandable) ──
            ToggleSectionHeader(
                icon = Icons.AutoMirrored.Filled.Article,
                title = t("বিস্তারিত ব্যাখ্যা"),
                isExpanded = explanationExpanded,
                onToggle = { explanationExpanded = !explanationExpanded }
            )
            Spacer(modifier = Modifier.height(8.dp))
            if (explanationExpanded) {
                Surface(
                    modifier = Modifier.fillMaxWidth(),
                    shape = RoundedCornerShape(14.dp),
                    color = MaterialTheme.colorScheme.surfaceVariant,
                    tonalElevation = 1.dp
                ) {
                    Text(
                        text = rule.explanation,
                        modifier = Modifier.padding(14.dp),
                        fontSize = 15.sp,
                        lineHeight = 22.sp,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
            }

            Spacer(modifier = Modifier.height(20.dp))

            // ── Examples (Expandable) ──
            val exampleCount = rule.examples.size
            if (exampleCount > 0) {
                ToggleSectionHeader(
                    icon = Icons.Default.FormatQuote,
                    title = t("উদাহরণ"),
                    isExpanded = examplesExpanded,
                    onToggle = { examplesExpanded = !examplesExpanded }
                )
                Spacer(modifier = Modifier.height(12.dp))
                if (examplesExpanded) {
                    Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                        rule.examples.forEachIndexed { index, example ->
                            ExampleCard(
                                index = index,
                                example = example,
                                color = ruleColor
                            )
                        }
                    }
                }
            }

            Spacer(modifier = Modifier.height(28.dp))

            // ── Action Buttons ──
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                Button(
                    onClick = onToggleRead,
                    modifier = Modifier.weight(1f),
                    shape = RoundedCornerShape(10.dp),
                    colors = ButtonDefaults.buttonColors(containerColor = readColor)
                ) {
                    Icon(
                        imageVector = if (isRead) Icons.Default.CheckCircle else Icons.Default.RadioButtonUnchecked,
                        contentDescription = null,
                        modifier = Modifier.size(18.dp)
                    )
                    Spacer(modifier = Modifier.width(8.dp))
                    Text(if (isRead) t("পড়া হয়েছে") else t("পড়া শেষ"), fontWeight = FontWeight.Bold)
                }

                OutlinedButton(
                    onClick = onToggleSave,
                    shape = RoundedCornerShape(10.dp),
                    colors = ButtonDefaults.outlinedButtonColors(contentColor = savedTint),
                    border = ButtonDefaults.outlinedButtonBorder(enabled = true).copy(width = if (isSaved) 2.dp else 1.dp)
                ) {
                    Icon(
                        imageVector = if (isSaved) Icons.Default.Favorite else Icons.Default.FavoriteBorder,
                        contentDescription = "Save",
                        modifier = Modifier.size(18.dp)
                    )
                    Spacer(modifier = Modifier.width(6.dp))
                    Text(if (isSaved) t("সংরক্ষিত") else t("সংরক্ষণ"), fontWeight = FontWeight.Bold)
                }
            }

            Spacer(modifier = Modifier.height(40.dp))
        }

        // ── Scroll-to-top Button — no animation, just conditional visibility ──
        if (scrollState.value > 300) {
            SmallFloatingActionButton(
                onClick = {
                    coroutineScope.launch {
                        scrollState.animateScrollTo(0, animationSpec = androidx.compose.animation.core.tween(300))
                    }
                },
                modifier = Modifier
                    .align(Alignment.BottomEnd)
                    .padding(20.dp),
                containerColor = ruleColor.copy(alpha = 0.9f),
                contentColor = Color.White
            ) {
                Icon(Icons.Default.KeyboardArrowUp, contentDescription = "Scroll to top")
            }
        }
    }
}

/**
 * Gradient accent card used for the main rule and technique sections.
 * The [accent] hue tints the leading edge of the card (via a remembered,
 * alpha-faded brush) so it stays color-distinct in both light and dark themes,
 * while the text keeps full width and wraps freely.
 */
@Composable
private fun AccentCard(
    accent: Color,
    icon: ImageVector,
    content: String,
    contentColor: Color,
    fontWeight: FontWeight
) {
    // Pre-created brush — avoids GPU shader recompilation on recomposition
    val bgBrush = remember(accent) {
        Brush.horizontalGradient(
            listOf(accent.copy(alpha = 0.14f), Color.Transparent)
        )
    }
    Card(
        modifier = Modifier.fillMaxWidth(),
        shape = RoundedCornerShape(16.dp),
        elevation = CardDefaults.cardElevation(defaultElevation = 1.dp)
    ) {
        Box(
            modifier = Modifier
                .fillMaxWidth()
                .background(bgBrush)
        ) {
            Row(
                modifier = Modifier.padding(16.dp),
                verticalAlignment = Alignment.Top
            ) {
                Box(
                    modifier = Modifier
                        .size(36.dp)
                        .background(accent.copy(alpha = 0.15f), RoundedCornerShape(10.dp)),
                    contentAlignment = Alignment.Center
                ) {
                    Icon(icon, null, tint = accent, modifier = Modifier.size(18.dp))
                }
                Spacer(modifier = Modifier.width(12.dp))
                Text(
                    text = content,
                    fontSize = 15.sp,
                    fontWeight = fontWeight,
                    color = contentColor,
                    lineHeight = 24.sp,
                    modifier = Modifier.weight(1f)
                )
            }
        }
    }
}

/**
 * A modern example row: a left accent bar + number badge + full text. The text
 * is given the whole remaining width and wraps freely — nothing gets cut off.
 * The gradient bar brush is remembered per color to avoid shader recompiles.
 */
@Composable
private fun ExampleCard(
    index: Int,
    example: String,
    color: Color
) {
    val barBrush = remember(color) {
        Brush.verticalGradient(listOf(color.copy(alpha = 0.9f), color.copy(alpha = 0.35f)))
    }
    Card(
        modifier = Modifier.fillMaxWidth(),
        shape = RoundedCornerShape(14.dp),
        elevation = CardDefaults.cardElevation(defaultElevation = 0.dp),
        colors = CardDefaults.cardColors(
            containerColor = color.copy(alpha = 0.04f)
        ),
        border = androidx.compose.foundation.BorderStroke(1.dp, color.copy(alpha = 0.14f))
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .height(IntrinsicSize.Min)
                .padding(14.dp),
            verticalAlignment = Alignment.Top
        ) {
            // Left accent bar — fills the row height
            Box(
                modifier = Modifier
                    .width(4.dp)
                    .fillMaxHeight()
                    .background(barBrush, RoundedCornerShape(2.dp))
            )
            Spacer(modifier = Modifier.width(12.dp))
            // Number badge
            Surface(
                shape = RoundedCornerShape(8.dp),
                color = color.copy(alpha = 0.12f),
                modifier = Modifier.size(26.dp)
            ) {
                Box(contentAlignment = Alignment.Center) {
                    Text(
                        text = "${index + 1}",
                        fontSize = 12.sp,
                        fontWeight = FontWeight.Bold,
                        color = color
                    )
                }
            }
            Spacer(modifier = Modifier.width(12.dp))
            Text(
                text = example,
                fontSize = 15.sp,
                lineHeight = 23.sp,
                color = MaterialTheme.colorScheme.onSurface,
                modifier = Modifier.weight(1f)
            )
        }
    }
}

@Composable
private fun DetailSectionHeader(
    label: String,
    icon: ImageVector,
    color: Color
) {
    Row(
        verticalAlignment = Alignment.CenterVertically,
        modifier = Modifier.padding(vertical = 2.dp)
    ) {
        Box(
            modifier = Modifier
                .size(26.dp)
                .background(color.copy(alpha = 0.12f), RoundedCornerShape(8.dp)),
            contentAlignment = Alignment.Center
        ) {
            Icon(icon, null, tint = color, modifier = Modifier.size(15.dp))
        }
        Spacer(modifier = Modifier.width(9.dp))
        Text(text = label, fontSize = 16.sp, fontWeight = FontWeight.Bold, color = color)
    }
}

@Composable
private fun ToggleSectionHeader(
    icon: ImageVector,
    title: String,
    isExpanded: Boolean,
    onToggle: () -> Unit
) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(8.dp))
            .clickable(onClick = onToggle)
            .padding(vertical = 4.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        Box(
            modifier = Modifier
                .size(26.dp)
                .background(MaterialTheme.colorScheme.primary.copy(alpha = 0.1f), RoundedCornerShape(8.dp)),
            contentAlignment = Alignment.Center
        ) {
            Icon(icon, null, tint = MaterialTheme.colorScheme.primary, modifier = Modifier.size(15.dp))
        }
        Spacer(modifier = Modifier.width(9.dp))
        Text(
            text = title,
            fontSize = 16.sp,
            fontWeight = FontWeight.Bold,
            color = if (isExpanded) MaterialTheme.colorScheme.onSurface else MaterialTheme.colorScheme.onSurface.copy(alpha = 0.6f),
            modifier = Modifier.weight(1f)
        )
        Icon(
            imageVector = if (isExpanded) Icons.Default.ExpandLess else Icons.Default.ExpandMore,
            contentDescription = if (isExpanded) "Collapse" else "Expand",
            tint = MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = 0.6f),
            modifier = Modifier.size(18.dp)
        )
    }
}

