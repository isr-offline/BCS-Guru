package isr.offlineproject.bcsguru.data

import android.content.Context
import android.content.SharedPreferences

/**
 * Remembers the PDF generator's last-used inputs (selection mode, exam name,
 * authority, center and the custom-mode topic picks) so re-generating a paper
 * is a single tap. Small key→value data, so SharedPreferences is the right
 * home — same pattern as [TopicWikiDefaultStore].
 */
object PdfGeneratorPrefs {

    private const val PREFS_NAME = "pdf_generator_prefs"
    private const val KEY_MODE = "selection_mode"
    private const val KEY_EXAM_NAME = "exam_name"
    private const val KEY_AUTHORITY = "authority"
    private const val KEY_CENTER = "center_name"
    private const val KEY_TOPIC_PICKS = "topic_picks"
    private const val KEY_TOTAL_QUESTIONS = "total_questions"
    private const val KEY_SET_COUNT = "set_count"
    private const val KEY_TWO_COLUMN = "two_column"
    private const val KEY_SHOW_WATERMARK = "show_watermark"
    private const val KEY_EXAM_CATEGORY = "exam_category"
    private const val KEY_SELECTED_EXAM = "selected_exam"

    // Topic picks are serialized as "pathItem~pathItem~weight;pathItem~weight;…"
    // — ASCII separators that cannot appear in Bangla topic titles.
    private const val ITEM_SEP = "\u001F"
    private const val PICK_SEP = "\u001E"

    private fun prefs(context: Context): SharedPreferences =
        context.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)

    /** Persists the current generator state (called whenever it changes). */
    fun save(
        context: Context,
        mode: String,
        examName: String,
        authority: String,
        centerName: String,
        topicPicks: List<Pair<List<String>, Int>>,
        totalQuestions: Int,
        setCount: Int,
        isTwoColumn: Boolean,
        showWatermark: Boolean,
        examCategory: String,
        selectedExam: String?
    ) {
        val picks = topicPicks.joinToString(PICK_SEP) { (path, weight) ->
            path.joinToString(ITEM_SEP) + ITEM_SEP + weight
        }
        prefs(context).edit()
            .putString(KEY_MODE, mode)
            .putString(KEY_EXAM_NAME, examName)
            .putString(KEY_AUTHORITY, authority)
            .putString(KEY_CENTER, centerName)
            .putString(KEY_TOPIC_PICKS, picks)
            .putInt(KEY_TOTAL_QUESTIONS, totalQuestions)
            .putInt(KEY_SET_COUNT, setCount)
            .putBoolean(KEY_TWO_COLUMN, isTwoColumn)
            .putBoolean(KEY_SHOW_WATERMARK, showWatermark)
            .putString(KEY_EXAM_CATEGORY, examCategory)
            .putString(KEY_SELECTED_EXAM, selectedExam)
            .apply()
    }

    /** Returns the last-used state, with safe defaults for a first run. */
    fun load(context: Context): PdfGeneratorPrefsData {
        val p = prefs(context)
        val picks = p.getString(KEY_TOPIC_PICKS, "")
            .orEmpty()
            .split(PICK_SEP)
            .filter { it.isNotBlank() }
            .mapNotNull { entry ->
                val parts = entry.split(ITEM_SEP)
                val weight = parts.lastOrNull()?.toIntOrNull() ?: return@mapNotNull null
                val path = parts.dropLast(1).filter { it.isNotBlank() }
                if (path.isEmpty()) null else path to weight
            }
        val category = p.getString(KEY_EXAM_CATEGORY, "BCS") ?: "BCS"
        return PdfGeneratorPrefsData(
            mode = p.getString(KEY_MODE, "model") ?: "model",
            examName = p.getString(KEY_EXAM_NAME, "") ?: "",
            authority = p.getString(KEY_AUTHORITY, "") ?: "",
            centerName = p.getString(KEY_CENTER, "") ?: "",
            topicPicks = picks,
            totalQuestions = p.getInt(KEY_TOTAL_QUESTIONS, 200),
            setCount = p.getInt(KEY_SET_COUNT, 1),
            isTwoColumn = p.getBoolean(KEY_TWO_COLUMN, false),
            showWatermark = p.getBoolean(KEY_SHOW_WATERMARK, true),
            examCategory = if (category in listOf("BCS", "প্রাইমারি", "এনটিআরসিএ", "জব সলিউশন")) category else "BCS",
            selectedExam = p.getString(KEY_SELECTED_EXAM, null)
        )
    }
}

/** Snapshot of the last-used PDF generator configuration. */
data class PdfGeneratorPrefsData(
    val mode: String,
    val examName: String,
    val authority: String,
    val centerName: String,
    val topicPicks: List<Pair<List<String>, Int>>,
    val totalQuestions: Int,
    val setCount: Int,
    val isTwoColumn: Boolean,
    val showWatermark: Boolean,
    val examCategory: String,
    val selectedExam: String?
)

/**
 * Remembers the OMR sheet generator's last-used configuration (exam name,
 * authority, center and the batch counts) so re-generating an answer-sheet
 * batch starts from — and reproduces — the previous run exactly.
 */
object OmrGeneratorPrefs {

    private const val PREFS_NAME = "omr_generator_prefs"
    private const val KEY_EXAM_NAME = "exam_name"
    private const val KEY_AUTHORITY = "authority"
    private const val KEY_CENTER = "center_name"
    private const val KEY_QUESTIONS_PER_PAGE = "questions_per_page"
    private const val KEY_PAGES_PER_STUDENT = "pages_per_student"
    private const val KEY_STUDENT_COUNT = "student_count"
    private const val KEY_REG_DIGITS = "reg_digits"
    private const val KEY_ROLL_DIGITS = "roll_digits"
    private const val KEY_LINEAR_GRID = "linear_grid"
    private const val KEY_GENERATED_ONCE = "generated_once"

    private fun prefs(context: Context): SharedPreferences =
        context.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)

    fun save(
        context: Context,
        examName: String,
        authority: String,
        centerName: String,
        questionsPerPage: Int,
        pagesPerStudent: Int,
        studentCount: Int,
        regDigits: Int,
        rollDigits: Int = regDigits,
        linearGrid: Boolean
    ) {
        prefs(context).edit()
            .putString(KEY_EXAM_NAME, examName)
            .putString(KEY_AUTHORITY, authority)
            .putString(KEY_CENTER, centerName)
            .putInt(KEY_QUESTIONS_PER_PAGE, questionsPerPage)
            .putInt(KEY_PAGES_PER_STUDENT, pagesPerStudent)
            .putInt(KEY_STUDENT_COUNT, studentCount)
            .putInt(KEY_REG_DIGITS, regDigits)
            .putInt(KEY_ROLL_DIGITS, rollDigits)
            .putBoolean(KEY_LINEAR_GRID, linearGrid)
            .apply()
    }

    /** Records that a batch was actually generated — unlocks the one-tap regenerate action. */
    fun markGenerated(context: Context) {
        prefs(context).edit().putBoolean(KEY_GENERATED_ONCE, true).apply()
    }

    fun load(context: Context): OmrGeneratorPrefsData {
        val p = prefs(context)
        val reg = p.getInt(KEY_REG_DIGITS, 6)
        return OmrGeneratorPrefsData(
            examName = p.getString(KEY_EXAM_NAME, "") ?: "",
            authority = p.getString(KEY_AUTHORITY, "") ?: "",
            centerName = p.getString(KEY_CENTER, "") ?: "",
            questionsPerPage = p.getInt(KEY_QUESTIONS_PER_PAGE, 200),
            pagesPerStudent = p.getInt(KEY_PAGES_PER_STUDENT, 1),
            studentCount = p.getInt(KEY_STUDENT_COUNT, 1),
            regDigits = reg,
            rollDigits = p.getInt(KEY_ROLL_DIGITS, reg),
            linearGrid = p.getBoolean(KEY_LINEAR_GRID, false),
            generatedOnce = p.getBoolean(KEY_GENERATED_ONCE, false)
        )
    }
}

/** Snapshot of the last-used OMR sheet configuration. */
data class OmrGeneratorPrefsData(
    val examName: String,
    val authority: String,
    val centerName: String,
    val questionsPerPage: Int,
    val pagesPerStudent: Int,
    val studentCount: Int,
    val regDigits: Int,
    val rollDigits: Int,
    val linearGrid: Boolean,
    val generatedOnce: Boolean
)
