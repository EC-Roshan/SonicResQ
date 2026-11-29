package com.sonicresq.app.data.local

import com.sonicresq.app.domain.model.Emergency
import com.sonicresq.app.domain.model.EmergencyCondition
import com.sonicresq.app.domain.model.EmergencyStatus
import com.sonicresq.app.domain.model.EmergencyType
import com.sonicresq.app.domain.model.LocationSource

fun Emergency.toEntity(): EmergencyEntity {

    return EmergencyEntity(
        messageId = messageId,
        type = type.code,
        severity = severity,
        victims = victims,
        condition = condition.code,
        location = location,
        locationSource = locationSource.name,
        timestamp = timestamp,
        status = status.name
    )
}

fun EmergencyEntity.toDomain(): Emergency {

    val type = EmergencyType.entries
        .find { it.code == this.type }
        ?: EmergencyType.SOS

    val condition = EmergencyCondition.entries
        .find { it.code == this.condition }
        ?: EmergencyCondition.NONE

    val locationSource = LocationSource.entries
        .find { it.name == this.locationSource }
        ?: LocationSource.UNKNOWN

    val status = EmergencyStatus.entries
        .find { it.name == this.status }
        ?: EmergencyStatus.DRAFT

    return Emergency(
        messageId = messageId,
        type = type,
        severity = severity,
        victims = victims,
        condition = condition,
        location = location,
        locationSource = locationSource,
        timestamp = timestamp,
        status = status
    )
}