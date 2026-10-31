package com.seklysmorka.remote.data.dao

import androidx.room.*
import com.seklysmorka.remote.data.entities.CommandConfig
import com.seklysmorka.remote.data.entities.CommandType
import kotlinx.coroutines.flow.Flow

@Dao
interface CommandConfigDao {
    @Query("SELECT * FROM command_configs ORDER BY commandType")
    fun getAllFlow(): Flow<List<CommandConfig>>

    @Query("SELECT * FROM command_configs ORDER BY commandType")
    suspend fun getAll(): List<CommandConfig>

    @Query("SELECT * FROM command_configs WHERE enabled = 1")
    suspend fun getEnabled(): List<CommandConfig>

    @Query("SELECT * FROM command_configs WHERE commandType = :type LIMIT 1")
    suspend fun getByType(type: CommandType): CommandConfig?

    @Insert
    suspend fun insert(config: CommandConfig)

    @Update
    suspend fun update(config: CommandConfig)

    @Query("SELECT COUNT(*) FROM command_configs")
    suspend fun count(): Int
}
