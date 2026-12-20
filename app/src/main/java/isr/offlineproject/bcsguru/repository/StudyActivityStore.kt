package isr.offlineproject.bcsguru.repository

import android.content.Context
import com.google.gson.Gson
import com.google.gson.reflect.TypeToken
import isr.offlineproject.bcsguru.model.StudyActivity
import java.io.File

/**
 * StudyActivityStore — offline persistence for dated study activities
 * (abandoned practice sessions, quick sprints, syllabus/note reading) that the
 * smart calendar consumes. Mirrors the Gson-file pattern of CalendarEventStore.
 */
class StudyActivityStore(private val context: Context) {

    private val gson = Gson()
    private val activitiesFile = File(context.filesDir, "study_activity.json")
    // Keep roughly 14 months of history — plenty for the calendar's range.
    private val maxAgeMillis = 410L * 24 * 60 * 60 * 1000

    /** All activities, insertion order (oldest first). */
    fun getActivities(): List<StudyActivity> {
        if (!activitiesFile.exists()) return emptyList()
        return try {
            val type = object : TypeToken<List<StudyActivity>>() {}.type
            gson.fromJson<List<StudyActivity>>(activitiesFile.readText(), type) ?: emptyList()
        } catch (e: Exception) {
            emptyList()
        }
    }

    /** Append an activity, pruning anything older than the retention window. */
    fun record(activity: StudyActivity) {
        val cutoff = System.currentTimeMillis() - maxAgeMillis
        val current = getActivities()
            .filterNot { it.id == activity.id }
            .filter { it.createdAt >= cutoff }
            .toMutableList()
        current.add(activity)
        try {
            activitiesFile.writeText(gson.toJson(current))
        } catch (e: Exception) {
            e.printStackTrace()
        }
    }

    /**
     * Keep at most ONE activity with the given label (any type): removes the
     * previous entry, then appends [activity] — unless its count is 0, in which
     * case the entry is simply removed (used by the daily "questions read"
     * entry whose count mirrors the dated read log). Atomic file write so
     * rapid read-toggles can't interleave and leave duplicates.
     */
    @Synchronized
    fun upsert(activity: StudyActivity) {
        val cutoff = System.currentTimeMillis() - maxAgeMillis
        val current = getActivities()
            .filterNot { it.label == activity.label }
            .filter { it.createdAt >= cutoff }
            .toMutableList()
        if (activity.count > 0) current.add(activity)
        try {
            activitiesFile.writeText(gson.toJson(current))
        } catch (e: Exception) {
            e.printStackTrace()
        }
    }

    /**
     * Remove READING activities whose label is in [labels] — used by the
     * "mark day complete" undo so reverted topics leave no trace in the feed.
     */
    fun removeByLabels(labels: Set<String>) {
        if (labels.isEmpty()) return
        try {
            val current = getActivities()
                .filterNot { it.type == "READING" && it.label in labels }
            activitiesFile.writeText(gson.toJson(current))
        } catch (e: Exception) {
            e.printStackTrace()
        }
    }

    /** Wipe all activities (used by the history-reset flow). */
    fun clear() {
        try {
            activitiesFile.delete()
        } catch (_: Exception) { }
    }
}
