package isr.offlineproject.bcsguru.model

import com.google.gson.annotations.SerializedName

data class Question(
    @SerializedName("id") val id: String,
    @SerializedName("question") val question: String,
    @SerializedName("options") val options: List<String>,
    @SerializedName("correctAnswer") val correctAnswer: Int,
    @SerializedName("explanation") val explanation: String?,
    @SerializedName("subject") val subject: String,
    @SerializedName("difficulty") val difficulty: String, // 'Easy' | 'Medium' | 'Hard'
    @SerializedName("category") val category: String?,
    @SerializedName("subcategory") val subcategory: String?,
    @SerializedName("topic") val topic: String?,
    @SerializedName("importance") val importance: String?,
    @SerializedName("examName") val examName: String? = null,
    @SerializedName("examDate") val examDate: String? = null,
    @SerializedName("questionImg") val questionImg: String? = null,
    @SerializedName("opt1Img") val opt1Img: String? = null,
    @SerializedName("opt2Img") val opt2Img: String? = null,
    @SerializedName("opt3Img") val opt3Img: String? = null,
    @SerializedName("opt4Img") val opt4Img: String? = null,
    @SerializedName("explanationImg") val explanationImg: String? = null
) {
    /**
     * Question text plus all its options, joined by spaces — used as the Google /
     * browser search term. The explanation is deliberately excluded so the search
     * matches the question as asked (with its options), not the answer text.
     */
    fun searchTextWithOptions(): String =
        buildString {
            append(question)
            options.forEach { append(' ').append(it) }
        }
}


data class QuizResult(
    val id: String,
    val date: String,
    val score: Double,
    val total: Int,
    val subject: String,
    val correctIds: List<String>,
    val wrongIds: List<String>,
    val skippedIds: List<String> = emptyList(),
    val mode: String, // 'PRACTICE' | 'EXAM' | 'LIVE' | 'MODEL_TEST'
    val timeTakenMillis: Long = 0,
    val topicPath: List<String>? = null
)

data class UserProfile(
    val name: String,
    val title: String,
    val avatar: String? = null,
    val xp: Long = 0
)

data class SlotTime(val hour: Int, val minute: Int)

/** A saved or recently-watched YouTube video bookmark. */
data class VideoBookmark(
    val id: String,           // YouTube video ID (11 chars)
    val url: String,          // Full video URL
    val title: String = "ভিডিও #${id.take(7)}",
    val savedAt: Long = System.currentTimeMillis(),
    val lastWatchedAt: Long = System.currentTimeMillis()
)

data class UserSettings(
    val isDarkMode: Boolean = false,
    // AMOLED dark mode: pure-black background with a totally monochrome (grayscale) palette.
    val amoledDark: Boolean = false,
    val language: String = "Bangla", // "Bangla" | "English"
    val dailyGoal: Int = 50,
    val selectedPlanDays: Int? = null, // 30, 60, 90, 120, 180
    // Question bank the study plan is built around: null = সব (whole syllabus),
    // otherwise the DB category key ("BCS" / "প্রাইমারি" / "এনটিআরসিএ") — the
    // plan then schedules that bank's real exam sets and derives daily question
    // targets from that bank's question pool.
    val studyPlanBank: String? = null,
    val showXpToasts: Boolean = false,
    val studyPlanStartDate: String? = null, // yyyy-MM-dd format
    val examTargetDate: String? = null,       // yyyy-MM-dd format
    // Dates (yyyy-MM-dd) on which the user completed a full plan day — drives
    // the plan-day streak and its rewards.
    val completedPlanDays: Set<String> = emptySet(),
    // Dates (yyyy-MM-dd) on which the user met the plan's daily question target —
    // drives the separate "questions solved" streak and its own milestones.
    val questionTargetDates: Set<String> = emptySet(),
    // Stable keys of XP challenge tasks already completed & rewarded ("XP-1000",
    // "DAILY_SOLVED", "STREAK_7", …). Grants are one-time: once a key is here the
    // task never pays out again, even after the underlying stats reset (daily).
    val completedXpTaskKeys: Set<String> = emptySet(),
    val autoCalculateGoal: Boolean = false,
    // Intelligent Routine Notification Settings
    val smartNotificationsEnabled: Boolean = true,
    val enabledNotificationSlots: Set<Int> = setOf(0, 1, 2, 3, 5), // Morning, Midday, Afternoon, Evening, Today's Plan by default
    val customSlotHours: Map<Int, SlotTime> = emptyMap(), // slotId -> SlotTime overrides
    // Contact emails — configurable, displayed based on language setting
    val contactDeveloperEmail: String = "isroffline@proton.me",
    val contactProjectEmail: String = "isroffline@proton.me",
    // Custom BCS Model Test question distribution per subject
    // Keys match the syllabus subject names; values are question counts.
    val questionDistribution: Map<String, Int> = defaultQuestionDistribution,
    // Calendar-based insight notifications (analyzes exam history daily)
    val calendarInsightEnabled: Boolean = true,
    // Preferred YouTube channel names — prepended as search prefix for video queries
    val preferredYouTubeChannels: List<String> = emptyList(),
    // Currently selected channel to prefix in search (null means auto-pick first preferred)
    val selectedYouTubeChannel: String? = null,
    // Whether to prepend preferred channel prefix to YouTube search queries
    val youtubeChannelPrefixEnabled: Boolean = true,
    // Unicode font preference — key must match an entry in ui/theme/AppFonts.kt
    val fontFamily: String = "default",
    // Font size preference — key must match an entry in ui/theme/AppFonts.kt (small/default/large/xlarge/xxlarge)
    val fontSize: String = "default",
    // Theme accent color — "auto" = Material You dynamic color (default) or green fallback,
    // otherwise a hex seed color like "#7C3AED" used to build a Material 3 tonal scheme.
    val accentColor: String = "auto",
    // Use the simpler, more compact home screen layout
    val useSimpleHome: Boolean = false,
    // Auto-save the text the user selects in the web-search sheet as their own
    // explanation for the question (no extra tap needed). Default ON — can be
    // turned off in Settings so selection only saves via the manual menu item.
    val autoSaveExplanation: Boolean = true,
    // Developer option (Settings → Developer Options): show the small copy
    // button next to explanation texts (question detail, exam review, saved
    // notes, smart study). Default OFF — hidden unless a developer enables it.
    val showCopyExplanation: Boolean = false,
    // Hidden developer options (Android-style): revealed by tapping the app
    // version row in Settings 7 times. Persisted so the unlock survives
    // restarts; resetting the toggles does NOT re-lock the section.
    val developerOptionsUnlocked: Boolean = false,
    // Shuffle MCQ options during exams (default ON). When OFF, options keep
    // their original exam order — but catch-all options like "উপরের সবগুলো" /
    // "both a and b" stay pinned in place either way.
    val shuffleOptions: Boolean = true,
    // Preferred exam screen for the Live Test:
    // "real"    = Real Exam screen (subject tabs + timer + final submit)
    // "practice" = classic one-question-at-a-time ExamScreen, no instant feedback
    // "instant" = ExamScreen with instant correct/wrong + explanation feedback
    val liveExamScreenPreference: String = "practice",
    // Haptic (vibration) feedback on tapping answer options — correct answers
    // buzz "Confirm", wrong answers buzz "Reject". Covers the exam screens AND
    // the learning/smart-study question cards (LearningScreen, syllabus browse).
    // Works even in exam modes that don't reveal the answer (the tap itself is
    // the only feedback there). Default ON; can be turned off in Settings.
    val hapticFeedback: Boolean = true,
    // Whether to shuffle questions across topics in batch reading mode.
    // When OFF, questions stay grouped by topic in their original order.
    val batchReadingShuffle: Boolean = true,
    // Batch reading: whether to shuffle OPTION order within each question
    // (catch-all options like "উপরের সবগুলো" stay pinned either way).
    val batchReadingShuffleOptions: Boolean = true,
    // Text-to-speech preferences for the explanation speaker button:
    //   voice = "bn"       — Bengali, prefers the bundled Coqui in-app voice
    //                        (falls back to the external sherpa engine APK,
    //                        then the device's default voice)
    //   voice = "en"       — English / device default, uses the device's engine.
    // Speech rate / pitch are 0.5x..2.0x multipliers (1.0 = normal).
    val ttsVoice: String = "bn",
    val ttsSpeechRate: Float = 1f,
    val ttsPitch: Float = 1f,
    // One-time Home onboarding card: "Install the Bengali voice engine" — shown
    // at app start when the voice is Bengali but the sherpa engine APK isn't
    // installed yet. Dismissing it once silences it forever (the speaker-button
    // dialog and Settings note remain available for later discovery).
    val ttsEnginePromptDismissed: Boolean = false,
    // Use the BUNDLED in-app sherpa-onnx engine (model ships in this app's
    // assets) for the Bengali voice instead of the installable engine APK.
    // Default ON — the user can "delete" the in-app engine here to free the
    // loaded model from memory and revert to the external APK / default voice.
    val ttsUseInAppEngine: Boolean = true,
    // Developer option (Settings → Developer Options): when ON, every in-app
    // network path (HTTP/API calls, remote images, WebViews) is blocked so the
    // app goes fully offline — a "network kill switch". Default OFF.
    val networkKillSwitch: Boolean = false,
    // PDF watermark type: "text" (BCS GURU) | "icon" (app logo) | "custom" (user text)
    val watermarkType: String = "text",
    // PDF watermark custom text (used when watermarkType == "custom")
    val customWatermarkText: String = "",
    // PDF watermark tuning: rotation in degrees (default -45, tilted diagonal),
    // opacity (0.02..0.40, default 0.04), and size in px (40..200, default 100).
    val watermarkAngle: Float = -45f,
    val watermarkOpacity: Float = 0.04f,
    val watermarkSize: Float = 100f,
    // Show the dynamic splash screen at app launch — it greets the user with
    // today's date plus "ইতিহাসের এই দিনে" events and "আজ বিশ্ব ___ দিবস"
    // observances from the bundled day_events.json database. Default ON.
    val showDynamicSplash: Boolean = true,
    // Show the "আজকের গল্প" (today's story) strip on the home screen — an
    // Instagram-style story card with today's date, "ইতিহাসের এই দিনে" events
    // and "আজ বিশ্ব ___ দিবস" observances. Default ON.
    val showStoryCard: Boolean = true,
    // Ordered list of enabled section names for the simple home screen
    val simpleHomeSections: List<String> = isr.offlineproject.bcsguru.model.HomeSection.defaultNames,
    // Per-section style overrides (shape, accent color, group) for the simple home screen
    val simpleHomeSectionStyles: Map<String, isr.offlineproject.bcsguru.model.HomeSectionStyle> = isr.offlineproject.bcsguru.model.defaultHomeSectionStyles,
    // Preferred search engine settings:
    // searchEngineScope: "both" (applies to both) | "global" (global search only) | "learning" (learning sheet only) | "separate"
    val searchEngineScope: String = "both",
    // Fallback/common search engine: "google" | "bing" | "duckduckgo" | "brave" | "perplexity"
    val searchEngine: String = "google",
    val globalSearchEngine: String = "google",
    val learningSearchEngine: String = "google",
    val autoImportMcqPostmanCsv: Boolean = false,
    // How Job Solution question bank sets are arranged in SyllabusScreen:
    // "YEAR" (default) = grouped by exam year
    // "FIELD"          = grouped by job/exam field (Bank, PSC, Ministry, Directorate, University, etc.)
    val jobSolutionArrangeMode: String = "YEAR",
    // First-visit visual introduction of the 10 key settings in SettingsScreen
    val settingsTourSeen: Boolean = false
) {
    fun effectiveGlobalEngine(): String = when (searchEngineScope) {
        "learning" -> "google"
        "global", "separate" -> globalSearchEngine
        else -> searchEngine
    }

    fun effectiveLearningEngine(): String = when (searchEngineScope) {
        "global" -> "google"
        "learning", "separate" -> learningSearchEngine
        else -> searchEngine
    }
    /**
     * All developer-option flags (Settings → Developer Options) back to their
     * factory defaults — i.e. every developer toggle off. Used by the "Reset
     * Developer Options" action; keep every developer flag listed here so new
     * toggles are included automatically.
     */
    fun resetDeveloperOptions(): UserSettings = copy(
        showCopyExplanation = false,
        networkKillSwitch = false,
    )

    /**
     * True when ANY developer-option toggle is enabled — drives the "active"
     * badge on the Developer Options header. Keep the flag list in sync with
     * [resetDeveloperOptions].
     */
    fun hasActiveDeveloperOptions(): Boolean = showCopyExplanation || networkKillSwitch

    /** Localized label for the project contact row. */
    fun getContactProjectLabel(): String = if (language == "English") "Project" else "প্রকল্প"

    /** Localized subtitle for the Buy Me a Coffee card header. */
    fun getBuyMeACoffeeText(): String = if (language == "English") {
        "This app is 100% free and ad-free. Buy me a coffee!"
    } else {
        "অ্যাপটি সম্পূর্ণ বিনামূল্যে ও বিজ্ঞাপন-মুক্ত। একটি চা খাওয়ান!"
    }

    /** Localized description above the contact rows. */
    fun getContactPromptText(): String = if (language == "English") {
        "You can support the developer directly:"
    } else {
        "আপনি চাইলে ডেভেলপারকে সরাসরি সাপোর্ট করতে পারেন:"
    }
}

/** Default BCS Model Test question distribution per subject. */
val defaultQuestionDistribution = mapOf(
    "১. বাংলা ভাষা ও সাহিত্য" to 30,
    "২. English Language & Literature" to 30,
    "৩. বাংলাদেশ বিষয়াবলি" to 25,
    "৪. আন্তর্জাতিক বিষয়াবলি" to 25,
    "৫. সাধারণ বিজ্ঞান" to 15,
    "৬. গাণিতিক যুক্তি" to 20,
    "৭. কম্পিউটার ও তথ্য প্রযুক্তি" to 15,
    "৮. ভূগোল, পরিবেশ ও দুর্যোগ ব্যবস্থাপনা" to 10,
    "৯. মানসিক দক্ষতা" to 15,
    "১০. নৈতিকতা, মূল্যবোধ ও সুশাসন" to 15
)

/**
 * Normalize a subject label for comparison: strips the leading number prefix
 * (both Bengali and ASCII digits), lowercases, collapses whitespace, and maps
 * common spelling variants (&→and, আন্তজার্তিক→আন্তর্জাতিক, সু-শাসন→সুশাসন)
 * onto the canonical form used in [defaultQuestionDistribution].
 */
fun normalizeSubjectKey(key: String): String {
    return key
        .trim()
        .replace(Regex("^[০-৯0-9]+\\.\\s*"), "")
        .lowercase()
        .replace("&", "and")
        .replace("আন্তজার্তিক", "আন্তর্জাতিক")
        .replace("সু-শাসন", "সুশাসন")
        .trim()
}

/**
 * Map a saved distribution onto canonical default subject keys so that old or
 * differently-spelled keys (e.g. "English Language and Literature", "আন্তজার্তিক")
 * never render as duplicate rows in the editor and always match during generation.
 * Genuinely custom keys that don't correspond to any default subject are preserved.
 */
fun canonicalizeDistribution(saved: Map<String, Int>): Map<String, Int> {
    // Build lookup: normalized default key -> canonical default key
    val canonicalByNormalized = defaultQuestionDistribution.keys.associateBy { normalizeSubjectKey(it) }
    // Seed with ALL default subjects so even a partial/corrupt old save always
    // produces a complete distribution (no subject silently missing from generation).
    val result = LinkedHashMap(defaultQuestionDistribution)
    saved.forEach { (key, value) ->
        val canonical = canonicalByNormalized[normalizeSubjectKey(key)] ?: key
        // Saved value wins over the default seed; last write wins for duplicate variants.
        result[canonical] = value
    }
    return result
}
