package isr.offlineproject.bcsguru.ui.theme

import androidx.compose.material3.MaterialTheme
import androidx.compose.runtime.Composable
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.luminance

/**
 * True when the active theme paints a dark background — either the regular
 * dark theme or the pure-black AMOLED theme. Any background with luminance
 * below 0.5 counts as dark, so readability helpers fire in BOTH dark themes.
 */
@Composable
fun isDarkTheme(): Boolean = MaterialTheme.colorScheme.background.luminance() < 0.5f

/**
 * True when the pure-black monochrome AMOLED theme is active.
 *
 * Detected by the same exact-equality check used in LoadingScreen: only the
 * AMOLED scheme paints its background pure black (#000000). The regular dark
 * theme, dynamic color, and custom seed schemes all use non-black dark
 * backgrounds, so this can't misfire.
 */
@Composable
fun isAmoled(): Boolean = MaterialTheme.colorScheme.background == Color.Black

/**
 * Resolves a hardcoded accent color (gold / green / indigo / red / blue ...)
 * for the pure-black monochrome AMOLED theme.
 *
 * - AMOLED: fully monochrome — the color's relative luminance is mapped to a
 *   continuous gray (pure gray = luminance), preserving the contrast hierarchy
 *   while removing every hue, matching the "totally monochrome" promise.
 * - Everywhere else (light theme AND regular dark theme) the hue is kept
 *   unchanged: these accents are used both as foreground (icons, labels) and
 *   as backgrounds (buttons, chips, chart bars), so altering them in the
 *   regular dark theme would wash out button backgrounds and break the
 *   white-text-on-color contrast that already works there.
 *
 * Text readability in the regular dark theme is handled by [amoledText].
 */
@Composable
fun amoledAccent(color: Color): Color {
    if (!isAmoled()) return color
    val g = color.luminance().coerceIn(0.12f, 1f)
    return Color(g, g, g)
}

/**
 * Resolves a hardcoded light surface / container color (white cards, light-tint
 * backgrounds) to a dark surface in any dark theme, so white cards don't glow
 * against the dark background.
 *
 * - AMOLED: fixed #0F0F0F (matches the AMOLED surface containers).
 * - Regular dark theme: the theme's own surface container, so cards sit nicely
 *   above the regular dark background.
 *
 * Outside dark mode this returns [color] unchanged.
 */
@Composable
fun amoledSurface(color: Color): Color {
    if (!isDarkTheme()) return color
    if (isAmoled()) return Color(0xFF0F0F0F)
    return MaterialTheme.colorScheme.surfaceContainer
}

/**
 * Resolves a hardcoded text color to a readable light gray in any dark theme.
 * Dark labels (slate-800 style, meant for light backgrounds) become a bright
 * light gray, and light-gray labels that were readable on white cards stay a
 * readable mid-light gray — so text never vanishes on dark surfaces, whether
 * the regular dark theme or AMOLED.
 *
 * Outside dark mode this returns [color] unchanged.
 */
@Composable
fun amoledText(color: Color): Color {
    if (!isDarkTheme()) return color
    val l = color.luminance()
    return when {
        l < 0.35f -> Color(0xFFC0C0C0)
        l >= 0.85f -> Color(0xFFE8E8E8)
        l >= 0.6f -> Color(0xFFC0C0C0)
        l >= 0.4f -> Color(0xFF9E9E9E)
        else -> Color(0xFF7A7A7A)
    }
}

/**
 * Resolves a hardcoded divider color to a dim gray hairline in any dark theme,
 * so list/item separators stay visible against the dark background without
 * lighting up pixels.
 *
 * AMOLED uses a barely-there #2A2A2A hairline (on pure black even that is
 * clearly visible); the regular dark theme gets a slightly lighter #3A3A3A so
 * the hairline doesn't vanish against surface-colored cards.
 *
 * Outside dark mode this returns [color] unchanged.
 */
@Composable
fun amoledDivider(color: Color): Color {
    if (!isDarkTheme()) return color
    return if (isAmoled()) Color(0xFF2A2A2A) else Color(0xFF3A3A3A)
}
