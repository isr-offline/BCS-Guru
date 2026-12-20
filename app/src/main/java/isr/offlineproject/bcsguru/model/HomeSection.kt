package isr.offlineproject.bcsguru.model

import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.ui.graphics.Color
import androidx.compose.foundation.shape.CutCornerShape

/**
 * Toggleable/reorderable sections for the simple home screen.
 * HEADER is always shown at top and not included in this list.
 */
enum class HomeSection(
    val displayNameBn: String,
    val displayNameEn: String,
    val defaultOrdinal: Int,  // default display order
    val defaultGroup: String = "" // default group name
) {
    STATS(
        displayNameBn = "পরিসংখ্যান (নির্ভুলতা, স্ট্রিক, আজ)",
        displayNameEn = "Stats (Accuracy, Streak, Today)",
        defaultOrdinal = 1,
        defaultGroup = "অগ্রগতি"
    ),
    QUICK_START(
        displayNameBn = "দ্রুত শুরু করুন",
        displayNameEn = "Quick Start",
        defaultOrdinal = 2,
        defaultGroup = "শুরু করুন"
    ),
    TODAYS_STUDY_PLAN(
        displayNameBn = "আজকের পড়া",
        displayNameEn = "Today's Study Plan",
        defaultOrdinal = 3,
        defaultGroup = "পড়াশোনা"
    ),
    DAILY_DOSE(
        displayNameBn = "ডেইলি ডোজ",
        displayNameEn = "Daily Dose",
        defaultOrdinal = 4,
        defaultGroup = "পড়াশোনা"
    ),
    TOOLS_RESOURCES(
        displayNameBn = "টুলস ও রিসোর্স",
        displayNameEn = "Tools & Resources",
        defaultOrdinal = 5,
        defaultGroup = "রিসোর্স"
    ),
    WORD_OF_DAY(
        displayNameBn = "শব্দার্থ (Word of the Day)",
        displayNameEn = "Word of the Day",
        defaultOrdinal = 6,
        defaultGroup = "জ্ঞান"
    ),
    RECENT_RESULTS(
        displayNameBn = "সাম্প্রতিক ফলাফল",
        displayNameEn = "Recent Results",
        defaultOrdinal = 7,
        defaultGroup = "অগ্রগতি"
    );

    companion object {
        /** Default enabled sections in default display order. */
        val defaultEnabled: List<HomeSection> = entries.sortedBy { it.defaultOrdinal }

        /** Default list of section names (sorted by defaultOrdinal). */
        val defaultNames: List<String> = defaultEnabled.map { it.name }
    }
}

/** Available card shape styles. */
enum class HomeCardShape(val displayNameBn: String, val displayNameEn: String) {
    ROUNDED("গোলাকার", "Rounded"),
    SQUIRCLE("স্কুইরকল", "Squircle"),
    PILL("পিল/ডিম্বাকৃতি", "Pill"),
    SHARP("সোজা", "Sharp")
}

/**
 * Per-section style configuration for the simple home screen.
 * Stored as a serializable map in UserSettings.
 */
data class HomeSectionStyle(
    val cardShape: String = HomeCardShape.ROUNDED.name,   // HomeCardShape enum name
    val accentColor: Long = 0xFF7C3AED,                   // ARGB color as Long (default purple)
    val groupName: String = ""                             // group for collapsible sections
)

/** Default styles map — one entry per HomeSection with default values. */
val defaultHomeSectionStyles: Map<String, HomeSectionStyle> =
    HomeSection.entries.associate { section ->
        section.name to HomeSectionStyle(
            groupName = section.defaultGroup
        )
    }

/** Default accent color palette for quick-pick in the style editor. */
val homeAccentColors: List<Color> = listOf(
    Color(0xFF8B5CF6), // Purple
    Color(0xFF3B82F6), // Blue
    Color(0xFF10B981), // Emerald
    Color(0xFFF59E0B), // Amber
    Color(0xFFEC4899), // Pink
    Color(0xFF06B6D4), // Cyan
    Color(0xFFDC2626), // Red
    Color(0xFF14B8A6), // Teal
    Color(0xFF6366F1), // Indigo
    Color(0xFFF97316), // Orange
    Color(0xFF84CC16), // Lime
    Color(0xFFA855F7), // Violet
)

/** Convert a HomeCardShape string to a Compose shape with the given corner radius. */
fun homeCardShapeFromString(shapeName: String, cornerRadius: Int = 16): androidx.compose.ui.graphics.Shape {
    return when (shapeName) {
        HomeCardShape.SQUIRCLE.name -> RoundedCornerShape(cornerRadius / 2)
        HomeCardShape.PILL.name -> RoundedCornerShape(50)
        HomeCardShape.SHARP.name -> CutCornerShape(0)
        else -> RoundedCornerShape(cornerRadius) // ROUNDED
    }
}
