package isr.offlineproject.bcsguru.ui.theme

import androidx.compose.material3.Typography
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.sp

/**
 * Builds the Material typography with the given [fontFamily] and [fontScale] so the
 * user-selected Unicode font and font size (from Settings) apply app-wide.
 *
 * Every Material style (display → label) is scaled by [fontScale], so all text that
 * uses `MaterialTheme.typography.*` grows/shrinks with the setting.
 */
fun appTypography(
    fontFamily: FontFamily,
    fontScale: Float = 1f
): Typography {
    val f = fontScale.coerceIn(0.5f, 2f)
    return Typography(
        displayLarge = TextStyle(fontFamily = fontFamily, fontWeight = FontWeight.Light, fontSize = (57 * f).sp, lineHeight = (64 * f).sp, letterSpacing = (-0.25 * f).sp),
        displayMedium = TextStyle(fontFamily = fontFamily, fontWeight = FontWeight.Light, fontSize = (45 * f).sp, lineHeight = (52 * f).sp, letterSpacing = 0.sp),
        displaySmall = TextStyle(fontFamily = fontFamily, fontWeight = FontWeight.Normal, fontSize = (36 * f).sp, lineHeight = (44 * f).sp, letterSpacing = 0.sp),
        headlineLarge = TextStyle(fontFamily = fontFamily, fontWeight = FontWeight.Normal, fontSize = (32 * f).sp, lineHeight = (40 * f).sp, letterSpacing = 0.sp),
        headlineMedium = TextStyle(fontFamily = fontFamily, fontWeight = FontWeight.Normal, fontSize = (28 * f).sp, lineHeight = (36 * f).sp, letterSpacing = 0.sp),
        headlineSmall = TextStyle(fontFamily = fontFamily, fontWeight = FontWeight.Normal, fontSize = (24 * f).sp, lineHeight = (32 * f).sp, letterSpacing = 0.sp),
        titleLarge = TextStyle(fontFamily = fontFamily, fontWeight = FontWeight.Bold, fontSize = (22 * f).sp, lineHeight = (28 * f).sp, letterSpacing = 0.sp),
        titleMedium = TextStyle(fontFamily = fontFamily, fontWeight = FontWeight.Medium, fontSize = (16 * f).sp, lineHeight = (24 * f).sp, letterSpacing = (0.15 * f).sp),
        titleSmall = TextStyle(fontFamily = fontFamily, fontWeight = FontWeight.Medium, fontSize = (14 * f).sp, lineHeight = (20 * f).sp, letterSpacing = (0.1 * f).sp),
        bodyLarge = TextStyle(fontFamily = fontFamily, fontWeight = FontWeight.Normal, fontSize = (16 * f).sp, lineHeight = (24 * f).sp, letterSpacing = (0.5 * f).sp),
        bodyMedium = TextStyle(fontFamily = fontFamily, fontWeight = FontWeight.Normal, fontSize = (14 * f).sp, lineHeight = (20 * f).sp, letterSpacing = (0.25 * f).sp),
        bodySmall = TextStyle(fontFamily = fontFamily, fontWeight = FontWeight.Normal, fontSize = (12 * f).sp, lineHeight = (16 * f).sp, letterSpacing = (0.4 * f).sp),
        labelLarge = TextStyle(fontFamily = fontFamily, fontWeight = FontWeight.Medium, fontSize = (14 * f).sp, lineHeight = (20 * f).sp, letterSpacing = (0.1 * f).sp),
        labelMedium = TextStyle(fontFamily = fontFamily, fontWeight = FontWeight.Medium, fontSize = (12 * f).sp, lineHeight = (16 * f).sp, letterSpacing = (0.5 * f).sp),
        labelSmall = TextStyle(fontFamily = fontFamily, fontWeight = FontWeight.Medium, fontSize = (11 * f).sp, lineHeight = (16 * f).sp, letterSpacing = (0.5 * f).sp)
    )
}
