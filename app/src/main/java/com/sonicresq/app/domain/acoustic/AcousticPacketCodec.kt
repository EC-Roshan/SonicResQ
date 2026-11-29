package com.sonicresq.app.domain.acoustic

import kotlin.math.PI
import kotlin.math.min
import kotlin.math.sin

/**
 * SonicResQ sound modem (sender side).
 *
 * 16-tone FSK: every tone carries 4 bits, so one byte = 2 tones.
 * Even and odd tones use two interleaved tone sets, so the room echo of the
 * previous tone never lands on a tone the receiver is choosing between.
 *
 * Frame on air:
 *   [START tone x PREAMBLE_SYMBOLS] [length byte] [payload bytes] [CRC-8]
 *
 * The long START tone lets the receiver find exactly where the data begins.
 * The length byte tells it how long to listen, and the CRC rejects corrupted frames.
 *
 * A 50-char emergency packet takes about 7 seconds, an ACK about 2 seconds.
 */
object AcousticPacketCodec {

    const val SAMPLE_RATE = 44100

    /** 70 ms per tone (50 ms failed too often in echoey rooms during simulation). */
    const val SYMBOL_SAMPLES = SAMPLE_RATE * 70 / 1000

    const val PREAMBLE_SYMBOLS = 4

    const val MAX_PAYLOAD_BYTES = 120

    /** Marker tone, above all data tones. */
    const val START_FREQUENCY = 7000.0

    /** 32 tones 125 Hz apart (2600..6475 Hz). Symbol k, value v uses tone 2*v + (k % 2). */
    val DATA_FREQUENCIES = DoubleArray(32) { 2600.0 + 125.0 * it }

    fun toneFor(value: Int, symbolIndex: Int) = DATA_FREQUENCIES[2 * value + symbolIndex % 2]

    private const val AMPLITUDE = 0.8

    private const val FADE_SAMPLES = SAMPLE_RATE * 5 / 1000

    /** Packet text -> bytes sent on air (length + payload + CRC). */
    fun frame(packet: String): ByteArray {

        val payload = packet.toByteArray(Charsets.UTF_8)

        require(payload.isNotEmpty() && payload.size <= MAX_PAYLOAD_BYTES) {
            "Packet must be 1..$MAX_PAYLOAD_BYTES bytes"
        }

        val body = byteArrayOf(payload.size.toByte()) + payload

        return body + crc8(body)
    }

    /** Packet text -> 16-bit PCM audio at [SAMPLE_RATE]. */
    fun encode(packet: String): ShortArray {

        val frequencies = ArrayList<Double>()

        repeat(PREAMBLE_SYMBOLS) {
            frequencies.add(START_FREQUENCY)
        }

        for (byte in frame(packet)) {
            val value = byte.toInt() and 0xFF
            frequencies.add(toneFor(value shr 4, 0))
            frequencies.add(toneFor(value and 0x0F, 1))
        }

        val samples = ShortArray(frequencies.size * SYMBOL_SAMPLES)

        // Continuous phase between tones avoids audible clicks / spectral splatter.
        var phase = 0.0
        var index = 0

        for (frequency in frequencies) {
            val step = 2.0 * PI * frequency / SAMPLE_RATE
            repeat(SYMBOL_SAMPLES) {
                samples[index++] = (sin(phase) * AMPLITUDE * Short.MAX_VALUE).toInt().toShort()
                phase += step
            }
            phase %= 2.0 * PI
        }

        // Fade the whole frame in and out so the speaker does not pop.
        for (i in 0 until min(FADE_SAMPLES, samples.size)) {
            val gain = i.toDouble() / FADE_SAMPLES
            samples[i] = (samples[i] * gain).toInt().toShort()
            val j = samples.size - 1 - i
            samples[j] = (samples[j] * gain).toInt().toShort()
        }

        return samples
    }

    /** CRC-8 (polynomial 0x07). */
    fun crc8(data: ByteArray): Byte {
        var crc = 0
        for (byte in data) {
            crc = crc xor (byte.toInt() and 0xFF)
            repeat(8) {
                crc = if (crc and 0x80 != 0) (crc shl 1) xor 0x07 else crc shl 1
                crc = crc and 0xFF
            }
        }
        return crc.toByte()
    }
}
