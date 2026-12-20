package isr.offlineproject.bcsguru.ui.theme

import android.content.Context
import androidx.compose.ui.text.font.Font
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import isr.offlineproject.bcsguru.R

/**
 * Bundled Unicode font families selectable from Settings.
 *
 * All bundled fonts are SIL OFL-licensed (Noto Sans/Serif Bengali, Hind Siliguri,
 * Galada) so they can be shipped inside the APK and render Bengali text offline
 * with a consistent look across devices.
 */
object AppFonts {

    /** System default font family (what the app uses today). */
    val Default: FontFamily = FontFamily.Default

    val NotoSansBengali: FontFamily = FontFamily(
        Font(R.font.noto_sans_bengali_regular, FontWeight.Normal),
        Font(R.font.noto_sans_bengali_bold, FontWeight.Bold)
    )

    val NotoSerifBengali: FontFamily = FontFamily(
        Font(R.font.noto_serif_bengali_regular, FontWeight.Normal),
        Font(R.font.noto_serif_bengali_bold, FontWeight.Bold)
    )

    val HindSiliguri: FontFamily = FontFamily(
        Font(R.font.hind_siliguri_regular, FontWeight.Normal),
        Font(R.font.hind_siliguri_bold, FontWeight.Bold)
    )

    val Kalpurush: FontFamily = FontFamily(
        Font(R.font.kalpurush_regular, FontWeight.Normal)
    )

    val Galada: FontFamily = FontFamily(
        Font(R.font.galada_regular, FontWeight.Normal)
    )

    /** A selectable font option shown in the Settings font picker. */
    data class FontOption(
        val key: String,
        val label: String,          // English label
        val labelBangla: String,    // Bengali label
        val fontFamily: FontFamily,
        val description: String,    // short description shown under the label
        /** CSS font-family name used when embedding this font into WebView content. */
        val cssName: String = "Noto Sans Bengali",
        /** Font-family stack used for WebView/HTML content. */
        val cssStack: String = "'Noto Sans Bengali', system-ui, -apple-system, sans-serif",
        /** (font resource id, weight) pairs embedded as @font-face for WebView content. */
        val embeddedFonts: List<Pair<Int, Int>> = emptyList()
    )

    /** All fonts available in the Settings font picker, in display order. */
    val options: List<FontOption> = listOf(
        FontOption(
            key = "default",
            label = "Default",
            labelBangla = "ডিফল্ট",
            fontFamily = Default,
            description = "System default font"
        ),
        FontOption(
            key = "noto_sans",
            label = "Noto Sans Bengali",
            labelBangla = "নোটো স্যান্স বাংলা",
            fontFamily = NotoSansBengali,
            description = "Modern sans-serif",
            cssStack = "'Noto Sans Bengali', system-ui, sans-serif"
        ),
        FontOption(
            key = "noto_serif",
            label = "Noto Serif Bengali",
            labelBangla = "নোটো সেরিফ বাংলা",
            fontFamily = NotoSerifBengali,
            description = "Classic serif",
            cssName = "Noto Serif Bengali",
            cssStack = "'Noto Serif Bengali', 'Noto Sans Bengali', serif",
            embeddedFonts = listOf(
                R.font.noto_serif_bengali_regular to 400,
                R.font.noto_serif_bengali_bold to 700
            )
        ),
        FontOption(
            key = "hind_siliguri",
            label = "Hind Siliguri",
            labelBangla = "হিন্দ শিলিগুড়ি",
            fontFamily = HindSiliguri,
            description = "Clean & compact",
            cssName = "Hind Siliguri",
            cssStack = "'Hind Siliguri', 'Noto Sans Bengali', sans-serif",
            embeddedFonts = listOf(
                R.font.hind_siliguri_regular to 400,
                R.font.hind_siliguri_bold to 700
            )
        ),
        FontOption(
            key = "kalpurush",
            label = "Kalpurush",
            labelBangla = "কালপুরুষ",
            fontFamily = Kalpurush,
            description = "Bangladesh's classic UI font",
            cssName = "Kalpurush",
            cssStack = "'Kalpurush', 'Noto Sans Bengali', sans-serif",
            embeddedFonts = listOf(
                R.font.kalpurush_regular to 400
            )
        ),
        FontOption(
            key = "galada",
            label = "Galada",
            labelBangla = "গালাদা",
            fontFamily = Galada,
            description = "Stylish headline",
            cssName = "Galada",
            cssStack = "'Galada', 'Noto Sans Bengali', cursive",
            embeddedFonts = listOf(
                R.font.galada_regular to 400
            )
        )
    )

    private val byKeyMap: Map<String, FontFamily> = options.associate { it.key to it.fontFamily }

    /** Resolve a saved setting key to a FontFamily. Unknown keys fall back to Default. */
    fun byKey(key: String): FontFamily = byKeyMap[key] ?: Default

    /** Look up the FontOption for a saved setting key (falls back to Default). */
    fun optionByKey(key: String): FontOption = options.firstOrNull { it.key == key } ?: options.first()

    // ── Font size options ────────────────────────────────────────────────────

    /** A selectable font-size option shown in the Settings font-size picker. */
    data class FontSizeOption(
        val key: String,
        val label: String,          // English label
        val labelBangla: String,    // Bengali label
        val scale: Float            // multiplier applied to every text size in the app
    )

    /** All font sizes available in the Settings picker, in display order. */
    val fontSizeOptions: List<FontSizeOption> = listOf(
        FontSizeOption("small", "Small", "ছোট", 0.85f),
        FontSizeOption("default", "Default", "ডিফল্ট", 1.0f),
        FontSizeOption("large", "Large", "বড়", 1.15f),
        FontSizeOption("xlarge", "Extra Large", "খুব বড়", 1.3f),
        FontSizeOption("xxlarge", "Largest", "সবচেয়ে বড়", 1.5f)
    )

    private val fontSizeByKeyMap: Map<String, Float> = fontSizeOptions.associate { it.key to it.scale }

    /** Resolve a saved font-size key to its scale multiplier. Unknown keys fall back to 1.0.
     *  The result is clamped to a sane range so every surface stays consistent. */
    fun fontSizeScaleByKey(key: String): Float =
        (fontSizeByKeyMap[key] ?: 1f).coerceIn(0.5f, 2f)

    /** Look up the FontSizeOption for a saved setting key (falls back to Default). */
    fun fontSizeOptionByKey(key: String): FontSizeOption =
        fontSizeOptions.firstOrNull { it.key == key } ?: fontSizeOptions.first { it.key == "default" }

    /** Localized label for a saved font-size key (handles null/corrupt saved values). */
    fun fontSizeLabel(key: String?, isEnglish: Boolean): String {
        val option = fontSizeOptionByKey(key ?: "default")
        return if (isEnglish) option.label else option.labelBangla
    }

    /**
     * Builds a <style> snippet embedding the selected font as base64 @font-face
     * so WebView-rendered content (Pro Book reader, HTML views) matches the app font.
     * Returns an empty string for system fonts that need no embedding.
     */
    fun cssFontStyle(context: Context, key: String): String {
        val option = optionByKey(key)
        if (option.embeddedFonts.isEmpty()) return ""
        val sb = StringBuilder("<style>\n")
        option.embeddedFonts.forEach { (resId, weight) ->
            try {
                val bytes = context.resources.openRawResource(resId).use { it.readBytes() }
                val b64 = android.util.Base64.encodeToString(bytes, android.util.Base64.NO_WRAP)
                sb.append("@font-face{font-family:'${option.cssName}';font-weight:$weight;")
                    .append("src:url(data:font/truetype;base64,$b64) format('truetype');}\n")
            } catch (e: Exception) {
                // Ignore a single failed embed — CSS fallback stack still applies.
            }
        }
        sb.append("</style>\n")
        return sb.toString()
    }
}
