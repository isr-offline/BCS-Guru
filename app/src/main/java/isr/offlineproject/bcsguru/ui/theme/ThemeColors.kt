package isr.offlineproject.bcsguru.ui.theme

import androidx.compose.material3.ColorScheme
import androidx.compose.material3.darkColorScheme
import androidx.compose.material3.lightColorScheme
import androidx.compose.ui.graphics.Color
import kotlin.math.abs

/**
 * Self-contained Material 3-style theme engine — no external library required.
 *
 * Turns any seed color into a full tonal [ColorScheme] (primary / containers /
 * neutrals) using HSL lightness mapping that mirrors Material 3's tonal palette
 * structure (tone 40 primary, tone 90 containers, tone 98 background in light
 * mode; tone 80 primary, tone 30 containers, tone 6 background in dark mode).
 *
 * This gives non-Material-You devices the ability to pick an accent color and
 * get a coherent Material theme, exactly like `dynamicLightColorScheme` does on
 * Android 12+ — but offline and for any API level.
 */

/** A selectable theme color option in Settings. [seed] is null for "Auto". */
data class ThemeColorOption(
    val key: String,
    val seed: Color?,
    val label: String,
    val labelBangla: String
)

/** Preset theme colors. "auto" keeps the default (dynamic Material You / green fallback). */
val themeColorOptions: List<ThemeColorOption> = listOf(
    ThemeColorOption("auto", null, "Auto (Material You)", "স্বয়ংক্রিয় (Material You)"),
    ThemeColorOption("#16A34A", Color(0xFF16A34A), "Green", "সবুজ"),
    ThemeColorOption("#10B981", Color(0xFF10B981), "Emerald", "পান্না"),
    ThemeColorOption("#2563EB", Color(0xFF2563EB), "Blue", "নীল"),
    ThemeColorOption("#6366F1", Color(0xFF6366F1), "Indigo", "নীলবেগুনি"),
    ThemeColorOption("#7C3AED", Color(0xFF7C3AED), "Purple", "বেগুনি"),
    ThemeColorOption("#DB2777", Color(0xFFDB2777), "Pink", "গোলাপি"),
    ThemeColorOption("#DC2626", Color(0xFFDC2626), "Red", "লাল"),
    ThemeColorOption("#EA580C", Color(0xFFEA580C), "Orange", "কমলা"),
    ThemeColorOption("#D97706", Color(0xFFD97706), "Amber", "সোনালি"),
    ThemeColorOption("#0D9488", Color(0xFF0D9488), "Teal", "ফিরোজা"),
    ThemeColorOption("#0891B2", Color(0xFF0891B2), "Cyan", "আকাশি")
)

/** Human label for a saved accent key ("auto", a preset key, or a custom hex). */
fun themeColorLabel(key: String?, isEnglish: Boolean): String {
    val k = key?.takeIf { it.isNotBlank() } ?: "auto"
    if (k == "auto") {
        return if (isEnglish) "Auto (Material You)" else "স্বয়ংক্রিয় (Material You)"
    }
    themeColorOptions.firstOrNull { it.key == k }?.let { option ->
        return if (isEnglish) option.label else option.labelBangla
    }
    return k // custom hex color
}

/** Parse a "#RRGGBB" / "#AARRGGBB" string into a [Color], or null if invalid. */
fun parseAccentColor(value: String?): Color? {
    if (value.isNullOrBlank() || value == "auto") return null
    return try {
        Color(android.graphics.Color.parseColor(value))
    } catch (e: Exception) {
        null
    }
}

private data class Hsl(val hue: Float, val sat: Float, val light: Float)

private fun Color.toHsl(): Hsl {
    val r = red; val g = green; val b = blue
    val max = maxOf(r, g, b)
    val min = minOf(r, g, b)
    val l = (max + min) / 2f
    val d = max - min
    val s = if (d == 0f) 0f else d / (1f - abs(2f * l - 1f))
    var h = when {
        d == 0f -> 0f
        max == r -> 60f * (((g - b) / d) % 6f)
        max == g -> 60f * (((b - r) / d) + 2f)
        else -> 60f * (((r - g) / d) + 4f)
    }
    if (h < 0f) h += 360f
    return Hsl(h, s, l)
}

private fun hslColor(hue: Float, sat: Float, light: Float): Color {
    val c = (1f - abs(2f * light - 1f)) * sat
    val x = c * (1f - abs(((hue / 60f) % 2f) - 1f))
    val m = light - c / 2f
    val (r, g, b) = when {
        hue < 60f -> Triple(c, x, 0f)
        hue < 120f -> Triple(x, c, 0f)
        hue < 180f -> Triple(0f, c, x)
        hue < 240f -> Triple(0f, x, c)
        hue < 300f -> Triple(x, 0f, c)
        else -> Triple(c, 0f, x)
    }
    return Color(
        (r + m).coerceIn(0f, 1f),
        (g + m).coerceIn(0f, 1f),
        (b + m).coerceIn(0f, 1f)
    )
}

/** Build a Material 3-style tonal scheme from a [seed] color for light or dark theme. */
fun buildCustomColorScheme(seed: Color, darkTheme: Boolean): ColorScheme {
    val hsl = seed.toHsl()
    val h = hsl.hue
    val s = hsl.sat

    // satMul scales the seed's saturation (containers & neutrals are calmer),
    // tone is the target lightness (Material tonal tone / 100), hueShift rotates
    // the hue for tertiary colors.
    fun tonal(satMul: Float, tone: Float, hueShift: Float = 0f): Color {
        val hue = ((h + hueShift) % 360f + 360f) % 360f
        return hslColor(hue, (s * satMul).coerceIn(0f, 1f), tone.coerceIn(0f, 1f))
    }

    return if (!darkTheme) {
        lightColorScheme(
            primary = tonal(1.0f, 0.40f),
            onPrimary = tonal(0.20f, 0.97f),
            primaryContainer = tonal(0.90f, 0.90f),
            onPrimaryContainer = tonal(1.0f, 0.10f),
            secondary = tonal(0.40f, 0.40f),
            onSecondary = tonal(0.15f, 0.97f),
            secondaryContainer = tonal(0.35f, 0.90f),
            onSecondaryContainer = tonal(0.50f, 0.10f),
            tertiary = tonal(0.70f, 0.40f, hueShift = 60f),
            onTertiary = tonal(0.15f, 0.97f, hueShift = 60f),
            tertiaryContainer = tonal(0.60f, 0.90f, hueShift = 60f),
            onTertiaryContainer = tonal(0.70f, 0.10f, hueShift = 60f),
            error = Color(0xFFB3261E),
            onError = Color(0xFFFFFFFF),
            errorContainer = Color(0xFFF9DEDC),
            onErrorContainer = Color(0xFF410E0B),
            background = tonal(0.03f, 0.98f),
            onBackground = tonal(0.05f, 0.10f),
            surface = tonal(0.03f, 0.98f),
            onSurface = tonal(0.05f, 0.10f),
            surfaceVariant = tonal(0.05f, 0.90f),
            onSurfaceVariant = tonal(0.05f, 0.30f),
            outline = tonal(0.05f, 0.50f),
            outlineVariant = tonal(0.04f, 0.80f),
            surfaceContainerLowest = tonal(0.03f, 1.0f),
            surfaceContainerLow = tonal(0.03f, 0.96f),
            surfaceContainer = tonal(0.03f, 0.94f),
            surfaceContainerHigh = tonal(0.03f, 0.92f),
            surfaceContainerHighest = tonal(0.03f, 0.90f),
            inverseSurface = tonal(0.05f, 0.10f),
            inverseOnSurface = tonal(0.03f, 0.98f),
            inversePrimary = tonal(1.0f, 0.80f),
            surfaceTint = tonal(1.0f, 0.40f),
            scrim = Color.Black
        )
    } else {
        darkColorScheme(
            primary = tonal(1.0f, 0.80f),
            onPrimary = tonal(0.50f, 0.20f),
            primaryContainer = tonal(0.90f, 0.30f),
            onPrimaryContainer = tonal(1.0f, 0.90f),
            secondary = tonal(0.40f, 0.80f),
            onSecondary = tonal(0.50f, 0.20f),
            secondaryContainer = tonal(0.35f, 0.30f),
            onSecondaryContainer = tonal(0.50f, 0.90f),
            tertiary = tonal(0.70f, 0.80f, hueShift = 60f),
            onTertiary = tonal(0.50f, 0.20f, hueShift = 60f),
            tertiaryContainer = tonal(0.60f, 0.30f, hueShift = 60f),
            onTertiaryContainer = tonal(0.70f, 0.90f, hueShift = 60f),
            error = Color(0xFFF2B8B5),
            onError = Color(0xFF601410),
            errorContainer = Color(0xFF8C1D18),
            onErrorContainer = Color(0xFFF9DEDC),
            background = tonal(0.03f, 0.06f),
            onBackground = tonal(0.05f, 0.90f),
            surface = tonal(0.03f, 0.06f),
            onSurface = tonal(0.05f, 0.90f),
            surfaceVariant = tonal(0.05f, 0.30f),
            onSurfaceVariant = tonal(0.05f, 0.80f),
            outline = tonal(0.05f, 0.60f),
            outlineVariant = tonal(0.04f, 0.30f),
            surfaceContainerLowest = tonal(0.03f, 0.04f),
            surfaceContainerLow = tonal(0.03f, 0.10f),
            surfaceContainer = tonal(0.03f, 0.12f),
            surfaceContainerHigh = tonal(0.03f, 0.17f),
            surfaceContainerHighest = tonal(0.03f, 0.22f),
            inverseSurface = tonal(0.05f, 0.90f),
            inverseOnSurface = tonal(0.03f, 0.06f),
            inversePrimary = tonal(1.0f, 0.40f),
            surfaceTint = tonal(1.0f, 0.80f),
            scrim = Color.Black
        )
    }
}
