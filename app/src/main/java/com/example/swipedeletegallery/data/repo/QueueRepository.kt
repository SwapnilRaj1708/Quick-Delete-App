package com.example.swipedeletegallery.data.repo

import android.content.Context
import android.net.Uri
import com.example.swipedeletegallery.data.model.MediaEntry
import com.example.swipedeletegallery.data.queue.AppDatabase
import com.example.swipedeletegallery.data.queue.PendingMoveEntity

class QueueRepository(private val context: Context) {
    private val dao = AppDatabase.get(context).pendingMoveDao()

    suspend fun enqueue(entry: MediaEntry) {
        if (dao.containsMediaId(entry.id)) return
        dao.insert(
            PendingMoveEntity(
                mediaId = entry.id,
                uriString = entry.uri.toString(),
                bucketId = entry.bucketId,
                bucketName = entry.bucketName,
                kind = entry.kind.name,
                mimeType = entry.mimeType,
                originalRelativePath = entry.relativePath,
                queuedAtMillis = System.currentTimeMillis(),
            ),
        )
    }

    suspend fun pendingCount(): Int = dao.count()

    suspend fun getPendingUris(): List<Uri> = dao.getAll().map { Uri.parse(it.uriString) }

    suspend fun getPending(): List<PendingMoveEntity> = dao.getAll()

    suspend fun deleteByLocalIds(ids: List<Long>) {
        if (ids.isEmpty()) return
        dao.deleteByLocalIds(ids)
    }
}
