package com.sonicresq.app.domain.protocol

import com.sonicresq.app.domain.model.Emergency
import com.sonicresq.app.domain.model.EmergencyCondition
import com.sonicresq.app.domain.model.EmergencyStatus
import com.sonicresq.app.domain.model.EmergencyType
import com.sonicresq.app.domain.model.LocationSource

object EmergencyDecoder {

    fun decode(rawPacket: String): Result<Emergency> {

        val packet = rawPacket.trim()

        if (packet.isBlank()) {
            return Result.failure(
                IllegalArgumentException("Packet is empty")
            )
        }

        val parts = packet.split(ProtocolConstants.SEPARATOR)

        if (parts.size != ProtocolConstants.PART_COUNT) {
            return Result.failure(
                IllegalArgumentException("Invalid packet format")
            )
        }

        val header = parts[0]

        if (header != ProtocolConstants.HEADER) {
            return Result.failure(
                IllegalArgumentException("Invalid protocol header")
            )
        }

        val typeCode = parts[1]
        val severityText = parts[2]
        val victimsText = parts[3]
        val conditionCode = parts[4]
        val location = parts[5]
        val messageId = parts[6]
        val receivedChecksum = parts[7]

        val payload = parts
            .take(7)
            .joinToString(ProtocolConstants.SEPARATOR)

        if (!ChecksumCalculator.verify(payload, receivedChecksum)) {
            return Result.failure(
                IllegalArgumentException("Checksum verification failed")
            )
        }

        val type = EmergencyType.entries
            .find { it.code == typeCode }

        if (type == null) {
            return Result.failure(
                IllegalArgumentException("Unknown emergency type")
            )
        }

        val severity = severityText.toIntOrNull()

        if (
            severity == null ||
            severity !in ProtocolConstants.MIN_SEVERITY..ProtocolConstants.MAX_SEVERITY
        ) {
            return Result.failure(
                IllegalArgumentException("Invalid severity")
            )
        }

        val victims = victimsText.toIntOrNull()

        if (
            victims == null ||
            victims !in ProtocolConstants.MIN_VICTIMS..ProtocolConstants.MAX_VICTIMS
        ) {
            return Result.failure(
                IllegalArgumentException("Invalid number of victims")
            )
        }

        val condition = EmergencyCondition.entries
            .find { it.code == conditionCode }

        if (condition == null) {
            return Result.failure(
                IllegalArgumentException("Unknown emergency condition")
            )
        }

        if (messageId.isBlank()) {
            return Result.failure(
                IllegalArgumentException("Message ID is missing")
            )
        }

        return Result.success(
            Emergency(
                messageId = messageId,
                type = type,
                severity = severity,
                victims = victims,
                condition = condition,
                location = location.ifBlank { "UNKNOWN" },
                locationSource = LocationSource.UNKNOWN,
                timestamp = System.currentTimeMillis(),
                status = EmergencyStatus.RECEIVED
            )
        )
    }
}