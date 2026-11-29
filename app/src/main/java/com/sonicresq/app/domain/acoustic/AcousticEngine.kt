package com.sonicresq.app.domain.acoustic

import kotlinx.coroutines.flow.SharedFlow

interface AcousticEngine {

    /** Every packet heard through the microphone (already CRC-checked). */
    val packets: SharedFlow<String>

    val isListening: Boolean

    /** Starts the microphone. Returns false if permission is missing or the mic is busy. */
    fun startListening(): Boolean

    fun stopListening()

    /**
     * Plays a packet through the speaker and returns when it has finished.
     * The microphone ignores our own sound while this runs.
     */
    suspend fun transmit(packet: String)
}
