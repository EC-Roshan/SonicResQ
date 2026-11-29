package com.sonicresq.app.domain.protocol

object AckEncoder {

    fun encode(messageId: String): String {

        val cleanId = messageId
            .trim()
            .uppercase()
            .replace("|", "")

        require(cleanId.isNotBlank()) {
            "Message ID cannot be empty"
        }

        return "${ProtocolConstants.ACK_HEADER}${ProtocolConstants.SEPARATOR}$cleanId"
    }
}