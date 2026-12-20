package isr.offlineproject.bcsguru.data

import android.content.Context
import com.google.gson.Gson
import isr.offlineproject.bcsguru.model.UserSettings
import java.io.File

/**
 * Lightweight reader for individual persisted [UserSettings] flags — used by
 * components (like the web-search sheet) that don't hold a ViewModel reference.
 *
 * Settings are stored by QuestionRepository as a Gson-serialized UserSettings
 * in filesDir/settings.json; the single source of truth for writes remains
 * `viewModel.updateSettings(...)` in the Settings screen. Reading directly here
 * keeps the sheet's toggle check dependency-free and always in sync with what
 * the user last saved. Falls back to the model default when the file is
 * missing or unreadable.
 */
object UserSettingsStore {

    private val gson = Gson()

    private fun settingsFile(context: Context): File = File(context.filesDir, "settings.json")

    /** Whether selecting text in the web sheet should auto-save as the explanation. */
    fun autoSaveExplanationEnabled(context: Context): Boolean {
        val file = settingsFile(context)
        if (!file.exists()) return true
        return try {
            gson.fromJson(file.readText(), UserSettings::class.java)
                ?.autoSaveExplanation ?: true
        } catch (e: Exception) {
            true
        }
    }

    /**
     * Whether the "copy explanation" button should be shown next to explanation
     * texts (developer option, default OFF). Falls back to false when the file
     * is missing or unreadable, so the copy affordance stays hidden by default.
     */
    fun showCopyExplanationEnabled(context: Context): Boolean {
        val file = settingsFile(context)
        if (!file.exists()) return false
        return try {
            gson.fromJson(file.readText(), UserSettings::class.java)
                ?.showCopyExplanation ?: false
        } catch (e: Exception) {
            false
        }
    }

    /** Whether Developer Options are currently unlocked/enabled. */
    fun isDeveloperModeEnabled(context: Context): Boolean {
        val file = settingsFile(context)
        if (!file.exists()) return false
        return try {
            gson.fromJson(file.readText(), UserSettings::class.java)
                ?.developerOptionsUnlocked ?: false
        } catch (e: Exception) {
            false
        }
    }

    /** Effective search engine for the Learning WebSheet. */
    fun getEffectiveLearningSearchEngine(context: Context): String {
        val file = settingsFile(context)
        if (!file.exists()) return "google"
        return try {
            val settings = gson.fromJson(file.readText(), UserSettings::class.java)
            settings?.effectiveLearningEngine() ?: "google"
        } catch (e: Exception) {
            "google"
        }
    }

    /** Effective search engine for the Global floating search bar. */
    fun getEffectiveGlobalSearchEngine(context: Context): String {
        val file = settingsFile(context)
        if (!file.exists()) return "google"
        return try {
            val settings = gson.fromJson(file.readText(), UserSettings::class.java)
            settings?.effectiveGlobalEngine() ?: "google"
        } catch (e: Exception) {
            "google"
        }
    }
}
