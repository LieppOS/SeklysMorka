package com.seklysmorka.remote.data.entities

import androidx.room.Entity
import androidx.room.Index
import androidx.room.PrimaryKey

@Entity(
    tableName = "command_configs",
    indices = [
        Index(value = ["commandType"], unique = true),
        Index(value = ["triggerPhrase"], unique = true)
    ]
)
data class CommandConfig(
    @PrimaryKey(autoGenerate = true) val id: Long = 0,
    val commandType: CommandType,
    val triggerPhrase: String,
    val enabled: Boolean = true
)
