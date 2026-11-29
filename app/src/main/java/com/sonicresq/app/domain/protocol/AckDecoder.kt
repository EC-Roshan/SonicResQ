package com.sonicresq.app.domain.protocol

object AckDecoder {

    fun decode(rawPacket: String): Result<String> {

        val packet = rawPacket.trim()

        if (packet.isBlank()) {
            return Result.failure(
                IllegalArgumentException("ACK packet is empty")
            )
        }

        val parts = packet.split(
            ProtocolConstants.SEPARATOR
        )

        if (parts.size != 2) {
            return Result.failure(
                IllegalArgumentException("Invalid ACK format")
            )
        }

        if (parts[0] != ProtocolConstants.ACK_HEADER) {
            return Result.failure(
                IllegalArgumentException("Invalid ACK header")
            )
        }

        val messageId = parts[1]
            .trim()
            .uppercase()

        if (messageId.isBlank()) {
            return Result.failure(
                IllegalArgumentException("ACK message ID is missing")
            )
        }

        return Result.success(messageId)
    }
}