package com.sonicresq.app.domain.acoustic

import com.sonicresq.app.domain.acoustic.AcousticPacketCodec.DATA_FREQUENCIES
import com.sonicresq.app.domain.acoustic.AcousticPacketCodec.MAX_PAYLOAD_BYTES
import com.sonicresq.app.domain.acoustic.AcousticPacketCodec.SAMPLE_RATE
import com.sonicresq.app.domain.acoustic.AcousticPacketCodec.START_FREQUENCY
import com.sonicresq.app.domain.acoustic.AcousticPacketCodec.SYMBOL_SAMPLES
import kotlin.math.PI
import kotlin.math.cos

/**
 * SonicResQ sound modem (receiver side).
 *
 * Streaming: feed microphone chunks of any size with [feed]; it returns every
 * packet that finished arriving in that chunk. Silence, speech and noise
 * before/after a packet are ignored.
 *
 * Not thread-safe: call from one thread (the recording loop).
 */
class AcousticPacketDecoder {

    private companion object {
        const val N = SYMBOL_SAMPLES

        /** Search step while looking for the START tone (5 ms). */
        const val HOP = N / 10

        /** START must dominate for at least ~2 tones' worth of hops. */
        const val MIN_START_HOPS = 20

        /** START tone must hold this share of the window's energy... */
        const val MIN_START_SHARE = 0.3

        /** ...and be this many times stronger than any data tone. */
        const val START_DOMINANCE = 4.0

        /** Data tones are read from the middle 60% of each symbol (tolerates timing error + echo). */
        const val READ_OFFSET = N / 5
        const val READ_LENGTH = N * 3 / 5

        /**
         * After the preamble, try timing offsets in this range and keep the cleanest.
         * Echo only ever makes the estimate late, so search mostly backwards. Alternating
         * tone sets make a one-symbol slip score badly, so up to 1.5 symbols is safe.
         */
        const val SYNC_SYMBOLS = 6
        const val SYNC_BACK = N * 3 / 2
        const val SYNC_FORWARD = N / 2
        const val SYNC_STEP = N / 25

        val SEARCH_WINDOW = hann(N)
        val READ_WINDOW = hann(READ_LENGTH)

        fun hann(size: Int) = DoubleArray(size) { 0.5 - 0.5 * cos(2.0 * PI * it / (size - 1)) }
    }

    private var buffer = ShortArray(SAMPLE_RATE * 4)
    private var size = 0

    /** Next search position. */
    private var scanPos = 0

    private var startRun = 0
    private var lastStartPos = 0

    /** Where data begins in the current frame, or -1 while searching. */
    private var frameStart = -1

    /** True once [frameStart] has been fine-tuned by [refineTiming]. */
    private var timingRefined = false

    fun reset() {
        size = 0
        scanPos = 0
        startRun = 0
        frameStart = -1
        timingRefined = false
    }

    fun feed(samples: ShortArray): List<String> {

        append(samples)

        val packets = mutableListOf<String>()

        while (true) {
            val progressed =
                if (frameStart < 0) findPreamble() else readFrame(packets)
            if (!progressed) break
        }

        compact()

        return packets
    }

    // --------------------------------------------------
    // PREAMBLE SEARCH
    // --------------------------------------------------

    private fun findPreamble(): Boolean {

        while (scanPos + N <= size) {

            if (isStartTone(scanPos)) {
                startRun++
                lastStartPos = scanPos
            } else {
                if (startRun >= MIN_START_HOPS) {
                    // The last "START" window is roughly half a symbol before data begins.
                    frameStart = lastStartPos + HOP / 2 + N / 2
                    timingRefined = false
                    startRun = 0
                    return true
                }
                startRun = 0
            }

            scanPos += HOP
        }

        return false
    }

    private fun isStartTone(pos: Int): Boolean {

        var energy = 0.0
        for (i in 0 until N) {
            val v = buffer[pos + i] * SEARCH_WINDOW[i]
            energy += v * v
        }
        if (energy < 1e3) return false

        val startPower = power(pos, N, SEARCH_WINDOW, START_FREQUENCY)

        // A pure Hann-windowed tone gives power ~= energy * N / 3.
        if (startPower < MIN_START_SHARE * energy * N / 3) return false

        for (frequency in DATA_FREQUENCIES) {
            if (power(pos, N, SEARCH_WINDOW, frequency) * START_DOMINANCE > startPower) return false
        }

        return true
    }

    // --------------------------------------------------
    // FRAME READING
    // --------------------------------------------------

    /** Returns false when more audio is needed. */
    private fun readFrame(out: MutableList<String>): Boolean {

        if (!timingRefined && !refineTiming()) return false

        if (!symbolsAvailable(2)) return false

        val length = readByte(0)

        if (length !in 1..MAX_PAYLOAD_BYTES) {
            frameStart = -1 // false preamble; keep searching after it
            timingRefined = false
            return true
        }

        // length byte + payload + CRC, 2 symbols each
        val totalSymbols = (length + 2) * 2

        if (!symbolsAvailable(totalSymbols)) return false

        val body = ByteArray(length + 1) { readByte(it * 2).toByte() }
        val crc = readByte((length + 1) * 2).toByte()

        if (AcousticPacketCodec.crc8(body) == crc) {
            out.add(String(body, 1, length, Charsets.UTF_8))
            scanPos = frameStart + totalSymbols * N
        }

        frameStart = -1
        timingRefined = false
        return true
    }

    /**
     * Echoes make the end of the START tone look later than it is, so the rough
     * frame start can be off by tens of ms. Slide the read windows over a small
     * range and keep the offset where each tone stands out most clearly.
     */
    private fun refineTiming(): Boolean {

        val base = frameStart

        if (base + SYNC_FORWARD + (SYNC_SYMBOLS - 1) * N + READ_OFFSET + READ_LENGTH > size) {
            return false
        }

        var bestOffset = 0
        var bestScore = -1.0

        for (offset in -minOf(SYNC_BACK, base)..SYNC_FORWARD step SYNC_STEP) {
            var score = 0.0
            for (k in 0 until SYNC_SYMBOLS) {
                // Share of ALL sound in the window that is the best candidate tone.
                // (Comparing only candidates is fooled by echoes: the other tone set is invisible.)
                val pos = base + offset + k * N + READ_OFFSET
                score += tonePowers(pos, k).max() / (readEnergy(pos) + 1e-9)
            }
            if (score > bestScore) {
                bestScore = score
                bestOffset = offset
            }
        }

        frameStart = base + bestOffset
        timingRefined = true
        return true
    }

    private fun symbolsAvailable(count: Int) =
        frameStart + (count - 1) * N + READ_OFFSET + READ_LENGTH <= size

    private fun readByte(symbolIndex: Int): Int =
        (readNibble(symbolIndex) shl 4) or readNibble(symbolIndex + 1)

    private fun readNibble(symbolIndex: Int): Int {
        val powers = tonePowers(frameStart + symbolIndex * N + READ_OFFSET, symbolIndex)
        return powers.indices.maxBy { powers[it] }
    }

    private fun readEnergy(pos: Int): Double {
        var energy = 0.0
        for (i in 0 until READ_LENGTH) {
            val v = buffer[pos + i] * READ_WINDOW[i]
            energy += v * v
        }
        return energy
    }

    /** Power of the 16 candidate tones for this symbol's tone set. */
    private fun tonePowers(pos: Int, symbolIndex: Int) =
        DoubleArray(16) { power(pos, READ_LENGTH, READ_WINDOW, AcousticPacketCodec.toneFor(it, symbolIndex)) }

    // --------------------------------------------------
    // DSP
    // --------------------------------------------------

    /** Goertzel power of one frequency over a windowed slice of the buffer. */
    private fun power(pos: Int, length: Int, window: DoubleArray, frequency: Double): Double {

        val coefficient = 2.0 * cos(2.0 * PI * frequency / SAMPLE_RATE)

        var q1 = 0.0
        var q2 = 0.0

        for (i in 0 until length) {
            val q0 = coefficient * q1 - q2 + buffer[pos + i] * window[i]
            q2 = q1
            q1 = q0
        }

        return q1 * q1 + q2 * q2 - coefficient * q1 * q2
    }

    // --------------------------------------------------
    // BUFFER
    // --------------------------------------------------

    private fun append(samples: ShortArray) {
        if (size + samples.size > buffer.size) {
            buffer = buffer.copyOf(maxOf(buffer.size * 2, size + samples.size))
        }
        samples.copyInto(buffer, size)
        size += samples.size
    }

    /** Drop audio we will never look at again. */
    private fun compact() {

        // Keep a little audio before the frame for the timing search.
        val keepFrom = minOf(
            size,
            minOf(scanPos, if (frameStart >= 0) frameStart else scanPos) - SYNC_BACK
        )

        if (keepFrom <= 0) return

        buffer.copyInto(buffer, 0, keepFrom, size)
        size -= keepFrom
        scanPos -= keepFrom
        lastStartPos -= keepFrom
        if (frameStart >= 0) frameStart -= keepFrom
    }
}
