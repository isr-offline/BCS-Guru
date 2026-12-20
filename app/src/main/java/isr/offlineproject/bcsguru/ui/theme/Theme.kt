package isr.offlineproject.bcsguru.ui.theme

import android.app.Activity
import android.os.Build
import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.darkColorScheme
import androidx.compose.material3.dynamicDarkColorScheme
import androidx.compose.material3.dynamicLightColorScheme
import androidx.compose.material3.lightColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.SideEffect
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.toArgb
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalView
import androidx.compose.ui.text.font.FontFamily
import androidx.core.view.WindowCompat
import androidx.core.view.WindowInsetsControllerCompat

private val DarkColorScheme = darkColorScheme(
    primary = GreenPrimary,
    secondary = Teal200,
    tertiary = Green700
)

/**
 * AMOLED dark mode — pure black (#000000) background with a totally monochrome
 * grayscale palette. Pixels stay off on OLED screens (great battery savings) and
 * every surface, text, and accent is rendered in shades of gray/white only.
 */
private val AmoledDarkColorScheme = darkColorScheme(
    primary = Color(0xFFE6E6E6),
    onPrimary = Color(0xFF000000),
    primaryContainer = Color(0xFF2A2A2A),
    onPrimaryContainer = Color(0xFFF5F5F5),
    secondary = Color(0xFFBDBDBD),
    onSecondary = Color(0xFF000000),
    secondaryContainer = Color(0xFF1F1F1F),
    onSecondaryContainer = Color(0xFFE0E0E0),
    tertiary = Color(0xFF9E9E9E),
    onTertiary = Color(0xFF000000),
    tertiaryContainer = Color(0xFF1A1A1A),
    onTertiaryContainer = Color(0xFFD9D9D9),
    // Error tones are grayscale too — the AMOLED theme is totally monochrome.
    error = Color(0xFFB8B8B8),
    onError = Color(0xFF000000),
    errorContainer = Color(0xFF262626),
    onErrorContainer = Color(0xFFF0F0F0),
    background = Color(0xFF000000),
    onBackground = Color(0xFFF0F0F0),
    surface = Color(0xFF000000),
    onSurface = Color(0xFFF0F0F0),
    surfaceVariant = Color(0xFF141414),
    onSurfaceVariant = Color(0xFF9E9E9E),
    outline = Color(0xFF424242),
    outlineVariant = Color(0xFF1F1F1F),
    surfaceContainerLowest = Color(0xFF000000),
    surfaceContainerLow = Color(0xFF0A0A0A),
    surfaceContainer = Color(0xFF0F0F0F),
    surfaceContainerHigh = Color(0xFF141414),
    surfaceContainerHighest = Color(0xFF1A1A1A),
    surfaceDim = Color(0xFF000000),
    surfaceBright = Color(0xFF141414),
    inverseSurface = Color(0xFFF0F0F0),
    inverseOnSurface = Color(0xFF000000),
    inversePrimary = Color(0xFF2A2A2A),
    surfaceTint = Color(0xFFE6E6E6),
    scrim = Color(0xFF000000)
)

private val LightColorScheme = lightColorScheme(
    primary = GreenPrimary,
    onPrimary = SurfaceWhite,
    secondary = EmeraldMain,
    tertiary = DarkGreen,
    background = LightBg,
    surface = SurfaceWhite,
    onBackground = TextPrimary,
    onSurface = TextPrimary,

    // Keep surface containers pure white so cards look exactly as before in light mode.
    surfaceContainerLowest = SurfaceWhite,
    surfaceContainerLow = SurfaceWhite,
    surfaceContainer = SurfaceWhite,
    surfaceContainerHigh = SurfaceWhite,
    surfaceContainerHighest = SurfaceWhite,
    surfaceDim = LightBg,
    surfaceBright = SurfaceWhite,

    /* Other default colors to override
    surfaceVariant = Color.White,
    onSurfaceVariant = Color.Black,
    outline = Color.Gray,
    */
)

@Composable
fun BCSGuruTheme(
    darkTheme: Boolean = isSystemInDarkTheme(),
    // Dynamic color is available on Android 12+
    dynamicColor: Boolean = true,
    // User-selected Unicode font family (from Settings)
    fontFamily: FontFamily = FontFamily.Default,
    // User-selected accent seed color (from Settings).
    // "auto" keeps the current behavior: Material You dynamic color on Android 12+,
    // otherwise the default green scheme. Any other value is a hex seed color that
    // builds a Material 3 tonal scheme — works on ALL devices, including non-Material-You ones.
    accentColor: String = "auto",
    // User-selected font-size scale (from Settings) — multiplies every text size app-wide.
    fontScale: Float = 1f,
    // AMOLED dark mode (from Settings): pure-black + monochrome grayscale theme.
    amoledDark: Boolean = false,
    content: @Composable () -> Unit
) {
    // An explicit user pick wins over wallpaper-based dynamic color, so the color
    // picker behaves identically on Android 12+ and non-Material-You devices.
    // Unparseable/corrupted values fall back to "auto" behavior instead.
    val customSeed = if (accentColor.isNotBlank() && accentColor != "auto") {
        parseAccentColor(accentColor)
    } else null

    val colorScheme = when {
        // AMOLED overrides everything — pure black + monochrome.
        amoledDark -> AmoledDarkColorScheme
        customSeed != null -> buildCustomColorScheme(customSeed, darkTheme)
        dynamicColor && Build.VERSION.SDK_INT >= Build.VERSION_CODES.S -> {
            val context = LocalContext.current
            if (darkTheme) dynamicDarkColorScheme(context) else dynamicLightColorScheme(context)
        }
        darkTheme -> DarkColorScheme
        else -> LightColorScheme
    }
    val view = LocalView.current
    if (!view.isInEditMode) {
        SideEffect {
            val window = (view.context as Activity).window
            val insetsController = WindowInsetsControllerCompat(window, view)
            insetsController.isAppearanceLightStatusBars = darkTheme || amoledDark
        }
    }

    MaterialTheme(
        colorScheme = colorScheme,
        typography = appTypography(fontFamily, fontScale),
        content = content
    )
}