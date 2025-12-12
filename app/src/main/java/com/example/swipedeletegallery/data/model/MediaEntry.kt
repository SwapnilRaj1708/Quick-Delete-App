package com.example.swipedeletegallery.data.model

import android.net.Uri

data class MediaEntry(
    val id: Long,
    val uri: Uri,
    val kind: MediaKind,
    val mimeType: String,
    val displayName: String,
    val bucketId: Long,
    val bucketName: String,
    val dateTakenMillis: Long,
    val durationMillis: Long?,
    val sizeBytes: Long,
    val relativePath: String?,
)
