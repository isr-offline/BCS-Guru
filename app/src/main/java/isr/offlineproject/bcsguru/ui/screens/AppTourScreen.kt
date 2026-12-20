package isr.offlineproject.bcsguru.ui.screens

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.core.*
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.slideInVertically
import androidx.compose.animation.slideOutVertically
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.*
import androidx.compose.material.icons.automirrored.filled.*
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.scale
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import isr.offlineproject.bcsguru.ui.theme.amoledAccent
import isr.offlineproject.bcsguru.ui.theme.amoledSurface
import isr.offlineproject.bcsguru.ui.theme.amoledText

data class TourStep(
    val icon: ImageVector,
    val title: String,
    val description: String
)

val tourSteps = listOf(
    TourStep(
        icon = Icons.Default.Search,
        title = "দ্রুত খোঁজ",
        description = "যেকোনো বিষয় বা প্রশ্ন সার্চ করে খুঁজে বের করুন। বিষয়, টপিক বা কীওয়ার্ড দিয়ে খুঁজুন।"
    ),
    TourStep(
        icon = Icons.Default.BarChart,
        title = "প্রস্তুতি ট্র্যাকার",
        description = "আপনার অগ্রগতি, যথার্থতা, স্ট্রিক ও এক্সপি এখানে দেখুন। লক্ষ্য পূরণের পথে এগিয়ে যান।"
    ),
    TourStep(
        icon = Icons.Default.School,
        title = "পড়াশোনা শুরু করুন",
        description = "রিয়েল বিসিএস, লাইভ টেস্ট, মডেল টেস্ট ও স্মার্ট স্টাডি—নিজের মতো করে অনুশীলন করুন।"
    ),
    TourStep(
        icon = Icons.Default.Healing,
        title = "ডেইলি ডোজ",
        description = "প্রতিদিন নতুন নতুন তথ্য, বানান, শব্দার্থ ও টিপস জেনে রাখুন। প্রতিদিন শিখুন নতুন কিছু!"
    ),
    TourStep(
        icon = Icons.Default.Public,
        title = "ইতিহাস ও যুদ্ধ-চুক্তি",
        description = "ইতিহাসের পাতা, যুদ্ধ, চুক্তি ও সম্মেলন—বিসিএস ও চাকরির পরীক্ষার জন্য অত্যন্ত গুরুত্বপূর্ণ।"
    ),
    TourStep(
        icon = Icons.Default.Groups,
        title = "সংস্থা ও সরঞ্জাম",
        description = "দেশীয় ও আন্তর্জাতিক সংগঠন, সামরিক সরঞ্জাম ও বিজ্ঞান প্রযুক্তি—প্রয়োজনীয় তথ্য।"
    ),
    TourStep(
        icon = Icons.AutoMirrored.Filled.CompareArrows,
        title = "পার্থক্য ও পূর্ণরূপ",
        description = "বিভ্রান্তিকর শব্দের পার্থক্য ও গুরুত্বপূর্ণ পূর্ণরূপ জেনে নিন। বিসিএসে কমন আসে।"
    ),
    TourStep(
        icon = Icons.Default.Lightbulb,
        title = "তুমি কি জানো?",
        description = "মজার তথ্য, সাহিত্যিক, সাহিত্যকর্ম, গণিত শর্টকাট ও শব্দ শিখি—জ্ঞানের ভাণ্ডার বাড়ান।"
    ),
    TourStep(
        icon = Icons.AutoMirrored.Filled.MenuBook,
        title = "ব্যাকরণ ও ভাষা",
        description = "বাংলা ও ইংরেজি ব্যাকরণের কৌশল, শব্দার্থ ও ভাষা শিক্ষা—পরীক্ষায় গুরুত্বপূর্ণ।"
    ),
    TourStep(
        icon = Icons.Default.Explore,
        title = "প্রয়োজনীয় তথ্য",
        description = "লিডারবোর্ড, পরিসংখ্যান, মানচিত্র, চাকরির সার্কুলার ও পিডিএফ জেনারেটর—সবকিছু এক জায়গায়।"
    ),
    TourStep(
        icon = Icons.Default.AutoStories,
        title = "সিলেবাস ও ব্যাংক",
        description = "নিচের মেনু থেকে সিলেবাস, প্রশ্ন ব্যাংক ও ট্র্যাকারে যান। সবকিছু এক জায়গায়।"
    ),
    TourStep(
        icon = Icons.Default.Person,
        title = "প্রোফাইল সেটআপ",
        description = "আপনার নাম, প্রোফাইল ছবি ও লক্ষ্য নির্ধারণ করুন। পরবর্তী স্ক্রিনে গিয়ে এখনই সেট করুন বা সরাসরি শুরু করুন।"
    )
)

@Composable
fun AppTourOverlay(
    onDismiss: () -> Unit,
    onEditProfile: (() -> Unit)? = null
) {
    var currentStep by remember { mutableStateOf(0) }
    val totalSteps = tourSteps.size

    // Background fade-in
    val bgAlpha by animateFloatAsState(
        targetValue = 1f,
        animationSpec = tween(400),
        label = "bgFade"
    )

    // Pulse animation for decorative circles
    val infiniteTransition = rememberInfiniteTransition(label = "pulse")
    val pulseScale by infiniteTransition.animateFloat(
        initialValue = 1f,
        targetValue = 1.08f,
        animationSpec = infiniteRepeatable(
            animation = tween(1200, easing = EaseInOutCubic),
            repeatMode = RepeatMode.Reverse
        ),
        label = "pulse"
    )

    Box(
        modifier = Modifier
            .fillMaxSize()
            .graphicsLayer(alpha = bgAlpha)
            .background(Color.Black.copy(alpha = 0.65f))
            .clickable(
                indication = null,
                interactionSource = remember { MutableInteractionSource() }
            ) {
                if (currentStep < totalSteps - 1) {
                    currentStep++
                } else {
                    onDismiss()
                }
            }
    ) {
        // Decorative animated circle (top area)
        Box(
            modifier = Modifier
                .size(200.dp)
                .graphicsLayer(alpha = 0.15f * pulseScale)
                .align(Alignment.TopCenter)
                .offset(y = (-60).dp)
                .background(amoledAccent(Color(0xFF8B5CF6)).copy(alpha = 0.3f), CircleShape)
        )

        // Tooltip card area — centered vertically with padding
        Box(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 32.dp)
                .align(Alignment.Center),
            contentAlignment = Alignment.Center
        ) {
            // Use key(currentStep) to force remount on step change,
            // triggering AnimatedVisibility enter/exit each time
            key(currentStep) {
                AnimatedVisibility(
                    visible = true,
                    enter = slideInVertically(
                        initialOffsetY = { it / 3 },
                        animationSpec = tween(350)
                    ) + fadeIn(animationSpec = tween(300)),
                    exit = slideOutVertically(
                        targetOffsetY = { -it / 3 },
                        animationSpec = tween(250)
                    ) + fadeOut(animationSpec = tween(200))
                ) {
                    TourCard(
                        step = tourSteps[currentStep],
                        stepIndex = currentStep,
                        totalSteps = totalSteps,
                        onNext = {
                            if (currentStep < totalSteps - 1) {
                                currentStep++
                            } else {
                                onDismiss()
                            }
                        },
                        onEditProfile = onEditProfile
                    )
                }
            }
        }
    }
}

@Composable
private fun TourCard(
    step: TourStep,
    stepIndex: Int,
    totalSteps: Int,
    onNext: () -> Unit,
    onEditProfile: (() -> Unit)? = null
) {
    Card(
        modifier = Modifier.widthIn(max = 320.dp),
        shape = RoundedCornerShape(28.dp),
        colors = CardDefaults.cardColors(
            containerColor = amoledSurface(Color.White),
            contentColor = Color(0xFF1E293B)
        ),
        elevation = CardDefaults.cardElevation(12.dp)
    ) {
        Column(
            modifier = Modifier.padding(24.dp),
            horizontalAlignment = Alignment.CenterHorizontally
        ) {
            // Icon circle with gradient
            Box(
                modifier = Modifier
                    .size(64.dp)
                    .background(
                        Brush.linearGradient(
                            listOf(amoledAccent(Color(0xFF6366F1)), amoledAccent(Color(0xFF8B5CF6)))
                        ),
                        CircleShape
                    ),
                contentAlignment = Alignment.Center
            ) {
                Icon(
                    step.icon,
                    contentDescription = null,
                    tint = Color.White,
                    modifier = Modifier.size(32.dp)
                )
            }

            Spacer(Modifier.height(20.dp))

            // Step number label
            Text(
                "ধাপ ${stepIndex + 1} / $totalSteps",
                fontSize = 12.sp,
                fontWeight = FontWeight.Bold,
                color = amoledText(Color(0xFF8B5CF6)),
                letterSpacing = 1.sp
            )

            Spacer(Modifier.height(8.dp))

            // Title
            Text(
                step.title,
                fontSize = 22.sp,
                fontWeight = FontWeight.Black,
                color = amoledText(Color(0xFF1E293B)),
                textAlign = TextAlign.Center
            )

            Spacer(Modifier.height(8.dp))

            // Description
            Text(
                step.description,
                fontSize = 14.sp,
                color = Color(0xFF64748B),
                textAlign = TextAlign.Center,
                lineHeight = 20.sp
            )

            Spacer(Modifier.height(24.dp))

            // Step Indicators + Button
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween
            ) {
                // Dot indicators
                Row(
                    horizontalArrangement = Arrangement.spacedBy(6.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    repeat(totalSteps) { i ->
                        Box(
                            modifier = Modifier
                                .size(if (i == stepIndex) 10.dp else 7.dp)
                                .clip(CircleShape)
                                .background(
                                    if (i == stepIndex) amoledAccent(Color(0xFF6366F1))
                                    else amoledSurface(Color(0xFFCBD5E1))
                                )
                        )
                    }
                }

                // Next / Done buttons
                if (stepIndex == totalSteps - 1 && onEditProfile != null) {
                    // Last step: two icon-only buttons — cross to skip, tick to setup profile
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(10.dp)
                    ) {
                        // Skip/Dismiss — Cross icon
                        OutlinedButton(
                            onClick = onNext,
                            modifier = Modifier.weight(1f).height(56.dp),
                            shape = RoundedCornerShape(16.dp),
                            border = androidx.compose.foundation.BorderStroke(1.5.dp, amoledAccent(Color(0xFFE11D48)).copy(0.4f))
                        ) {
                            Icon(
                                Icons.Default.Close,
                                contentDescription = "বাদ দিন",
                                tint = amoledText(Color(0xFFE11D48)), modifier =  Modifier.size(24.dp)
                            )
                        }
                        // Edit Profile — Tick icon
                        Button(
                            onClick = { onEditProfile() },
                            modifier = Modifier.weight(1f).height(56.dp),
                            shape = RoundedCornerShape(16.dp),
                            colors = ButtonDefaults.buttonColors(
                                containerColor = amoledAccent(Color(0xFF10B981))
                            )
                        ) {
                            Icon(
                                Icons.Default.Check,
                                contentDescription = "সেট করুন",
                                tint = Color.White,
                                modifier = Modifier.size(28.dp)
                            )
                        }
                    }
                } else {
                    Surface(
                        onClick = onNext,
                        shape = RoundedCornerShape(16.dp),
                        color = Color.Transparent,
                        modifier = Modifier.wrapContentSize()
                    ) {
                        Box(
                            modifier = Modifier
                                .background(
                                    Brush.linearGradient(
                                        listOf(amoledAccent(Color(0xFF6366F1)), amoledAccent(Color(0xFF8B5CF6)))
                                    ),
                                    RoundedCornerShape(16.dp)
                                )
                                .padding(horizontal = 20.dp, vertical = 12.dp),
                            contentAlignment = Alignment.Center
                        ) {
                            Text(
                                if (stepIndex < totalSteps - 1) "পরবর্তী →" else "শুরু করুন!",
                                color = Color.White,
                                fontWeight = FontWeight.Bold,
                                fontSize = 14.sp
                            )
                        }
                    }
                }
            }
        }
    }
}
