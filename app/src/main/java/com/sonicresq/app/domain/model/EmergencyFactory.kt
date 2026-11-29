package com.sonicresq.app.domain.model

object EmergencyFactory {

    fun create(
        type: EmergencyType,
        severity: Int,
        victims: Int,
        condition: EmergencyCondition,
        location: String,
        locationSource: LocationSource
    ): Result<Emergency> {

        val validation = EmergencyValidator.validate(
            type = type,
            severity = severity,
            victims = victims,
            condition = condition,
            location = location,
            locationSource = locationSource
        )

        if (!validation.isValid) {
            return Result.failure(
                IllegalArgumentException(
                    validation.errors.joinToString("; ")
                )
            )
        }

        val emergency = Emergency(
            messageId = MessageIdGenerator.generate(),
            type = type,
            severity = severity,
            victims = victims,
            condition = condition,
            location = location.trim(),
            locationSource = locationSource,
            timestamp = System.currentTimeMillis(),
            status = EmergencyStatus.READY
        )

        return Result.success(emergency)
    }
}