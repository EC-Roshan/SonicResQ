package com.sonicresq.app.ui.details

import android.content.ActivityNotFoundException
import android.content.Context
import android.content.Intent
import android.net.Uri
import android.widget.Toast
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.sonicresq.app.domain.model.Emergency
import com.sonicresq.app.domain.model.EmergencyStatus
import com.sonicresq.app.ui.components.BigButton
import com.sonicresq.app.ui.components.GhostButton
import com.sonicresq.app.ui.components.Panel
import com.sonicresq.app.ui.components.ScreenFrame
import com.sonicresq.app.ui.components.emoji
import com.sonicresq.app.ui.components.formatTimestamp
import com.sonicresq.app.ui.components.locationSourceLabel
import com.sonicresq.app.ui.components.statusLabel
import com.sonicresq.app.ui.theme.Cyan
import com.sonicresq.app.ui.theme.NavySurface
import com.sonicresq.app.ui.theme.SosRed
import com.sonicresq.app.ui.theme.TextMuted
import com.sonicresq.app.ui.theme.TextPrimary
import com.sonicresq.app.ui.theme.severityColor
import com.sonicresq.app.ui.theme.severityLabel

@Composable
fun EmergencyDetailsScreen(
    emergency: Emergency,
    onBackClick: () -> Unit,
    onResend: (Emergency) -> Unit,
    onDelete: (Emergency) -> Unit
) {

    val context = LocalContext.current
    val coordinates = parseCoordinates(emergency.location)
    val color = severityColor(emergency.severity)
    var confirmDelete by remember { mutableStateOf(false) }

    ScreenFrame(
        onBack = onBackClick,
        bottomBar = {
            Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                if (coordinates != null) {
                    BigButton(
                        text = "🗺  OPEN IN MAPS",
                        color = Cyan,
                        contentColor = Color.Black,
                        onClick = { openMap(context, coordinates.first, coordinates.second, emergency) }
                    )
                }
                if (emergency.status != EmergencyStatus.RECEIVED) {
                    BigButton(text = "🔁  SEND SOS AGAIN", color = SosRed, onClick = { onResend(emergency) })
                }
            }
        }
    ) {

        // HEADER
        item {
            Panel(border = color.copy(alpha = 0.6f), background = color.copy(alpha = 0.10f)) {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Box(
                        modifier = Modifier
                            .size(64.dp)
                            .clip(RoundedCornerShape(18.dp))
                            .background(color.copy(alpha = 0.18f)),
                        contentAlignment = Alignment.Center
                    ) {
                        Text(emergency.type.emoji, fontSize = 32.sp)
                    }
                    Spacer(modifier = Modifier.width(14.dp))
                    Column {
                        Text(emergency.type.displayName, color = TextPrimary, fontSize = 22.sp, fontWeight = FontWeight.ExtraBold)
                        Spacer(modifier = Modifier.height(4.dp))
                        Text(
                            severityLabel(emergency.severity),
                            color = color,
                            fontSize = 13.sp,
                            fontWeight = FontWeight.ExtraBold,
                            letterSpacing = 1.sp
                        )
                        Text(statusLabel(emergency.status), color = TextMuted, fontSize = 13.sp)
                    }
                }
            }
        }

        // QUICK FACTS
        item {
            Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                Fact("👥", emergency.victims.toString(), "people", Modifier.weight(1f))
                Fact("⚠️", emergency.condition.displayName, "condition", Modifier.weight(1f))
            }
        }

        // INFO
        item {
            Panel {
                Column(verticalArrangement = Arrangement.spacedBy(14.dp)) {
                    InfoRow("📍 Location", emergency.location, locationSourceLabel(emergency.locationSource))
                    InfoRow(
                        if (emergency.status == EmergencyStatus.RECEIVED) "🕒 Received" else "🕒 Created",
                        formatTimestamp(emergency.timestamp),
                        null
                    )
                    InfoRow("🆔 Message ID", emergency.messageId, null)
                }
            }
        }

        if (coordinates == null) {
            item {
                Text(
                    "No GPS coordinates in this alert, so it can't be shown on a map.",
                    color = TextMuted,
                    fontSize = 13.sp
                )
            }
        }

        item {
            GhostButton(text = "🗑  Delete from history", onClick = { confirmDelete = true }, color = SosRed)
        }
    }

    if (confirmDelete) {
        AlertDialog(
            onDismissRequest = { confirmDelete = false },
            containerColor = NavySurface,
            title = { Text("Delete this emergency?", color = TextPrimary) },
            text = { Text("It will be removed from this phone's history.", color = TextMuted) },
            confirmButton = {
                TextButton(onClick = {
                    confirmDelete = false
                    onDelete(emergency)
                }) { Text("Delete", color = SosRed) }
            },
            dismissButton = {
                TextButton(onClick = { confirmDelete = false }) { Text("Cancel", color = TextPrimary) }
            }
        )
    }
}

@Composable
private fun Fact(emoji: String, value: String, label: String, modifier: Modifier) {
    Panel(modifier = modifier) {
        Column {
            Text(emoji, fontSize = 20.sp)
            Spacer(modifier = Modifier.height(6.dp))
            Text(value, color = TextPrimary, fontSize = 17.sp, fontWeight = FontWeight.Bold, maxLines = 2)
            Text(label, color = TextMuted, fontSize = 12.sp)
        }
    }
}

@Composable
private fun InfoRow(label: String, value: String, note: String?) {
    Column {
        Text(label, color = TextMuted, fontSize = 12.sp)
        Text(value, color = TextPrimary, fontSize = 16.sp, fontWeight = FontWeight.SemiBold)
        if (note != null) Text(note, color = TextMuted, fontSize = 11.sp)
    }
}

/** "12.97,77.59" -> (12.97, 77.59); null for "UNKNOWN" or anything else. */
internal fun parseCoordinates(location: String): Pair<Double, Double>? {
    val parts = location.split(",")
    if (parts.size != 2) return null
    val lat = parts[0].trim().toDoubleOrNull() ?: return null
    val lng = parts[1].trim().toDoubleOrNull() ?: return null
    if (lat !in -90.0..90.0 || lng !in -180.0..180.0) return null
    return lat to lng
}

private fun openMap(context: Context, lat: Double, lng: Double, emergency: Emergency) {
    val label = Uri.encode("SOS: ${emergency.type.displayName}")
    try {
        context.startActivity(Intent(Intent.ACTION_VIEW, Uri.parse("geo:$lat,$lng?q=$lat,$lng($label)")))
    } catch (_: ActivityNotFoundException) {
        try {
            context.startActivity(Intent(Intent.ACTION_VIEW, Uri.parse("https://maps.google.com/?q=$lat,$lng")))
        } catch (_: ActivityNotFoundException) {
            Toast.makeText(context, "No maps app found. Location: $lat, $lng", Toast.LENGTH_LONG).show()
        }
    }
}
