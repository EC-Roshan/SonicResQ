package com.sonicresq.app.ui.broadcast

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.sonicresq.app.ui.components.BigButton
import com.sonicresq.app.ui.components.GhostButton
import com.sonicresq.app.ui.components.Panel
import com.sonicresq.app.ui.components.PulseCircle
import com.sonicresq.app.ui.components.ScreenFrame
import com.sonicresq.app.ui.components.emoji
import com.sonicresq.app.ui.theme.Amber
import com.sonicresq.app.ui.theme.Cyan
import com.sonicresq.app.ui.theme.NavyOutline
import com.sonicresq.app.ui.theme.SafeGreen
import com.sonicresq.app.ui.theme.SosRed
import com.sonicresq.app.ui.theme.TextMuted
import com.sonicresq.app.ui.theme.TextPrimary
import com.sonicresq.app.ui.theme.severityColor
import com.sonicresq.app.ui.theme.severityLabel
import com.sonicresq.app.ui.viewmodel.EmergencyViewModel
import com.sonicresq.app.ui.viewmodel.SendPhase

/** Live progress of the SOS: pulsing while sending, green when someone replied. */
@Composable
fun BroadcastScreen(
    emergencyViewModel: EmergencyViewModel,
    onDone: () -> Unit
) {
    val state by emergencyViewModel.sendState.collectAsState()
    val emergencies by emergencyViewModel.emergencies.collectAsState()

    val phase = state?.phase
    val emergency = emergencies.find { it.messageId == state?.messageId }
    val active = phase == SendPhase.TRANSMITTING || phase == SendPhase.WAITING_FOR_ACK

    val color = when (phase) {
        SendPhase.TRANSMITTING -> SosRed
        SendPhase.WAITING_FOR_ACK -> Cyan
        SendPhase.ACKNOWLEDGED -> SafeGreen
        SendPhase.NO_ACK -> Amber
        else -> TextMuted
    }

    val (icon, title, detail) = when (phase) {
        SendPhase.TRANSMITTING -> Triple("🔊", "Sending emergency signal", "Keep the speaker uncovered. Nearby phones listening will pick it up.")
        SendPhase.WAITING_FOR_ACK -> Triple("👂", "Waiting for a reply…", "Listening for a nearby phone to confirm it got your SOS.")
        SendPhase.ACKNOWLEDGED -> Triple("✅", "Help alerted!", "A nearby phone received your SOS and replied.")
        SendPhase.NO_ACK -> Triple("📤", "No reply heard", "Your SOS was sent but nobody replied. Move closer or try again.")
        SendPhase.FAILED -> Triple("⚠️", "Speaker error", "The phone could not play sound. Check that no other app is using audio.")
        SendPhase.STOPPED -> Triple("⏹", "Stopped", "You stopped the broadcast.")
        null -> Triple("📡", "No active SOS", "Start one from Send Help.")
    }

    ScreenFrame(
        onBack = onDone,
        bottomBar = {
            Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                if (active) {
                    GhostButton(text = "⏹  Stop broadcasting", onClick = { emergencyViewModel.stopSending() }, color = SosRed)
                } else {
                    if (emergency != null && (phase == SendPhase.NO_ACK || phase == SendPhase.FAILED || phase == SendPhase.STOPPED)) {
                        BigButton(text = "🔁  SEND AGAIN", color = SosRed, onClick = { emergencyViewModel.sendEmergency(emergency) })
                    }
                    GhostButton(
                        text = "Done",
                        onClick = {
                            emergencyViewModel.dismissSendState()
                            onDone()
                        }
                    )
                }
            }
        }
    ) {
        item {
            Column(
                modifier = Modifier.fillMaxWidth(),
                horizontalAlignment = Alignment.CenterHorizontally
            ) {
                Spacer(modifier = Modifier.height(12.dp))
                PulseCircle(emoji = icon, color = color, animate = active, size = 230.dp)
                Spacer(modifier = Modifier.height(16.dp))
                Text(title, color = TextPrimary, fontSize = 26.sp, fontWeight = FontWeight.ExtraBold, textAlign = TextAlign.Center)
                Spacer(modifier = Modifier.height(8.dp))
                Text(detail, color = TextMuted, fontSize = 14.sp, lineHeight = 20.sp, textAlign = TextAlign.Center)

                state?.let { s ->
                    Spacer(modifier = Modifier.height(18.dp))
                    Text(
                        text = "ATTEMPT ${s.attempt} OF ${s.maxAttempts}",
                        color = color,
                        fontSize = 12.sp,
                        fontWeight = FontWeight.Bold,
                        letterSpacing = 1.5.sp
                    )
                    Spacer(modifier = Modifier.height(10.dp))
                    Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                        repeat(s.maxAttempts) { i ->
                            Box(
                                modifier = Modifier
                                    .size(width = 22.dp, height = 6.dp)
                                    .clip(CircleShape)
                                    .background(if (i < s.attempt) color else NavyOutline)
                            )
                        }
                    }
                }
            }
        }

        emergency?.let { e ->
            item {
                Panel {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Text(e.type.emoji, fontSize = 26.sp)
                        Spacer(modifier = Modifier.width(12.dp))
                        Column(modifier = Modifier.weight(1f)) {
                            Text(e.type.displayName, color = TextPrimary, fontSize = 15.sp, fontWeight = FontWeight.Bold)
                            Text(
                                "${severityLabel(e.severity)} • ${e.victims} people • ${e.condition.displayName}",
                                color = severityColor(e.severity),
                                fontSize = 12.sp,
                                fontWeight = FontWeight.SemiBold
                            )
                            Text("📍 ${e.location}", color = TextMuted, fontSize = 12.sp)
                        }
                    }
                }
            }
        }
    }
}
