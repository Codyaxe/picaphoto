package com.picaphoto.work

import android.content.Context
import androidx.work.Constraints
import androidx.work.ExistingPeriodicWorkPolicy
import androidx.work.ExistingWorkPolicy
import androidx.work.OneTimeWorkRequestBuilder
import androidx.work.PeriodicWorkRequestBuilder
import androidx.work.WorkInfo
import androidx.work.WorkManager
import androidx.work.workDataOf
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.map
import java.util.concurrent.TimeUnit

class IndexingScheduler(context: Context) {

    private val workManager = WorkManager.getInstance(context.applicationContext)

    companion object {
        const val PERIODIC_WORK_NAME = "picaphoto_periodic_index"
        const val ONE_TIME_WORK_NAME = "picaphoto_on_open_index"
    }

    fun schedulePeriodic(chargingOnly: Boolean) {
        val constraints = Constraints.Builder()
            .setRequiresCharging(chargingOnly)
            .setRequiresBatteryNotLow(true)
            .build()

        val request = PeriodicWorkRequestBuilder<IndexingWorker>(
            repeatInterval = 15L,
            repeatIntervalTimeUnit = TimeUnit.MINUTES,
        )
            .setConstraints(constraints)
            .build()

        workManager.enqueueUniquePeriodicWork(
            PERIODIC_WORK_NAME,
            ExistingPeriodicWorkPolicy.UPDATE,
            request,
        )
    }

    fun triggerImmediateScan(
        chargingOnly: Boolean,
        ignorePause: Boolean = false,
        replaceExisting: Boolean = false,
    ) {
        val constraints = Constraints.Builder()
            .setRequiresCharging(chargingOnly)
            .build()

        val request = OneTimeWorkRequestBuilder<IndexingWorker>()
            .setConstraints(constraints)
            .setInputData(workDataOf(IndexingWorker.KEY_FORCE_IGNORE_PAUSE to ignorePause))
            .build()

        workManager.enqueueUniqueWork(
            ONE_TIME_WORK_NAME,
            if (replaceExisting) ExistingWorkPolicy.REPLACE else ExistingWorkPolicy.KEEP,
            request,
        )
    }

    fun cancelActiveIndexing() {
        workManager.cancelUniqueWork(ONE_TIME_WORK_NAME)
        workManager.cancelUniqueWork(PERIODIC_WORK_NAME)
    }

    fun observeOneTimeWork(): Flow<WorkInfo?> =
        workManager.getWorkInfosForUniqueWorkFlow(ONE_TIME_WORK_NAME)
            .map { infos -> infos.firstOrNull() }
}
