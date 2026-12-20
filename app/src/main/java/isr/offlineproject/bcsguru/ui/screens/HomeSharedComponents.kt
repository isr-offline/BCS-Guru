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
import androidx.compose.material.icons.automirrored.filled.Assignment
import androidx.compose.material.icons.filled.*
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.LocalHapticFeedback
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import isr.offlineproject.bcsguru.model.QuizResult
import isr.offlineproject.bcsguru.model.RecommendedTopic
import isr.offlineproject.bcsguru.model.TopicAdaptState
import isr.offlineproject.bcsguru.service.StudyPlanEngine
import isr.offlineproject.bcsguru.ui.theme.amoledAccent
import isr.offlineproject.bcsguru.ui.theme.amoledDivider
import isr.offlineproject.bcsguru.ui.theme.amoledSurface
import isr.offlineproject.bcsguru.ui.theme.amoledText
import isr.offlineproject.bcsguru.ui.theme.t
import isr.offlineproject.bcsguru.utils.LocalHapticsEnabled
import isr.offlineproject.bcsguru.utils.performActionTick
import isr.offlineproject.bcsguru.utils.performLightTick

@androidx.compose.runtime.Immutable
data class FeatureData(
    val title: String,
    val subtitle: String,
    val icon: ImageVector,
    val color: Color,
    val onClick: () -> Unit
)

@Composable
fun IconBadge(icon: ImageVector, color: Color, category: String) {
    val iconBgBrush = remember(color) {
        Brush.linearGradient(listOf(color.copy(alpha = 0.15f), color.copy(alpha = 0.05f)))
    }
    val badgeBg = remember(color) { color.copy(alpha = 0.1f) }
    Row(verticalAlignment = Alignment.CenterVertically) {
        Box(
            modifier = Modifier
                .size(36.dp)
                .background(iconBgBrush, RoundedCornerShape(10.dp)),
            contentAlignment = Alignment.Center
        ) {
            Icon(icon, null, tint = color, modifier = Modifier.size(18.dp))
        }
        Spacer(Modifier.width(10.dp))
        Surface(
            color = badgeBg,
            shape = RoundedCornerShape(6.dp)
        ) {
            Text(
                text = category,
                fontSize = 10.sp,
                fontWeight = FontWeight.Bold,
                color = color,
                modifier = Modifier.padding(horizontal = 8.dp, vertical = 3.dp)
            )
        }
    }
}

@Composable
fun CardMetaRow(icon: ImageVector, color: Color, text: String) {
    val iconTint = remember(color) { color.copy(alpha = 0.7f) }
    Row(verticalAlignment = Alignment.CenterVertically) {
        Icon(icon, null, tint = iconTint, modifier = Modifier.size(13.dp))
        Spacer(Modifier.width(5.dp))
        Text(
            text = text,
            fontSize = 12.sp,
            fontWeight = FontWeight.SemiBold,
            color = Color.Gray,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis
        )
    }
}

/**
 * Lightweight Material 3 Card wrapper for all topic shelves and explorer cards.
 * Avoids multi-level nested boxes and heavy render-node shadows for smooth 60/120fps scrolling.
 */
@Composable
fun ModernCard(
    color: Color,
    width: Dp = 240.dp,
    height: Dp = 130.dp,
    onClick: () -> Unit,
    content: @Composable ColumnScope.() -> Unit
) {
    val haptic = LocalHapticFeedback.current
    val hapticsEnabled = LocalHapticsEnabled.current

    Card(
        onClick = {
            haptic.performLightTick(hapticsEnabled)
            onClick()
        },
        modifier = Modifier
            .width(width)
            .height(height),
        shape = RoundedCornerShape(18.dp),
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceContainer),
        elevation = CardDefaults.cardElevation(defaultElevation = 1.dp, pressedElevation = 2.dp),
        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.35f))
    ) {
        Column(
            modifier = Modifier
                .fillMaxSize()
                .padding(14.dp),
            verticalArrangement = Arrangement.SpaceBetween,
            content = content
        )
    }
}

@Composable
fun FeatureCard(
    title: String,
    subtitle: String,
    icon: ImageVector,
    color: Color,
    modifier: Modifier = Modifier,
    onClick: () -> Unit
) {
    val haptic = LocalHapticFeedback.current
    val hapticsEnabled = LocalHapticsEnabled.current
    val subColor = remember(color) { color.copy(alpha = 0.9f) }

    Card(
        onClick = {
            haptic.performLightTick(hapticsEnabled)
            onClick()
        },
        modifier = modifier.height(105.dp),
        shape = RoundedCornerShape(18.dp),
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceContainer),
        elevation = CardDefaults.cardElevation(defaultElevation = 1.dp, pressedElevation = 2.dp),
        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.35f))
    ) {
        Column(
            modifier = Modifier
                .padding(13.dp)
                .fillMaxSize(),
            verticalArrangement = Arrangement.SpaceBetween
        ) {
            Surface(
                modifier = Modifier.size(36.dp),
                shape = RoundedCornerShape(10.dp),
                color = color.copy(alpha = 0.12f)
            ) {
                Box(contentAlignment = Alignment.Center) {
                    Icon(icon, null, tint = color, modifier = Modifier.size(19.dp))
                }
            }

            Column {
                Text(
                    text = title,
                    fontWeight = FontWeight.Bold,
                    fontSize = 14.sp,
                    color = MaterialTheme.colorScheme.onSurface,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
                Spacer(Modifier.height(2.dp))
                Text(
                    text = subtitle,
                    fontSize = 11.sp,
                    color = subColor,
                    fontWeight = FontWeight.Medium,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
            }
        }
    }
}

@Composable
fun SectionHeader(title: String, icon: ImageVector? = null) {
    val primary = MaterialTheme.colorScheme.primary
    val iconBg = remember(primary) { primary.copy(alpha = 0.1f) }

    Row(
        verticalAlignment = Alignment.CenterVertically,
        modifier = Modifier.padding(bottom = 12.dp, top = 6.dp)
    ) {
        Box(
            modifier = Modifier
                .width(3.dp)
                .height(18.dp)
                .clip(RoundedCornerShape(1.5.dp))
                .background(primary)
        )
        Spacer(Modifier.width(10.dp))
        if (icon != null) {
            Surface(
                color = iconBg,
                shape = RoundedCornerShape(8.dp),
                modifier = Modifier.size(28.dp)
            ) {
                Box(contentAlignment = Alignment.Center) {
                    Icon(
                        icon,
                        null,
                        tint = primary,
                        modifier = Modifier.size(16.dp)
                    )
                }
            }
            Spacer(Modifier.width(10.dp))
        }
        Text(
            text = title,
            style = MaterialTheme.typography.titleMedium,
            fontWeight = FontWeight.Bold,
            color = MaterialTheme.colorScheme.onSurface,
            fontSize = 17.sp
        )
    }
}

@Composable
fun HomeSectionDivider(modifier: Modifier = Modifier) {
    HorizontalDivider(
        modifier = modifier
            .fillMaxWidth()
            .padding(horizontal = 16.dp, vertical = 6.dp),
        thickness = 1.dp,
        color = amoledDivider(MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.5f))
    )
}

@Composable
fun HomeShelfDivider(modifier: Modifier = Modifier) {
    HorizontalDivider(
        modifier = modifier
            .fillMaxWidth()
            .padding(horizontal = 24.dp, vertical = 4.dp),
        thickness = 0.5.dp,
        color = amoledDivider(MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.25f))
    )
}

@Composable
fun HorizontalFeatureList(features: List<FeatureData>) {
    LazyRow(
        modifier = Modifier
            .fillMaxWidth()
            .padding(bottom = 8.dp),
        contentPadding = PaddingValues(horizontal = 4.dp),
        horizontalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        items(features, key = { it.title }) { feature ->
            FeatureCard(
                title = feature.title,
                subtitle = feature.subtitle,
                icon = feature.icon,
                modifier = Modifier.width(160.dp),
                color = feature.color,
                onClick = feature.onClick
            )
        }
    }
}

@Composable
fun StatBadge(text: String, color: Color, modifier: Modifier = Modifier, textColor: Color? = null) {
    Surface(
        color = color,
        shape = RoundedCornerShape(8.dp),
        modifier = modifier
    ) {
        Text(
            text = text,
            modifier = Modifier.padding(horizontal = 8.dp, vertical = 4.dp),
            fontSize = 11.sp,
            fontWeight = FontWeight.Bold,
            color = textColor ?: color
        )
    }
}

@Composable
fun RecentResultItem(result: QuizResult) {
    val subjectColor = when {
        result.subject.contains("বাংলা") -> amoledAccent(Color(0xFF10B981))
        result.subject.contains("English") -> amoledAccent(Color(0xFF6366F1))
        result.subject.contains("গণিত") -> amoledAccent(Color(0xFF8B5CF6))
        result.subject.contains("সাধারণ জ্ঞান") -> amoledAccent(Color(0xFFF59E0B))
        else -> Color(0xFF64748B)
    }

    Card(
        modifier = Modifier.fillMaxWidth(),
        shape = RoundedCornerShape(16.dp),
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceContainerLow),
        elevation = CardDefaults.cardElevation(1.dp)
    ) {
        Row(
            modifier = Modifier.padding(16.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            Box(
                Modifier
                    .size(48.dp)
                    .background(subjectColor.copy(0.1f), RoundedCornerShape(12.dp)),
                contentAlignment = Alignment.Center
            ) {
                Text(
                    result.score.toString(),
                    fontWeight = FontWeight.Black,
                    color = subjectColor,
                    fontSize = 18.sp
                )
            }
            Spacer(Modifier.width(16.dp))
            Column(Modifier.weight(1f)) {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Text(
                        result.subject,
                        fontWeight = FontWeight.Bold,
                        fontSize = 15.sp,
                        color = amoledText(Color(0xFF1E293B))
                    )
                    BanglaTag(result.subject)
                }
                Text(result.date, fontSize = 12.sp, color = Color.Gray)
            }
            Icon(Icons.Default.ChevronRight, null, tint = Color.LightGray)
        }
    }
}

@Composable
fun RecentResultCard(
    result: QuizResult,
    onClick: () -> Unit = {}
) {
    val haptic = LocalHapticFeedback.current
    val hapticsEnabled = LocalHapticsEnabled.current
    val accuracy = if (result.total > 0) (result.score.toFloat() / result.total * 100).toInt() else 0
    val scoreColor = when {
        accuracy >= 80 -> Color(0xFF10B981)
        accuracy >= 50 -> Color(0xFFF59E0B)
        else -> Color(0xFFEF4444)
    }

    val subjectColor = when {
        result.subject.contains("বাংলা") -> Color(0xFF10B981)
        result.subject.contains("English") -> Color(0xFF6366F1)
        result.subject.contains("গণিত") -> Color(0xFF8B5CF6)
        result.subject.contains("সাধারণ জ্ঞান") -> Color(0xFFF59E0B)
        else -> MaterialTheme.colorScheme.primary
    }

    Card(
        modifier = Modifier
            .width(175.dp)
            .height(130.dp)
            .clickable {
                haptic.performLightTick(hapticsEnabled)
                onClick()
            },
        shape = RoundedCornerShape(16.dp),
        colors = CardDefaults.cardColors(
            containerColor = MaterialTheme.colorScheme.surfaceContainer
        ),
        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.35f)),
        elevation = CardDefaults.cardElevation(defaultElevation = 1.dp)
    ) {
        Column(
            modifier = Modifier
                .fillMaxSize()
                .padding(12.dp),
            verticalArrangement = Arrangement.SpaceBetween
        ) {
            // Header Row: Mode Pill + Accuracy Badge
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Surface(
                    color = subjectColor.copy(alpha = 0.12f),
                    shape = RoundedCornerShape(6.dp)
                ) {
                    Row(
                        modifier = Modifier.padding(horizontal = 6.dp, vertical = 2.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Icon(
                            if (accuracy >= 80) Icons.Default.EmojiEvents else Icons.AutoMirrored.Filled.Assignment,
                            null,
                            tint = subjectColor,
                            modifier = Modifier.size(12.dp)
                        )
                        Spacer(Modifier.width(4.dp))
                        Text(
                            text = result.mode.uppercase(),
                            fontSize = 9.sp,
                            fontWeight = FontWeight.ExtraBold,
                            color = subjectColor
                        )
                    }
                }

                Surface(
                    color = scoreColor.copy(alpha = 0.12f),
                    shape = RoundedCornerShape(6.dp)
                ) {
                    Text(
                        text = "$accuracy%",
                        fontWeight = FontWeight.Bold,
                        fontSize = 10.sp,
                        color = scoreColor,
                        modifier = Modifier.padding(horizontal = 6.dp, vertical = 2.dp)
                    )
                }
            }

            // Subject Title
            Text(
                text = result.subject.ifBlank { t("সাধারণ জ্ঞান") },
                fontWeight = FontWeight.Bold,
                fontSize = 13.sp,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
                color = MaterialTheme.colorScheme.onSurface
            )

            // Bottom Row: Score + Date
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                val scoreDisplay = if (result.score % 1.0 == 0.0) result.score.toInt().toString() else "%.1f".format(result.score)
                Text(
                    text = "$scoreDisplay/${result.total}",
                    fontWeight = FontWeight.ExtraBold,
                    fontSize = 14.sp,
                    color = MaterialTheme.colorScheme.onSurface
                )
                Text(
                    text = result.date,
                    fontSize = 10.sp,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
            }
        }
    }
}

@Composable
fun TopicStateBadge(topic: RecommendedTopic, modifier: Modifier = Modifier) {
    val (bg, fg, text) = when {
        topic.adaptState == TopicAdaptState.CARRYOVER ->
            Triple(
                Color(0xFFFEF3C7), Color(0xFFB45309),
                "↩️ " + t("পড়া বাকি") +
                    if (topic.daysOverdue > 0)
                        " · ${StudyPlanEngine.bn(topic.daysOverdue)}${t(" দিন")}"
                    else ""
            )
        topic.adaptState == TopicAdaptState.EXTRA ->
            Triple(Color(0xFFD1FAE5), Color(0xFF047857), "🚀 " + t("আগে পড়া"))
        topic.isCompleted ->
            Triple(Color(0xFFD1FAE5), Color(0xFF047857), "✅ " + t("সম্পন্ন"))
        else -> return
    }
    Surface(
        shape = RoundedCornerShape(6.dp),
        color = bg,
        modifier = modifier
    ) {
        Text(
            text,
            modifier = Modifier.padding(horizontal = 5.dp, vertical = 2.dp),
            fontSize = 9.sp,
            fontWeight = FontWeight.Bold,
            color = fg,
            maxLines = 1
        )
    }
}

@Composable
fun CustomDropdown(
    label: String,
    options: List<String>,
    selected: String,
    onSelect: (String) -> Unit,
    onClear: (() -> Unit)? = null
) {
    val haptic = LocalHapticFeedback.current
    val hapticsEnabled = LocalHapticsEnabled.current
    var expanded by remember { mutableStateOf(false) }

    Column(Modifier.fillMaxWidth()) {
        Row(
            Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            Text(label, fontSize = 12.sp, color = Color.Gray, fontWeight = FontWeight.Bold)
            if (onClear != null && !selected.startsWith("সব ") && selected != "সব বিষয়") {
                Text(
                    t("মুছুন"),
                    fontSize = 11.sp,
                    color = Color.Red.copy(0.7f),
                    modifier = Modifier.clickable {
                        haptic.performActionTick(hapticsEnabled)
                        onClear()
                    }
                )
            }
        }
        Spacer(Modifier.height(8.dp))
        Box {
            Surface(
                onClick = {
                    haptic.performLightTick(hapticsEnabled)
                    expanded = true
                },
                modifier = Modifier.fillMaxWidth(),
                shape = RoundedCornerShape(12.dp),
                color = amoledSurface(Color(0xFFF8FAFC)),
                border = BorderStroke(1.dp, amoledSurface(Color(0xFFE2E8F0)))
            ) {
                Row(Modifier.padding(12.dp), verticalAlignment = Alignment.CenterVertically) {
                    Text(selected, Modifier.weight(1f), fontSize = 14.sp)
                    Icon(Icons.Default.ArrowDropDown, null)
                }
            }
            DropdownMenu(
                expanded = expanded,
                onDismissRequest = { expanded = false },
                modifier = Modifier.fillMaxWidth(0.8f)
            ) {
                options.forEach { option ->
                    DropdownMenuItem(
                        text = { Text(option) },
                        onClick = {
                            haptic.performActionTick(hapticsEnabled)
                            onSelect(option)
                            expanded = false
                        }
                    )
                }
            }
        }
    }
}
