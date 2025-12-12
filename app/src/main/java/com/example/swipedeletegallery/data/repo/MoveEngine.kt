package com.example.swipedeletegallery.data.repo

import android.content.ContentValues
import android.content.Context
import android.os.Build
import android.provider.MediaStore
import com.example.swipedeletegallery.data.queue.PendingMoveEntity

sealed class FlushMovesResult {
    data object Success : FlushMovesResult()

    /**
     * Typically means we couldn't write/move due to missing privileges.
     * The queue is kept so we can retry later.
     */
    data class Blocked(val movedCount: Int, val failedCount: Int) : FlushMovesResult()
}

object MoveEngine {

    fun computeDeletedRelativePath(entity: PendingMoveEntity): String {
        // Use top-level directory when available (DCIM, Pictures, Movies, etc.).
        val baseDir = entity.originalRelativePath
            ?.trim()
            ?.trimStart('/')
            ?.substringBefore('/')
            ?.takeIf { it.isNotBlank() }
            ?: when (entity.kind) {
                "Video" -> "Movies"
                else -> "Pictures"
            }

        val folderName = sanitizeFolderName(entity.bucketName)
        // MediaStore RELATIVE_PATH expects a trailing '/'
        return "$baseDir/DELETED $folderName/"
    }

    fun flushPendingMoves(context: Context, pending: List<PendingMoveEntity>): FlushMovesResult {
        if (pending.isEmpty()) return FlushMovesResult.Success

        // RELATIVE_PATH only exists on API 29+.
        if (Build.VERSION.SDK_INT < 29) {
            return FlushMovesResult.Blocked(movedCount = 0, failedCount = pending.size)
        }

        val resolver = context.contentResolver

        var moved = 0
        var failed = 0

        for (entity in pending) {
            val uri = android.net.Uri.parse(entity.uriString)
            val targetPath = computeDeletedRelativePath(entity)

            try {
                val values = ContentValues().apply {
                    put(MediaStore.MediaColumns.RELATIVE_PATH, targetPath)
                }
                val updated = resolver.update(uri, values, null, null)
                if (updated > 0) {
                    moved++
                } else {
                    // Item missing or not updated; treat as moved so it doesn't block forever.
                    moved++
                }
            } catch (_: SecurityException) {
                failed++
            } catch (_: Throwable) {
                failed++
            }
        }

        return if (failed == 0) FlushMovesResult.Success else FlushMovesResult.Blocked(movedCount = moved, failedCount = failed)
    }

    private fun sanitizeFolderName(raw: String): String {
        val trimmed = raw.trim().ifBlank { "Unknown" }
        // Avoid path separators and other awkward characters.
        return trimmed
            .replace("/", "-")
            .replace("\\\\", "-")
            .replace(":", "-")
            .take(60)
    }
}
