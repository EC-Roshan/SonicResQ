package com.sonicresq.app.data.local

import androidx.room.Entity
import androidx.room.PrimaryKey

@Entity(tableName = "emergency_history")
data class EmergencyEntity(

    @PrimaryKey
    val messageId: String,

    val type: String,

    val severity: Int,

    val victims: Int,

    val condition: String,

    val location: String,

    val locationSource: String,

    val timestamp: Long,

    val status: String
)