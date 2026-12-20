package isr.offlineproject.bcsguru.service

import android.app.NotificationChannel
import android.app.NotificationManager
import android.app.PendingIntent
import android.content.BroadcastReceiver
import android.content.Context
import android.content.Intent
import android.net.Uri
import android.os.Build
import androidx.core.app.NotificationCompat
import com.google.gson.Gson
import isr.offlineproject.bcsguru.MainActivity
import isr.offlineproject.bcsguru.R
import isr.offlineproject.bcsguru.model.UserSettings
import isr.offlineproject.bcsguru.repository.QuestionRepository
import isr.offlineproject.bcsguru.repository.SyllabusRepository
import isr.offlineproject.bcsguru.utils.CSVParser
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import java.io.File

class BcsGuruCsvReceiver : BroadcastReceiver() {

    companion object {
        const val ACTION_IMPORT_CSV = "isr.offlineproject.bcsguru.ACTION_IMPORT_CSV"
        const val CHANNEL_ID = "mcq_import_channel"
        const val CHANNEL_NAME = "MCQ Postman Import"
    }

    override fun onReceive(context: Context, intent: Intent) {
        val action = intent.action ?: return
        if (action != ACTION_IMPORT_CSV && action != Intent.ACTION_SEND) return

        val settingsFile = File(context.filesDir, "settings.json")
        val autoImport = try {
            if (settingsFile.exists()) {
                val settings = Gson().fromJson(settingsFile.readText(), UserSettings::class.java)
                settings?.autoImportMcqPostmanCsv ?: false
            } else {
                false
            }
        } catch (e: Exception) {
            false
        }

        val csvContent = intent.getStringExtra("csv_content")
        val uri = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
            intent.getParcelableExtra(Intent.EXTRA_STREAM, Uri::class.java)
        } else {
            @Suppress("DEPRECATION")
            intent.getParcelableExtra(Intent.EXTRA_STREAM) as? Uri
        }
        val extraSubject = intent.getStringExtra("extra_subject")
        val extraTopic = intent.getStringExtra("extra_topic")
        val extraSubcategory = intent.getStringExtra("extra_subcategory")

        if (!autoImport) {
            // Auto-import is OFF: notify user so they can tap and review/import
            showPendingNotification(context, uri, csvContent, extraSubject, extraSubcategory, extraTopic)
            return
        }

        // Auto-import is ON: Parse and ingest in background!
        val pendingResult = goAsync()
        CoroutineScope(Dispatchers.IO).launch {
            try {
                val inputStream = when {
                    !csvContent.isNullOrBlank() -> csvContent.byteInputStream(Charsets.UTF_8)
                    uri != null -> context.contentResolver.openInputStream(uri)
                    else -> null
                }

                if (inputStream != null) {
                    val questions = CSVParser.parseQuestions(inputStream)
                    if (questions.isNotEmpty()) {
                        val cleanSubject = extraSubject?.replace(Regex("^[০-৯0-9]+\\.\\s*"), "")?.trim() ?: "General"
                        val resolvedTopic = extraTopic?.trim() ?: questions.firstOrNull()?.topic ?: "Imported Topic"

                        val syllabusRepo = SyllabusRepository(context)
                        val matchCache = mutableMapOf<Pair<String, String>, SyllabusRepository.SyllabusTopicMatch?>()
                        val unmatchedPaths = mutableSetOf<List<String>>()

                        val categorizedQuestions = questions.map { q ->
                            val qTopic = q.topic?.trim()?.takeIf { it.isNotBlank() } ?: resolvedTopic
                            val qSubject = if (q.subject != "General" && q.subject.isNotBlank()) q.subject else cleanSubject

                            val match = matchCache.getOrPut(Pair(qSubject, qTopic)) {
                                syllabusRepo.findMatchingTopic(qTopic, qSubject)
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
                                val fallbackSubcat = extraSubcategory?.trim()?.takeIf { it.isNotBlank() } ?: q.subcategory ?: "কাস্টম বিষয়"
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

                        val repo = QuestionRepository(context)
                        repo.addQuestions(categorizedQuestions)

                        // Only register genuinely custom (unmatched) topics in syllabus tree
                        unmatchedPaths.forEach { customPath ->
                            syllabusRepo.addCustomTopic(customPath)
                        }

                        val finalNotificationTopic = categorizedQuestions.firstOrNull()?.topic ?: resolvedTopic
                        val finalNotificationSubject = categorizedQuestions.firstOrNull()?.subject ?: cleanSubject
                        showSuccessNotification(context, categorizedQuestions.size, finalNotificationTopic, finalNotificationSubject)
                    }
                }
            } catch (e: Exception) {
                e.printStackTrace()
            } finally {
                pendingResult.finish()
            }
        }
    }

    private fun showSuccessNotification(context: Context, count: Int, topic: String, subject: String) {
        val nm = context.getSystemService(Context.NOTIFICATION_SERVICE) as NotificationManager
        createChannel(nm)

        val activityIntent = Intent(context, MainActivity::class.java).apply {
            flags = Intent.FLAG_ACTIVITY_NEW_TASK or Intent.FLAG_ACTIVITY_CLEAR_TOP
            putExtra("extra_subject", subject)
            putExtra("extra_topic", topic)
        }
        val pi = PendingIntent.getActivity(
            context,
            System.currentTimeMillis().toInt(),
            activityIntent,
            PendingIntent.FLAG_IMMUTABLE or PendingIntent.FLAG_UPDATE_CURRENT
        )

        val notif = NotificationCompat.Builder(context, CHANNEL_ID)
            .setSmallIcon(R.drawable.ic_notification)
            .setContentTitle("প্রশ্ন স্বয়ংক্রিয়ভাবে যুক্ত হয়েছে")
            .setContentText("MCQ Postman থেকে '$topic' বিষয়ে $count টি প্রশ্ন যুক্ত করা হয়েছে।")
            .setStyle(NotificationCompat.BigTextStyle().bigText("MCQ Postman থেকে '$topic' ($subject) বিষয়ে $count টি প্রশ্ন সফলভাবে ডেটাবেজে যুক্ত হয়েছে। ট্যাপ করে প্রস্তুতি শুরু করুন।"))
            .setAutoCancel(true)
            .setContentIntent(pi)
            .build()

        nm.notify(1002, notif)
    }

    private fun showPendingNotification(
        context: Context,
        uri: Uri?,
        csvContent: String?,
        subject: String?,
        subcategory: String?,
        topic: String?
    ) {
        val nm = context.getSystemService(Context.NOTIFICATION_SERVICE) as NotificationManager
        createChannel(nm)

        val activityIntent = Intent(context, MainActivity::class.java).apply {
            action = Intent.ACTION_SEND
            type = "text/csv"
            uri?.let { putExtra(Intent.EXTRA_STREAM, it) }
            csvContent?.let { putExtra(Intent.EXTRA_TEXT, it) }
            putExtra("extra_subject", subject)
            putExtra("extra_topic", topic)
            putExtra("extra_subcategory", subcategory)
            flags = Intent.FLAG_ACTIVITY_NEW_TASK or Intent.FLAG_ACTIVITY_CLEAR_TOP
        }
        val pi = PendingIntent.getActivity(
            context,
            System.currentTimeMillis().toInt(),
            activityIntent,
            PendingIntent.FLAG_IMMUTABLE or PendingIntent.FLAG_UPDATE_CURRENT
        )

        val topicLabel = topic ?: "নতুন প্রশ্ন"
        val notif = NotificationCompat.Builder(context, CHANNEL_ID)
            .setSmallIcon(R.drawable.ic_notification)
            .setContentTitle("MCQ Postman থেকে নতুন প্রশ্ন এসেছে")
            .setContentText("'$topicLabel' বিষয়ে প্রশ্ন ইমপোর্ট করতে ট্যাপ করুন।")
            .setAutoCancel(true)
            .setContentIntent(pi)
            .build()

        nm.notify(1001, notif)
    }

    private fun createChannel(nm: NotificationManager) {
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
            val channel = NotificationChannel(
                CHANNEL_ID,
                CHANNEL_NAME,
                NotificationManager.IMPORTANCE_DEFAULT
            ).apply {
                description = "Notifications for MCQs received from MCQ Postman"
            }
            nm.createNotificationChannel(channel)
        }
    }
}
