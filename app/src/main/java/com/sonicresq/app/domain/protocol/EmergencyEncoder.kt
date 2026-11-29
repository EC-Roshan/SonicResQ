package com.sonicresq.app.domain.protocol

import com.sonicresq.app.domain.model.Emergency

object EmergencyEncoder {

    fun encode(emergency: Emergency): String {

        var location = emergency.location
            .uppercase()
            .trim()
            .replace("|", "/")

        if (location.isBlank()) {
            location = "UNKNOWN"
        }

        if (location.length > ProtocolConstants.MAX_LOCATION_LENGTH) {
            location = location.take(
                ProtocolConstants.MAX_LOCATION_LENGTH
            )
        }

        val payload = listOf(
            ProtocolConstants.HEADER,
            emergency.type.code,
            emergency.severity.toString(),
            emergency.victims.toString().padStart(2, '0'),
            emergency.condition.code,
            location,
            emergency.messageId
        ).joinToString(
            ProtocolConstants.SEPARATOR
        )

        val checksum = ChecksumCalculator.calculate(payload)

        return "$payload${ProtocolConstants.SEPARATOR}$checksum"
    }
}