package isr.offlineproject.bcsguru.ui.screens

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.core.LinearEasing
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.slideInVertically
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.AutoStories
import androidx.compose.material.icons.filled.Celebration
import androidx.compose.material.icons.filled.Event
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.activity.compose.BackHandler
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import isr.offlineproject.bcsguru.data.DayEvents
import isr.offlineproject.bcsguru.model.DayEvent
import isr.offlineproject.bcsguru.ui.theme.amoledAccent
import isr.offlineproject.bcsguru.ui.theme.amoledSurface
import isr.offlineproject.bcsguru.ui.theme.amoledText
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.delay
import kotlinx.coroutines.withContext

/**
 * Dynamic splash screen: after the app logo it shows today's date plus the
 * "ইতিহাসের এই দিনে" (this day in history) events and the "আজ বিশ্ব ___ দিবস"
 * observances from `day_events.json`. Auto-dismisses after [durationMillis]
 * with a thin progress bar; the user can skip at any time.
 *
 * The events are loaded from the tiny asset on an IO thread and shown once;
 * when the database has no entry for today the screen still renders (date +
 * a friendly tagline) so the feature never looks broken.
 */
@Composable
fun DynamicSplashScreen(
    isEnglish: Boolean,
    onDismiss: () -> Unit,
    durationMillis: Long = 3800L
) {
    val context = LocalContext.current
    // Distinguishes "still loading" (null) from "no entry for today" (null) so
    // the splash can skip quickly when the database has nothing for this date.
    var loaded by remember { mutableStateOf(false) }
    val dayEvent by produceState<DayEvent?>(initialValue = null) {
        value = withContext(Dispatchers.IO) { DayEvents.getForToday(context) }
        loaded = true
    }

    // Auto-dismiss after the allotted time.
    var dismissed by remember { mutableStateOf(false) }
    LaunchedEffect(Unit) {
        delay(durationMillis)
        dismissed = true
    }

    // No content for today → skip right away (the screen is branding-only).
    LaunchedEffect(loaded, dayEvent) {
        if (loaded && dayEvent == null) dismissed = true
    }

    // Progress from 0 -> 1 across the splash duration (matches the auto-dismiss).
    // Once started it stays pinned at 1f — it must never rewind when the user
    // skips (that would play the whole bar backwards for a moment).
    var progressStart by remember { mutableStateOf(false) }
    LaunchedEffect(Unit) { progressStart = true }
    val progress by animateFloatAsState(
        targetValue = if (progressStart) 1f else 0f,
        animationSpec = tween(durationMillis.toInt(), easing = LinearEasing),
        label = "splashProgress"
    )

    // Back press dismisses the splash instead of reaching the app behind it.
    BackHandler(enabled = !dismissed) { dismissed = true }

    AnimatedVisibility(
        visible = !dismissed,
        enter = fadeIn(tween(300)) + slideInVertically(tween(400)) { -it / 6 },
        exit = fadeOut(tween(350))
    ) {
        Box(
            modifier = Modifier
                .fillMaxSize()
                // Consume all touches while the splash is up so taps never pass
                // through to the home screen / drawer underneath.
                .pointerInput(Unit) {}
                .background(
                    Brush.linearGradient(
                        listOf(
                            MaterialTheme.colorScheme.primary,
                            MaterialTheme.colorScheme.tertiary
                        )
                    )
                ),
            contentAlignment = Alignment.Center
        ) {
            Column(
                modifier = Modifier
                    .fillMaxSize()
                    .systemBarsPadding()
                    .verticalScroll(rememberScrollState())
                    .padding(horizontal = 24.dp, vertical = 20.dp),
                horizontalAlignment = Alignment.CenterHorizontally
            ) {
                // ── Branding ──
                Spacer(Modifier.height(24.dp))
                Text(
                    "BCS Guru",
                    color = MaterialTheme.colorScheme.onPrimary,
                    fontSize = 30.sp,
                    fontWeight = FontWeight.ExtraBold
                )
                Text(
                    if (isEnglish) "Your companion to success" else "আপনার সাফল্যের সাথী",
                    color = MaterialTheme.colorScheme.onPrimary.copy(alpha = 0.85f),
                    fontSize = 13.sp
                )

                Spacer(Modifier.weight(1f))

                // Local snapshot of the loaded entry (avoids repeated !! casts).
                val ev = dayEvent

                // ── Date header ──
                Surface(
                    color = MaterialTheme.colorScheme.onPrimary.copy(alpha = 0.14f),
                    shape = RoundedCornerShape(18.dp),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Row(
                        modifier = Modifier.padding(horizontal = 18.dp, vertical = 14.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Icon(
                            Icons.Default.Event,
                            contentDescription = null,
                            tint = MaterialTheme.colorScheme.onPrimary
                        )
                        Spacer(Modifier.width(12.dp))
                        Column {
                            Text(
                                if (isEnglish) "TODAY" else "আজ",
                                color = MaterialTheme.colorScheme.onPrimary.copy(alpha = 0.7f),
                                fontSize = 11.sp,
                                fontWeight = FontWeight.Bold,
                                letterSpacing = 3.sp
                            )
                            Text(
                                ev?.banglaDate ?: if (isEnglish) "A new day, a new chance" else "নতুন দিন, নতুন সম্ভাবনা",
                                color = MaterialTheme.colorScheme.onPrimary,
                                fontSize = 26.sp,
                                fontWeight = FontWeight.Bold
                            )
                        }
                    }
                }

                Spacer(Modifier.height(16.dp))

                // ── This day in history ──
                if (ev != null && ev.history.isNotEmpty()) {
                    Surface(
                        color = amoledSurface(Color.White),
                        shape = RoundedCornerShape(18.dp),
                        shadowElevation = 6.dp,
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Column(Modifier.padding(18.dp)) {
                            Row(verticalAlignment = Alignment.CenterVertically) {
                                Icon(
                                    Icons.Default.AutoStories,
                                    contentDescription = null,
                                    tint = amoledAccent(MaterialTheme.colorScheme.primary),
                                    modifier = Modifier.size(20.dp)
                                )
                                Spacer(Modifier.width(8.dp))
                                Text(
                                    if (isEnglish) "This day in history" else "ইতিহাসের এই দিনে",
                                    color = amoledText(MaterialTheme.colorScheme.onSurface),
                                    fontWeight = FontWeight.Bold,
                                    fontSize = 15.sp
                                )
                            }
                            Spacer(Modifier.height(12.dp))
                            ev.history.forEach { item ->
                                Row(
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .padding(vertical = 6.dp),
                                    verticalAlignment = Alignment.Top
                                ) {
                                    Surface(
                                        color = amoledAccent(MaterialTheme.colorScheme.primary.copy(alpha = 0.12f)),
                                        shape = RoundedCornerShape(8.dp)
                                    ) {
                                        Text(
                                            item.year.ifBlank { "•" },
                                            modifier = Modifier.padding(horizontal = 8.dp, vertical = 3.dp),
                                            color = amoledAccent(MaterialTheme.colorScheme.primary),
                                            fontSize = 12.sp,
                                            fontWeight = FontWeight.Bold
                                        )
                                    }
                                    Spacer(Modifier.width(10.dp))
                                    Text(
                                        item.text,
                                        color = amoledText(MaterialTheme.colorScheme.onSurface),
                                        fontSize = 13.sp,
                                        lineHeight = 19.sp,
                                        modifier = Modifier.weight(1f)
                                    )
                                }
                            }
                        }
                    }
                }

                Spacer(Modifier.height(16.dp))

                // ── Today's observances (দিবস) ──
                if (ev != null && ev.dibosh.isNotEmpty()) {
                    Surface(
                        color = amoledSurface(Color(0xFFFEF3C7)),
                        shape = RoundedCornerShape(18.dp),
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Column(Modifier.padding(18.dp)) {
                            Row(verticalAlignment = Alignment.CenterVertically) {
                                Icon(
                                    Icons.Default.Celebration,
                                    contentDescription = null,
                                    tint = amoledAccent(Color(0xFFD97706)),
                                    modifier = Modifier.size(20.dp)
                                )
                                Spacer(Modifier.width(8.dp))
                                Text(
                                    if (isEnglish) "Today is" else "আজ বিশ্ব",
                                    color = amoledText(Color(0xFF92400E)),
                                    fontWeight = FontWeight.Bold,
                                    fontSize = 15.sp
                                )
                            }
                            Spacer(Modifier.height(10.dp))
                            ev.dibosh.forEach { name ->
                                Text(
                                    "•  $name",
                                    color = amoledText(Color(0xFF92400E)),
                                    fontSize = 13.sp,
                                    lineHeight = 21.sp,
                                    fontWeight = FontWeight.Medium
                                )
                            }
                        }
                    }
                }

                Spacer(Modifier.weight(1f))

                // ── Skip ──
                TextButton(
                    onClick = { dismissed = true },
                    colors = ButtonDefaults.textButtonColors(contentColor = MaterialTheme.colorScheme.onPrimary)
                ) {
                    Text(
                        if (isEnglish) "Skip" else "এড়িয়ে যান",
                        fontSize = 13.sp,
                        fontWeight = FontWeight.SemiBold
                    )
                }

                Spacer(Modifier.height(8.dp))

                // ── Auto-dismiss progress ──
                LinearProgressIndicator(
                    progress = { progress },
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(4.dp)
                        .clip(RoundedCornerShape(2.dp)),
                    color = MaterialTheme.colorScheme.onPrimary,
                    trackColor = MaterialTheme.colorScheme.onPrimary.copy(alpha = 0.25f)
                )
                Spacer(Modifier.height(12.dp))
            }
        }
    }

    // Report dismissal after the exit animation has played out.
    LaunchedEffect(dismissed) {
        if (dismissed) {
            delay(380)
            onDismiss()
        }
    }
}
