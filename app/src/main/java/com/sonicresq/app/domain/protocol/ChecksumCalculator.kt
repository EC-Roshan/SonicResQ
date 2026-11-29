package com.sonicresq.app.domain.protocol

object ChecksumCalculator {

    fun calculate(text: String): String {

        var checksum = 0

        for (character in text) {
            checksum = (checksum + character.code) % 256
        }

        return checksum
            .toString(16)
            .uppercase()
            .padStart(2, '0')
    }

    fun verify(
        text: String,
        receivedChecksum: String
    ): Boolean {

        val expectedChecksum = calculate(text)

        return expectedChecksum.equals(
            receivedChecksum.trim(),
            ignoreCase = true
        )
    }
}