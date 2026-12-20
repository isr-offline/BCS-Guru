package isr.offlineproject.bcsguru.utils

import android.app.Activity
import android.app.AlertDialog
import android.content.Context
import android.content.ContextWrapper
import android.content.Intent
import android.net.Uri
import android.widget.Toast
import isr.offlineproject.bcsguru.model.Question
import java.io.InputStream
import java.io.BufferedReader
import java.io.InputStreamReader
import java.util.ArrayList

object CSVParser {
    /**
     * Parses CSV data from an InputStream.
     * Supports:
     * - 11 columns: Subject, Topic, Question, Opt1, Opt2, Opt3, Opt4, CorrectAnswer, Explanation, Difficulty, Importance
     * - 10 columns: Topic, Question, Opt1, Opt2, Opt3, Opt4, CorrectAnswer, Explanation, Difficulty, Importance
     * - 9 columns: Question, Opt1, Opt2, Opt3, Opt4, CorrectAnswer, Explanation, Difficulty, Importance
     */
    fun parseQuestions(inputStream: InputStream): List<Question> {
        val questions = mutableListOf<Question>()
        val reader = BufferedReader(InputStreamReader(inputStream))
        
        try {
            val firstLine = reader.readLine() ?: return emptyList()
            var line: String? = null
            var hasSubjectCol = false
            var hasTopicCol = false
            
            val firstLineParts = parseCsvLine(firstLine)
            val isHeader = firstLine.contains("question", ignoreCase = true) || 
                           firstLine.contains("option", ignoreCase = true) ||
                           firstLine.contains("subject", ignoreCase = true) ||
                           firstLine.contains("topic", ignoreCase = true)
            
            if (isHeader) {
                val col0 = firstLineParts.getOrNull(0)?.lowercase() ?: ""
                val col1 = firstLineParts.getOrNull(1)?.lowercase() ?: ""
                if (col0.contains("subject")) {
                    hasSubjectCol = true
                    if (col1.contains("topic")) hasTopicCol = true
                } else if (col0.contains("topic")) {
                    hasTopicCol = true
                }
                line = reader.readLine()
            } else {
                line = firstLine
                if (firstLineParts.size >= 11) {
                    hasSubjectCol = true
                    hasTopicCol = true
                } else if (firstLineParts.size == 10) {
                    hasTopicCol = true
                }
            }

            while (line != null) {
                if (line.isBlank()) {
                    line = reader.readLine()
                    continue
                }

                val parts = parseCsvLine(line)
                var offset = 0
                var parsedSubject: String? = null
                var parsedTopic: String? = null
                
                if (hasSubjectCol && hasTopicCol && parts.size >= 8) {
                    parsedSubject = parts[0].takeIf { it.isNotBlank() }
                    parsedTopic = parts[1].takeIf { it.isNotBlank() }
                    offset = 2
                } else if (hasTopicCol && parts.size >= 7) {
                    parsedTopic = parts[0].takeIf { it.isNotBlank() }
                    offset = 1
                }
                
                if (parts.size >= offset + 6) {
                    try {
                        val qText = parts[offset]
                        val originalOptions = parts.subList(offset + 1, offset + 5)
                        
                        val rawAns = parts[offset + 5].trim()
                        val originalCorrectIndex = parseCorrectAnswerIndex(rawAns, originalOptions)
                        
                        val indexedOptions = originalOptions.mapIndexed { index, text -> 
                            (index == originalCorrectIndex) to text 
                        }
                        val shuffled = indexedOptions.shuffled()
                        
                        val newOptions = shuffled.map { it.second }
                        val newCorrectIndex = shuffled.indexOfFirst { it.first }

                        val explanation = parts.getOrNull(offset + 6)?.takeIf { it.isNotBlank() } ?: ""
                        
                        val difficultyRaw = parts.getOrNull(offset + 7)?.trim() ?: "Medium"
                        val difficulty = when (difficultyRaw.lowercase()) {
                            "easy" -> "Easy"
                            "medium" -> "Medium"
                            "hard" -> "Hard"
                            else -> "Medium"
                        }
                        
                        val importanceRaw = parts.getOrNull(offset + 8)?.trim()?.lowercase() ?: "n"
                        val importance = when (importanceRaw) {
                            "vvi" -> "Very Very Important"
                            "vi" -> "Very Important"
                            "i" -> "Important"
                            "n" -> "Normal"
                            else -> "Normal"
                        }

                        val cleanSub = parsedSubject?.replace(Regex("^[০-৯0-9]+\\.\\s*"), "")?.trim()

                        questions.add(
                            Question(
                                id = "user_${System.currentTimeMillis()}_${questions.size}",
                                question = qText,
                                options = newOptions,
                                correctAnswer = if (newCorrectIndex >= 0) newCorrectIndex else 0,
                                explanation = explanation,
                                subject = cleanSub ?: "General",
                                difficulty = difficulty,
                                category = cleanSub,
                                subcategory = null,
                                topic = parsedTopic,
                                importance = importance,
                                examName = parsedTopic,
                                examDate = null
                            )
                        )

                    } catch (e: Exception) {
                        e.printStackTrace()
                    }
                }
                line = reader.readLine()
            }
        } catch (e: Exception) {
            e.printStackTrace()
        } finally {
            reader.close()
        }
        
        return questions
    }

    private fun parseCorrectAnswerIndex(rawAns: String, options: List<String>): Int {
        val trimmed = rawAns.trim()
        val num = trimmed.toIntOrNull()
        if (num != null) {
            return (num - 1).coerceIn(0, 3)
        }
        when {
            trimmed.equals("A", ignoreCase = true) || trimmed.contains("ক") -> return 0
            trimmed.equals("B", ignoreCase = true) || trimmed.contains("খ") -> return 1
            trimmed.equals("C", ignoreCase = true) || trimmed.contains("গ") -> return 2
            trimmed.equals("D", ignoreCase = true) || trimmed.contains("ঘ") -> return 3
        }
        val matchIndex = options.indexOfFirst { it.trim().equals(trimmed, ignoreCase = true) }
        if (matchIndex in 0..3) return matchIndex
        return 0
    }

    private fun parseCsvLine(line: String): List<String> {
        val result = mutableListOf<String>()
        var current = StringBuilder()
        var inQuotes = false
        
        for (char in line) {
            when {
                char == '\"' -> inQuotes = !inQuotes
                char == ',' && !inQuotes -> {
                    result.add(current.toString().trim())
                    current = StringBuilder()
                }
                else -> current.append(char)
            }
        }
        result.add(current.toString().trim())
        return result
    }

    fun parseDailyDoses(inputStream: InputStream, defaultType: isr.offlineproject.bcsguru.model.DoseType): List<isr.offlineproject.bcsguru.model.DailyDose> {
        val doses = mutableListOf<isr.offlineproject.bcsguru.model.DailyDose>()
        val reader = BufferedReader(InputStreamReader(inputStream))
        
        try {
            // Skip header
            val firstLine = reader.readLine() ?: return emptyList()
            var line: String? = if (firstLine.contains("Title", ignoreCase = true)) {
                reader.readLine()
            } else {
                firstLine
            }

            while (line != null) {
                if (line.isBlank()) {
                    line = reader.readLine()
                    continue
                }

                val parts = parseCsvLine(line)
                if (parts.size >= 2) { // At least Title and Content
                    try {
                        val title = parts[0].trim()
                        val content = parts[1].trim()
                        val subContent = parts.getOrNull(2)?.takeIf { it.isNotBlank() }
                        val explanation = parts.getOrNull(3)?.takeIf { it.isNotBlank() }

                        doses.add(
                            isr.offlineproject.bcsguru.model.DailyDose(
                                id = "user_dose_${System.currentTimeMillis()}_${doses.size}",
                                type = defaultType,
                                title = title,
                                content = content,
                                subContent = subContent,
                                explanation = explanation,
                                category = defaultType.getCategory()
                            )
                        )
                    } catch (e: Exception) {
                        e.printStackTrace()
                    }
                }
                line = reader.readLine()
            }
        } catch (e: Exception) {
            e.printStackTrace()
        } finally {
            reader.close()
        }
        
        return doses
    }
}

object McqPostmanUtils {
    const val MCQ_POSTMAN_PACKAGE = "isr.offline.mcqpostman"
    const val ACTION_GENERATE_TOPIC_CSV = "isr.offline.mcqpostman.ACTION_GENERATE_TOPIC_CSV"
    const val DOWNLOAD_URL = "https://github.com/isr-offline/MCQ-Postman/releases"

    /**
     * Checks whether MCQ Postman is installed on the device.
     */
    fun isMcqPostmanInstalled(context: Context): Boolean {
        return try {
            val pm = context.packageManager
            pm.getPackageInfo(MCQ_POSTMAN_PACKAGE, 0)
            true
        } catch (e: Exception) {
            false
        }
    }

    /**
     * Opens the MCQ Postman GitHub Releases page in external browser.
     */
    fun openDownloadPage(context: Context) {
        val intent = Intent(Intent.ACTION_VIEW, Uri.parse(DOWNLOAD_URL)).apply {
            addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
        }
        try {
            context.startActivity(intent)
        } catch (e: Exception) {
            Toast.makeText(context, "ব্রাউজার খোলা সম্ভব হয়নি: $DOWNLOAD_URL", Toast.LENGTH_LONG).show()
        }
    }

    /**
     * Native Android AlertDialog fallback if Compose dialog isn't handling it.
     */
    fun showInstallDialogFallback(context: Context) {
        var activity: Activity? = null
        var ctx = context
        while (ctx is ContextWrapper) {
            if (ctx is Activity) {
                activity = ctx
                break
            }
            ctx = ctx.baseContext
        }

        if (activity != null && !activity.isFinishing) {
            AlertDialog.Builder(activity)
                .setTitle("MCQ Postman প্রয়োজন")
                .setMessage("টপিকের জন্য স্বয়ংক্রিয়ভাবে MCQ তৈরি বা সরাসরি CSV ইম্পোর্ট করতে 'MCQ Postman' অ্যাপটি ইনস্টল থাকা প্রয়োজন।\n\nGitHub Releases থেকে অ্যাপটি ডাউনলোড করতে চান?")
                .setPositiveButton("ডাউনলোড করুন") { _, _ ->
                    openDownloadPage(activity)
                }
                .setNegativeButton("বাতিল", null)
                .show()
        } else {
            Toast.makeText(
                context,
                "MCQ Postman অ্যাপটি পাওয়া যায়নি। ডাউনলোড করুন: $DOWNLOAD_URL",
                Toast.LENGTH_LONG
            ).show()
        }
    }

    /**
     * Dispatches an Intent to MCQ Postman with the syllabus topic hierarchy.
     * Hierarchy extras:
     * - extra_subject: Subject name (e.g. "বাংলা ভাষা ও সাহিত্য")
     * - extra_subcategory: Intermediate category if available
     * - extra_topic: Leaf topic name (e.g. "ধ্বনি", "নোবেল পুরষ্কার")
     * - extra_topic_path: Full breadcrumb list of strings
     * - extra_topic_path_str: Formatted breadcrumb path
     */
    fun launchMcqPostmanForTopic(
        context: Context,
        path: List<String>,
        onNotInstalled: (() -> Unit)? = null
    ) {
        if (path.isEmpty()) return

        if (!isMcqPostmanInstalled(context)) {
            if (onNotInstalled != null) {
                onNotInstalled()
            } else {
                showInstallDialogFallback(context)
            }
            return
        }

        val subject = path.first()
        val topic = path.last()
        val subcategory = if (path.size > 2) path[path.size - 2] else if (path.size > 1) path[1] else ""
        val fullPathStr = path.joinToString(" > ")

        val mcqIntent = Intent(ACTION_GENERATE_TOPIC_CSV).apply {
            setPackage(MCQ_POSTMAN_PACKAGE)
            putExtra("extra_subject", subject)
            putExtra("extra_subcategory", subcategory)
            putExtra("extra_topic", topic)
            putStringArrayListExtra("extra_topic_path", ArrayList(path))
            putExtra("extra_topic_path_str", fullPathStr)
            addFlags(Intent.FLAG_ACTIVITY_NEW_TASK or Intent.FLAG_ACTIVITY_CLEAR_TOP)
        }

        try {
            context.startActivity(mcqIntent)
        } catch (e: Exception) {
            val fallbackIntent = Intent(Intent.ACTION_SEND).apply {
                type = "text/plain"
                putExtra(Intent.EXTRA_SUBJECT, subject)
                putExtra(Intent.EXTRA_TEXT, fullPathStr)
                putExtra("extra_subject", subject)
                putExtra("extra_topic", topic)
                setPackage(MCQ_POSTMAN_PACKAGE)
                addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
            }
            try {
                context.startActivity(fallbackIntent)
            } catch (e2: Exception) {
                if (onNotInstalled != null) {
                    onNotInstalled()
                } else {
                    showInstallDialogFallback(context)
                }
            }
        }
    }
}

