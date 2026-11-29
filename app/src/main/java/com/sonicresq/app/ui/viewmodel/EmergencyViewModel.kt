package com.sonicresq.app.ui.viewmodel

import androidx.lifecycle.ViewModel
import androidx.lifecycle.ViewModelProvider
import androidx.lifecycle.viewModelScope
import com.sonicresq.app.data.alert.AlertPlayer
import com.sonicresq.app.data.repository.EmergencyRepository
import com.sonicresq.app.data.settings.AppSettings
import com.sonicresq.app.domain.acoustic.AcousticEngine
import com.sonicresq.app.domain.model.Emergency
import com.sonicresq.app.domain.model.EmergencyStatus
import com.sonicresq.app.domain.protocol.AckDecoder
import com.sonicresq.app.domain.protocol.AckEncoder
import com.sonicresq.app.domain.protocol.EmergencyDecoder
import com.sonicresq.app.domain.protocol.EmergencyEncoder
import com.sonicresq.app.domain.protocol.ProtocolConstants
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.CompletableDeferred
import kotlinx.coroutines.Job
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch
import kotlinx.coroutines.withTimeoutOrNull

/** Progress of the SOS currently being broadcast. */
data class SendState(
    val messageId: String,
    val attempt: Int,
    val maxAttempts: Int,
    val phase: SendPhase
)

enum class SendPhase {
    TRANSMITTING,
    WAITING_FOR_ACK,
    ACKNOWLEDGED,
    NO_ACK,
    STOPPED,
    FAILED
}

enum class ReceivePhase {
    OFF,
    LISTENING,
    REPLYING
}

class EmergencyViewModel(
    private val repository: EmergencyRepository,
    private val engine: AcousticEngine,
    val settings: AppSettings,
    private val alertPlayer: AlertPlayer
) : ViewModel() {

    private companion object {
        /** How long the sender listens for an ACK after each SOS. */
        const val ACK_WAIT_MS = 5_000L

        /** Receiver waits a moment so the sender's mic is listening again before the ACK. */
        const val ACK_DELAY_MS = 500L
    }

    val emergencies: StateFlow<List<Emergency>> =
        repository
            .getAllEmergencies()
            .stateIn(
                scope = viewModelScope,
                started = SharingStarted.WhileSubscribed(5_000),
                initialValue = emptyList()
            )

    private val _sendState = MutableStateFlow<SendState?>(null)
    val sendState: StateFlow<SendState?> = _sendState.asStateFlow()

    private val _receivePhase = MutableStateFlow(ReceivePhase.OFF)
    val receivePhase: StateFlow<ReceivePhase> = _receivePhase.asStateFlow()

    /** Newest emergency heard from another phone (for the pop-up banner). */
    private val _latestAlert = MutableStateFlow<Emergency?>(null)
    val latestAlert: StateFlow<Emergency?> = _latestAlert.asStateFlow()

    /** Last raw packet heard; handy for demos and debugging. */
    private val _lastHeard = MutableStateFlow<String?>(null)
    val lastHeard: StateFlow<String?> = _lastHeard.asStateFlow()

    private var sendJob: Job? = null
    private var pendingAckId: String? = null
    private var ackSignal: CompletableDeferred<Unit>? = null

    init {
        viewModelScope.launch {
            engine.packets.collect { handlePacket(it) }
        }
    }

    // --------------------------------------------------
    // SENDING (SOS, repeated until acknowledged)
    // --------------------------------------------------

    /** Returns false if the microphone is unavailable (SOS is still sent, but no ACK can be heard). */
    fun sendEmergency(emergency: Emergency): Boolean {

        sendJob?.cancel()

        val micReady = engine.startListening()

        sendJob = viewModelScope.launch {

            // Again here: a just-cancelled previous SOS may have switched the mic off.
            engine.startListening()

            val maxAttempts = if (settings.autoRepeat) settings.maxAttempts else 1
            val packet = EmergencyEncoder.encode(emergency)
            val ack = CompletableDeferred<Unit>()

            pendingAckId = emergency.messageId.uppercase()
            ackSignal = ack

            repository.saveEmergency(emergency.copy(status = EmergencyStatus.SENDING))

            try {
                var acknowledged = false

                for (attempt in 1..maxAttempts) {

                    _sendState.value =
                        SendState(emergency.messageId, attempt, maxAttempts, SendPhase.TRANSMITTING)

                    engine.transmit(packet)

                    _sendState.value =
                        SendState(emergency.messageId, attempt, maxAttempts, SendPhase.WAITING_FOR_ACK)

                    acknowledged = withTimeoutOrNull(ACK_WAIT_MS) { ack.await() } != null
                    if (acknowledged) break
                }

                repository.updateStatus(
                    emergency.messageId,
                    if (acknowledged) EmergencyStatus.ACKNOWLEDGED.name else EmergencyStatus.SENT.name
                )

                _sendState.value = _sendState.value?.copy(
                    phase = if (acknowledged) SendPhase.ACKNOWLEDGED else SendPhase.NO_ACK
                )

                if (acknowledged) alertPlayer.vibrate()

            } catch (e: CancellationException) {
                throw e
            } catch (e: Exception) {
                // Speaker could not play: show it instead of crashing the app.
                _sendState.value = _sendState.value?.copy(phase = SendPhase.FAILED)
                repository.updateStatus(emergency.messageId, EmergencyStatus.FAILED.name)
            } finally {
                // Only clean up if a newer SOS has not already taken over.
                if (ackSignal === ack) {
                    pendingAckId = null
                    ackSignal = null
                    if (_receivePhase.value == ReceivePhase.OFF) engine.stopListening()
                }
            }
        }

        return micReady
    }

    fun stopSending() {
        val state = _sendState.value ?: return
        sendJob?.cancel()
        _sendState.value = state.copy(phase = SendPhase.STOPPED)
        viewModelScope.launch {
            repository.updateStatus(state.messageId, EmergencyStatus.SENT.name)
        }
    }

    /** Hide the finished-SOS banner. */
    fun dismissSendState() {
        if (sendJob?.isActive != true) _sendState.value = null
    }

    // --------------------------------------------------
    // RECEIVING
    // --------------------------------------------------

    /** Returns false if the microphone could not be started (usually missing permission). */
    fun startReceiving(): Boolean {
        if (!engine.startListening()) return false
        _receivePhase.value = ReceivePhase.LISTENING
        return true
    }

    fun stopReceiving() {
        _receivePhase.value = ReceivePhase.OFF
        if (sendJob?.isActive != true) engine.stopListening()
    }

    fun dismissAlert() {
        _latestAlert.value = null
    }

    private suspend fun handlePacket(packet: String) {

        _lastHeard.value = packet

        when {
            packet.startsWith(ProtocolConstants.ACK_HEADER + ProtocolConstants.SEPARATOR) ->
                AckDecoder.decode(packet).onSuccess { id ->
                    if (id == pendingAckId) ackSignal?.complete(Unit)
                }

            packet.startsWith(ProtocolConstants.HEADER + ProtocolConstants.SEPARATOR) &&
                    _receivePhase.value != ReceivePhase.OFF ->
                EmergencyDecoder.decode(packet).onSuccess { onEmergencyHeard(it) }
        }
    }

    private suspend fun onEmergencyHeard(emergency: Emergency) {

        val existing = repository.getEmergencyById(emergency.messageId)

        // Our own SOS (e.g. an echo) - not a new emergency.
        if (existing != null && existing.status != EmergencyStatus.RECEIVED) return

        val isNew = existing == null

        if (isNew) {
            repository.saveEmergency(emergency)
            _latestAlert.value = emergency
            if (settings.vibrate) alertPlayer.vibrate()
        }

        // Always ACK, even repeats: the sender may have missed our last ACK.
        _receivePhase.value = ReceivePhase.REPLYING
        delay(ACK_DELAY_MS)
        try {
            engine.transmit(AckEncoder.encode(emergency.messageId))
        } catch (e: CancellationException) {
            throw e
        } catch (_: Exception) {
            // Reply could not be played; the alert is still saved and shown.
        }
        if (_receivePhase.value == ReceivePhase.REPLYING) _receivePhase.value = ReceivePhase.LISTENING

        // Sound after the ACK so it does not drown the reply.
        if (isNew && settings.alarmSound) alertPlayer.playSound()
    }

    // --------------------------------------------------
    // HISTORY
    // --------------------------------------------------

    fun deleteEmergency(emergency: Emergency) {
        viewModelScope.launch {
            repository.deleteEmergency(emergency)
        }
    }

    fun deleteAllEmergencies() {
        viewModelScope.launch {
            repository.deleteAllEmergencies()
        }
    }

    override fun onCleared() {
        engine.stopListening()
    }
}

class EmergencyViewModelFactory(
    private val repository: EmergencyRepository,
    private val engine: AcousticEngine,
    private val settings: AppSettings,
    private val alertPlayer: AlertPlayer
) : ViewModelProvider.Factory {

    @Suppress("UNCHECKED_CAST")
    override fun <T : ViewModel> create(
        modelClass: Class<T>
    ): T {

        if (modelClass.isAssignableFrom(EmergencyViewModel::class.java)) {
            return EmergencyViewModel(repository, engine, settings, alertPlayer) as T
        }

        throw IllegalArgumentException(
            "Unknown ViewModel class"
        )
    }
}
