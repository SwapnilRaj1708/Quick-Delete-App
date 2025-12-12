package com.example.swipedeletegallery.data.queue

import androidx.room.Entity
import androidx.room.PrimaryKey

@Entity(tableName = "pending_moves")
data class PendingMoveEntity(
    @PrimaryKey(autoGenerate = true)
    val localId: Long = 0,
    val mediaId: Long,
    val uriString: String,
    val bucketId: Long,
    val bucketName: String,
    val kind: String,
    val mimeType: String,
    val originalRelativePath: String?,
    val queuedAtMillis: Long,
)
