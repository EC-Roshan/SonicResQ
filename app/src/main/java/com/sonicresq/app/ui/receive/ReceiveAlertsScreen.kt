package com.sonicresq.app.ui.receive

import android.Manifest
import android.content.pm.PackageManager
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.lazy.items
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.core.content.ContextCompat
import com.sonicresq.app.domain.model.Emergency
import com.sonicresq.app.domain.model.EmergencyStatus
import com.sonicresq.app.ui.components.BigButton
import com.sonicresq.app.ui.components.EmergencyHistoryCard
import com.sonicresq.app.ui.components.GhostButton
import com.sonicresq.app.ui.components.PulseCircle
import com.sonicresq.app.ui.components.ScreenFrame
import com.sonicresq.app.ui.components.SectionLabel
import com.sonicresq.app.ui.theme.Cyan
import com.sonicresq.app.ui.theme.SosRed
import com.sonicresq.app.ui.theme.TextMuted
import com.sonicresq.app.ui.theme.TextPrimary
import com.sonicresq.app.ui.viewmodel.EmergencyViewModel
import com.sonicresq.app.ui.viewmodel.ReceivePhase

@Composable
fun ReceiveAlertsScreen(
    onBackClick: () -> Unit,
    onEmergencyClick: (Emergency) -> Unit,
    emergencyViewModel: EmergencyViewModel
) {

    val context = LocalContext.current

    val receivePhase by emergencyViewModel.receivePhase.collectAsState()
    val lastHeard by emergencyViewModel.lastHeard.collectAsState()
    val emergencies by emergencyViewModel.emergencies.collectAsState()

    val receivedAlerts = emergencies.filter { it.status == EmergencyStatus.RECEIVED }

    var microphoneGranted by remember {
        mutableStateOf(
            ContextCompat.checkSelfPermission(context, Manifest.permission.RECORD_AUDIO) ==
                    PackageManager.PERMISSION_GRANTED
        )
    }
    var micError by remember { mutableStateOf(false) }

    val permissionLauncher = rememberLauncherForActivityResult(
        ActivityResultContracts.RequestPermission()
    ) { granted ->
        microphoneGranted = granted
        if (granted) micError = !emergencyViewModel.startReceiving()
    }

    val listening = receivePhase != ReceivePhase.OFF
    val problem = !microphoneGranted || micError

    ScreenFrame(
        onBack = onBackClick,
        bottomBar = {
            when {
                listening -> GhostButton("⏹  Stop listening", onClick = { emergencyViewModel.stopReceiving() }, color = SosRed)
                !microphoneGranted -> BigButton(
                    text = "🎤  ALLOW MICROPHONE",
                    color = Cyan,
                    contentColor = androidx.compose.ui.graphics.Color.Black,
                    onClick = { permissionLauncher.launch(Manifest.permission.RECORD_AUDIO) }
                )
                else -> BigButton(
                    text = "🎧  START LISTENING",
                    color = Cyan,
                    contentColor = androidx.compose.ui.graphics.Color.Black,
                    onClick = { micError = !emergencyViewModel.startReceiving() }
                )
            }
        }
    ) {

        item {
            Column(
                modifier = Modifier.fillMaxWidth(),
                horizontalAlignment = Alignment.CenterHorizontally
            ) {
                Spacer(modifier = Modifier.height(8.dp))
                PulseCircle(
                    emoji = when {
                        problem -> "⚠️"
                        receivePhase == ReceivePhase.REPLYING -> "🔊"
                        else -> "🎧"
                    },
                    color = if (problem) SosRed else Cyan,
                    animate = listening,
                    size = 210.dp
                )
                Spacer(modifier = Modifier.height(14.dp))
                Text(
                    text = when {
                        !microphoneGranted -> "Microphone needed"
                        micError -> "Microphone is busy"
                        receivePhase == ReceivePhase.LISTENING -> "Listening for SOS…"
                        receivePhase == ReceivePhase.REPLYING -> "SOS heard! Replying…"
                        else -> "Listen for alerts"
                    },
                    color = TextPrimary,
                    fontSize = 24.sp,
                    fontWeight = FontWeight.ExtraBold,
                    textAlign = TextAlign.Center
                )
                Spacer(modifier = Modifier.height(6.dp))
                Text(
                    text = when {
                        !microphoneGranted -> "SonicResQ hears emergency sounds through the microphone."
                        micError -> "Close other apps using the mic (calls, recorder) and try again."
                        listening -> "Keep this phone within 1–2 m. You can leave this screen; listening continues."
                        else -> "Tap start and keep this phone near the people who may need help."
                    },
                    color = TextMuted,
                    fontSize = 14.sp,
                    lineHeight = 20.sp,
                    textAlign = TextAlign.Center,
                    modifier = Modifier.padding(horizontal = 8.dp)
                )
                lastHeard?.let {
                    Spacer(modifier = Modifier.height(10.dp))
                    Text("Last signal: $it", color = TextMuted, fontSize = 11.sp, textAlign = TextAlign.Center)
                }
            }
        }

        item {
            Column(modifier = Modifier.padding(top = 10.dp)) {
                SectionLabel("Received alerts (${receivedAlerts.size})")
                if (receivedAlerts.isEmpty()) {
                    Spacer(modifier = Modifier.height(8.dp))
                    Text("Nothing yet. Alerts from nearby phones will appear here.", color = TextMuted, fontSize = 13.sp)
                }
            }
        }

        items(receivedAlerts, key = { it.messageId }) { emergency ->
            EmergencyHistoryCard(emergency = emergency, onClick = { onEmergencyClick(emergency) })
        }
    }
}
