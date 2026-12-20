package isr.offlineproject.bcsguru.data

import androidx.compose.runtime.Immutable
import android.content.Context
import com.google.gson.Gson
import com.google.gson.reflect.TypeToken
import isr.offlineproject.bcsguru.model.MathShortcut
import java.io.File

/** How a single shortcut has fared in practice: problems attempted vs solved. */
@Immutable
data class MathShortcutProgress(
    val attempted: Int = 0,
    val correct: Int = 0
) {
    /** Accuracy in percent; 0 when nothing has been attempted yet. */
    val accuracy: Int get() = if (attempted == 0) 0 else (correct * 100) / attempted

    val hasAttempts: Boolean get() = attempted > 0

    fun plus(solved: Boolean) = copy(
        attempted = attempted + 1,
        correct = correct + if (solved) 1 else 0
    )

    operator fun plus(other: MathShortcutProgress) = copy(
        attempted = attempted + other.attempted,
        correct = correct + other.correct
    )
}

/**
 * Persists math practice results per shortcut, so progress survives app restarts and
 * the shortcuts screen can show where the user is strong or weak.
 *
 * All arithmetic lives in pure functions that take the progress map as a parameter —
 * the Context-bound wrappers just read/write `filesDir/math_progress.json` — which
 * keeps the aggregation logic unit-testable.
 */
object MathProgressStore {

    private val gson = Gson()
    private val mapType = object : TypeToken<Map<String, MathShortcutProgress>>() {}.type
    @Volatile
    private var memoryCache: Map<String, MathShortcutProgress>? = null

    private fun file(context: Context): File = File(context.filesDir, "math_progress.json")

    @Synchronized
    fun load(context: Context): Map<String, MathShortcutProgress> {
        memoryCache?.let { return it }
        val loaded = try {
            val f = file(context)
            if (!f.exists()) emptyMap() else decode(f.readText())
        } catch (e: Exception) {
            emptyMap()
        }
        memoryCache = loaded
        return loaded
    }

    /** Records one answered problem and returns the updated map. */
    @Synchronized
    fun record(
        context: Context,
        shortcutId: String?,
        solved: Boolean
    ): Map<String, MathShortcutProgress> {
        if (shortcutId.isNullOrBlank()) return load(context)
        val updated = record(load(context), shortcutId, solved)
        memoryCache = updated
        runCatching { file(context).writeText(encode(updated)) }
        return updated
    }

    @Synchronized
    fun reset(context: Context) {
        memoryCache = emptyMap()
        runCatching { file(context).delete() }
    }

    // ------------------------------------------------------------------
    // pure helpers
    // ------------------------------------------------------------------

    fun decode(json: String): Map<String, MathShortcutProgress> = try {
        if (json.isBlank()) emptyMap() else gson.fromJson<Map<String, MathShortcutProgress>>(json, mapType) ?: emptyMap()
    } catch (e: Exception) {
        emptyMap()
    }

    fun encode(progress: Map<String, MathShortcutProgress>): String = gson.toJson(progress)

    fun record(
        progress: Map<String, MathShortcutProgress>,
        shortcutId: String,
        solved: Boolean
    ): Map<String, MathShortcutProgress> {
        val current = progress[shortcutId] ?: MathShortcutProgress()
        return progress + (shortcutId to current.plus(solved))
    }

    /** Total attempted/correct across every shortcut. */
    fun totals(progress: Map<String, MathShortcutProgress>): MathShortcutProgress =
        progress.values.fold(MathShortcutProgress()) { acc, p -> acc + p }

    /** Overall accuracy in percent, or null when nothing has been attempted. */
    fun overallAccuracy(progress: Map<String, MathShortcutProgress>): Int? {
        val totals = totals(progress)
        return if (totals.attempted == 0) null else totals.accuracy
    }

    /** Per-category attempted/correct totals built from the per-shortcut records. */
    fun byCategory(
        progress: Map<String, MathShortcutProgress>,
        shortcuts: List<MathShortcut>
    ): Map<String, MathShortcutProgress> {
        val out = mutableMapOf<String, MathShortcutProgress>()
        shortcuts.forEach { shortcut ->
            val p = progress[shortcut.id] ?: return@forEach
            if (!p.hasAttempts) return@forEach
            val existing = out[shortcut.category] ?: MathShortcutProgress()
            out[shortcut.category] = existing + p
        }
        return out
    }

    /**
     * The category the user does worst in, once enough problems have been answered
     * there. Returns null while there is not enough history to judge.
     */
    fun weakestCategory(
        progress: Map<String, MathShortcutProgress>,
        shortcuts: List<MathShortcut>,
        minAttempts: Int = 4
    ): String? = byCategory(progress, shortcuts)
        .filter { (_, p) -> p.attempted >= minAttempts }
        .minByOrNull { (_, p) -> p.accuracy }
        ?.takeIf { it.value.accuracy < 100 }
        ?.key

    /** Shortcut ids answered at least once and never solved — worth revisiting. */
    fun strugglingShortcutIds(
        progress: Map<String, MathShortcutProgress>,
        limit: Int = 5
    ): List<String> = progress
        .filter { (_, p) -> p.hasAttempts && p.correct == 0 }
        .entries
        .sortedByDescending { it.value.attempted }
        .take(limit)
        .map { it.key }
}
