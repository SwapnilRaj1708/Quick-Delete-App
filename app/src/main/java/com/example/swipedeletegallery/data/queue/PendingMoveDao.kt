package com.example.swipedeletegallery.data.queue

import androidx.room.Dao
import androidx.room.Insert
import androidx.room.OnConflictStrategy
import androidx.room.Query

@Dao
interface PendingMoveDao {

    @Insert(onConflict = OnConflictStrategy.IGNORE)
    suspend fun insert(entity: PendingMoveEntity)

    @Query("SELECT * FROM pending_moves ORDER BY queuedAtMillis ASC")
    suspend fun getAll(): List<PendingMoveEntity>

    @Query("DELETE FROM pending_moves WHERE localId IN (:ids)")
    suspend fun deleteByLocalIds(ids: List<Long>)

    @Query("DELETE FROM pending_moves")
    suspend fun clearAll()

    @Query("SELECT COUNT(*) FROM pending_moves")
    suspend fun count(): Int

    @Query("SELECT EXISTS(SELECT 1 FROM pending_moves WHERE mediaId = :mediaId)")
    suspend fun containsMediaId(mediaId: Long): Boolean
}
