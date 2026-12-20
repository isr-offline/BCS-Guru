package isr.offlineproject.bcsguru.model

import java.util.UUID

/**
 * A lightweight, date-stamped study activity record consumed by the smart
 * calendar. Captures activity that never produces a full [QuizResult] entry:
 * an abandoned practice/quick-sprint session (questions answered but the exam
 * was exited early) or a topic/syllabus item marked as read.
 *
 * Persisted offline via StudyActivityStore (study_activity.json).
 */
data class StudyActivity(
    val id: String = UUID.randomUUID().toString(),
    val date: String,          // yyyy-MM-dd HH:mm
    val type: String,          // "PRACTICE" | "SPRINT" | "READING"
    val label: String,         // subject for practice/sprint, topic path for reading
    val count: Int = 0,        // questions answered (practice/sprint) or 0 (reading)
    val durationMinutes: Int = 0, // real reading minutes (READING); 0 = legacy estimate
    val createdAt: Long = System.currentTimeMillis()
)
