package isr.offlineproject.bcsguru.repository

import android.content.Context
import com.google.gson.Gson
import com.google.gson.reflect.TypeToken
import isr.offlineproject.bcsguru.data.QuestionDatabase
import isr.offlineproject.bcsguru.model.Question
import isr.offlineproject.bcsguru.model.QuizResult
import isr.offlineproject.bcsguru.model.UserProfile
import isr.offlineproject.bcsguru.model.UserSettings
import isr.offlineproject.bcsguru.model.SyllabusNode
import isr.offlineproject.bcsguru.model.StudyPlan
import isr.offlineproject.bcsguru.model.PreparationAnalysis

import isr.offlineproject.bcsguru.model.UserBackupData
import isr.offlineproject.bcsguru.model.BackupRestoreResult
import isr.offlineproject.bcsguru.model.VideoBookmark
import isr.offlineproject.bcsguru.utils.BanglaSearchUtils
import kotlinx.coroutines.launch

import java.io.File

/**
 * QuestionRepository — no in-memory allQuestions list.
 * All question data is queried on-demand from the SQLite database (QuestionDatabase).
 * Only lightweight count memoization and syllabus tree references are kept in RAM.
 */
class QuestionRepository(private val context: Context) {
    private val gson = Gson()
    private val studyActivityStore = StudyActivityStore(context)
    // Computed property: always fetches the latest singleton instance.
    // This is critical for fullDatabaseReset() which closes the old instance
    // and creates a new one — the computed getter ensures we always use the
    // active instance (including after re-migration where FTS table must be rebuilt).
    private val questionDb: QuestionDatabase
        get() = QuestionDatabase.getInstance(context)
    private val resultsFile = File(context.filesDir, "results.json")
    private val savedQuestionsFile = File(context.filesDir, "saved_questions.json")
    private val savedQuestionFoldersFile = File(context.filesDir, "saved_question_folders.json")
    // Dated read-question log: date (yyyy-MM-dd) -> question ids read that day.
    // Lets the calendar show EXACT "questions read per day" (vs the old
    // in-memory batch-of-10 heuristic) and survives process restarts.
    private val readQuestionsByDateFile = File(context.filesDir, "read_questions_by_date.json")
    private val savedTopicsFile = File(context.filesDir, "saved_topics.json")
    private val settingsFile = File(context.filesDir, "settings.json")
    private val profileFile = File(context.filesDir, "profile.json")
    private val completedDosesFile = File(context.filesDir, "completed_doses.json")
    private val completedSyllabusFile = File(context.filesDir, "completed_syllabus.json")
    private val rememberedQuestionsFile = File(context.filesDir, "remembered_questions.json")
    private val rememberedTopicsFile = File(context.filesDir, "remembered_topics.json")
    private val readTopicsFile = File(context.filesDir, "read_topics.json")
    private val readQuestionsFile = File(context.filesDir, "read_questions.json")
    // Disk cache of the last published study plan + analysis. Saved on every
    // plan publish (real-time) so opening the study planner renders instantly
    // while the fresh plan rebuilds in the background.
    private val studyPlanCacheFile = File(context.filesDir, "study_plan_cache.json")
    private val countCacheFile = File(context.filesDir, "question_count_cache.json")
    private val dbStatsCacheFile = File(context.filesDir, "db_stats_cache.json")
    
    // Additional Content Persistence
    private val savedHistoryEventsFile = File(context.filesDir, "saved_history.json")
    private val readHistoryEventsFile = File(context.filesDir, "read_history.json")
    private val savedDidYouKnowFile = File(context.filesDir, "saved_dyk.json")
    private val readDidYouKnowFile = File(context.filesDir, "read_dyk.json")
    private val savedAuthorsFile = File(context.filesDir, "saved_authors.json")
    private val readAuthorsFile = File(context.filesDir, "read_authors.json")
    private val savedMathShortcutsFile = File(context.filesDir, "saved_shortcuts.json")
    private val readMathShortcutsFile = File(context.filesDir, "read_shortcuts.json")
    private val savedWordsFile = File(context.filesDir, "saved_words.json")
    private val readWordsFile = File(context.filesDir, "read_words.json")
    private val savedBanglaGrammarFile = File(context.filesDir, "saved_bn_grammar.json")
    private val readBanglaGrammarFile = File(context.filesDir, "read_bn_grammar.json")
    private val savedEnglishGrammarFile = File(context.filesDir, "saved_en_grammar.json")
    private val readEnglishGrammarFile = File(context.filesDir, "read_en_grammar.json")
    private val savedCurrentAffairsFile = File(context.filesDir, "saved_current_affairs.json")
    private val readCurrentAffairsFile = File(context.filesDir, "read_current_affairs.json")
    private val savedLiteraryWorksFile = File(context.filesDir, "saved_literary_works.json")
    private val readLiteraryWorksFile = File(context.filesDir, "read_literary_works.json")
    private val savedWarCrisisTreatyFile = File(context.filesDir, "saved_wct.json")
    private val readWarCrisisTreatyFile = File(context.filesDir, "read_wct.json")
    private val savedOrganizationsFile = File(context.filesDir, "saved_organizations.json")
    private val readOrganizationsFile = File(context.filesDir, "read_organizations.json")
    private val savedEquipmentFile = File(context.filesDir, "saved_equipment.json")
    private val readEquipmentFile = File(context.filesDir, "read_equipment.json")
    private val savedConfusedTermsFile = File(context.filesDir, "saved_confused_terms.json")
    private val readConfusedTermsFile = File(context.filesDir, "read_confused_terms.json")
    private val savedAcronymsFile = File(context.filesDir, "saved_acronyms.json")
    private val readAcronymsFile = File(context.filesDir, "read_acronyms.json")
    private val completedAjkerPoraFile = File(context.filesDir, "completed_ajker_pora.json")
    private val searchHistoryFile = File(context.filesDir, "search_history.json")
    private val searchHistoryTimestampsFile = File(context.filesDir, "search_history_timestamps.json")
    private val searchHistoryArchiveFile = File(context.filesDir, "search_history_archive.json")
    private val problematicQuestionsFile = File(context.filesDir, "problematic_questions.json")
    private val problematicTimestampsFile = File(context.filesDir, "problematic_timestamps.json")
    private val problematicArchiveFile = File(context.filesDir, "problematic_archive.json")
    private val savedVideosFile = File(context.filesDir, "saved_videos.json")
    private val watchHistoryFile = File(context.filesDir, "watch_history.json")
    // Per-day seen story strip ids: date (MM-dd) -> story ids viewed that day.
    // Lets the home "আজকের গল্প" strip show a gray ring for stories already
    // opened today (Instagram-style), resetting naturally each new day.
    private val seenStoriesFile = File(context.filesDir, "seen_stories.json")

    companion object {
        /** Read-log bucket for reads without a Learning-screen topic (question-bank browse). */
        const val UNKNOWN_READ_TOPIC = "~"
        private const val ARCHIVE_DAYS = 7
        private const val PREF_NAME = "bcs_guru_prefs"
        private const val KEY_MIGRATION_COMPLETE = "migration_complete"
        private const val KEY_TOUR_COMPLETED = "tour_completed"
        private const val KEY_POST_EXAM_HINT_COMPLETED = "post_exam_hint_completed"
        private const val KEY_PREVIOUS_NATIONAL_RANK = "previous_national_rank"
        // Last backup tracking
        private const val KEY_LAST_BACKUP_TIMESTAMP = "last_backup_timestamp"
        private const val KEY_LAST_BACKUP_SIZE = "last_backup_size"
        private const val KEY_LAST_BACKUP_FILE_NAME = "last_backup_file_name"
        // Auto-backup
        private const val KEY_AUTO_BACKUP_ENABLED = "auto_backup_enabled"
        private const val KEY_AUTO_BACKUP_INTERVAL_DAYS = "auto_backup_interval_days"
        // Backup password
        private const val KEY_BACKUP_PASSWORD_HASH = "backup_password_hash"
    }

    private val prefs = context.getSharedPreferences(PREF_NAME, Context.MODE_PRIVATE)

    fun isMigrationComplete(): Boolean {
        return prefs.getBoolean(KEY_MIGRATION_COMPLETE, false)
    }

    fun setMigrationComplete() {
        prefs.edit().putBoolean(KEY_MIGRATION_COMPLETE, true).apply()
    }

    fun isTourCompleted(): Boolean {
        return prefs.getBoolean(KEY_TOUR_COMPLETED, false)
    }

    fun setTourCompleted() {
        prefs.edit().putBoolean(KEY_TOUR_COMPLETED, true).apply()
    }

    fun resetTour() {
        prefs.edit().putBoolean(KEY_TOUR_COMPLETED, false).apply()
    }

    fun isPostExamHintCompleted(): Boolean {
        return prefs.getBoolean(KEY_POST_EXAM_HINT_COMPLETED, false)
    }

    fun setPostExamHintCompleted() {
        prefs.edit().putBoolean(KEY_POST_EXAM_HINT_COMPLETED, true).apply()
    }

    fun resetPostExamHint() {
        prefs.edit().putBoolean(KEY_POST_EXAM_HINT_COMPLETED, false).apply()
    }

    // ── Previous rank tracking (for rank-improvement animation) ──
    fun getPreviousNationalRank(): Int {
        return prefs.getInt(KEY_PREVIOUS_NATIONAL_RANK, -1) // -1 = no previous rank
    }

    fun savePreviousNationalRank(rank: Int) {
        prefs.edit().putInt(KEY_PREVIOUS_NATIONAL_RANK, rank).apply()
    }

    // ── Last Backup Tracking ──
    fun getLastBackupTimestamp(): Long {
        return prefs.getLong(KEY_LAST_BACKUP_TIMESTAMP, 0L)
    }

    fun getLastBackupFileSize(): Long {
        return prefs.getLong(KEY_LAST_BACKUP_SIZE, 0L)
    }

    fun getLastBackupFileName(): String {
        return prefs.getString(KEY_LAST_BACKUP_FILE_NAME, "") ?: ""
    }

    fun saveLastBackupInfo(timestamp: Long, fileSize: Long, fileName: String) {
        prefs.edit()
            .putLong(KEY_LAST_BACKUP_TIMESTAMP, timestamp)
            .putLong(KEY_LAST_BACKUP_SIZE, fileSize)
            .putString(KEY_LAST_BACKUP_FILE_NAME, fileName)
            .apply()
    }

    // ── Auto-Backup ──
    fun isAutoBackupEnabled(): Boolean {
        return prefs.getBoolean(KEY_AUTO_BACKUP_ENABLED, false)
    }

    fun setAutoBackupEnabled(enabled: Boolean) {
        prefs.edit().putBoolean(KEY_AUTO_BACKUP_ENABLED, enabled).apply()
    }

    fun getAutoBackupIntervalDays(): Int {
        return prefs.getInt(KEY_AUTO_BACKUP_INTERVAL_DAYS, 7) // Default: weekly
    }

    fun setAutoBackupIntervalDays(days: Int) {
        prefs.edit().putInt(KEY_AUTO_BACKUP_INTERVAL_DAYS, days.coerceIn(1, 30)).apply()
    }

    // ── Backup Password ──
    fun getBackupPasswordHash(): String {
        return prefs.getString(KEY_BACKUP_PASSWORD_HASH, "") ?: ""
    }

    fun isBackupPasswordSet(): Boolean = getBackupPasswordHash().isNotEmpty()

    fun setBackupPassword(password: String) {
        val hash = android.util.Base64.encodeToString(
            java.security.MessageDigest.getInstance("SHA-256").digest(password.toByteArray(Charsets.UTF_8)),
            android.util.Base64.NO_WRAP
        )
        prefs.edit().putString(KEY_BACKUP_PASSWORD_HASH, hash).apply()
    }

    fun verifyBackupPassword(password: String): Boolean {
        val storedHash = getBackupPasswordHash()
        if (storedHash.isEmpty()) return true // No password set = always valid
        val inputHash = android.util.Base64.encodeToString(
            java.security.MessageDigest.getInstance("SHA-256").digest(password.toByteArray(Charsets.UTF_8)),
            android.util.Base64.NO_WRAP
        )
        return storedHash == inputHash
    }

    fun clearBackupPassword() {
        prefs.edit().remove(KEY_BACKUP_PASSWORD_HASH).apply()
    }

    data class PersistentDbStats(val totalQuestions: Int, val totalTopics: Int)

    // Lightweight in-memory count cache (just integers, not full question objects).
    // ConcurrentHashMap: plan builds run on Dispatchers.Default coroutines while
    // UI reads happen on the main thread, so a plain HashMap could corrupt.
    private val countMemoMap = java.util.concurrent.ConcurrentHashMap<String, Int>()
    // ID-only per-path cache (avoids repeated DISTINCT-topic/subject scans when
    // the planner recomputes per-topic read progress — mirrors countMemoMap).
    private val questionIdsMemoMap = java.util.concurrent.ConcurrentHashMap<String, List<String>>()
    private var isCacheLoaded = false
    // Syllabus tree reference for path resolution (lightweight — just syllabus nodes)
    private var syllabusTree: List<SyllabusNode> = emptyList()
    // Cache of descendant topic names per syllabus path
    private val topicSetCache = java.util.concurrent.ConcurrentHashMap<String, Set<String>>()
    // Memoized synthetic bank trees (BCS / প্রাইমারি / এনটিআরসিএ) — the exam-set
    // list is queried once per bank and reused by every plan build + signature.
    private val bankTreeMemo = java.util.concurrent.ConcurrentHashMap<String, List<SyllabusNode>>()
    // Preloaded random question ID pools per subject for instant Model/Live exam generation
    // Map: syllabus subject name (e.g. "১. বাংলা ভাষা ও সাহিত্য") -> list of random IDs
    private var preloadedIdPools: Map<String, List<String>>? = null
    /** Default BCS Model Test distribution (fallback if user hasn't customized). */
    private val defaultModelTestDistribution = isr.offlineproject.bcsguru.model.defaultQuestionDistribution

    /**
     * The PREVIOUS default distribution (before the 200-mark rebalance).
     * Used only for a one-time migration: users who never customized their
     * model-test distribution have these old numbers persisted in settings.json
     * (the whole UserSettings object is serialized whenever ANY setting changes).
     * If the saved map still equals this legacy default, it is re-baselined to the
     * new default; genuinely customized distributions are left untouched.
     */
    private val legacyDefaultModelTestDistribution = mapOf(
        "১. বাংলা ভাষা ও সাহিত্য" to 35,
        "২. English Language & Literature" to 35,
        "৩. বাংলাদেশ বিষয়াবলি" to 30,
        "৪. আন্তর্জাতিক বিষয়াবলি" to 20,
        "৫. সাধারণ বিজ্ঞান" to 15,
        "৬. গাণিতিক যুক্তি" to 15,
        "৭. কম্পিউটার ও তথ্য প্রযুক্তি" to 15,
        "৮. ভূগোল, পরিবেশ ও দুর্যোগ ব্যবস্থাপনা" to 10,
        "৯. মানসিক দক্ষতা" to 15,
        "১০. নৈতিকতা, মূল্যবোধ ও সুশাসন" to 10
    )

    private var isInitialized = false
    private val _loadingStatus = kotlinx.coroutines.flow.MutableStateFlow(false)
    val loadingStatus: kotlinx.coroutines.flow.StateFlow<Boolean> = _loadingStatus

    private val _loadingProgress = kotlinx.coroutines.flow.MutableStateFlow(0f)
    val loadingProgress: kotlinx.coroutines.flow.StateFlow<Float> = _loadingProgress

    init {
        // Questions are loaded lazily from the database — no in-memory list.
    }

    suspend fun initializeMetadata() = kotlinx.coroutines.withContext(kotlinx.coroutines.Dispatchers.IO) {
        loadCountCache()
        isInitialized = true
    }

    suspend fun getPrimaryExams(): List<String> = kotlinx.coroutines.withContext(kotlinx.coroutines.Dispatchers.IO) {
        questionDb.getExamNamesByCategory("প্রাইমারি")
    }

    suspend fun getNtrcaExams(): List<String> = kotlinx.coroutines.withContext(kotlinx.coroutines.Dispatchers.IO) {
        questionDb.getExamNamesByCategory("এনটিআরসিএ")
    }

    suspend fun getJobSolutionExams(): List<String> = kotlinx.coroutines.withContext(kotlinx.coroutines.Dispatchers.IO) {
        questionDb.getExamNamesByCategory("জব সলিউশন")
    }

    suspend fun initialize() {
        if (isInitialized) return
        _loadingStatus.value = true
        kotlinx.coroutines.withContext(kotlinx.coroutines.Dispatchers.IO) {
            loadCountCache()
            
            // DB is pre-seeded from assets — always has data.
            // Ensure user questions are also imported if they exist.
            if (!questionDb.hasData()) {
                // Edge case: if the pre-seeded DB copy failed, import user questions only
                importUserQuestions()
            }
            _loadingProgress.value = 1.0f
            
            if (!isCacheLoaded) {
                preBuildSubjectCounts()
            }
        }
        isInitialized = true
        _loadingStatus.value = false
        // Kick off exam ID pool preloading in background (does not block initialization)
        kotlinx.coroutines.CoroutineScope(kotlinx.coroutines.Dispatchers.Default).launch {
            preloadExamIdPools()
        }
    }

    // --- Bengali Normalization Helpers ---
    fun normalizeBengali(text: String?): String {
        if (text == null) return ""
        return text.replace("\u09af\u09bc", "\u09df") // য + dot -> য়
                   .replace("\u09b0\u09bc", "\u09dc") // র + dot -> ড়
                   .replace("\u09a2\u09bc", "\u09dd") // ঢ + dot -> ঢ়
                   .replace("ী", "ি") // Dirgho-I -> Hrossho-I
                   .replace("ূ", "ু") // Dirgho-U -> Hrossho-U
                   .trim()
    }

    fun normalizeDigits(text: String): String {
        return text.replace('০', '0')
            .replace('১', '1')
            .replace('২', '2')
            .replace('৩', '3')
            .replace('৪', '4')
            .replace('৫', '5')
            .replace('৬', '6')
            .replace('৭', '7')
            .replace('৮', '8')
            .replace('৯', '9')
    }

    private val numberPrefixRegex = Regex("^[০-৯0-9]+\\\\.\\\\s*")
    private val normalizationCache = java.util.concurrent.ConcurrentHashMap<String, String>()

    fun stripNumberPrefix(text: String): String {
        return normalizationCache.getOrPut(text) {
            val stripped = text.replace(numberPrefixRegex, "")
            normalizeBengali(stripped)
        }
    }

    // Subject aliases for matching between different naming conventions (English ↔ Bangla)
    private val subjectAliases = mapOf(
        "english language & literature" to "ইংরেজি ভাষা ও সাহিত্য",
        "ইংরেজি ভাষা ও সাহিত্য" to "english language & literature",
        "bcs" to "বিসিএস",
        "বিসিএস প্রিলিমিনারি" to "বিসিএস",
        "primary" to "প্রাইমারি",
        "ntrca" to "এনটিআরসিএ",
        "bank" to "ব্যাংক",
        "nsi" to "এনএসআই",
        "ministry" to "মন্ত্রণালয়",
        "non-cadre" to "নন-ক্যাডার",
        "others" to "অন্যান্য"
    )

    fun matchesMetadata(dbValue: String?, queryValue: String?): Boolean {
        if (dbValue == null || queryValue == null) return dbValue == queryValue
        val cleanDb = stripNumberPrefix(dbValue)
        val cleanQuery = stripNumberPrefix(queryValue)
        
        if (cleanDb == cleanQuery) return true
        
        // Check aliases (case-insensitive for English matching)
        val dbLower = cleanDb.lowercase()
        val queryLower = cleanQuery.lowercase()
        val aliasForDb = subjectAliases[dbLower]
        val aliasForQuery = subjectAliases[queryLower]
        
        return aliasForDb?.lowercase() == queryLower || aliasForQuery?.lowercase() == dbLower
    }

    /**
     * Set the syllabus tree so that path resolution can find descendant topic names.
     * Must be called after the syllabus is loaded.
     */
    fun setSyllabusTree(tree: List<SyllabusNode>) {
        syllabusTree = tree
        topicSetCache.clear()
    }

    /**
     * The syllabus tree last set via [setSyllabusTree] (empty until the
     * ViewModel loads it). Lets the notification generator build the same
     * hybrid topic+bank plan the app shows — no need to re-parse the JSON.
     */
    fun getStoredSyllabusTree(): List<SyllabusNode> = syllabusTree

    /**
     * Collect all topic titles from a syllabus node and its descendants,
     * including the node's own title. DB questions sometimes use the group
     * title (e.g. "ধ্বনি ও বর্ণ") while the tree stores finer leaves under it,
     * so we union both levels to maximize matches.
     */
    private fun collectDescendantTopics(node: SyllabusNode): Set<String> {
        val result = mutableSetOf<String>()
        result.add(stripNumberPrefix(node.title))
        node.children?.forEach { child ->
            result.addAll(collectDescendantTopics(child))
        }
        return result
    }

    /**
     * Resolve a syllabus path to the set of leaf topic names under it.
     *
     * Walks the tree level-by-level. As a defensive fallback, if a segment is
     * not found at the expected depth (e.g. a caller passed a shortened path
     * like [subject, topic] that skips the category level), we search the whole
     * subtree below the last matched node for the title before giving up.
     */
    private fun getTopicsForPath(path: List<String>): Set<String>? {
        val cacheKey = path.joinToString("|")
        topicSetCache[cacheKey]?.let { return it }

        var currentNodes = syllabusTree
        var lastNode: SyllabusNode? = null
        for (i in path.indices) {
            val title = path[i]
            val cleanTitle = stripNumberPrefix(title)
            // Defensive fallback: if the title isn't at the expected depth, search
            // the subtree under the last matched node (or the whole tree if none)
            // at any depth — handles shortened paths from older callers.
            val node = currentNodes.find { stripNumberPrefix(it.title) == cleanTitle }
                ?: deepSearchTitle(lastNode?.let { listOf(it) } ?: syllabusTree, cleanTitle)
                ?: return null
            lastNode = node
            if (i == path.size - 1) {
                val topics = collectDescendantTopics(node)
                topicSetCache[cacheKey] = topics
                return topics
            }
            currentNodes = node.children ?: return null
        }
        return null
    }

    /** Depth-first search for a node whose stripped title matches, at any depth. */
    private fun deepSearchTitle(nodes: List<SyllabusNode>, cleanTitle: String): SyllabusNode? {
        for (n in nodes) {
            if (stripNumberPrefix(n.title) == cleanTitle) return n
            n.children?.let { deepSearchTitle(it, cleanTitle)?.let { return it } }
        }
        return null
    }

    private fun matchesPath(q: Question, path: List<String>): Boolean {
        if (path.isEmpty()) return true
        
        if (!matchesMetadata(q.subject, path[0])) return false
        if (path.size == 1) return true
        
        val descendantTopics = getTopicsForPath(path)
        if (descendantTopics != null && descendantTopics.isNotEmpty()) {
            val qTopic = q.topic?.let { stripNumberPrefix(it) } ?: return false
            return descendantTopics.contains(qTopic)
        }
        
        if (path.size >= 2 && q.category != null && matchesMetadata(q.category, path[1])) {
            if (path.size == 2) return true
            if (path.size >= 3 && q.subcategory != null && matchesMetadata(q.subcategory, path[2])) {
                if (path.size == 3) return true
                if (path.size >= 4 && q.topic != null) return matchesMetadata(q.topic, path[3])
            }
        }
        
        val lastElement = path.last()
        // Bank exam sets carry the set name in topic (BCS/প্রাইমারি) or, when the
        // topic column is empty (এনটিআরসিএ), in exam_name — match either so a
        // path like [subject, "এনটিআরসিএ ৯তম কলেজ ২০১৩"] resolves.
        val topicMatch = q.topic != null && matchesMetadata(q.topic, lastElement)
        val examMatch = q.examName != null && matchesMetadata(q.examName, lastElement)
        return topicMatch || examMatch
    }

    // --- Profile & Settings ---
    fun getUserProfile(): UserProfile {
        return if (profileFile.exists()) {
            try {
                gson.fromJson(profileFile.readText(), UserProfile::class.java) ?: UserProfile("BCS Candidate", "Beginner")
            } catch (e: Exception) {
                UserProfile("BCS Candidate", "Beginner")
            }
        } else UserProfile("BCS Candidate", "Beginner")
    }

    fun saveUserProfile(profile: UserProfile) {
        profileFile.writeText(gson.toJson(profile))
    }

    fun getSettings(): UserSettings {
        val rawText = if (settingsFile.exists()) {
            try { settingsFile.readText() } catch (e: Exception) { null }
        } else null
        val settings = if (rawText != null) {
            try {
                gson.fromJson(rawText, UserSettings::class.java) ?: UserSettings()
            } catch (e: Exception) {
                UserSettings()
            }
        } else UserSettings()

        // New-field migration: plain Gson leaves missing keys at the JVM default
        // (false), not the Kotlin default — so an existing settings.json without
        // the new key would silently load haptics OFF despite the default ON.
        val migrated = if (rawText != null && !rawText.contains("\"hapticFeedback\"")) {
            settings.copy(hapticFeedback = true)
        } else settings

        // TTS preference migration: plain Gson leaves missing Float/String keys
        // at the JVM default (0f / null), so older saves would load a silent 0x
        // speech rate and a null voice. Treat a missing or null voice as the
        // defaults (Bengali voice, normal speed & pitch).
        val migratedTts = if (rawText != null &&
            (!rawText.contains("\"ttsVoice\"") || migrated.ttsVoice == null || migrated.ttsSpeechRate <= 0f)
        ) {
            migrated.copy(ttsVoice = "bn", ttsSpeechRate = 1f, ttsPitch = 1f)
        } else migrated

        // In-app engine migration: plain Gson leaves missing Boolean keys at
        // false, but the bundled engine should be ON by default (it ships in
        // the APK). Only explicit saves written after this setting existed can
        // turn it off.
        val migratedInApp = if (rawText != null && !rawText.contains("\"ttsUseInAppEngine\"")) {
            migratedTts.copy(ttsUseInAppEngine = true)
        } else migratedTts

        // Dynamic-splash migration: plain Gson leaves a missing Boolean key at
        // false, but the dynamic splash should be ON by default (it ships in
        // the APK). Only explicit saves written after this setting existed can
        // turn it off.
        val migratedSplash = if (rawText != null && !rawText.contains("\"showDynamicSplash\"")) {
            migratedInApp.copy(showDynamicSplash = true)
        } else migratedInApp

        // Story-card migration: same rule as the dynamic splash — a missing key
        // (older save) means the home story strip should be ON by default.
        val migratedStory = if (rawText != null && !rawText.contains("\"showStoryCard\"")) {
            migratedSplash.copy(showStoryCard = true)
        } else migratedSplash

        // Batch-reading migration: plain Gson leaves missing Boolean keys at
        // false, but both batch-reading shuffles should be ON by default. Only
        // explicit saves written after these settings existed can turn them off.
        val migratedBatch = if (rawText != null &&
            (!rawText.contains("\"batchReadingShuffle\"") ||
             !rawText.contains("\"batchReadingShuffleOptions\""))
        ) {
            migratedStory.copy(
                batchReadingShuffle = if (!rawText.contains("\"batchReadingShuffle\"")) true else migratedStory.batchReadingShuffle,
                batchReadingShuffleOptions = if (!rawText.contains("\"batchReadingShuffleOptions\"")) true else migratedStory.batchReadingShuffleOptions
            )
        } else migratedStory

        // Simple-home migration: the ডেইলি ডোজ section didn't exist when existing
        // users saved their section list — insert it right after "আজকের পড়া"
        // (TODAYS_STUDY_PLAN) so it appears exactly under that card. A missing
        // key (older save) keeps the default list, which already includes it.
        val migratedSections = run {
            val base = migratedBatch.simpleHomeSections
                ?: isr.offlineproject.bcsguru.model.HomeSection.defaultNames
            val updated = base.toMutableList()
            if (!updated.contains(isr.offlineproject.bcsguru.model.HomeSection.DAILY_DOSE.name)) {
                val insertAt = (updated.indexOf(
                    isr.offlineproject.bcsguru.model.HomeSection.TODAYS_STUDY_PLAN.name
                ) + 1).coerceIn(0, updated.size)
                updated.add(insertAt, isr.offlineproject.bcsguru.model.HomeSection.DAILY_DOSE.name)
            }
            migratedBatch.copy(simpleHomeSections = updated)
        }

        // Study-plan bank migration: "সব" (all banks) IS a real option again,
        // so only genuinely unknown values (e.g. an old typo) are normalized to
        // BCS at the source — every consumer (plan builders, screens,
        // notifications) sees a bank key it understands.
        val migratedBank = if (migratedSections.studyPlanBank != null &&
            migratedSections.studyPlanBank != "BCS" &&
            migratedSections.studyPlanBank != "প্রাইমারি" &&
            migratedSections.studyPlanBank != "এনটিআরসিএ" &&
            migratedSections.studyPlanBank != "সব"
        ) {
            migratedSections.copy(studyPlanBank = "BCS")
        } else migratedSections

        // Canonicalize saved keys (old spellings like "English Language and Literature",
        // "আন্তজার্তিক", "সু-শাসন") onto the canonical syllabus keys so generation matches
        // cleanly and the editor never shows duplicate rows.
        val canonical = isr.offlineproject.bcsguru.model.canonicalizeDistribution(migratedBank.questionDistribution)
        // One-time migration: if the saved distribution is exactly the old default
        // (i.e. the user never customized it), re-baseline to the new 200-mark default.
        // Any user-customized distribution differs from the legacy map and is preserved.
        if (canonical == legacyDefaultModelTestDistribution) {
            return migratedBank.copy(questionDistribution = isr.offlineproject.bcsguru.model.defaultQuestionDistribution)
        }
        return migratedBank.copy(questionDistribution = canonical)
    }

    @Synchronized
    fun saveSettings(settings: UserSettings) {
        settingsFile.writeText(gson.toJson(settings))
    }

    // ── Study plan disk cache ──

    /**
     * Persisted snapshot of the last published plan + analysis. [signature] is
     * the plan-input fingerprint it was built from — on app start we publish it
     * instantly and, when the signature still matches current inputs, skip the
     * heavy rebuild entirely.
     */
    data class StudyPlanCache(
        val plan: StudyPlan? = null,
        val analysis: PreparationAnalysis? = null,
        val savedAt: Long = 0,
        val signature: String = "",
        // Structural-input fingerprint (same fields as [signature] minus
        // syllabusTotalQuestions). The startup fast boot only reuses the cached
        // plan when THIS matches current inputs — the full signature can't
        // serve that check because syllabusTotalQuestions is still 0 early at
        // boot. Old cache files carry "" and trigger one rebuild.
        val structureSignature: String = ""
    )

    /** Save the current plan + analysis to disk (called on every publish). */
    fun saveStudyPlanCache(
        plan: StudyPlan?,
        analysis: PreparationAnalysis?,
        signature: String = "",
        structureSignature: String = ""
    ) {
        try {
            if (plan == null) return
            studyPlanCacheFile.writeText(
                gson.toJson(
                    StudyPlanCache(
                        plan, analysis, System.currentTimeMillis(), signature, structureSignature
                    )
                )
            )
        } catch (e: Exception) {
            // Cache is best-effort — a failed write never blocks the app.
        }
    }

    /** Load the last saved plan snapshot, or null when absent/corrupt. */
    fun loadStudyPlanCache(): StudyPlanCache? {
        if (!studyPlanCacheFile.exists()) return null
        return try {
            gson.fromJson(studyPlanCacheFile.readText(), StudyPlanCache::class.java)
        } catch (e: Exception) {
            null
        }
    }

    /** Delete the persisted plan snapshot (used by the plan-reset flow). */
    fun clearStudyPlanCache() {
        try {
            if (studyPlanCacheFile.exists()) studyPlanCacheFile.delete()
        } catch (e: Exception) { }
    }

    // --- Data Loading ---
    /**
     * Import only user-created questions into the pre-seeded DB.
     * Called on first launch or after user question modifications.
     */
    private fun importUserQuestions() {
        val userFile = File(context.filesDir, "user_questions.json")
        if (!userFile.exists()) return
        
        val userQuestions: List<Question> = try {
            val jsonString = userFile.readText()
            val listType = object : TypeToken<List<Question>>() {}.type
            gson.fromJson(jsonString, listType) ?: emptyList()
        } catch (e: Exception) {
            emptyList()
        }
        
        if (userQuestions.isNotEmpty()) {
            kotlinx.coroutines.CoroutineScope(kotlinx.coroutines.Dispatchers.IO).launch {
                questionDb.insertAll(userQuestions)
            }
        }
        saveDbStatsCache()
    }

    @Synchronized
    private fun loadQuestions() {
        // On the pre-seeded DB, the main questions are already in the database.
        // This method now only handles user questions that may have been added.
        _loadingProgress.value = 1.0f
        importUserQuestions()
    }

    fun getCachedDbStats(): PersistentDbStats? {
        if (!dbStatsCacheFile.exists()) return null
        return try {
            gson.fromJson(dbStatsCacheFile.readText(), PersistentDbStats::class.java)
        } catch (e: Exception) { null }
    }

    private fun saveDbStatsCache() {
        try {
            val stats = PersistentDbStats(
                totalQuestions = questionDb.count(),
                totalTopics = questionDb.countDistinctTopics()
            )
            dbStatsCacheFile.writeText(gson.toJson(stats))
        } catch (e: Exception) { e.printStackTrace() }
    }

    /**
     * Returns ALL questions from the database.
     * This allocates ~44k Question objects temporarily, which will be GC'd after use.
     * Prefer targeted query methods (getQuestionsByPath, getQuestionsByIds, search, etc.)
     * for better performance and memory efficiency.
     */
    fun getAllQuestions(): List<Question> = questionDb.getAllQuestions()

    // --- Persistent Count Cache ---
    private fun loadCountCache() {
        if (!countCacheFile.exists()) {
            isCacheLoaded = false
            return
        }
        try {
            val json = countCacheFile.readText()
            val type = object : TypeToken<Map<String, Int>>() {}.type
            val cached: Map<String, Int>? = gson.fromJson(json, type)
            if (cached != null && cached.isNotEmpty()) {
                countMemoMap.clear()
                countMemoMap.putAll(cached)
                isCacheLoaded = true
            }
        } catch (e: Exception) {
            e.printStackTrace()
            isCacheLoaded = false
        }
    }

    fun saveCountCache() {
        try {
            countCacheFile.writeText(gson.toJson(countMemoMap))
        } catch (e: Exception) {
            e.printStackTrace()
        }
    }

    private fun preBuildSubjectCounts() {
        val subjects = questionDb.getDistinctSubjects()
        subjects.forEach { subject ->
            getQuestionsCountBySubject(subject)
        }
        saveCountCache()
    }

    /**
     * Rebuild all question counts across the full syllabus tree with progress callback.
     */
    fun rebuildAllCounts(
        syllabusTree: List<SyllabusNode>,
        onProgress: (Float, String) -> Unit
    ): Int {
        countMemoMap.clear()
        normalizationCache.clear()
        bankTreeMemo.clear()

        val allPaths = mutableListOf<Pair<List<String>, String>>()
        fun collectPaths(nodes: List<SyllabusNode>, parentPath: List<String>) {
            nodes.forEach { node ->
                val fullPath = parentPath + node.title
                allPaths.add(fullPath to node.title)
                node.children?.let { collectPaths(it, fullPath) }
            }
        }
        collectPaths(syllabusTree, emptyList())

        val total = allPaths.size
        if (total == 0) return 0

        allPaths.forEachIndexed { index, (path, label) ->
            getQuestionsCountByPath(path)
            onProgress((index + 1).toFloat() / total, label)
        }

        saveCountCache()
        return total
    }

    fun clearCache() {
        countMemoMap.clear()
        questionIdsMemoMap.clear()
        normalizationCache.clear()
        topicSetCache.clear()
        bankTreeMemo.clear()
        preloadedIdPools = null
        isCacheLoaded = false
        if (countCacheFile.exists()) countCacheFile.delete()
    }

    // --- Search ---
    fun search(
        query: String,
        subject: String? = null,
        difficulty: String? = null,
        importance: String? = null
    ): List<Question> {
        if (query.isBlank() && subject == null && difficulty == null && importance == null) return emptyList()
        
        val normalizedQuery = BanglaSearchUtils.normalize(query)
        val keywords = if (normalizedQuery.isBlank()) emptyList() else normalizedQuery.split(Regex("[\\s,।?|!()]+")).filter { it.isNotEmpty() }
        
        if (keywords.isEmpty() && subject == null && difficulty == null && importance == null) return emptyList()
        
        // Use DB keyword search when there are keywords
        if (keywords.isNotEmpty()) {
            val dbResults = questionDb.searchByKeywords(keywords, subject, difficulty, importance)
            
            // Score and rank results
            return dbResults.map { q ->
                var score = 0
                val qNorm = BanglaSearchUtils.normalize(q.question)
                
                keywords.forEach { word ->
                    if (qNorm.contains(word)) score += 20
                    else score += 5
                }
                
                if (qNorm.contains(normalizedQuery)) score += 100
                
                when (q.importance?.lowercase()) {
                    "most important" -> score += 15
                    "important" -> score += 5
                }
                
                q to score
            }
            .sortedByDescending { it.second }
            .take(100)
            .map { it.first }
            .toList()
        }
        
        // No keywords — filter by metadata only
        return questionDb.getQuestionsByMetadata(
            subject = subject,
            topic = if (keywords.isEmpty() && (subject != null || difficulty != null || importance != null)) null else null,
            examName = null
        ).let { results ->
            // Apply difficulty/importance filter in memory (DB exact match may not handle aliases)
            if (difficulty != null || importance != null) {
                results.filter { q ->
                    val matchDifficulty = difficulty == null || q.difficulty.equals(difficulty, ignoreCase = true)
                    val matchImportance = importance == null || q.importance?.equals(importance, ignoreCase = true) == true
                    matchDifficulty && matchImportance
                }
            } else results
        }.take(100)
    }

    // --- Hierarchical Counting (Memoized) ---
    fun getQuestionsCountBySubject(subject: String): Int {
        val cleanSubject = stripNumberPrefix(subject)
        return countMemoMap.getOrPut("SUBJ_$cleanSubject") {
            // Try to find the exact subject in the DB first, then try alias matching
            val exactCount = questionDb.countBySubject(subject)
            if (exactCount > 0) {
                exactCount
            } else {
                // Try alias matching by scanning DB subjects
                val allDbSubjects = questionDb.getDistinctSubjects()
                val matchingSubject = allDbSubjects.find { matchesMetadata(it, subject) }
                if (matchingSubject != null) questionDb.countBySubject(matchingSubject) else 0
            }
        }
    }

    fun getQuestionsCountByPath(path: List<String>): Int {
        if (path.isEmpty()) return questionDb.count()

        // Bank exam-set paths like [বিসিএস প্রিলিমিনারি, "10th-BCS"] resolve in a
        // single indexed COUNT query — loading the bank's ~5000 questions into
        // memory per exam set (as the generic fallback does) made plan builds
        // take minutes.
        val bankCat = bankCategoryForPath(path)
        if (bankCat != null) {
            return countMemoMap.getOrPut("BANK_${bankCat}|${path[1]}") {
                questionDb.countByCategoryAndExamName(bankCat, path[1])
            }
        }

        val key = "PATH_${path.joinToString("|")}"
        return countMemoMap.getOrPut(key) {
            if (path.size == 1) {
                getQuestionsCountBySubject(path[0])
            } else {
                // For deeper paths, resolve via syllabus tree
                val allDbSubjects = questionDb.getDistinctSubjects()
                val matchingSubject = allDbSubjects.find { matchesMetadata(it, path[0]) }
                val descendantTopics = getTopicsForPath(path)
                if (descendantTopics != null && descendantTopics.isNotEmpty()) {
                    // One DISTINCT scan shared by all descendant topics (it used
                    // to run inside the per-topic loop — a full-table scan per
                    // topic, which is what made syllabus-wide builds crawl).
                    val dbTopics = questionDb.getDistinctTopics()
                    descendantTopics.sumOf { topic ->
                        val matchingTopic = dbTopics.find { stripNumberPrefix(it) == topic }
                        if (matchingTopic != null) {
                            if (matchingSubject != null) {
                                questionDb.countBySubjectAndTopic(matchingSubject, matchingTopic)
                            } else {
                                questionDb.countByTopic(matchingTopic)
                            }
                        } else 0
                    }
                } else {
                    // Fallback: count by subject and filter in memory (shallow path)
                    if (matchingSubject != null) {
                        val subjectQuestions = questionDb.getQuestionsBySubject(matchingSubject)
                        subjectQuestions.count { q -> matchesPath(q, path) }
                    } else 0
                }
            }
        }
    }

    fun getQuestionsByPath(path: List<String>): List<Question> {
        if (path.isEmpty()) return questionDb.getAllQuestions()

        // Bank exam-set paths: one indexed query instead of loading the whole
        // subject and filtering in memory.
        val bankCat = bankCategoryForPath(path)
        if (bankCat != null) return questionDb.getQuestionsByCategoryAndExamName(bankCat, path[1])

        val allDbSubjects = questionDb.getDistinctSubjects()
        val matchingSubject = allDbSubjects.find { matchesMetadata(it, path[0]) }

        if (path.size == 1) {
            // Query by subject with alias matching
            return if (matchingSubject != null) questionDb.getQuestionsBySubject(matchingSubject) else emptyList()
        }
        
        // For deeper paths, try topic-based resolution
        val descendantTopics = getTopicsForPath(path)
        if (descendantTopics != null && descendantTopics.isNotEmpty()) {
            val dbTopics = questionDb.getDistinctTopics()
            val results = descendantTopics.flatMap { topic ->
                val matchingTopic = dbTopics.find { stripNumberPrefix(it) == topic }
                if (matchingTopic != null) {
                    if (matchingSubject != null) {
                        questionDb.getQuestionsBySubjectAndTopic(matchingSubject, matchingTopic)
                    } else {
                        questionDb.getQuestionsByTopic(matchingTopic)
                    }
                } else emptyList()
            }
            if (results.isNotEmpty()) return enrichWithQuestionBankSources(results)
        }
        
        // Fallback: query by subject and filter with matchesPath
        if (matchingSubject == null) return emptyList()
        return enrichWithQuestionBankSources(
            questionDb.getQuestionsBySubject(matchingSubject).filter { q -> matchesPath(q, path) }
        )
    }

    private fun enrichWithQuestionBankSources(questions: List<Question>): List<Question> {
        val missingTexts = questions.filter { it.examName.isNullOrBlank() }.map { it.question }
        if (missingTexts.isEmpty()) return questions
        val sources = questionDb.findQuestionBankSources(missingTexts)
        if (sources.isEmpty()) return questions
        return questions.map { q ->
            if (!q.examName.isNullOrBlank()) q
            else {
                val found = sources[q.question]
                if (found != null) {
                    q.copy(
                        examName = found.first,
                        examDate = q.examDate?.takeIf { it.isNotBlank() } ?: found.second
                    )
                } else q
            }
        }
    }

    /**
     * Lightweight ID-only variant of [getQuestionsByPath]: resolves the same
     * descendant topics but returns just question IDs (no full rows), so the
     * planner can count how many of a topic's questions were read against the
     * read-id set without loading entire Question objects.
     */
    fun getQuestionIdsByPath(path: List<String>): List<String> {
        val key = "IDS_${path.joinToString("|")}"
        questionIdsMemoMap[key]?.let { return it }

        val result = resolveQuestionIdsByPath(path)
        questionIdsMemoMap[key] = result
        return result
    }

    /**
     * Un-memoized resolution behind [getQuestionIdsByPath] — resolved once and
     * cached per path so repeated planner recomputes skip the DISTINCT scans.
     */
    private fun resolveQuestionIdsByPath(path: List<String>): List<String> {
        if (path.isEmpty()) return questionDb.getAllQuestions().map { it.id }

        // Bank exam-set paths: one indexed ID query instead of loading the whole
        // subject's rows into memory.
        val bankCat = bankCategoryForPath(path)
        if (bankCat != null) return questionDb.getQuestionIdsByCategoryAndExamName(bankCat, path[1])

        val allDbSubjects = questionDb.getDistinctSubjects()
        val matchingSubject = allDbSubjects.find { matchesMetadata(it, path[0]) }

        if (path.size == 1) {
            return if (matchingSubject != null) questionDb.getQuestionIdsBySubject(matchingSubject) else emptyList()
        }

        val descendantTopics = getTopicsForPath(path)
        if (descendantTopics != null && descendantTopics.isNotEmpty()) {
            val dbTopics = questionDb.getDistinctTopics()
            val ids = descendantTopics.flatMap { topic ->
                val matchingTopic = dbTopics.find { stripNumberPrefix(it) == topic }
                if (matchingTopic != null) {
                    if (matchingSubject != null) {
                        questionDb.getQuestionIdsBySubjectAndTopic(matchingSubject, matchingTopic)
                    } else {
                        questionDb.getQuestionIdsByTopic(matchingTopic)
                    }
                } else emptyList()
            }
            if (ids.isNotEmpty()) return ids.distinct()
        }

        // Fallback: load the subject's questions once, filter with matchesPath,
        // then keep only the ids (matchesPath needs the full row — cheap here
        // because it runs once per question in memory, not per-id queries).
        if (matchingSubject == null) return emptyList()
        return questionDb.getQuestionsBySubject(matchingSubject)
            .filter { q -> matchesPath(q, path) }
            .map { it.id }
    }

    // --- Exam Generation ---
    fun generateTest(
        mode: String, 
        subjectName: String? = null, 
        topic: String? = null, 
        path: List<String>? = null,
        wrongIds: List<String> = emptyList(),
        questionFilter: String = "All",
        category: String? = null,
        examName: String? = null,
        count: Int = 20,
        distribution: Map<String, Int>? = null
    ): List<Question> {
        val result = when (mode) {
            "Model" -> generateModelTest(200, distribution)
            "Live" -> generateModelTest(100, distribution)
            "Real" -> {
                if (category != null && examName != null) {
                    // Exam sets are typically ~200 questions — loading all is fine
                    questionDb.getQuestionsByCategoryAndExamName(category, examName).shuffled()
                } else generateModelTest(200)
            }
            "Practice" -> {
                val oversample = (count * 3).coerceAtMost(300)
                val baseFiltered = if (category != null && examName != null) {
                    // Bank exam-set practice: sample only from that set.
                    questionDb.getQuestionsByCategoryAndExamName(category, examName)
                        .shuffled().take(oversample)
                } else if (path != null && path.isNotEmpty()) {
                    // Use random sampling per topic instead of loading all
                    sampleRandomQuestionsForPath(path, oversample)
                } else if (topic != null) {
                    sampleRandomQuestionsByTopic(topic, oversample)
                } else if (subjectName != null && subjectName != "All") {
                    sampleRandomQuestionsBySubject(subjectName, oversample)
                } else {
                    questionDb.getRandomQuestions(count.coerceAtMost(100))
                }

                val practicedIds = if (questionFilter != "All") {
                    getResults().flatMap { it.correctIds + it.wrongIds }.toSet()
                } else emptySet()

                val finalFiltered = when (questionFilter) {
                    "Practiced" -> baseFiltered.filter { practicedIds.contains(it.id) }
                    "Unpracticed" -> baseFiltered.filter { !practicedIds.contains(it.id) }
                    else -> baseFiltered
                }
                finalFiltered.shuffled().take(count)
            }
            "Topic Booster" -> {
                val targetCount = count.coerceAtLeast(50)
                val oversample = (targetCount * 3).coerceAtMost(300)
                val filtered = if (topic != null) {
                    sampleRandomQuestionsByTopic(topic, oversample)
                } else if (subjectName != null && subjectName != "All") {
                    sampleRandomQuestionsBySubject(subjectName, oversample)
                } else {
                    questionDb.getRandomQuestions(targetCount)
                }
                filtered.shuffled().take(targetCount)
            }
            "Job Solution" -> {
                // Job Solution returns ALL questions for browsing (not an exam)
                if (category != null && examName != null) {
                    questionDb.getQuestionsByCategoryAndExamName(category, examName)
                } else emptyList()
            }
            "Weak Area Recovery" -> {
                val base = if (wrongIds.isNotEmpty()) {
                    questionDb.getQuestionsByIds(wrongIds).shuffled()
                } else {
                    questionDb.getRandomQuestions(count.coerceAtLeast(20)) 
                }
                if (count > 0) base.take(count) else base
            }
            "Quick Sprint" -> questionDb.getRandomQuestions(count.coerceAtMost(10))
            else -> questionDb.getRandomQuestions(count)
        }
        return result
    }

    /**
     * Random-sampling helpers for exam generation.
     * Uses SQL ORDER BY RANDOM() LIMIT 3*count to keep allocations proportional
     * to the exam size, not the subject/topic size.
     */
    fun sampleRandomQuestionsBySubject(subject: String, count: Int): List<Question> {
        val allDbSubjects = questionDb.getDistinctSubjects()
        val matchingSubject = allDbSubjects.find { matchesMetadata(it, subject) } ?: return emptyList()
        return questionDb.getRandomQuestionsBySubject(matchingSubject, count)
    }

    fun sampleRandomQuestionsByTopic(topic: String, count: Int): List<Question> {
        // Try exact topic match first, then normalized
        var result = questionDb.getRandomQuestionsByTopic(topic, count)
        if (result.isNotEmpty()) return result
        
        val cleanTopic = stripNumberPrefix(topic)
        val allTopics = questionDb.getDistinctTopics()
        val matchingTopic = allTopics.find { stripNumberPrefix(it) == cleanTopic }
        return if (matchingTopic != null) questionDb.getRandomQuestionsByTopic(matchingTopic, count) else emptyList()
    }

    fun sampleRandomQuestionsForPath(path: List<String>, count: Int): List<Question> {
        // Resolve path to descendant topics
        if (path.size == 1) return sampleRandomQuestionsBySubject(path[0], count)
        
        val allDbSubjects = questionDb.getDistinctSubjects()
        val matchingSubject = allDbSubjects.find { matchesMetadata(it, path[0]) }
        val descendantTopics = getTopicsForPath(path)
        if (descendantTopics != null && descendantTopics.isNotEmpty()) {
            val allTopics = questionDb.getDistinctTopics()
            val perTopic = (count / descendantTopics.size).coerceAtLeast(5)
            val results = descendantTopics.flatMap { topic ->
                val matchingTopic = allTopics.find { stripNumberPrefix(it) == topic }
                if (matchingTopic != null) {
                    if (matchingSubject != null) {
                        questionDb.getRandomQuestionsBySubjectAndTopic(matchingSubject, matchingTopic, perTopic)
                    } else {
                        questionDb.getRandomQuestionsByTopic(matchingTopic, perTopic)
                    }
                } else emptyList()
            }
            if (results.isNotEmpty()) return results
        }
        
        // Fallback: sample by subject
        return sampleRandomQuestionsBySubject(path[0], count)
    }

    /**
     * Preload random question ID pools for Model/Live exam subjects.
     * Runs at app startup in background after DB initialization.
     * IDs are tiny (~16 bytes each), so 600*10 = ~96KB prefetched — negligible memory.
     */
    private fun preloadExamIdPools() {
        val pools = mutableMapOf<String, List<String>>()
        val dbSubjects = questionDb.getDistinctSubjects()
        for ((subject, _) in defaultModelTestDistribution) {
            val matchingSubject = dbSubjects.find { matchesMetadata(it, subject) }
            if (matchingSubject != null) {
                // Preload up to 600 random IDs per subject (200 questions * 3x oversample)
                val ids = questionDb.getRandomQuestionIdsBySubject(matchingSubject, 600)
                pools[subject] = ids
            }
        }
        preloadedIdPools = pools
    }

    private fun queryQuestionsBySubject(subject: String): List<Question> {
        val allDbSubjects = questionDb.getDistinctSubjects()
        val matchingSubject = allDbSubjects.find { matchesMetadata(it, subject) }
        return if (matchingSubject != null) questionDb.getQuestionsBySubject(matchingSubject) else emptyList()
    }

    private fun queryQuestionsByTopic(topic: String): List<Question> {
        // Try exact topic match first, then try normalized match via all topics
        val topicResults = questionDb.getQuestionsByTopic(topic)
        if (topicResults.isNotEmpty()) return topicResults
        
        // Try normalized matching
        val cleanTopic = stripNumberPrefix(topic)
        val allTopics = questionDb.getDistinctTopics()
        val matchingTopic = allTopics.find { stripNumberPrefix(it) == cleanTopic }
        return if (matchingTopic != null) questionDb.getQuestionsByTopic(matchingTopic) else emptyList()
    }

    fun generateModelTest(totalMarks: Int, distribution: Map<String, Int>? = null): List<Question> {
        val dist = distribution ?: defaultModelTestDistribution
        val totalFromDist = dist.values.sum().coerceAtLeast(1)
        val scaler = totalMarks.toFloat() / totalFromDist.toFloat()

        // Fast path: use preloaded random ID pools (launches instantly, no DB RANDOM() call)
        val pools = preloadedIdPools
        if (pools != null && distribution == null) {
            // Only use preloaded pools with default distribution
            val allIds = mutableListOf<String>()
            dist.forEach { (subject, marks) ->
                if (marks <= 0) return@forEach
                val count = (marks * scaler).toInt().coerceAtLeast(1)
                val pool = pools[subject] ?: return@forEach
                val shuffled = pool.shuffled()
                allIds.addAll(shuffled.take(count))
            }
            val questions = questionDb.getQuestionsByIds(allIds)
            return questions.shuffled()
        }

        // Fallback: query per-subject from DB directly
        val questions = mutableListOf<Question>()
        val dbSubjects = questionDb.getDistinctSubjects()
        dist.forEach { (subject, marks) ->
            if (marks <= 0) return@forEach
            val count = (marks * scaler).toInt().coerceAtLeast(1)
            val matchingSubject = dbSubjects.find { matchesMetadata(it, subject) }
            if (matchingSubject != null) {
                val subjectQuestions = questionDb.getRandomQuestionsBySubject(matchingSubject, count * 3)
                questions.addAll(subjectQuestions.shuffled().take(count))
            }
        }
        if (questions.isEmpty() && distribution != null) {
            return generateModelTest(totalMarks, null)
        }
        // Ultimate catch-all: if both fast path and per-subject fallback returned
        // empty (e.g. distribution subjects don't match DB, or DB not yet warm),
        // just grab random questions from the entire database.
        if (questions.isEmpty() && questionDb.count() > 0) {
            return questionDb.getRandomQuestions(totalMarks)
        }
        return questions.shuffled()
    }

    // --- Results & History ---
    fun getResults(): List<QuizResult> {
        if (!resultsFile.exists()) return emptyList()
        return try {
            val jsonString = resultsFile.readText()
            val listType = object : TypeToken<List<QuizResult>>() {}.type
            gson.fromJson(jsonString, listType) ?: emptyList()
        } catch (e: Exception) {
            emptyList()
        }
    }

    fun saveResult(result: QuizResult) {
        val current = getResults().toMutableList()
        current.add(0, result)
        val updated = if (current.size > 100) current.take(100) else current
        resultsFile.writeText(gson.toJson(updated))

        // Keep home-screen widgets live: refresh right after an exam so the
        // prep level, streak, XP and today's goal progress are never stale.
        isr.offlineproject.bcsguru.service.BCSGuruSmartWidget.requestUpdate(context)
        isr.offlineproject.bcsguru.service.BCSGuruWidget.requestUpdate(context)
        isr.offlineproject.bcsguru.service.BCSGuruExamWidget.requestUpdate(context)
        isr.offlineproject.bcsguru.service.BCSGuruCalendarWidget.requestUpdate(context)
    }

    // --- Dated study activities (smart calendar) ---
    fun recordStudyActivity(activity: isr.offlineproject.bcsguru.model.StudyActivity) {
        studyActivityStore.record(activity)
    }

    fun removeStudyActivitiesByLabels(labels: Set<String>) {
        studyActivityStore.removeByLabels(labels)
    }

    /**
     * Upsert one activity by its label (used for the per-day "questions read"
     * entry so the tracker's activity feed stays in sync with the dated log).
     */
    fun upsertStudyActivity(activity: isr.offlineproject.bcsguru.model.StudyActivity) {
        studyActivityStore.upsert(activity)
    }

    fun getStudyActivities(): List<isr.offlineproject.bcsguru.model.StudyActivity> {
        return studyActivityStore.getActivities()
    }

    fun clearStudyActivities() {
        studyActivityStore.clear()
    }

    // ── Question Bookmark Folders ──
    // Stored as Map<FolderName, Set<QuestionId>> in saved_question_folders.json
    // A default "⭐ ফেভারিট" folder exists for all saved questions.
    // Legacy saved_questions.json is migrated on first access.

    private val defaultFolder = "⭐ ফেভারিট"
    private var folderMigrationDone = false

    /**
     * Get all question folders: Map<FolderName, Set<QuestionId>>.
     * Automatically migrates from the legacy flat set on first call.
     */
    fun getSavedQuestionFolders(): Map<String, Set<String>> {
        migrateFromLegacyIfNeeded()
        if (!savedQuestionFoldersFile.exists()) {
            return mapOf(defaultFolder to emptySet())
        }
        return try {
            val type = object : TypeToken<Map<String, Set<String>>>() {}.type
            gson.fromJson(savedQuestionFoldersFile.readText(), type) ?: mapOf(defaultFolder to emptySet())
        } catch (e: Exception) {
            mapOf(defaultFolder to emptySet())
        }
    }

    fun saveSavedQuestionFolders(folders: Map<String, Set<String>>) {
        savedQuestionFoldersFile.writeText(gson.toJson(folders))
    }

    /**
     * Dated read-question log: date (yyyy-MM-dd) -> topic key -> question ids
     * read that day. Reads are attributed to the topic they were read from in
     * the Learning screen; reads from the question-bank browse view (no single
     * topic) land under [UNKNOWN_READ_TOPIC] so they only count in the global
     * "questions read" totals, never toward a plan day's syllabus counter.
     * Old flat files (date -> ids) are migrated on read: every id goes under
     * [UNKNOWN_READ_TOPIC].
     *
     * In-memory mirror of read_questions_by_date.json — avoids a file read +
     * Gson parse on every question-read tap (updateTodayQuestionProgress reads
     * the log per read). Invalidated/updated by the @Synchronized writers.
     */
    @Volatile
    private var readLogCache: Map<String, Map<String, Set<String>>>? = null

    private fun readReadLog(): Map<String, Map<String, Set<String>>> {
        readLogCache?.let { return it }
        if (!readQuestionsByDateFile.exists()) {
            readLogCache = emptyMap()
            return emptyMap()
        }
        return try {
            val root = gson.fromJson(readQuestionsByDateFile.readText(), com.google.gson.JsonObject::class.java)
                ?: return emptyMap()
            val result = mutableMapOf<String, MutableMap<String, MutableSet<String>>>()
            for ((date, value) in root.entrySet()) {
                val topics = mutableMapOf<String, MutableSet<String>>()
                if (value.isJsonArray) {
                    // Legacy flat format: date -> [ids]
                    topics[UNKNOWN_READ_TOPIC] = value.asJsonArray.mapNotNull { if (it.isJsonPrimitive) it.asString else null }.toMutableSet()
                } else if (value.isJsonObject) {
                    for ((key, ids) in value.asJsonObject.entrySet()) {
                        if (ids.isJsonArray) {
                            topics[key] = ids.asJsonArray.mapNotNull { if (it.isJsonPrimitive) it.asString else null }.toMutableSet()
                        }
                    }
                }
                result[date] = topics
            }
            readLogCache = result
            result
        } catch (e: Exception) {
            readLogCache = emptyMap()
            emptyMap()
        }
    }

    /** date -> number of distinct questions read that day (any topic). */
    fun getReadQuestionCountByDate(): Map<String, Int> {
        return readReadLog().mapValues { (_, topics) -> topics.values.sumOf { it.size } }
    }

    /**
     * Add a question to a day's read log under [topicKey] (idempotent per id
     * per day) and return the day's new distinct count across ALL topics.
     * Synchronized so rapid taps can't interleave the read-modify-write and
     * lose entries.
     */
    @Synchronized
    fun recordQuestionRead(date: String, topicKey: String, questionId: String): Int {
        val current = readReadLog().toMutableMap()
        val topics = (current[date] ?: emptyMap()).toMutableMap()
        val ids = (topics[topicKey] ?: emptySet()).toMutableSet()
        if (questionId !in ids) {
            ids.add(questionId)
            topics[topicKey] = ids
            current[date] = topics
            readQuestionsByDateFile.writeText(gson.toJson(current))
            readLogCache = current
        }
        return topics.values.sumOf { it.size }
    }

    /** Remove a question from a day's read log under [topicKey] (unread toggles). */
    @Synchronized
    fun removeQuestionRead(date: String, topicKey: String, questionId: String) {
        val current = readReadLog().toMutableMap()
        val topics = (current[date] ?: emptyMap()).toMutableMap()
        val ids = (topics[topicKey] ?: emptySet()).toMutableSet()
        if (!ids.remove(questionId)) return
        if (ids.isEmpty()) topics.remove(topicKey) else topics[topicKey] = ids
        if (topics.isEmpty()) current.remove(date) else current[date] = topics
        readQuestionsByDateFile.writeText(gson.toJson(current))
        readLogCache = current
    }

    /**
     * Distinct question ids read on [date] that belong to ANY of [topicKeys]
     * (exact " > "-joined topic key match). Used by the planner's daily
     * question counter so only reading from that day's topics counts.
     */
    fun getReadQuestionIdsByTopics(date: String, topicKeys: Set<String>): Set<String> {
        if (topicKeys.isEmpty()) return emptySet()
        val topics = readReadLog()[date] ?: return emptySet()
        return topicKeys.flatMap { topics[it].orEmpty() }.toSet()
    }

    /** All distinct question ids read on [date] (any topic). */
    fun getReadQuestionIdsByDate(date: String): Set<String> {
        return readReadLog()[date]?.values?.flatten()?.toSet() ?: emptySet()
    }

    /**
     * Distinct question ids read on [date] under REAL topic keys — excludes the
     * question-bank browse bucket ([UNKNOWN_READ_TOPIC]). Used when matching
     * today's reads to plan topics by question-id membership: only reads that
     * happened while studying an actual topic should count toward the plan day.
     */
    fun getReadQuestionIdsByDateExcludingUnknown(date: String): Set<String> {
        return readReadLog()[date]?.filterKeys { it != UNKNOWN_READ_TOPIC }
            ?.values?.flatten()?.toSet() ?: emptySet()
    }

    /** Get all saved question IDs across all folders (for backward compat). */
    fun getAllSavedQuestionIds(): Set<String> {
        return getSavedQuestionFolders().values.flatten().toSet()
    }

    /** Add a question to a specific folder. Creates folder if it doesn't exist. */
    fun addQuestionToFolder(questionId: String, folderName: String = defaultFolder) {
        val folders = getSavedQuestionFolders().toMutableMap()
        val current = folders[folderName]?.toMutableSet() ?: mutableSetOf()
        current.add(questionId)
        folders[folderName] = current
        saveSavedQuestionFolders(folders)
    }

    /** Remove a question from a specific folder. */
    fun removeQuestionFromFolder(questionId: String, folderName: String) {
        val folders = getSavedQuestionFolders().toMutableMap()
        val current = folders[folderName]?.toMutableSet() ?: return
        current.remove(questionId)
        if (current.isEmpty() && folderName != defaultFolder) {
            folders.remove(folderName)
        } else {
            folders[folderName] = current
        }
        saveSavedQuestionFolders(folders)
    }

    /** Remove a question from ALL folders. */
    fun removeQuestionFromAllFolders(questionId: String) {
        var changed = false
        val folders = getSavedQuestionFolders().toMutableMap()
        val updated = mutableMapOf<String, Set<String>>()
        for ((folder, ids) in folders) {
            val filtered = ids.filter { it != questionId }.toSet()
            if (filtered.size != ids.size) changed = true
            if (filtered.isNotEmpty() || folder == defaultFolder) {
                updated[folder] = filtered
            }
        }
        if (changed) saveSavedQuestionFolders(updated)
    }

    /** Check if question is saved in ANY folder. */
    fun isQuestionSaved(questionId: String): Boolean {
        return getSavedQuestionFolders().values.any { it.contains(questionId) }
    }

    /** Get the folder names a question belongs to. */
    fun getFoldersForQuestion(questionId: String): List<String> {
        return getSavedQuestionFolders().entries
            .filter { it.value.contains(questionId) }
            .map { it.key }
    }

    /** Create a new empty folder. */
    fun createQuestionFolder(folderName: String) {
        val folders = getSavedQuestionFolders().toMutableMap()
        if (!folders.containsKey(folderName)) {
            folders[folderName] = emptySet()
            saveSavedQuestionFolders(folders)
        }
    }

    /** Rename a folder. */
    fun renameQuestionFolder(oldName: String, newName: String) {
        if (oldName == defaultFolder) return // Cannot rename default folder
        val folders = getSavedQuestionFolders().toMutableMap()
        val ids = folders[oldName] ?: return
        folders.remove(oldName)
        folders[newName] = ids
        saveSavedQuestionFolders(folders)
    }

    /** Delete a folder and return its IDs (so they can be moved elsewhere). */
    fun deleteQuestionFolder(folderName: String): Set<String> {
        if (folderName == defaultFolder) return emptySet() // Cannot delete default
        val folders = getSavedQuestionFolders().toMutableMap()
        val ids = folders.remove(folderName) ?: return emptySet()
        saveSavedQuestionFolders(folders)
        return ids
    }

    /** Move questions from one folder to another. */
    fun moveQuestionsBetweenFolders(fromFolder: String, toFolder: String, questionIds: Set<String>) {
        val folders = getSavedQuestionFolders().toMutableMap()
        val fromIds = (folders[fromFolder]?.toMutableSet() ?: mutableSetOf()).apply { removeAll(questionIds) }
        val toIds = (folders[toFolder]?.toMutableSet() ?: mutableSetOf()).apply { addAll(questionIds) }
        if (fromIds.isEmpty() && fromFolder != defaultFolder) {
            folders.remove(fromFolder)
        } else {
            folders[fromFolder] = fromIds
        }
        folders[toFolder] = toIds
        saveSavedQuestionFolders(folders)
    }

    /** Get all folder names (excluding empty except default). */
    fun getQuestionFolderNames(): List<String> {
        val folders = getSavedQuestionFolders()
        return folders.entries
            .filter { it.value.isNotEmpty() || it.key == defaultFolder }
            .map { it.key }
            .sortedBy { if (it == defaultFolder) "" else it }
    }

    /** Toggle a question in a folder. Returns true if now saved, false if removed. */
    fun toggleQuestionInFolder(questionId: String, folderName: String = defaultFolder): Boolean {
        val folders = getSavedQuestionFolders().toMutableMap()
        val current = folders[folderName]?.toMutableSet() ?: mutableSetOf()
        return if (current.contains(questionId)) {
            current.remove(questionId)
            if (current.isEmpty() && folderName != defaultFolder) {
                folders.remove(folderName)
            } else {
                folders[folderName] = current
            }
            saveSavedQuestionFolders(folders)
            false
        } else {
            current.add(questionId)
            folders[folderName] = current
            saveSavedQuestionFolders(folders)
            true
        }
    }

    /** Migrate from legacy flat saved_questions.json to folder-based format. */
    private fun migrateFromLegacyIfNeeded() {
        if (folderMigrationDone) return
        folderMigrationDone = true
        
        // If folder file already exists, no migration needed
        if (savedQuestionFoldersFile.exists()) return
        
        // If legacy file doesn't exist, create default folder
        if (!savedQuestionsFile.exists()) {
            saveSavedQuestionFolders(mapOf(defaultFolder to emptySet()))
            return
        }

        try {
            // Read legacy flat set
            val listType = object : TypeToken<Set<String>>() {}.type
            val legacyIds: Set<String> = gson.fromJson(savedQuestionsFile.readText(), listType) ?: emptySet()
            // Save as folder map
            saveSavedQuestionFolders(mapOf(defaultFolder to legacyIds))
            // Rename legacy file as backup
            val backup = File(context.filesDir, "saved_questions.json.bak")
            if (savedQuestionsFile.exists()) {
                savedQuestionsFile.renameTo(backup)
            }
        } catch (e: Exception) {
            saveSavedQuestionFolders(mapOf(defaultFolder to emptySet()))
        }
    }

    // Legacy methods (delegate to folder-based implementation)
    fun getSavedQuestionIds(): Set<String> = getAllSavedQuestionIds()
    
    fun saveSavedQuestionIds(ids: Set<String>) {
        // Save all IDs into the default folder
        val folders = mapOf(defaultFolder to ids)
        saveSavedQuestionFolders(folders)
    }

    fun toggleBookmark(question: Question) {
        // Legacy: toggle in default folder
        val wasSaved = isQuestionSaved(question.id)
        if (wasSaved) {
            removeQuestionFromAllFolders(question.id)
        } else {
            addQuestionToFolder(question.id, defaultFolder)
        }
    }

    fun getSavedTopicPaths(): Set<String> {
        if (!savedTopicsFile.exists()) return emptySet()
        return try {
            val listType = object : TypeToken<Set<String>>() {}.type
            gson.fromJson(savedTopicsFile.readText(), listType) ?: emptySet()
        } catch (e: Exception) {
            emptySet()
        }
    }

    fun saveSavedTopicPaths(paths: Set<String>) {
        savedTopicsFile.writeText(gson.toJson(paths))
    }

    fun getRememberedQuestionIds(): Set<String> {
        if (!rememberedQuestionsFile.exists()) return emptySet()
        return try {
            val listType = object : TypeToken<Set<String>>() {}.type
            gson.fromJson(rememberedQuestionsFile.readText(), listType) ?: emptySet()
        } catch (e: Exception) {
            emptySet()
        }
    }

    fun saveRememberedQuestionIds(ids: Set<String>) {
        rememberedQuestionsFile.writeText(gson.toJson(ids))
    }

    @Synchronized
    fun getReadQuestionIds(): Set<String> {
        if (!readQuestionsFile.exists()) return emptySet()
        return try {
            val listType = object : TypeToken<Set<String>>() {}.type
            gson.fromJson(readQuestionsFile.readText(), listType) ?: emptySet()
        } catch (e: Exception) {
            emptySet()
        }
    }

    private fun writeTextAtomic(target: File, content: String) {
        val tmp = File(target.parentFile, "${target.name}.tmp")
        try {
            tmp.writeText(content)
            if (!tmp.renameTo(target)) {
                target.writeText(content)
                tmp.delete()
            }
        } catch (_: Throwable) {
            target.writeText(content)
        }
    }

    @Synchronized
    fun saveReadQuestionIds(ids: Set<String>) {
        writeTextAtomic(readQuestionsFile, gson.toJson(ids))
    }

    @Synchronized
    fun getRememberedTopicPaths(): Set<String> {
        if (!rememberedTopicsFile.exists()) return emptySet()
        return try {
            val listType = object : TypeToken<Set<String>>() {}.type
            gson.fromJson(rememberedTopicsFile.readText(), listType) ?: emptySet()
        } catch (e: Exception) {
            emptySet()
        }
    }

    @Synchronized
    fun saveRememberedTopicPaths(paths: Set<String>) {
        rememberedTopicsFile.writeText(gson.toJson(paths))
    }

    fun getReadTopicPaths(): Set<String> {
        if (!readTopicsFile.exists()) return emptySet()
        return try {
            val listType = object : TypeToken<Set<String>>() {}.type
            gson.fromJson(readTopicsFile.readText(), listType) ?: emptySet()
        } catch (e: Exception) {
            emptySet()
        }
    }

    @Synchronized
    fun saveReadTopicPaths(paths: Set<String>) {
        writeTextAtomic(readTopicsFile, gson.toJson(paths))
    }

    fun getCompletedDoseIds(): Set<String> {
        if (!completedDosesFile.exists()) return emptySet()
        return try {
            val listType = object : TypeToken<Set<String>>() {}.type
            gson.fromJson(completedDosesFile.readText(), listType) ?: emptySet()
        } catch (e: Exception) {
            emptySet()
        }
    }

    fun saveCompletedDoseIds(ids: Set<String>) {
        completedDosesFile.writeText(gson.toJson(ids))
    }

    fun loadPrimaryQuestions(examDisplayName: String): List<Question> {
        return questionDb.getQuestionsByCategoryAndExamName("প্রাইমারি", examDisplayName)
    }

    fun loadNtrcaQuestions(examDisplayName: String): List<Question> {
        return questionDb.getQuestionsByCategoryAndExamName("এনটিআরসিএ", examDisplayName)
    }

    fun loadJobSolutionQuestions(examDisplayName: String): List<Question> {
        return questionDb.getQuestionsByCategoryAndExamName("জব সলিউশন", examDisplayName)
    }

    fun loadQuestionsByTopicOnly(topicName: String): List<Question> {
        return enrichWithQuestionBankSources(queryQuestionsByTopic(topicName))
    }

    // --- Syllabus Completion ---
    fun getCompletedSyllabusPaths(): Set<String> {
        if (!completedSyllabusFile.exists()) return emptySet()
        return try {
            val listType = object : TypeToken<Set<String>>() {}.type
            gson.fromJson(completedSyllabusFile.readText(), listType) ?: emptySet()
        } catch (e: Exception) {
            emptySet()
        }
    }

    @Synchronized
    fun saveCompletedSyllabusPaths(paths: Set<String>) {
        completedSyllabusFile.writeText(gson.toJson(paths))
    }

    // --- Generic Set Persistence Helpers ---
    private fun getSetFromFile(file: File): Set<String> {
        if (!file.exists()) return emptySet()
        return try {
            val type = object : TypeToken<Set<String>>() {}.type
            gson.fromJson(file.readText(), type) ?: emptySet()
        } catch (e: Exception) { emptySet() }
    }

    private fun saveSetToFile(file: File, ids: Set<String>) {
        try {
            file.writeText(gson.toJson(ids))
        } catch (e: Exception) { e.printStackTrace() }
    }

    // History
    fun getSavedHistoryEventIds() = getSetFromFile(savedHistoryEventsFile)
    fun saveSavedHistoryEventIds(ids: Set<String>) = saveSetToFile(savedHistoryEventsFile, ids)
    fun getReadHistoryEventIds() = getSetFromFile(readHistoryEventsFile)
    fun saveReadHistoryEventIds(ids: Set<String>) = saveSetToFile(readHistoryEventsFile, ids)

    // Did You Know
    fun getSavedDidYouKnowIds() = getSetFromFile(savedDidYouKnowFile)
    fun saveSavedDidYouKnowIds(ids: Set<String>) = saveSetToFile(savedDidYouKnowFile, ids)
    fun getReadDidYouKnowIds() = getSetFromFile(readDidYouKnowFile)
    fun saveReadDidYouKnowIds(ids: Set<String>) = saveSetToFile(readDidYouKnowFile, ids)

    // Authors
    fun getSavedAuthorIds() = getSetFromFile(savedAuthorsFile)
    fun saveSavedAuthorIds(ids: Set<String>) = saveSetToFile(savedAuthorsFile, ids)
    fun getReadAuthorIds() = getSetFromFile(readAuthorsFile)
    fun saveReadAuthorIds(ids: Set<String>) = saveSetToFile(readAuthorsFile, ids)

    // Math Shortcuts
    fun getSavedMathShortcutIds() = getSetFromFile(savedMathShortcutsFile)
    fun saveSavedMathShortcutIds(ids: Set<String>) = saveSetToFile(savedMathShortcutsFile, ids)
    fun getReadMathShortcutIds() = getSetFromFile(readMathShortcutsFile)
    fun saveReadMathShortcutIds(ids: Set<String>) = saveSetToFile(readMathShortcutsFile, ids)

    // Words
    fun getSavedWordIds() = getSetFromFile(savedWordsFile)
    fun saveSavedWordIds(ids: Set<String>) = saveSetToFile(savedWordsFile, ids)
    fun getReadWordIds(): Set<String> = getSetFromFile(readWordsFile)
    fun saveReadWordIds(ids: Set<String>) = saveSetToFile(readWordsFile, ids)

    fun getSavedBanglaGrammar(): Set<String> = getSetFromFile(savedBanglaGrammarFile)
    fun saveSavedBanglaGrammar(ids: Set<String>) = saveSetToFile(savedBanglaGrammarFile, ids)
    fun getReadBanglaGrammar(): Set<String> = getSetFromFile(readBanglaGrammarFile)
    fun saveReadBanglaGrammar(ids: Set<String>) = saveSetToFile(readBanglaGrammarFile, ids)
    fun getSavedEnglishGrammar(): Set<String> = getSetFromFile(savedEnglishGrammarFile)
    fun saveSavedEnglishGrammar(ids: Set<String>) = saveSetToFile(savedEnglishGrammarFile, ids)
    fun getReadEnglishGrammar(): Set<String> = getSetFromFile(readEnglishGrammarFile)
    fun saveReadEnglishGrammar(ids: Set<String>) = saveSetToFile(readEnglishGrammarFile, ids)
    fun getSavedCurrentAffairIds(): Set<String> = getSetFromFile(savedCurrentAffairsFile)
    fun saveSavedCurrentAffairIds(ids: Set<String>) = saveSetToFile(savedCurrentAffairsFile, ids)
    fun getReadCurrentAffairIds(): Set<String> = getSetFromFile(readCurrentAffairsFile)
    fun saveReadCurrentAffairIds(ids: Set<String>) = saveSetToFile(readCurrentAffairsFile, ids)

    // Literary Works
    fun getSavedLiteraryWorkIds(): Set<String> = getSetFromFile(savedLiteraryWorksFile)
    fun saveSavedLiteraryWorkIds(ids: Set<String>) = saveSetToFile(savedLiteraryWorksFile, ids)
    fun getReadLiteraryWorkIds(): Set<String> = getSetFromFile(readLiteraryWorksFile)
    fun saveReadLiteraryWorkIds(ids: Set<String>) = saveSetToFile(readLiteraryWorksFile, ids)

    // War Crisis Treaty
    fun getSavedWarCrisisTreatyIds(): Set<String> = getSetFromFile(savedWarCrisisTreatyFile)
    fun saveSavedWarCrisisTreatyIds(ids: Set<String>) = saveSetToFile(savedWarCrisisTreatyFile, ids)
    fun getReadWarCrisisTreatyIds(): Set<String> = getSetFromFile(readWarCrisisTreatyFile)
    fun saveReadWarCrisisTreatyIds(ids: Set<String>) = saveSetToFile(readWarCrisisTreatyFile, ids)

    // Organizations
    fun getSavedOrganizationIds(): Set<String> = getSetFromFile(savedOrganizationsFile)
    fun saveSavedOrganizationIds(ids: Set<String>) = saveSetToFile(savedOrganizationsFile, ids)
    fun getReadOrganizationIds(): Set<String> = getSetFromFile(readOrganizationsFile)
    fun saveReadOrganizationIds(ids: Set<String>) = saveSetToFile(readOrganizationsFile, ids)

    // Equipment
    fun getSavedEquipmentIds(): Set<String> = getSetFromFile(savedEquipmentFile)
    fun saveSavedEquipmentIds(ids: Set<String>) = saveSetToFile(savedEquipmentFile, ids)
    fun getReadEquipmentIds(): Set<String> = getSetFromFile(readEquipmentFile)
    fun saveReadEquipmentIds(ids: Set<String>) = saveSetToFile(readEquipmentFile, ids)

    // Confused Terms
    fun getSavedConfusedTermIds(): Set<String> = getSetFromFile(savedConfusedTermsFile)
    fun saveSavedConfusedTermIds(ids: Set<String>) = saveSetToFile(savedConfusedTermsFile, ids)
    fun getReadConfusedTermIds(): Set<String> = getSetFromFile(readConfusedTermsFile)
    fun saveReadConfusedTermIds(ids: Set<String>) = saveSetToFile(readConfusedTermsFile, ids)

    // Acronyms
    fun getSavedAcronymIds(): Set<String> = getSetFromFile(savedAcronymsFile)
    fun saveSavedAcronymIds(ids: Set<String>) = saveSetToFile(savedAcronymsFile, ids)
    fun getReadAcronymIds(): Set<String> = getSetFromFile(readAcronymsFile)
    fun saveReadAcronymIds(ids: Set<String>) = saveSetToFile(readAcronymsFile, ids)

    fun loadHistoryEvents() = isr.offlineproject.bcsguru.data.HistoryStore.getEvents(context)
    fun loadDidYouKnowFacts() = isr.offlineproject.bcsguru.data.DidYouKnowStore.getFacts(context)
    fun loadAuthors() = isr.offlineproject.bcsguru.data.AuthorStore.getAuthors(context)
    fun loadMathShortcuts() = isr.offlineproject.bcsguru.data.MathShortcutStore.getShortcuts(context)
    fun loadWords() = isr.offlineproject.bcsguru.data.WordStore.getWords(context)
    fun loadLiteraryWorks() = isr.offlineproject.bcsguru.data.LiteraryWorksStore.getLiteraryWorks(context)
    fun loadWarCrisisTreaties() = isr.offlineproject.bcsguru.data.WarCrisisTreatyStore.getData(context)
    fun loadOrganizations() = isr.offlineproject.bcsguru.data.OrganizationStore.getData(context)
    fun loadEquipment() = isr.offlineproject.bcsguru.data.EquipmentStore.loadEquipment(context)
    fun loadConfusedTerms() = isr.offlineproject.bcsguru.data.ConfusedTermStore.getData(context)
    fun loadAcronyms() = isr.offlineproject.bcsguru.data.AcronymStore.getData(context)
    fun loadBanglaGrammarRules() = isr.offlineproject.bcsguru.data.BanglaGrammarStore.getRules(context)
    fun loadEnglishGrammarRules() = isr.offlineproject.bcsguru.data.EnglishGrammarStore.getRules(context)
    fun loadCurrentAffairs() = isr.offlineproject.bcsguru.data.CurrentAffairsStore.getAffairs(context)

    /**
     * Returns all questions. Prefer targeted query methods for better performance.
     */
    fun getQuestions(): List<Question> = questionDb.getAllQuestions()

    // ── Helper methods for ViewModel integration ──
    
    fun getQuestionById(id: String): Question? = questionDb.getQuestionById(id)
    
    fun getQuestionsByIds(ids: Collection<String>): List<Question> = questionDb.getQuestionsByIds(ids)
    
    fun getQuestionsByMetadata(
        subject: String? = null,
        category: String? = null,
        subcategory: String? = null,
        topic: String? = null,
        examName: String? = null
    ): List<Question> = questionDb.getQuestionsByMetadata(subject, category, subcategory, topic, examName)

    fun getDistinctSubjects(): List<String> = questionDb.getDistinctSubjects()
    
    fun getDistinctCategories(): List<String> = questionDb.getDistinctCategories()
    
    fun getDistinctExamsForCategory(category: String): List<String> = questionDb.getExamNamesByCategory(category)
    
    fun getContext(): Context = context

    fun getTotalQuestionCount(): Int = questionDb.count()

    /** Total questions in a question bank (category), the whole DB when null, or
     *  the sum across all banks for "সব". */
    fun getCategoryQuestionCount(category: String?): Int {
        val normalized = category?.let { normalizeBankKey(it) }
        return when (normalized) {
            null -> getTotalQuestionCount()
            "সব" -> listOf("BCS", "প্রাইমারি", "এনটিআরসিএ", "জব সলিউশন").sumOf { questionDb.countByCategory(it) }
            else -> questionDb.countByCategory(normalized)
        }
    }

    /**
     * Map any saved bank value onto a known key: the real banks plus
     * "সব" (ALL banks combined — the exam-set stream mixes every bank's sets,
     * the syllabus topic stream is unchanged). Unknown/stale values land on BCS.
     */
    fun normalizeBankKey(bank: String?): String =
        if (bank == "BCS" || bank == "প্রাইমারি" || bank == "এনটিআরসিএ" || bank == "জব সলিউশন" || bank == "সব") bank else "BCS"

    /**
     * Synthetic syllabus tree for a question bank: one root subject (the bank's
     * DB subject) whose children are that bank's real exam sets as leaf topics.
     * Lets the plan engine schedule exam sets day-by-day exactly like syllabus
     * topics — question counts resolve through the existing path machinery
     * (topic column for BCS/প্রাইমারি, exam_name fallback for এনটিআরসিএ/জব সলিউশন).
     */
    fun getBankSyllabusTree(bank: String): List<SyllabusNode> {
        val normalized = normalizeBankKey(bank)
        bankTreeMemo[normalized]?.let { return it }
        // "সব" = every bank's root subject with its exam sets — the plan's
        // bank stream then schedules BCS + প্রাইমারি + এনটিআরসিএ + জব সলিউশন sets together.
        if (normalized == "সব") {
            val bankKeys = listOf("BCS", "প্রাইমারি", "এনটিআরসিএ", "জব সলিউশন")
            val roots = bankKeys
                .mapNotNull { getBankSyllabusTree(it).firstOrNull() }
            if (roots.size == bankKeys.size) bankTreeMemo[normalized] = roots
            return roots
        }
        val sets = questionDb.getExamNamesByCategory(normalized)
        if (sets.isEmpty()) {
            bankTreeMemo[normalized] = emptyList()
            return emptyList()
        }
        val subject = when (normalized) {
            "BCS" -> "বিসিএস প্রিলিমিনারি"
            "প্রাইমারি" -> "প্রাইমারি"
            "জব সলিউশন" -> "জব সলিউশন"
            else -> "এনটিআরসিএ"
        }
        return listOf(
            SyllabusNode(subject, children = sets.map { SyllabusNode(it, isTopic = true) })
        ).also { bankTreeMemo[normalized] = it }
    }

    /**
     * Number of exam sets in a bank's tree — cheap after the first build and
     * used to fingerprint the plan's tree shape in the cache signatures (so a
     * stale whole-syllabus plan is never reused for a bank plan).
     */
    fun getBankTreeSize(bank: String?): Int =
        getBankSyllabusTree(normalizeBankKey(bank)).sumOf { it.children?.size ?: 0 }

    /**
     * Category key for a bank plan path like [বিসিএস প্রিলিমিনারি, "10th-BCS"]
     * (the bank tree's root subject + one exam set), or null for ordinary
     * syllabus paths. Works for both single-bank plans and "সব" (all banks)
     * plans — every root subject maps to its real DB category, so solving a set
     * from a "সব" plan still hits the right bank's questions.
     */
    fun bankCategoryForPath(path: List<String>): String? {
        if (path.size != 2) return null
        val root = stripNumberPrefix(path[0])
        return when (root) {
            "বিসিএস প্রিলিমিনারি" -> "BCS"
            "প্রাইমারি" -> "প্রাইমারি"
            "এনটিআরসিএ" -> "এনটিআরসিএ"
            "জব সলিউশন" -> "জব সলিউশন"
            else -> null
        }
    }

    fun getDistinctTopicCount(): Int = questionDb.countDistinctTopics()

    /**
     * Get the actual schema version stored in the SQLite database file (PRAGMA user_version).
     * Useful for verifying the DB version independently of the compile-time constant.
     */
    fun getDatabaseVersion(): Int = questionDb.getUserVersion()

    // ── Video Bookmarks ──

    fun getSavedVideos(): List<VideoBookmark> {
        if (!savedVideosFile.exists()) return emptyList()
        return try {
            val type = object : TypeToken<List<VideoBookmark>>() {}.type
            gson.fromJson(savedVideosFile.readText(), type) ?: emptyList()
        } catch (e: Exception) { emptyList() }
    }

    fun saveSavedVideos(videos: List<VideoBookmark>) {
        try {
            savedVideosFile.writeText(gson.toJson(videos))
        } catch (e: Exception) { e.printStackTrace() }
    }

    /** Toggle a video bookmark. Returns true if now saved, false if removed. */
    fun toggleSavedVideo(video: VideoBookmark): Boolean {
        val current = getSavedVideos().toMutableList()
        val existingIndex = current.indexOfFirst { it.id == video.id }
        return if (existingIndex >= 0) {
            current.removeAt(existingIndex)
            saveSavedVideos(current)
            false
        } else {
            current.add(0, video)
            saveSavedVideos(current)
            true
        }
    }

    fun isVideoSaved(videoId: String): Boolean {
        return getSavedVideos().any { it.id == videoId }
    }

    // ── Watch History ──

    fun getWatchHistory(): List<VideoBookmark> {
        if (!watchHistoryFile.exists()) return emptyList()
        return try {
            val type = object : TypeToken<List<VideoBookmark>>() {}.type
            gson.fromJson(watchHistoryFile.readText(), type) ?: emptyList()
        } catch (e: Exception) { emptyList() }
    }

    fun addToWatchHistory(video: VideoBookmark) {
        val current = getWatchHistory().toMutableList()
        // Remove existing entry if already in history (to re-add at top)
        current.removeAll { it.id == video.id }
        current.add(0, video)
        // Keep only last 50 entries
        saveWatchHistory(current.take(50))
    }

    private fun saveWatchHistory(history: List<VideoBookmark>) {
        try {
            watchHistoryFile.writeText(gson.toJson(history))
        } catch (e: Exception) { e.printStackTrace() }
    }

    /**
     * Search questions where ANY metadata field (category, subcategory, exam_name, topic)
     * matches the given query string (fuzzy matching via aliases).
     * Used by loadJobQuestions() to avoid loading all 44k questions.
     */
    fun getQuestionsByAnyAlias(query: String): List<Question> {
        // Try exact metadata queries in order of specificity
        val byExamName = questionDb.getQuestionsByExamName(query)
        if (byExamName.isNotEmpty()) return byExamName.take(200)

        val byCategory = questionDb.getQuestionsByCategory(query)
        if (byCategory.isNotEmpty()) return byCategory.take(200)

        // Fuzzy: search via LIKE for alias/normalized matching
        // First try to find a matching subject/category via alias
        val allDbSubjects = questionDb.getDistinctSubjects()
        val matchingSubject = allDbSubjects.find { matchesMetadata(it, query) }
        if (matchingSubject != null) {
            return questionDb.getQuestionsBySubject(matchingSubject).take(200)
        }

        // Fallback: search across topic, subcategory
        val byTopic = questionDb.getRandomQuestionsByTopic(query, 200)
        if (byTopic.isNotEmpty()) return byTopic

        val bySubcategory = questionDb.getQuestionsByMetadata(subcategory = query)
        if (bySubcategory.isNotEmpty()) return bySubcategory.take(200)

        // Final fallback: search like on all text fields
        return questionDb.searchByKeywords(listOf(query)).take(200)
    }

    /**
     * Get questions by subject with alias matching (Bangla/English).
     * Returns up to 200 results.
     */
    fun getQuestionsBySubjectAlias(subject: String): List<Question> {
        val allDbSubjects = questionDb.getDistinctSubjects()
        val matchingSubject = allDbSubjects.find { matchesMetadata(it, subject) }
        return if (matchingSubject != null) questionDb.getQuestionsBySubject(matchingSubject).take(200) else emptyList()
    }

    /**
     * Get exam sets for a category — returns subcategory/exam names.
     * Replaces ViewModel's getAllQuestions().filter{...}.map{...}.distinct() pattern.
     */
    fun getExamSetsForCategory(category: String): List<String> {
        val dbSubjects = questionDb.getDistinctSubjects()
        val matchingSubject = dbSubjects.find { matchesMetadata(it, category) }
        
        if (matchingSubject != null) {
            // Try subcategory-based sets
            val subcategories = questionDb.getDistinctSubcategoriesOfCategory(matchingSubject)
            if (subcategories.isNotEmpty()) return subcategories
        }
        
        // Fallback to exam names
        val byCategory = questionDb.getExamNamesByCategory(category)
        if (byCategory.isNotEmpty()) return byCategory
        
        // Try matching by category to subject
        val allSubjects = questionDb.getDistinctSubjects()
        val matchingSubjects = allSubjects.filter { matchesMetadata(it, category) }
        if (matchingSubjects.isNotEmpty()) {
            val result = mutableSetOf<String>()
            matchingSubjects.forEach { subj ->
                val subcategories = questionDb.getDistinctSubcategoriesOfCategory(subj)
                subcategories.forEach { c -> if (c.isNotBlank()) result.add(c) }
            }
            return result.toList().sorted()
        }
        
        return emptyList()
    }

    /**
     * Get topics for a subcategory. Replaces getAllQuestions().filter{...}.map{...}.distinct().
     */
    fun getTopicsForSubcategory(subcategory: String): List<String> {
        return questionDb.getDistinctTopicsOfSubcategory(subcategory)
    }

    /**
     * Get question counts for specific set names (exam names or topic names).
     */
    fun getQuestionCountsForSets(setNames: List<String>): Map<String, Int> {
        return setNames.associateWith { name ->
            val byExam = questionDb.countByExamName(name)
            if (byExam > 0) byExam else questionDb.countByTopic(name)
        }
    }

    // --- Database Management ---
    fun addQuestions(newQuestions: List<Question>) {
        val userFile = File(context.filesDir, "user_questions.json")
        val existingUser = if (userFile.exists()) {
            try {
                val listType = object : TypeToken<List<Question>>() {}.type
                gson.fromJson<List<Question>>(userFile.readText(), listType) ?: emptyList()
            } catch (e: Exception) { emptyList() }
        } else emptyList()
        
        val updatedUser = (existingUser + newQuestions).distinctBy { it.question }
        userFile.writeText(gson.toJson(updatedUser))
        // Re-import all data into DB
        reimportAll()
    }

    suspend fun deleteAllUserQuestions(): Unit = kotlinx.coroutines.withContext(kotlinx.coroutines.Dispatchers.IO) {
        val userFile = File(context.filesDir, "user_questions.json")
        if (userFile.exists()) userFile.delete()
        questionDb.deleteAllUserQuestions()
        clearCache()
        saveDbStatsCache()
    }

    fun resetUserInfo() {
        if (profileFile.exists()) profileFile.delete()
        if (settingsFile.exists()) settingsFile.delete()
    }

    suspend fun deleteQuestionsByExam(category: String, examName: String) = kotlinx.coroutines.withContext(kotlinx.coroutines.Dispatchers.IO) {
        val userFile = File(context.filesDir, "user_questions.json")
        if (!userFile.exists()) return@withContext
        
        try {
            val jsonString = userFile.readText()
            val listType = object : TypeToken<List<Question>>() {}.type
            val existingUser: List<Question> = gson.fromJson(jsonString, listType) ?: emptyList()
            
            val updatedUser = existingUser.filter { 
                !(matchesMetadata(it.category, category) && matchesMetadata(it.examName, examName)) &&
                !(matchesMetadata(it.subject, category) && matchesMetadata(it.subcategory, examName))
            }
            
            userFile.writeText(gson.toJson(updatedUser))
            reimportAll()
            clearCache()
        } catch (e: Exception) {
            e.printStackTrace()
        }
    }

    suspend fun deleteQuestionsBySubject(subject: String) = kotlinx.coroutines.withContext(kotlinx.coroutines.Dispatchers.IO) {
        val userFile = File(context.filesDir, "user_questions.json")
        if (!userFile.exists()) return@withContext
        
        try {
            val jsonString = userFile.readText()
            val listType = object : TypeToken<List<Question>>() {}.type
            val existingUser: List<Question> = gson.fromJson(jsonString, listType) ?: emptyList()
            
            val updatedUser = existingUser.filter { 
                !matchesMetadata(it.subject, subject) && !matchesMetadata(it.category, subject)
            }
            
            userFile.writeText(gson.toJson(updatedUser))
            reimportAll()
            clearCache()
        } catch (e: Exception) {
            e.printStackTrace()
        }
    }

    fun resetStatsAndHistory() {
        if (resultsFile.exists()) resultsFile.delete()
        if (completedSyllabusFile.exists()) completedSyllabusFile.delete()
        if (completedDosesFile.exists()) completedDosesFile.delete()
    }

    fun fullDatabaseReset() {
        // Rebuild the database from the pre-seeded asset
        // This closes the old instance, deletes DB files, and re-copies from assets
        QuestionDatabase.rebuildFromAssets(context)
        
        // Clear in-memory caches
        isInitialized = false
        isCacheLoaded = false
        countMemoMap.clear()
        normalizationCache.clear()
        preloadedIdPools = null
        topicSetCache.clear()
        bankTreeMemo.clear()
        
        // Reset migration flag so DataMigrationScreen shows on next boot
        prefs.edit().putBoolean(KEY_MIGRATION_COMPLETE, false).apply()
    }

    /**
     * Re-import user questions into the pre-seeded DB.
     * Main questions are already in the pre-seeded DB shipped in assets.
     * Only user-created questions (persisted in user_questions.json) are re-imported.
     * Deletes the exact questions by their IDs before re-inserting to avoid duplicates.
     */
    private fun reimportAll() {
        _loadingProgress.value = 0f
        val questionsList = ArrayList<Question>()
        
        val userFile = File(context.filesDir, "user_questions.json")
        if (userFile.exists()) {
            try {
                val listType = object : TypeToken<List<Question>>() {}.type
                val userQuestions: List<Question>? = gson.fromJson(userFile.readText(), listType)
                if (userQuestions != null) {
                    var migrated = false
                    val syllabusRepo = SyllabusRepository(context)
                    val fixedQuestions = userQuestions.map { q ->
                        if (q.subcategory.isNullOrBlank() || q.category.isNullOrBlank() || q.category == q.subject) {
                            val match = q.topic?.takeIf { it.isNotBlank() }?.let { syllabusRepo.findMatchingTopic(it, q.subject) }
                            if (match != null) {
                                migrated = true
                                q.copy(
                                    subject = match.cleanSubject,
                                    category = match.category,
                                    subcategory = match.subcategory,
                                    topic = match.topic,
                                    examName = match.topic
                                )
                            } else {
                                q
                            }
                        } else {
                            q
                        }
                    }
                    if (migrated) {
                        try { userFile.writeText(gson.toJson(fixedQuestions)) } catch (_: Exception) {}
                    }
                    questionsList.addAll(fixedQuestions)
                }
            } catch (e: Exception) { e.printStackTrace() }
        }

        if (questionsList.isNotEmpty()) {
            // Delete existing copies of these exact questions by their IDs
            // (IDs in user_questions.json are user-created — they may not have a "user_" prefix)
            val existingUserIds = questionsList.map { it.id }
            if (existingUserIds.isNotEmpty()) {
                questionDb.deleteQuestionsByIds(existingUserIds)
            }
            questionDb.insertAll(questionsList)
        }
        
        _loadingProgress.value = 1.0f
        
        clearCache()
        saveDbStatsCache()
        // Re-preload exam ID pools with fresh random IDs
        preloadExamIdPools()
    }

    // ── Ajker Pora daily completion persistence ──
    fun getCompletedAjkerPora(): Set<String> {
        return try {
            if (completedAjkerPoraFile.exists()) {
                gson.fromJson(completedAjkerPoraFile.readText(), object : com.google.gson.reflect.TypeToken<Set<String>>() {}.type) ?: emptySet()
            } else emptySet()
        } catch (e: Exception) { emptySet() }
    }

    @Synchronized
    fun saveCompletedAjkerPora(ids: Set<String>) {
        try { completedAjkerPoraFile.writeText(gson.toJson(ids)) } catch (_: Exception) {}
    }

    // ── Seen story strip (আজকের গল্প) ──

    /**
     * Story ids already opened today (MM-dd). Each day starts fresh — a story
     * seen yesterday gets its colorful ring back today.
     */
    private var cachedSeenMonthDay: String? = null
    private var cachedSeenStories: Set<String>? = null

    @Synchronized
    fun getSeenStoriesForToday(): Set<String> {
        val monthDay = java.text.SimpleDateFormat("MM-dd", java.util.Locale.US)
            .format(java.util.Date())
        if (cachedSeenMonthDay == monthDay && cachedSeenStories != null) {
            return cachedSeenStories!!
        }
        return try {
            if (!seenStoriesFile.exists()) {
                cachedSeenMonthDay = monthDay
                cachedSeenStories = emptySet()
                return emptySet()
            }
            val type = object : com.google.gson.reflect.TypeToken<Map<String, Set<String>>>() {}.type
            val all: Map<String, Set<String>>? = gson.fromJson(seenStoriesFile.readText(), type)
            val result = all?.get(monthDay) ?: emptySet()
            cachedSeenMonthDay = monthDay
            cachedSeenStories = result
            result
        } catch (e: Exception) {
            cachedSeenMonthDay = monthDay
            cachedSeenStories = emptySet()
            emptySet()
        }
    }

    /** Mark a story id as seen for today (persisted and cached in RAM). */
    @Synchronized
    fun markStorySeenForToday(storyId: String) {
        val monthDay = java.text.SimpleDateFormat("MM-dd", java.util.Locale.US)
            .format(java.util.Date())
        val currentSet = (cachedSeenStories ?: getSeenStoriesForToday()) + storyId
        cachedSeenMonthDay = monthDay
        cachedSeenStories = currentSet
        try {
            val type = object : com.google.gson.reflect.TypeToken<Map<String, Set<String>>>() {}.type
            val all: Map<String, Set<String>>? = if (seenStoriesFile.exists()) gson.fromJson(seenStoriesFile.readText(), type) else null
            val updated = (all?.toMutableMap() ?: mutableMapOf()).apply { put(monthDay, currentSet) }
            seenStoriesFile.writeText(gson.toJson(updated))
        } catch (_: Exception) {}
    }

    // ── Timestamp Persistence Helpers ──
    private fun getTimestampsFromFile(file: File): Map<String, Long> {
        if (!file.exists()) return emptyMap()
        return try {
            val type = object : TypeToken<Map<String, Long>>() {}.type
            gson.fromJson(file.readText(), type) ?: emptyMap()
        } catch (e: Exception) { emptyMap() }
    }

    private fun saveTimestampsToFile(file: File, timestamps: Map<String, Long>) {
        try { file.writeText(gson.toJson(timestamps)) } catch (e: Exception) { e.printStackTrace() }
    }

    private val archiveCutoffMillis: Long
        get() = System.currentTimeMillis() - (ARCHIVE_DAYS * 24L * 60L * 60L * 1000L)

    fun archiveAndGetFreshSearchHistory(): Set<String> {
        val currentIds = getSetFromFile(searchHistoryFile)
        val timestamps = getTimestampsFromFile(searchHistoryTimestampsFile)
        val cutoff = archiveCutoffMillis

        val freshIds = mutableSetOf<String>()
        val archiveIds = mutableSetOf<String>()

        currentIds.forEach { id ->
            val ts = timestamps[id] ?: 0L
            if (ts >= cutoff) freshIds.add(id) else archiveIds.add(id)
        }

        if (archiveIds.isNotEmpty()) {
            val existingArchive = getSetFromFile(searchHistoryArchiveFile)
            saveSetToFile(searchHistoryArchiveFile, existingArchive + archiveIds)
            saveSetToFile(searchHistoryFile, freshIds)
            val updatedTimestamps = timestamps.filterKeys { it in freshIds }
            saveTimestampsToFile(searchHistoryTimestampsFile, updatedTimestamps)
        }

        return freshIds
    }

    fun getArchivedSearchHistoryIds(): Set<String> = getSetFromFile(searchHistoryArchiveFile)
    fun restoreArchivedSearchHistory() {
        val archived = getSetFromFile(searchHistoryArchiveFile)
        val current = getSetFromFile(searchHistoryFile)
        saveSetToFile(searchHistoryFile, current + archived)
        saveSetToFile(searchHistoryArchiveFile, emptySet())
    }
    fun clearArchivedSearchHistory() { saveSetToFile(searchHistoryArchiveFile, emptySet()) }
    fun getArchivedSearchCount(): Int = getSetFromFile(searchHistoryArchiveFile).size
    fun getSearchHistoryIds(): Set<String> = getSetFromFile(searchHistoryFile)
    fun saveSearchHistoryIds(ids: Set<String>) = saveSetToFile(searchHistoryFile, ids)

    fun addSearchHistoryId(id: String) {
        val current = getSearchHistoryIds().toMutableList()
        current.remove(id)
        current.add(0, id)
        val trimmed = if (current.size > 50) current.take(50) else current
        saveSetToFile(searchHistoryFile, trimmed.toSet())
        val timestamps = getTimestampsFromFile(searchHistoryTimestampsFile).toMutableMap()
        timestamps[id] = System.currentTimeMillis()
        saveTimestampsToFile(searchHistoryTimestampsFile, timestamps)
    }

    // ── Problematic Questions ──
    fun getProblematicQuestionIds(): Set<String> = getSetFromFile(problematicQuestionsFile)
    fun saveProblematicQuestionIds(ids: Set<String>) = saveSetToFile(problematicQuestionsFile, ids)

    fun addProblematicQuestionId(id: String) {
        val current = getProblematicQuestionIds().toMutableSet()
        current.add(id)
        saveSetToFile(problematicQuestionsFile, current)
        val timestamps = getTimestampsFromFile(problematicTimestampsFile).toMutableMap()
        timestamps[id] = System.currentTimeMillis()
        saveTimestampsToFile(problematicTimestampsFile, timestamps)
    }

    fun removeProblematicQuestionId(id: String) {
        val current = getProblematicQuestionIds().toMutableSet()
        current.remove(id)
        saveSetToFile(problematicQuestionsFile, current)
        val timestamps = getTimestampsFromFile(problematicTimestampsFile).toMutableMap()
        timestamps.remove(id)
        saveTimestampsToFile(problematicTimestampsFile, timestamps)
    }

    fun archiveAndGetFreshProblematicIds(): Set<String> {
        val currentIds = getSetFromFile(problematicQuestionsFile)
        val timestamps = getTimestampsFromFile(problematicTimestampsFile)
        val cutoff = archiveCutoffMillis

        val freshIds = mutableSetOf<String>()
        val archiveIds = mutableSetOf<String>()

        currentIds.forEach { id ->
            val ts = timestamps[id] ?: 0L
            if (ts >= cutoff) freshIds.add(id) else archiveIds.add(id)
        }

        if (archiveIds.isNotEmpty()) {
            val existingArchive = getSetFromFile(problematicArchiveFile)
            saveSetToFile(problematicArchiveFile, existingArchive + archiveIds)
            saveSetToFile(problematicQuestionsFile, freshIds)
            val updatedTimestamps = timestamps.filterKeys { it in freshIds }
            saveTimestampsToFile(problematicTimestampsFile, updatedTimestamps)
        }

        return freshIds
    }

    fun getArchivedProblematicIds(): Set<String> = getSetFromFile(problematicArchiveFile)
    fun getArchivedProblematicCount(): Int = getSetFromFile(problematicArchiveFile).size
    fun restoreArchivedProblematic() {
        val archived = getSetFromFile(problematicArchiveFile)
        val current = getSetFromFile(problematicQuestionsFile)
        saveSetToFile(problematicQuestionsFile, current + archived)
        saveSetToFile(problematicArchiveFile, emptySet())
    }
    fun clearArchivedProblematic() { saveSetToFile(problematicArchiveFile, emptySet()) }

    fun getSubjectAccuracyMap(results: List<QuizResult>): Map<String, Int> {
        val subjectStats = mutableMapOf<String, Pair<Int, Int>>()
        results.forEach { result ->
            val current = subjectStats.getOrDefault(result.subject, Pair(0, 0))
            subjectStats[result.subject] = Pair(
                current.first + result.correctIds.size,
                current.second + result.total
            )
        }
        return subjectStats.mapValues { (_, pair) ->
            if (pair.second > 0) ((pair.first.toFloat() / pair.second) * 100).toInt() else 0
        }
    }

    fun getQuestionCountForPath(path: List<String>): Int {
        if (path.isEmpty()) return 0
        return getQuestionsCountByPath(path)
    }

    // ── Backup & Restore Operations ──

    fun createBackupData(): UserBackupData {
        val userFile = File(context.filesDir, "user_questions.json")
        val userQuestions: List<Question> = if (userFile.exists()) {
            try {
                val type = object : TypeToken<List<Question>>() {}.type
                gson.fromJson(userFile.readText(), type) ?: emptyList()
            } catch (e: Exception) { emptyList() }
        } else emptyList()

        val userSyllabusFile = File(context.filesDir, "user_syllabus.json")
        val userSyllabusJson = if (userSyllabusFile.exists()) userSyllabusFile.readText() else null

        val userDosesFile = File(context.filesDir, "user_daily_doses.json")
        val userDailyDosesJson = if (userDosesFile.exists()) userDosesFile.readText() else null

        val pdfLibraryFile = File(context.filesDir, "pdf_library.json")
        val pdfLibraryJson = if (pdfLibraryFile.exists()) pdfLibraryFile.readText() else null

        val dictBookmarks = isr.offlineproject.bcsguru.utils.DictionaryBookmarks.getAll(context)
            .map { "${it.first}\t${it.second}" }
            .toSet()

        val probookPrefs = context.getSharedPreferences("probook_progress", Context.MODE_PRIVATE)
        val proBookProgressMap = probookPrefs.all.filterKeys { it.startsWith("pct_") }
            .mapKeys { it.key.removePrefix("pct_") }
            .mapValues { (it.value as? Number)?.toInt() ?: 0 }

        val searchTimestampsJson = if (searchHistoryTimestampsFile.exists()) searchHistoryTimestampsFile.readText() else null
        val searchArchiveJson = if (searchHistoryArchiveFile.exists()) searchHistoryArchiveFile.readText() else null
        val problematicTimestampsJson = if (problematicTimestampsFile.exists()) problematicTimestampsFile.readText() else null
        val problematicArchiveJson = if (problematicArchiveFile.exists()) problematicArchiveFile.readText() else null

        val searchTimestamps: Map<String, Long> = if (!searchTimestampsJson.isNullOrBlank()) {
            try { gson.fromJson(searchTimestampsJson, object : TypeToken<Map<String, Long>>() {}.type) } catch (e: Exception) { emptyMap() }
        } else emptyMap()

        val searchArchive: List<String> = if (!searchArchiveJson.isNullOrBlank()) {
            try { gson.fromJson(searchArchiveJson, object : TypeToken<List<String>>() {}.type) } catch (e: Exception) { emptyList() }
        } else emptyList()

        val problematicTimestamps: Map<String, Long> = if (!problematicTimestampsJson.isNullOrBlank()) {
            try { gson.fromJson(problematicTimestampsJson, object : TypeToken<Map<String, Long>>() {}.type) } catch (e: Exception) { emptyMap() }
        } else emptyMap()

        val problematicArchive: List<String> = if (!problematicArchiveJson.isNullOrBlank()) {
            try { gson.fromJson(problematicArchiveJson, object : TypeToken<List<String>>() {}.type) } catch (e: Exception) { emptyList() }
        } else emptyList()

        return UserBackupData(
            version = 1,
            appVersion = "1.0.6",
            backupTimestamp = System.currentTimeMillis(),
            userProfile = getUserProfile(),
            userSettings = getSettings(),
            examHistory = getResults(),
            savedQuestionFolders = getSavedQuestionFolders(),
            savedTopics = getSavedTopicPaths(),
            readQuestions = getReadQuestionIds(),
            readTopics = getReadTopicPaths(),
            rememberedQuestions = getRememberedQuestionIds(),
            rememberedTopics = getRememberedTopicPaths(),
            completedDoseIds = getCompletedDoseIds(),
            completedSyllabusPaths = getCompletedSyllabusPaths(),
            completedAjkerPora = getCompletedAjkerPora(),
            savedContent = mapOf(
                "history" to getSavedHistoryEventIds(),
                "dyk" to getSavedDidYouKnowIds(),
                "authors" to getSavedAuthorIds(),
                "shortcuts" to getSavedMathShortcutIds(),
                "words" to getSavedWordIds(),
                "bn_grammar" to getSavedBanglaGrammar(),
                "en_grammar" to getSavedEnglishGrammar(),
                "current_affairs" to getSavedCurrentAffairIds(),
                "literary_works" to getSavedLiteraryWorkIds(),
                "wct" to getSavedWarCrisisTreatyIds(),
                "organizations" to getSavedOrganizationIds(),
                "equipment" to getSavedEquipmentIds(),
                "confused_terms" to getSavedConfusedTermIds(),
                "acronyms" to getSavedAcronymIds()
            ),
            readContent = mapOf(
                "history" to getReadHistoryEventIds(),
                "dyk" to getReadDidYouKnowIds(),
                "authors" to getReadAuthorIds(),
                "shortcuts" to getReadMathShortcutIds(),
                "words" to getReadWordIds(),
                "bn_grammar" to getReadBanglaGrammar(),
                "en_grammar" to getReadEnglishGrammar(),
                "current_affairs" to getReadCurrentAffairIds(),
                "literary_works" to getReadLiteraryWorkIds(),
                "wct" to getReadWarCrisisTreatyIds(),
                "organizations" to getReadOrganizationIds(),
                "equipment" to getReadEquipmentIds(),
                "confused_terms" to getReadConfusedTermIds(),
                "acronyms" to getReadAcronymIds()
            ),
            searchHistory = getSearchHistoryIds(),
            problematicQuestions = getProblematicQuestionIds(),
            userQuestions = userQuestions,
            userSyllabusJson = userSyllabusJson,
            userDailyDosesJson = userDailyDosesJson,
            pdfLibraryJson = pdfLibraryJson,
            dictionaryBookmarks = dictBookmarks,
            proBookProgress = proBookProgressMap,
            searchHistoryTimestamps = searchTimestamps,
            searchHistoryArchive = searchArchive,
            problematicTimestamps = problematicTimestamps,
            problematicArchive = problematicArchive
        )
    }

    fun exportBackupToFile(targetFile: File): Boolean {
        return try {
            val backup = createBackupData()
            val json = gson.toJson(backup)
            targetFile.writeText(json)
            true
        } catch (e: Exception) {
            e.printStackTrace()
            false
        }
    }

    fun restoreBackupFromPayload(data: UserBackupData): BackupRestoreResult {
        return try {
            data.userProfile?.let { saveUserProfile(it) }
            data.userSettings?.let { saveSettings(it) }
            
            // Exam History
            resultsFile.writeText(gson.toJson(data.examHistory))

            // Folders and legacy flat saved questions
            val foldersToRestore = when {
                data.savedQuestionFolders.isNotEmpty() -> data.savedQuestionFolders
                data.legacySavedQuestions.isNotEmpty() -> mapOf(defaultFolder to data.legacySavedQuestions)
                else -> mapOf(defaultFolder to emptySet())
            }
            saveSavedQuestionFolders(foldersToRestore)

            saveSavedTopicPaths(data.savedTopics)
            saveReadQuestionIds(data.readQuestions)
            saveReadTopicPaths(data.readTopics)
            saveRememberedQuestionIds(data.rememberedQuestions)
            saveRememberedTopicPaths(data.rememberedTopics)
            saveCompletedDoseIds(data.completedDoseIds)
            saveCompletedSyllabusPaths(data.completedSyllabusPaths)
            saveCompletedAjkerPora(data.completedAjkerPora)

            // Saved & Read content sets
            saveSavedHistoryEventIds(data.savedContent["history"] ?: emptySet())
            saveSavedDidYouKnowIds(data.savedContent["dyk"] ?: emptySet())
            saveSavedAuthorIds(data.savedContent["authors"] ?: emptySet())
            saveSavedMathShortcutIds(data.savedContent["shortcuts"] ?: emptySet())
            saveSavedWordIds(data.savedContent["words"] ?: emptySet())
            saveSavedBanglaGrammar(data.savedContent["bn_grammar"] ?: emptySet())
            saveSavedEnglishGrammar(data.savedContent["en_grammar"] ?: emptySet())
            saveSavedCurrentAffairIds(data.savedContent["current_affairs"] ?: emptySet())
            saveSavedLiteraryWorkIds(data.savedContent["literary_works"] ?: emptySet())
            saveSavedWarCrisisTreatyIds(data.savedContent["wct"] ?: emptySet())
            saveSavedOrganizationIds(data.savedContent["organizations"] ?: emptySet())
            saveSavedEquipmentIds(data.savedContent["equipment"] ?: emptySet())
            saveSavedConfusedTermIds(data.savedContent["confused_terms"] ?: emptySet())
            saveSavedAcronymIds(data.savedContent["acronyms"] ?: emptySet())

            saveReadHistoryEventIds(data.readContent["history"] ?: emptySet())
            saveReadDidYouKnowIds(data.readContent["dyk"] ?: emptySet())
            saveReadAuthorIds(data.readContent["authors"] ?: emptySet())
            saveReadMathShortcutIds(data.readContent["shortcuts"] ?: emptySet())
            saveReadWordIds(data.readContent["words"] ?: emptySet())
            saveReadBanglaGrammar(data.readContent["bn_grammar"] ?: emptySet())
            saveReadEnglishGrammar(data.readContent["en_grammar"] ?: emptySet())
            saveReadCurrentAffairIds(data.readContent["current_affairs"] ?: emptySet())
            saveReadLiteraryWorkIds(data.readContent["literary_works"] ?: emptySet())
            saveReadWarCrisisTreatyIds(data.readContent["wct"] ?: emptySet())
            saveReadOrganizationIds(data.readContent["organizations"] ?: emptySet())
            saveReadEquipmentIds(data.readContent["equipment"] ?: emptySet())
            saveReadConfusedTermIds(data.readContent["confused_terms"] ?: emptySet())
            saveReadAcronymIds(data.readContent["acronyms"] ?: emptySet())

            saveSearchHistoryIds(data.searchHistory)
            saveProblematicQuestionIds(data.problematicQuestions)

            if (data.userQuestions.isNotEmpty()) {
                val userFile = File(context.filesDir, "user_questions.json")
                userFile.writeText(gson.toJson(data.userQuestions))
                reimportAll()
            }

            data.userSyllabusJson?.let { File(context.filesDir, "user_syllabus.json").writeText(it) }
            data.userDailyDosesJson?.let { File(context.filesDir, "user_daily_doses.json").writeText(it) }
            data.pdfLibraryJson?.let { File(context.filesDir, "pdf_library.json").writeText(it) }

            // Restore Dictionary Bookmarks
            if (data.dictionaryBookmarks.isNotEmpty()) {
                isr.offlineproject.bcsguru.utils.DictionaryBookmarks.clearAll(context)
                data.dictionaryBookmarks.forEach { line ->
                    val tab = line.indexOf('\t')
                    if (tab > 0) {
                        val word = line.substring(0, tab)
                        val meaning = line.substring(tab + 1)
                        isr.offlineproject.bcsguru.utils.DictionaryBookmarks.toggle(context, word, meaning)
                    }
                }
            }

            // Restore ProBook Reading Progress
            if (data.proBookProgress.isNotEmpty()) {
                val probookManager = isr.offlineproject.bcsguru.data.ProBookProgressManager(context)
                data.proBookProgress.forEach { (bookId, pct) ->
                    probookManager.saveScrollPosition(bookId, pct, 100)
                }
            }

            // Search History & Problematic Question Archives/Timestamps
            if (data.searchHistoryTimestamps.isNotEmpty()) {
                searchHistoryTimestampsFile.writeText(gson.toJson(data.searchHistoryTimestamps))
            }
            if (data.searchHistoryArchive.isNotEmpty()) {
                searchHistoryArchiveFile.writeText(gson.toJson(data.searchHistoryArchive))
            }
            if (data.problematicTimestamps.isNotEmpty()) {
                problematicTimestampsFile.writeText(gson.toJson(data.problematicTimestamps))
            }
            if (data.problematicArchive.isNotEmpty()) {
                problematicArchiveFile.writeText(gson.toJson(data.problematicArchive))
            }

            BackupRestoreResult(
                success = true,
                message = "সফলভাবে ডাটা ব্যাকআপ রিস্টোর হয়েছে",
                examCount = data.examHistory.size,
                savedQuestionsCount = foldersToRestore.values.flatten().toSet().size,
                readQuestionsCount = data.readQuestions.size,
                userQuestionsCount = data.userQuestions.size,
                dictionaryBookmarksCount = data.dictionaryBookmarks.size,
                proBookProgressCount = data.proBookProgress.size,
                completedSyllabusCount = data.completedSyllabusPaths.size,
                readTopicsCount = data.readTopics.size,
                timestamp = data.backupTimestamp
            )
        } catch (e: Exception) {
            e.printStackTrace()
            BackupRestoreResult(
                success = false,
                message = "রিস্টোর ব্যর্থ: ${e.message}"
            )
        }
    }
}

