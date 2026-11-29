package com.sonicresq.app.domain.model

import kotlin.random.Random

object MessageIdGenerator {

    fun generate(): String {
        val timestampPart =
            System.currentTimeMillis()
                .toString(36)
                .uppercase()
                .takeLast(4)

        val randomPart =
            (1..3)
                .map {
                    "ABCDEFGHIJKLMNOPQRSTUVWXYZ0123456789"
                        .random(Random)
                }
                .joinToString("")

        return timestampPart + randomPart
    }
}