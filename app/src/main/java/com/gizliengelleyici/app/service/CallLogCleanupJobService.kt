package com.gizliengelleyici.app.service

import android.Manifest
import android.app.job.JobInfo
import android.app.job.JobParameters
import android.app.job.JobScheduler
import android.app.job.JobService
import android.content.ComponentName
import android.content.Context
import android.content.pm.PackageManager
import com.gizliengelleyici.app.data.BlocklistRepository
import com.gizliengelleyici.app.data.CallLogCleaner
import com.gizliengelleyici.app.data.SharedPreferencesKeyValueStore
import java.util.concurrent.Executors

/**
 * Fallback cleanup job triggered right after a blocked call so that even on OEMs
 * like Samsung One UI that ignore setSkipCallLog(true), the entry is removed from CallLog.
 */
class CallLogCleanupJobService : JobService() {
    @Volatile
    private var cancelled = false

    override fun onStartJob(params: JobParameters): Boolean {
        cancelled = false
        executor.execute {
            try {
                if (hasCallLogPermissions()) {
                    val repo = BlocklistRepository(SharedPreferencesKeyValueStore(this))
                    val blockedSet = repo.getBlockedNumbers().toSet()
                    val cleaner = CallLogCleaner(contentResolver)

                    val firstPass = cleaner.deletePastCallsForSet(blockedSet)
                    if (firstPass == 0 && !cancelled) {
                        Thread.sleep(SECOND_PASS_DELAY_MS)
                        if (!cancelled) {
                            cleaner.deletePastCallsForSet(blockedSet)
                        }
                    }
                }
            } catch (_: SecurityException) {
                // Permission not granted; nothing to clean.
            } catch (_: InterruptedException) {
                // Job cancelled.
            } finally {
                jobFinished(params, false)
            }
        }
        return true
    }

    override fun onStopJob(params: JobParameters): Boolean {
        cancelled = true
        return false
    }

    private fun hasCallLogPermissions(): Boolean {
        return checkSelfPermission(Manifest.permission.READ_CALL_LOG) == PackageManager.PERMISSION_GRANTED &&
            checkSelfPermission(Manifest.permission.WRITE_CALL_LOG) == PackageManager.PERMISSION_GRANTED
    }

    companion object {
        private const val JOB_ID = 4201
        private const val MIN_LATENCY_MS = 1500L
        private const val MAX_DEADLINE_MS = 3500L
        private const val SECOND_PASS_DELAY_MS = 2000L
        private val executor = Executors.newSingleThreadExecutor()

        fun schedule(context: Context) {
            val scheduler = context.getSystemService(JobScheduler::class.java) ?: return
            val component = ComponentName(context, CallLogCleanupJobService::class.java)
            val jobInfo = JobInfo.Builder(JOB_ID, component)
                .setMinimumLatency(MIN_LATENCY_MS)
                .setOverrideDeadline(MAX_DEADLINE_MS)
                .build()
            scheduler.schedule(jobInfo)
        }
    }
}
