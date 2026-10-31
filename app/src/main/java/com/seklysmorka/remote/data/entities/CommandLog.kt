package com.seklysmorka.remote.data.entities

import androidx.room.Entity
import androidx.room.Index
import androidx.room.PrimaryKey

@Entity(
    tableName = "command_log",
    indices = [
        Index(value = ["timestamp"]),
        Index(value = ["sender"])
    ]
)
data class CommandLog(
    @PrimaryKey(autoGenerate = true) val id: Long = 0,
    val timestamp: Long = System.currentTimeMillis(),
    val sender: String,
    val commandType: CommandType,
    val success: Boolean,
    val message: String = ""
)
