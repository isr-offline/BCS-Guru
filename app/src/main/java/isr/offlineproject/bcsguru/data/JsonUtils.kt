package isr.offlineproject.bcsguru.data

import android.content.Context
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.*
import androidx.compose.material.icons.automirrored.filled.*
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import org.json.JSONArray

/**
 * Maps icon name strings (from JSON) to Material Icons ImageVector.
 * Handles PascalCase ("Translate"), lowercase ("translate"), and snake_case ("add_link").
 */
fun iconFromName(name: String): ImageVector {
    // Normalize: split on underscore/space, uppercase each part, join
    val normalized = name.split("_", " ")
        .joinToString("") { part ->
            if (part.isEmpty()) ""
            else part.first().uppercase() + part.drop(1)
        }

    return when (normalized) {
        "Translate" -> Icons.Default.Translate
        "Flag" -> Icons.Default.Flag
        "Public" -> Icons.Default.Public
        "Hub" -> Icons.Default.Hub
        "Map" -> Icons.Default.Map
        "AccountBalance" -> Icons.Default.AccountBalance
        "Water" -> Icons.Default.Water
        "Science" -> Icons.Default.Science
        "Castle" -> Icons.Default.Castle
        "Forest" -> Icons.Default.Forest
        "Lightbulb" -> Icons.Default.Lightbulb
        "Star" -> Icons.Default.Star
        "School" -> Icons.Default.School
        "MenuBook" -> Icons.AutoMirrored.Filled.MenuBook
        "History" -> Icons.Default.History
        "Adjust" -> Icons.Default.Adjust
        "BlurCircular" -> Icons.Default.BlurCircular
        "EmojiEvents" -> Icons.Default.EmojiEvents
        "Gavel" -> Icons.Default.Gavel
        "AutoStories" -> Icons.Default.AutoStories
        "Explore" -> Icons.Default.Explore
        "FlashOn" -> Icons.Default.FlashOn
        "Bolt" -> Icons.Default.Bolt
        "Calculate" -> Icons.Default.Calculate
        "LibraryBooks" -> Icons.AutoMirrored.Filled.LibraryBooks
        "FactCheck" -> Icons.AutoMirrored.Filled.FactCheck
        "Waves" -> Icons.Default.Waves
        "Groups" -> Icons.Default.Groups
        "LocationOn" -> Icons.Default.LocationOn
        // Additional mapped icons for English grammar JSON (lowercase names)
        "Abc" -> Icons.Default.Abc
        "Add" -> Icons.Default.Add
        "AddLink" -> Icons.Default.AddLink
        "Article" -> Icons.AutoMirrored.Filled.Article
        "Book" -> Icons.Default.Book
        "Category" -> Icons.Default.Category
        "Check" -> Icons.Default.Check
        "Code" -> Icons.Default.Code
        "Face" -> Icons.Default.Face
        "Help" -> Icons.AutoMirrored.Filled.Help
        "Language" -> Icons.Default.Language
        "Lock" -> Icons.Default.Lock
        "Person" -> Icons.Default.Person
        "Settings" -> Icons.Default.Settings
        "AccessibilityNew" -> Icons.Default.AccessibilityNew
        "Build" -> Icons.Default.Build
        // Per-category grammar icons (assigned by tools/repair_grammar_examples.py)
        "Merge" -> Icons.Default.Merge
        "AltRoute" -> Icons.Default.AltRoute
        "FormatQuote" -> Icons.Default.FormatQuote
        "Pin" -> Icons.Default.Pin
        "Wc" -> Icons.Default.Wc
        "Badge" -> Icons.Default.Badge
        "AccountTree" -> Icons.Default.AccountTree
        "TextFields" -> Icons.Default.TextFields
        "SwapHoriz" -> Icons.Default.SwapHoriz
        "SwapVert" -> Icons.Default.SwapVert
        "Spellcheck" -> Icons.Default.Spellcheck
        "Timeline" -> Icons.Default.Timeline
        "Schedule" -> Icons.Default.Schedule
        "RecordVoiceOver" -> Icons.Default.RecordVoiceOver
        "DirectionsRun" -> Icons.Default.DirectionsRun
        "GraphicEq" -> Icons.Default.GraphicEq
        "ChatBubble" -> Icons.Default.ChatBubble
        "Link" -> Icons.Default.Link
        "Edit" -> Icons.Default.Edit
        "Tag" -> Icons.Default.Tag
        "Task" -> Icons.Default.Task
        "TrendingUp" -> Icons.Default.TrendingUp
        "Info" -> Icons.Default.Info
        // Math shortcut topic icons (math_shortcuts.json)
        "AccessTime" -> Icons.Default.AccessTime
        "Architecture" -> Icons.Default.Architecture
        "AttachMoney" -> Icons.Default.AttachMoney
        "Block" -> Icons.Default.Block
        "Brick" -> Icons.Default.ViewInAr
        "BuildCircle" -> Icons.Default.BuildCircle
        "CalendarToday" -> Icons.Default.CalendarToday
        "CallSplit" -> Icons.Default.CallSplit
        "Cancel" -> Icons.Default.Cancel
        "Casino" -> Icons.Default.Casino
        "ChangeCircle" -> Icons.Default.ChangeCircle
        "ChangeHistory" -> Icons.Default.ChangeHistory
        "CheckBoxOutlineBlank" -> Icons.Default.CheckBoxOutlineBlank
        "Circle" -> Icons.Default.Circle
        "Close" -> Icons.Default.Close
        "CompareArrows" -> Icons.Default.CompareArrows
        "ConfirmationNumber" -> Icons.Default.ConfirmationNumber
        "Construction" -> Icons.Default.Construction
        "CropDin" -> Icons.Default.CropDin
        "CropLandscape" -> Icons.Default.CropLandscape
        "CropSquare" -> Icons.Default.CropSquare
        "Cube" -> Icons.Default.ViewInAr
        "Dialpad" -> Icons.Default.Dialpad
        "Diamond" -> Icons.Default.Diamond
        "DirectionsBoat" -> Icons.Default.DirectionsBoat
        "DirectionsRailway" -> Icons.Default.DirectionsRailway
        "Engineering" -> Icons.Default.Engineering
        "ExposurePlus1" -> Icons.Default.ExposurePlus1
        "FamilyRestroom" -> Icons.Default.FamilyRestroom
        "Filter3" -> Icons.Default.Filter3
        "FormatListBulleted" -> Icons.Default.FormatListBulleted
        "FormatListNumbered" -> Icons.Default.FormatListNumbered
        "Functions" -> Icons.Default.Functions
        "Grain" -> Icons.Default.Grain
        "GroupAdd" -> Icons.Default.GroupAdd
        "Height" -> Icons.Default.Height
        "Hexagon" -> Icons.Default.Hexagon
        "JoinFull" -> Icons.Default.JoinFull
        "LocalOffer" -> Icons.Default.LocalOffer
        "Looks3" -> Icons.Default.Looks3
        "Mirror" -> Icons.Default.Flip
        "Money" -> Icons.Default.Money
        "Numbers" -> Icons.Default.Numbers
        "OilBarrel" -> Icons.Default.OilBarrel
        "Park" -> Icons.Default.Park
        "People" -> Icons.Default.People
        "PeopleOutline" -> Icons.Default.PeopleOutline
        "Percent" -> Icons.Default.Percent
        "Pets" -> Icons.Default.Pets
        "PieChart" -> Icons.Default.PieChart
        "PieChartOutline" -> Icons.Default.PieChartOutline
        "Plumbing" -> Icons.Default.Plumbing
        "PowerInput" -> Icons.Default.PowerInput
        "Route" -> Icons.Default.Route
        "SafetyDivider" -> Icons.Default.SafetyDivider
        "Scale" -> Icons.Default.Scale
        "SemicircleRight" -> Icons.Default.Straighten
        "SettingsSystemDaydream" -> Icons.Default.SettingsSystemDaydream
        "ShowChart" -> Icons.Default.ShowChart
        "Speed" -> Icons.Default.Speed
        "SportsBaseball" -> Icons.Default.SportsBaseball
        "SquareFoot" -> Icons.Default.SquareFoot
        "Thermostat" -> Icons.Default.Thermostat
        "Timeline" -> Icons.Default.Timeline
        "Train" -> Icons.Default.Train
        "Trap" -> Icons.Default.CropLandscape
        "TrendingDown" -> Icons.Default.TrendingDown
        "TrendingFlat" -> Icons.Default.TrendingFlat
        "ViewInAr" -> Icons.Default.ViewInAr
        "WaterDrop" -> Icons.Default.WaterDrop
        "WorkspacePremium" -> Icons.Default.WorkspacePremium
        else -> Icons.Default.Info
    }
}

/**
 * Parses a hex color string like "0xFF10B981" to Long.
 */
fun colorFromString(color: String): Long {
    return try {
        java.lang.Long.decode(color)
    } catch (e: Exception) {
        0xFFAAAAAA
    }
}

/**
 * Safely parses a color string (e.g. "0xFF6366F1", "0x3b82f6", "#3b82f6") to a Compose [Color],
 * falling back to [defaultColor] if invalid, blank, or malformed.
 */
fun parseSafeColor(colorStr: String?, defaultColor: Color = Color(0xFF6366F1)): Color {
    if (colorStr.isNullOrBlank()) return defaultColor
    return try {
        val clean = colorStr.trim().replace("0x", "#", ignoreCase = true)
        val formatted = if (!clean.startsWith("#")) "#$clean" else clean
        Color(android.graphics.Color.parseColor(formatted))
    } catch (e: Exception) {
        defaultColor
    }
}

/**
 * Reads a raw JSON string from assets.
 */
fun readAssetJson(context: Context, filename: String): String {
    return context.assets.open(filename).bufferedReader().use { it.readText() }
}

/**
 * Extracts a numeric year from a period string (e.g., "১৮৩৮ - ১৮৯৪").
 * Handles Bengali digits and extracts the first sequence of numbers.
 */
fun parseYearFromPeriod(period: String): Int {
    val englishDigits = convertBengaliToEnglishDigits(period)
    val regex = Regex("\\d+")
    val match = regex.find(englishDigits)
    return match?.value?.toIntOrNull() ?: 0
}

/**
 * Converts Bengali digits in a string to English digits.
 */
/**
 * Parses the "examples" field from a JSON grammar rule object.
 * Handles:
 * - JSON array: ["item1", "item2"]
 * - Pipe-separated string: "item1|item2"
 * - Newline-separated string: "item1\nitem2"
 * - Single string: "item1"
 * - Comma-separated: "item1, item2" (only if items don't contain commas)
 */
fun parseExamples(obj: org.json.JSONObject): List<String> {
    // 1. Try as JSON array
    val jsonArray = obj.optJSONArray("examples")
    if (jsonArray != null) {
        val result = mutableListOf<String>()
        for (j in 0 until jsonArray.length()) {
            val ex = jsonArray.optString(j, "")
            if (ex.isNotBlank()) {
                // Even within a single array element, split on newlines
                result.addAll(ex.trim().split("\n").map { it.trim() }.filter { it.isNotEmpty() })
            }
        }
        return result
    }
    
    // 2. Try as string
    val str = obj.optString("examples", "")
    if (str.isNotBlank()) {
        val result = mutableListOf<String>()
        // Try pipe-separated
        if (str.contains("|")) {
            result.addAll(str.split("|").map { it.trim() }.filter { it.isNotEmpty() })
        } else if (str.contains("\n")) {
            // Try newline-separated
            result.addAll(str.split("\n").map { it.trim() }.filter { it.isNotEmpty() })
        } else {
            result.add(str.trim())
        }
        return result
    }
    
    return emptyList()
}

fun convertBengaliToEnglishDigits(input: String): String {
    val bengaliDigits = charArrayOf('০', '১', '২', '৩', '৪', '৫', '৬', '৭', '৮', '৯')
    val englishDigits = charArrayOf('0', '1', '2', '3', '4', '5', '6', '7', '8', '9')
    var result = input
    for (i in 0..9) {
        result = result.replace(bengaliDigits[i], englishDigits[i])
    }
    return result
}

fun toBengaliDigits(value: Number): String {
    return convertEnglishToBengaliDigits(value.toString())
}

fun convertEnglishToBengaliDigits(input: String): String {
    val bengaliDigits = charArrayOf('০', '১', '২', '৩', '৪', '৫', '৬', '৭', '৮', '৯')
    val englishDigits = charArrayOf('0', '1', '2', '3', '4', '5', '6', '7', '8', '9')
    var result = input
    for (i in 0..9) {
        result = result.replace(englishDigits[i], bengaliDigits[i])
    }
    return result
}

/**
 * Builds a lookup key for a literary work title or author name so that the same
 * name written with different Unicode spellings still matches.
 *
 * 1. Unicode NFC — Bengali য়/ড়/ঢ় may be stored either as the single precomposed
 *    code point (U+09DF/U+09DC/U+09DD) or as base letter + nukta (U+09AF + U+09BC).
 *    Raw string equality fails for those pairs, which is why works such as
 *    'শরৎচন্দ্র চট্টোপাধ্যায়' (author.json) and 'শরৎচন্দ্র চট্টোপাধ্যায়' (literary_works.json)
 *    did not match before.
 * 2. Trailing/embedded parentheticals are dropped: "Hamlet (হ্যামলেট)" -> "hamlet"
 *    (and '(সম্পাদিত)' from an editor credit).
 * 3. Punctuation, dashes, dots and the Bengali danda become spaces; everything else is
 *    lower-cased and whitespace collapsed.
 */
fun titleKey(raw: String): String {
    if (raw.isBlank()) return ""
    val value = java.text.Normalizer.normalize(raw, java.text.Normalizer.Form.NFC)
        .replace(Regex("\\([^)]*\\)"), " ")
    val sb = StringBuilder(value.length)
    var pendingSpace = false
    for (ch in value) {
        if (isTitleChar(ch)) {
            if (pendingSpace && sb.isNotEmpty()) sb.append(' ')
            pendingSpace = false
            sb.append(ch.lowercaseChar())
        } else {
            pendingSpace = true
        }
    }
    return sb.toString()
}

/**
 * A more forgiving variant of [titleKey] that also ignores Bengali vowel signs, hatants,
 * the nukta, candrabindu/anusvara and all spacing. It is used as a fallback so near-identical
 * spellings of the same work still link, e.g. 'পুঁতুল নাচের ইতিকথা' vs 'পুতুল নাচের ইতিকথা'
 * or 'নীল দর্পণ' vs 'নীলদর্পণ'.
 */
fun looseTitleKey(raw: String): String {
    if (raw.isBlank()) return ""
    val value = java.text.Normalizer.normalize(raw, java.text.Normalizer.Form.NFC)
        .replace(Regex("\\([^)]*\\)"), " ")
    val sb = StringBuilder(value.length)
    for (ch in value) {
        if (isTitleChar(ch) && !isBengaliMark(ch)) sb.append(ch.lowercaseChar())
    }
    return sb.toString()
}

/**
 * True when two author names refer to the same person. Beyond the spelling variants handled by
 * [titleKey] / [looseTitleKey], this also makes entries such as 'হাসান হাফিজুর রহমান (সম্পাদিত)'
 * match the plain 'হাসান হাফিজুর রহমান' (the parenthetical is dropped by the key).
 */
fun isSameAuthorName(first: String, second: String): Boolean {
    if (first == second) return true
    val strictFirst = titleKey(first)
    if (strictFirst.isNotEmpty() && strictFirst == titleKey(second)) return true
    val looseFirst = looseTitleKey(first)
    return looseFirst.isNotEmpty() && looseFirst == looseTitleKey(second)
}

private fun isTitleChar(ch: Char): Boolean {
    val code = ch.code
    return code in 0x30..0x39 ||        // 0-9
        code in 0x41..0x5A ||            // A-Z
        code in 0x61..0x7A ||            // a-z
        code in 0x0980..0x09FF           // Bengali block (letters, signs, danda)
}

private fun isBengaliMark(ch: Char): Boolean {
    val code = ch.code
    return code == 0x09BC ||             // nukta
        code in 0x09BE..0x09CD ||        // vowel signs, virama/hasant, others
        code == 0x0981 || code == 0x0982 || // candrabindu / anusvara
        code == 0x200C || code == 0x200D   // ZWNJ / ZWJ
}
