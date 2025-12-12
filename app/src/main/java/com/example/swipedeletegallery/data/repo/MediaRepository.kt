package com.example.swipedeletegallery.data.repo

import android.content.Context
import com.example.swipedeletegallery.data.MediaFilter
import com.example.swipedeletegallery.data.MediaSort
import com.example.swipedeletegallery.data.MediaStoreQuery
import com.example.swipedeletegallery.data.model.MediaFolder

class MediaRepository(private val context: Context) {

    fun loadAllMedia(filter: MediaFilter, sort: MediaSort) =
        MediaStoreQuery.loadMedia(context, bucketId = null, filter = filter, sort = sort)

    fun loadBucketMedia(bucketId: Long, filter: MediaFilter, sort: MediaSort) =
        MediaStoreQuery.loadMedia(context, bucketId = bucketId, filter = filter, sort = sort)

    fun loadFolders(filter: MediaFilter, sort: MediaSort): List<MediaFolder> {
        val all = loadAllMedia(filter, sort)
        return all
            .groupBy { it.bucketId }
            .map { (bucketId, items) ->
                val first = items.first()
                MediaFolder(
                    bucketId = bucketId,
                    name = first.bucketName,
                    coverUri = first.uri,
                    count = items.size,
                )
            }
            .sortedByDescending { it.count }
    }
}
