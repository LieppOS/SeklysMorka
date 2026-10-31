package com.seklysmorka.remote.data.dao

import androidx.room.*
import com.seklysmorka.remote.data.entities.CommandLog
import kotlinx.coroutines.flow.Flow

@Dao
interface CommandLogDao {
    @Query("SELECT * FROM command_log ORDER BY timestamp DESC LIMIT 100")
    fun getRecentFlow(): Flow<List<CommandLog>>

    @Insert
    suspend fun insert(log: CommandLog)

    @Query("DELETE FROM command_log WHERE id NOT IN (SELECT id FROM command_log ORDER BY timestamp DESC LIMIT :keep)")
    suspend fun pruneOlderThan(keep: Int)

    @Query("DELETE FROM command_log")
    suspend fun clearAll()
}
