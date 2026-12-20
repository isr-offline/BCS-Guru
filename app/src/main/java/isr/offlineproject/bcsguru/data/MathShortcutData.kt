package isr.offlineproject.bcsguru.data

import android.content.Context
import isr.offlineproject.bcsguru.model.MathShortcut
import org.json.JSONArray

object MathShortcutStore {

    @Volatile
    private var cachedShortcuts: List<MathShortcut>? = null

    @Synchronized
    fun getShortcuts(context: Context): List<MathShortcut> {
        cachedShortcuts?.let { return it }
        return try {
            val jsonString = readAssetJson(context, "math_shortcuts.json")
            val parsed = parseShortcuts(jsonString)
            cachedShortcuts = parsed
            parsed
        } catch (e: Exception) {
            e.printStackTrace()
            emptyList()
        }
    }

    /**
     * Parses the bundled math-shortcut JSON. Kept free of Android dependencies so the
     * shipped data can be validated by unit tests (`MathShortcutDataTest`).
     */
    fun parseShortcuts(jsonString: String): List<MathShortcut> {
        if (jsonString.isEmpty()) return emptyList()
        val jsonArray = JSONArray(jsonString)
        val shortcuts = mutableListOf<MathShortcut>()

        for (i in 0 until jsonArray.length()) {
            val obj = jsonArray.getJSONObject(i)
            val exampleSolution = obj.optString("exampleSolution", "")
            shortcuts.add(
                MathShortcut(
                    id = obj.getString("id"),
                    title = obj.getString("title"),
                    category = obj.getString("category"),
                    formula = obj.getString("formula"),
                    exampleProblem = obj.getString("exampleProblem"),
                    exampleSolution = exampleSolution,
                    answer = obj.optString("answer", "").ifBlank {
                        deriveAnswerFromSolution(exampleSolution)
                    },
                    icon = iconFromName(obj.optString("icon", "Calculate")),
                    color = colorFromString(obj.optString("color", "0xFF64748B"))
                )
            )
        }
        return shortcuts
    }

    /**
     * Fallback for data without an explicit `answer`: the last worked line of the
     * solution is the answer, e.g. `"... = ১৬.৬৬%"` -> `"১৬.৬৬%"`.
     */
    fun deriveAnswerFromSolution(solution: String): String =
        solution.lineSequence()
            .map { it.trim() }
            .filter { it.isNotEmpty() }
            .lastOrNull()
            ?.substringAfterLast("=")
            ?.trim()
            ?.takeIf { it.isNotEmpty() && it != solution.trim() }
            .orEmpty()
}
