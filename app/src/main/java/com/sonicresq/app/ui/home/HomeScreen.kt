package com.sonicresq.app.ui.home

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.sonicresq.app.domain.model.Emergency
import com.sonicresq.app.ui.components.ActionCard
import com.sonicresq.app.ui.components.EmergencyHistoryCard
import com.sonicresq.app.ui.components.ScreenFrame
import com.sonicresq.app.ui.components.SectionLabel
import com.sonicresq.app.ui.location.RequestAppPermissions
import com.sonicresq.app.ui.theme.Amber
import com.sonicresq.app.ui.theme.Cyan
import com.sonicresq.app.ui.theme.CyanDeep
import com.sonicresq.app.ui.theme.SafeGreen
import com.sonicresq.app.ui.theme.SosRed
import com.sonicresq.app.ui.theme.SosRedDeep
import com.sonicresq.app.ui.theme.TextMuted
import com.sonicresq.app.ui.theme.TextPrimary
import com.sonicresq.app.ui.viewmodel.EmergencyViewModel
import com.sonicresq.app.ui.viewmodel.ReceivePhase
import com.sonicresq.app.ui.viewmodel.SendPhase

@Composable
fun HomeScreen(
    onSendHelpClick: () -> Unit,
    onReceiveAlertsClick: () -> Unit,
    onSettingsClick: () -> Unit,
    onBroadcastClick: () -> Unit,
    onEmergencyClick: (Emergency) -> Unit,
    emergencyViewModel: EmergencyViewModel
) {

    RequestAppPermissions()

    val emergencies by emergencyViewModel.emergencies.collectAsState()
    val sendState by emergencyViewModel.sendState.collectAsState()
    val latestAlert by emergencyViewModel.latestAlert.collectAsState()
    val receivePhase by emergencyViewModel.receivePhase.collectAsState()

    ScreenFrame(onBack = null, onSettings = onSettingsClick) {

        item {
            Column(modifier = Modifier.padding(top = 8.dp, bottom = 6.dp)) {
                Text(
                    text = "Need help nearby?",
                    color = TextPrimary,
                    fontSize = 28.sp,
                    fontWeight = FontWeight.ExtraBold
                )
                Spacer(modifier = Modifier.height(6.dp))
                Text(
                    text = "Send or receive emergencies as sound. No internet, Wi-Fi or SIM needed.",
                    color = TextMuted,
                    fontSize = 14.sp,
                    lineHeight = 20.sp
                )
            }
        }

        // Live status strips: only shown while something is happening.
        latestAlert?.let { alert ->
            item {
                StatusStrip(
                    text = "🚨 SOS received: ${alert.type.displayName} • tap to view",
                    color = SosRed,
                    onClick = {
                        emergencyViewModel.dismissAlert()
                        onEmergencyClick(alert)
                    }
                )
            }
        }

        sendState?.let { state ->
            item {
                val text = when (state.phase) {
                    SendPhase.TRANSMITTING, SendPhase.WAITING_FOR_ACK ->
                        "📡 Broadcasting SOS • attempt ${state.attempt}/${state.maxAttempts}"
                    SendPhase.ACKNOWLEDGED -> "✅ Your SOS was received by a nearby phone"
                    SendPhase.NO_ACK -> "📤 SOS sent, no reply heard yet"
                    SendPhase.STOPPED -> "⏹ SOS stopped"
                    SendPhase.FAILED -> "⚠ Speaker error, SOS not sent"
                }
                val color = when (state.phase) {
                    SendPhase.ACKNOWLEDGED -> SafeGreen
                    SendPhase.NO_ACK -> Amber
                    SendPhase.STOPPED -> TextMuted
                    else -> SosRed
                }
                StatusStrip(text = text, color = color, onClick = onBroadcastClick)
            }
        }

        if (receivePhase != ReceivePhase.OFF) {
            item {
                StatusStrip(
                    text = "👂 Listening for nearby SOS • tap to open",
                    color = Cyan,
                    onClick = onReceiveAlertsClick
                )
            }
        }

        item {
            ActionCard(
                emoji = "🆘",
                title = "SEND HELP",
                subtitle = "Broadcast an emergency signal to phones nearby.",
                accent = SosRed,
                background = SosRedDeep,
                onClick = onSendHelpClick
            )
        }

        item {
            ActionCard(
                emoji = "🎧",
                title = "RECEIVE ALERTS",
                subtitle = "Listen through the microphone for emergencies nearby.",
                accent = Cyan,
                background = CyanDeep,
                onClick = onReceiveAlertsClick
            )
        }

        if (emergencies.isNotEmpty()) {
            item {
                Column(modifier = Modifier.padding(top = 6.dp)) {
                    SectionLabel("Recent")
                }
            }
            items(emergencies, key = { it.messageId }) { emergency ->
                EmergencyHistoryCard(emergency = emergency, onClick = { onEmergencyClick(emergency) })
            }
        }
    }
}

@Composable
private fun StatusStrip(text: String, color: Color, onClick: () -> Unit) {
    Surface(
        modifier = Modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(14.dp))
            .clickable(onClick = onClick),
        shape = RoundedCornerShape(14.dp),
        color = color.copy(alpha = 0.12f),
        border = BorderStroke(1.dp, color.copy(alpha = 0.6f))
    ) {
        Row(
            modifier = Modifier.padding(horizontal = 14.dp, vertical = 12.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            Text(
                text = text,
                color = color,
                fontSize = 13.sp,
                fontWeight = FontWeight.Bold,
                modifier = Modifier.weight(1f)
            )
            Spacer(modifier = Modifier.width(8.dp))
            Text("›", color = color, fontSize = 20.sp)
        }
    }
}
