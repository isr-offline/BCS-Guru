package isr.offlineproject.bcsguru.model

import com.google.gson.annotations.SerializedName

/**
 * UserBackupData — Data structure containing full backup payload of all user data.
 * Covers user profile, personalizations, exam history & stats, saved questions & folders,
 * read questions & topics, remembered items, daily doses & syllabus progress, specialized contents,
 * search history, problematic questions, and custom user-created questions.
 */
data class UserBackupData(
    @SerializedName("version")
    val version: Int = 1,

    @SerializedName("appVersion")
    val appVersion: String = "1.0.6",

    @SerializedName("backupTimestamp")
    val backupTimestamp: Long = System.currentTimeMillis(),

    // 1. Profile & Personalizations
    @SerializedName("userProfile")
    val userProfile: UserProfile? = null,

    @SerializedName("userSettings")
    val userSettings: UserSettings? = null,

    // 2. Exam History & Stats
    @SerializedName("examHistory")
    val examHistory: List<QuizResult> = emptyList(),

    // 3. Saved Questions & Folders
    @SerializedName("savedQuestionFolders")
    val savedQuestionFolders: Map<String, Set<String>> = emptyMap(),

    @SerializedName("savedQuestions")
    val legacySavedQuestions: Set<String> = emptySet(),

    @SerializedName("savedTopics")
    val savedTopics: Set<String> = emptySet(),

    // 4. Read / Remembered Questions & Topics
    @SerializedName("readQuestions")
    val readQuestions: Set<String> = emptySet(),

    @SerializedName("readTopics")
    val readTopics: Set<String> = emptySet(),

    @SerializedName("rememberedQuestions")
    val rememberedQuestions: Set<String> = emptySet(),

    @SerializedName("rememberedTopics")
    val rememberedTopics: Set<String> = emptySet(),

    // 5. Progress & Completions
    @SerializedName("completedDoseIds")
    val completedDoseIds: Set<String> = emptySet(),

    @SerializedName("completedSyllabusPaths")
    val completedSyllabusPaths: Set<String> = emptySet(),

    @SerializedName("completedAjkerPora")
    val completedAjkerPora: Set<String> = emptySet(),

    // 6. Specialized Content (Saved & Read)
    @SerializedName("savedContent")
    val savedContent: Map<String, Set<String>> = emptyMap(),

    @SerializedName("readContent")
    val readContent: Map<String, Set<String>> = emptyMap(),

    // 7. Search & Problematic Questions
    @SerializedName("searchHistory")
    val searchHistory: Set<String> = emptySet(),

    @SerializedName("problematicQuestions")
    val problematicQuestions: Set<String> = emptySet(),

    // 8. Custom Imported User Questions
    @SerializedName("userQuestions")
    val userQuestions: List<Question> = emptyList(),

    // 9. Custom Syllabus, Doses, and PDF Library (optional raw JSONs)
    @SerializedName("userSyllabusJson")
    val userSyllabusJson: String? = null,

    @SerializedName("userDailyDosesJson")
    val userDailyDosesJson: String? = null,

    @SerializedName("pdfLibraryJson")
    val pdfLibraryJson: String? = null,

    // 10. Dictionary Bookmarks & ProBook Reading Progress
    @SerializedName("dictionaryBookmarks")
    val dictionaryBookmarks: Set<String> = emptySet(),

    @SerializedName("proBookProgress")
    val proBookProgress: Map<String, Int> = emptyMap(),

    // 11. Timestamps & Archives
    @SerializedName("searchHistoryTimestamps")
    val searchHistoryTimestamps: Map<String, Long> = emptyMap(),

    @SerializedName("searchHistoryArchive")
    val searchHistoryArchive: List<String> = emptyList(),

    @SerializedName("problematicTimestamps")
    val problematicTimestamps: Map<String, Long> = emptyMap(),

    @SerializedName("problematicArchive")
    val problematicArchive: List<String> = emptyList(),

    // 12. App Preferences (bcs_guru_prefs flags: tour, hints, rank, notification slots)
    @SerializedName("appPreferences")
    val appPreferences: Map<String, String> = emptyMap(),

    // 13. User Questions from SQLite DB (CSV-imported, authoritative source)
    @SerializedName("dbUserQuestions")
    val dbUserQuestions: List<Question> = emptyList()
)

/**
 * Result structure returned when restoring a user data backup.
 */
data class BackupRestoreResult(
    val success: Boolean,
    val message: String,
    val examCount: Int = 0,
    val savedQuestionsCount: Int = 0,
    val readQuestionsCount: Int = 0,
    val userQuestionsCount: Int = 0,
    val dictionaryBookmarksCount: Int = 0,
    val proBookProgressCount: Int = 0,
    val completedSyllabusCount: Int = 0,
    val readTopicsCount: Int = 0,
    val dbUserQuestionsCount: Int = 0,
    val timestamp: Long = 0L
)
