package com.example.swipedeletegallery.worker

import android.content.Context
import androidx.work.CoroutineWorker
import androidx.work.ExistingWorkPolicy
import androidx.work.OneTimeWorkRequestBuilder
import androidx.work.WorkManager
import androidx.work.WorkerParameters
import com.example.swipedeletegallery.data.repo.MoveEngine
import com.example.swipedeletegallery.data.repo.QueueRepository
import com.example.swipedeletegallery.util.AllFilesAccess

class FlushMovesWorker(
    appContext: Context,
    params: WorkerParameters,
) : CoroutineWorker(appContext, params) {

    override suspend fun doWork(): Result {
        // Only attempt background moves if we have all-files access; otherwise we'd just fail.
        if (!AllFilesAccess.hasAllFilesAccess()) return Result.success()

        val queue = QueueRepository(applicationContext)
        val pending = queue.getPending()
        val result = MoveEngine.flushPendingMoves(applicationContext, pending)
        when (result) {
            is com.example.swipedeletegallery.data.repo.FlushMovesResult.Success -> {
                queue.deleteByLocalIds(pending.map { it.localId })
            }
            is com.example.swipedeletegallery.data.repo.FlushMovesResult.Blocked -> {
                // Keep queue for retry.
            }
        }
        return Result.success()
    }

    companion object {
        private const val UNIQUE_NAME = "flush_moves"

        fun schedule(context: Context) {
            val req = OneTimeWorkRequestBuilder<FlushMovesWorker>().build()
            WorkManager.getInstance(context)
                .enqueueUniqueWork(UNIQUE_NAME, ExistingWorkPolicy.REPLACE, req)
        }
    }
}
