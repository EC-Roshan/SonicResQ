package com.sonicresq.app

import com.sonicresq.app.domain.acoustic.AcousticPacketCodec
import com.sonicresq.app.domain.acoustic.AcousticPacketDecoder
import com.sonicresq.app.domain.model.Emergency
import com.sonicresq.app.domain.model.EmergencyCondition
import com.sonicresq.app.domain.model.EmergencyStatus
import com.sonicresq.app.domain.model.EmergencyType
import com.sonicresq.app.domain.model.LocationSource
import com.sonicresq.app.domain.protocol.AckEncoder
import com.sonicresq.app.domain.protocol.EmergencyDecoder
import com.sonicresq.app.domain.protocol.EmergencyEncoder
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test
import kotlin.random.Random

/**
 * Sends packets through a simulated room (silence, reverb, noise, quiet speaker,
 * clock drift, random mic chunk sizes) and checks they come out intact.
 */
class AcousticModemTest {

    private val rate = AcousticPacketCodec.SAMPLE_RATE
    private val random = Random(42)

    private val emergencyPacket = EmergencyEncoder.encode(
        Emergency(
            messageId = "K3F9AB2",
            type = EmergencyType.MEDICAL,
            severity = 5,
            victims = 3,
            condition = EmergencyCondition.BLEEDING,
            location = "12.971599,77.594566",
            locationSource = LocationSource.GPS,
            timestamp = 0,
            status = EmergencyStatus.READY
        )
    )

    @Test
    fun cleanRoundTrip() {
        val audio = silence(0.7) + AcousticPacketCodec.encode(emergencyPacket) + silence(0.5)
        assertEquals(listOf(emergencyPacket), decodeInChunks(audio))
    }

    @Test
    fun decodedEmergencyPacketIsValid() {
        val received = decodeInChunks(silence(0.3) + AcousticPacketCodec.encode(emergencyPacket) + silence(0.3))
        assertTrue(EmergencyDecoder.decode(received.single()).isSuccess)
    }

    @Test
    fun survivesReverbNoiseQuietSpeakerAndDrift() {
        repeat(10) { trial ->
            val packet = if (trial % 2 == 0) emergencyPacket else AckEncoder.encode("ID$trial" + "X9Q")
            var audio = silence(random.nextDouble(0.2, 2.0)) + AcousticPacketCodec.encode(packet) + silence(0.5)
            audio = room(audio, seed = trial)
            audio = resample(audio, 1.0 + random.nextDouble(-2e-4, 2e-4))
            audio = scaleAndNoise(audio, gain = 0.08, noiseStd = 350.0)
            assertEquals("trial $trial", listOf(packet), decodeInChunks(audio))
        }
    }

    @Test
    fun twoPacketsBackToBack() {
        val ack = AckEncoder.encode("K3F9AB2")
        val audio = silence(0.4) + AcousticPacketCodec.encode(emergencyPacket) +
                silence(0.3) + AcousticPacketCodec.encode(ack) + silence(0.4)
        assertEquals(listOf(emergencyPacket, ack), decodeInChunks(scaleAndNoise(room(audio, seed = 99), 0.2, 200.0)))
    }

    @Test
    fun noiseAloneDecodesNothing() {
        val audio = scaleAndNoise(silence(20.0), 1.0, 3000.0)
        assertTrue(decodeInChunks(audio).isEmpty())
    }

    @Test
    fun ackIsShortAndSosUnderTenSeconds() {
        val ack = AcousticPacketCodec.encode(AckEncoder.encode("K3F9AB2")).size.toDouble() / rate
        val sos = AcousticPacketCodec.encode(emergencyPacket).size.toDouble() / rate
        assertTrue("ACK takes $ack s", ack < 2.5)
        assertTrue("SOS takes $sos s", sos < 10.0)
    }

    // --------------------------------------------------
    // SIMULATION HELPERS
    // --------------------------------------------------

    private fun decodeInChunks(audio: ShortArray): List<String> {
        val decoder = AcousticPacketDecoder()
        val out = mutableListOf<String>()
        var pos = 0
        while (pos < audio.size) {
            val end = minOf(audio.size, pos + random.nextInt(500, 5000))
            out += decoder.feed(audio.copyOfRange(pos, end))
            pos = end
        }
        return out
    }

    private fun silence(seconds: Double) = ShortArray((seconds * rate).toInt())

    /**
     * Typical room, phones about 1 m apart: direct sound, a table reflection at 2 ms,
     * and a reverb tail (RT60 0.4 s) carrying 1/4 of the direct energy (DRR 6 dB).
     */
    private fun room(audio: ShortArray, seed: Int): ShortArray {
        val noise = java.util.Random(seed.toLong())
        val length = (0.4 * rate).toInt()
        val tail = DoubleArray(length) {
            if (it < rate / 200) 0.0 else noise.nextGaussian() * kotlin.math.exp(-6.9 * it / length)
        }
        val scale = kotlin.math.sqrt(1.25 / 4.0 / tail.sumOf { it * it })
        val impulse = DoubleArray(length) { tail[it] * scale }
        impulse[0] += 1.0
        impulse[rate / 500] += 0.5

        val out = DoubleArray(audio.size + length)
        for (t in impulse.indices) {
            val gain = impulse[t]
            if (kotlin.math.abs(gain) < 0.003) continue
            for (i in audio.indices) out[i + t] += audio[i] * gain
        }
        val peak = out.maxOf { kotlin.math.abs(it) }
        return ShortArray(out.size) { (out[it] / peak * 30000).toInt().toShort() }
    }

    private fun resample(audio: ShortArray, ratio: Double): ShortArray {
        val n = (audio.size / ratio).toInt() - 1
        return ShortArray(n) {
            val x = it * ratio
            val i = x.toInt()
            val f = x - i
            (audio[i] * (1 - f) + audio[minOf(i + 1, audio.size - 1)] * f).toInt().toShort()
        }
    }

    private fun scaleAndNoise(audio: ShortArray, gain: Double, noiseStd: Double): ShortArray =
        ShortArray(audio.size) {
            val gaussian = java.util.Random(random.nextLong()).nextGaussian()
            (audio[it] * gain + gaussian * noiseStd).toInt().coerceIn(-32768, 32767).toShort()
        }
}
