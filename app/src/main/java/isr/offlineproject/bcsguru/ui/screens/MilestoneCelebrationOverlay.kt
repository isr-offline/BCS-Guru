package isr.offlineproject.bcsguru.ui.screens

import androidx.compose.animation.core.LinearEasing
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.tween
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.drawscope.rotate
import androidx.compose.ui.graphics.drawscope.translate
import androidx.compose.ui.graphics.drawscope.withTransform
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.window.Dialog
import androidx.compose.ui.window.DialogProperties
import isr.offlineproject.bcsguru.model.MilestoneCelebration
import isr.offlineproject.bcsguru.service.StudyPlanEngine
import isr.offlineproject.bcsguru.ui.theme.t
import isr.offlineproject.bcsguru.viewmodel.QuestionViewModel
import kotlin.math.PI
import kotlin.math.sin
import kotlin.random.Random

// ─────────────────────────── Overlay ───────────────────────────

/**
 * Renders the milestone celebration on top of ANY screen. Observed from the
 * ViewModel state so it survives navigation — when the user hits a 7/30/60/100
 * day plan-streak milestone, confetti rains and the XP breakdown shows until
 * dismissed.
 */
@Composable
fun MilestoneCelebrationOverlay(viewModel: QuestionViewModel) {
    val uiState by viewModel.uiState.collectAsState()
    val celebration = uiState.milestoneCelebration
    if (celebration != null) {
        // Days now auto-complete (see autoCompleteTodayIfEligible), so there is
        // nothing manual to undo — a reverted day would just re-complete on the
        // next refresh. The dialog is purely celebratory.
        MilestoneCelebrationDialog(
            celebration = celebration,
            onDismiss = { viewModel.dismissMilestoneCelebration() }
        )
    }
}

// ─────────────────────── Confetti animation ───────────────────────

private val CONFETTI_COLORS = listOf(
    Color(0xFFFBBF24), // gold
    Color(0xFFF472B6), // pink
    Color(0xFFA78BFA), // violet
    Color(0xFF34D399), // emerald
    Color(0xFF60A5FA), // blue
    Color(0xFFFB7185), // rose
    Color(0xFFFDE047)  // lemon
)

private class ConfettiPiece(
    val x: Float,       // start position across the width (0..1)
    val phase: Float,   // vertical offset so pieces are spread out (0..1)
    val speed: Float,   // fall-speed multiplier
    val size: Float,    // piece length in px
    val color: Color,
    val swayAmp: Float, // horizontal sway amplitude in px
    val swayFreq: Float,
    val spin: Float     // rotation direction + speed
)

private fun makeConfetti(count: Int): List<ConfettiPiece> {
    val rnd = Random(System.currentTimeMillis())
    return List(count) {
        ConfettiPiece(
            x = rnd.nextFloat(),
            phase = rnd.nextFloat(),
            speed = 0.65f + rnd.nextFloat() * 0.7f,
            size = 7f + rnd.nextFloat() * 9f,
            color = CONFETTI_COLORS[rnd.nextInt(CONFETTI_COLORS.size)],
            swayAmp = 12f + rnd.nextFloat() * 34f,
            swayFreq = 1f + rnd.nextFloat() * 3f,
            spin = (0.5f + rnd.nextFloat()) * (if (rnd.nextBoolean()) 1f else -1f)
        )
    }
}

/**
 * Lightweight falling-confetti canvas. Pure draw-scope animation (single
 * infinite transition) — no per-frame recomposition, cheap enough to run for
 * the whole celebration.
 */
@Composable
fun ConfettiRain(modifier: Modifier = Modifier) {
    val pieces = remember { makeConfetti(72) }
    val transition = rememberInfiniteTransition(label = "confetti")
    val progress by transition.animateFloat(
        initialValue = 0f,
        targetValue = 1f,
        animationSpec = infiniteRepeatable(tween(3400, easing = LinearEasing), RepeatMode.Restart),
        label = "confettiProgress"
    )
    Canvas(modifier = modifier) {
        val w = size.width
        val h = size.height
        pieces.forEach { p ->
            // Each piece runs its own vertical loop; the phase offset spreads
            // them across the whole screen so it looks like steady rain.
            val t = (progress * p.speed + p.phase) % 1f
            val y = t * h
            val x = p.x * w + sin(t * p.swayFreq * 2f * PI.toFloat()) * p.swayAmp
            withTransform({
                translate(left = x, top = y)
                rotate(degrees = t * 360f * p.spin)
            }) {
                drawRect(
                    color = p.color,
                    topLeft = Offset(-p.size / 2f, -p.size / 2f),
                    size = Size(p.size, p.size * 0.6f)
                )
            }
        }
    }
}

// ───────────────────────── Celebration dialog ─────────────────────────

@Composable
fun MilestoneCelebrationDialog(
    celebration: MilestoneCelebration,
    onDismiss: () -> Unit
) {
    Dialog(
        onDismissRequest = onDismiss,
        properties = DialogProperties(usePlatformDefaultWidth = false)
    ) {
        Box(
            modifier = Modifier
                .fillMaxSize()
                .background(
                    Brush.verticalGradient(
                        listOf(Color(0xFF312E81), Color(0xFF6D28D9), Color(0xFF8B5CF6))
                    )
                )
        ) {
            ConfettiRain(Modifier.fillMaxSize())

            Column(
                modifier = Modifier
                    .fillMaxSize()
                    .padding(horizontal = 28.dp),
                horizontalAlignment = Alignment.CenterHorizontally,
                verticalArrangement = Arrangement.Center
            ) {
                // Trophy
                Box(
                    modifier = Modifier
                        .size(96.dp)
                        .background(Color.White.copy(alpha = 0.14f), CircleShape),
                    contentAlignment = Alignment.Center
                ) {
                    Text("🏆", fontSize = 52.sp)
                }
                Spacer(Modifier.height(20.dp))
                Text(
                    t("মাইলস্টোন!"),
                    color = Color.White.copy(alpha = 0.85f),
                    fontSize = 15.sp,
                    fontWeight = FontWeight.SemiBold,
                    letterSpacing = 3.sp
                )
                Spacer(Modifier.height(6.dp))
                Text(
                    StudyPlanEngine.bn(celebration.milestoneDay),
                    color = Color.White,
                    fontSize = 88.sp,
                    fontWeight = FontWeight.Black
                )
                Text(
                    when (celebration.type) {
                        isr.offlineproject.bcsguru.model.MilestoneType.QUESTION_TARGET -> t("প্রশ্ন-সমাধান স্ট্রিক!")
                        isr.offlineproject.bcsguru.model.MilestoneType.XP_TASK ->
                            t(celebration.milestoneLabel.ifBlank { t("টাস্ক মাইলস্টোন!") })
                        else -> t("দিনের স্ট্রিক!")
                    },
                    color = Color.White,
                    fontSize = 26.sp,
                    fontWeight = FontWeight.ExtraBold
                )
                Spacer(Modifier.height(6.dp))
                if (celebration.milestoneLabel.isNotBlank()) {
                    Text(
                        t(celebration.milestoneLabel),
                        color = Color(0xFFFDE68A),
                        fontSize = 17.sp,
                        fontWeight = FontWeight.Bold
                    )
                }
                Spacer(Modifier.height(28.dp))

                // XP breakdown card
                Card(
                    modifier = Modifier.fillMaxWidth(),
                    shape = RoundedCornerShape(22.dp),
                    colors = CardDefaults.cardColors(containerColor = Color.White),
                    elevation = CardDefaults.cardElevation(8.dp)
                ) {
                    Column(
                        Modifier.padding(20.dp),
                        verticalArrangement = Arrangement.spacedBy(12.dp)
                    ) {
                        if (celebration.baseXp > 0) {
                            XpBreakdownRow(
                                label = t("দিন সম্পন্ন"),
                                sub = t("প্রতিদিনের ভিত্তি XP"),
                                xp = celebration.baseXp
                            )
                        }
                        XpBreakdownRow(
                            label = t(celebration.milestoneLabel.ifBlank { t("মাইলস্টোন বোনাস") }),
                            sub = t("মাইলস্টোন বোনাস"),
                            xp = celebration.milestoneXp,
                            highlight = true
                        )
                        HorizontalDivider(color = Color(0xFFE2E8F0))
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Column(Modifier.weight(1f)) {
                                Text(
                                    t("মোট"),
                                    fontSize = 14.sp,
                                    color = Color(0xFF64748B),
                                    fontWeight = FontWeight.SemiBold
                                )
                                if (celebration.bestStreak > 0) {
                                    Text(
                                        "${t("সেরা স্ট্রিক")}: ${StudyPlanEngine.bn(celebration.bestStreak)} ${t("দিন")}",
                                        fontSize = 12.sp,
                                        color = Color(0xFF94A3B8)
                                    )
                                }
                            }
                            Text(
                                "+${StudyPlanEngine.bn(celebration.baseXp + celebration.milestoneXp)} XP",
                                fontSize = 26.sp,
                                fontWeight = FontWeight.Black,
                                color = Color(0xFF7C3AED)
                            )
                        }
                    }
                }

                Spacer(Modifier.height(28.dp))
                Button(
                    onClick = onDismiss,
                    shape = RoundedCornerShape(16.dp),
                    colors = ButtonDefaults.buttonColors(containerColor = Color(0xFFFBBF24)),
                    contentPadding = PaddingValues(horizontal = 36.dp, vertical = 14.dp)
                ) {
                    Text(
                        t("চালিয়ে যান") + " 🎉",
                        color = Color(0xFF451A03),
                        fontSize = 16.sp,
                        fontWeight = FontWeight.ExtraBold
                    )
                }
            }
        }
    }
}

@Composable
private fun XpBreakdownRow(label: String, sub: String, xp: Int, highlight: Boolean = false) {
    Row(Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically) {
        Column(Modifier.weight(1f)) {
            Text(label, fontSize = 14.sp, fontWeight = FontWeight.Bold, color = Color(0xFF1E293B))
            Text(sub, fontSize = 12.sp, color = Color(0xFF94A3B8))
        }
        if (highlight) {
            Box(
                Modifier
                    .background(Color(0xFFFEF3C7), RoundedCornerShape(8.dp))
                    .padding(horizontal = 8.dp, vertical = 3.dp)
            ) {
                Text(
                    "+${StudyPlanEngine.bn(xp)} XP",
                    color = Color(0xFFB45309),
                    fontSize = 14.sp,
                    fontWeight = FontWeight.Black
                )
            }
        } else {
            Text(
                "+${StudyPlanEngine.bn(xp)} XP",
                color = Color(0xFF059669),
                fontSize = 14.sp,
                fontWeight = FontWeight.Bold
            )
        }
    }
}
