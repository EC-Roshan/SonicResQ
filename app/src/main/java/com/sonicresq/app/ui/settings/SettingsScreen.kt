package com.sonicresq.app.ui.settings

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Switch
import androidx.compose.material3.SwitchDefaults
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.sonicresq.app.data.settings.AppSettings
import com.sonicresq.app.ui.components.ChoiceChip
import com.sonicresq.app.ui.components.GhostButton
import com.sonicresq.app.ui.components.Panel
import com.sonicresq.app.ui.components.ScreenFrame
import com.sonicresq.app.ui.components.SectionLabel
import com.sonicresq.app.ui.theme.Cyan
import com.sonicresq.app.ui.theme.NavySurface
import com.sonicresq.app.ui.theme.SosRed
import com.sonicresq.app.ui.theme.TextMuted
import com.sonicresq.app.ui.theme.TextPrimary

@Composable
fun SettingsScreen(
    settings: AppSettings,
    onBackClick: () -> Unit,
    onClearHistory: () -> Unit
) {

    // Local copies so the UI updates instantly; each change is saved straight away.
    var autoRepeat by remember { mutableStateOf(settings.autoRepeat) }
    var maxAttempts by remember { mutableIntStateOf(settings.maxAttempts) }
    var alarmSound by remember { mutableStateOf(settings.alarmSound) }
    var vibrate by remember { mutableStateOf(settings.vibrate) }
    var confirmClear by remember { mutableStateOf(false) }

    ScreenFrame(onBack = onBackClick) {

        item {
            Text("Settings", color = TextPrimary, fontSize = 26.sp, fontWeight = FontWeight.ExtraBold)
        }

        item {
            Column {
                SectionLabel("Sending SOS")
                Spacer(modifier = Modifier.height(10.dp))
                Panel {
                    Column(verticalArrangement = Arrangement.spacedBy(14.dp)) {
                        ToggleRow("Repeat until someone replies", "Keeps sending your SOS until a nearby phone confirms.", autoRepeat) {
                            autoRepeat = it
                            settings.autoRepeat = it
                        }
                        if (autoRepeat) {
                            Text("Maximum attempts", color = TextPrimary, fontSize = 14.sp)
                            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                                listOf(3, 5, 10).forEach { count ->
                                    ChoiceChip(
                                        label = "$count×",
                                        selected = maxAttempts == count,
                                        accent = Cyan,
                                        onClick = {
                                            maxAttempts = count
                                            settings.maxAttempts = count
                                        },
                                        modifier = Modifier.weight(1f)
                                    )
                                }
                            }
                            Text("Each attempt ≈ 12 s (7 s sound + 5 s waiting for a reply).", color = TextMuted, fontSize = 12.sp)
                        }
                    }
                }
            }
        }

        item {
            Column {
                SectionLabel("When an SOS arrives")
                Spacer(modifier = Modifier.height(10.dp))
                Panel {
                    Column(verticalArrangement = Arrangement.spacedBy(14.dp)) {
                        ToggleRow("Alarm sound", "Plays after the automatic reply is sent.", alarmSound) {
                            alarmSound = it
                            settings.alarmSound = it
                        }
                        ToggleRow("Vibrate", null, vibrate) {
                            vibrate = it
                            settings.vibrate = it
                        }
                    }
                }
            }
        }

        item {
            Column {
                SectionLabel("How it works")
                Spacer(modifier = Modifier.height(10.dp))
                Panel {
                    Text(
                        text = "Your SOS is played as fast beeps (2.6–7 kHz). A listening phone decodes it, saves it and " +
                                "beeps back a short reply so you know help was alerted. No internet, Wi-Fi or SIM is used.\n\n" +
                                "Best results: phones 1–3 m apart, speaker and mic uncovered.",
                        color = TextMuted,
                        fontSize = 13.sp,
                        lineHeight = 19.sp
                    )
                }
            }
        }

        item {
            GhostButton(text = "🗑  Clear emergency history", onClick = { confirmClear = true }, color = SosRed)
        }
    }

    if (confirmClear) {
        AlertDialog(
            onDismissRequest = { confirmClear = false },
            containerColor = NavySurface,
            title = { Text("Clear all history?", color = TextPrimary) },
            text = { Text("All sent and received emergencies will be deleted from this phone.", color = TextMuted) },
            confirmButton = {
                TextButton(onClick = {
                    confirmClear = false
                    onClearHistory()
                }) { Text("Clear", color = SosRed) }
            },
            dismissButton = {
                TextButton(onClick = { confirmClear = false }) { Text("Cancel", color = TextPrimary) }
            }
        )
    }
}

@Composable
private fun ToggleRow(title: String, subtitle: String?, checked: Boolean, onChange: (Boolean) -> Unit) {
    Row(modifier = Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically) {
        Column(modifier = Modifier.weight(1f)) {
            Text(title, color = TextPrimary, fontSize = 15.sp, fontWeight = FontWeight.SemiBold)
            if (subtitle != null) Text(subtitle, color = TextMuted, fontSize = 12.sp)
        }
        Switch(
            checked = checked,
            onCheckedChange = onChange,
            colors = SwitchDefaults.colors(
                checkedThumbColor = Color.Black,
                checkedTrackColor = Cyan
            )
        )
    }
}
