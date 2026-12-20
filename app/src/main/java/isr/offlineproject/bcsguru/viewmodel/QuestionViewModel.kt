package isr.offlineproject.bcsguru.viewmodel

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import isr.offlineproject.bcsguru.model.*
import isr.offlineproject.bcsguru.repository.QuestionRepository
import isr.offlineproject.bcsguru.repository.SyllabusRepository
import isr.offlineproject.bcsguru.utils.NetworkGate
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.update
import androidx.lifecycle.SavedStateHandle
import kotlinx.coroutines.launch
import kotlinx.coroutines.delay
import kotlinx.coroutines.withContext
import kotlinx.coroutines.Job
import kotlinx.coroutines.CoroutineExceptionHandler
import java.text.SimpleDateFormat
import java.util.*
import java.io.InputStream
import android.content.Context
import android.net.Uri
import isr.offlineproject.bcsguru.service.AlarmHelper
import isr.offlineproject.bcsguru.service.SmartRoutineScheduler


enum class MainScreen {
    HOME, STUDY, PRACTICE, QUESTION_BANK, PROFILE, HISTORY, SEARCH, SYLLABUS, LEARNING, EXAM, RESULT, NOTES, EXAM_SELECTION,
    PRACTICE_SETUP, JOB_EXAMS, JOB_QUESTIONS, SAVED_ITEMS, SETTINGS, UPLOAD, STUDY_PLAN,
    CURRENT_AFFAIRS, CURRENT_AFFAIRS_DETAIL, JOB_CIRCULARS, ADVANCED_STUDY_PLAN, PREPARATION_TRACKER, HISTORY_DETAIL, REAL_EXAM, 
    LOADING, // Added for loading state
    PDF_GENERATOR, OMR_GENERATOR, OMR_SCANNER, STATISTICS_ZONE, DATABASE_MGMT,
    LEADERBOARD, XP_TASKS, PDF_VIEWER, PDF_LIBRARY, PDF_BOOK_LIST, WEAK_AREA_ANALYSIS, WEAK_AREA_SELECTION,
    QUESTION_DETAIL,
    INTERACTIVE_MAP,
    HISTORY_DISCOVERY,
    HISTORY_TIMELINE,
    DID_YOU_KNOW_LIST,
    DID_YOU_KNOW_DETAIL,
    AUTHOR_LIST,
    AUTHOR_DETAIL,
    MATH_SHORTCUT_LIST,
    MATH_SHORTCUT_DETAIL,
    MATH_PRACTICE,
    WORD_LIST,
    WORD_DETAIL,
    BANGLA_GRAMMAR_LIST,
    BANGLA_GRAMMAR_DETAIL,
    ENGLISH_GRAMMAR_LIST,
    ENGLISH_GRAMMAR_DETAIL,
    LITERARY_WORK_LIST,
    LITERARY_WORK_DETAIL,
    WAR_CRISIS_TREATY_LIST,
    WAR_CRISIS_TREATY_DETAIL,
    ORGANIZATION_LIST,
    ORGANIZATION_DETAIL,
    EQUIPMENT_LIST,
    EQUIPMENT_DETAIL,
    MULTIPLAYER_SETUP,
    MULTIPLAYER_BATTLE,
    CONFUSED_TERM_LIST,
    CONFUSED_TERM_DETAIL,
    ACRONYM_LIST,
    ACRONYM_DETAIL,
    PRO_BOOK_VIEWER,
    WIKI_READER,
    SAVED_WIKI,
    ADMIN_PANEL,
    SEARCH_HISTORY,
    PROBLEMATIC,
    DICTIONARY,
    CSV_IMPORT,
    VIDEO,
    DOPAMIN
}





enum class LibraryType {
    GLOBAL, QUESTION_BANK, PRO_BOOK, USER_PDF
}

data class PracticeConfig(
    val subject: String = "All",
    val questionCount: Int = 20,
    val timeLimit: Int = 20 // minutes
)

enum class McqFilterMode { ALL, UNREAD, REMEMBERED, NOT_REMEMBERED }

data class ContinueReadingSession(
    val kind: String, // "TOPIC", "BANK", or "BATCH"
    val title: String,
    val subtitle: String,
    val syllabusPath: List<String> = emptyList(),
    val bankCategory: String? = null,
    val bankYearOrGroup: String? = null,
    val bankSetName: String? = null,
    val batchPaths: List<List<String>> = emptyList(),
    val batchShuffle: Boolean = true,
    val batchShuffleOptions: Boolean = true,
    val batchShuffleSeed: Long = 0L,
    val scrollIndex: Int = 0,
    val scrollOffset: Int = 0,
    val totalCount: Int = 0,
    val answerResults: Map<String, Boolean> = emptyMap(),
    val updatedAt: Long = System.currentTimeMillis()
)

data class SearchFilters(
    val selectedSubject: String? = null,
    val selectedDifficulty: String? = null,
    val selectedImportance: String? = null,
    val selectedExamSource: String? = null,
    val searchScope: String = "all", // "all", "question", "options", "explanation"
    val bookmarkedOnly: Boolean = false,
    val openFilterSheetOnEntry: Boolean = false
)

data class UIState(
    val currentScreen: MainScreen = MainScreen.HOME,
    val questions: List<Question> = emptyList(),
    val currentQuestionIndex: Int = 0,
    val score: Double = 0.0,
    val isExamFinished: Boolean = false,
    val syllabusTree: List<SyllabusNode> = emptyList(),
    val currentLearningContent: LearningContent? = null,
    val examMode: String = "Practice",
    // Whether the current exam session reveals correct/wrong + explanation right
    // after each answer. True for Practice/Quick Sprint/Weak Area Recovery and
    // for a Live Test whose screen preference is "instant"; false for
    // Model/Live/Real (feedback only after submission). Set by startExam().
    val showInstantFeedback: Boolean = true,
    val selectedSubject: String? = null,
    val searchResults: List<Question> = emptyList(),
    val searchFilters: SearchFilters = SearchFilters(),
    val selectedSearchQuestion: Question? = null,
    val examHistory: List<QuizResult> = emptyList(),
    val recentExamHistory: List<QuizResult> = emptyList(),
    val userProfile: UserProfile = UserProfile("BCS Candidate", "Beginner", xp = 0),
    val practiceConfig: PracticeConfig = PracticeConfig(),
    val savedQuestionIds: Set<String> = emptySet(),
    val savedQuestionFolders: Map<String, Set<String>> = emptyMap(),
    val selectedJobCategory: String? = null,
    val currentJobSetName: String? = null,
    val syllabusPath: List<String> = emptyList(),
    val dailyDoses: List<isr.offlineproject.bcsguru.model.DailyDose> = emptyList(),
    val userSettings: UserSettings = UserSettings(),
    val questionBankTab: Int = 0,
    val completedDoseIds: Set<String> = emptySet(),
    val completedSyllabusPaths: Set<String> = emptySet(),
    val dbStats: DbStats = DbStats(),
    val selectedHistoryResult: QuizResult? = null,
    val currentSelectedAnswers: Map<String, Int> = emptyMap(),
    val remainingTimeSeconds: Int? = null,
    val recommendedTopics: List<RecommendedTopic> = emptyList(),
    val pdfList: List<isr.offlineproject.bcsguru.model.PdfResource> = emptyList(),
    val selectedPdfPath: String? = null,
    val selectedPdfPage: Int = 0,
    val globalPdfLibrary: List<isr.offlineproject.bcsguru.model.PdfLibrarySubject> = emptyList(),
    val questionBankLibrary: List<isr.offlineproject.bcsguru.model.PdfLibrarySubject> = emptyList(),
    val proBookLibrary: List<isr.offlineproject.bcsguru.model.PdfLibrarySubject> = emptyList(),
    val userPdfLibrary: List<isr.offlineproject.bcsguru.model.PdfLibrarySubject> = emptyList(),
    val currentLibraryType: LibraryType = LibraryType.GLOBAL,
    val selectedLibrarySubject: isr.offlineproject.bcsguru.model.PdfLibrarySubject? = null,
    val currentSessionXp: Int = 0,
    val selectedPath: List<String>? = null,
    val practicedCountMap: Map<String, Int> = emptyMap(),
    // Cache for directory stats: Path String -> (Total, Practiced, Percentage)
    val pathProgress: Map<String, Triple<Int, Int, Int>> = emptyMap(),
    val isLoadingStats: Boolean = false,
    val isDatabaseLoading: Boolean = false,
    val dbLoadingProgress: Float = 0f,
    val refreshVersion: Int = 0,
    val isRefreshing: Boolean = false,
    val refreshProgress: Float = 0f,
    val refreshProgressMessage: String = "",
    val jobSets: List<String> = emptyList(),
    val currentTopicQuestions: List<Question> = emptyList(),
    val isPdfViewMode: Boolean = false,
    val isLoadingTopicQuestions: Boolean = false,
    // Session-scoped option shuffle for batch reading — set by the batch
    // reading dialog in SyllabusScreen (NOT the persisted settings toggle,
    // which only seeds the dialog). LearningScreen reads this when rendering
    // batch-reading questions so the dialog choice applies immediately.
    val batchReadingShuffleOptions: Boolean = true,
    // True while Learning shows a multi-topic batch reading session (set by
    // [loadBatchTopicsReading], cleared by [loadPdfLibrary]). Gates the
    // session-scoped option shuffle above so regular topic reading keeps
    // following the global settings toggle.
    val isBatchReading: Boolean = false,
    val savedTopicPaths: Set<String> = emptySet(),
    val rememberedQuestionIds: Set<String> = emptySet(),
    val readQuestionIds: Set<String> = emptySet(),
    val rememberedTopicPaths: Set<String> = emptySet(),
    val readTopicPaths: Set<String> = emptySet(),
    // Dated study activities (practice/sprint/reading) shown on the smart calendar
    val studyActivities: List<StudyActivity> = emptyList(),
    val mcqFilterMode: McqFilterMode = McqFilterMode.ALL,
    val smartDuplicateFilter: Boolean = true,
    val continueReadingSession: ContinueReadingSession? = null,
    val pendingReadingScroll: Pair<Int, Int>? = null,
    val readingAnswerResults: Map<String, Boolean> = emptyMap(),
    val selectedHistoryEvent: isr.offlineproject.bcsguru.model.HistoryEvent? = null,
    val selectedDidYouKnow: isr.offlineproject.bcsguru.model.DidYouKnow? = null,
    val testSearchQuery: String? = null,
    val historyDiscoveryTabIndex: Int = 0,
    val selectedAuthor: isr.offlineproject.bcsguru.model.Author? = null,
    val selectedMathShortcut: isr.offlineproject.bcsguru.model.MathShortcut? = null,
    val selectedWord: isr.offlineproject.bcsguru.model.Word? = null,
    val selectedCurrentAffair: isr.offlineproject.bcsguru.model.CurrentAffair? = null,
    val selectedWarCrisisTreaty: isr.offlineproject.bcsguru.model.WarCrisisTreaty? = null,
    val selectedOrganization: isr.offlineproject.bcsguru.model.Organization? = null,
    val selectedEquipment: isr.offlineproject.bcsguru.model.Equipment? = null,
    val selectedConfusedTerm: isr.offlineproject.bcsguru.model.ConfusedTerm? = null,
    val selectedAcronym: isr.offlineproject.bcsguru.model.Acronym? = null,
    // Active filtered lists for Topic Knowledge Explorer detail pagers:
    val activeFilteredGrammarRules: List<isr.offlineproject.bcsguru.model.GrammarRule>? = null,
    val activeFilteredEnglishGrammarRules: List<isr.offlineproject.bcsguru.model.GrammarRule>? = null,
    val activeFilteredAuthors: List<isr.offlineproject.bcsguru.model.Author>? = null,
    val activeFilteredLiteraryWorks: List<isr.offlineproject.bcsguru.model.LiteraryWork>? = null,
    val activeFilteredWords: List<isr.offlineproject.bcsguru.model.Word>? = null,
    val activeFilteredHistoryEvents: List<isr.offlineproject.bcsguru.model.HistoryEvent>? = null,
    val activeFilteredWarCrisisTreaties: List<isr.offlineproject.bcsguru.model.WarCrisisTreaty>? = null,
    val activeFilteredOrganizations: List<isr.offlineproject.bcsguru.model.Organization>? = null,
    val activeFilteredEquipment: List<isr.offlineproject.bcsguru.model.Equipment>? = null,
    val activeFilteredConfusedTerms: List<isr.offlineproject.bcsguru.model.ConfusedTerm>? = null,
    val activeFilteredAcronyms: List<isr.offlineproject.bcsguru.model.Acronym>? = null,
    val activeFilteredMathShortcuts: List<isr.offlineproject.bcsguru.model.MathShortcut>? = null,
    val activeFilteredDidYouKnow: List<isr.offlineproject.bcsguru.model.DidYouKnow>? = null,
    // ProBook Viewer
    val proBookHtmlContent: String? = null,
    val proBookTitle: String? = null,
    val proBookId: String? = null,
    // Wiki reader — a saved full article to open instantly (set by SavedWikiScreen)
    val wikiArticleToOpen: isr.offlineproject.bcsguru.data.WikiArticle? = null,
    // Saved/Read States
    val savedHistoryEventIds: Set<String> = emptySet(),
    val readHistoryEventIds: Set<String> = emptySet(),
    val savedDidYouKnowIds: Set<String> = emptySet(),
    val readDidYouKnowIds: Set<String> = emptySet(),
    val savedAuthorIds: Set<String> = emptySet(),
    val readAuthorIds: Set<String> = emptySet(),
    val savedMathShortcutIds: Set<String> = emptySet(),
    val readMathShortcutIds: Set<String> = emptySet(),
    val savedWordIds: Set<String> = emptySet(),
    val readWordIds: Set<String> = emptySet(),
    val savedBanglaGrammarIds: Set<String> = emptySet(),
    val readBanglaGrammarIds: Set<String> = emptySet(),
    val savedEnglishGrammarIds: Set<String> = emptySet(),
    val readEnglishGrammarIds: Set<String> = emptySet(),
    val savedCurrentAffairIds: Set<String> = emptySet(),
    val readCurrentAffairIds: Set<String> = emptySet(),
    val savedLiteraryWorkIds: Set<String> = emptySet(),
    val readLiteraryWorkIds: Set<String> = emptySet(),
    val savedWarCrisisTreatyIds: Set<String> = emptySet(),
    val readWarCrisisTreatyIds: Set<String> = emptySet(),
    val savedOrganizationIds: Set<String> = emptySet(),
    val readOrganizationIds: Set<String> = emptySet(),
    val savedEquipmentIds: Set<String> = emptySet(),
    val readEquipmentIds: Set<String> = emptySet(),
    val savedConfusedTermIds: Set<String> = emptySet(),
    val readConfusedTermIds: Set<String> = emptySet(),
    val savedAcronymIds: Set<String> = emptySet(),
    val readAcronymIds: Set<String> = emptySet(),
    // Math practice: optional pre-selected category (set when arriving from a shortcut topic)
    val mathPracticeCategory: String? = null,
    // Scroll Positions
    val historyScrollIndex: Int = 0,
    val dykScrollIndex: Int = 0,
    val authorScrollIndex: Int = 0,
    val mathShortcutScrollIndex: Int = 0,
    val wordScrollIndex: Int = 0,
    val banglaGrammarScrollIndex: Int = 0,
    val englishGrammarScrollIndex: Int = 0,
    val currentAffairsScrollIndex: Int = 0,
    val literaryWorkScrollIndex: Int = 0,
    val warCrisisTreatyScrollIndex: Int = 0,
    val organizationScrollIndex: Int = 0,
    val equipmentScrollIndex: Int = 0,
    val confusedTermScrollIndex: Int = 0,
    val acronymScrollIndex: Int = 0,
    // Content Lists
    val banglaGrammarRules: List<isr.offlineproject.bcsguru.model.GrammarRule> = emptyList(),
    val englishGrammarRules: List<isr.offlineproject.bcsguru.model.GrammarRule> = emptyList(),
    val currentAffairs: List<isr.offlineproject.bcsguru.model.CurrentAffair> = emptyList(),
    val literaryWorks: List<isr.offlineproject.bcsguru.model.LiteraryWork> = emptyList(),
    val warCrisisTreaties: List<isr.offlineproject.bcsguru.model.WarCrisisTreaty> = emptyList(),
    val organizations: List<isr.offlineproject.bcsguru.model.Organization> = emptyList(),
    val equipmentList: List<isr.offlineproject.bcsguru.model.Equipment> = emptyList(),
    val confusedTerms: List<isr.offlineproject.bcsguru.model.ConfusedTerm> = emptyList(),
    val acronyms: List<isr.offlineproject.bcsguru.model.Acronym> = emptyList(),
    val historyEvents: List<isr.offlineproject.bcsguru.model.HistoryEvent> = emptyList(),
    val didYouKnowFacts: List<isr.offlineproject.bcsguru.model.DidYouKnow> = emptyList(),
    val authors: List<isr.offlineproject.bcsguru.model.Author> = emptyList(),
    val mathShortcuts: List<isr.offlineproject.bcsguru.model.MathShortcut> = emptyList(),
    val words: List<isr.offlineproject.bcsguru.model.Word> = emptyList(),
    val homeHistoryEvents: List<isr.offlineproject.bcsguru.model.HistoryEvent> = emptyList(),
    val homeDidYouKnowFacts: List<isr.offlineproject.bcsguru.model.DidYouKnow> = emptyList(),
    val homeAuthors: List<isr.offlineproject.bcsguru.model.Author> = emptyList(),
    val homeMathShortcuts: List<isr.offlineproject.bcsguru.model.MathShortcut> = emptyList(),
    val homeWords: List<isr.offlineproject.bcsguru.model.Word> = emptyList(),
    val homeBanglaGrammarRules: List<isr.offlineproject.bcsguru.model.GrammarRule> = emptyList(),
    val homeEnglishGrammarRules: List<isr.offlineproject.bcsguru.model.GrammarRule> = emptyList(),
    val homeWarCrisisTreaties: List<isr.offlineproject.bcsguru.model.WarCrisisTreaty> = emptyList(),
    val homeOrganizations: List<isr.offlineproject.bcsguru.model.Organization> = emptyList(),
    val homeEquipmentList: List<isr.offlineproject.bcsguru.model.Equipment> = emptyList(),
    val homeConfusedTerms: List<isr.offlineproject.bcsguru.model.ConfusedTerm> = emptyList(),
    val homeAcronyms: List<isr.offlineproject.bcsguru.model.Acronym> = emptyList(),
    val homeLiteraryWorks: List<isr.offlineproject.bcsguru.model.LiteraryWork> = emptyList(),
    val selectedGrammarRule: isr.offlineproject.bcsguru.model.GrammarRule? = null,
    val selectedLiteraryWork: isr.offlineproject.bcsguru.model.LiteraryWork? = null,
    // Ajker Pora smart state
    val completedAjkerPoraToday: Set<String> = emptySet(),
    val subjectAccuracyMap: Map<String, Int> = emptyMap(),
    val studyDayNumber: Int = 0,
    val syllabusTotalQuestions: Int = 0,
    val syllabusPracticedQuestions: Int = 0,
    // Leaf-topic count of the real syllabus tree — the home "সিলেবাস" card's
    // denominator (computed when the syllabus loads, not a mock constant).
    val syllabusTopicTotal: Int = 0,
    val smartSuggestedGoal: Int = 50,
    // Smart study plan (built by StudyPlanEngine) — regenerated on every visit and
    // whenever syllabus progress changes, so it always reflects reality.
    val studyPlan: isr.offlineproject.bcsguru.model.StudyPlan? = null,
    val preparationAnalysis: isr.offlineproject.bcsguru.model.PreparationAnalysis? = null,
    // True while a fresh plan is being (re)built in the background. The planner
    // shows an animated loading card when no plan is published yet, and a slim
    // "refreshing" bar when the cached plan is still on screen.
    val isPlanBuilding: Boolean = false,
    // Unread analyzer: everything still left to read + a concrete completion
    // process (tips + ordered steps). Rebuilt with every plan refresh.
    val unreadAnalysis: isr.offlineproject.bcsguru.model.UnreadAnalysis =
        isr.offlineproject.bcsguru.model.UnreadAnalysis(),
    // Set when a plan-day streak milestone (7/30/60/100 days) is reached — the
    // global overlay plays confetti + shows the XP breakdown until dismissed.
    val milestoneCelebration: isr.offlineproject.bcsguru.model.MilestoneCelebration? = null,
    // Questions solved today vs today's plan question target (extra-credit badge).
    val todayQuestionProgress: isr.offlineproject.bcsguru.model.QuestionTargetProgress =
        isr.offlineproject.bcsguru.model.QuestionTargetProgress(),
    // Dated read-question log: date (yyyy-MM-dd) -> distinct questions read that
    // day (persisted) — the calendar shows exact per-day read counts from this.
    val readQuestionCountByDate: Map<String, Int> = emptyMap(),
    // Separate "questions solved" streak: consecutive days the daily question
    // target was met (vs the plan-day streak from completedPlanDays).
    val questionStreak: Int = 0,
    val questionBestStreak: Int = 0,
    // Cached dashboard stats for faster HomeScreen navigation
    val cachedAccuracy: Int = 0,
    val cachedStreak: Int = 0,
    val cachedTodayPracticedCount: Int = 0,
    val cachedAvgScore: Int = 0,
    val todaysStudyTopics: List<String> = emptyList(),
    val studentLevel: Triple<String, Int, Float> = Triple("Beginner", 0, 0f),
    val homeScrollPosition: Int = 0,
    val homeScrollOffset: Int = 0,
    // Syllabus Screen Specific
    val syllabusTab: Int = 0, // 0: Syllabus, 1: Question Bank
    val syllabusDrillPath: List<String> = emptyList(),
    val selectedQuestionBankCategory: String? = null, // "BCS", "Primary"
    val bcsExams: List<String> = emptyList(),
    val primaryExams: List<String> = emptyList(),
    val ntrcaExams: List<String> = emptyList(),
    val jobSolutionExams: List<String> = emptyList(),
    val selectedPrimaryYear: String? = null,
    val selectedSyllabusBcsSet: String? = null,
    val isNavigatingBack: Boolean = false,
    // The screen the user was on when they opened a topic into Learning
    // (planner, tracker, home, syllabus/question-bank drill-down, saved items,
    // notification deep-link, …). Learning's back button returns exactly here.
    // Recorded in loadPdfLibrary() so every Learning entry is covered.
    val learningBackTarget: MainScreen? = null,
    val detailBackTarget: MainScreen? = null,
    val isSuperUser: Boolean = false,
    // Search History
    val searchHistoryQuestions: List<Question> = emptyList(),
    val problematicQuestionIds: Set<String> = emptySet(),
    val archivedSearchCount: Int = 0,
    val archivedProblematicCount: Int = 0,
    val showTour: Boolean = false,
    val showPostExamHint: Boolean = false,
    // Shared CSV content from other apps
    val sharedCsvContent: String? = null,
    // Video Player state (controls bottom bar visibility)
    val isVideoPlayerActive: Boolean = false,
    // Video Bookmarks
    val savedVideos: List<VideoBookmark> = emptyList(),
    val watchHistory: List<VideoBookmark> = emptyList()
)

data class RankCandidate(
    val rank: Int,
    val name: String,
    val title: String,
    val xp: Int,
    val level: String
)

data class LevelInfo(
    val name: String,
    val minXp: Int,
    val maxXp: Int,
    val description: String,
    val color: String // Hex string
)

data class XpTask(
    val id: Int,
    val key: String,               // stable claim key ("XP-1000", "DAILY_SOLVED", …)
    val title: String,
    val description: String,
    val target: Int,
    val current: Int,
    val category: String,          // stable group id: daily/streak/xp/global/subject/score/exam/dose/accuracy
    val rewardXp: Int = 0,         // XP granted the FIRST time the task completes
    val isMilestone: Boolean = false, // crossing it fires the confetti milestone overlay
    val tier: String = ""         // Beginner / Intermediate / Advanced / Expert / Master
)

data class DbStats(
    val totalQuestions: Int = 0,
    val totalTopics: Int = 0,
    val totalDoses: Int = 0
)

data class WeakAreaInfo(
    val topic: String,
    val subject: String,
    val errorCount: Int,
    val priorityScore: Double,
    val priorityLabel: String // "High", "Medium", "Low"
)

/** Current week's question-progress chart: values Sat→Fri + which slot is today. */
data class WeeklyProgress(
    val values: List<Int> = emptyList(),
    val todayIndex: Int = 6
)

data class StatisticsData(
    val overallAccuracy: Int,
    val subjectStats: List<SubjectStat>,
    val weakAreas: List<WeakAreaInfo>,
    val questionCoverage: Pair<Int, Int>,
    val performanceTrend: List<Double>,
    val averageTime: Int,
    val streak: Int,
    val bestScore: Double,
    val isAnalysisComplete: Boolean = false,
    val levelInfo: Triple<String, Int, Float>,
    val weeklyActivity: List<Int>,
    val levelThresholds: List<LevelInfo>
)

data class SubjectStat(
    val subject: String,
    val correct: Double,
    val total: Int,
    val accuracy: Double
)







class QuestionViewModel(
    private val savedStateHandle: SavedStateHandle,
    private val repository: QuestionRepository,
    private val syllabusRepository: SyllabusRepository,
    private val dailyDoseRepository: isr.offlineproject.bcsguru.repository.DailyDoseRepository
) : ViewModel() {
    private var timerJob: Job? = null
    private var jobQuestionsJob: Job? = null

    // Per-subject solved-question counts used by getXpTasks(). Rebuilt lazily
    // when the examHistory list reference changes, so per-read-tap reward checks
    // stay cheap (no O(history × subjects) scan on every call).
    private var subjectSolvedCache: Map<String, Int> = emptyMap()
    private var subjectSolvedCacheSource: List<QuizResult>? = null

    private val _uiState = MutableStateFlow(UIState())
    val uiState: StateFlow<UIState> = _uiState

    private val _statisticsState = MutableStateFlow<StatisticsData?>(null)
    val statisticsState: StateFlow<StatisticsData?> = _statisticsState

    // No cachedQuestionMap — use repository.getQuestionsByIds() for targeted lookups.

    /**
     * Catches unhandled exceptions from viewModelScope.launch coroutines
     * and logs them instead of crashing the app silently.
     */
    private val crashHandler = CoroutineExceptionHandler { _, throwable ->
        android.util.Log.e("ViewModelCrash", "Unhandled coroutine exception", throwable)
    }

    init {
        val tVmInit = System.currentTimeMillis()
        // Home screen starts from the top on cold start / restart.
        // Clear any legacy persisted scroll prefs so restart always shows from start.
        try {
            val prefs = repository.getContext().getSharedPreferences(
                "bcs_guru_prefs", android.content.Context.MODE_PRIVATE
            )
            val savedSmartFilter = prefs.getBoolean("smart_duplicate_filter", true)
            val savedContinueJson = prefs.getString("continue_reading_session", null)
            val savedContinue = if (!savedContinueJson.isNullOrBlank()) {
                try {
                    com.google.gson.Gson().fromJson(savedContinueJson, ContinueReadingSession::class.java)
                } catch (_: Exception) { null }
            } else null
            _uiState.update { it.copy(
                smartDuplicateFilter = savedSmartFilter,
                continueReadingSession = savedContinue
            ) }
            prefs.edit()
                .remove("home_scroll_position")
                .remove("home_scroll_offset")
                .apply()
        } catch (_: Exception) { }
        initializeRepositories()
        loadAllData()
        initializeDatabase()
        android.util.Log.d("StartupTrace", "[≈0ms] ViewModel init dispatched (took ${System.currentTimeMillis() - tVmInit}ms)")
    }

    private fun initializeRepositories() {
        viewModelScope.launch(kotlinx.coroutines.Dispatchers.IO) {
            val t0 = System.currentTimeMillis()
            syllabusRepository.initialize()
            dailyDoseRepository.initialize()
            _uiState.update { it.copy(
                syllabusTree = syllabusRepository.getSyllabusTree(),
                dailyDoses = dailyDoseRepository.getDailyDoses(),
                globalPdfLibrary = syllabusRepository.getGlobalPdfLibrary(),
                questionBankLibrary = syllabusRepository.getQuestionBankLibrary(),
                proBookLibrary = syllabusRepository.getProBookLibrary(),
                userPdfLibrary = syllabusRepository.getAllUserPdfs()
            )}
            refreshRecommendedTopics()
            // Prewarm stories cache on background IO thread during startup
            try {
                isr.offlineproject.bcsguru.ui.screens.StoryCache.getOrBuild(
                    repository.getContext(),
                    _uiState.value.userSettings.language == "English"
                )
            } catch (_: Exception) {}
            android.util.Log.d("StartupTrace", "[≈0ms] initializeRepositories done (took ${System.currentTimeMillis() - t0}ms)")
        }
    }

    private fun loadAllData() {
        viewModelScope.launch(kotlinx.coroutines.Dispatchers.IO) {
            val t0 = System.currentTimeMillis()
            val history = repository.getResults()
            val savedIds = repository.getSavedQuestionIds()
            val settings = repository.getSettings()
            val profile = repository.getUserProfile()
            val doses = repository.getCompletedDoseIds()
            val syl = repository.getCompletedSyllabusPaths()
            val studyActivities = repository.getStudyActivities()

            // ── Plan fast boot ──────────────────────────────────────────────
            // Publish settings + progress + the persisted plan snapshot BEFORE
            // the heavy content loads below, so the study planner and the home
            // "আজকের পড়া" list render right away. Awaiting the syllabus repo
            // init guarantees the structural signature is taken against the
            // real tree — so the first refresh REUSES the cached plan instead
            // of rebuilding it from scratch.
            val readPaths = repository.getReadTopicPaths()
            // Prewarm the bank-tree memo on the IO thread so the plan-signature
            // checks (which may run on the main thread) are pure map lookups.
            repository.getBankSyllabusTree(repository.normalizeBankKey(settings.studyPlanBank))
            syllabusRepository.initialize()
            // Publish the ডেইলি ডোজ here too (idempotent init): if the
            // initializeRepositories coroutine is ever interrupted before its
            // own publish, the home card still gets its doses — and it renders
            // immediately instead of waiting for that slower path.
            dailyDoseRepository.initialize()
            loadSyllabus()
            _uiState.update {
                it.copy(
                    userSettings = settings,
                    examHistory = history,
                    completedSyllabusPaths = syl,
                    readTopicPaths = readPaths,
                    dailyDoses = dailyDoseRepository.getDailyDoses()
                )
            }
            try {
                val cached = repository.loadStudyPlanCache()
                // Gson-deserialized old snapshots can carry null list fields —
                // normalize before the plan reaches the UI (see defensive()).
                val cachedPlan = cached?.plan?.defensive()
                if (cachedPlan != null) {
                    val sig = planInputSignature(_uiState.value)
                    if (cached.signature == sig) lastPlanSignature = sig
                    // Only treat the cached plan as REUSABLE when it was
                    // genuinely built from the CURRENT structural inputs — a
                    // stale snapshot (topics completed since it was written)
                    // must trigger a rebuild so completed topics drop out of
                    // future days. Old caches carry "" and rebuild once.
                    val structureSig = planStructureSignature(_uiState.value)
                    if (cached.structureSignature.isNotEmpty() &&
                        cached.structureSignature == structureSig
                    ) {
                        lastPlanStructureSignature = structureSig
                    }
                    _uiState.update {
                        it.copy(studyPlan = cachedPlan, preparationAnalysis = cached.analysis)
                    }
                }
            } catch (e: Exception) { } finally {
                // Always mark the cache checked (even on failure) so an early
                // concurrent refresh never blocks plan building forever.
                planCacheChecked = true
            }

            // Calculate derived data in background
            val practicedMap = calculatePracticedCounts(history)
            
            // Load content lists
            val banglaRules = repository.loadBanglaGrammarRules()
            val englishRules = repository.loadEnglishGrammarRules()
            val currentAffs = repository.loadCurrentAffairs()
            val litWorks = repository.loadLiteraryWorks()
            val treaties = repository.loadWarCrisisTreaties()
            val orgs = repository.loadOrganizations()
            val equip = repository.loadEquipment()
            val confused = repository.loadConfusedTerms()
            val acros = repository.loadAcronyms()
            val histEvents = repository.loadHistoryEvents()
            val dykFacts = repository.loadDidYouKnowFacts()
            val auths = repository.loadAuthors()
            val mathShorts = repository.loadMathShortcuts()
            val wrds = repository.loadWords()

            // Pre-shuffle and take preview items for home screen on IO thread
            val homeHist = histEvents.shuffled().take(4)
            val homeDyk = dykFacts.shuffled().take(4)
            val homeAuth = auths.shuffled().take(4)
            val homeMath = mathShorts.shuffled().take(4)
            val homeWrd = wrds.shuffled().take(4)
            val homeBangla = banglaRules.shuffled().take(4)
            val homeEnglish = englishRules.shuffled().take(4)
            val homeTreaties = treaties.shuffled().take(4)
            val homeOrgs = orgs.shuffled().take(4)
            val homeEquip = equip.shuffled().take(4)
            val homeConfused = confused.shuffled().take(4)
            val homeAcros = acros.shuffled().take(4)
            val homeLit = litWorks.shuffled().take(4)

            val savedFolders = repository.getSavedQuestionFolders()
            // Update UI State in one go (StateFlow is thread-safe)
            _uiState.update { it.copy(
                examHistory = history,
                recentExamHistory = history.asReversed(),
                practicedCountMap = practicedMap,
                savedQuestionIds = savedIds,
                savedQuestionFolders = savedFolders,
                readQuestionIds = repository.getReadQuestionIds(),
                rememberedQuestionIds = repository.getRememberedQuestionIds(),
                userSettings = settings,
                userProfile = profile,
                completedDoseIds = doses,
                completedSyllabusPaths = syl,
                studyActivities = studyActivities,
                readQuestionCountByDate = repository.getReadQuestionCountByDate(),
                // Load new persistent states
                savedHistoryEventIds = repository.getSavedHistoryEventIds(),
                readHistoryEventIds = repository.getReadHistoryEventIds(),
                savedDidYouKnowIds = repository.getSavedDidYouKnowIds(),
                readDidYouKnowIds = repository.getReadDidYouKnowIds(),
                savedAuthorIds = repository.getSavedAuthorIds(),
                readAuthorIds = repository.getReadAuthorIds(),
                savedMathShortcutIds = repository.getSavedMathShortcutIds(),
                readMathShortcutIds = repository.getReadMathShortcutIds(),
                savedWordIds = repository.getSavedWordIds(),
                readWordIds = repository.getReadWordIds(),
                rememberedTopicPaths = repository.getRememberedTopicPaths(),
                readTopicPaths = repository.getReadTopicPaths(),
                savedBanglaGrammarIds = repository.getSavedBanglaGrammar(),
                readBanglaGrammarIds = repository.getReadBanglaGrammar(),
                savedEnglishGrammarIds = repository.getSavedEnglishGrammar(),
                readEnglishGrammarIds = repository.getReadEnglishGrammar(),
                savedCurrentAffairIds = repository.getSavedCurrentAffairIds(),
                readCurrentAffairIds = repository.getReadCurrentAffairIds(),
                banglaGrammarRules = banglaRules,
                englishGrammarRules = englishRules,
                currentAffairs = currentAffs,
                literaryWorks = litWorks,
                completedAjkerPoraToday = repository.getCompletedAjkerPora(),
                savedLiteraryWorkIds = repository.getSavedLiteraryWorkIds(),
                readLiteraryWorkIds = repository.getReadLiteraryWorkIds(),
                warCrisisTreaties = treaties,
                savedWarCrisisTreatyIds = repository.getSavedWarCrisisTreatyIds(),
                readWarCrisisTreatyIds = repository.getReadWarCrisisTreatyIds(),
                organizations = orgs,
                savedOrganizationIds = repository.getSavedOrganizationIds(),
                readOrganizationIds = repository.getReadOrganizationIds(),
                equipmentList = equip,
                savedEquipmentIds = repository.getSavedEquipmentIds(),
                readEquipmentIds = repository.getReadEquipmentIds(),
                confusedTerms = confused,
                savedConfusedTermIds = repository.getSavedConfusedTermIds(),
                readConfusedTermIds = repository.getReadConfusedTermIds(),
                acronyms = acros,
                savedAcronymIds = repository.getSavedAcronymIds(),
                readAcronymIds = repository.getReadAcronymIds(),
                historyEvents = histEvents,
                didYouKnowFacts = dykFacts,
                authors = auths,
                mathShortcuts = mathShorts,
                words = wrds,
                homeHistoryEvents = homeHist,
                homeDidYouKnowFacts = homeDyk,
                homeAuthors = homeAuth,
                homeMathShortcuts = homeMath,
                homeWords = homeWrd,
                homeBanglaGrammarRules = homeBangla,
                homeEnglishGrammarRules = homeEnglish,
                homeWarCrisisTreaties = homeTreaties,
                homeOrganizations = homeOrgs,
                homeEquipmentList = homeEquip,
                homeConfusedTerms = homeConfused,
                homeAcronyms = homeAcros,
                homeLiteraryWorks = homeLit,
                // Load search history & problematic questions (auto-archives old ones)
                problematicQuestionIds = repository.archiveAndGetFreshProblematicIds(),
                searchHistoryQuestions = loadSearchHistorySync(),
                archivedSearchCount = repository.getArchivedSearchCount(),
                archivedProblematicCount = repository.getArchivedProblematicCount()
            )}
            // Mirror the persisted developer network kill switch into NetworkGate
            // so every in-app network path is blocked right from app start.
            syncNetworkGate(settings)
            // Mirror the TTS voice/speed/pitch preferences into TtsManager so the
            // explanation speaker button uses them from the very first tap.
            syncTtsSettings(settings)

            // Load video bookmarks
            loadVideoBookmarks()

            // Now load other heavy items — the plan fast boot above already
            // published the cached plan + structural signature, so this first
            // refresh reuses it and the home "আজকের পড়া" list appears
            // immediately.
            refreshDbStats()
            refreshRecommendedTopics()
            recalculateXpIfNeeded()

            // Finally trigger stats refresh
            refreshSyllabusProgress()
            refreshStatistics()
            // Claim any XP-challenge rewards that were earned while away.
            checkXpTaskRewards()
            android.util.Log.d("StartupTrace", "[≈0ms] loadAllData done (took ${System.currentTimeMillis() - t0}ms)")
        }
    }

    private fun initializeDatabase() {
        viewModelScope.launch {
            // 1. Immediate Fast Boot: Load Metadata and Cached Stats
            repository.initializeMetadata()
            val cachedStats = repository.getCachedDbStats()
            if (cachedStats != null) {
                _uiState.update { it.copy(
                    dbStats = DbStats(cachedStats.totalQuestions, cachedStats.totalTopics)
                )}
            }

            // 2. Background Heavy Boot: Load Questions
            launch(kotlinx.coroutines.Dispatchers.Default) {
                repository.initialize()
                
                // Refresh live stats once data is fully loaded
                refreshDbStats()
                refreshRecommendedTopics()
                preBuildDeepCacheIfNeeded()
                refreshStatistics()
                
                // Refresh categories lists after full load
                loadPrimaryExamsList()
                loadNtrcaExamsList()
                loadBcsExamsList()
            }
        }
        
        // Monitor loading progress for the progress bar (if visible)
        viewModelScope.launch {
            repository.loadingProgress.collect { progress ->
                _uiState.update { it.copy(dbLoadingProgress = progress) }
            }
        }

        // Observe loading completion — refresh UI and save migration flag when done
        viewModelScope.launch {
            repository.loadingStatus.collect { isLoading ->
                if (!isLoading && repository.getTotalQuestionCount() > 0) {
                    // On first load completion, show tour and mark migration done
                    if (!repository.isMigrationComplete()) {
                        _uiState.update { it.copy(showTour = !repository.isTourCompleted()) }
                        repository.setMigrationComplete()
                    }
                    loadPrimaryExamsList()
                    loadNtrcaExamsList()
                    loadBcsExamsList()
                }
            }
        }
    }

    private fun preBuildDeepCacheIfNeeded() {
        // Only run if we have questions loaded but counts are empty for deeper paths
        val tree = _uiState.value.syllabusTree
        if (tree.isEmpty() || repository.getTotalQuestionCount() == 0) return

        viewModelScope.launch(kotlinx.coroutines.Dispatchers.Default) {
            // Check if deep cache already built by checking a sample deeper path
            val sampleSubject = tree.firstOrNull() ?: return@launch
            val sampleChild = sampleSubject.children?.firstOrNull() ?: return@launch
            val samplePath = listOf(sampleSubject.title, sampleChild.title)
            val cached = repository.getQuestionsCountByPath(samplePath)
            // If we got 0 but there are questions, or cache was just freshly built, save it
            repository.saveCountCache()
        }
    }

    fun matchesMetadata(dbValue: String?, queryValue: String?): Boolean {
        return repository.matchesMetadata(dbValue, queryValue)
    }

    private fun calculatePracticedCounts(history: List<QuizResult>): Map<String, Int> {
        val map = mutableMapOf<String, Int>()
        
        history.forEach { result ->
            val path = result.topicPath
            if (path != null) {
                // Add to exact path and all ancestors
                var currentPath: List<String> = path
                while (currentPath.isNotEmpty()) {
                    val key = currentPath.joinToString("|") { repository.stripNumberPrefix(it) }
                    map[key] = (map[key] ?: 0) + result.total
                    currentPath = currentPath.dropLast(1)
                }
            } else {
                // Fallback for subject-only results
                val subjectKey = repository.stripNumberPrefix(result.subject)
                map[subjectKey] = (map[subjectKey] ?: 0) + result.total
            }
        }
        return map
    }

    private fun updatePracticedCounts() {
        val map = calculatePracticedCounts(_uiState.value.examHistory)
        _uiState.value = _uiState.value.copy(practicedCountMap = map)
    }


    private fun recalculateXpIfNeeded() {
        // Migration logic: If user has history but 0 XP (or very low), likely needs sync
        val profile = _uiState.value.userProfile
        if (profile.xp == 0L && (_uiState.value.examHistory.isNotEmpty() || _uiState.value.completedDoseIds.isNotEmpty())) {
            var totalXp: Long = 0
            
            // History XP
            _uiState.value.examHistory.forEach { result ->
                totalXp += (result.correctIds.size * 10) // Approx 10 per correct
                totalXp += (result.wrongIds.size * 5)   // Approx 5 per wrong
            }
            
            // Dose XP
            totalXp += (_uiState.value.completedDoseIds.size * 50)
            
            val updated = profile.copy(xp = totalXp)
            _uiState.value = _uiState.value.copy(userProfile = updated)
            repository.saveUserProfile(updated)
        }
    }

    private fun calculateXpForExam(result: QuizResult) {
        val totalXp = (result.correctIds.size * 10L) + (result.wrongIds.size * 5L)
        val profile = _uiState.value.userProfile
        val updated = profile.copy(xp = profile.xp + totalXp)
        _uiState.update { it.copy(userProfile = updated) }
        repository.saveUserProfile(updated)
    }

    private fun loadCompletedSyllabus() {
        _uiState.value = _uiState.value.copy(completedSyllabusPaths = repository.getCompletedSyllabusPaths())
    }

    fun toggleSyllabusCompletion(path: List<String>) {
        val pathStr = path.joinToString(" > ")
        val current = _uiState.value.completedSyllabusPaths.toMutableSet()
        val isCompleting = !current.contains(pathStr)
        if (isCompleting) {
            current.add(pathStr)
        } else {
            current.remove(pathStr)
        }
        _uiState.value = _uiState.value.copy(completedSyllabusPaths = current)
        repository.saveCompletedSyllabusPaths(current)
        // Record the completion so the smart calendar sees the reading activity.
        if (isCompleting) {
            val (minutes, startDate) = endReadingSession(pathStr)
            recordStudyActivity(
                type = "READING",
                label = pathStr,
                durationMinutes = minutes,
                sessionStartDate = startDate
            )
        }
        refreshRecommendedTopics()
    }

    fun isSyllabusPathCompleted(path: List<String>): Boolean {
        val key = path.joinToString(" > ")
        val state = _uiState.value
        // Read topics count as completed too — keeps the syllabus, question bank,
        // Ajker Pora suggestions and the smart plan all in sync.
        return state.completedSyllabusPaths.contains(key) || state.readTopicPaths.contains(key)
    }

    private fun loadCompletedDoses() {
        _uiState.value = _uiState.value.copy(completedDoseIds = repository.getCompletedDoseIds())
    }

    fun toggleDoseCompletion(doseId: String) {
        val current = _uiState.value.completedDoseIds.toMutableSet()
        val isCompleting = !current.contains(doseId)
        
        if (isCompleting) current.add(doseId) else current.remove(doseId)
        
        _uiState.value = _uiState.value.copy(completedDoseIds = current)
        repository.saveCompletedDoseIds(current)
        
        // Update XP: +50 for complete, -50 for undo
        val xpChange = if (isCompleting) 50 else -50
        val newXp = (_uiState.value.userProfile.xp + xpChange).coerceAtLeast(0)
        val updatedProfile = _uiState.value.userProfile.copy(xp = newXp)
        _uiState.value = _uiState.value.copy(userProfile = updatedProfile)
        repository.saveUserProfile(updatedProfile)
        // Award any XP-challenge tasks that just completed (e.g. Dose Master).
        checkXpTaskRewards()
    }

    fun getSubjectProgress(subject: String): Triple<Int, Int, Int> {
        val total = repository.getQuestionsCountBySubject(subject)
        val history = _uiState.value.examHistory.filter { h ->
            repository.matchesMetadata(h.subject, subject)
        }
        val practiced = history.sumOf { it.total }
        val percentage = if (total > 0) (practiced * 100 / total).coerceAtMost(100) else 0
        return Triple(total, practiced, percentage)
    }

    fun getSyllabusNodeProgress(path: List<String>): Triple<Int, Int, Int> {
        val total = repository.getQuestionsCountByPath(path)
        
        val key = path.joinToString("|") { repository.stripNumberPrefix(it) }
        val practiced = _uiState.value.practicedCountMap[key] ?: 0
            
        val percentage = if (total > 0) (practiced * 100 / total).coerceAtMost(100) else 0
        return Triple(total, practiced, percentage)
    }

    /**
     * (read, total) questions for a topic path — powers the planner's per-topic
     * "X/Y প্রশ্ন পড়া" counter on the today card. Both numbers come from the
     * SAME id resolution (so read can never exceed total), and reads are counted
     * from TODAY'S dated log — the same source as the day's solved counter — so
     * the per-topic rows and the overall "solved/target" always agree. Question
     * IDs are queried lightweight (no full Question rows).
     */
    fun getTopicReadProgress(path: List<String>): Pair<Int, Int> {
        val topicIds = repository.getQuestionIdsByPath(path)
        if (topicIds.isEmpty()) return 0 to 0
        val today = SimpleDateFormat("yyyy-MM-dd", Locale.getDefault()).format(Date())
        // Today's reads under REAL topic keys (excludes question-bank browse) —
        // the same source the day's solved counter uses.
        val todayReadIds = repository.getReadQuestionIdsByDateExcludingUnknown(today)
        val read = topicIds.count { it in todayReadIds }
        return read to topicIds.size
    }

    fun getDoseTypeStats(type: isr.offlineproject.bcsguru.model.DoseType): Triple<Int, Int, Int> {
        val typeDoses = dailyDoseRepository.getDosesByType(type)
        val total = typeDoses.size
        val completed = typeDoses.count { _uiState.value.completedDoseIds.contains(it.id) }
        val percentage = if (total > 0) (completed * 100 / total) else 0
        return Triple(total, completed, percentage)
    }

    private fun loadSyllabus() {
        val tree = syllabusRepository.getSyllabusTree()
        _uiState.value = _uiState.value.copy(
            syllabusTree = tree,
            // Same leaf semantics the plan engine uses for plan.totalTopics,
            // so the home syllabus card agrees with the plan's numbers.
            syllabusTopicTotal = isr.offlineproject.bcsguru.service.StudyPlanEngine
                .collectLeafTopics(tree).size
        )
        repository.setSyllabusTree(tree)
    }

    fun addCustomTopic(path: List<String>) {
        syllabusRepository.addCustomTopic(path)
        loadSyllabus()
    }

    fun clearCustomTopics() {
        syllabusRepository.clearUserSyllabus()
        loadSyllabus()
    }

    data class ImportedMcqResult(
        val count: Int,
        val topic: String,
        val subject: String
    )

    val importedMcqResult = MutableStateFlow<ImportedMcqResult?>(null)

    fun clearImportedMcqResult() {
        importedMcqResult.value = null
    }

    fun importFromIncomingCsv(
        contentResolver: android.content.ContentResolver,
        uri: Uri?,
        rawText: String?,
        subject: String?,
        subcategory: String?,
        topic: String?
    ) {
        viewModelScope.launch(kotlinx.coroutines.Dispatchers.IO) {
            try {
                val inputStream: InputStream = when {
                    uri != null -> contentResolver.openInputStream(uri)
                    !rawText.isNullOrBlank() -> rawText.byteInputStream()
                    else -> null
                } ?: return@launch

                val newQuestions = isr.offlineproject.bcsguru.utils.CSVParser.parseQuestions(inputStream)
                if (newQuestions.isNotEmpty()) {
                    val cleanSubject = subject?.replace(Regex("^[০-৯0-9]+\\.\\s*"), "")?.trim() ?: "General"
                    val resolvedTopic = topic?.trim() ?: newQuestions.firstOrNull()?.topic ?: "Imported Topic"

                    val matchCache = mutableMapOf<Pair<String, String>, isr.offlineproject.bcsguru.repository.SyllabusRepository.SyllabusTopicMatch?>()
                    val unmatchedPaths = mutableSetOf<List<String>>()

                    val categorizedQuestions = newQuestions.map { q ->
                        val qTopic = q.topic?.trim()?.takeIf { it.isNotBlank() } ?: resolvedTopic
                        val qSubject = if (q.subject != "General" && q.subject.isNotBlank()) q.subject else cleanSubject

                        val match = matchCache.getOrPut(Pair(qSubject, qTopic)) {
                            syllabusRepository.findMatchingTopic(qTopic, qSubject)
                        }

                        if (match != null) {
                            q.copy(
                                subject = match.cleanSubject,
                                category = match.category,
                                subcategory = match.subcategory,
                                topic = match.topic,
                                examName = match.topic
                            )
                        } else {
                            val fallbackCat = "অন্যান্য"
                            val fallbackSubcat = subcategory?.trim()?.takeIf { it.isNotBlank() } ?: q.subcategory ?: "কাস্টম বিষয়"
                            unmatchedPaths.add(listOf(cleanSubject, fallbackCat, fallbackSubcat, qTopic))
                            q.copy(
                                subject = cleanSubject,
                                category = fallbackCat,
                                subcategory = fallbackSubcat,
                                topic = qTopic,
                                examName = qTopic
                            )
                        }
                    }

                    repository.addQuestions(categorizedQuestions)

                    // Auto-register only genuinely custom (unmatched) topics in syllabus tree
                    unmatchedPaths.forEach { customPath ->
                        syllabusRepository.addCustomTopic(customPath)
                    }

                    repository.clearCache()
                    loadSyllabus()
                    refreshStatistics()

                    val finalSubjectName = categorizedQuestions.firstOrNull()?.subject ?: cleanSubject
                    val finalTopicName = categorizedQuestions.firstOrNull()?.topic ?: resolvedTopic
                    importedMcqResult.value = ImportedMcqResult(
                        count = categorizedQuestions.size,
                        topic = finalTopicName,
                        subject = finalSubjectName
                    )
                }
            } catch (e: Exception) {
                e.printStackTrace()
            }
        }
    }

    private fun loadProfile() {

        _uiState.value = _uiState.value.copy(userProfile = repository.getUserProfile())
    }

    fun updateProfile(name: String, title: String, avatar: String? = null) {
        val updated = _uiState.value.userProfile.copy(name = name, title = title, avatar = avatar ?: _uiState.value.userProfile.avatar)
        _uiState.value = _uiState.value.copy(userProfile = updated)
        repository.saveUserProfile(updated)
    }


    private fun loadBookmarks() {
        _uiState.update { it.copy(
            savedQuestionIds = repository.getSavedQuestionIds(),
            savedTopicPaths = repository.getSavedTopicPaths(),
            rememberedQuestionIds = repository.getRememberedQuestionIds(),
            rememberedTopicPaths = repository.getRememberedTopicPaths(),
            readTopicPaths = repository.getReadTopicPaths(),
            readQuestionIds = repository.getReadQuestionIds()
        ) }
    }

    private fun loadSettings() {
        val settings = repository.getSettings()
        // Migration: If this is a new setting (or user hasn't toggled it), ensure it's True
        // We can check if settingsFile exists and if we should force enable it.
        // For now, let's just ensure it's treated as true if we just loaded it and want to be sure.
        _uiState.value = _uiState.value.copy(userSettings = settings)
        syncNetworkGate(settings)
        syncTtsSettings(settings)
    }


    fun updateSettings(settings: UserSettings) {
        _uiState.value = _uiState.value.copy(userSettings = settings)
        repository.saveSettings(settings)
        syncNetworkGate(settings)
        syncTtsSettings(settings)
    }

    /** Mirror the developer network kill switch into [NetworkGate] so the data
     *  and service layers can consult it without touching the ViewModel. */
    private fun syncNetworkGate(settings: UserSettings) {
        NetworkGate.killSwitchEnabled = settings.networkKillSwitch
    }

    /** Mirror the TTS voice/speed/pitch preferences into [TtsManager] so the
     *  explanation speaker uses them immediately (no settings reload needed).
     *  Also mirrors the in-app engine toggle; the bundled model is preloaded in
     *  the background by MainActivity (the ViewModel has no Application ref). */
    private fun syncTtsSettings(settings: UserSettings) {
        isr.offlineproject.bcsguru.service.TtsManager.voice = settings.ttsVoice ?: "bn"
        isr.offlineproject.bcsguru.service.TtsManager.speechRate = settings.ttsSpeechRate
        isr.offlineproject.bcsguru.service.TtsManager.pitch = settings.ttsPitch
        isr.offlineproject.bcsguru.service.TtsManager.useInAppEngine = false
    }

    override fun onCleared() {
        // Release the TTS engine when the ViewModel (and its UI) goes away.
        isr.offlineproject.bcsguru.service.TtsManager.shutdown()
        super.onCleared()
    }

    fun setUseSimpleHome(useSimple: Boolean) {
        val newSettings = _uiState.value.userSettings.copy(useSimpleHome = useSimple)
        updateSettings(newSettings)
    }

    // ── Simple Home Screen Section Management ──

    /** Get the ordered list of enabled HomeSection objects from user settings. */
    fun getSimpleHomeSections(): List<HomeSection> {
        val names = _uiState.value.userSettings.simpleHomeSections
        val allSections = HomeSection.entries.associateBy { it.name }
        return names.mapNotNull { allSections[it] }
    }

    /** Toggle whether a section is enabled (add if missing, remove if present). */
    fun toggleSimpleHomeSection(sectionName: String) {
        val current = _uiState.value.userSettings.simpleHomeSections.toMutableList()
        if (current.contains(sectionName)) {
            current.remove(sectionName)
        } else {
            // Insert at the default position or at the end
            val section = HomeSection.entries.find { it.name == sectionName }
            val defaultIdx = section?.defaultOrdinal?.minus(1) ?: current.size
            val insertIdx = defaultIdx.coerceIn(0, current.size)
            current.add(insertIdx, sectionName)
        }
        val newSettings = _uiState.value.userSettings.copy(simpleHomeSections = current)
        updateSettings(newSettings)
    }

    /** Move a section from one index to another (drag-to-reorder). */
    fun moveSimpleHomeSection(fromIndex: Int, toIndex: Int) {
        val current = _uiState.value.userSettings.simpleHomeSections.toMutableList()
        if (fromIndex < 0 || fromIndex >= current.size) return
        if (toIndex < 0 || toIndex >= current.size) return
        val item = current.removeAt(fromIndex)
        current.add(toIndex, item)
        val newSettings = _uiState.value.userSettings.copy(simpleHomeSections = current)
        updateSettings(newSettings)
    }

    /** Reset sections to the default list. */
    fun resetSimpleHomeSections() {
        val newSettings = _uiState.value.userSettings.copy(
            simpleHomeSections = HomeSection.defaultNames
        )
        updateSettings(newSettings)
    }

    /** Check if a section is currently enabled. */
    fun isSimpleHomeSectionEnabled(sectionName: String): Boolean {
        return _uiState.value.userSettings.simpleHomeSections.contains(sectionName)
    }

    // ── Simple Home Screen Section Styling ──

    /** Get the style for a specific section (with default fallback). */
    fun getSectionStyle(sectionName: String): HomeSectionStyle {
        return _uiState.value.userSettings.simpleHomeSectionStyles[sectionName]
            ?: HomeSectionStyle()
    }

    /** Update the card shape for a section. */
    fun setSectionShape(sectionName: String, shapeName: String) {
        val current = _uiState.value.userSettings.simpleHomeSectionStyles.toMutableMap()
        val existing = current[sectionName] ?: HomeSectionStyle()
        current[sectionName] = existing.copy(cardShape = shapeName)
        val newSettings = _uiState.value.userSettings.copy(simpleHomeSectionStyles = current)
        updateSettings(newSettings)
    }

    /** Update the accent color for a section. */
    fun setSectionColor(sectionName: String, colorLong: Long) {
        val current = _uiState.value.userSettings.simpleHomeSectionStyles.toMutableMap()
        val existing = current[sectionName] ?: HomeSectionStyle()
        current[sectionName] = existing.copy(accentColor = colorLong)
        val newSettings = _uiState.value.userSettings.copy(simpleHomeSectionStyles = current)
        updateSettings(newSettings)
    }

    /** Update the group name for a section. */
    fun setSectionGroup(sectionName: String, groupName: String) {
        val current = _uiState.value.userSettings.simpleHomeSectionStyles.toMutableMap()
        val existing = current[sectionName] ?: HomeSectionStyle()
        current[sectionName] = existing.copy(groupName = groupName)
        val newSettings = _uiState.value.userSettings.copy(simpleHomeSectionStyles = current)
        updateSettings(newSettings)
    }

    /** Get all unique group names currently assigned to sections. */
    fun getAllSectionGroups(): List<String> {
        val styles = _uiState.value.userSettings.simpleHomeSectionStyles
        return HomeSection.entries.mapNotNull { styles[it.name]?.groupName }
            .filter { it.isNotBlank() }
            .distinct()
    }

    /** Get the accent color for a section as a Compose Color. */
    fun getSectionAccentColor(sectionName: String): androidx.compose.ui.graphics.Color {
        val style = _uiState.value.userSettings.simpleHomeSectionStyles[sectionName]
        return if (style != null) {
            androidx.compose.ui.graphics.Color(style.accentColor)
        } else {
            androidx.compose.ui.graphics.Color(0xFF8B5CF6)
        }
    }

    fun setupSmartRoutine() {
        val context = repository.getContext()
        val settings = _uiState.value.userSettings
        
        if (!settings.smartNotificationsEnabled) {
            AlarmHelper.cancelSmartRoutine(context)
            saveSlotPreferences(context, emptySet())
            return
        }

        // Intelligent timing adaptation: analyze when the user typically studies
        // and shift slot times toward their most active hours
        val activeHours = calculateActiveStudyHours()
        val adaptedTimes = SmartRoutineScheduler.adaptTiming(
            activeHours = activeHours,
            currentlyEnabled = settings.enabledNotificationSlots
        )

        // Merge adapted times with user's custom hours (custom takes priority)
        val mergedHours = adaptedTimes + settings.customSlotHours

        AlarmHelper.setupSmartRoutine(
            context = context,
            enabledSlots = settings.enabledNotificationSlots,
            customHours = mergedHours
        )

        // Save to SharedPreferences for boot recovery
        saveSlotPreferences(context, settings.enabledNotificationSlots, mergedHours)
    }

    /**
     * Analyse exam history to find the user's most active study hours.
     * Maps hour-of-day (0-23) to number of exam sessions started in that hour.
     */
    private fun calculateActiveStudyHours(): Map<Int, Int> {
        val hourCounts = mutableMapOf<Int, Int>()
        val sdf = SimpleDateFormat("yyyy-MM-dd HH:mm:ss", Locale.getDefault())
        
        _uiState.value.examHistory.forEach { result ->
            try {
                val date = sdf.parse(result.date)
                if (date != null) {
                    val cal = Calendar.getInstance().apply { time = date }
                    val hour = cal.get(Calendar.HOUR_OF_DAY)
                    hourCounts[hour] = (hourCounts[hour] ?: 0) + 1
                }
            } catch (_: Exception) { }
        }
        
        return hourCounts
    }

    private fun saveSlotPreferences(
        context: Context,
        enabledSlots: Set<Int>,
        customHours: Map<Int, SlotTime> = emptyMap()
    ) {
        try {
            val prefs = context.getSharedPreferences("bcs_guru_prefs", Context.MODE_PRIVATE)
            prefs.edit().putBoolean("smart_notifications_enabled", _uiState.value.userSettings.smartNotificationsEnabled).apply()
            
            // Save each slot's enabled state
            SmartRoutineScheduler.allSlots.forEach { slot ->
                val enabled = enabledSlots.contains(slot.slotId)
                prefs.edit().putBoolean("slot_enabled_${slot.slotId}", enabled).apply()
                
                val custom = customHours[slot.slotId]
                if (custom != null) {
                    prefs.edit()
                        .putInt("slot_hour_${slot.slotId}", custom.hour)
                        .putInt("slot_min_${slot.slotId}", custom.minute)
                        .apply()
                }
            }
        } catch (_: Exception) { }
    }

    private fun saveSlotPreferences(context: Context, enabledSlots: Set<Int>) {
        saveSlotPreferences(context, enabledSlots, _uiState.value.userSettings.customSlotHours)
    }

    fun cancelSmartRoutine() {
        AlarmHelper.cancelSmartRoutine(repository.getContext())
    }

    // ── Calendar Insight Notifications ──

    /**
     * Schedule (or cancel) the daily calendar-based insight notification worker.
     * Analyzes exam history to show personalized messages like
     * "আপনি ২ সপ্তাহ পড়তে বসেননি" or "গত শুক্রবার ৪০০টি প্রশ্ন!"
     */
    fun setupCalendarInsight() {
        val context = repository.getContext()
        val settings = _uiState.value.userSettings

        if (!settings.calendarInsightEnabled) {
            AlarmHelper.cancelCalendarInsight(context)
            return
        }

        AlarmHelper.setupCalendarInsight(context)
    }

    fun cancelCalendarInsight() {
        AlarmHelper.cancelCalendarInsight(repository.getContext())
    }

    // ── Toggle helper for calendar insight from SettingsScreen ──
    fun toggleCalendarInsight(enabled: Boolean) {
        val updated = _uiState.value.userSettings.copy(calendarInsightEnabled = enabled)
        updateSettings(updated)
        if (enabled) {
            setupCalendarInsight()
        } else {
            cancelCalendarInsight()
        }
    }

    fun toggleBookmark(question: Question) {
        repository.toggleBookmark(question)
        refreshBookmarks()
    }

    // ── Question Bookmark Folders ──
    
    /** Toggle a question in a specific folder. */
    fun toggleQuestionInFolder(question: Question, folderName: String) {
        repository.toggleQuestionInFolder(question.id, folderName)
        refreshBookmarks()
    }

    /** Get all saved question IDs. */
    fun getAllSavedQuestionIds(): Set<String> = repository.getAllSavedQuestionIds()

    /** Get saved question folders. */
    fun getSavedQuestionFolders(): Map<String, Set<String>> = repository.getSavedQuestionFolders()

    /** Get folder names. */
    fun getQuestionFolderNames(): List<String> = repository.getQuestionFolderNames()

    /** Get folders a question belongs to. */
    fun getFoldersForQuestion(questionId: String): List<String> = repository.getFoldersForQuestion(questionId)

    /** Check if a question is saved in any folder. */
    fun isQuestionSaved(questionId: String): Boolean = repository.isQuestionSaved(questionId)

    /** Create a new folder. */
    fun createQuestionFolder(folderName: String) {
        repository.createQuestionFolder(folderName)
        refreshBookmarks()
    }

    /** Rename a folder. */
    fun renameQuestionFolder(oldName: String, newName: String) {
        repository.renameQuestionFolder(oldName, newName)
        refreshBookmarks()
    }

    /** Delete a folder and return its IDs. */
    fun deleteQuestionFolder(folderName: String): Set<String> {
        val ids = repository.deleteQuestionFolder(folderName)
        refreshBookmarks()
        return ids
    }

    /** Move questions between folders. */
    fun moveQuestionsBetweenFolders(fromFolder: String, toFolder: String, questionIds: Set<String>) {
        repository.moveQuestionsBetweenFolders(fromFolder, toFolder, questionIds)
        refreshBookmarks()
    }

    /** Add question to a specific folder (creates if not exists). */
    fun addQuestionToFolder(questionId: String, folderName: String) {
        repository.addQuestionToFolder(questionId, folderName)
        refreshBookmarks()
    }

    /** Remove question from a folder. */
    fun removeQuestionFromFolder(questionId: String, folderName: String) {
        repository.removeQuestionFromFolder(questionId, folderName)
        refreshBookmarks()
    }

    /** Remove question from all folders. */
    fun unsaveQuestion(questionId: String) {
        repository.removeQuestionFromAllFolders(questionId)
        refreshBookmarks()
    }

    private fun refreshBookmarks() {
        val folders = repository.getSavedQuestionFolders()
        val allIds = folders.values.flatten().toSet()
        _uiState.update { it.copy(
            savedQuestionIds = allIds,
            savedQuestionFolders = folders
        ) }
    }

    fun loadDailyDoses() {
        viewModelScope.launch {
            _uiState.update { state -> state.copy(dailyDoses = dailyDoseRepository.getAllDailyDoses()) }
        }
    }

    fun refreshDailyDoses() {
        _uiState.value = _uiState.value.copy(
            dailyDoses = dailyDoseRepository.getDailyDoses()
        )
    }

    fun refreshDoseByType(type: isr.offlineproject.bcsguru.model.DoseType) {
        val currentDoses = _uiState.value.dailyDoses.toMutableList()
        val currentIndex = currentDoses.indexOfFirst { it.type == type }
        val currentId = if (currentIndex != -1) currentDoses[currentIndex].id else null
        
        val newDose = dailyDoseRepository.getRandomDose(type, currentId) ?: return
        
        if (currentIndex != -1) {
            currentDoses[currentIndex] = newDose
        } else {
            currentDoses.add(newDose)
        }
        _uiState.value = _uiState.value.copy(dailyDoses = currentDoses)
    }

    fun uploadDoseCSV(context: Context, uri: Uri, type: isr.offlineproject.bcsguru.model.DoseType) {
        viewModelScope.launch {
            try {
                val lines = context.contentResolver.openInputStream(uri)?.bufferedReader()?.use { it.readLines() } ?: emptyList()
                
                val newDoses = lines.mapIndexedNotNull { index: Int, line: String ->
                    val parts = line.split(",")
                    if (parts.size >= 1) {
                        isr.offlineproject.bcsguru.model.DailyDose(
                            id = "user_${System.currentTimeMillis()}_$index",
                            type = type,
                            title = "", // Title will be mapped in UI based on type
                            content = parts[0].trim(),
                            subContent = if (parts.size > 1) parts[1].trim() else null,
                            explanation = if (parts.size > 2) parts[2].trim() else null
                        )

                    } else null
                }
                
                if (newDoses.isNotEmpty()) {
                    dailyDoseRepository.addDailyDoses(newDoses)
                    _uiState.value = _uiState.value.copy(
                        dailyDoses = dailyDoseRepository.getDailyDoses()
                    )
                }
            } catch (e: Exception) {
                e.printStackTrace()
            }
        }
    }






    fun updateHistoryScrollIndex(index: Int) {
        _uiState.update { it.copy(historyScrollIndex = index) }
    }

    fun updateDykScrollIndex(index: Int) {
        _uiState.update { it.copy(dykScrollIndex = index) }
    }

    fun updateAuthorScrollIndex(index: Int) {
        _uiState.update { it.copy(authorScrollIndex = index) }
    }

    fun updateMathShortcutScrollIndex(index: Int) {
        _uiState.update { it.copy(mathShortcutScrollIndex = index) }
    }

    fun updateWordScrollIndex(index: Int) {
        _uiState.update { it.copy(wordScrollIndex = index) }
    }

    fun updateBanglaGrammarScrollIndex(index: Int) {
        _uiState.update { it.copy(banglaGrammarScrollIndex = index) }
    }

    fun updateEnglishGrammarScrollIndex(index: Int) {
        _uiState.update { it.copy(englishGrammarScrollIndex = index) }
    }

    fun updateCurrentAffairsScrollIndex(index: Int) {
        _uiState.update { it.copy(currentAffairsScrollIndex = index) }
    }

    fun updateConfusedTermsScrollIndex(index: Int) {
        _uiState.update { it.copy(confusedTermScrollIndex = index) }
    }

    fun updateAcronymsScrollIndex(index: Int) {
        _uiState.update { it.copy(acronymScrollIndex = index) }
    }

    fun loadHistory() {
        viewModelScope.launch(kotlinx.coroutines.Dispatchers.IO) {
            val history = repository.getResults()
            _uiState.update { it.copy(
                examHistory = history,
                recentExamHistory = history.asReversed(),
                practicedCountMap = calculatePracticedCounts(history)
            )}
            refreshStatistics()
        }
    }

    fun dismissTour() {
        _uiState.update { it.copy(showTour = false) }
        repository.setTourCompleted()
    }

    fun dismissTourAndGoToProfile() {
        _uiState.update { it.copy(showTour = false, currentScreen = MainScreen.PROFILE) }
        repository.setTourCompleted()
    }

    fun resetAndShowTour() {
        repository.resetTour()
        _uiState.update { it.copy(currentScreen = MainScreen.HOME, showTour = true) }
    }

    // ── CSV Import ──

    /**
     * Set the shared CSV content from another app and navigate to the CSV Import screen.
     */
    fun setSharedCsvContent(content: String) {
        _uiState.update { it.copy(sharedCsvContent = content, currentScreen = MainScreen.CSV_IMPORT) }
    }

    /**
     * Clear the shared CSV content after import is done.
     */
    fun clearSharedCsvContent() {
        _uiState.update { it.copy(sharedCsvContent = null) }
    }

    /**
     * Refresh caches, syllabus and statistics after CSV import completed.
     */
    fun onCsvImportCompleted() {
        viewModelScope.launch(kotlinx.coroutines.Dispatchers.IO) {
            repository.clearCache()
            loadSyllabus()
            refreshStatistics()
        }
    }

    fun dismissPostExamHint() {
        _uiState.update { it.copy(showPostExamHint = false) }
        repository.setPostExamHintCompleted()
    }

    fun reEnablePostExamHint() {
        repository.resetPostExamHint()
        _uiState.update { it.copy(showPostExamHint = false) }
    }

    fun isPostExamHintDisabled(): Boolean = repository.isPostExamHintCompleted()

    // ── Auto-Update Checker ──
    private var _updateCheckResult = MutableStateFlow<isr.offlineproject.bcsguru.service.AppUpdateChecker.UpdateCheckResult?>(null)
    val updateCheckResult: kotlinx.coroutines.flow.StateFlow<isr.offlineproject.bcsguru.service.AppUpdateChecker.UpdateCheckResult?> = _updateCheckResult

    private var _updateDownloadProgress = MutableStateFlow<Float?>(null)
    val updateDownloadProgress: kotlinx.coroutines.flow.StateFlow<Float?> = _updateDownloadProgress

    // ── What's New / Changelog Dialog ──
    data class ChangelogState(
        val releaseNotes: List<isr.offlineproject.bcsguru.service.AppUpdateChecker.ReleaseNote> = emptyList(),
        val pendingApkFile: java.io.File? = null,
        val latestVersionName: String = ""
    )
    private val _changelogState = MutableStateFlow<ChangelogState?>(null)
    val changelogState: StateFlow<ChangelogState?> = _changelogState

    fun checkForUpdates(context: android.content.Context) {
        _updateCheckResult.value = null
        viewModelScope.launch(kotlinx.coroutines.Dispatchers.IO) {
            val checker = isr.offlineproject.bcsguru.service.AppUpdateChecker(context)
            val result = checker.checkForUpdates()
            _updateCheckResult.value = result
        }
    }

    fun dismissUpdateCheckResult() {
        _updateCheckResult.value = null
    }

    /**
     * Download the update APK. On success, fetches the last 3 release notes
     * and sets changelogState to show the What's New dialog.
     * The caller must then call installPendingUpdate() when the user taps install.
     */
    fun downloadUpdate(context: android.content.Context, downloadUrl: String, versionName: String) {
        viewModelScope.launch(kotlinx.coroutines.Dispatchers.IO) {
            _updateDownloadProgress.value = 0f
            val checker = isr.offlineproject.bcsguru.service.AppUpdateChecker(context)
            val apkFile = checker.downloadApk(downloadUrl) { downloaded, total ->
                val progress = downloaded.toFloat() / total.toFloat()
                _updateDownloadProgress.value = progress.coerceIn(0f, 0.99f)
            }
            if (apkFile != null) {
                _updateDownloadProgress.value = 1f
                // Fetch last 3 release notes for the What's New dialog
                val releaseNotes = checker.fetchRecentReleaseNotes(3)
                _changelogState.value = ChangelogState(
                    releaseNotes = releaseNotes,
                    pendingApkFile = apkFile,
                    latestVersionName = versionName
                )
            } else {
                _updateDownloadProgress.value = null
            }
        }
    }

    /** Legacy method: download + install immediately (if changelog fetch fails). */
    fun downloadAndInstallUpdate(context: android.content.Context, downloadUrl: String) {
        viewModelScope.launch(kotlinx.coroutines.Dispatchers.IO) {
            _updateDownloadProgress.value = 0f
            val checker = isr.offlineproject.bcsguru.service.AppUpdateChecker(context)
            val apkFile = checker.downloadApk(downloadUrl) { downloaded, total ->
                val progress = downloaded.toFloat() / total.toFloat()
                _updateDownloadProgress.value = progress.coerceIn(0f, 0.99f)
            }
            if (apkFile != null) {
                _updateDownloadProgress.value = 1f
                withContext(kotlinx.coroutines.Dispatchers.Main) {
                    checker.installApk(apkFile)
                }
            } else {
                _updateDownloadProgress.value = null
            }
        }
    }

    /** Install the pending update APK from the last download. */
    fun installPendingUpdate(context: android.content.Context) {
        val state = _changelogState.value ?: return
        val apkFile = state.pendingApkFile ?: return
        viewModelScope.launch {
            val checker = isr.offlineproject.bcsguru.service.AppUpdateChecker(context)
            kotlinx.coroutines.withContext(kotlinx.coroutines.Dispatchers.Main) {
                checker.installApk(apkFile)
            }
            _changelogState.value = null
        }
    }

    /** Dismiss the What's New dialog without installing. */
    fun dismissChangelog() {
        _changelogState.value = null
    }

    fun getInstalledVersionName(context: android.content.Context): String {
        return isr.offlineproject.bcsguru.service.AppUpdateChecker(context).getInstalledVersionName()
    }

    fun getInstalledVersionCode(context: android.content.Context): Int {
        return isr.offlineproject.bcsguru.service.AppUpdateChecker(context).getInstalledVersionCode()
    }

    fun isBackgroundUpdateCheckEnabled(context: android.content.Context): Boolean {
        return isr.offlineproject.bcsguru.service.AppUpdateChecker.isBackgroundCheckEnabled(context)
    }

    fun setBackgroundUpdateCheckEnabled(context: android.content.Context, enabled: Boolean) {
        isr.offlineproject.bcsguru.service.AppUpdateChecker.setBackgroundCheckEnabled(context, enabled)
    }


    fun navigateTo(screen: MainScreen) {
        if (screen == MainScreen.HISTORY) loadHistory()

        val current = _uiState.value.currentScreen
        if (screen == current || current == MainScreen.LOADING) return

        // Defensive: a direct syllabus/question-bank entry (bottom bar, drawer,
        // feature card) is not part of an origin → topic → Learning chain, so no
        // origin is kept for it. In practice every Learning entry overwrites the
        // origin via loadPdfLibrary anyway; this guards future direct
        // navigateTo(LEARNING) paths. Being on the syllabus already (a same-screen
        // bottom-bar re-tap) is not a new entry either, so it must not clear it.
        if ((screen == MainScreen.SYLLABUS || screen == MainScreen.STUDY) &&
            current !in setOf(MainScreen.LEARNING, MainScreen.SYLLABUS, MainScreen.STUDY)
        ) {
            _uiState.update { it.copy(learningBackTarget = null) }
        }

        if (screen == MainScreen.HOME) {
            // Home needs no data load — navigate directly (no loading-screen
            // redirect flash) so scroll position is preserved seamlessly.
            _uiState.update { it.copy(
                currentScreen = MainScreen.HOME,
                isNavigatingBack = true
            )}
            savedStateHandle["current_screen"] = MainScreen.HOME.name
            return
        }

        _uiState.update { it.copy(
            currentScreen = screen,
            isNavigatingBack = false
        )}
        savedStateHandle["current_screen"] = screen.name
    }

    fun navigateBackFromDetail(fallbackScreen: MainScreen? = null) {
        val target = _uiState.value.detailBackTarget ?: fallbackScreen ?: MainScreen.HOME
        _uiState.update { it.copy(
            detailBackTarget = null,
            currentScreen = target,
            isNavigatingBack = true
        ) }
        savedStateHandle["current_screen"] = target.name
    }

    /**
     * Navigate to the Video tab with a test search query to verify
     * Navigate to the Video tab with a test search query to verify
     * the preferred YouTube channel prefix is working.
     */
    fun navigateToVideoWithTestQuery() {
        val channel = getActiveYouTubeChannelPrefix()
        val query = if (!channel.isNullOrBlank()) {
            "$channel BCS lecture preparation"
        } else {
            "BCS lecture preparation"
        }
        _uiState.update { it.copy(
            testSearchQuery = query,
            currentScreen = MainScreen.VIDEO
        )}
        savedStateHandle["current_screen"] = MainScreen.VIDEO.name
    }

    /** Returns the active YouTube channel prefix to prioritize in search queries, or null if disabled. */
    fun getActiveYouTubeChannelPrefix(): String? {
        val settings = _uiState.value.userSettings
        if (!settings.youtubeChannelPrefixEnabled) return null
        if (!settings.selectedYouTubeChannel.isNullOrBlank() &&
            settings.selectedYouTubeChannel in settings.preferredYouTubeChannels) {
            return settings.selectedYouTubeChannel
        }
        return settings.preferredYouTubeChannels.firstOrNull()
    }

    /** Stories seen today, memoized in repository memory. */
    fun getSeenStoriesForToday(): Set<String> = repository.getSeenStoriesForToday()

    /** Mark a story id as seen for today. */
    fun markStorySeenForToday(storyId: String) = repository.markStorySeenForToday(storyId)

    /** Set whether the video player is active (controls bottom bar visibility). */
    fun setVideoPlayerActive(active: Boolean) {
        _uiState.update { it.copy(isVideoPlayerActive = active) }
    }

    /** Clear the pending test search query after VideoScreen consumes it. */
    fun clearTestSearchQuery() {
        _uiState.update { it.copy(testSearchQuery = null) }
    }

    fun navigateToWithLoading(screen: MainScreen, delayMillis: Long = 300L) {
        val current = _uiState.value.currentScreen
        if (screen == current || current == MainScreen.LOADING) return

        viewModelScope.launch {
            _uiState.update { it.copy(
                currentScreen = MainScreen.LOADING,
                isNavigatingBack = screen == MainScreen.HOME
            )}
            delay(delayMillis)
            _uiState.update { it.copy(
                currentScreen = screen,
                isNavigatingBack = screen == MainScreen.HOME
            )}
            savedStateHandle["current_screen"] = screen.name
        }
    }

    fun setLearningTopic(path: List<String>) {
        // Origin tracking lives in loadPdfLibrary() so EVERY entry into the
        // Learning screen — planner, tracker, home, notification deep-link —
        // records exactly where the user came from.
        loadPdfLibrary(path)
        navigateTo(MainScreen.LEARNING)
    }

    /**
     * Shared origin-aware root-back. Returns to the screen the user was on when
     * they opened a topic into Learning (recorded by loadPdfLibrary), with the
     * back animation; otherwise falls back to [fallback]. The remembered origin
     * is consumed either way, so a later direct visit behaves normally.
     */
    private fun navigateBackFromOrigin(fallback: MainScreen) {
        val target = _uiState.value.learningBackTarget
        _uiState.update { it.copy(learningBackTarget = null) }
        if (target == null) {
            navigateTo(fallback)
            return
        }
        _uiState.update { it.copy(
            currentScreen = target,
            isNavigatingBack = true
        ) }
        savedStateHandle["current_screen"] = target.name
    }

    /**
     * Root back from the Learning (question-reading) screen. Returns to the
     * screen the topic was opened from — planner, home, tracker, saved items,
     * syllabus/question-bank drill-down — whatever it was. The syllabus remains
     * the fallback for rare entries that recorded no origin (e.g. process-death
     * restore while on Learning).
     */
    fun navigateBackFromLearning() = navigateBackFromOrigin(MainScreen.SYLLABUS)

    /**
     * Root back from the syllabus screen. The origin is always consumed at the
     * Learning back (Learning returns to it directly), so the syllabus root back
     * simply returns Home — the classic behavior.
     */
    fun navigateBackFromSyllabus() {
        navigateTo(MainScreen.HOME)
    }

    fun viewHistoryDetail(result: QuizResult) {
        _uiState.value = _uiState.value.copy(
            selectedHistoryResult = result,
            currentScreen = MainScreen.HISTORY_DETAIL
        )
    }

    fun selectHistoryEvent(event: HistoryEvent, filteredList: List<HistoryEvent>? = null) {
        val origin = _uiState.value.currentScreen
        _uiState.update { it.copy(
            selectedHistoryEvent = event,
            activeFilteredHistoryEvents = filteredList,
            detailBackTarget = if (origin != MainScreen.HISTORY_TIMELINE && origin != MainScreen.HISTORY_DETAIL) origin else it.detailBackTarget,
            currentScreen = MainScreen.HISTORY_TIMELINE
        ) }
    }

    fun updateSelectedHistoryEvent(event: HistoryEvent) {
        _uiState.update { it.copy(selectedHistoryEvent = event) }
    }

    fun navigateToHistoryDiscovery(tabIndex: Int = 0) {
        _uiState.update { it.copy(currentScreen = MainScreen.HISTORY_DISCOVERY, historyDiscoveryTabIndex = tabIndex) }
    }

    fun setHistoryDiscoveryTabIndex(index: Int) {
        _uiState.update { it.copy(historyDiscoveryTabIndex = index) }
    }

    fun selectDidYouKnow(fact: isr.offlineproject.bcsguru.model.DidYouKnow, filteredList: List<isr.offlineproject.bcsguru.model.DidYouKnow>? = null) {
        val origin = _uiState.value.currentScreen
        _uiState.update { it.copy(
            selectedDidYouKnow = fact,
            activeFilteredDidYouKnow = filteredList,
            detailBackTarget = if (origin != MainScreen.DID_YOU_KNOW_DETAIL) origin else it.detailBackTarget,
            currentScreen = MainScreen.DID_YOU_KNOW_DETAIL
        ) }
    }

    fun setSyllabusTab(tab: Int) {
        _uiState.update { it.copy(syllabusTab = tab) }
        if (tab == 1) {
            ensureQuestionBankExamsLoaded()
        }
    }

    fun ensureQuestionBankExamsLoaded() {
        loadPrimaryExamsList()
        loadNtrcaExamsList()
        loadBcsExamsList()
        loadJobSolutionExamsList()
    }

    fun pushSyllabusNode(title: String) {
        _uiState.update { it.copy(syllabusDrillPath = it.syllabusDrillPath + title) }
    }

    fun popSyllabusNode() {
        _uiState.update { it.copy(syllabusDrillPath = it.syllabusDrillPath.dropLast(1)) }
    }

    fun resetSyllabusDrillPath() {
        _uiState.update { it.copy(syllabusDrillPath = emptyList()) }
    }

    fun openSyllabusQuestionBank(category: String? = null) {
        setQuestionBankCategory(category)
        setSyllabusTab(1)
        navigateTo(MainScreen.SYLLABUS)
    }

    private fun loadPrimaryExamsList() {
        if (_uiState.value.primaryExams.isNotEmpty()) return
        viewModelScope.launch {
            val exams = repository.getPrimaryExams()
            _uiState.update { it.copy(primaryExams = exams) }
        }
    }

    private fun loadBcsExamsList() {
        if (_uiState.value.bcsExams.isNotEmpty()) return
        viewModelScope.launch(kotlinx.coroutines.Dispatchers.IO) {
            val exams = repository.getDistinctExamsForCategory("BCS")
            _uiState.update { it.copy(bcsExams = exams) }
        }
    }

    private fun loadNtrcaExamsList() {
        if (_uiState.value.ntrcaExams.isNotEmpty()) return
        viewModelScope.launch {
            val exams = repository.getNtrcaExams()
            _uiState.update { it.copy(ntrcaExams = exams) }
        }
    }

    private fun loadJobSolutionExamsList() {
        if (_uiState.value.jobSolutionExams.isNotEmpty()) return
        viewModelScope.launch {
            val exams = repository.getJobSolutionExams()
            _uiState.update { it.copy(jobSolutionExams = exams) }
        }
    }

    fun setQuestionBankCategory(category: String?) {
        _uiState.update { it.copy(
            selectedQuestionBankCategory = category, 
            selectedPrimaryYear = null,
            selectedSyllabusBcsSet = null
        ) }
    }

    fun selectPrimaryYear(year: String?) {
        _uiState.update { it.copy(selectedPrimaryYear = year, selectedSyllabusBcsSet = null) }
    }

    fun selectSyllabusBcsSet(setName: String?) {
        val currentSession = _uiState.value.continueReadingSession
        val currentCat = _uiState.value.selectedQuestionBankCategory ?: "বিসিএস"
        val isSameSet = setName != null &&
            currentSession?.kind == "BANK" &&
            currentSession.bankSetName == setName &&
            (currentSession.bankCategory ?: "বিসিএস") == currentCat
        val preservedAnswers = if (isSameSet) currentSession?.answerResults.orEmpty() else emptyMap()
        _uiState.update { it.copy(selectedSyllabusBcsSet = setName, readingAnswerResults = preservedAnswers) }
        if (setName != null) {
            val category = _uiState.value.selectedQuestionBankCategory
            if (category == "প্রাইমারি") {
                loadPrimaryQuestions(setName)
            } else if (category == "এনটিআরসিএ") {
                loadNtrcaQuestions(setName)
            } else if (category == "জব সলিউশন") {
                loadJobSolutionQuestions(setName)
            } else {
                // Instantly load BCS sets using the O(1) topic index
                loadQuestionsByTopicOnly(setName)
            }
        }
    }

    private fun loadPrimaryQuestions(examName: String) {
        _uiState.update { it.copy(searchResults = emptyList(), currentTopicQuestions = emptyList()) }
        viewModelScope.launch(kotlinx.coroutines.Dispatchers.IO) {
            val questions = repository.loadPrimaryQuestions(examName)
            _uiState.update { it.copy(searchResults = questions, currentTopicQuestions = questions) }
            recordBankContinueReading("প্রাইমারি", examName, questions.size)
        }
    }

    private fun loadNtrcaQuestions(examName: String) {
        _uiState.update { it.copy(searchResults = emptyList(), currentTopicQuestions = emptyList()) }
        viewModelScope.launch(kotlinx.coroutines.Dispatchers.IO) {
            val questions = repository.loadNtrcaQuestions(examName)
            _uiState.update { it.copy(searchResults = questions, currentTopicQuestions = questions) }
            recordBankContinueReading("এনটিআরসিএ", examName, questions.size)
        }
    }

    private fun loadJobSolutionQuestions(examName: String) {
        _uiState.update { it.copy(searchResults = emptyList(), currentTopicQuestions = emptyList()) }
        viewModelScope.launch(kotlinx.coroutines.Dispatchers.IO) {
            val questions = repository.loadJobSolutionQuestions(examName)
            _uiState.update { it.copy(searchResults = questions, currentTopicQuestions = questions) }
            recordBankContinueReading("জব সলিউশন", examName, questions.size)
        }
    }

    private fun loadQuestionsByTopicOnly(topicName: String) {
        _uiState.update { it.copy(searchResults = emptyList(), currentTopicQuestions = emptyList(), syllabusPath = listOf(topicName)) }
        viewModelScope.launch(kotlinx.coroutines.Dispatchers.IO) {
            val questions = repository.loadQuestionsByTopicOnly(topicName)
            _uiState.update { it.copy(searchResults = questions, currentTopicQuestions = questions) }
            recordBankContinueReading(_uiState.value.selectedQuestionBankCategory ?: "বিসিএস", topicName, questions.size)
        }
    }

    private fun recordBankContinueReading(category: String, setName: String, totalCount: Int) {
        val state = _uiState.value
        val pending = state.pendingReadingScroll
        val existingAnswers = if (
            state.continueReadingSession?.kind == "BANK" &&
            state.continueReadingSession.bankSetName == setName &&
            (state.continueReadingSession.bankCategory ?: "বিসিএস") == category
        ) {
            state.continueReadingSession.answerResults
        } else {
            state.readingAnswerResults
        }
        val subtitle = when (category) {
            "প্রাইমারি" -> "প্রাইমারি শিক্ষক নিয়োগ"
            "এনটিআরসিএ" -> "এনটিআরসিএ শিক্ষক নিবন্ধন"
            "জব সলিউশন" -> "জব সলিউশন"
            else -> "বিসিএস ব্যাংক"
        } + (state.selectedPrimaryYear?.let { " • $it" } ?: "")
        saveContinueReadingSession(
            ContinueReadingSession(
                kind = "BANK",
                title = setName,
                subtitle = subtitle,
                bankCategory = category,
                bankYearOrGroup = state.selectedPrimaryYear,
                bankSetName = setName,
                scrollIndex = pending?.first ?: 0,
                scrollOffset = pending?.second ?: 0,
                totalCount = totalCount,
                answerResults = existingAnswers
            )
        )
    }

    private fun saveContinueReadingSession(session: ContinueReadingSession?) {
        _uiState.update { it.copy(continueReadingSession = session) }
        try {
            val prefs = repository.getContext().getSharedPreferences("bcs_guru_prefs", android.content.Context.MODE_PRIVATE)
            if (session == null) {
                prefs.edit().remove("continue_reading_session").apply()
            } else {
                prefs.edit().putString("continue_reading_session", com.google.gson.Gson().toJson(session)).apply()
            }
        } catch (_: Exception) {}
    }

    fun updateContinueReadingScroll(scrollIndex: Int, scrollOffset: Int, totalCount: Int) {
        val current = _uiState.value.continueReadingSession ?: return
        val updated = current.copy(
            scrollIndex = scrollIndex,
            scrollOffset = scrollOffset,
            totalCount = if (totalCount > 0) totalCount else current.totalCount,
            updatedAt = System.currentTimeMillis()
        )
        saveContinueReadingSession(updated)
    }

    fun resumeContinueReading() {
        val session = _uiState.value.continueReadingSession ?: return
        _uiState.update { it.copy(pendingReadingScroll = session.scrollIndex to session.scrollOffset) }
        if (session.kind == "TOPIC" && session.syllabusPath.isNotEmpty()) {
            val drillPath = if (session.syllabusPath.size > 1) session.syllabusPath.dropLast(1) else emptyList()
            _uiState.update { it.copy(syllabusDrillPath = drillPath) }
            loadPdfLibrary(session.syllabusPath)
        } else if (session.kind == "BATCH" && session.batchPaths.isNotEmpty()) {
            loadBatchTopicsReading(
                paths = session.batchPaths,
                shuffle = session.batchShuffle,
                shuffleOptions = session.batchShuffleOptions,
                shuffleSeed = session.batchShuffleSeed.takeIf { it != 0L }
            )
        } else if (session.kind == "BANK" && !session.bankSetName.isNullOrBlank()) {
            ensureQuestionBankExamsLoaded()
            _uiState.update {
                it.copy(
                    syllabusTab = 1,
                    selectedQuestionBankCategory = session.bankCategory ?: "বিসিএস",
                    selectedPrimaryYear = session.bankYearOrGroup,
                    selectedSyllabusBcsSet = session.bankSetName,
                    learningBackTarget = MainScreen.HOME,
                    currentScreen = MainScreen.SYLLABUS,
                    isNavigatingBack = false
                )
            }
            savedStateHandle["current_screen"] = MainScreen.SYLLABUS.name
            selectSyllabusBcsSet(session.bankSetName)
        }
    }

    fun clearPendingReadingScroll() {
        _uiState.update { it.copy(pendingReadingScroll = null) }
    }

    fun dismissContinueReading() {
        saveContinueReadingSession(null)
    }

    fun recordReadingAnswer(questionId: String, isCorrect: Boolean) {
        var updatedSession: ContinueReadingSession? = null
        _uiState.update { state ->
            if (state.readingAnswerResults.containsKey(questionId)) return@update state
            val nextAnswers = state.readingAnswerResults + (questionId to isCorrect)
            updatedSession = state.continueReadingSession?.copy(
                answerResults = nextAnswers,
                updatedAt = System.currentTimeMillis()
            )
            state.copy(
                readingAnswerResults = nextAnswers,
                continueReadingSession = updatedSession ?: state.continueReadingSession
            )
        }
        updatedSession?.let { saveContinueReadingSession(it) }
    }

    fun resetReadingAnswers() {
        var updatedSession: ContinueReadingSession? = null
        _uiState.update { state ->
            updatedSession = state.continueReadingSession?.copy(
                answerResults = emptyMap(),
                updatedAt = System.currentTimeMillis()
            )
            state.copy(
                readingAnswerResults = emptyMap(),
                continueReadingSession = updatedSession ?: state.continueReadingSession
            )
        }
        updatedSession?.let { saveContinueReadingSession(it) }
    }

    fun updateSelectedDidYouKnow(fact: isr.offlineproject.bcsguru.model.DidYouKnow) {
        _uiState.update { it.copy(selectedDidYouKnow = fact) }
    }

    fun navigateToDidYouKnowList() {
        _uiState.update { it.copy(currentScreen = MainScreen.DID_YOU_KNOW_LIST) }
    }

    fun selectAuthor(author: isr.offlineproject.bcsguru.model.Author, filteredList: List<isr.offlineproject.bcsguru.model.Author>? = null) {
        val origin = _uiState.value.currentScreen
        _uiState.update { it.copy(
            selectedAuthor = author,
            activeFilteredAuthors = filteredList,
            detailBackTarget = if (origin != MainScreen.AUTHOR_DETAIL) origin else it.detailBackTarget,
            currentScreen = MainScreen.AUTHOR_DETAIL
        ) }
    }

    fun updateSelectedAuthor(author: isr.offlineproject.bcsguru.model.Author) {
        _uiState.update { it.copy(selectedAuthor = author) }
    }

    fun navigateToAuthorList() {
        _uiState.update { it.copy(currentScreen = MainScreen.AUTHOR_LIST) }
    }

    fun toggleSavedWord(id: String) {
        _uiState.update { 
            val newIds = if (it.savedWordIds.contains(id)) it.savedWordIds - id else it.savedWordIds + id
            repository.saveSavedWordIds(newIds)
            it.copy(savedWordIds = newIds)
        }
    }

    fun selectConfusedTerm(term: isr.offlineproject.bcsguru.model.ConfusedTerm, filteredList: List<isr.offlineproject.bcsguru.model.ConfusedTerm>? = null) {
        val origin = _uiState.value.currentScreen
        _uiState.update { it.copy(
            selectedConfusedTerm = term,
            activeFilteredConfusedTerms = filteredList,
            detailBackTarget = if (origin != MainScreen.CONFUSED_TERM_DETAIL) origin else it.detailBackTarget,
            currentScreen = MainScreen.CONFUSED_TERM_DETAIL
        ) }
        markConfusedTermAsRead(term.id)
    }

    fun updateSelectedConfusedTerm(term: isr.offlineproject.bcsguru.model.ConfusedTerm) {
        _uiState.update { it.copy(selectedConfusedTerm = term) }
        markConfusedTermAsRead(term.id)
    }

    fun markConfusedTermAsRead(id: String) {
        val current = _uiState.value.readConfusedTermIds
        if (!current.contains(id)) {
            val newIds = current + id
            _uiState.update { it.copy(readConfusedTermIds = newIds) }
            repository.saveReadConfusedTermIds(newIds)
        }
    }

    fun toggleSavedConfusedTerm(id: String) {
        val current = _uiState.value.savedConfusedTermIds
        val newIds = if (current.contains(id)) current - id else current + id
        _uiState.update { it.copy(savedConfusedTermIds = newIds) }
        repository.saveSavedConfusedTermIds(newIds)
    }

    fun navigateToConfusedTerms() {
        _uiState.update { it.copy(currentScreen = MainScreen.CONFUSED_TERM_LIST) }
    }

    fun selectAcronym(acronym: isr.offlineproject.bcsguru.model.Acronym, filteredList: List<isr.offlineproject.bcsguru.model.Acronym>? = null) {
        val origin = _uiState.value.currentScreen
        _uiState.update { it.copy(
            selectedAcronym = acronym,
            activeFilteredAcronyms = filteredList,
            detailBackTarget = if (origin != MainScreen.ACRONYM_DETAIL) origin else it.detailBackTarget,
            currentScreen = MainScreen.ACRONYM_DETAIL
        ) }
        markAcronymAsRead(acronym.id)
    }

    fun updateSelectedAcronym(acronym: isr.offlineproject.bcsguru.model.Acronym) {
        _uiState.update { it.copy(selectedAcronym = acronym) }
        markAcronymAsRead(acronym.id)
    }

    fun markAcronymAsRead(id: String) {
        val current = _uiState.value.readAcronymIds
        if (!current.contains(id)) {
            val newIds = current + id
            _uiState.update { it.copy(readAcronymIds = newIds) }
            repository.saveReadAcronymIds(newIds)
        }
    }

    fun toggleSavedAcronym(id: String) {
        val current = _uiState.value.savedAcronymIds
        val newIds = if (current.contains(id)) current - id else current + id
        _uiState.update { it.copy(savedAcronymIds = newIds) }
        repository.saveSavedAcronymIds(newIds)
    }

    fun navigateToAcronyms() {
        _uiState.update { it.copy(currentScreen = MainScreen.ACRONYM_LIST) }
    }

    fun toggleReadWord(id: String) {
        _uiState.update { 
            val newIds = if (it.readWordIds.contains(id)) it.readWordIds - id else it.readWordIds + id
            repository.saveReadWordIds(newIds)
            it.copy(readWordIds = newIds)
        }
    }

    fun toggleSavedMathShortcut(id: String) {
        _uiState.update { 
            val newIds = if (it.savedMathShortcutIds.contains(id)) it.savedMathShortcutIds - id else it.savedMathShortcutIds + id
            repository.saveSavedMathShortcutIds(newIds)
            it.copy(savedMathShortcutIds = newIds)
        }
    }

    fun toggleReadMathShortcut(id: String) {
        _uiState.update { 
            val newIds = if (it.readMathShortcutIds.contains(id)) it.readMathShortcutIds - id else it.readMathShortcutIds + id
            repository.saveReadMathShortcutIds(newIds)
            it.copy(readMathShortcutIds = newIds)
        }
    }

    fun toggleSavedAuthor(id: String) {
        _uiState.update { 
            val newIds = if (it.savedAuthorIds.contains(id)) it.savedAuthorIds - id else it.savedAuthorIds + id
            repository.saveSavedAuthorIds(newIds)
            it.copy(savedAuthorIds = newIds)
        }
    }

    fun toggleReadAuthor(id: String) {
        _uiState.update { 
            val newIds = if (it.readAuthorIds.contains(id)) it.readAuthorIds - id else it.readAuthorIds + id
            repository.saveReadAuthorIds(newIds)
            it.copy(readAuthorIds = newIds)
        }
    }

    fun toggleSavedDidYouKnow(id: String) {
        _uiState.update { 
            val newIds = if (it.savedDidYouKnowIds.contains(id)) it.savedDidYouKnowIds - id else it.savedDidYouKnowIds + id
            repository.saveSavedDidYouKnowIds(newIds)
            it.copy(savedDidYouKnowIds = newIds)
        }
    }

    fun toggleReadDidYouKnow(id: String) {
        _uiState.update { 
            val newIds = if (it.readDidYouKnowIds.contains(id)) it.readDidYouKnowIds - id else it.readDidYouKnowIds + id
            repository.saveReadDidYouKnowIds(newIds)
            it.copy(readDidYouKnowIds = newIds)
        }
    }

    fun toggleSavedHistoryEvent(id: String) {
        _uiState.update { 
            val newIds = if (it.savedHistoryEventIds.contains(id)) it.savedHistoryEventIds - id else it.savedHistoryEventIds + id
            repository.saveSavedHistoryEventIds(newIds)
            it.copy(savedHistoryEventIds = newIds)
        }
    }

    fun toggleReadHistoryEvent(id: String) {
        _uiState.update { 
            val newIds = if (it.readHistoryEventIds.contains(id)) it.readHistoryEventIds - id else it.readHistoryEventIds + id
            repository.saveReadHistoryEventIds(newIds)
            it.copy(readHistoryEventIds = newIds)
        }
    }

    // --- Literary Works ---
    fun toggleSavedLiteraryWork(id: String) {
        _uiState.update {
            val newIds = if (it.savedLiteraryWorkIds.contains(id)) it.savedLiteraryWorkIds - id else it.savedLiteraryWorkIds + id
            repository.saveSavedLiteraryWorkIds(newIds)
            it.copy(savedLiteraryWorkIds = newIds)
        }
    }

    fun toggleReadLiteraryWork(id: String) {
        _uiState.update {
            val newIds = if (it.readLiteraryWorkIds.contains(id)) it.readLiteraryWorkIds - id else it.readLiteraryWorkIds + id
            repository.saveReadLiteraryWorkIds(newIds)
            it.copy(readLiteraryWorkIds = newIds)
        }
    }

    fun selectLiteraryWork(work: isr.offlineproject.bcsguru.model.LiteraryWork, filteredList: List<isr.offlineproject.bcsguru.model.LiteraryWork>? = null) {
        val origin = _uiState.value.currentScreen
        _uiState.update { it.copy(
            selectedLiteraryWork = work,
            activeFilteredLiteraryWorks = filteredList,
            detailBackTarget = if (origin != MainScreen.LITERARY_WORK_DETAIL) origin else it.detailBackTarget,
            currentScreen = MainScreen.LITERARY_WORK_DETAIL
        ) }
    }

    fun updateSelectedLiteraryWork(work: isr.offlineproject.bcsguru.model.LiteraryWork) {
        _uiState.update { it.copy(selectedLiteraryWork = work) }
    }

    fun navigateToLiteraryWorksList() {
        _uiState.update { it.copy(currentScreen = MainScreen.LITERARY_WORK_LIST) }
    }

    fun selectMathShortcut(shortcut: isr.offlineproject.bcsguru.model.MathShortcut, filteredList: List<isr.offlineproject.bcsguru.model.MathShortcut>? = null) {
        val origin = _uiState.value.currentScreen
        _uiState.update { it.copy(
            selectedMathShortcut = shortcut,
            activeFilteredMathShortcuts = filteredList,
            detailBackTarget = if (origin != MainScreen.MATH_SHORTCUT_DETAIL) origin else it.detailBackTarget,
            currentScreen = MainScreen.MATH_SHORTCUT_DETAIL
        ) }
    }

    fun updateSelectedMathShortcut(shortcut: isr.offlineproject.bcsguru.model.MathShortcut) {
        _uiState.update { it.copy(selectedMathShortcut = shortcut) }
    }

    fun navigateToMathShortcutList() {
        _uiState.update { it.copy(currentScreen = MainScreen.MATH_SHORTCUT_LIST) }
    }

    /** Opens the math practice screen pre-filtered to a category (e.g. from a shortcut topic). */
    fun startMathPracticeFor(category: String?) {
        _uiState.update {
            it.copy(
                mathPracticeCategory = category,
                detailBackTarget = it.currentScreen,
                currentScreen = MainScreen.MATH_PRACTICE
            )
        }
    }

    /** Clears the one-shot math practice category preset after it has been consumed. */
    fun clearMathPracticeCategory() {
        _uiState.update { it.copy(mathPracticeCategory = null) }
    }

    fun selectWord(word: isr.offlineproject.bcsguru.model.Word, filteredList: List<isr.offlineproject.bcsguru.model.Word>? = null) {
        val origin = _uiState.value.currentScreen
        _uiState.update { it.copy(
            selectedWord = word,
            activeFilteredWords = filteredList,
            detailBackTarget = if (origin != MainScreen.WORD_DETAIL) origin else it.detailBackTarget,
            currentScreen = MainScreen.WORD_DETAIL
        ) }
    }

    fun selectGrammarRule(rule: isr.offlineproject.bcsguru.model.GrammarRule, isEnglish: Boolean, filteredList: List<isr.offlineproject.bcsguru.model.GrammarRule>? = null) {
        val origin = _uiState.value.currentScreen
        val targetScreen = if (isEnglish) MainScreen.ENGLISH_GRAMMAR_DETAIL else MainScreen.BANGLA_GRAMMAR_DETAIL
        _uiState.update { it.copy(
            selectedGrammarRule = rule,
            activeFilteredGrammarRules = if (!isEnglish) filteredList else it.activeFilteredGrammarRules,
            activeFilteredEnglishGrammarRules = if (isEnglish) filteredList else it.activeFilteredEnglishGrammarRules,
            detailBackTarget = if (origin != targetScreen) origin else it.detailBackTarget,
            currentScreen = targetScreen
        ) }
    }

    fun updateSelectedGrammarRule(rule: isr.offlineproject.bcsguru.model.GrammarRule) {
        _uiState.update { it.copy(selectedGrammarRule = rule) }
    }

    fun toggleSavedBanglaGrammar(id: String) {
        _uiState.update { 
            val newIds = if (it.savedBanglaGrammarIds.contains(id)) it.savedBanglaGrammarIds - id else it.savedBanglaGrammarIds + id
            repository.saveSavedBanglaGrammar(newIds)
            it.copy(savedBanglaGrammarIds = newIds)
        }
    }

    fun toggleReadBanglaGrammar(id: String) {
        _uiState.update { 
            val newIds = if (it.readBanglaGrammarIds.contains(id)) it.readBanglaGrammarIds - id else it.readBanglaGrammarIds + id
            repository.saveReadBanglaGrammar(newIds)
            it.copy(readBanglaGrammarIds = newIds)
        }
    }

    fun toggleSavedEnglishGrammar(id: String) {
        _uiState.update { 
            val newIds = if (it.savedEnglishGrammarIds.contains(id)) it.savedEnglishGrammarIds - id else it.savedEnglishGrammarIds + id
            repository.saveSavedEnglishGrammar(newIds)
            it.copy(savedEnglishGrammarIds = newIds)
        }
    }

    fun toggleReadEnglishGrammar(id: String) {
        _uiState.update { 
            val newIds = if (it.readEnglishGrammarIds.contains(id)) it.readEnglishGrammarIds - id else it.readEnglishGrammarIds + id
            repository.saveReadEnglishGrammar(newIds)
            it.copy(readEnglishGrammarIds = newIds)
        }
    }

    fun toggleSavedCurrentAffair(id: String) {
        _uiState.update { 
            val newIds = if (it.savedCurrentAffairIds.contains(id)) it.savedCurrentAffairIds - id else it.savedCurrentAffairIds + id
            repository.saveSavedCurrentAffairIds(newIds)
            it.copy(savedCurrentAffairIds = newIds)
        }
    }

    fun toggleReadCurrentAffair(id: String) {
        _uiState.update { 
            val newIds = if (it.readCurrentAffairIds.contains(id)) it.readCurrentAffairIds - id else it.readCurrentAffairIds + id
            repository.saveReadCurrentAffairIds(newIds)
            it.copy(readCurrentAffairIds = newIds)
        }
    }

    fun selectCurrentAffair(affair: isr.offlineproject.bcsguru.model.CurrentAffair) {
        _uiState.update { it.copy(
            selectedCurrentAffair = affair,
            currentScreen = MainScreen.CURRENT_AFFAIRS_DETAIL
        ) }
    }

    fun updateSelectedCurrentAffair(affair: isr.offlineproject.bcsguru.model.CurrentAffair) {
        _uiState.update { it.copy(selectedCurrentAffair = affair) }
    }

    fun updateSelectedWord(word: isr.offlineproject.bcsguru.model.Word) {
        _uiState.update { it.copy(selectedWord = word) }
    }

    fun navigateToWordList() {
        _uiState.update { it.copy(currentScreen = MainScreen.WORD_LIST) }
    }

    fun navigateToCurrentAffairsList() {
        _uiState.update { it.copy(currentScreen = MainScreen.CURRENT_AFFAIRS) }
    }

    fun selectWarCrisisTreaty(event: isr.offlineproject.bcsguru.model.WarCrisisTreaty, filteredList: List<isr.offlineproject.bcsguru.model.WarCrisisTreaty>? = null) {
        val origin = _uiState.value.currentScreen
        _uiState.update { it.copy(
            selectedWarCrisisTreaty = event,
            activeFilteredWarCrisisTreaties = filteredList,
            detailBackTarget = if (origin != MainScreen.WAR_CRISIS_TREATY_DETAIL) origin else it.detailBackTarget,
            currentScreen = MainScreen.WAR_CRISIS_TREATY_DETAIL
        ) }
    }

    fun updateSelectedWarCrisisTreaty(event: isr.offlineproject.bcsguru.model.WarCrisisTreaty) {
        _uiState.update { it.copy(selectedWarCrisisTreaty = event) }
    }

    fun navigateToWarCrisisTreatyList() {
        _uiState.update { it.copy(currentScreen = MainScreen.WAR_CRISIS_TREATY_LIST) }
    }

    fun toggleSavedWarCrisisTreaty(id: String) {
        _uiState.update {
            val newIds = if (it.savedWarCrisisTreatyIds.contains(id)) it.savedWarCrisisTreatyIds - id else it.savedWarCrisisTreatyIds + id
            repository.saveSavedWarCrisisTreatyIds(newIds)
            it.copy(savedWarCrisisTreatyIds = newIds)
        }
    }

    fun toggleReadWarCrisisTreaty(id: String) {
        _uiState.update {
            val newIds = if (it.readWarCrisisTreatyIds.contains(id)) it.readWarCrisisTreatyIds - id else it.readWarCrisisTreatyIds + id
            repository.saveReadWarCrisisTreatyIds(newIds)
            it.copy(readWarCrisisTreatyIds = newIds)
        }
    }

    fun selectOrganization(org: isr.offlineproject.bcsguru.model.Organization, filteredList: List<isr.offlineproject.bcsguru.model.Organization>? = null) {
        val origin = _uiState.value.currentScreen
        _uiState.update { it.copy(
            selectedOrganization = org,
            activeFilteredOrganizations = filteredList,
            detailBackTarget = if (origin != MainScreen.ORGANIZATION_DETAIL) origin else it.detailBackTarget,
            currentScreen = MainScreen.ORGANIZATION_DETAIL
        ) }
    }

    fun navigateToOrganizationList() {
        _uiState.update { it.copy(currentScreen = MainScreen.ORGANIZATION_LIST) }
    }

    fun updateSelectedOrganization(org: isr.offlineproject.bcsguru.model.Organization) {
        _uiState.update { it.copy(selectedOrganization = org) }
    }

    fun toggleSavedOrganization(id: String) {
        _uiState.update {
            val newIds = if (it.savedOrganizationIds.contains(id)) it.savedOrganizationIds - id else it.savedOrganizationIds + id
            repository.saveSavedOrganizationIds(newIds)
            it.copy(savedOrganizationIds = newIds)
        }
    }

    fun toggleReadOrganization(id: String) {
        _uiState.update {
            val newIds = if (it.readOrganizationIds.contains(id)) it.readOrganizationIds - id else it.readOrganizationIds + id
            repository.saveReadOrganizationIds(newIds)
            it.copy(readOrganizationIds = newIds)
        }
    }

    // --- Equipment Methods ---
    fun selectEquipment(equipment: isr.offlineproject.bcsguru.model.Equipment, filteredList: List<isr.offlineproject.bcsguru.model.Equipment>? = null) {
        val origin = _uiState.value.currentScreen
        _uiState.update { it.copy(
            selectedEquipment = equipment,
            activeFilteredEquipment = filteredList,
            detailBackTarget = if (origin != MainScreen.EQUIPMENT_DETAIL) origin else it.detailBackTarget,
            currentScreen = MainScreen.EQUIPMENT_DETAIL
        ) }
    }

    fun navigateToEquipmentList() {
        _uiState.update { it.copy(currentScreen = MainScreen.EQUIPMENT_LIST) }
    }

    fun updateSelectedEquipment(equipment: isr.offlineproject.bcsguru.model.Equipment) {
        _uiState.update { it.copy(selectedEquipment = equipment) }
    }

    fun toggleSavedEquipment(id: String) {
        _uiState.update {
            val newIds = if (it.savedEquipmentIds.contains(id)) it.savedEquipmentIds - id else it.savedEquipmentIds + id
            repository.saveSavedEquipmentIds(newIds)
            it.copy(savedEquipmentIds = newIds)
        }
    }

    fun toggleReadEquipment(id: String) {
        _uiState.update {
            val newIds = if (it.readEquipmentIds.contains(id)) it.readEquipmentIds - id else it.readEquipmentIds + id
            repository.saveReadEquipmentIds(newIds)
            it.copy(readEquipmentIds = newIds)
        }
    }

    fun navigateToQuestionBank(tab: Int = 0) {
        _uiState.value = _uiState.value.copy(currentScreen = MainScreen.QUESTION_BANK, questionBankTab = tab)
    }

    /**
     * Open the study (সিলেবাস) screen on its প্রশ্ন ব্যাংক tab — the landing
     * for the plan screen's "open bank" action, so the user lands where they
     * can browse all banks' exam sets instead of the bottom-tab bank screen.
     */
    fun openPlanQuestionBank() {
        _uiState.update {
            it.copy(
                currentScreen = MainScreen.STUDY,
                selectedQuestionBankCategory = null,
                selectedPrimaryYear = null,
                selectedSyllabusBcsSet = null
            )
        }
        setSyllabusTab(1)
    }

    /** DB category for a bank plan path (e.g. [বিসিএস প্রিলিমিনারি, 10th-BCS]
     *  → "BCS") — lets the plan screen solve an exam set from a সব plan against
     *  the correct bank's questions. */
    fun bankCategoryForPath(path: List<String>): String? = repository.bankCategoryForPath(path)

    fun updateSuperUserStatus(isSuperUser: Boolean) {
        _uiState.update { it.copy(isSuperUser = isSuperUser) }
    }


    fun navigateToJobCategory(category: String) {
        _uiState.update { it.copy(
            selectedJobCategory = category,
            currentScreen = MainScreen.JOB_EXAMS,
            jobSets = emptyList() // Clear for fresh load
        ) }
        
        viewModelScope.launch(kotlinx.coroutines.Dispatchers.Default) {
            val sets = if (category == "বিসিএস") {
                // BCS sets: query from DB — catches all variants (special, normal, etc.)
                val cached = _uiState.value.bcsExams
                if (cached.isNotEmpty()) cached else repository.getDistinctExamsForCategory("BCS")
            } else {
                getExamSetsForCategory(category)
            }
            _uiState.update { it.copy(jobSets = sets) }
        }
    }


    fun updatePracticeConfig(config: PracticeConfig) {
        _uiState.value = _uiState.value.copy(practiceConfig = config)
    }

    fun startExam(
        mode: String, 
        subject: String? = null, 
        topic: String? = null, 
        path: List<String>? = null, 
        count: Int = if (mode == "Live") 100 else 20,
        questionFilter: String = "All",
        category: String? = null,
        examName: String? = null
    ) {
        // Switch to loading screen immediately
        _uiState.update { it.copy(currentScreen = MainScreen.LOADING) }

        viewModelScope.launch(kotlinx.coroutines.Dispatchers.Default) {
            // Ensure database is initialized before proceeding
            repository.initialize()
            
            // Artificial delay to allow loading screen to render and reduce perceived jank
            val minDelay = launch { delay(1500) }
            
            val currentState = _uiState.value
            val questions = if (mode == "Live") {
                // Aggregate questions from all recommended topics
                val recommendedPaths = currentState.recommendedTopics.map { it.topicPath }
                val pool = recommendedPaths.flatMap { repository.getQuestionsByPath(it) }.distinctBy { it.id }
                
                if (pool.isNotEmpty()) {
                    val practicedIds = currentState.examHistory.flatMap { it.correctIds }.toSet()
                    val unpracticed = pool.filter { !practicedIds.contains(it.id) }
                    
                    if (unpracticed.size >= 100) {
                        unpracticed.shuffled().take(100)
                    } else {
                        // Mix with some practiced ones to reach 100 if possible
                        (unpracticed + (pool.filter { practicedIds.contains(it.id) }.shuffled())).take(100)
                    }
                } else {
                    repository.generateTest(mode = "Live", distribution = _uiState.value.userSettings.questionDistribution) // Fallback to random if no recommendations
                }
            } else {
                val wrongIds = if (mode == "Weak Area Recovery") {
                    val history = currentState.examHistory
                    if (subject != null || topic != null) {
                        history.flatMap { it.wrongIds }.distinct().filter { id ->
                            val q = repository.getQuestionById(id)
                            (subject == null || q?.subject == subject) && (topic == null || (q?.topic ?: q?.subject) == topic)
                        }
                    } else {
                        history.flatMap { it.wrongIds }.distinct()
                    }
                } else emptyList()
                repository.generateTest(
                        mode = mode, 
                        subjectName = subject, 
                        topic = topic, 
                        path = path, 
                        wrongIds = wrongIds,
                        questionFilter = questionFilter,
                        category = category,
                        examName = examName,
                        count = count,
                        distribution = _uiState.value.userSettings.questionDistribution
                    )
            }
            val finalQuestions = if (count > 0 && questions.size > count) questions.take(count) else questions

            // Live Test screen preference (settings): "real" opens the Real Exam
            // screen (subject tabs + timer + submit), "practice" the classic
            // one-question ExamScreen without instant feedback (current default),
            // and "instant" the ExamScreen with immediate answer + explanation.
            val screenPref = _uiState.value.userSettings.liveExamScreenPreference
            val isLive = mode == "Live"
            val useRealScreen = mode == "Real" || (isLive && screenPref == "real")
            // Preserves the historical rule — instant feedback for every mode
            // EXCEPT Model/Real — while letting the Live preference opt into
            // "instant" (or "real"). Job/other custom modes keep their old
            // behavior (instant feedback) unchanged.
            val instantFeedback = if (isLive) screenPref == "instant"
            else mode != "Model" && mode != "Real"
            // Real BCS is 200 questions in 120 min; scale the Live test (100
            // questions) to the same per-question pace so the timer stays sensible.
            val timeSeconds = when {
                mode == "Real" -> 120 * 60
                isLive && screenPref == "real" -> (finalQuestions.size * 120 * 60 / 200).coerceAtLeast(30 * 60)
                else -> null
            }
            
            // Wait for minimum delay to finish
            minDelay.join()
            
            _uiState.update { 
                it.copy(
                    questions = finalQuestions,
                    currentQuestionIndex = 0,
                    score = 0.0,
                    isExamFinished = false,
                    currentScreen = if (useRealScreen) MainScreen.REAL_EXAM else MainScreen.EXAM,
                    examMode = mode,
                    selectedSubject = subject ?: path?.firstOrNull(),
                    currentSelectedAnswers = emptyMap(),
                    showInstantFeedback = instantFeedback,
                    remainingTimeSeconds = timeSeconds,
                    currentSessionXp = 0,
                    selectedPath = path
                )
            }

            if (timeSeconds != null) {
                startTimer(timeSeconds)
            } else {
                timerJob?.cancel()
            }
        }
    }

    fun startBatchExam(
        paths: List<List<String>>,
        count: Int = 30,
        mode: String = "Practice"
    ) {
        if (paths.isEmpty()) return
        _uiState.update { it.copy(currentScreen = MainScreen.LOADING) }

        viewModelScope.launch(kotlinx.coroutines.Dispatchers.Default) {
            repository.initialize()
            val minDelay = launch { delay(1200) }

            val pool = paths.flatMap { repository.getQuestionsByPath(it) }
                .distinctBy { it.id }
                .shuffled()

            val finalQuestions = if (count > 0 && pool.size > count) pool.take(count) else pool
            minDelay.join()

            val subjectTitle = if (paths.size == 1) {
                paths.first().lastOrNull() ?: "ব্যাচ অনুশীলন"
            } else {
                "ব্যাচ অনুশীলন (${paths.size}টি বিষয়)"
            }

            _uiState.update {
                it.copy(
                    questions = finalQuestions,
                    currentQuestionIndex = 0,
                    score = 0.0,
                    isExamFinished = false,
                    currentScreen = MainScreen.EXAM,
                    examMode = mode,
                    selectedSubject = subjectTitle,
                    currentSelectedAnswers = emptyMap(),
                    showInstantFeedback = true,
                    remainingTimeSeconds = null,
                    currentSessionXp = 0,
                    selectedPath = paths.firstOrNull()
                )
            }
            timerJob?.cancel()
        }
    }

    suspend fun loadQuestionsForMultiplayer(
        subject: String? = null,
        topic: String? = null,
        count: Int = 20
    ): List<Question> {
        repository.initialize()
        return kotlinx.coroutines.withContext(kotlinx.coroutines.Dispatchers.Default) {
            repository.generateTest(
                mode = "Practice",
                subjectName = if (subject == "All") null else subject,
                topic = topic,
                count = count
            )
        }
    }

    private fun startTimer(seconds: Int) {
        timerJob?.cancel()
        timerJob = viewModelScope.launch {
            var timeLeft = seconds
            while (timeLeft > 0) {
                delay(1000)
                timeLeft--
                _uiState.value = _uiState.value.copy(remainingTimeSeconds = timeLeft)
            }
            if (timeLeft == 0) {
                finishExam()
            }
        }
    }

    fun answerQuestion(selectedIndex: Int, qIndex: Int? = null) {
        val currentState = _uiState.value
        val index = qIndex ?: currentState.currentQuestionIndex
        val currentQuestion = currentState.questions[index]
        
        if (currentState.currentSelectedAnswers.containsKey(currentQuestion.id)) return
        
        val isCorrect = selectedIndex == currentQuestion.correctAnswer
        
        val newAnswers = currentState.currentSelectedAnswers.toMutableMap()
        newAnswers[currentQuestion.id] = selectedIndex

        // Calculate XP
        val gainedXp = calculateXp(index, isCorrect, currentState)
        val updatedProfile = currentState.userProfile.copy(xp = currentState.userProfile.xp + gainedXp)
        repository.saveUserProfile(updatedProfile)

        // Recalculate score based on all answers to handle changes correctly
        var newScore = 0.0
        currentState.questions.forEach { q ->
            val ans = if (q.id == currentQuestion.id) selectedIndex else newAnswers[q.id]
            if (ans == q.correctAnswer) newScore++
        }

        _uiState.value = currentState.copy(
            score = newScore,
            currentSelectedAnswers = newAnswers,
            userProfile = updatedProfile,
            currentSessionXp = currentState.currentSessionXp + gainedXp
        )
        
        // Debug Feedback
        val msg = if (isCorrect) "সঠিক! +$gainedXp XP" else "ভুল! +$gainedXp XP"
        android.util.Log.d("XP_DEBUG", "Q: $index, Correct: $isCorrect, Streak: ${calculateStreak(index, currentState)}, XP: $gainedXp")
        // We can't show Toast from ViewModel easily without context, relying on UI to observe or just Log for now.
        // Actually, ExamScreen can show it if we expose a "lastAnswerResult" state or similar.
    }
    
    private fun calculateStreak(currentIndex: Int, state: UIState): Int {
         var streak = 0
        for (i in currentIndex - 1 downTo 0) {
            val q = state.questions[i]
            val ans = state.currentSelectedAnswers[q.id]
            if (ans != null && ans == q.correctAnswer) {
                streak++
            } else {
                break
            }
        }
        return streak
    }

    private fun calculateXp(currentIndex: Int, isCorrect: Boolean, state: UIState): Int {
        // Base XP for attempting: 5
        val attemptXp = 5
        if (!isCorrect) return attemptXp

        // Correct Answer Base: 3
        val correctXp = 3
        
        // Streak Logic
        var streak = 0
        for (i in currentIndex - 1 downTo 0) {
            val q = state.questions[i]
            val ans = state.currentSelectedAnswers[q.id]
            if (ans != null && ans == q.correctAnswer) {
                streak++
            } else {
                break
            }
        }

        val bonusXp = when {
            currentIndex == 0 -> 2 // First question correct: 2 marks
            currentIndex == 1 && streak == 1 -> 2 // Second question (previous correct): 2 marks
            streak >= 2 -> 2 // 3rd+ question (previous 2 correct): 2 marks
            streak == 1 -> 1 // 3rd+ question (only previous 1 correct): 1 mark
            else -> 0
        }
        
        val total = attemptXp + correctXp + bonusXp
        android.util.Log.d("XP_CALC", "Index: $currentIndex, IsCorrect: $isCorrect, Streak: $streak, Bonus: $bonusXp, Total: $total")
        return total
    }

    fun nextQuestion() {
        val currentState = _uiState.value
        if (currentState.currentQuestionIndex < currentState.questions.size - 1) {
            _uiState.value = currentState.copy(currentQuestionIndex = currentState.currentQuestionIndex + 1)
        } else {
            finishExam()
        }
    }

    fun previousQuestion() {
        val currentState = _uiState.value
        if (currentState.currentQuestionIndex > 0) {
            _uiState.value = currentState.copy(currentQuestionIndex = currentState.currentQuestionIndex - 1)
        }
    }

    fun submitExam() {
        finishExam()
    }

    private fun finishExam() {
        val currentState = _uiState.value
        val correctIds = mutableListOf<String>()
        val wrongIds = mutableListOf<String>()
        val skippedIds = mutableListOf<String>()

        currentState.questions.forEach { q ->
            val answer = currentState.currentSelectedAnswers[q.id]
            if (answer != null) {
                if (answer == q.correctAnswer) correctIds.add(q.id)
                else wrongIds.add(q.id)
            } else {
                skippedIds.add(q.id)
            }
        }

        val finalScore = if (currentState.examMode == "Real") {
            correctIds.size.toDouble() - (wrongIds.size.toDouble() * 0.5)
        } else {
            correctIds.size.toDouble()
        }

        val result = QuizResult(
            id = UUID.randomUUID().toString(),
            date = SimpleDateFormat("yyyy-MM-dd HH:mm", Locale.getDefault()).format(Date()),
            score = finalScore,
            total = currentState.questions.size,
            subject = currentState.selectedSubject ?: "Mixed",
            correctIds = correctIds,
            wrongIds = wrongIds,
            skippedIds = skippedIds,
            mode = currentState.examMode,
            timeTakenMillis = 300000, // Mock: 5 minutes
            topicPath = currentState.selectedPath
        )
        repository.saveResult(result)
        timerJob?.cancel()
        
        val isFirstExam = currentState.examHistory.isEmpty()
        val updatedHistory = currentState.examHistory + result
        _uiState.update { currentState.copy(
            isExamFinished = true, 
            currentScreen = MainScreen.RESULT,
            selectedHistoryResult = result, // Set for immediate review
            examHistory = updatedHistory,
            recentExamHistory = updatedHistory.asReversed(),
            practicedCountMap = calculatePracticedCounts(updatedHistory),
            showPostExamHint = isFirstExam && !repository.isPostExamHintCompleted()
        ) }
        
        refreshSyllabusProgress()
        calculateXpForExam(result)
        refreshStatistics()
        // Real goals: award any XP-challenge tasks that just completed.
        checkXpTaskRewards()

        // Re-adapt smart notification timing to the user's evolving study rhythm
        // (most active hours) so slots keep landing when they actually study.
        try {
            setupSmartRoutine()
        } catch (_: Exception) { }
    }
    fun addMultiplayerXp(gainedXp: Int) {
        val currentState = _uiState.value
        val updatedProfile = currentState.userProfile.copy(xp = currentState.userProfile.xp + gainedXp)
        _uiState.update { it.copy(
            userProfile = updatedProfile,
            currentSessionXp = currentState.currentSessionXp + gainedXp
        ) }
        repository.saveUserProfile(updatedProfile)
    }

    fun loadPdfLibrary(path: List<String>) {
        val topicKey = path.joinToString(" > ")
        // Remember exactly where the user came from so Learning's back returns
        // there — generalized to ALL screens that open a topic (planner, home,
        // tracker, syllabus/question-bank drill-down, saved items, notification
        // deep-links). Skipped when already inside Learning (PDF-viewer return).
        val origin = _uiState.value.currentScreen
        if (origin != MainScreen.LEARNING && origin != MainScreen.LOADING) {
            _uiState.update { it.copy(learningBackTarget = origin) }
        }
        startReadingSession(topicKey)
        val pdfs = syllabusRepository.getPdfsForTopic(topicKey)
        val existingSession = _uiState.value.continueReadingSession
        val isSameTopic = existingSession?.kind == "TOPIC" && existingSession.syllabusPath == path
        val preservedAnswers = if (isSameTopic) existingSession?.answerResults.orEmpty() else emptyMap()
        _uiState.update { 
            it.copy(
                syllabusPath = path,
                pdfList = pdfs,
                currentScreen = MainScreen.LEARNING,
                isPdfViewMode = false, // Default to MCQ view
                isLoadingTopicQuestions = true,
                isBatchReading = false,
                readingAnswerResults = preservedAnswers
            ) 
        }
        
        // Fetch questions for this topic
        viewModelScope.launch(kotlinx.coroutines.Dispatchers.Default) {
            val questions = repository.getQuestionsByPath(path)
            _uiState.update { it.copy(
                currentTopicQuestions = questions,
                isLoadingTopicQuestions = false
            ) }
            if (path.isNotEmpty() && !_uiState.value.isBatchReading) {
                val stateNow = _uiState.value
                val pending = stateNow.pendingReadingScroll
                saveContinueReadingSession(
                    ContinueReadingSession(
                        kind = "TOPIC",
                        title = path.last(),
                        subtitle = path.dropLast(1).joinToString(" > "),
                        syllabusPath = path,
                        scrollIndex = pending?.first ?: 0,
                        scrollOffset = pending?.second ?: 0,
                        totalCount = questions.size,
                        answerResults = stateNow.readingAnswerResults
                    )
                )
            }
        }
    }

    /**
     * Loads MCQs from multiple topic paths into the Learning screen for
     * unified batch reading. PDFs from each topic are aggregated as well.
     */
    fun loadBatchTopicsReading(
        paths: List<List<String>>,
        shuffle: Boolean = true,
        shuffleOptions: Boolean = true,
        shuffleSeed: Long? = null
    ) {
        if (paths.isEmpty()) return
        val origin = _uiState.value.currentScreen
        if (origin != MainScreen.LEARNING && origin != MainScreen.LOADING) {
            _uiState.update { it.copy(learningBackTarget = origin) }
        }
        val batchLabel = if (paths.size == 1) {
            paths.first().lastOrNull() ?: "ব্যাচ রিডিং"
        } else {
            "ব্যাচ রিডিং (${paths.size}টি বিষয়)"
        }
        val allPdfs = paths.flatMap { path ->
            syllabusRepository.getPdfsForTopic(path.joinToString(" > "))
        }
        val existingSession = _uiState.value.continueReadingSession
        val isSameBatch = existingSession?.kind == "BATCH" &&
            existingSession.batchPaths == paths &&
            existingSession.batchShuffle == shuffle
        val preservedAnswers = if (isSameBatch) existingSession?.answerResults.orEmpty() else emptyMap()
        val effectiveSeed = shuffleSeed
            ?: if (isSameBatch && existingSession != null && existingSession.batchShuffleSeed != 0L) {
                existingSession.batchShuffleSeed
            } else {
                System.currentTimeMillis()
            }
        _uiState.update {
            it.copy(
                syllabusPath = listOf(batchLabel),
                pdfList = allPdfs,
                currentScreen = MainScreen.LEARNING,
                isPdfViewMode = false,
                isLoadingTopicQuestions = true,
                batchReadingShuffleOptions = shuffleOptions,
                isBatchReading = true,
                readingAnswerResults = preservedAnswers
            )
        }
        viewModelScope.launch(kotlinx.coroutines.Dispatchers.Default) {
            var questions = paths.flatMap { repository.getQuestionsByPath(it) }
                .distinctBy { it.id }
            if (shuffle) {
                questions = questions.shuffled(kotlin.random.Random(effectiveSeed))
            }
            _uiState.update {
                it.copy(
                    currentTopicQuestions = questions,
                    isLoadingTopicQuestions = false
                )
            }
            val stateNow = _uiState.value
            val pending = stateNow.pendingReadingScroll
            val subtitleText = paths.mapNotNull { it.lastOrNull() }.joinToString(", ").let {
                if (it.length > 70) it.take(67) + "..." else it
            }
            saveContinueReadingSession(
                ContinueReadingSession(
                    kind = "BATCH",
                    title = batchLabel,
                    subtitle = subtitleText,
                    batchPaths = paths,
                    batchShuffle = shuffle,
                    batchShuffleOptions = shuffleOptions,
                    batchShuffleSeed = effectiveSeed,
                    scrollIndex = pending?.first ?: 0,
                    scrollOffset = pending?.second ?: 0,
                    totalCount = questions.size,
                    answerResults = stateNow.readingAnswerResults
                )
            )
        }
    }

    fun addPdf(path: List<String>, pdf: isr.offlineproject.bcsguru.model.PdfResource) {
        val topicKey = path.joinToString(" > ")
        syllabusRepository.addPdf(topicKey, pdf)
        loadPdfLibrary(path)
        _uiState.update { it.copy(userPdfLibrary = syllabusRepository.getAllUserPdfs()) }
    }

    fun renamePdf(path: List<String>, pdfId: String, newName: String) {
        val topicKey = path.joinToString(" > ")
        syllabusRepository.renamePdf(topicKey, pdfId, newName)
        loadPdfLibrary(path)
        _uiState.update { it.copy(userPdfLibrary = syllabusRepository.getAllUserPdfs()) }
    }

    fun removePdf(path: List<String>, pdfId: String) {
        val topicKey = path.joinToString(" > ")
        syllabusRepository.removePdf(topicKey, pdfId)
        loadPdfLibrary(path)
        _uiState.update { it.copy(userPdfLibrary = syllabusRepository.getAllUserPdfs()) }
    }

    /**
     * Opens a saved full Wikipedia article in the reader instantly (no network).
     * The reader consumes it via [clearPendingWikiArticle] and returns to the
     * saved-wiki list instead of the Learning screen.
     */
    fun openSavedWikiArticle(topic: String, article: isr.offlineproject.bcsguru.data.WikiArticle) {
        _uiState.update {
            it.copy(
                wikiArticleToOpen = article,
                currentScreen = MainScreen.WIKI_READER
            )
        }
    }

    fun clearPendingWikiArticle() {
        _uiState.update { it.copy(wikiArticleToOpen = null) }
    }

    fun openPdf(path: String, startPage: Int = 0) {
        _uiState.update { 
            it.copy(
                selectedPdfPath = path,
                selectedPdfPage = startPage,
                currentScreen = MainScreen.PDF_VIEWER
            ) 
        }
    }

    fun openProBook(htmlContent: String, title: String, bookId: String? = null) {
        _uiState.update {
            it.copy(
                proBookHtmlContent = htmlContent,
                proBookTitle = title,
                proBookId = bookId,
                currentScreen = MainScreen.PRO_BOOK_VIEWER
            )
        }
    }

    fun togglePdfViewMode() {
        _uiState.update { it.copy(isPdfViewMode = !it.isPdfViewMode) }
    }

    fun navigateToPdfLibrary(type: LibraryType = LibraryType.GLOBAL) {
        val proBooks = if (type == LibraryType.PRO_BOOK && _uiState.value.proBookLibrary.isEmpty()) {
            syllabusRepository.getProBookLibrary()
        } else _uiState.value.proBookLibrary

        val qb = if (type == LibraryType.QUESTION_BANK && _uiState.value.questionBankLibrary.isEmpty()) {
            syllabusRepository.getQuestionBankLibrary()
        } else _uiState.value.questionBankLibrary

        val globalPdfs = if (type == LibraryType.GLOBAL && _uiState.value.globalPdfLibrary.isEmpty()) {
            syllabusRepository.getGlobalPdfLibrary()
        } else _uiState.value.globalPdfLibrary

        _uiState.update { it.copy(
            currentScreen = MainScreen.PDF_LIBRARY,
            currentLibraryType = type,
            proBookLibrary = proBooks,
            questionBankLibrary = qb,
            globalPdfLibrary = globalPdfs
        ) }
    }

    fun selectLibrarySubject(subject: isr.offlineproject.bcsguru.model.PdfLibrarySubject, type: LibraryType? = null) {
        _uiState.update { it.copy(
            selectedLibrarySubject = subject,
            currentScreen = MainScreen.PDF_BOOK_LIST,
            currentLibraryType = type ?: it.currentLibraryType
        ) }
    }

    // Removed loadLearningContent and replaced with loadPdfLibrary

    private var searchJob: Job? = null

    fun searchQuestions(query: String) {
        searchJob?.cancel()

        val filters = _uiState.value.searchFilters
        val bookmarkedIds = _uiState.value.savedQuestionIds
        val trimmed = query.trim()

        searchJob = viewModelScope.launch(kotlinx.coroutines.Dispatchers.Default) {
            repository.initialize()

            val hasAnyFilter = filters.selectedSubject != null ||
                filters.selectedDifficulty != null ||
                filters.selectedImportance != null ||
                filters.selectedExamSource != null ||
                filters.bookmarkedOnly

            if (trimmed.isEmpty() && !hasAnyFilter) {
                _uiState.update { it.copy(searchResults = emptyList()) }
                return@launch
            }

            val baseResults = repository.search(
                query = trimmed,
                subject = filters.selectedSubject,
                difficulty = filters.selectedDifficulty,
                importance = filters.selectedImportance
            )

            val normQuery = isr.offlineproject.bcsguru.utils.BanglaSearchUtils.normalize(trimmed)
            val normKeywords = if (normQuery.isBlank()) emptyList()
            else normQuery.split(Regex("[\\s,।?|!()]+")).filter { it.isNotEmpty() }

            val filtered = baseResults.filter { q ->
                if (filters.bookmarkedOnly && q.id !in bookmarkedIds) return@filter false
                val examSrc = filters.selectedExamSource
                if (examSrc != null) {
                    val srcBlob = "${q.examName.orEmpty()} ${q.examDate.orEmpty()} ${q.category.orEmpty()} ${q.subcategory.orEmpty()} ${q.topic.orEmpty()}"
                    if (!srcBlob.contains(examSrc, ignoreCase = true)) return@filter false
                }
                if (normKeywords.isNotEmpty() && filters.searchScope != "all") {
                    val scopeText = when (filters.searchScope) {
                        "question" -> q.question
                        "options" -> q.options.joinToString(" ")
                        "explanation" -> q.explanation.orEmpty()
                        else -> q.question
                    }
                    val normScope = isr.offlineproject.bcsguru.utils.BanglaSearchUtils.normalize(scopeText)
                    if (!normKeywords.all { normScope.contains(it) }) return@filter false
                }
                true
            }

            _uiState.update { it.copy(searchResults = filtered) }
        }
    }

    fun openAdvancedSearch(
        subject: String? = null,
        examSource: String? = null,
        openFilterSheet: Boolean = false
    ) {
        _uiState.update { state ->
            state.copy(
                searchFilters = state.searchFilters.copy(
                    selectedSubject = subject ?: state.searchFilters.selectedSubject,
                    selectedExamSource = examSource ?: state.searchFilters.selectedExamSource,
                    openFilterSheetOnEntry = openFilterSheet
                ),
                currentScreen = MainScreen.SEARCH
            )
        }
    }

fun updateSearchFilters(filters: SearchFilters) {
    _uiState.update { it.copy(searchFilters = filters) }
}    fun setSelectedSearchQuestion(question: Question?) {
        _uiState.update { it.copy(selectedSearchQuestion = question) }
    }

    fun navigateToQuestionDetail(question: Question) {
        recordSearch(question)
        _uiState.update { it.copy(selectedSearchQuestion = question, currentScreen = MainScreen.QUESTION_DETAIL) }
    }

    // ── Video Bookmarks & Watch History ──

    /** Toggle a video in saved bookmarks. */
    fun toggleSavedVideo(video: VideoBookmark) {
        val newSaved = repository.toggleSavedVideo(video)
        _uiState.update {
            val updated = if (newSaved) {
                it.savedVideos + video
            } else {
                it.savedVideos.filter { v -> v.id != video.id }
            }
            it.copy(savedVideos = updated)
        }
    }

    fun isVideoSaved(videoId: String): Boolean = repository.isVideoSaved(videoId)

    /** Record a video as watched (adds to watch history). */
    fun addToWatchHistory(video: VideoBookmark) {
        repository.addToWatchHistory(video)
        refreshWatchHistory()
    }

    fun refreshWatchHistory() {
        val history = repository.getWatchHistory()
        _uiState.update { it.copy(watchHistory = history) }
    }

    fun loadVideoBookmarks() {
        val saved = repository.getSavedVideos()
        val history = repository.getWatchHistory()
        _uiState.update { it.copy(savedVideos = saved, watchHistory = history) }
    }

    // ── Search History & Problematic Questions ──
    fun recordSearch(question: Question) {
        viewModelScope.launch(kotlinx.coroutines.Dispatchers.IO) {
            repository.addSearchHistoryId(question.id)
            refreshSearchHistory()
        }
    }

    fun toggleProblematic(question: Question) {
        val current = _uiState.value.problematicQuestionIds
        val isAdding = !current.contains(question.id)
        val newIds = if (isAdding) current + question.id else current - question.id
        _uiState.update { it.copy(problematicQuestionIds = newIds) }
        viewModelScope.launch(kotlinx.coroutines.Dispatchers.IO) {
            if (isAdding) {
                repository.addProblematicQuestionId(question.id)
            } else {
                repository.removeProblematicQuestionId(question.id)
            }
        }
    }

    /**
     * Re-hydrate problematic question IDs from the repository, triggering
     * the composable's remember() to re-fetch full Question objects.
     */
    fun refreshProblematic() {
        viewModelScope.launch(kotlinx.coroutines.Dispatchers.IO) {
            val freshIds = repository.archiveAndGetFreshProblematicIds()
            val archivedCount = repository.getArchivedProblematicCount()
            _uiState.update { it.copy(
                problematicQuestionIds = freshIds,
                archivedProblematicCount = archivedCount
            ) }
        }
    }

    /**
     * Explicitly save a question to search history (e.g. from the SearchWebSheet
     * "Mark as Search" button). Adds the question ID to the search history store
     * and refreshes the in-memory list so the change shows immediately.
     */
    fun addToSearchHistory(question: Question) {
        viewModelScope.launch(kotlinx.coroutines.Dispatchers.IO) {
            repository.addSearchHistoryId(question.id)
            refreshSearchHistory()
        }
    }

    fun loadSearchHistorySync(): List<Question> {
        val freshIds = repository.archiveAndGetFreshSearchHistory().take(20)
        return repository.getQuestionsByIds(freshIds)
    }

    fun refreshSearchHistory() {
        viewModelScope.launch(kotlinx.coroutines.Dispatchers.IO) {
            val freshIds = repository.archiveAndGetFreshSearchHistory().take(20)
            val hydrated = repository.getQuestionsByIds(freshIds)
            _uiState.update { it.copy(
                searchHistoryQuestions = hydrated,
                archivedSearchCount = repository.getArchivedSearchCount()
            ) }
        }
    }

    // ── Archive Management ──
    fun refreshArchiveCounts() {
        _uiState.update { it.copy(
            archivedSearchCount = repository.getArchivedSearchCount(),
            archivedProblematicCount = repository.getArchivedProblematicCount()
        ) }
    }

    fun restoreArchivedSearchHistory() {
        viewModelScope.launch(kotlinx.coroutines.Dispatchers.IO) {
            repository.restoreArchivedSearchHistory()
            refreshSearchHistory()
            refreshArchiveCounts()
        }
    }

    fun clearArchivedSearchHistory() {
        viewModelScope.launch(kotlinx.coroutines.Dispatchers.IO) {
            repository.clearArchivedSearchHistory()
            refreshArchiveCounts()
        }
    }

    fun clearAllSearchHistory() {
        viewModelScope.launch(kotlinx.coroutines.Dispatchers.IO) {
            repository.saveSearchHistoryIds(emptySet())
            repository.clearArchivedSearchHistory()
            _uiState.update { it.copy(
                searchHistoryQuestions = emptyList(),
                archivedSearchCount = 0
            ) }
            refreshArchiveCounts()
        }
    }

    fun restoreArchivedProblematic() {
        viewModelScope.launch(kotlinx.coroutines.Dispatchers.IO) {
            repository.restoreArchivedProblematic()
            // Reload problematic IDs
            val freshIds = repository.archiveAndGetFreshProblematicIds()
            _uiState.update { it.copy(problematicQuestionIds = freshIds) }
            refreshArchiveCounts()
        }
    }

    fun clearArchivedProblematic() {
        viewModelScope.launch(kotlinx.coroutines.Dispatchers.IO) {
            repository.clearArchivedProblematic()
            refreshArchiveCounts()
        }
    }

    fun getQuestionsByIds(ids: List<String>): List<Question> {
        return repository.getQuestionsByIds(ids)
    }

    fun searchQuestionsBySubject(subject: String) {
        val results = repository.getQuestionsBySubjectAlias(subject)
        _uiState.value = _uiState.value.copy(searchResults = results)
    }

    fun loadJobQuestions(setName: String) {
        jobQuestionsJob?.cancel()
        jobQuestionsJob = viewModelScope.launch(kotlinx.coroutines.Dispatchers.Default) {
            val questions = repository.getQuestionsByAnyAlias(setName)
            _uiState.update { it.copy(
                searchResults = questions,
                currentJobSetName = setName,
                currentScreen = MainScreen.JOB_QUESTIONS
            )}
        }
    }

    fun loadQuestionsByMetadata(subject: String? = null, subcategory: String? = null, topic: String? = null) {
        viewModelScope.launch(kotlinx.coroutines.Dispatchers.IO) {
            val questions = repository.getQuestionsByMetadata(
                subject = subject,
                subcategory = subcategory,
                topic = topic
            ).take(200)
            
            // Fallback: if exact metadata match returns nothing, try alias matching
            val finalQuestions = if (questions.isEmpty() && subject != null) {
                repository.getQuestionsBySubjectAlias(subject)
            } else questions
            
            _uiState.update { it.copy(
                searchResults = finalQuestions,
                syllabusPath = listOfNotNull(subject, subcategory, topic)
            ) }
        }
    }

    // Load questions using full hierarchical path (subject/category/subcategory/topic)
    fun loadQuestionsByPath(path: List<String>) {
        viewModelScope.launch(kotlinx.coroutines.Dispatchers.Default) {
            val questions = repository.getQuestionsByPath(path).take(200)
            _uiState.update {
                it.copy(
                    searchResults = questions,
                    syllabusPath = path
                )
            }
        }
    }







    fun toggleSaveQuestion(questionId: String) {
        val current = _uiState.value.savedQuestionIds.toMutableSet()
        if (current.contains(questionId)) current.remove(questionId) else current.add(questionId)
        _uiState.value = _uiState.value.copy(savedQuestionIds = current)
        repository.saveSavedQuestionIds(current)
    }

    fun toggleSaveTopic(topicPath: String) {
        val current = _uiState.value.savedTopicPaths.toMutableSet()
        if (current.contains(topicPath)) current.remove(topicPath) else current.add(topicPath)
        _uiState.value = _uiState.value.copy(savedTopicPaths = current)
        repository.saveSavedTopicPaths(current)
    }

    fun toggleRememberQuestion(questionId: String) {
        var idsToSave: Set<String>? = null
        _uiState.update { state ->
            val currentIds = state.rememberedQuestionIds
            val newIds = if (currentIds.contains(questionId)) currentIds - questionId else currentIds + questionId
            idsToSave = newIds
            state.copy(rememberedQuestionIds = newIds)
        }
        idsToSave?.let { viewModelScope.launch(kotlinx.coroutines.Dispatchers.IO) { repository.saveRememberedQuestionIds(it) } }
    }

    fun toggleRememberTopic(topicPath: String) {
        var idsToSave: Set<String>? = null
        _uiState.update { state ->
            val currentPaths = state.rememberedTopicPaths
            val newPaths = if (currentPaths.contains(topicPath)) currentPaths - topicPath else currentPaths + topicPath
            idsToSave = newPaths
            state.copy(rememberedTopicPaths = newPaths)
        }
        idsToSave?.let { viewModelScope.launch(kotlinx.coroutines.Dispatchers.IO) { repository.saveRememberedTopicPaths(it) } }
    }

    fun toggleReadTopic(topicPath: String) {
        var idsToSave: Set<String>? = null
        var newlyRead = false
        _uiState.update { state ->
            val currentPaths = state.readTopicPaths
            newlyRead = !currentPaths.contains(topicPath)
            val newPaths = if (newlyRead) currentPaths + topicPath else currentPaths - topicPath
            idsToSave = newPaths
            state.copy(readTopicPaths = newPaths)
        }
        // Persist synchronously so rapid toggles can't write out-of-order snapshots
        // (this file is shared with toggleAjkerPoraCompletion / completePlanDay).
        idsToSave?.let { repository.saveReadTopicPaths(it) }
        // Record the reading so the smart calendar sees it.
        if (newlyRead) {
            val (minutes, startDate) = endReadingSession(topicPath)
            recordStudyActivity(
                type = "READING",
                label = topicPath,
                durationMinutes = minutes,
                sessionStartDate = startDate
            )
        }
        // Keep the smart plan + Ajker Pora suggestions in sync.
        // refreshRecommendedTopics() rebuilds the plan internally.
        refreshRecommendedTopics()
    }

    // ── Dated study activities (smart calendar) ──

    /**
     * Real reading-duration tracking. [startReadingSession] is called when the
     * user opens a topic (loadPdfLibrary); the elapsed wall-clock time is
     * captured when the topic is marked read and stored as [StudyActivity.durationMinutes]
     * instead of the old fixed 5-minute estimate.
     */
    private val readingSessionStarts = mutableMapOf<String, Long>()

    fun startReadingSession(topicPath: String) {
        val now = System.currentTimeMillis()
        // Prune stale sessions (opened but never marked read) so the map can't
        // grow unboundedly over the process lifetime.
        readingSessionStarts.entries.removeAll { now - it.value > 24L * 60 * 60 * 1000 }
        readingSessionStarts[topicPath] = now
    }

    /**
     * Ends a reading session for [topicPath] and returns the real minutes spent
     * (rounded up, min 1) plus the session-start date (yyyy-MM-dd) so a session
     * that crosses midnight is attributed to the day it started. Falls back to
     * the fixed estimate with a null date if no session was started (e.g.
     * marked read from a deep link).
     */
    private fun endReadingSession(topicPath: String): Pair<Int, String?> {
        val start = readingSessionStarts.remove(topicPath)
            ?: return READING_MINUTES_PER_ITEM to null
        val elapsedMinutes = ((System.currentTimeMillis() - start) / 60000).toInt().coerceAtLeast(1)
        val startDate = SimpleDateFormat("yyyy-MM-dd", Locale.getDefault()).format(Date(start))
        return elapsedMinutes to startDate
    }

    /**
     * Append a dated activity to the smart-calendar feed and persist it offline.
     * Used for syllabus/note reading and abandoned practice sessions that never
     * produce a full QuizResult.
     */
    private fun recordStudyActivity(
        type: String,
        label: String,
        count: Int = 0,
        durationMinutes: Int = 0,
        sessionStartDate: String? = null
    ) {
        // Date the record by the reading-session start when known, so a session
        // crossing midnight lands on the day the user actually read.
        val date = if (sessionStartDate != null)
            "$sessionStartDate " + SimpleDateFormat("HH:mm", Locale.getDefault()).format(Date())
        else
            SimpleDateFormat("yyyy-MM-dd HH:mm", Locale.getDefault()).format(Date())
        val activity = StudyActivity(
            date = date,
            type = type,
            label = label,
            count = count,
            durationMinutes = durationMinutes
        )
        viewModelScope.launch(kotlinx.coroutines.Dispatchers.IO) {
            repository.recordStudyActivity(activity)
        }
        _uiState.update { it.copy(studyActivities = it.studyActivities + activity) }
    }

    /**
     * Called when the user abandons an in-progress practice/quick-sprint session
     * (exit without finishing) — records the questions they did answer so the
     * smart calendar still reflects the practice.
     */
    fun recordAbandonedSession() {
        val state = _uiState.value
        if (state.questions.isEmpty()) return
        val answered = state.currentSelectedAnswers.size
        if (answered <= 0) return
        val type = if (state.examMode == "Quick Sprint") "SPRINT" else "PRACTICE"
        recordStudyActivity(type = type, label = state.selectedSubject ?: "Mixed", count = answered)
    }

    fun markQuestionAsRead(questionId: String) {
        var idsToSave: Set<String>? = null
        var newlyRead = false
        _uiState.update { state ->
            val currentIds = state.readQuestionIds
            if (!currentIds.contains(questionId)) {
                val newIds = currentIds + questionId
                idsToSave = newIds
                newlyRead = true
                state.copy(readQuestionIds = newIds)
            } else {
                state
            }
        }
        idsToSave?.let { persistReadQuestionIdsLatest() }
        onQuestionRead(newlyRead, questionId)
    }

    private val readPersistScope = kotlinx.coroutines.CoroutineScope(
        kotlinx.coroutines.SupervisorJob() + kotlinx.coroutines.Dispatchers.IO
    )

    private fun persistReadQuestionIdsLatest() {
        readPersistScope.launch {
            repository.saveReadQuestionIds(_uiState.value.readQuestionIds)
        }
    }

    fun toggleReadQuestion(questionId: String) {
        var idsToSave: Set<String>? = null
        var newlyRead = false
        _uiState.update { state ->
            val currentIds = state.readQuestionIds
            val adding = !currentIds.contains(questionId)
            newlyRead = adding
            val newIds = if (adding) currentIds + questionId else currentIds - questionId
            idsToSave = newIds
            state.copy(readQuestionIds = newIds)
        }
        idsToSave?.let { persistReadQuestionIdsLatest() }
        onQuestionRead(newlyRead, questionId)
    }

    /**
     * Called after a question's read state changes. Keeps the smart calendar
     * and the study planner live with syllabus question-reading:
     *  - Tracks the read on TODAY'S dated log (persisted), so the calendar can
     *    show the exact per-day "questions read" count — no batching.
     *  - Auto-completes the topic when ALL its questions are read: marks the
     *    topic read (planner + syllabus show it done), records a full READING
     *    activity with the real session duration, and refreshes the plan.
     * Only applies while actually reading in the Learning screen (a single
     * topic view) — the question bank browse view never auto-completes.
     */
    private fun onQuestionRead(newlyRead: Boolean, questionId: String) {
        val state = _uiState.value

        // 1. Dated log: record/unrecord today's read count (persisted) — applies
        // to every reading surface (Learning screen AND question bank browse),
        // so the calendar's per-day "questions read" is complete. Reads are
        // attributed to the topic being studied (Learning screen) so the plan's
        // daily counter only counts questions read from that day's topics;
        // question-bank browse reads (no single topic) land in the unknown
        // bucket and count only in the global "questions read" totals.
        val today = SimpleDateFormat("yyyy-MM-dd", Locale.getDefault()).format(Date())
        val readTopicKey = if (state.currentScreen == MainScreen.LEARNING && state.syllabusPath.isNotEmpty()) {
            state.syllabusPath.joinToString(" > ")
        } else {
            isr.offlineproject.bcsguru.repository.QuestionRepository.UNKNOWN_READ_TOPIC
        }
        if (newlyRead) {
            val dayCount = repository.recordQuestionRead(today, readTopicKey, questionId)
            _uiState.update {
                it.copy(readQuestionCountByDate = it.readQuestionCountByDate + (today to dayCount))
            }
            upsertDailyQuestionReadActivity(today, dayCount)
        } else {
            repository.removeQuestionRead(today, readTopicKey, questionId)
            val remaining = repository.getReadQuestionCountByDate()[today] ?: 0
            _uiState.update {
                val map = it.readQuestionCountByDate.toMutableMap()
                if (remaining <= 0) map.remove(today) else map[today] = remaining
                it.copy(readQuestionCountByDate = map)
            }
            upsertDailyQuestionReadActivity(today, remaining)
        }
        // The planner's solved/target counter (and the question-target streak)
        // include today's reads — recompute now so it climbs live while reading.
        updateTodayQuestionProgress()

        // 2. Auto-complete the topic once every one of its questions is read —
        // only in the Learning screen (a single-topic view); the question bank
        // browse view never auto-completes topics it doesn't own.
        if (state.currentScreen != MainScreen.LEARNING) return
        val topicKey = state.syllabusPath.joinToString(" > ")
        if (topicKey.isBlank()) return

        val questions = state.currentTopicQuestions
        val allRead = questions.isNotEmpty() && questions.all { state.readQuestionIds.contains(it.id) }
        if (allRead &&
            !state.readTopicPaths.contains(topicKey) &&
            !state.completedSyllabusPaths.contains(topicKey)
        ) {
            val updatedRead = state.readTopicPaths + topicKey
            _uiState.update { st -> st.copy(readTopicPaths = updatedRead) }
            repository.saveReadTopicPaths(updatedRead)
            val (minutes, startDate) = endReadingSession(topicKey)
            recordStudyActivity(
                type = "READING",
                label = topicKey,
                count = questions.size,
                durationMinutes = minutes,
                sessionStartDate = startDate
            )
            refreshRecommendedTopics()
        }
    }

    /**
     * Keep exactly ONE dated "questions read" activity per day (type
     * QUESTION_READ) whose count mirrors the dated read log — so the
     * preparation tracker's per-day activity feed and the reading streak see
     * question reading, not just the heatmap/week-card. count 0 removes it.
     */
    private fun upsertDailyQuestionReadActivity(today: String, count: Int) {
        val label = "QUESTION_READ|$today"
        val activity = isr.offlineproject.bcsguru.model.StudyActivity(
            date = "$today " + SimpleDateFormat("HH:mm", Locale.getDefault()).format(Date()),
            type = "QUESTION_READ",
            label = label,
            count = count.coerceAtLeast(0)
        )
        _uiState.update { st ->
            val filtered = st.studyActivities.filterNot { it.label == label }
            st.copy(studyActivities = if (activity.count > 0) filtered + activity else filtered)
        }
        repository.upsertStudyActivity(activity)
    }

    fun toggleQuestionReadStatus(questionId: String) {
        toggleReadQuestion(questionId) // Call the exact same logic
    }

    fun markQuestionGroupAsRead(primaryId: String, allIds: List<String>) {
        if (allIds.size <= 1) {
            markQuestionAsRead(primaryId)
            return
        }
        var idsToSave: Set<String>? = null
        var newlyRead = false
        _uiState.update { state ->
            val currentIds = state.readQuestionIds
            val toAdd = allIds.filterNot { currentIds.contains(it) }
            if (toAdd.isNotEmpty()) {
                val newIds = currentIds + toAdd
                idsToSave = newIds
                newlyRead = !currentIds.contains(primaryId) || toAdd.isNotEmpty()
                state.copy(readQuestionIds = newIds)
            } else {
                state
            }
        }
        idsToSave?.let { persistReadQuestionIdsLatest() }
        onQuestionRead(newlyRead, primaryId)
    }

    fun toggleQuestionGroupReadStatus(primaryId: String, allIds: List<String>) {
        if (allIds.size <= 1) {
            toggleReadQuestion(primaryId)
            return
        }
        var idsToSave: Set<String>? = null
        var newlyRead = false
        _uiState.update { state ->
            val currentIds = state.readQuestionIds
            val adding = !allIds.all { currentIds.contains(it) }
            newlyRead = adding
            val newIds = if (adding) currentIds + allIds else currentIds - allIds.toSet()
            idsToSave = newIds
            state.copy(readQuestionIds = newIds)
        }
        idsToSave?.let { persistReadQuestionIdsLatest() }
        onQuestionRead(newlyRead, primaryId)
    }

    fun setMcqFilterMode(mode: McqFilterMode) {
        _uiState.update { it.copy(mcqFilterMode = mode) }
    }

    fun toggleSmartDuplicateFilter() {
        val next = !_uiState.value.smartDuplicateFilter
        _uiState.update { it.copy(smartDuplicateFilter = next) }
        try {
            repository.getContext()
                .getSharedPreferences("bcs_guru_prefs", android.content.Context.MODE_PRIVATE)
                .edit()
                .putBoolean("smart_duplicate_filter", next)
                .apply()
        } catch (_: Exception) {}
    }

    val jobCategories = listOf("বিসিএস", "প্রাইমারি", "এনটিআরসিএ", "জব সলিউশন")

    fun uploadQuestionsFromCsv(
        inputStream: InputStream, 
        category: String? = null, 
        examName: String? = null,
        examDate: String? = null
    ) {
        val newQuestions = isr.offlineproject.bcsguru.utils.CSVParser.parseQuestions(inputStream)
        if (newQuestions.isNotEmpty()) {
            val categorizedQuestions = newQuestions.map { 
                it.copy(
                    category = category ?: it.category, 
                    examName = examName ?: it.examName,
                    examDate = examDate ?: it.examDate,
                    subcategory = examName ?: it.subcategory // Keeping for compatibility
                ) 
            }
            repository.addQuestions(categorizedQuestions)
        }
    }

    fun uploadQuestionsForTopic(
        inputStream: InputStream,
        subject: String,
        subcategory: String,
        topic: String
    ) {
        val newQuestions = isr.offlineproject.bcsguru.utils.CSVParser.parseQuestions(inputStream)
        android.util.Log.d("QuestionUpload", "Parsed ${newQuestions.size} questions")
        if (newQuestions.isNotEmpty()) {
            // Strip number prefixes like "১. ", "২. " from subject
            val cleanSubject = subject.replace(Regex("^[০-৯0-9]+\\.\\s*"), "")
            
            val categorizedQuestions = newQuestions.map { 
                it.copy(
                    subject = cleanSubject,
                    subcategory = subcategory,
                    topic = topic,
                    category = cleanSubject, // Standardizing for subject-based searches
                    examName = topic // Question set named after topic
                ) 
            }
            android.util.Log.d("QuestionUpload", "Uploading questions - subject: '$cleanSubject', subcategory: '$subcategory', topic: '$topic'")
            android.util.Log.d("QuestionUpload", "First question: ${categorizedQuestions.first()}")
            repository.addQuestions(categorizedQuestions)
            
            // Auto-register topic in syllabus
            val path = listOfNotNull(subject, subcategory.takeIf { it.isNotBlank() }, topic)
            android.util.Log.d("QuestionUpload", "Auto-registering path: $path")
            addCustomTopic(path)
        }
    }

    /**
     * Systematically saves a manually entered MCQ question into `user_questions`
     * (via [QuestionRepository.addQuestions]), registers any custom syllabus path,
     * and refreshes question bank sets and stats so it appears immediately.
     */
    fun addManualUserQuestion(
        question: Question,
        syllabusPath: List<String>? = null
    ) {
        viewModelScope.launch(kotlinx.coroutines.Dispatchers.IO) {
            repository.addQuestions(listOf(question))
            val updatedJobSolutions = repository.getJobSolutionExams()
            val updatedPrimary = repository.getPrimaryExams()
            val updatedNtrca = repository.getNtrcaExams()
            val updatedBcs = repository.getDistinctExamsForCategory("BCS")
            val activeJobCat = _uiState.value.selectedJobCategory
            val updatedJobSets = if (activeJobCat != null) {
                if (activeJobCat == "বিসিএস") updatedBcs else getExamSetsForCategory(activeJobCat)
            } else {
                _uiState.value.jobSets
            }
            kotlinx.coroutines.withContext(kotlinx.coroutines.Dispatchers.Main) {
                if (!syllabusPath.isNullOrEmpty()) {
                    addCustomTopic(syllabusPath)
                }
                _uiState.update {
                    it.copy(
                        dbStats = it.dbStats.copy(totalQuestions = it.dbStats.totalQuestions + 1),
                        jobSolutionExams = updatedJobSolutions,
                        primaryExams = updatedPrimary,
                        ntrcaExams = updatedNtrca,
                        bcsExams = updatedBcs,
                        jobSets = updatedJobSets,
                        refreshVersion = it.refreshVersion + 1
                    )
                }
            }
        }
    }

    fun uploadDailyDoses(inputStream: InputStream, type: isr.offlineproject.bcsguru.model.DoseType) {
        val newDoses = isr.offlineproject.bcsguru.utils.CSVParser.parseDailyDoses(inputStream, type)
        if (newDoses.isNotEmpty()) {
            dailyDoseRepository.addDailyDoses(newDoses)
            loadDailyDoses()
        }
    }




    
    fun getSavedQuestions(): List<Question> {
        val savedIds = _uiState.value.savedQuestionIds
        if (savedIds.isEmpty()) return emptyList()
        return repository.getQuestionsByIds(savedIds)
    }

    fun getExamSetsForCategory(category: String): List<String> {
        return repository.getExamSetsForCategory(category)
    }

    fun getTopicsForSubcategory(subcategory: String): List<String> {
        return repository.getTopicsForSubcategory(subcategory)
    }

    fun getQuestionCountsForSets(setNames: List<String>): Map<String, Int> {
        return repository.getQuestionCountsForSets(setNames)
    }

    // Generic Syllabus Traversal
    fun getSyllabusNodeByPath(path: List<String>): List<SyllabusNode> {
        var currentNodes = _uiState.value.syllabusTree
        if (path.isEmpty()) return currentNodes
        
        for (i in path.indices) {
            val title = path[i]
            val cleanTitle = repository.stripNumberPrefix(title)
            // Use strict matching with stripNumberPrefix for comparison
            val node = currentNodes.find { repository.stripNumberPrefix(it.title) == cleanTitle }
            if (node == null) return emptyList()
            if (i == path.size - 1) return node.children ?: emptyList()
            currentNodes = node.children ?: return emptyList()
        }
        return emptyList()
    }


    fun isLeafTopic(path: List<String>): Boolean {
        var currentNodes = _uiState.value.syllabusTree
        for (i in path.indices) {
            val title = path[i]
            val node = currentNodes.find { it.title.contains(title) || title.contains(it.title) } ?: return false
            if (i == path.size - 1) return node.isTopic || node.children.isNullOrEmpty()
            currentNodes = node.children ?: return false
        }
        return false
    }

    fun setSyllabusPath(path: List<String>) {
        _uiState.value = _uiState.value.copy(syllabusPath = path)
    }

    // --- Statistics & Analytics ---

    fun getTodayPracticedCount(): Int {
        val sdf = java.text.SimpleDateFormat("yyyy-MM-dd", java.util.Locale.getDefault())
        val today = sdf.format(java.util.Date())
        return _uiState.value.examHistory
            .filter { it.date.startsWith(today) }
            .sumOf { it.total }
    }

    fun getStreak(): Int {
        val history = _uiState.value.examHistory
        if (history.isEmpty()) return 0
        
        val dates = history.map { it.date.split(" ")[0] }.distinct().sortedDescending()
        val sdf = java.text.SimpleDateFormat("yyyy-MM-dd", java.util.Locale.getDefault())
        val today = sdf.format(java.util.Date())
        val calendar = java.util.Calendar.getInstance()
        calendar.add(java.util.Calendar.DAY_OF_YEAR, -1)
        val yesterday = sdf.format(calendar.time)

        if (dates[0] != today && dates[0] != yesterday) return 0

        var streak = 0
        var currentCheckCalendar = java.util.Calendar.getInstance()
        if (dates[0] == yesterday) {
            // Streak alive through yesterday (user hasn't studied today yet):
            // count yesterday itself, then walk backwards from the day before.
            currentCheckCalendar.add(java.util.Calendar.DAY_OF_YEAR, -1)
            streak = 1
        }
        
        val dateSet = dates.toSet()
        while (dateSet.contains(sdf.format(currentCheckCalendar.time))) {
            streak++
            currentCheckCalendar.add(java.util.Calendar.DAY_OF_YEAR, -1)
        }
        return streak
    }

    companion object {
        /** Rough estimate: a topic/syllabus item read takes about 5 minutes. */
        const val READING_MINUTES_PER_ITEM = 5
    }

    /**
     * Reading streak: consecutive days (ending today or yesterday) with at least
     * one READING activity in the dated study-activity feed. Mirrors [getStreak]
     * but uses the activity feed instead of exam history.
     */
    fun getReadingStreak(): Int {
        // Topic reading AND question reading both count as reading days — a day
        // spent only on smart-study questions still keeps the streak alive.
        val dates = _uiState.value.studyActivities
            .filter { it.type == "READING" || it.type == "QUESTION_READ" }
            .map { it.date.split(" ")[0] }
            .distinct()
            .sortedDescending()
        if (dates.isEmpty()) return 0

        val sdf = SimpleDateFormat("yyyy-MM-dd", Locale.getDefault())
        val today = sdf.format(Date())
        val yesterdayCal = Calendar.getInstance().apply { add(Calendar.DAY_OF_YEAR, -1) }
        val yesterday = sdf.format(yesterdayCal.time)

        if (dates[0] != today && dates[0] != yesterday) return 0

        var streak = 0
        var currentCheckCalendar = Calendar.getInstance()
        if (dates[0] == yesterday) {
            // Streak alive through yesterday (user hasn't read today yet):
            // count yesterday itself, then walk backwards from the day before.
            currentCheckCalendar.add(Calendar.DAY_OF_YEAR, -1)
            streak = 1
        }
        val dateSet = dates.toSet()
        while (dateSet.contains(sdf.format(currentCheckCalendar.time))) {
            streak++
            currentCheckCalendar.add(Calendar.DAY_OF_YEAR, -1)
        }
        return streak
    }

    /**
     * Reading minutes today, derived from READING activities in the
     * study-activity feed. Sessions tracked in real time store their actual
     * [StudyActivity.durationMinutes]; legacy records without a duration fall
     * back to ~[READING_MINUTES_PER_ITEM] minutes per item marked read.
     */
    fun getTodayReadingMinutes(): Int {
        val today = SimpleDateFormat("yyyy-MM-dd", Locale.getDefault()).format(Date())
        val todayReads = _uiState.value.studyActivities.filter {
            it.type == "READING" && it.date.startsWith(today)
        }
        if (todayReads.isEmpty()) return 0
        val real = todayReads.sumOf { it.durationMinutes }
        val legacy = todayReads.count { it.durationMinutes <= 0 } * READING_MINUTES_PER_ITEM
        return real + legacy
    }

    fun getOverallAccuracy(): Int {
        val history = _uiState.value.examHistory
        if (history.isEmpty()) return 0
        val totalCorrect = history.sumOf { it.score }
        val totalQuestions = history.sumOf { it.total }
        if (totalQuestions == 0) return 0
        return ((totalCorrect.toFloat() / totalQuestions) * 100).toInt()
    }

    fun getSubjectStats(): Map<String, Pair<Double, Int>> {
        val history = _uiState.value.examHistory
        return history.groupBy { it.subject }.mapValues { (_, results) ->
            val correct = results.sumOf { it.score }
            val total = results.sumOf { it.total }
            correct to total
        }
    }

    fun getModeStats(): Map<String, Int> {
        val history = _uiState.value.examHistory
        if (history.isEmpty()) return emptyMap()
        return history.groupingBy { it.mode }.eachCount()
    }

    fun getQuestionCoverage(): Pair<Int, Int> {
        val totalCount = repository.getTotalQuestionCount()
        val practicedIds = _uiState.value.examHistory.flatMap { it.correctIds + it.wrongIds }.toSet()
        return practicedIds.size to totalCount
    }

    fun getStrengthAndWeakness(): Pair<String?, String?> {
        val stats = getSubjectStats()
        if (stats.isEmpty()) return null to null
        
        val accuracies = stats.map { (subject, data) ->
            subject to (if (data.second > 0) (data.first / data.second) else 0.0)
        }
        
        val strongest = accuracies.maxByOrNull { it.second }?.first
        val weakest = accuracies.minByOrNull { it.second }?.first
        
        return strongest to weakest
    }

    fun getPerformanceTrend(): List<Double> {
        val history = _uiState.value.examHistory
        return history.takeLast(10).map { 
            if (it.total > 0) (it.score / it.total) * 100 else 0.0 
        }
    }

    fun getAverageTimePerQuestion(): Int {
        val history = _uiState.value.examHistory
        if (history.isEmpty()) return 0
        var totalSeconds: Long = 0
        var totalQuestions: Long = 0
        history.forEach {
            totalSeconds += it.timeTakenMillis / 1000
            totalQuestions += it.total
        }
        return if (totalQuestions > 0) (totalSeconds / totalQuestions).toInt() else 0
    }

    fun getBestScore(): Double {
        return _uiState.value.examHistory.maxOfOrNull { it.score } ?: 0.0
    }

    fun refreshStatistics() {
        viewModelScope.launch(kotlinx.coroutines.Dispatchers.Default) {
            val history = _uiState.value.examHistory
            if (repository.getTotalQuestionCount() == 0 && history.isEmpty()) {
                if (_uiState.value.questions.isEmpty() && _uiState.value.isDatabaseLoading) {
                     return@launch
                 }
            }

            // STEP 1: Fast dashboard stats (Quickly visible)
            val totalCorrect = history.sumOf { it.score }
            val totalQuestions = history.sumOf { it.total }
            val accuracy = if (totalQuestions > 0) ((totalCorrect.toFloat() / totalQuestions) * 100).toInt() else 0
            
            val streakVal = calculateStreakInternal(history)
            val best = history.maxOfOrNull { it.score } ?: 0.0
            
            val trend = history.takeLast(10).map { 
                if (it.total > 0) (it.score / it.total) * 100 else 0.0 
            }

            var totalSec: Long = 0
            var tQs: Long = 0
            history.forEach {
                totalSec += it.timeTakenMillis / 1000
                tQs += it.total
            }
            val avgTime = if (tQs > 0) (totalSec / tQs).toInt() else 0

            // New: Calculate dashboard extras here
            val levelInfo = calculateStudentLevelInternal()
            val weeklyActivity = calculateWeeklyActivityInternal(history)
            val thresholds = getLevelThresholds() // Static list, cheap

            // Update UIState with cached stats for HomeScreen speed
            val sdf = java.text.SimpleDateFormat("yyyy-MM-dd", java.util.Locale.getDefault())
            val today = sdf.format(java.util.Date())
            val todayCount = history.filter { it.date.startsWith(today) }.sumOf { it.total }
            
            val avgScore = if (history.isNotEmpty()) history.map { (it.score.toFloat() / it.total) * 100 }.average().toInt() else 0
            val todayTopics = getTodaysStudyTopics()

            _uiState.update { it.copy(
                cachedAccuracy = accuracy,
                cachedStreak = streakVal,
                cachedTodayPracticedCount = todayCount,
                cachedAvgScore = avgScore,
                todaysStudyTopics = todayTopics,
                studentLevel = levelInfo
            )}
            // Keep the plan's daily question counter (extra-credit badge) live after exams.
            updateTodayQuestionProgress()

            val totalCount = repository.getTotalQuestionCount()
            // Emit dashboard stats first
            val dashboardOnly = StatisticsData(
                overallAccuracy = accuracy,
                subjectStats = emptyList(),
                weakAreas = emptyList(),
                questionCoverage = 0 to totalCount,
                performanceTrend = trend,
                averageTime = avgTime,
                streak = streakVal,
                bestScore = best,
                isAnalysisComplete = false,
                levelInfo = levelInfo,
                weeklyActivity = weeklyActivity,
                levelThresholds = thresholds
            )
            _statisticsState.value = dashboardOnly

            // STEP 2: Analytical stats (Heavier)
            // Optimization: Create practiced set once
            val practicedIds = history.flatMap { it.correctIds + it.wrongIds }.toSet()
            val coverage = practicedIds.size to totalCount

            val subStats = history.groupBy { it.subject }.map { (subject, results) ->
                val correct = results.sumOf { it.score }
                val total = results.sumOf { it.total }
                val acc = if (total > 0) (correct / total) else 0.0
                SubjectStat(subject ?: "Unknown", correct, total, acc)
            }.sortedByDescending { it.accuracy }

            val wrongIds = history.flatMap { it.wrongIds }
            // Build a targeted map of just the wrong questions (not all 44k)
            val wrongQMap = if (wrongIds.isNotEmpty()) {
                repository.getQuestionsByIds(wrongIds.distinct()).associateBy { it.id }
            } else emptyMap()
            val weakAreas = calculateWeakAreasInternal(wrongIds, wrongQMap)

            // Emit final complete state
            _statisticsState.value = dashboardOnly.copy(
                subjectStats = subStats,
                weakAreas = weakAreas,
                questionCoverage = coverage,
                isAnalysisComplete = true
            )
        }
    }

    private fun calculateWeakAreasInternal(wrongIds: List<String>, qMap: Map<String, Question>): List<WeakAreaInfo> {
        // Collect error counts and sample info in one pass to avoid O(N) find inside map
        data class TopicMeta(val subject: String, var count: Int, var importance: String?)
        val topicMap = mutableMapOf<String, TopicMeta>()
        
        wrongIds.forEach { id ->
            val q = qMap[id]
            if (q != null) {
                val topic = q.topic ?: q.subject ?: "Unknown"
                val meta = topicMap.getOrPut(topic) { 
                    TopicMeta(q.subject ?: "Unknown", 0, q.importance) 
                }
                meta.count++
            }
        }

        return topicMap.map { (topic, meta) ->
            val importanceMult = when(meta.importance?.lowercase()) {
                "high" -> 1.5
                "low" -> 0.8
                else -> 1.0
            }
            val score = meta.count * importanceMult
            val label = when { score >= 8 -> "High"; score >= 4 -> "Medium"; else -> "Low" }
            WeakAreaInfo(topic, meta.subject, meta.count, score, label)
        }.sortedByDescending { it.priorityScore }
    }

    private fun calculateStreakInternal(history: List<QuizResult>): Int {
        if (history.isEmpty()) return 0
        val dates = history.map { it.date.split(" ")[0] }.distinct().sortedDescending()
        val sdf = SimpleDateFormat("yyyy-MM-dd", Locale.getDefault())
        val today = sdf.format(Date())
        val calendar = Calendar.getInstance()
        val yesterday = sdf.format(calendar.apply { add(Calendar.DAY_OF_YEAR, -1) }.time)
        
        if (dates[0] != today && dates[0] != yesterday) return 0
        
        var streak = 0
        val checkCal = Calendar.getInstance()
        if (dates[0] == yesterday) checkCal.add(Calendar.DAY_OF_YEAR, -1)
        
        val dateSet = dates.toSet()
        while (dateSet.contains(sdf.format(checkCal.time))) {
            streak++
            checkCal.add(Calendar.DAY_OF_YEAR, -1)
        }
        return streak
    }

    // Moved to background in refreshStatistics
    private fun calculateWeeklyActivityInternal(history: List<QuizResult>): List<Int> {
        val activity = MutableList(7) { 0 }
        if (history.isEmpty()) return activity

        // Optimized: Parse date once per result if needed, but string operations are fast enough for 7 days check
        val sdf = SimpleDateFormat("yyyy-MM-dd", Locale.getDefault())
        val today = Calendar.getInstance()
        
        // Pre-calculate target strings for last 7 days to avoid repeated Calendar ops
        val targetDates = (0..6).map { i ->
            val day = today.clone() as Calendar
            day.add(Calendar.DAY_OF_YEAR, -i)
            sdf.format(day.time)
        }

        val historyByDate = history.groupBy { if (it.date.length >= 10) it.date.substring(0, 10) else "" }
        
        for (i in 0..6) {
           val dateStr = targetDates[i]
           activity[6-i] = historyByDate[dateStr]?.sumOf { it.total } ?: 0
        }
        
        return activity
    }

    private fun calculateStudentLevelInternal(): Triple<String, Int, Float> {
         val points = _uiState.value.userProfile.xp.toInt()
         return when {
            points < 5000 -> Triple("Beginner", points, points / 5000f)
            points < 25000 -> Triple("Learner", points, (points - 5000) / 20000f)
            points < 75000 -> Triple("Scholar", points, (points - 25000) / 50000f)
            points < 150000 -> Triple("Master", points, (points - 75000) / 75000f)
            else -> Triple("Guru", points, 1f)
        }
    }

    fun getDetailedWeakAreas(): List<WeakAreaInfo> = _statisticsState.value?.weakAreas ?: emptyList()

    fun getTopWeakTopics(): List<Pair<String, Double>> = 
        getDetailedWeakAreas().take(3).map { it.topic to it.errorCount.toDouble() }

    fun getWeeklyActivity(): List<Int> {
        val history = _uiState.value.examHistory
        val activity = MutableList(7) { 0 }
        if (history.isEmpty()) return activity

        // Group by day of week (Mon=0, Sun=6 for simplicity in mapping or just last 7 days)
        // Let's do last 7 days relative to today
        val sdf = SimpleDateFormat("yyyy-MM-dd", Locale.getDefault())
        val today = Calendar.getInstance()
        
        for (i in 6 downTo 0) {
            val day = today.clone() as Calendar
            day.add(Calendar.DAY_OF_YEAR, -i)
            val dateStr = sdf.format(day.time)
            
            // This assumes QuizResult.date is "yyyy-MM-dd HH:mm" or similar that starts with the date
            val count = history.filter { it.date.startsWith(dateStr) }.sumOf { it.total }
            activity[6-i] = count
        }
        return activity
    }

    fun getStudentLevel(): Triple<String, Int, Float> {
        return _uiState.value.studentLevel
    }

    fun saveHomeScroll(position: Int, offset: Int = 0) {
        // Kept in memory for in-session back navigation. Relaunching the app starts from start.
        _uiState.update { it.copy(homeScrollPosition = position, homeScrollOffset = offset) }
    }

    /**
     * Current week's question progress, anchored to the WEEK (Sat → Fri) the
     * user is in — not a rolling "today-6" window. The old rolling window never
     * aligned with the chart's hardcoded শনি…শুক্র labels (they only matched on
     * Fridays) and the "today" bar was hardcoded to the last slot.
     */
    fun getWeeklyProgress(): WeeklyProgress {
        val history = _uiState.value.examHistory
        val sdf = SimpleDateFormat("yyyy-MM-dd", Locale.getDefault())
        val cal = Calendar.getInstance()
        // Walk back to the most recent Saturday (week start).
        while (cal.get(Calendar.DAY_OF_WEEK) != Calendar.SATURDAY) {
            cal.add(Calendar.DAY_OF_YEAR, -1)
        }
        val weekStart = cal.clone() as Calendar
        val today = sdf.format(Date())
        var todayIndex = 6
        val values = (0..6).map { i ->
            val day = sdf.format(weekStart.time)
            if (day == today) todayIndex = i
            val count = history.filter { it.date.startsWith(day) }.sumOf { it.total }
            weekStart.add(Calendar.DAY_OF_YEAR, 1)
            count
        }
        return WeeklyProgress(values, todayIndex)
    }

    /**
     * Distinct questions practiced today FROM today's plan topics (no duplicate
     * ids across exams). Delegates to the stored counter so the Advanced ring
     * and the Study Plan day rows always agree.
     */
    fun getPracticedQuestionsToday(): Int {
        return _uiState.value.todayQuestionProgress.practiced
    }

    /**
     * Distinct questions solved today (read ∪ practiced, no double count) from
     * today's plan topics — same value the planner's solved/target counter shows.
     */
    fun getTotalQuestionsSolvedToday(): Int {
        return _uiState.value.todayQuestionProgress.solved
    }

    fun getTodaysStudyTopics(): List<String> {
        return _uiState.value.recommendedTopics.map { it.subject }.distinct()
    }

    // ═════════════════════════════════════════════════
    //  LEADERBOARD ENGINE (600K+ simulated candidates)
    // ═════════════════════════════════════════════════

    /**
     * Returns the full national leaderboard (includes the user) with 600K+ entries.
     * Beginner users see ranks in the 500,000-600,000 range.
     * The result is sorted by XP descending with ranks assigned.
     */
    fun getNationalLeaderboard(): List<RankCandidate> {
        return isr.offlineproject.bcsguru.data.LeaderboardEngine.getNationalLeaderboard()
    }

    /**
     * Returns the level-based leaderboard — only bots at the same level as the user.
     * Typically 1-200 entries.
     */
    fun getLevelLeaderboard(): List<RankCandidate> {
        val profile = _uiState.value.userProfile
        return isr.offlineproject.bcsguru.data.LeaderboardEngine.getLevelLeaderboard(
            userXp = profile.xp.toInt(),
            userName = profile.name,
            userLevel = getStudentLevelString(profile.xp.toInt())
        )
    }

    fun getUserNationalRank(): Int {
        val myXp = _uiState.value.userProfile.xp.toInt()
        // Simulated national rank: starts at 500K, improves as XP grows
        return isr.offlineproject.bcsguru.data.LeaderboardEngine.getSimulatedNationalRank(myXp)
    }

    fun getUserStageRank(): Pair<String, Int> {
        val myXp = _uiState.value.userProfile.xp.toInt()
        val myLevel = getStudentLevelString(myXp)
        return isr.offlineproject.bcsguru.data.LeaderboardEngine.getLevelRank(myXp, myLevel)
    }

    /**
     * Returns rival bots — bots whose XP is close to the user's.
     * Each rival has a personality-driven message and may "notice" the user.
     */
    fun getRivals(): List<isr.offlineproject.bcsguru.data.LeaderboardEngine.BotProfile> {
        val myXp = _uiState.value.userProfile.xp.toInt()
        return isr.offlineproject.bcsguru.data.LeaderboardEngine.getRivals(myXp)
    }

    private fun getStudentLevelString(xp: Int): String = when {
        xp >= 150_000 -> "Guru"
        xp >= 75_000 -> "Master"
        xp >= 25_000 -> "Scholar"
        xp >= 5_000 -> "Learner"
        else -> "Beginner"
    }

    /**
     * Total candidates in the national leaderboard.
     */
    fun getTotalCandidates(): Int = isr.offlineproject.bcsguru.data.LeaderboardEngine.getTotalCandidates()

    /**
     * Checks if the user's national rank improved compared to their last visit.
     * Returns null on first visit (no previous rank), true if rank improved (lower number),
     * false if rank stayed same or worsened.
     * Stores the current rank for next comparison.
     */
    fun checkRankImprovement(): Boolean? {
        val currentRank = getUserNationalRank()
        val previousRank = repository.getPreviousNationalRank()
        repository.savePreviousNationalRank(currentRank)
        return if (previousRank < 0) null // first visit
        else currentRank < previousRank // lower rank number = better
    }

    /**
     * Level distribution across all candidates (for stats).
     */
    fun getLevelDistribution(): Map<String, Int> = isr.offlineproject.bcsguru.data.LeaderboardEngine.getLevelDistribution()

    fun getLevelThresholds(): List<LevelInfo> {
        return listOf(
            LevelInfo("Beginner", 0, 5000, "৫০০ এর কম প্রশ্ন সমাধান করেছেন। আপনার যাত্রা কেবল শুরু হলো।", "#94A3B8"),
            LevelInfo("Learner", 5000, 25000, "৫০০-২৫০০ প্রশ্ন সমাধান। আপনি এখন শিখছেন এবং আপনার ভিত্তি তৈরি হচ্ছে।", "#6366F1"),
            LevelInfo("Scholar", 25000, 75000, "২৫০০-৭৫০০ প্রশ্ন সমাধান। আপনি একজন সিরিয়াস পরীক্ষার্থী হিসেবে নিজেকে প্রমাণ করেছেন।", "#10B981"),
            LevelInfo("Master", 75000, 150000, "৭৫০০-১৫০০০ প্রশ্ন সমাধান। আপনি একজন টপ-লেভেল প্রতিযোগী, ক্যাডার হওয়ার পথে।", "#F59E0B"),
            LevelInfo("Guru", 150000, 500000, "১৫০০০+ প্রশ্ন সমাধান। আপনি সিলেবাসের ওপর পূর্ণ নিয়ন্ত্রণ অর্জন করেছেন। ক্যাডার হওয়া এখন সময়ের ব্যাপার।", "#E11D48")
        )
    }

    /**
     * XP challenge tasks — "real goals": every task is driven by live user
     * data (today's solved/read counts, the question streak, lifetime XP,
     * history, doses, accuracy) instead of static lists. Tasks carry a stable
     * [key], a one-time [rewardXp] payout and an [isMilestone] flag that fires
     * the confetti celebration overlay when crossed. Titles/descriptions are
     * localized against the app language.
     */
    fun getXpTasks(): List<XpTask> {
        val history = _uiState.value.examHistory
        val eng = _uiState.value.userSettings.language == "English"
        val currentXp = _uiState.value.userProfile.xp.toInt()
        val totalSolved = history.sumOf { it.total }
        val subjects = listOf("বাংলা ভাষা ও সাহিত্য", "English Language & Literature", "বাংলাদেশ বিষয়াবলী", "আন্তর্জাতিক বিষয়াবলী", "সাধারণ বিজ্ঞান", "কম্পিউটার ও তথ্যপ্রযুক্তি", "গাণিতিক যুক্তি", "মানসিক দক্ষতা", "ভূগোল (বাংলাদেশ ও বিশ্ব), পরিবেশ ও দুর্যোগ ব্যবস্থাপনা", "নৈতিকতা, মূল্যবোধ ও সুশাসন")

        // Per-subject solved counts — rebuilt only when the history list changes
        // so per-read-tap reward checks never scan the whole history repeatedly.
        // Keys are canonical subjects using the SAME fuzzy matching as the old
        // code (matchesMetadata strips "১. " prefixes & aliases), so stored
        // subject spellings never silently drop out of mastery tasks.
        if (subjectSolvedCacheSource !== history) {
            subjectSolvedCacheSource = history
            val map = mutableMapOf<String, Int>()
            history.forEach { r ->
                val key = subjects.firstOrNull { repository.matchesMetadata(r.subject, it) } ?: r.subject
                map[key] = (map[key] ?: 0) + r.total
            }
            subjectSolvedCache = map
        }
        val subjectSolved = subjectSolvedCache

        // 5-step difficulty ladder shown as a small chip on each task.
        fun tierFor(index: Int, size: Int): String =
            listOf("Beginner", "Intermediate", "Advanced", "Expert", "Master")[
                (index * 5 / size.coerceAtLeast(1)).coerceIn(0, 4)
            ]

        val tasks = mutableListOf<XpTask>()
        var id = 1

        // ── Daily goals — reset every day, driven by live today progress ──
        val today = SimpleDateFormat("yyyy-MM-dd", Locale.getDefault()).format(Date())
        val todaySolved = _uiState.value.todayQuestionProgress.solved
        val todayRead = _uiState.value.readQuestionCountByDate[today] ?: 0
        val dailyGoal = _uiState.value.todayQuestionProgress.target.takeIf { it > 0 }
            ?: _uiState.value.userSettings.dailyGoal
        // Keys carry the date so the reward pays out ONCE PER DAY (a fresh key
        // is minted every day; old ones simply stay in the claimed set).
        tasks.add(XpTask(
            id++, "DAILY_SOLVED_$today",
            if (eng) "Today's Question Goal" else "আজকের প্রশ্ন লক্ষ্য",
            if (eng) "Solve $dailyGoal questions today" else "আজ $dailyGoal টি প্রশ্ন সমাধান করুন",
            dailyGoal, todaySolved, "daily", rewardXp = 30
        ))
        tasks.add(XpTask(
            id++, "DAILY_READ_$today",
            if (eng) "Today's Reading Goal" else "আজকের পড়া লক্ষ্য",
            if (eng) "Read 30 questions today (Learning mode)" else "আজ ৩০টি প্রশ্ন পড়ুন (লার্নিং মোড)",
            30, todayRead, "daily", rewardXp = 20
        ))

        // ── Question-streak goals — real streak data. The streak system already
        //    celebrates its own milestones, so these pay XP without re-firing.
        val streak = _uiState.value.questionStreak
        listOf(7 to 50, 30 to 150, 60 to 300, 100 to 500).forEach { (days, reward) ->
            tasks.add(XpTask(
                id++, "STREAK_$days",
                if (eng) "$days-day question streak" else "$days দিনের প্রশ্ন স্ট্রিক",
                if (eng) "Meet your daily question target $days days in a row"
                else "টানা $days দিন দৈনিক প্রশ্ন লক্ষ্য পূরণ করুন",
                days, streak, "streak", rewardXp = reward
            ))
        }

        // ── Lifetime XP milestones — tiered, on the user's actual XP ──
        val xpSteps = listOf(100, 500, 1000, 2500, 5000, 10000, 25000, 50000, 100000, 200000, 350000, 500000)
        xpSteps.forEachIndexed { i, step ->
            tasks.add(XpTask(
                id++, "XP_$step",
                if (eng) "XP Master Lv.${i + 1}" else "এক্সপি মাস্টার Lv.${i + 1}",
                if (eng) "Earn $step total XP" else "মোট $step এক্সপি অর্জন করুন",
                step, currentXp, "xp",
                rewardXp = (step / 10).coerceIn(10, 1000),
                isMilestone = (i + 1) % 3 == 0,
                tier = tierFor(i, xpSteps.size)
            ))
        }

        // ── Global question milestones ──
        val globalSteps = listOf(10, 50, 100, 250, 500, 1000, 2500, 5000, 10000, 20000)
        globalSteps.forEachIndexed { i, step ->
            tasks.add(XpTask(
                id++, "GLOBAL_$step",
                if (eng) "Question Explorer" else "প্রশ্ন এক্সপ্লোরার",
                if (eng) "Solve $step questions total" else "মোট $step টি প্রশ্ন সমাধান করুন",
                step, totalSolved, "global",
                rewardXp = (step / 2).coerceIn(5, 500),
                isMilestone = i >= globalSteps.size - 3,
                tier = tierFor(i, globalSteps.size)
            ))
        }

        // ── Subject mastery (2 tiers per subject) ──
        val subjectSteps = listOf(50 to 50, 500 to 200)
        subjects.forEach { subject ->
            val solved = subjectSolved[subject] ?: 0
            subjectSteps.forEachIndexed { i, (step, reward) ->
                tasks.add(XpTask(
                    id++, "SUBJ_${subject}_$step",
                    if (eng) "$subject Master" else "$subject দক্ষতা",
                    if (eng) "Solve $step questions in $subject" else "$subject-এ $step টি প্রশ্ন সমাধান করুন",
                    step, solved, "subject",
                    rewardXp = reward,
                    isMilestone = i == subjectSteps.size - 1,
                    tier = if (i == 0) "Beginner" else "Expert"
                ))
            }
        }

        // ── Score milestones ──
        val maxScoreInOneGo = history.map { it.score }.maxOrNull()?.toInt() ?: 0
        val scoreSteps = listOf(10, 20, 30, 50, 75, 100, 150, 200)
        scoreSteps.forEachIndexed { i, step ->
            tasks.add(XpTask(
                id++, "SCORE_$step",
                if (eng) "Score Master" else "স্কোর মাস্টার",
                if (eng) "Score $step marks in one exam" else "একটি পরীক্ষায় $step মার্কস স্কোর করুন",
                step, maxScoreInOneGo, "score",
                rewardXp = step * 2,
                isMilestone = step >= 100,
                tier = tierFor(i, scoreSteps.size)
            ))
        }

        // ── Exam sessions ──
        val totalExams = history.size
        val examSteps = listOf(5, 10, 25, 50, 100, 200, 500)
        examSteps.forEachIndexed { i, step ->
            tasks.add(XpTask(
                id++, "EXAM_$step",
                if (eng) "Exam Veteran" else "পরীক্ষা ভেটেরান",
                if (eng) "Complete $step exam sessions" else "$step টি পরীক্ষা সম্পন্ন করুন",
                step, totalExams, "exam",
                rewardXp = step * 5,
                isMilestone = step >= 100,
                tier = tierFor(i, examSteps.size)
            ))
        }

        // ── Daily doses ──
        val doseSteps = listOf(5, 10, 20, 30, 50, 100, 200)
        val completedDoses = _uiState.value.completedDoseIds.size
        doseSteps.forEachIndexed { i, step ->
            tasks.add(XpTask(
                id++, "DOSE_$step",
                if (eng) "Dose Master" else "ডোজ মাস্টার",
                if (eng) "Complete $step daily doses" else "$step টি ডেইলি ডোজ সম্পন্ন করুন",
                step, completedDoses, "dose",
                rewardXp = step * 4,
                isMilestone = step >= 100,
                tier = tierFor(i, doseSteps.size)
            ))
        }

        // ── Accuracy milestones ──
        val accuracy = getOverallAccuracy()
        val accuracySteps = listOf(50, 55, 60, 65, 70, 75, 80, 85)
        accuracySteps.forEachIndexed { i, step ->
            tasks.add(XpTask(
                id++, "ACC_$step",
                if (eng) "Accuracy Champion" else "নির্ভুলতা চ্যাম্পিয়ন",
                if (eng) "Reach $step% overall accuracy" else "সামগ্রিক $step% নির্ভুলতা অর্জন করুন",
                step, accuracy, "accuracy",
                rewardXp = step / 2,
                isMilestone = step >= 70,
                tier = tierFor(i, accuracySteps.size)
            ))
        }

        return tasks.sortedBy { it.id }
    }

    /**
     * XP challenge rewards — real goals with real payouts. Every task whose
     * target is now reached and that was never claimed before (persisted keys)
     * pays out its reward XP exactly once; milestone tasks (⭐) additionally
     * fire the confetti milestone overlay, without ever overriding a fresh
     * plan-day / question-streak celebration. Idempotent — safe to run at
     * startup, after exams, after dose toggles and on every daily-progress
     * update.
     */
    fun checkXpTaskRewards() {
        val tasks = getXpTasks()
        if (tasks.isEmpty()) return
        var changed = false
        var celebration: isr.offlineproject.bcsguru.model.MilestoneCelebration? = null
        _uiState.update { state ->
            val claimed = state.userSettings.completedXpTaskKeys
            val newly = tasks.filter { it.current >= it.target && it.key !in claimed }
            if (newly.isEmpty()) return@update state
            changed = true
            val totalReward = newly.sumOf { it.rewardXp }
            val milestone = newly.firstOrNull { it.isMilestone }
            val newProfile = state.userProfile.copy(xp = state.userProfile.xp + totalReward)
            val newSettings = state.userSettings.copy(completedXpTaskKeys = claimed + newly.map { it.key })
            if (milestone != null && state.milestoneCelebration == null) {
                celebration = isr.offlineproject.bcsguru.model.MilestoneCelebration(
                    type = isr.offlineproject.bcsguru.model.MilestoneType.XP_TASK,
                    milestoneDay = milestone.target,
                    baseXp = 0,
                    milestoneXp = totalReward,
                    milestoneLabel = milestone.title,
                    bestStreak = 0
                )
                state.copy(userProfile = newProfile, userSettings = newSettings, milestoneCelebration = celebration)
            } else {
                state.copy(userProfile = newProfile, userSettings = newSettings)
            }
        }
        if (changed) {
            repository.saveUserProfile(_uiState.value.userProfile)
            repository.saveSettings(_uiState.value.userSettings)
        }
    }


    fun updateStudyPlan(days: Int?) {
        val sdf = java.text.SimpleDateFormat("yyyy-MM-dd", java.util.Locale.getDefault())
        val today = sdf.format(java.util.Date())
        val currentStart = _uiState.value.userSettings.studyPlanStartDate
        val settings = _uiState.value.userSettings.copy(
            selectedPlanDays = days,
            studyPlanStartDate = if (days != null && currentStart == null) today else currentStart
        )
        updateSettings(settings)
        // A plan change must ripple to the home dashboard: building the plan
        // refreshes today's question target, and refreshSyllabusProgress
        // re-derives the smart goal + syllabus totals from the new duration.
        if (days != null) {
            buildStudyPlan(days)
            refreshSyllabusProgress()
        } else {
            refreshSyllabusProgress()
        }
    }

    /**
     * Build the smart day-by-day study plan from the REAL syllabus tree and the
     * user's actual progress, then analyze preparation against it.
     *
     * The plan is always regenerated from current state, so it self-corrects:
     * completed topics vanish from future days, weak subjects gain weight,
     * and daily question targets re-derive from remaining questions / days.
     */
    /**
     * One-tap "Mark day complete": logs every topic of the day as read (persisted
     * to readTopicPaths, recorded into the study-activity feed) and rebuilds the
     * plan in real time — completed topics vanish from future days.
     */
    /**
     * Complete a plan day: logs every remaining topic of the day as read
     * (persisted to readTopicPaths, recorded into the study-activity feed),
     * records the day in completedPlanDays with streak/XP/milestone rewards,
     * and rebuilds the plan + home suggestions in real time.
     *
     * Called automatically when the day's completion criteria are met (see
     * [autoCompleteTodayIfEligible]) — there is no manual "mark day complete"
     * button anymore.
     *
     * @return the topic keys that were newly marked (empty when all were
     *         already read — the day still finalizes), so callers can react.
     */
    fun completePlanDay(day: isr.offlineproject.bcsguru.model.StudyPlanDay): isr.offlineproject.bcsguru.model.PlanDayCompleteResult {
        val state = _uiState.value
        val paths = day.topicPaths.filter { path ->
            val key = path.joinToString(" > ")
            key !in state.readTopicPaths && key !in state.completedSyllabusPaths
        }
        val addedKeys = paths.map { it.joinToString(" > ") }.toSet()
        val newRead = state.readTopicPaths + addedKeys
        if (addedKeys.isNotEmpty()) {
            // Batch: mark all as read in one state update + one persistence write.
            _uiState.update { it.copy(readTopicPaths = newRead) }
            repository.saveReadTopicPaths(newRead)
            // Record a READING activity per topic so the smart calendar / tracker
            // see the session (real duration when the topic was opened, else 5-min fallback).
            addedKeys.forEach { key ->
                val (minutes, startDate) = endReadingSession(key)
                recordStudyActivity(
                    type = "READING",
                    label = key,
                    durationMinutes = minutes,
                    sessionStartDate = startDate
                )
            }
        }

        // ── Plan-day completion: streak tracking + rewards ──
        val today = SimpleDateFormat("yyyy-MM-dd", Locale.getDefault()).format(Date())
        var completedDate: String? = null
        var rewardXp = 0
        var rewardStreak = 0
        var rewardMilestone = false
        // Even when every topic was already read (100% read), the day still
        // finalizes — the all-done check uses the freshly merged read set.
        val dayAllDone = day.topicCount > 0 && day.topicPaths.all { path ->
            val key = path.joinToString(" > ")
            newRead.contains(key) || state.completedSyllabusPaths.contains(key)
        }
        if (dayAllDone && today !in state.userSettings.completedPlanDays) {
            completedDate = today
            val newDates = state.userSettings.completedPlanDays + today
            // Revision days carry no topics, so they must not break the streak —
            // treat past revision days as pass-through.
            val (streak, bestStreak) = isr.offlineproject.bcsguru.service.StudyPlanEngine.planDayStreak(
                effectivePlanDayDates(newDates)
            )
            val reward = isr.offlineproject.bcsguru.service.StudyPlanEngine.planDayMilestone(streak)
            rewardXp = reward.baseXp + reward.milestoneXp
            rewardStreak = streak
            rewardMilestone = reward.milestoneXp > 0
            if (rewardXp > 0) addXp(rewardXp)
            updateSettings(state.userSettings.copy(completedPlanDays = newDates))
            if (rewardMilestone) {
                _uiState.update {
                    it.copy(milestoneCelebration = isr.offlineproject.bcsguru.model.MilestoneCelebration(
                        milestoneDay = reward.milestoneDay,
                        baseXp = reward.baseXp,
                        milestoneXp = reward.milestoneXp,
                        milestoneLabel = reward.milestoneLabel ?: "",
                        bestStreak = bestStreak
                    ))
                }
            }
        }

        // refreshRecommendedTopics() rebuilds the plan internally, so no direct
        // buildStudyPlan() needed here.
        refreshRecommendedTopics()
        return isr.offlineproject.bcsguru.model.PlanDayCompleteResult(
            addedKeys, completedDate, rewardXp, rewardStreak, rewardMilestone
        )
    }

    /**
     * Revision days have no topics and can't be tapped "complete", so they must
     * not break the plan-day streak: past revision days pass through as done.
     * Only applies once the user has completed at least one real plan day.
     */
    private fun effectivePlanDayDates(dates: Set<String>): Set<String> {
        if (dates.isEmpty()) return dates
        val plan = _uiState.value.studyPlan ?: return dates
        val today = SimpleDateFormat("yyyy-MM-dd", Locale.getDefault()).format(Date())
        val pastRevision = plan.days
            .filter { it.isRevisionDay && it.date <= today }
            .map { it.date }
            .toSet()
        return dates + pastRevision
    }

    /** Dismiss the milestone celebration overlay (played its confetti). */
    fun dismissMilestoneCelebration() {
        _uiState.update { it.copy(milestoneCelebration = null) }
    }

    private fun addXp(amount: Int) {
        if (amount <= 0) return
        val updated = _uiState.value.userProfile.copy(xp = _uiState.value.userProfile.xp + amount)
        _uiState.update { it.copy(userProfile = updated) }
        viewModelScope.launch(kotlinx.coroutines.Dispatchers.IO) {
            repository.saveUserProfile(updated)
        }
    }

    // Generation counter so rapid duration taps can't race: only the newest
    // build request may publish its plan into uiState.
    private var planBuildSeq = 0

    // Input signature the currently published studyPlan was built from. When a
    // new build request arrives with the same signature, the in-memory plan is
    // already fresh — reuse it instead of rebuilding, so opening the study
    // planner is instant after the first build.
    private var lastPlanSignature: String? = null

    // Structural variant of the signature, used to decide whether a rebuild is
    // needed at all. It deliberately EXCLUDES syllabusTotalQuestions — that
    // count only feeds derived per-day question targets (and is often still 0
    // during startup), never the topic assignment. Excluding it means a stale
    // count can't force a redundant full rebuild.
    private var lastPlanStructureSignature: String? = null

    /** Cheap fingerprint of every input the plan depends on (no DB calls). */
    private fun planInputSignature(state: UIState): String {
        val sdf = SimpleDateFormat("yyyy-MM-dd", Locale.getDefault())
        val today = sdf.format(Date())
        return listOf(
            state.userSettings.selectedPlanDays,
            state.userSettings.studyPlanStartDate ?: today,
            repository.normalizeBankKey(state.userSettings.studyPlanBank),
            state.syllabusTotalQuestions,
            state.completedSyllabusPaths.size,
            state.completedSyllabusPaths.hashCode(),
            state.readTopicPaths.size,
            state.readTopicPaths.hashCode(),
            state.examHistory.map { it.id }.hashCode(),
            state.userSettings.questionDistribution.hashCode(),
            state.syllabusTree.size,
            // The bank tree's exam-set count fingerprints the tree the plan was
            // actually built over — a cached plan built from the old whole-
            // syllabus fallback (or a stale "সব" bank) no longer matches and
            // rebuilds once over the real bank's exam sets.
            repository.getBankTreeSize(state.userSettings.studyPlanBank)
        ).joinToString("|")
    }

    /** Structural inputs only — see [lastPlanStructureSignature]. */
    private fun planStructureSignature(state: UIState): String {
        val sdf = SimpleDateFormat("yyyy-MM-dd", Locale.getDefault())
        val today = sdf.format(Date())
        return listOf(
            state.userSettings.selectedPlanDays,
            state.userSettings.studyPlanStartDate ?: today,
            repository.normalizeBankKey(state.userSettings.studyPlanBank),
            state.completedSyllabusPaths.size,
            state.completedSyllabusPaths.hashCode(),
            state.readTopicPaths.size,
            state.readTopicPaths.hashCode(),
            state.examHistory.map { it.id }.hashCode(),
            state.userSettings.questionDistribution.hashCode(),
            state.syllabusTree.size,
            // Same tree-shape fingerprint as [planInputSignature] — see there.
            repository.getBankTreeSize(state.userSettings.studyPlanBank)
        ).joinToString("|")
    }

    /**
     * Question bank the study plan is built around (null = সব / whole syllabus).
     * When a bank is selected the plan schedules that bank's real exam sets as
     * daily topics and derives question targets from the bank's question pool.
     */
    val planBank: String?
        get() = _uiState.value.userSettings.studyPlanBank

    /** Set the plan's question bank (BCS / প্রাইমারি / এনটিআরসিএ) and rebuild. */
    fun setPlanBank(bank: String?) {
        val settings = _uiState.value.userSettings.copy(studyPlanBank = bank)
        updateSettings(settings)
        // Discard the published plan BEFORE rebuilding: the engine anchors past/
        // today days from the previous plan, so reusing the old bank's plan as
        // the anchor would pin the OLD bank's exam sets into the new bank's
        // schedule. A null previousPlan means a clean schedule for the new bank.
        _uiState.update {
            it.copy(
                studyPlan = null,
                preparationAnalysis = null
            )
        }
        todayPlanTopicKeys = null
        buildStudyPlan()
        refreshSyllabusProgress()
    }

    /**
     * Reset the study plan: clears plan-specific stats (streak, completed days,
     * question-target streak, start date, bank, duration) but KEEPS the user's
     * real progress — XP, exam history, read topics, saved items — untouched.
     */
    fun resetPlan() {
        val updated = _uiState.value.userSettings.copy(
            selectedPlanDays = null,
            studyPlanStartDate = null,
            completedPlanDays = emptySet(),
            questionTargetDates = emptySet(),
            studyPlanBank = null
        )
        updateSettings(updated)
        repository.clearStudyPlanCache()
        _uiState.update {
            it.copy(
                studyPlan = null,
                preparationAnalysis = null,
                unreadAnalysis = isr.offlineproject.bcsguru.model.UnreadAnalysis(),
                questionStreak = 0,
                questionBestStreak = 0,
                isPlanBuilding = false
            )
        }
        refreshSyllabusProgress()
    }

    /**
     * Tree the plan is built over: the selected bank's exam-set tree
     * (BCS / প্রাইমারি / এনটিআরসিএ). The whole-syllabus mode was removed, so a
     * null saved bank (fresh install / after reset) defaults to BCS.
     */
    /** The selected bank's exam-set paths: [bankRootSubject, examSetName]. */
    private fun effectiveBankSets(bank: String): List<List<String>> {
        return repository.getBankSyllabusTree(bank).flatMap { root ->
            (root.children ?: emptyList()).map { listOf(root.title, it.title) }
        }
    }

    /** The selected bank's root subject titles — one per bank, or all three for
     *  an all-banks "সব" plan (empty when the tree isn't ready). */
    private fun effectiveBankRoots(bank: String): List<String> =
        repository.getBankSyllabusTree(bank).map { it.title }

    /** Total exam sets in a question bank's tree — powers the hero card's
     *  "ব্যাংক কভারেজ" ring. Cheap after the memoized bank tree warms up. */
    fun bankTreeSize(bank: String?): Int = repository.getBankTreeSize(bank)

    fun buildStudyPlan(days: Int? = null) {
        val seq = ++planBuildSeq
        // Fast path: the plan published by the latest refresh was already built
        // from these exact inputs — skip the heavy rebuild entirely.
        val stateNow = _uiState.value
        val planDaysNow = days ?: stateNow.userSettings.selectedPlanDays ?: return
        if (days == null && stateNow.studyPlan != null &&
            stateNow.studyPlan.planDays == planDaysNow &&
            lastPlanStructureSignature == planStructureSignature(stateNow)
        ) return
        _uiState.update { it.copy(isPlanBuilding = true) }
        viewModelScope.launch(kotlinx.coroutines.Dispatchers.Default) {
            val state = _uiState.value
            val planDays = days ?: state.userSettings.selectedPlanDays
            if (planDays == null || state.syllabusTree.isEmpty()) {
                _uiState.update { it.copy(isPlanBuilding = false) }
                return@launch
            }
            val sdf = java.text.SimpleDateFormat("yyyy-MM-dd", java.util.Locale.getDefault())
            val today = sdf.format(java.util.Date())
            val settings = state.userSettings
            val startDate = settings.studyPlanStartDate ?: today
            // HYBRID plan: the real syllabus topics (reading stream) + the
            // selected question bank's exam sets (practice stream) are both
            // scheduled day-by-day, with the per-day split derived from the
            // remaining topics vs remaining sets.
            val bank = repository.normalizeBankKey(settings.studyPlanBank)
            val bankTree = repository.getBankSyllabusTree(bank)
            if (state.syllabusTree.isEmpty() || bankTree.isEmpty()) {
                // Either stream not ready yet (DB still initializing on first
                // launch) — skip the build; a hybrid plan needs both.
                _uiState.update { it.copy(isPlanBuilding = false) }
                return@launch
            }
            val totalQuestions = repository.getCategoryQuestionCount(bank)
            val practicedIds = state.examHistory.flatMap { it.correctIds + it.wrongIds }.toSet()
            val accuracyMap = repository.getSubjectAccuracyMap(state.examHistory)

            val plan = isr.offlineproject.bcsguru.service.StudyPlanEngine.buildPlan(
                syllabusTree = state.syllabusTree,
                completedPaths = state.completedSyllabusPaths,
                readPaths = state.readTopicPaths,
                accuracyBySubject = accuracyMap,
                planDays = planDays,
                startDate = startDate,
                totalQuestions = totalQuestions,
                practicedCount = practicedIds.size,
                questionsByPath = { repository.getQuestionsCountByPath(it) },
                distribution = settings.questionDistribution,
                // Only anchor from a previous plan built over the SAME bank — a
                // stale whole-syllabus plan (or another bank's) must not pin its
                // topics into this bank's schedule.
                previousPlan = state.studyPlan?.takeIf { it.bank == bank },
                bankSets = effectiveBankSets(bank),
                bankRoots = effectiveBankRoots(bank)
            )
            if (seq != planBuildSeq) {
                _uiState.update { it.copy(isPlanBuilding = false) }
                return@launch   // superseded by a newer request
            }
            val (planStreak, bestStreak) =
                isr.offlineproject.bcsguru.service.StudyPlanEngine.planDayStreak(
                    effectivePlanDayDates(settings.completedPlanDays)
                )
            val analysis = isr.offlineproject.bcsguru.service.StudyPlanEngine.analyze(
                plan = plan,
                today = today,
                completedPaths = state.completedSyllabusPaths,
                readPaths = state.readTopicPaths,
                accuracyBySubject = accuracyMap,
                allSubjects = state.syllabusTree.map { it.title },
                planDayStreak = planStreak,
                bestPlanDayStreak = bestStreak
            )
            publishStudyPlan(plan, analysis, state)
        }
    }

    /**
     * Publish a freshly built plan + analysis into uiState, remember the input
     * signature it was built from, persist it to the disk cache in real-time
     * (so the planner opens instantly next time) and refresh the day counters.
     */
    private fun publishStudyPlan(
        plan: isr.offlineproject.bcsguru.model.StudyPlan,
        analysis: isr.offlineproject.bcsguru.model.PreparationAnalysis,
        state: UIState
    ) {
        // Stamp the bank on the published plan so later rebuilds can verify the
        // previous plan's tree matches before anchoring its topics.
        val banked = plan.copy(bank = repository.normalizeBankKey(state.userSettings.studyPlanBank))
        val unread = isr.offlineproject.bcsguru.service.StudyPlanEngine.analyzeUnread(
            syllabusTree = state.syllabusTree,
            plan = plan,
            today = java.text.SimpleDateFormat("yyyy-MM-dd", java.util.Locale.getDefault()).format(java.util.Date()),
            readTopicPaths = state.readTopicPaths,
            completedSyllabusPaths = state.completedSyllabusPaths,
            accuracyBySubject = _uiState.value.subjectAccuracyMap,
            questionsByPath = { repository.getQuestionsCountByPath(it) }
        )
        _uiState.update {
            it.copy(
                studyPlan = banked,
                preparationAnalysis = analysis,
                isPlanBuilding = false,
                unreadAnalysis = unread
            )
        }
        val sig = planInputSignature(state)
        val structureSig = planStructureSignature(state)
        lastPlanStructureSignature = structureSig
        // Only rewrite the disk cache when the plan's inputs actually changed
        // (every rebuild publishes, but most rebuilds reuse the same inputs).
        val changed = sig != lastPlanSignature
        lastPlanSignature = sig
        if (changed) repository.saveStudyPlanCache(banked, analysis, sig, structureSig)
        updateTodayQuestionProgress()
    }

    fun refreshSyllabusProgress() {
        viewModelScope.launch(kotlinx.coroutines.Dispatchers.Default) {
            val history = _uiState.value.examHistory
            val total = repository.getTotalQuestionCount()
            
            // Practiced means present in any history entry
            val practicedIds = history.flatMap { it.correctIds + it.wrongIds }.toSet()
            val practicedCount = practicedIds.size
            
            // Calculate Smart Goal
            val settings = _uiState.value.userSettings
            var suggestedGoal = settings.dailyGoal
            
            if (settings.selectedPlanDays != null && settings.studyPlanStartDate != null) {
                try {
                    val sdf = java.text.SimpleDateFormat("yyyy-MM-dd", java.util.Locale.getDefault())
                    val startDate = sdf.parse(settings.studyPlanStartDate)
                    val today = java.util.Date()
                    
                    val diff = today.time - (startDate?.time ?: 0L)
                    val daysPassed = (diff / (1000 * 60 * 60 * 24)).toInt().coerceAtLeast(0)
                    val remainingDays = (settings.selectedPlanDays - daysPassed).coerceAtLeast(1)
                    
                    val remainingQuestions = (total - practicedCount).coerceAtLeast(0)
                    suggestedGoal = (remainingQuestions / remainingDays).coerceAtLeast(1)
                    
                    // If auto-calculate is on, sync the daily goal
                    if (settings.autoCalculateGoal && suggestedGoal != settings.dailyGoal) {
                        launch(kotlinx.coroutines.Dispatchers.Main) {
                            updateSettings(settings.copy(dailyGoal = suggestedGoal))
                        }
                    }
                } catch (e: Exception) {
                    e.printStackTrace()
                }
            }
            
            _uiState.update { it.copy(
                syllabusTotalQuestions = total,
                syllabusPracticedQuestions = practicedCount,
                smartSuggestedGoal = suggestedGoal
            )}
        }
    }

    /**
     * Generate questions for PDF using efficient DB random sampling.
     * Supports three modes:
     * - "model": BCS Model Test preset with standard subject distribution (200 questions)
     * - "exam_set": Questions from a specific exam set (category + examName)
     * - "custom": Weighted filter-by-path sampling
     *
     * No full-table scan of getAllQuestions() — uses SQL ORDER BY RANDOM() LIMIT.
     */
    fun getQuestionsForPdf(
        mode: String = "custom",
        category: String? = null,
        examName: String? = null,
        filters: List<Pair<List<String>, Float>> = emptyList(),
        total: Int = 50
    ): List<Question> {
        return when (mode) {
            "model" -> {
                // BCS Model Test: questions with standard subject distribution
                generateModelTestForPdf(total)
            }
            "exam_set" -> {
                // Specific exam set (e.g., "BCS 47th", "প্রাইমারি 2018")
                if (category != null && examName != null) {
                    // Load all questions for this exam set (typically ~100-200 questions)
                    repository.getQuestionsByMetadata(category = category, examName = examName)
                        .shuffled().take(total)
                } else emptyList()
            }
            else -> {
                // Custom weighted path-based selection — uses efficient random sampling per path
                if (filters.isEmpty()) return emptyList()
                val result = mutableListOf<Question>()
                val totalWeight = filters.sumOf { it.second.toDouble() }.toFloat()
                if (totalWeight == 0f) return emptyList()

                filters.forEach { (path, weight) ->
                    if (weight == 0f) return@forEach
                    val countForFilter = ((weight / totalWeight) * total).toInt().coerceAtLeast(1)
                    val oversample = (countForFilter * 3).coerceAtMost(100)
                    
                    if (path.size == 1) {
                        // Subject-only path: use random sampling
                        val sampled = repository.sampleRandomQuestionsBySubject(path[0], oversample)
                        if (sampled.isNotEmpty()) {
                            result.addAll(sampled.shuffled().take(countForFilter))
                        }
                    } else {
                        // Deeper path: use path-based random sampling
                        val sampled = repository.sampleRandomQuestionsForPath(path, oversample)
                        if (sampled.isNotEmpty()) {
                            result.addAll(sampled.shuffled().take(countForFilter))
                        }
                    }
                }
                result.shuffled().take(total)
            }
        }
    }

    /**
     * Generate a Model Test for PDF using the standard BCS subject distribution.
     * Uses preloaded ID pools if available (instant), otherwise per-subject random sampling.
     */
    private fun generateModelTestForPdf(totalMarks: Int): List<Question> {
        // Delegate to repository with custom distribution from settings
        return repository.generateModelTest(totalMarks, _uiState.value.userSettings.questionDistribution)
    }

    // --- Database Management Actions ---

    fun refreshDbStats() {
        viewModelScope.launch(kotlinx.coroutines.Dispatchers.Default) {
             val total = repository.getTotalQuestionCount()
             val topics = repository.getDistinctTopicCount()
             val doses = dailyDoseRepository.getTotalDosesCount()
             _uiState.update { 
                 it.copy(dbStats = DbStats(total, topics, doses))
             }
        }
    }

    fun deleteJobExam(category: String, examName: String) {
        viewModelScope.launch {
            // Remove the set from UI state for immediate feedback;
            // the actual persistence (marking as deleted) is handled by the UI layer
            // via SuperUserManager.addDeletedSet() before calling this method.
            _uiState.update { state ->
                state.copy(jobSets = state.jobSets.filter { it != examName })
            }
        }
    }

    fun deleteJobCategory(category: String) {
        viewModelScope.launch {
            repository.deleteQuestionsBySubject(category)
            refreshDbStats()
            // Refresh category progress stats
            loadJobStats(jobCategories)
        }
    }

    fun deleteAllQuestions() {
        viewModelScope.launch {
            repository.deleteAllUserQuestions()
            onCsvImportCompleted()
            refreshDbStats()
        }
    }

    fun deleteUserSharedDatabase(onComplete: (() -> Unit)? = null) {
        viewModelScope.launch {
            repository.deleteAllUserQuestions()
            onCsvImportCompleted()
            refreshDbStats()
            onComplete?.invoke()
        }
    }

    fun resetUser() {
        repository.resetUserInfo()
        _uiState.value = _uiState.value.copy(
            userProfile = UserProfile("BCS Candidate", "Beginner"),
            userSettings = UserSettings()
        )
        syncNetworkGate(UserSettings())
        syncTtsSettings(UserSettings())
    }

    fun resetStatsAndHistory() {
        repository.resetStatsAndHistory()
        repository.clearStudyActivities()
        val emptyHistory = emptyList<QuizResult>()
        _uiState.value = _uiState.value.copy(
            examHistory = emptyHistory,
            recentExamHistory = emptyHistory,
            completedSyllabusPaths = emptySet(),
            studyActivities = emptyList(),
            practicedCountMap = calculatePracticedCounts(emptyHistory)
        )
        refreshDbStats()
    }

    fun totalReset() {
        repository.fullDatabaseReset()
        _uiState.value = UIState(isDatabaseLoading = true)
        // Re-trigger the DB initialization flow — this re-copies the pre-seeded DB from assets
        // and sets loadingStatus which the observer uses to hide the migration screen.
        viewModelScope.launch {
            repository.initialize()
            // After initialization completes, reload all app data
            loadAllData()
        }
    }

    // ── Auto-Backup Support ──

    /**
     * Toggle auto-backup reminder scheduling.
     */
    fun setAutoBackupEnabled(context: Context, enabled: Boolean, intervalDays: Int = 7) {
        repository.setAutoBackupEnabled(enabled)
        repository.setAutoBackupIntervalDays(intervalDays)
        if (enabled) {
            AlarmHelper.scheduleAutoBackupReminder(context, intervalDays)
        } else {
            AlarmHelper.cancelAutoBackupReminder(context)
        }
    }

    fun isAutoBackupEnabled(): Boolean = repository.isAutoBackupEnabled()

    fun getAutoBackupIntervalDays(): Int = repository.getAutoBackupIntervalDays()

    fun setAutoBackupIntervalDays(days: Int) {
        repository.setAutoBackupIntervalDays(days)
        val context = repository.getContext()
        if (repository.isAutoBackupEnabled()) {
            AlarmHelper.scheduleAutoBackupReminder(context, days)
        }
    }

    // ── Backup Password Protection ──

    fun setBackupPassword(password: String) {
        repository.setBackupPassword(password)
    }

    fun isBackupPasswordSet(): Boolean = repository.isBackupPasswordSet()

    fun verifyBackupPassword(password: String): Boolean = repository.verifyBackupPassword(password)

    fun clearBackupPassword() {
        repository.clearBackupPassword()
    }

    // ── Last Backup Info ──

    data class LastBackupInfo(
        val timestamp: Long,
        val fileSize: Long,
        val fileName: String
    )

    fun getLastBackupInfo(): LastBackupInfo? {
        val ts = repository.getLastBackupTimestamp()
        return if (ts > 0L) {
            LastBackupInfo(
                timestamp = ts,
                fileSize = repository.getLastBackupFileSize(),
                fileName = repository.getLastBackupFileName()
            )
        } else null
    }

    /**
     * Export a full user data backup, save tracking info, then callback.
     */
    fun exportUserBackup(context: Context, onComplete: (java.io.File?) -> Unit) {
        viewModelScope.launch(kotlinx.coroutines.Dispatchers.IO) {
            try {
                val sdf = SimpleDateFormat("yyyyMMdd_HHmmss", Locale.getDefault())
                val timestamp = sdf.format(Date())
                val backupFile = java.io.File(context.cacheDir, "bcsguru_backup_$timestamp.json")
                val success = repository.exportBackupToFile(backupFile)
                if (success) {
                    // Track last backup info
                    repository.saveLastBackupInfo(
                        timestamp = System.currentTimeMillis(),
                        fileSize = backupFile.length(),
                        fileName = backupFile.name
                    )
                }
                withContext(kotlinx.coroutines.Dispatchers.Main) {
                    onComplete(if (success) backupFile else null)
                }
            } catch (e: Exception) {
                e.printStackTrace()
                withContext(kotlinx.coroutines.Dispatchers.Main) {
                    onComplete(null)
                }
            }
        }
    }

    /**
     * Restore user data from a backup JSON file selected by the user.
     * Reads the file from a content URI, deserializes, restores all data, and reloads the UI.
     */
    fun restoreUserBackup(context: Context, uri: Uri, onComplete: (BackupRestoreResult) -> Unit) {
        viewModelScope.launch(kotlinx.coroutines.Dispatchers.IO) {
            try {
                val jsonString = context.contentResolver.openInputStream(uri)?.bufferedReader()?.use { it.readText() }
                if (jsonString.isNullOrBlank()) {
                    withContext(kotlinx.coroutines.Dispatchers.Main) {
                        onComplete(BackupRestoreResult(false, "ফাইল পড়া যায়নি বা খালি"))
                    }
                    return@launch
                }
                val backup = com.google.gson.Gson().fromJson(jsonString, UserBackupData::class.java)
                if (backup == null) {
                    withContext(kotlinx.coroutines.Dispatchers.Main) {
                        onComplete(BackupRestoreResult(false, "অবৈধ ব্যাকআপ ফাইল ফরম্যাট"))
                    }
                    return@launch
                }
                val result = repository.restoreBackupFromPayload(backup)
                // Reload syllabus and all app data into UI state
                syllabusRepository.reload()
                withContext(kotlinx.coroutines.Dispatchers.Main) {
                    loadAllData()
                    refreshDbStats()
                    onComplete(result)
                }
            } catch (e: Exception) {
                e.printStackTrace()
                withContext(kotlinx.coroutines.Dispatchers.Main) {
                    onComplete(BackupRestoreResult(false, "রিস্টোর ব্যর্থ: ${e.message}"))
                }
            }
        }
    }

    // Generation counter so rapid completion taps can't race: only the newest
    // refresh may publish into uiState (mirrors planBuildSeq above). Without
    // this, a slower stale refresh finishing last would republish the OLD topic
    // list, making marks appear lost even though the state is correct.
    private var recommendedSeq = 0

    // True once the persisted plan snapshot has been checked at startup (see
    // loadAllData's plan fast boot). Before that, refreshRecommendedTopics can't
    // know whether a reusable plan exists, so an early concurrent refresh would
    // otherwise pay a full rebuild that the fast boot then supersedes.
    @Volatile
    private var planCacheChecked = false

    fun refreshRecommendedTopics() {
        val seq = ++recommendedSeq
        viewModelScope.launch(kotlinx.coroutines.Dispatchers.Default) {
            refreshRecommendedTopicsInternal(seq)
        }
    }

    private fun refreshRecommendedTopicsInternal(seq: Int) {
        val calendar = Calendar.getInstance()
        val dayOfWeek = calendar.get(Calendar.DAY_OF_WEEK)
        val sdf = java.text.SimpleDateFormat("yyyy-MM-dd", java.util.Locale.getDefault())
        val today = sdf.format(java.util.Date())

        // ── 1. Calculate subject accuracy from exam history ──
        val history = _uiState.value.examHistory
        val accuracyMap = repository.getSubjectAccuracyMap(history)
        
        // ── 2. Calculate study day number ──
        val studyDay = getStudyDayNumber()

        // ── 3. Filter today's completions (date-prefix check) ──
        val todayCompletions = _uiState.value.completedAjkerPoraToday.filter { it.startsWith(today) }.toSet()

        // ── 4. Try to derive topics from the active study plan ──
        val state = _uiState.value
        val settings = state.userSettings
        val planDays = settings.selectedPlanDays
        val planStartDate = settings.studyPlanStartDate

        // Build the plan synchronously (we're already on Dispatchers.Default) so
        // we can read today's topics from it before emitting recommendedTopics.
        // Fast path: when the published/cached plan was built from the exact
        // same structural inputs, reuse it as-is — the home list then renders
        // instantly instead of waiting on a full rebuild. A change in duration,
        // completions, history or distribution all invalidate this and rebuild.
        var plan = state.studyPlan
        val canReusePlan = planDays != null && plan != null && plan.planDays == planDays &&
            lastPlanStructureSignature == planStructureSignature(state)
        // Startup fast boot: before the persisted plan snapshot has been checked
        // we can't know whether a reusable plan exists. Don't pay a full rebuild
        // here — loadAllData's fast boot publishes the cached plan (setting
        // lastPlanStructureSignature) and this refresh gets superseded anyway.
        if (planDays != null && !planCacheChecked && plan == null) {
            _uiState.update { it.copy(isPlanBuilding = false) }
            return
        }
        if (!canReusePlan && planDays != null && state.syllabusTree.isNotEmpty()) {
            _uiState.update { it.copy(isPlanBuilding = true) }
            val startDate = planStartDate ?: today
            val bank = repository.normalizeBankKey(settings.studyPlanBank)
            val bankTree = repository.getBankSyllabusTree(bank)
            if (bankTree.isEmpty()) {
                // Bank tree not ready — skip the rebuild and keep the published
                // plan (if any) rather than building a partial hybrid.
                _uiState.update { it.copy(isPlanBuilding = false) }
                return
            }
            val totalQuestions = repository.getCategoryQuestionCount(bank)
            val practicedIds = state.examHistory.flatMap { it.correctIds + it.wrongIds }.toSet()

            plan = isr.offlineproject.bcsguru.service.StudyPlanEngine.buildPlan(
                syllabusTree = state.syllabusTree,
                completedPaths = state.completedSyllabusPaths,
                readPaths = state.readTopicPaths,
                accuracyBySubject = accuracyMap,
                planDays = planDays,
                startDate = startDate,
                totalQuestions = totalQuestions,
                practicedCount = practicedIds.size,
                questionsByPath = { repository.getQuestionsCountByPath(it) },
                distribution = settings.questionDistribution,
                // Only anchor from a previous plan over the SAME bank — see the
                // buildStudyPlan call site for why.
                previousPlan = state.studyPlan?.takeIf { it.bank == bank },
                bankSets = effectiveBankSets(bank),
                bankRoots = effectiveBankRoots(bank)
            )
            val (planStreak, bestStreak) =
                isr.offlineproject.bcsguru.service.StudyPlanEngine.planDayStreak(
                    effectivePlanDayDates(settings.completedPlanDays)
                )
            val analysis = isr.offlineproject.bcsguru.service.StudyPlanEngine.analyze(
                plan = plan,
                today = today,
                completedPaths = state.completedSyllabusPaths,
                readPaths = state.readTopicPaths,
                accuracyBySubject = accuracyMap,
                allSubjects = state.syllabusTree.map { it.title },
                planDayStreak = planStreak,
                bestPlanDayStreak = bestStreak
            )
            if (seq != recommendedSeq) {
                _uiState.update { it.copy(isPlanBuilding = false) }
                return   // superseded by a newer refresh
            }
            // Publish + real-time disk cache (publishStudyPlan skips the write
            // when the plan's inputs are unchanged).
            publishStudyPlan(plan, analysis, state)
        }

        // ── 5. Derive recommended topics from the plan's today-entry ──
        val todayPlanDay = plan?.days?.firstOrNull { it.date == today }
        val planTopics = todayPlanDay?.topicPaths?.takeIf { it.isNotEmpty() }

        val newRecommendations: List<RecommendedTopic>
        if (planTopics != null) {
            // ─── Plan-driven mode: topics come from today's study plan day ───
            newRecommendations = planTopics.map { path ->
                val subject = path.firstOrNull() ?: ""
                val subjectAccuracy = accuracyMap.entries.find { it.key.contains(subject) }?.value
                    ?: accuracyMap.entries.find { e ->
                        val key = subject.replace(Regex("^[০-৯0-9]+\\.\\s*"), "").trim()
                        e.key.replace(Regex("^[০-৯0-9]+\\.\\s*"), "").trim() == key
                    }?.value ?: 0
                val priority = when {
                    subjectAccuracy < 40 -> TopicPriority.HIGH
                    subjectAccuracy < 60 -> TopicPriority.HIGH
                    subjectAccuracy < 75 -> TopicPriority.MEDIUM
                    else -> TopicPriority.LOW
                }
                val reason = when {
                    subjectAccuracy == 0 -> RecommendationReason.NEW_TOPIC
                    subjectAccuracy < 60 -> RecommendationReason.WEAK_AREA
                    else -> RecommendationReason.DAILY_PLAN
                }
                val topicIds = repository.getQuestionIdsByPath(path)
                val qCount = if (topicIds.isNotEmpty()) topicIds.size else repository.getQuestionsCountByPath(path)
                val estMinutes = ((qCount * 1.2)).toInt().coerceAtLeast(5)
                val pathKey = "$today|${path.joinToString(">")}"
                val syllabusKey = path.joinToString(" > ")
                val isTopicCompleted = todayCompletions.contains(pathKey) || 
                                       state.readTopicPaths.contains(syllabusKey) || 
                                       state.completedSyllabusPaths.contains(syllabusKey)
                val readInTopic = if (topicIds.isNotEmpty()) topicIds.count { it in state.readQuestionIds } else 0
                val topicPct = when {
                    isTopicCompleted -> 100
                    qCount > 0 && readInTopic > 0 -> ((readInTopic * 100) / qCount).coerceIn(1, 100)
                    else -> 0
                }

                RecommendedTopic(
                    subject = subject,
                    topicPath = path,
                    completionPercentage = topicPct,
                    priority = priority,
                    reason = reason,
                    questionCount = qCount,
                    estimatedMinutes = estMinutes,
                    isCompleted = isTopicCompleted
                )
            }
        } else {
            // ─── Fallback: day-of-week heuristic (no active plan or revision day) ───

            // ── Get recently studied subjects (last 3 days) ──
            val recentSubjects = getRecentlyStudiedSubjects()

            // ── Determine subject schedule with priority weighting ──
            val allSubjects = Subject.values().toList()

            // Score each subject: lower accuracy = higher priority
            val scoredSubjects = allSubjects.map { subject ->
                val accuracy = accuracyMap.entries.find { it.key.contains(subject.displayName) }?.value ?: -1
                val isWeak = accuracy in 1..59
                val isNew = accuracy == -1 // Never practiced
                val wasRecentlyStudied = recentSubjects.contains(subject.displayName)

                val score = when {
                    isWeak -> 100 - accuracy // Weak areas get highest score
                    isNew -> 50 // New topics get medium-high score
                    wasRecentlyStudied -> 10 // Recently studied get low score (spaced repetition)
                    else -> 40 - (accuracy / 3) // General rotation
                }

                subject to score
            }.sortedByDescending { it.second }

            // ── Pick subjects based on day and scores ──
            val baseSubjects = when (dayOfWeek) {
                Calendar.SUNDAY -> listOf(Subject.BANGLA, Subject.BANGLADESH, Subject.INTERNATIONAL)
                Calendar.MONDAY -> listOf(Subject.ENGLISH, Subject.GEOGRAPHY, Subject.GENERAL_SCIENCE)
                Calendar.TUESDAY -> listOf(Subject.MATH, Subject.ICT, Subject.MENTAL_ABILITY)
                Calendar.WEDNESDAY -> listOf(Subject.BANGLA, Subject.ETHICS, Subject.BANGLADESH)
                Calendar.THURSDAY -> listOf(Subject.ENGLISH, Subject.INTERNATIONAL, Subject.GEOGRAPHY)
                Calendar.FRIDAY -> listOf(Subject.MATH, Subject.GENERAL_SCIENCE, Subject.ICT, Subject.ETHICS)
                Calendar.SATURDAY -> listOf(Subject.BANGLA, Subject.BANGLADESH, Subject.MENTAL_ABILITY, Subject.GEOGRAPHY)
                else -> listOf(Subject.BANGLA, Subject.BANGLADESH, Subject.INTERNATIONAL)
            }

            // Merge: prioritize weak areas, then daily plan, then revision
            val weakSubjects = scoredSubjects.filter { it.second >= 50 }.map { it.first }
            val finalSubjects = mutableListOf<Pair<Subject, RecommendationReason>>()

            // Add top 2 weak subjects first
            weakSubjects.take(2).forEach { subj ->
                val reason = if ((accuracyMap.entries.find { it.key.contains(subj.displayName) }?.value ?: -1) == -1)
                    RecommendationReason.NEW_TOPIC else RecommendationReason.WEAK_AREA
                finalSubjects.add(subj to reason)
            }

            // Add daily plan subjects
            baseSubjects.forEach { subj ->
                if (finalSubjects.none { it.first == subj }) {
                    finalSubjects.add(subj to RecommendationReason.DAILY_PLAN)
                }
            }

            // Add revision subjects (recently studied, 3+ days ago)
            scoredSubjects.filter { it.second in 11..30 }.take(1).forEach { (subj, _) ->
                if (finalSubjects.none { it.first == subj }) {
                    finalSubjects.add(subj to RecommendationReason.REVISION)
                }
            }

            // ── Build recommendations from syllabus tree ──
            val recs = mutableListOf<RecommendedTopic>()
            val syllabusEntries = state.syllabusTree

            finalSubjects.take(6).forEach { (subject, reason) ->
                val subjectNode = syllabusEntries.find { it.title.contains(subject.displayName) }
                if (subjectNode != null) {
                    val topicsNeeded = if (subject == Subject.MATH) 1 else 2
                    val unfinishedTopics = findUnfinishedTopicPaths(subjectNode, emptyList(), topicsNeeded)

                    val subjectAccuracy = accuracyMap.entries.find { it.key.contains(subject.displayName) }?.value ?: 0
                    val priority = when {
                        reason == RecommendationReason.WEAK_AREA -> TopicPriority.HIGH
                        reason == RecommendationReason.NEW_TOPIC -> TopicPriority.HIGH
                        subjectAccuracy < 70 -> TopicPriority.MEDIUM
                        else -> TopicPriority.LOW
                    }

                    unfinishedTopics.forEach { path ->
                        val topicIds = repository.getQuestionIdsByPath(path)
                        val qCount = if (topicIds.isNotEmpty()) topicIds.size else repository.getQuestionsCountByPath(path)
                        val estMinutes = ((qCount * 1.2)).toInt().coerceAtLeast(5)
                        val pathKey = "$today|${path.joinToString(">")}"
                        val syllabusKey = path.joinToString(" > ")
                        val isTopicCompleted = todayCompletions.contains(pathKey) || 
                                               state.readTopicPaths.contains(syllabusKey) || 
                                               state.completedSyllabusPaths.contains(syllabusKey)
                        val readInTopic = if (topicIds.isNotEmpty()) topicIds.count { it in state.readQuestionIds } else 0
                        val topicPct = when {
                            isTopicCompleted -> 100
                            qCount > 0 && readInTopic > 0 -> ((readInTopic * 100) / qCount).coerceIn(1, 100)
                            else -> 0
                        }

                        recs.add(RecommendedTopic(
                            subject = subject.displayName,
                            topicPath = path,
                            completionPercentage = topicPct,
                            priority = priority,
                            reason = reason,
                            questionCount = qCount,
                            estimatedMinutes = estMinutes,
                            isCompleted = isTopicCompleted
                        ))
                    }
                }
            }
            newRecommendations = recs
        }
        
        // ── 6. Advanced adapter: fold actual reading into the list ──
        // Completed topics are dropped from the rebuilt plan's today-list, so the
        // check button would "vanish" instead of showing as marked. The adapter
        // re-adds them (green check), rolls over unfinished leftovers from earlier
        // days (less reading), and credits topics read ahead of the plan (extra
        // reading).
        val adapted = isr.offlineproject.bcsguru.service.StudyPlanEngine.adaptTopicList(
            base = newRecommendations,
            previous = state.recommendedTopics,
            readTopicPaths = state.readTopicPaths,
            completedSyllabusPaths = state.completedSyllabusPaths,
            todayCompletedKeys = todayCompletions,
            today = today,
            plan = plan
        )
        // Plan-derived carryover has no question counts yet (the engine is pure)
        // — fill them so the list sorts by size and the user sees the effort.
        val adaptedWithCounts = adapted.map { t ->
            if (t.adaptState == isr.offlineproject.bcsguru.model.TopicAdaptState.CARRYOVER && t.questionCount == 0) {
                val topicIds = repository.getQuestionIdsByPath(t.topicPath)
                val q = if (topicIds.isNotEmpty()) topicIds.size else repository.getQuestionsCountByPath(t.topicPath)
                val readInTopic = if (topicIds.isNotEmpty()) topicIds.count { it in state.readQuestionIds } else 0
                val topicPct = when {
                    t.isCompleted -> 100
                    q > 0 && readInTopic > 0 -> ((readInTopic * 100) / q).coerceIn(1, 100)
                    else -> 0
                }
                t.copy(
                    questionCount = q,
                    completionPercentage = topicPct,
                    estimatedMinutes = ((q * 1.2)).toInt().coerceAtLeast(5)
                )
            } else t
        }

        // Sort: unread planned first, then unfinished carryover (owed work stays
        // prominent), then completed planned, then extra-credit topics.
        val sorted = adaptedWithCounts.sortedWith(
            compareBy<RecommendedTopic> {
                when {
                    it.adaptState == TopicAdaptState.EXTRA -> 3
                    it.adaptState == TopicAdaptState.CARRYOVER -> 1
                    it.isCompleted -> 2
                    else -> 0
                }
            }
                .thenBy { it.priority.ordinal }
                .thenByDescending { it.questionCount }
        )
        
        if (seq != recommendedSeq) return   // superseded by a newer refresh
        // Unread analyzer: everything still left to read + the completion
        // process (tips + ordered steps) shown on the study planner.
        val unread = isr.offlineproject.bcsguru.service.StudyPlanEngine.analyzeUnread(
            syllabusTree = state.syllabusTree,
            plan = plan,
            today = today,
            readTopicPaths = state.readTopicPaths,
            completedSyllabusPaths = state.completedSyllabusPaths,
            accuracyBySubject = accuracyMap,
            questionsByPath = { repository.getQuestionsCountByPath(it) }
        )
        _uiState.update { it.copy(
            recommendedTopics = sorted,
            todaysStudyTopics = sorted.map { r -> r.subject }.distinct(),
            subjectAccuracyMap = accuracyMap,
            studyDayNumber = studyDay,
            unreadAnalysis = unread
        )}
        // Record what the published plan was built from so opening the planner
        // can reuse it instead of rebuilding.
        lastPlanSignature = planInputSignature(state)
        updateTodayQuestionProgress()
    }

    // Serializes the streak reconciliation — it reads state, persists settings
    // and may award XP, so two concurrent refreshes (Default pool) must never
    // both see "today not yet hit" and double-award a milestone.
    //
    // A nested object (not `Any()`) is used as the monitor: an `Any()` allocated
    // ONLY to be locked can be optimized away in release builds (R8/ART), which
    // crashes with "synchronize operation on a null object" at startup. A Kotlin
    // object is a real singleton class instance that can never be null.
    private object QuestionStreakLock

    // Guards auto day-completion so concurrent read/exam/refresh paths can't
    // both fire completePlanDay (which would double-award streak XP).
    @Volatile
    private var isAutoCompletingDay = false

    /**
     * Snapshot of the topics assigned to TODAY (leaf " > "-joined keys). The
     * plan drops a topic from today's row the moment it is completed, but the
     * questions read from it still count toward today's counter — so we remember
     * the original assignment for the day (union with any refreshed plan row)
     * instead of trusting the live plan row alone.
     */
    private var todayPlanTopicKeys: Pair<String, Set<String>>? = null

    /**
     * Question-target adapter: recompute how many questions were solved today
     * vs today's plan-day target, and maintain the separate "questions solved"
     * streak (consecutive days the target was met). Runs on every plan refresh
     * and after every exam, so the "🚀 +N" extra-credit badge and the streak stay
     * live. Reaching a 7/30/60/100-day question-streak milestone celebrates via
     * the global confetti overlay.
     *
     * NO DOUBLE COUNTING: solved = distinct questions read ∪ practiced today,
     * and only questions that belong to TODAY'S plan topics count (reading or
     * practicing other topics, or browsing the question bank, shows up only in
     * the global tracker totals — never in the day's syllabus counter).
     */
    /**
     * Distinct question ids read on [today] that count toward the plan day.
     *
     * Two independent matches are unioned so a read can never be dropped due to
     * path-key spelling differences:
     *  - [snapshotKeys]: the dated log's topic keys (joined " > " strings) that
     *    were assigned to today's plan topics (kept even after the rebuilt plan
     *    drops completed topics).
     *  - [livePaths]: today's current plan topic paths — any of today's reads
     *    whose question id belongs to one of these paths also counts.
     * When there is no plan today (revision/empty day, no plan), every read
     * today counts so the target stays reachable.
     */
    private fun readIdsForTodayPlan(
        today: String,
        snapshotKeys: Set<String>,
        livePaths: List<List<String>>
    ): Set<String> {
        if (snapshotKeys.isEmpty() && livePaths.isEmpty()) {
            return repository.getReadQuestionIdsByDate(today)
        }
        val keyMatched = repository.getReadQuestionIdsByTopics(today, snapshotKeys)
        // Real-topic reads today (question-bank browse lands in the unknown
        // bucket and must not count toward the plan). Guarding on emptiness here
        // skips the per-path ID lookups entirely until the user actually reads
        // something — keeps the first read-tap of a session free of DB scans.
        val realReads = repository.getReadQuestionIdsByDateExcludingUnknown(today)
        if (realReads.isEmpty()) return keyMatched
        val livePathIds = livePaths.flatMap { repository.getQuestionIdsByPath(it) }.toSet()
        if (livePathIds.isEmpty()) return keyMatched
        return keyMatched + realReads.filter { it in livePathIds }
    }

    private fun updateTodayQuestionProgress() {
        val state = _uiState.value
        val sdf = SimpleDateFormat("yyyy-MM-dd", Locale.getDefault())
        val today = sdf.format(Date())
        val todayDay = state.studyPlan?.days?.firstOrNull { it.date == today }

        // The day-topic snapshot and the streak update share the same lock: both
        // are read-modify-write on shared state, and this function runs from the
        // main thread (reads) and Dispatchers.Default (plan refresh) at once.
        var topicKeys: Set<String>
        synchronized(QuestionStreakLock) {
            // Today's eligible topic keys — remember the day's original
            // assignment even after completed topics drop out of the rebuilt
            // plan row (the union below keeps them credit-worthy all day).
            val liveTodayKeys = todayDay?.topicPaths?.map { it.joinToString(" > ") }?.toSet().orEmpty()
            todayPlanTopicKeys = if (todayPlanTopicKeys?.first != today) {
                today to liveTodayKeys
            } else if (liveTodayKeys.isNotEmpty()) {
                today to (todayPlanTopicKeys!!.second + liveTodayKeys)
            } else {
                todayPlanTopicKeys
            }
            topicKeys = todayPlanTopicKeys?.second.orEmpty()
        }
        // Revision days (and days with no plan) carry no topics — count every
        // distinct question read/practiced today so the target stays reachable.
        val filterByTopics = topicKeys.isNotEmpty()

        // Practiced: DISTINCT question ids answered today in exams generated
        // from one of today's plan topics (no duplicates across exams).
        val practicedIds = mutableSetOf<String>()
        state.examHistory.filter { it.date.startsWith(today) }.forEach { r ->
            val key = r.topicPath?.joinToString(" > ")
            if (!filterByTopics || (key != null && key in topicKeys)) {
                practicedIds.addAll(r.correctIds)
                practicedIds.addAll(r.wrongIds)
                practicedIds.addAll(r.skippedIds)
            }
        }

        // Read: DISTINCT question ids read today that count toward the plan day.
        // Matched BOTH by the dated log's topic key AND by question-id
        // membership in today's plan topic paths — so a read made from the
        // syllabus drill-down (whose path spelling can differ from the plan's)
        // still counts toward today's solved counter instead of silently
        // dropping out.
        val readIds = readIdsForTodayPlan(today, topicKeys, todayDay?.topicPaths.orEmpty())

        // solved = practiced ∪ read — a question read AND practiced counts once.
        // The split shows read-only, so practiced + read == solved exactly.
        val practiced = practicedIds.size
        val readOnly = (readIds - practicedIds).size
        val solved = practiced + readOnly
        val rawProgress = isr.offlineproject.bcsguru.service.StudyPlanEngine
            .questionTargetProgress(todayDay, solved)
        val actualTopicTarget = todayDay?.topicPaths
            ?.takeIf { it.isNotEmpty() }
            ?.sumOf { repository.getQuestionsCountByPath(it) }
            ?: 0
        val effectiveTarget = if (actualTopicTarget > 0) actualTopicTarget else rawProgress.target
        val progress = rawProgress.copy(
            target = effectiveTarget,
            extra = (solved - effectiveTarget).coerceAtLeast(0),
            practiced = practiced,
            read = readOnly
        )

        synchronized(QuestionStreakLock) {
            val wasHitToday = state.userSettings.questionTargetDates.contains(today)
            val eligible = progress.target > 0 && progress.solved >= progress.target
            val newDates = when {
                eligible && !wasHitToday -> state.userSettings.questionTargetDates + today
                !eligible && wasHitToday -> state.userSettings.questionTargetDates - today
                else -> state.userSettings.questionTargetDates
            }
            val (streak, best) = isr.offlineproject.bcsguru.service.StudyPlanEngine.planDayStreak(newDates)

            _uiState.update {
                it.copy(
                    todayQuestionProgress = progress,
                    userSettings = it.userSettings.copy(questionTargetDates = newDates),
                    questionStreak = streak,
                    questionBestStreak = best
                )
            }
            if (newDates != state.userSettings.questionTargetDates) {
                repository.saveSettings(_uiState.value.userSettings)
            }

            // Celebrate when TODAY newly completes a question-streak milestone.
            if (eligible && !wasHitToday && streak > 0) {
                val reward = isr.offlineproject.bcsguru.service.StudyPlanEngine.questionTargetMilestone(streak)
                if (reward.milestoneXp > 0) {
                    addXp(reward.milestoneXp)
                    _uiState.update {
                        it.copy(milestoneCelebration = isr.offlineproject.bcsguru.model.MilestoneCelebration(
                            type = isr.offlineproject.bcsguru.model.MilestoneType.QUESTION_TARGET,
                            milestoneDay = reward.milestoneDay,
                            baseXp = reward.baseXp,
                            milestoneXp = reward.milestoneXp,
                            milestoneLabel = reward.milestoneLabel ?: "",
                            bestStreak = best
                        ))
                    }
                }
            }
        }
        // Auto day-completion: no manual "দিন সম্পন্ন করুন" button — the day
        // completes itself when the criteria are met (see below).
        autoCompleteTodayIfEligible()
        // Daily XP-challenge goals (solved/read today) update with this same
        // progress signal — claim their rewards right here, idempotently.
        checkXpTaskRewards()
    }

    /**
     * Auto day-completion. A plan day is complete when the user has read
     * >= 90% of the day's questions (attributed to today's plan topics), OR
     * took a Live exam today and scored >= 95% (the fallback when reading is
     * not complete). Runs after every read, exam and plan refresh.
     */
    private fun autoCompleteTodayIfEligible() {
        if (isAutoCompletingDay) return
        val state = _uiState.value
        val sdf = SimpleDateFormat("yyyy-MM-dd", Locale.getDefault())
        val today = sdf.format(Date())
        val todayDay = state.studyPlan?.days?.firstOrNull { it.date == today } ?: return
        // A day with neither topics nor exam sets can't be completed; set-only
        // days (all syllabus topics exhausted, bank sets remain) still can.
        if (todayDay.isRevisionDay || (todayDay.topicCount == 0 && !todayDay.hasExamSets())) return
        if (today in state.userSettings.completedPlanDays) return

        // 90% reading rule: distinct questions read today from today's plan
        // topics vs the total questions those topics contain. Uses the same
        // key ∪ id matching as the solved counter so the day auto-completes at
        // exactly the moment the planner's counter says it should.
        val topicKeys = todayDay.topicPaths.map { it.joinToString(" > ") }.toSet()
        val totalQuestions = todayDay.topicPaths.sumOf { repository.getQuestionsCountByPath(it) }
        val readCount = readIdsForTodayPlan(today, topicKeys, todayDay.topicPaths).size
        val readingComplete = totalQuestions > 0 && readCount * 100 >= totalQuestions * 90
        // Set-only days complete via their bank sets (topics are exhausted but
        // exam sets remain scheduled — without this the streak would break).
        val setPaths = todayDay.examSetPaths.orEmpty()
        val setReadingComplete = if (setPaths.isNotEmpty() && todayDay.topicCount == 0) {
            val setKeys = setPaths.map { it.joinToString(" > ") }.toSet()
            val setTotal = setPaths.sumOf { repository.getQuestionsCountByPath(it) }
            val setRead = readIdsForTodayPlan(today, setKeys, setPaths).size
            setTotal > 0 && setRead * 100 >= setTotal * 90
        } else false

        // Live-exam fallback: >= 95% in a Live exam finished today.
        val livePass = state.examHistory.any {
            it.date.startsWith(today) && it.mode == "Live" &&
                it.total > 0 && it.score / it.total >= 0.95
        }

        if (!readingComplete && !setReadingComplete && !livePass) return

        isAutoCompletingDay = true
        try {
            completePlanDay(todayDay)
        } finally {
            isAutoCompletingDay = false
        }
    }

    fun toggleAjkerPoraCompletion(topicPath: List<String>) {
        val sdf = java.text.SimpleDateFormat("yyyy-MM-dd", java.util.Locale.getDefault())
        val today = sdf.format(java.util.Date())
        val pathKey = "$today|${topicPath.joinToString(">")}"
        val syllabusKey = topicPath.joinToString(" > ")

        // Toggle off the CURRENT state and persist synchronously (same pattern as
        // toggleSyllabusCompletion/completePlanDay). Launching the save on the IO
        // pool with captured snapshots let rapid taps persist out of order, so the
        // mark was silently lost (or counts drifted) after a restart.
        val state = _uiState.value
        val isCurrentlyDone = state.completedAjkerPoraToday.contains(pathKey) ||
            state.readTopicPaths.contains(syllabusKey)

        val newAjker = if (isCurrentlyDone) state.completedAjkerPoraToday - pathKey
                       else state.completedAjkerPoraToday + pathKey
        val newRead = if (isCurrentlyDone) state.readTopicPaths - syllabusKey
                      else state.readTopicPaths + syllabusKey

        _uiState.update {
            it.copy(
                completedAjkerPoraToday = newAjker,
                readTopicPaths = newRead
            )
        }
        repository.saveCompletedAjkerPora(newAjker)
        repository.saveReadTopicPaths(newRead)

        refreshRecommendedTopics()
    }

    fun getStudyDayNumber(): Int {
        val startDate = _uiState.value.userSettings.studyPlanStartDate ?: return 0
        return try {
            val sdf = java.text.SimpleDateFormat("yyyy-MM-dd", java.util.Locale.getDefault())
            val start = sdf.parse(startDate) ?: return 0
            val now = java.util.Date()
            val diff = now.time - start.time
            (diff / (1000 * 60 * 60 * 24)).toInt() + 1
        } catch (_: Exception) { 0 }
    }

    private fun getRecentlyStudiedSubjects(): Set<String> {
        val sdf = java.text.SimpleDateFormat("yyyy-MM-dd", java.util.Locale.getDefault())
        val cal = Calendar.getInstance()
        val recentDays = (1..3).map {
            cal.add(Calendar.DAY_OF_YEAR, -1)
            sdf.format(cal.time)
        }
        return _uiState.value.examHistory
            .filter { result -> recentDays.any { day -> result.date.startsWith(day) } }
            .map { it.subject }
            .toSet()
    }

    private fun findUnfinishedTopicPaths(node: SyllabusNode, currentPath: List<String>, limit: Int): List<List<String>> {
        val fullPath = currentPath + node.title
        val result = mutableListOf<List<String>>()
        
        if (node.isTopic) {
            if (!isSyllabusPathCompleted(fullPath)) {
                result.add(fullPath)
            }
        } else {
            node.children?.forEach { child ->
                if (result.size < limit) {
                    val subResults = findUnfinishedTopicPaths(child, fullPath, limit - result.size)
                    result.addAll(subResults)
                }
            }
        }
        return result
    }

    // --- Caching & Progressive Loading ---

    fun loadDirectoryStats(nodes: List<SyllabusNode>, parentPath: List<String>) {
        if (_uiState.value.isLoadingStats) return

        viewModelScope.launch(kotlinx.coroutines.Dispatchers.Default) {
             _uiState.update { it.copy(isLoadingStats = true) }
             
             val newStats = _uiState.value.pathProgress.toMutableMap()
             
             nodes.forEach { node ->
                 val fullPath = parentPath + node.title
                 val pathKey = fullPath.joinToString(">")
                 
                 // Only calculate if not already cached
                 if (!newStats.containsKey(pathKey)) {
                     val stats = getSyllabusNodeProgress(fullPath)
                     newStats[pathKey] = stats
                 }
             }
             
             _uiState.update { 
                 it.copy(
                     pathProgress = newStats,
                     isLoadingStats = false
                 ) 
             }
        }
    }

    fun loadJobStats(categories: List<String>) {
        if (_uiState.value.isLoadingStats) return

        viewModelScope.launch(kotlinx.coroutines.Dispatchers.Default) {
             _uiState.update { it.copy(isLoadingStats = true) }
             val newStats = _uiState.value.pathProgress.toMutableMap()
             
             categories.forEach { category ->
                 if (!newStats.containsKey(category)) {
                     val stats = getSubjectProgress(category)
                     newStats[category] = stats
                 }
             }
             
             _uiState.update { 
                 it.copy(
                     pathProgress = newStats,
                     isLoadingStats = false
                 ) 
             }
        }
    }

    fun refreshQuestionBank() {
        viewModelScope.launch(kotlinx.coroutines.Dispatchers.Default) {
            _uiState.update { it.copy(
                isRefreshing = true,
                refreshProgress = 0f,
                refreshProgressMessage = "Starting refresh...",
                isLoadingStats = true
            ) }
            
            repository.clearCache()
            
            // Clear stats cache
            _uiState.update { it.copy(pathProgress = emptyMap()) }
            
            // Rebuild all counts across the entire syllabus tree with progress
            val syllabusTree = _uiState.value.syllabusTree
            repository.rebuildAllCounts(syllabusTree) { progress, label ->
                _uiState.update { it.copy(
                    refreshProgress = progress,
                    refreshProgressMessage = label
                ) }
            }
            
            // Reload current view data
            val currentPath = _uiState.value.syllabusPath
            if (currentPath.isNotEmpty()) {
                loadSyllabus()
                loadQuestionsByPath(currentPath)
            } else {
                loadSyllabus()
            }
            
            _uiState.update { it.copy(
                isLoadingStats = false,
                refreshVersion = it.refreshVersion + 1,
                isRefreshing = false,
                refreshProgress = 1f,
                refreshProgressMessage = "Done!"
            ) }
        }
    }

    fun loadMoreQuestions() {
        val currentCount = _uiState.value.searchResults.size
        val path = _uiState.value.syllabusPath
        if (path.isEmpty()) return

        viewModelScope.launch(kotlinx.coroutines.Dispatchers.Default) {
            val moreQuestions = repository.getQuestionsByPath(path).drop(currentCount).take(50)
            if (moreQuestions.isNotEmpty()) {
                _uiState.update { 
                    it.copy(searchResults = it.searchResults + moreQuestions)
                }
            }
        }
    }

}




