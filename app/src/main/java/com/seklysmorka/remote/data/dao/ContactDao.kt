package com.seklysmorka.remote.data.dao

import androidx.room.*
import com.seklysmorka.remote.data.entities.AuthorizedContact
import kotlinx.coroutines.flow.Flow

@Dao
interface ContactDao {
    @Query("SELECT * FROM authorized_contacts ORDER BY name")
    fun getAllFlow(): Flow<List<AuthorizedContact>>

    @Query("SELECT * FROM authorized_contacts")
    suspend fun getAll(): List<AuthorizedContact>

    @Query("SELECT * FROM authorized_contacts WHERE phoneNumber = :phone LIMIT 1")
    suspend fun findByPhone(phone: String): AuthorizedContact?

    @Insert
    suspend fun insert(contact: AuthorizedContact)

    @Update
    suspend fun update(contact: AuthorizedContact)

    @Query("UPDATE authorized_contacts SET enabled = :enabled WHERE id = :id")
    suspend fun setEnabled(id: Long, enabled: Boolean)

    @Query("UPDATE authorized_contacts SET canWipe = :canWipe WHERE id = :id")
    suspend fun setCanWipe(id: Long, canWipe: Boolean)

    @Delete
    suspend fun delete(contact: AuthorizedContact)
}
