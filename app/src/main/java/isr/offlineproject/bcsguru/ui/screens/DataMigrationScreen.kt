package isr.offlineproject.bcsguru.ui.screens

import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.core.*
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.togetherWith
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.Text
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.scale
import androidx.compose.ui.draw.shadow
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import kotlinx.coroutines.delay
import isr.offlineproject.bcsguru.ui.theme.amoledAccent
import isr.offlineproject.bcsguru.ui.theme.amoledSurface
import isr.offlineproject.bcsguru.ui.theme.amoledText

private val BgTop = Color(0xFF064E3B)      // emerald-900
private val BgBottom = Color(0xFF047857)    // emerald-700
private val ProgressTrack = Color(0xFFA7F3D0)  // emerald-200
private val ProgressFill = Color(0xFFFCD34D)   // amber-400
private val AccentGold = Color(0xFFFBBF24)     // amber-400
private val White = Color(0xFFFFFFFF)
private val WhiteAlpha70 = Color(0xB3FFFFFF)

@Composable
fun DataMigrationScreen(progress: Float) {
    // Animations
    val infiniteTransition = rememberInfiniteTransition(label = "splash")
    
    val logoScale by infiniteTransition.animateFloat(
        initialValue = 0.95f,
        targetValue = 1.05f,
        animationSpec = infiniteRepeatable(
            animation = tween(1200, easing = FastOutSlowInEasing),
            repeatMode = RepeatMode.Reverse
        ),
        label = "logoPulse"
    )
    
    Box(
        modifier = Modifier
            .fillMaxSize()
            .background(
                Brush.verticalGradient(listOf(amoledSurface(BgTop), amoledSurface(BgBottom)))
            ),
        contentAlignment = Alignment.Center
    ) {
        Column(
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.Center,
            modifier = Modifier
                .fillMaxWidth()
                .padding(32.dp)
        ) {
            // Animated Logo
            Box(
                modifier = Modifier
                    .size(120.dp)
                    .scale(logoScale)
                    .shadow(12.dp, CircleShape)
                    .clip(CircleShape)
                    .background(Color.White.copy(alpha = 0.15f)),
                contentAlignment = Alignment.Center
            ) {
                // Use a simple letter-based logo since we don't have the icon reference type
                Text(
                    text = "B",
                    fontSize = 56.sp,
                    fontWeight = FontWeight.ExtraBold,
                    color = Color.White
                )
            }

            Spacer(Modifier.height(24.dp))

            // App Title
            Text(
                text = "BCS Guru",
                fontSize = 36.sp,
                fontWeight = FontWeight.ExtraBold,
                color = White
            )

            Spacer(Modifier.height(8.dp))

            Text(
                text = "আপনার সাফল্যের সাথী",
                fontSize = 16.sp,
                color = WhiteAlpha70
            )

            Spacer(Modifier.height(48.dp))

            // Animated Dots
            var dotPhase by remember { mutableIntStateOf(0) }
            LaunchedEffect(Unit) {
                while (true) {
                    delay(400)
                    dotPhase = (dotPhase + 1) % 4
                }
            }
            val dots = ".".repeat(dotPhase)

            Text(
                text = "প্রথমবারের জন্য ডাটা লোড হচ্ছে$dots",
                fontSize = 15.sp,
                color = WhiteAlpha70,
                textAlign = TextAlign.Center
            )

            Spacer(Modifier.height(20.dp))

            // Determinate Progress Bar
            Column(
                horizontalAlignment = Alignment.CenterHorizontally,
                modifier = Modifier.fillMaxWidth()
            ) {
                LinearProgressIndicator(
                    progress = { progress.coerceIn(0f, 1f) },
                    modifier = Modifier
                        .fillMaxWidth(0.7f)
                        .height(8.dp)
                        .clip(RoundedCornerShape(4.dp)),
                    color = amoledAccent(ProgressFill),
                    trackColor = amoledSurface(ProgressTrack).copy(alpha = 0.3f),
                    strokeCap = StrokeCap.Round
                )

                Spacer(Modifier.height(8.dp))

                Text(
                    text = "${(progress * 100).toInt()}%",
                    fontSize = 14.sp,
                    fontWeight = FontWeight.SemiBold,
                    color = amoledAccent(AccentGold)
                )
            }

            Spacer(Modifier.height(40.dp))

            // Rotating carousel of Bengali fun facts from LoadingScreen
            var factIndex by remember { mutableIntStateOf(0) }
            LaunchedEffect(Unit) {
                while (true) {
                    delay(5000)
                    factIndex = (factIndex + 1) % categorizedFacts.size
                }
            }
            val currentFact = categorizedFacts[factIndex]

            AnimatedContent(
                targetState = currentFact,
                transitionSpec = {
                    fadeIn(animationSpec = tween(600)) togetherWith fadeOut(animationSpec = tween(600))
                },
                label = "factRotation",
                modifier = Modifier.fillMaxWidth()
            ) { fact ->
                Column(
                    horizontalAlignment = Alignment.CenterHorizontally,
                    modifier = Modifier.fillMaxWidth()
                ) {
                    // Category badge
                    Text(
                        text = fact.category,
                        fontSize = 10.sp,
                        fontWeight = FontWeight.Bold,
                        color = amoledAccent(AccentGold),
                        textAlign = TextAlign.Center,
                        letterSpacing = 2.sp
                    )
                    Spacer(Modifier.height(6.dp))
                    // Fact text
                    Text(
                        text = fact.text,
                        fontSize = 13.sp,
                        color = White.copy(alpha = 0.65f),
                        textAlign = TextAlign.Center,
                        lineHeight = 20.sp,
                        maxLines = 3,
                        overflow = TextOverflow.Ellipsis
                    )
                }
            }

            // Page indicator dots
            Spacer(Modifier.height(8.dp))
            Row(
                horizontalArrangement = Arrangement.spacedBy(4.dp),
                modifier = Modifier.wrapContentSize()
            ) {
                val visibleFacts = categorizedFacts.take(10) // show at most 10 dots
                visibleFacts.forEachIndexed { index, _ ->
                    val isActive = index == factIndex % visibleFacts.size
                    Box(
                        modifier = Modifier
                            .size(if (isActive) 8.dp else 6.dp)
                            .clip(CircleShape)
                            .background(
                                if (isActive) amoledAccent(AccentGold)
                                else White.copy(alpha = 0.2f)
                            )
                    )
                }
            }
        }
    }
}
