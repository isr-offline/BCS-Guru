package isr.offlineproject.bcsguru.service

import android.content.Context
import androidx.work.CoroutineWorker
import androidx.work.WorkerParameters

/**
 * Background worker that checks for updates silently.
 * Scheduled by AppUpdateChecker.setBackgroundCheckEnabled(true).
 * Runs once per day with NetworkType.CONNECTED constraint.
 * If a new version is found, it posts a system notification.
 */
class UpdateCheckWorker(
    appContext: Context,
    params: WorkerParameters
) : CoroutineWorker(appContext, params) {

    override suspend fun doWork(): Result {
        val checker = AppUpdateChecker(applicationContext)
        val result = checker.checkForUpdates()

        return if (result.hasUpdate && result.manifest != null) {
            // Post notification — user clicks it to go to Settings
            AppUpdateChecker.showUpdateNotification(
                applicationContext,
                result.manifest.versionName
            )
            Result.success()
        } else if (result.error != null && result.error.startsWith("HTTP")) {
            // Server error — retry with backoff
            Result.retry()
        } else {
            // No update or offline — done for now
            Result.success()
        }
    }
}
