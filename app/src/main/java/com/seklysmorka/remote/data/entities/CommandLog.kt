package com.seklysmorka.remote.data.entities

import androidx.room.Entity
import androidx.room.PrimaryKey

@Entity(tableName = "command_log")
data class CommandLog(
    @PrimaryKey(autoGenerate = true) val id: Long = 0,
    val timestamp: Long = System.currentTimeMillis(),
    val sender: String,
    val commandType: CommandType,
    val success: Boolean,
    val message: String = ""
)
