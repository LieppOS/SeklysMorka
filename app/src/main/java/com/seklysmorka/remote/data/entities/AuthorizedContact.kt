package com.seklysmorka.remote.data.entities

import androidx.room.Entity
import androidx.room.Index
import androidx.room.PrimaryKey

@Entity(
    tableName = "authorized_contacts",
    indices = [Index(value = ["phoneNumber"], unique = true)]
)
data class AuthorizedContact(
    @PrimaryKey(autoGenerate = true) val id: Long = 0,
    val name: String,
    val phoneNumber: String,
    val canWipe: Boolean = false,
    val enabled: Boolean = true
)
