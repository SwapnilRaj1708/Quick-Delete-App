package com.example.swipedeletegallery.data

import android.content.ContentUris
import android.content.Context
import android.net.Uri
import android.os.Build
import android.provider.MediaStore
import com.example.swipedeletegallery.data.model.MediaEntry
import com.example.swipedeletegallery.data.model.MediaKind

object MediaStoreQuery {

    fun loadMedia(
        context: Context,
        bucketId: Long?,
        filter: MediaFilter,
        sort: MediaSort,
        limit: Int = 10_000,
    ): List<MediaEntry> {
        val resolver = context.contentResolver

        val filesUri: Uri = MediaStore.Files.getContentUri(MediaStore.VOLUME_EXTERNAL)

        val projection = arrayOf(
            MediaStore.Files.FileColumns._ID,
            MediaStore.Files.FileColumns.MEDIA_TYPE,
            MediaStore.Files.FileColumns.MIME_TYPE,
            MediaStore.MediaColumns.DISPLAY_NAME,
            MediaStore.Images.Media.BUCKET_ID,
            MediaStore.Images.Media.BUCKET_DISPLAY_NAME,
            MediaStore.Images.Media.DATE_TAKEN,
            MediaStore.MediaColumns.DATE_MODIFIED,
            MediaStore.Video.Media.DURATION,
            MediaStore.MediaColumns.SIZE,
            MediaStore.MediaColumns.RELATIVE_PATH,
        )

        val mediaTypes = buildList {
            if (filter.kinds.contains(MediaKind.Image)) add(MediaStore.Files.FileColumns.MEDIA_TYPE_IMAGE)
            if (filter.kinds.contains(MediaKind.Video)) add(MediaStore.Files.FileColumns.MEDIA_TYPE_VIDEO)
        }

        val selectionParts = ArrayList<String>()
        val args = ArrayList<String>()

        if (mediaTypes.isEmpty()) {
            return emptyList()
        }

        selectionParts += "${MediaStore.Files.FileColumns.MEDIA_TYPE} IN (${mediaTypes.joinToString(",") { "?" }})"
        mediaTypes.forEach { args += it.toString() }

        if (bucketId != null && bucketId != -1L) {
            selectionParts += "${MediaStore.Images.Media.BUCKET_ID} = ?"
            args += bucketId.toString()
        }

        // Filter out pending items where possible.
        if (Build.VERSION.SDK_INT >= 29) {
            selectionParts += "${MediaStore.MediaColumns.IS_PENDING} = 0"
        }

        val selection = selectionParts.joinToString(" AND ")

        val sortOrder = when (sort) {
            MediaSort.NewestFirst -> "${MediaStore.Images.Media.DATE_TAKEN} DESC, ${MediaStore.MediaColumns.DATE_MODIFIED} DESC"
            MediaSort.OldestFirst -> "${MediaStore.Images.Media.DATE_TAKEN} ASC, ${MediaStore.MediaColumns.DATE_MODIFIED} ASC"
            MediaSort.LargestFirst -> "${MediaStore.MediaColumns.SIZE} DESC"
        }

        val items = ArrayList<MediaEntry>(minOf(limit, 1024))

        resolver.query(
            filesUri,
            projection,
            selection,
            args.toTypedArray(),
            sortOrder,
        )?.use { cursor ->
            val idCol = cursor.getColumnIndexOrThrow(MediaStore.Files.FileColumns._ID)
            val typeCol = cursor.getColumnIndexOrThrow(MediaStore.Files.FileColumns.MEDIA_TYPE)
            val mimeCol = cursor.getColumnIndexOrThrow(MediaStore.Files.FileColumns.MIME_TYPE)
            val nameCol = cursor.getColumnIndexOrThrow(MediaStore.MediaColumns.DISPLAY_NAME)
            val bucketIdCol = cursor.getColumnIndexOrThrow(MediaStore.Images.Media.BUCKET_ID)
            val bucketNameCol = cursor.getColumnIndexOrThrow(MediaStore.Images.Media.BUCKET_DISPLAY_NAME)
            val dateTakenCol = cursor.getColumnIndexOrThrow(MediaStore.Images.Media.DATE_TAKEN)
            val dateModCol = cursor.getColumnIndexOrThrow(MediaStore.MediaColumns.DATE_MODIFIED)
            val durationCol = cursor.getColumnIndexOrThrow(MediaStore.Video.Media.DURATION)
            val sizeCol = cursor.getColumnIndexOrThrow(MediaStore.MediaColumns.SIZE)
            val relPathCol = cursor.getColumnIndexOrThrow(MediaStore.MediaColumns.RELATIVE_PATH)

            while (cursor.moveToNext() && items.size < limit) {
                val id = cursor.getLong(idCol)
                val mediaType = cursor.getInt(typeCol)
                val kind = when (mediaType) {
                    MediaStore.Files.FileColumns.MEDIA_TYPE_VIDEO -> MediaKind.Video
                    else -> MediaKind.Image
                }

                val base = when (kind) {
                    MediaKind.Image -> MediaStore.Images.Media.EXTERNAL_CONTENT_URI
                    MediaKind.Video -> MediaStore.Video.Media.EXTERNAL_CONTENT_URI
                }

                val contentUri = ContentUris.withAppendedId(base, id)
                val mimeType = cursor.getString(mimeCol) ?: "application/octet-stream"
                val displayName = cursor.getString(nameCol) ?: id.toString()
                val bId = cursor.getLong(bucketIdCol)
                val bName = cursor.getString(bucketNameCol) ?: "Unknown"

                val dateTaken = cursor.getLong(dateTakenCol).takeIf { it > 0 }
                val dateModSeconds = cursor.getLong(dateModCol).takeIf { it > 0 }
                val dateMillis = dateTaken ?: (dateModSeconds?.times(1000L) ?: 0L)

                val duration = if (kind == MediaKind.Video) cursor.getLong(durationCol).takeIf { it > 0 } else null
                val size = cursor.getLong(sizeCol).coerceAtLeast(0L)
                val relPath = cursor.getString(relPathCol)

                items += MediaEntry(
                    id = id,
                    uri = contentUri,
                    kind = kind,
                    mimeType = mimeType,
                    displayName = displayName,
                    bucketId = bId,
                    bucketName = bName,
                    dateTakenMillis = dateMillis,
                    durationMillis = duration,
                    sizeBytes = size,
                    relativePath = relPath,
                )
            }
        }

        return items
    }
}
