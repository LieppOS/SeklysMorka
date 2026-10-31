package com.seklysmorka.remote.data.dao

import androidx.room.Dao
import androidx.room.Insert
import androidx.room.Query
import com.seklysmorka.remote.data.entities.LocationTrackPoint
import kotlinx.coroutines.flow.Flow

@Dao
interface LocationTrackDao {
    @Query(
        "SELECT * FROM location_track_points " +
            "WHERE timestamp BETWEEN :startMillis AND :endMillis " +
            "ORDER BY timestamp ASC"
    )
    fun getBetweenFlow(startMillis: Long, endMillis: Long): Flow<List<LocationTrackPoint>>

    @Query(
        "SELECT * FROM location_track_points " +
            "WHERE timestamp BETWEEN :startMillis AND :endMillis " +
            "ORDER BY timestamp ASC"
    )
    suspend fun getBetween(startMillis: Long, endMillis: Long): List<LocationTrackPoint>

    @Query("SELECT * FROM location_track_points ORDER BY timestamp DESC LIMIT 1")
    suspend fun getLatest(): LocationTrackPoint?

    @Insert
    suspend fun insert(point: LocationTrackPoint)

    @Query("DELETE FROM location_track_points WHERE timestamp < :cutoffMillis")
    suspend fun deleteOlderThan(cutoffMillis: Long)

    @Query("DELETE FROM location_track_points")
    suspend fun clearAll()
}
