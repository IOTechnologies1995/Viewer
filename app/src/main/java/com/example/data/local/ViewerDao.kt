package com.example.data.local

import androidx.room.Dao
import androidx.room.Insert
import androidx.room.OnConflictStrategy
import androidx.room.Query
import com.example.data.model.CueMarkerEntity
import com.example.data.model.TapeEntity
import kotlinx.coroutines.flow.Flow

@Dao
interface ViewerDao {
    @Query("SELECT * FROM tapes ORDER BY isFavorite DESC, lastPlayedAt DESC")
    fun observeAllTapes(): Flow<List<TapeEntity>>

    @Query("SELECT * FROM tapes WHERE videoId = :videoId LIMIT 1")
    suspend fun getTape(videoId: String): TapeEntity?

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun upsertTape(tape: TapeEntity)

    @Query(
        "UPDATE tapes SET lastPositionSeconds = :position, durationSeconds = CASE WHEN :duration > 0 THEN :duration ELSE durationSeconds END, lastPlayedAt = :timestamp WHERE videoId = :videoId"
    )
    suspend fun updatePlaybackProgress(
        videoId: String,
        position: Double,
        duration: Double,
        timestamp: Long = System.currentTimeMillis()
    )

    @Query("UPDATE tapes SET loopStartSeconds = :startSec, loopEndSeconds = :endSec WHERE videoId = :videoId")
    suspend fun updateAbLoop(videoId: String, startSec: Double?, endSec: Double?)

    @Query("UPDATE tapes SET playbackSpeed = :speed WHERE videoId = :videoId")
    suspend fun updatePlaybackSpeed(videoId: String, speed: Float)

    @Query("UPDATE tapes SET isFavorite = :favorite WHERE videoId = :videoId")
    suspend fun updateFavorite(videoId: String, favorite: Boolean)

    @Query("DELETE FROM tapes WHERE videoId = :videoId")
    suspend fun deleteTape(videoId: String)

    @Query("SELECT * FROM cue_markers WHERE videoId = :videoId ORDER BY timestampSeconds ASC")
    fun observeCuesForTape(videoId: String): Flow<List<CueMarkerEntity>>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertCue(cue: CueMarkerEntity)

    @Query("DELETE FROM cue_markers WHERE id = :cueId")
    suspend fun deleteCue(cueId: Long)

    @Query("DELETE FROM cue_markers WHERE videoId = :videoId")
    suspend fun deleteCuesForTape(videoId: String)
}
