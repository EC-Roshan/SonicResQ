package com.sonicresq.app.data.local

import androidx.room.Dao
import androidx.room.Delete
import androidx.room.Insert
import androidx.room.OnConflictStrategy
import androidx.room.Query
import kotlinx.coroutines.flow.Flow

@Dao
interface EmergencyDao {

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertEmergency(emergency: EmergencyEntity)

    @Query(
        "SELECT * FROM emergency_history ORDER BY timestamp DESC"
    )
    fun getAllEmergencies(): Flow<List<EmergencyEntity>>

    @Query(
        "SELECT * FROM emergency_history WHERE messageId = :messageId LIMIT 1"
    )
    suspend fun getEmergencyById(
        messageId: String
    ): EmergencyEntity?

    @Query(
        "UPDATE emergency_history SET status = :status WHERE messageId = :messageId"
    )
    suspend fun updateStatus(
        messageId: String,
        status: String
    )

    @Delete
    suspend fun deleteEmergency(
        emergency: EmergencyEntity
    )

    @Query("DELETE FROM emergency_history")
    suspend fun deleteAllEmergencies()
}