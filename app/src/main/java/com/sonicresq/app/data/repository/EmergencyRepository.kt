package com.sonicresq.app.data.repository

import com.sonicresq.app.data.local.EmergencyDao
import com.sonicresq.app.data.local.EmergencyEntity
import com.sonicresq.app.data.local.toDomain
import com.sonicresq.app.data.local.toEntity
import com.sonicresq.app.domain.model.Emergency
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.map

class EmergencyRepository(
    private val emergencyDao: EmergencyDao
) {

    suspend fun saveEmergency(
        emergency: Emergency
    ) {
        emergencyDao.insertEmergency(
            emergency.toEntity()
        )
    }

    fun getAllEmergencies(): Flow<List<Emergency>> {

        return emergencyDao
            .getAllEmergencies()
            .map { entities ->
                entities.map { it.toDomain() }
            }
    }

    suspend fun getEmergencyById(
        messageId: String
    ): Emergency? {

        return emergencyDao
            .getEmergencyById(messageId)
            ?.toDomain()
    }

    suspend fun updateStatus(
        messageId: String,
        status: String
    ) {
        emergencyDao.updateStatus(
            messageId = messageId,
            status = status
        )
    }

    suspend fun deleteEmergency(
        emergency: Emergency
    ) {
        emergencyDao.deleteEmergency(
            emergency.toEntity()
        )
    }

    suspend fun deleteAllEmergencies() {
        emergencyDao.deleteAllEmergencies()
    }
}