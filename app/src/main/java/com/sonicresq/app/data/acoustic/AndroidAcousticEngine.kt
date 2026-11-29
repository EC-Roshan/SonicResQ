package com.sonicresq.app.data.acoustic

import android.Manifest
import android.content.Context
import android.content.pm.PackageManager
import android.media.AudioAttributes
import android.media.AudioFormat
import android.media.AudioManager
import android.media.AudioRecord
import android.media.AudioTrack
import android.media.MediaRecorder
import androidx.core.content.ContextCompat
import com.sonicresq.app.domain.acoustic.AcousticEngine
import com.sonicresq.app.domain.acoustic.AcousticPacketCodec
import com.sonicresq.app.domain.acoustic.AcousticPacketDecoder
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.Job
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.currentCoroutineContext
import kotlinx.coroutines.delay
import kotlinx.coroutines.ensureActive
import kotlinx.coroutines.flow.MutableSharedFlow
import kotlinx.coroutines.flow.SharedFlow
import kotlinx.coroutines.isActive
import kotlinx.coroutines.launch
import kotlinx.coroutines.sync.Mutex
import kotlinx.coroutines.sync.withLock
import kotlinx.coroutines.withContext

/**
 * One shared speaker + microphone for the whole app (created in SonicResQApplication).
 */
class AndroidAcousticEngine(
    context: Context
) : AcousticEngine {

    private companion object {
        const val SAMPLE_RATE = AcousticPacketCodec.SAMPLE_RATE

        /** Ignore the mic briefly after playing so our own echo is not decoded. */
        const val ECHO_GUARD_MS = 150L
    }

    private val appContext = context.applicationContext

    private val scope = CoroutineScope(SupervisorJob() + Dispatchers.IO)

    private val _packets = MutableSharedFlow<String>(extraBufferCapacity = 16)
    override val packets: SharedFlow<String> = _packets

    private var recordingJob: Job? = null

    /** True while we are playing, so the recorder skips our own sound. */
    @Volatile
    private var muted = false

    private val speakerLock = Mutex()

    override val isListening: Boolean
        get() = recordingJob?.isActive == true

    // --------------------------------------------------
    // MICROPHONE
    // --------------------------------------------------

    @Synchronized
    override fun startListening(): Boolean {

        if (isListening) return true

        if (
            ContextCompat.checkSelfPermission(appContext, Manifest.permission.RECORD_AUDIO) !=
            PackageManager.PERMISSION_GRANTED
        ) {
            return false
        }

        val minBufferBytes = AudioRecord.getMinBufferSize(
            SAMPLE_RATE,
            AudioFormat.CHANNEL_IN_MONO,
            AudioFormat.ENCODING_PCM_16BIT
        )
        if (minBufferBytes <= 0) return false

        val record = try {
            // VOICE_RECOGNITION turns off most noise suppression / auto gain on phones.
            AudioRecord(
                MediaRecorder.AudioSource.VOICE_RECOGNITION,
                SAMPLE_RATE,
                AudioFormat.CHANNEL_IN_MONO,
                AudioFormat.ENCODING_PCM_16BIT,
                minBufferBytes * 4
            )
        } catch (_: Exception) {
            return false
        }

        if (record.state != AudioRecord.STATE_INITIALIZED) {
            record.release()
            return false
        }

        try {
            record.startRecording()
        } catch (_: Exception) {
            record.release()
            return false
        }

        recordingJob = scope.launch {

            val decoder = AcousticPacketDecoder()
            val chunk = ShortArray(minBufferBytes)
            var wasMuted = false

            try {
                while (isActive) {

                    val read = record.read(chunk, 0, chunk.size)
                    if (read < 0) break // mic error / taken by another app
                    if (read == 0) continue

                    if (muted) {
                        wasMuted = true
                        continue
                    }
                    if (wasMuted) {
                        decoder.reset() // drop half-heard audio from before we played
                        wasMuted = false
                    }

                    for (packet in decoder.feed(chunk.copyOf(read))) {
                        _packets.tryEmit(packet)
                    }
                }
            } finally {
                try {
                    record.stop()
                } catch (_: Exception) {
                }
                record.release()
            }
        }

        return true
    }

    @Synchronized
    override fun stopListening() {
        recordingJob?.cancel()
        recordingJob = null
    }

    // --------------------------------------------------
    // SPEAKER
    // --------------------------------------------------

    override suspend fun transmit(packet: String) = speakerLock.withLock {
        withContext(Dispatchers.IO) {
            val samples = AcousticPacketCodec.encode(packet)
            val audioManager = appContext.getSystemService(AudioManager::class.java)
            val oldVolume = audioManager.getStreamVolume(AudioManager.STREAM_MUSIC)
            muted = true
            try {
                // A muted/low media volume is the usual reason "nothing plays": go to max while sending.
                setMediaVolume(audioManager, audioManager.getStreamMaxVolume(AudioManager.STREAM_MUSIC))
                play(samples)
                delay(ECHO_GUARD_MS)
            } finally {
                setMediaVolume(audioManager, oldVolume)
                muted = false
            }
        }
    }

    private fun setMediaVolume(audioManager: AudioManager, volume: Int) {
        try {
            audioManager.setStreamVolume(AudioManager.STREAM_MUSIC, volume, 0)
        } catch (_: SecurityException) {
            // Do Not Disturb can block volume changes; play at the current volume.
        }
    }

    private suspend fun play(samples: ShortArray) {

        val minBufferBytes = AudioTrack.getMinBufferSize(
            SAMPLE_RATE,
            AudioFormat.CHANNEL_OUT_MONO,
            AudioFormat.ENCODING_PCM_16BIT
        )
        check(minBufferBytes > 0) { "AudioTrack not supported" }

        val track = AudioTrack.Builder()
            .setAudioAttributes(
                AudioAttributes.Builder()
                    // Media stream: its volume is the one people actually have turned up,
                    // and we raise it to max in transmit().
                    .setUsage(AudioAttributes.USAGE_MEDIA)
                    .setContentType(AudioAttributes.CONTENT_TYPE_MUSIC)
                    .build()
            )
            .setAudioFormat(
                AudioFormat.Builder()
                    .setSampleRate(SAMPLE_RATE)
                    .setEncoding(AudioFormat.ENCODING_PCM_16BIT)
                    .setChannelMask(AudioFormat.CHANNEL_OUT_MONO)
                    .build()
            )
            .setBufferSizeInBytes(minBufferBytes * 4)
            .setTransferMode(AudioTrack.MODE_STREAM)
            .build()

        try {
            // Prime the buffer before play() so some phones don't start silent.
            var offset = track.write(samples, 0, minOf(SAMPLE_RATE / 10, samples.size), AudioTrack.WRITE_NON_BLOCKING)
                .coerceAtLeast(0)
            track.play()
            check(track.playState == AudioTrack.PLAYSTATE_PLAYING) { "Speaker could not start" }

            // Write in small pieces so cancelling (e.g. "Stop SOS") takes effect quickly.
            while (offset < samples.size) {
                currentCoroutineContext().ensureActive()
                val count = minOf(SAMPLE_RATE / 10, samples.size - offset)
                val written = track.write(samples, offset, count)
                if (written < 0) error("AudioTrack write failed: $written")
                offset += written
            }

            // write() returns when data is queued; wait until it has actually been played.
            val deadline = System.currentTimeMillis() + 2_000
            while (track.playbackHeadPosition < samples.size && System.currentTimeMillis() < deadline) {
                delay(20)
            }
        } finally {
            try {
                track.stop()
            } catch (_: Exception) {
            }
            track.release()
        }
    }
}
