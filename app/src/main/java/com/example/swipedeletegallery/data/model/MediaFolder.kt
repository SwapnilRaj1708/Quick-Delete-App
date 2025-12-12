package com.example.swipedeletegallery.data.model

import android.net.Uri

data class MediaFolder(
    val bucketId: Long,
    val name: String,
    val coverUri: Uri,
    val count: Int,
)
